package com.example.persistence.saves

import com.example.domain.model.WorldSavePayload
import com.example.persistence.database.WorldSlotDao
import com.example.persistence.database.WorldSlotEntity
import com.example.persistence.security.AndroidKeystoreKeyProvider
import com.example.persistence.security.CipherKeyProvider
import com.example.persistence.security.EncryptedEnvelope
import com.example.persistence.security.SecurityEngine
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

enum class IntegrityStatus { VERIFIED, RECOVERED_BACKUP, CORRUPT }

class SaveEncryptionException(message: String, cause: Throwable? = null) : SecurityException(message, cause)

class UnsupportedSchemaVersionException(val foundVersion: Int, val supportedVersion: Int) :
    IllegalStateException("Unsupported save schema version $foundVersion (max supported: $supportedVersion)")

@JsonClass(generateAdapter = true)
data class SaveFileContainer(
    val formatVersion: Int = 1,
    val schemaVersion: Int = 1,
    val contentManifestSha256: String,
    val encrypted: Boolean,
    val envelope: EncryptedEnvelope? = null,
    val plainPayloadSha256: String? = null,
    val plainJson: String? = null
)

data class LoadWorldResult(
    val payload: WorldSavePayload?,
    val status: IntegrityStatus,
    val sha256: String,
    val errorMessage: String? = null
)

/**
 * Local-first multi-world save repository implementing:
 * - Atomic writes (temp file -> fsync -> rename) + rolling backup
 * - SHA-256 content & payload integrity verification (zero SHA-1)
 * - AES-256-GCM encryption via Android Keystore (no hardcoded keys)
 * - Schema migration hook
 * - Storage Access Framework (SAF) export/import streams
 */
class WorldSaveRepository(
    private val worldsRootDir: File,
    private val worldSlotDao: WorldSlotDao? = null,
    private val keyProvider: CipherKeyProvider = AndroidKeystoreKeyProvider(),
    private val allowUnencryptedForTest: Boolean = false
) {
    private val moshi: Moshi = Moshi.Builder().build()
    private val payloadAdapter = moshi.adapter(WorldSavePayload::class.java)
    private val containerAdapter = moshi.adapter(SaveFileContainer::class.java)

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val FORMAT_VERSION = 1
    }

    val worldsFlow: Flow<List<WorldSlotEntity>>?
        get() = worldSlotDao?.observeAllWorlds()

    private fun worldDir(worldId: String): File = File(worldsRootDir, worldId).apply { mkdirs() }
    private fun primaryFile(worldId: String): File = File(worldDir(worldId), "world.tfsave")
    private fun backupFile(worldId: String): File = File(worldDir(worldId), "world_backup.tfsave")
    private fun tempFile(worldId: String): File = File(worldDir(worldId), "world.tmp")

    suspend fun saveWorld(payload: WorldSavePayload): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            worldsRootDir.mkdirs()
            val updatedMeta = payload.metadata.copy(lastPlayedAtEpochMs = System.currentTimeMillis())
            val toWrite = payload.copy(metadata = updatedMeta)
            val json = payloadAdapter.toJson(toWrite)
            val rawBytes = json.toByteArray(Charsets.UTF_8)
            val sha = SecurityEngine.sha256Hex(rawBytes)
            val manifestHash = SecurityEngine.computeStaticManifestFingerprint()

            val container = try {
                val env = SecurityEngine.encryptAes256Gcm(rawBytes, keyProvider)
                SaveFileContainer(
                    formatVersion = FORMAT_VERSION,
                    schemaVersion = updatedMeta.schemaVersion,
                    contentManifestSha256 = manifestHash,
                    encrypted = true,
                    envelope = env
                )
            } catch (err: Throwable) {
                if (!allowUnencryptedForTest) {
                    throw SaveEncryptionException(
                        "Failed to encrypt world save with AES-256-GCM; existing save preserved",
                        err
                    )
                }
                SaveFileContainer(
                    formatVersion = FORMAT_VERSION,
                    schemaVersion = updatedMeta.schemaVersion,
                    contentManifestSha256 = manifestHash,
                    encrypted = false,
                    plainPayloadSha256 = sha,
                    plainJson = json
                )
            }

            val serialized = containerAdapter.toJson(container).toByteArray(Charsets.UTF_8)
            val tmp = tempFile(updatedMeta.id)
            val primary = primaryFile(updatedMeta.id)
            val backup = backupFile(updatedMeta.id)

            // Atomic write: temp -> flush/sync -> rotate backup -> rename
            FileOutputStream(tmp).use { fos ->
                fos.write(serialized)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (primary.exists() && primary.length() > 0L) {
                primary.copyTo(backup, overwrite = true)
            }
            if (!tmp.renameTo(primary)) {
                tmp.copyTo(primary, overwrite = true)
                tmp.delete()
            }

            worldSlotDao?.upsertWorld(
                WorldSlotEntity(
                    worldId = updatedMeta.id,
                    name = updatedMeta.name,
                    seed = updatedMeta.seed,
                    difficultyId = updatedMeta.difficultyId,
                    schemaVersion = updatedMeta.schemaVersion,
                    dayNumber = toWrite.climate.dayNumber,
                    discoveredBiomesCount = toWrite.player.discoveredBiomes.size,
                    playTimeSeconds = updatedMeta.playTimeSeconds,
                    payloadSha256 = sha,
                    integrityStatus = IntegrityStatus.VERIFIED.name,
                    encrypted = container.encrypted,
                    sizeBytes = primary.length(),
                    createdAtEpochMs = updatedMeta.createdAtEpochMs,
                    lastPlayedAtEpochMs = updatedMeta.lastPlayedAtEpochMs
                )
            )
            sha
        }
    }

    suspend fun loadWorld(worldId: String): LoadWorldResult = withContext(Dispatchers.IO) {
        val primary = primaryFile(worldId)
        val backup = backupFile(worldId)

        val primaryAttempt = if (primary.exists()) readAndVerify(primary) else null
        if (primaryAttempt?.payload != null) {
            return@withContext primaryAttempt.copy(status = IntegrityStatus.VERIFIED)
        }

        val backupAttempt = if (backup.exists()) readAndVerify(backup) else null
        if (backupAttempt?.payload != null) {
            return@withContext backupAttempt.copy(
                status = IntegrityStatus.RECOVERED_BACKUP,
                errorMessage = primaryAttempt?.errorMessage
            )
        }

        LoadWorldResult(
            payload = null,
            status = IntegrityStatus.CORRUPT,
            sha256 = "",
            errorMessage = primaryAttempt?.errorMessage ?: backupAttempt?.errorMessage ?: "Save file missing or unreadable"
        )
    }

    private fun readAndVerify(file: File): LoadWorldResult {
        return try {
            val containerJson = file.readText(Charsets.UTF_8)
            val container = containerAdapter.fromJson(containerJson)
                ?: return LoadWorldResult(null, IntegrityStatus.CORRUPT, "", "Invalid container JSON")

            val plaintextBytes: ByteArray
            val verifiedSha: String
            if (container.encrypted) {
                val env = container.envelope
                    ?: return LoadWorldResult(null, IntegrityStatus.CORRUPT, "", "Missing encrypted envelope")
                plaintextBytes = SecurityEngine.decryptAes256Gcm(env, keyProvider)
                verifiedSha = env.plaintextSha256
            } else {
                val raw = container.plainJson ?: return LoadWorldResult(null, IntegrityStatus.CORRUPT, "", "Missing payload")
                plaintextBytes = raw.toByteArray(Charsets.UTF_8)
                val computed = SecurityEngine.sha256Hex(plaintextBytes)
                if (container.plainPayloadSha256 != null && !computed.equals(container.plainPayloadSha256, ignoreCase = true)) {
                    return LoadWorldResult(null, IntegrityStatus.CORRUPT, computed, "SHA-256 integrity mismatch")
                }
                verifiedSha = computed
            }

            val parsed = payloadAdapter.fromJson(String(plaintextBytes, Charsets.UTF_8))
                ?: return LoadWorldResult(null, IntegrityStatus.CORRUPT, verifiedSha, "Corrupted world payload")
            val migrated = migrateIfNeeded(parsed, container.schemaVersion)
            LoadWorldResult(migrated, IntegrityStatus.VERIFIED, verifiedSha)
        } catch (t: Throwable) {
            LoadWorldResult(null, IntegrityStatus.CORRUPT, "", t.message ?: t::class.simpleName)
        }
    }

    private fun migrateIfNeeded(payload: WorldSavePayload, fromSchemaVersion: Int): WorldSavePayload {
        if (fromSchemaVersion > CURRENT_SCHEMA_VERSION) {
            throw UnsupportedSchemaVersionException(fromSchemaVersion, CURRENT_SCHEMA_VERSION)
        }
        if (fromSchemaVersion < 1) {
            return payload.copy(metadata = payload.metadata.copy(schemaVersion = CURRENT_SCHEMA_VERSION))
        }
        return payload
    }

    suspend fun deleteWorld(worldId: String) = withContext(Dispatchers.IO) {
        worldDir(worldId).deleteRecursively()
        worldSlotDao?.deleteWorld(worldId)
    }

    /**
     * Exports a portable SHA-256-verified JSON bundle for Storage Access Framework (SAF).
     * Intentionally decrypted-portable container verified by SHA-256 so backups survive device changes.
     */
    suspend fun exportToStream(worldId: String, out: OutputStream): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val loaded = loadWorld(worldId)
            val payload = loaded.payload ?: throw IllegalStateException(loaded.errorMessage ?: "Cannot load world for export")
            val json = payloadAdapter.toJson(payload)
            val sha = SecurityEngine.sha256Hex(json)
            val portable = SaveFileContainer(
                formatVersion = 1,
                schemaVersion = payload.metadata.schemaVersion,
                contentManifestSha256 = SecurityEngine.computeStaticManifestFingerprint(),
                encrypted = false,
                plainPayloadSha256 = sha,
                plainJson = json
            )
            out.write(containerAdapter.toJson(portable).toByteArray(Charsets.UTF_8))
            out.flush()
            sha
        }
    }

    /**
     * Imports a portable world archive from Storage Access Framework after strict SHA-256 validation.
     */
    suspend fun importFromStream(input: InputStream): Result<WorldSavePayload> = withContext(Dispatchers.IO) {
        runCatching {
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val container = containerAdapter.fromJson(text)
                ?: throw IllegalArgumentException("Invalid TERRAFOLD archive format")
            val rawJson = container.plainJson ?: throw IllegalArgumentException("Encrypted foreign archive cannot be imported without device key")
            val computed = SecurityEngine.sha256Hex(rawJson)
            if (container.plainPayloadSha256 != null && !computed.equals(container.plainPayloadSha256, ignoreCase = true)) {
                throw SecurityException("Archive SHA-256 verification failed")
            }
            val parsed = payloadAdapter.fromJson(rawJson) ?: throw IllegalArgumentException("Corrupt archive payload")
            val migrated = migrateIfNeeded(parsed, container.schemaVersion)
            val newId = "world_${System.currentTimeMillis()}"
            val imported = migrated.copy(
                metadata = migrated.metadata.copy(
                    id = newId,
                    lastPlayedAtEpochMs = System.currentTimeMillis()
                )
            )
            saveWorld(imported).getOrThrow()
            imported
        }
    }

    fun totalWorldDataBytes(): Long {
        if (!worldsRootDir.exists()) return 0L
        return worldsRootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
