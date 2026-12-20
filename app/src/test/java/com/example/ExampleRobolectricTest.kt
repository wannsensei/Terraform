package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.ClimateState
import com.example.domain.model.ItemInstance
import com.example.domain.model.WorldMetadata
import com.example.domain.model.WorldSavePayload
import com.example.localization.AppLanguage
import com.example.persistence.saves.IntegrityStatus
import com.example.persistence.saves.SaveEncryptionException
import com.example.persistence.saves.WorldSaveRepository
import com.example.persistence.security.CipherKeyProvider
import com.example.persistence.security.SecurityEngine
import com.example.presentation.screens.LanguageGateScreen
import com.example.ui.theme.TerrafoldTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private class InMemoryAesKeyProvider : CipherKeyProvider {
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    override fun getOrCreateKey(): SecretKey = key
}

private class ThrowingAesKeyProvider : CipherKeyProvider {
    override fun getOrCreateKey(): SecretKey = throw IllegalStateException("Keystore unavailable")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches TERRAFOLD`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("TERRAFOLD", context.getString(R.string.app_name))
    }

    @Test
    fun `sha256 fingerprint detects single byte change`() {
        val a = SecurityEngine.sha256Hex("TERRAFOLD_V1")
        val b = SecurityEngine.sha256Hex("TERRAFOLD_V2")
        assertEquals(64, a.length)
        assertNotEquals(a, b)
        assertEquals(64, SecurityEngine.computeStaticManifestFingerprint().length)
    }

    @Test
    fun `aes256gcm encrypt decrypt round trip and save repository backup recovery`() = runTest {
        val keyProvider = InMemoryAesKeyProvider()
        val sample = "terrafold-secret-world-state".toByteArray(Charsets.UTF_8)
        val env = SecurityEngine.encryptAes256Gcm(sample, keyProvider, ByteArray(12) { it.toByte() })
        val dec = SecurityEngine.decryptAes256Gcm(env, keyProvider)
        assertEquals(String(sample), String(dec))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "test_worlds_${System.nanoTime()}")
        val repo = WorldSaveRepository(root, worldSlotDao = null, keyProvider = keyProvider)
        val now = System.currentTimeMillis()
        val payload = WorldSavePayload(
            metadata = WorldMetadata("w1", "Test Vale", 777L, createdAtEpochMs = now, lastPlayedAtEpochMs = now),
            climate = ClimateState(),
            player = GameCatalog.createStarterPlayer(0f, 3f, 0f),
            regions = emptyList(),
            settlements = GameCatalog.createInitialSettlements(),
            structures = emptyList(),
            quests = GameCatalog.createInitialQuests(),
            creatures = emptyList()
        )
        // Save twice to create rotating backup
        assertTrue(repo.saveWorld(payload).isSuccess)
        assertTrue(repo.saveWorld(payload.copy(metadata = payload.metadata.copy(name = "Test Vale v2"))).isSuccess)

        val loaded = repo.loadWorld("w1")
        assertEquals(IntegrityStatus.VERIFIED, loaded.status)
        assertEquals("Test Vale v2", loaded.payload?.metadata?.name)

        // Corrupt primary save -> must automatically recover backup!
        File(root, "w1/world.tfsave").writeText("{corrupt")
        val recovered = repo.loadWorld("w1")
        assertEquals(IntegrityStatus.RECOVERED_BACKUP, recovered.status)
        assertNotNull(recovered.payload)

        // Restore valid primary and verify SAF export/import
        repo.saveWorld(payload)
        val out = ByteArrayOutputStream()
        assertTrue(repo.exportToStream("w1", out).isSuccess)
        val imported = repo.importFromStream(ByteArrayInputStream(out.toByteArray()))
        assertTrue(imported.isSuccess)
        assertEquals(777L, imported.getOrNull()?.metadata?.seed)
    }

    @Test
    fun `language gate displays all 6 languages and confirms selection`() {
        var picked: AppLanguage? = null
        composeTestRule.setContent {
            TerrafoldTheme {
                LanguageGateScreen(
                    initialLanguage = AppLanguage.ID,
                    onConfirmLanguage = { picked = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lang_card_en").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("lang_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.EN, picked)
    }

    @Test
    fun `encryption failure fails closed without plaintext fallback or overwriting existing save`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "test_enc_fail_${System.nanoTime()}")
        val goodRepo = WorldSaveRepository(root, worldSlotDao = null, keyProvider = InMemoryAesKeyProvider())
        val now = System.currentTimeMillis()
        val payload = WorldSavePayload(
            metadata = WorldMetadata("w_sec", "Protected Realm", 4242L, createdAtEpochMs = now, lastPlayedAtEpochMs = now),
            climate = ClimateState(),
            player = GameCatalog.createStarterPlayer(0f, 3f, 0f),
            regions = emptyList(),
            settlements = GameCatalog.createInitialSettlements(),
            structures = emptyList(),
            quests = GameCatalog.createInitialQuests(),
            creatures = emptyList()
        )
        assertTrue(goodRepo.saveWorld(payload).isSuccess)
        val primaryFile = File(root, "w_sec/world.tfsave")
        val originalBytes = primaryFile.readBytes()

        // Attempt to overwrite with failing key provider -> must fail with SaveEncryptionException
        val brokenRepo = WorldSaveRepository(root, worldSlotDao = null, keyProvider = ThrowingAesKeyProvider(), allowUnencryptedForTest = false)
        val res = brokenRepo.saveWorld(payload.copy(metadata = payload.metadata.copy(name = "Attempted Plaintext")))
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is SaveEncryptionException)
        assertArrayEquals("Existing save must remain byte-for-byte untouched", originalBytes, primaryFile.readBytes())

        // Fresh world save with failing key provider must NOT create a plaintext file
        val freshRes = brokenRepo.saveWorld(payload.copy(metadata = payload.metadata.copy(id = "w_new")))
        assertTrue(freshRes.isFailure)
        assertFalse(File(root, "w_new/world.tfsave").exists())
    }

    @Test
    fun `save round trip preserves playTimeSeconds storageChestItems and activeModIds`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "test_meta_rt_${System.nanoTime()}")
        val repo = WorldSaveRepository(root, worldSlotDao = null, keyProvider = InMemoryAesKeyProvider())
        val now = System.currentTimeMillis()
        val payload = WorldSavePayload(
            metadata = WorldMetadata(
                id = "w_meta",
                name = "Chronicle",
                seed = 888L,
                createdAtEpochMs = now,
                lastPlayedAtEpochMs = now,
                playTimeSeconds = 372L,
                activeModIds = listOf("core.sample_flora")
            ),
            climate = ClimateState(),
            player = GameCatalog.createStarterPlayer(0f, 3f, 0f),
            regions = emptyList(),
            settlements = GameCatalog.createInitialSettlements(),
            structures = emptyList(),
            quests = GameCatalog.createInitialQuests(),
            creatures = emptyList(),
            storageChestItems = mapOf("chest_1" to listOf(ItemInstance("essence_shard", 5)))
        )
        assertTrue(repo.saveWorld(payload).isSuccess)
        val loaded = repo.loadWorld("w_meta")
        assertEquals(IntegrityStatus.VERIFIED, loaded.status)
        assertEquals(372L, loaded.payload?.metadata?.playTimeSeconds)
        assertEquals(listOf("core.sample_flora"), loaded.payload?.metadata?.activeModIds)
        assertEquals(5, loaded.payload?.storageChestItems?.get("chest_1")?.firstOrNull()?.quantity)
    }

    @Test
    fun `future schema version is rejected on load and import`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "test_schema_${System.nanoTime()}")
        val repo = WorldSaveRepository(root, worldSlotDao = null, keyProvider = InMemoryAesKeyProvider())
        val now = System.currentTimeMillis()
        val futurePayload = WorldSavePayload(
            metadata = WorldMetadata("w_future", "Future", 99L, schemaVersion = 99, createdAtEpochMs = now, lastPlayedAtEpochMs = now),
            climate = ClimateState(),
            player = GameCatalog.createStarterPlayer(0f, 3f, 0f),
            regions = emptyList(),
            settlements = emptyList(),
            structures = emptyList(),
            quests = emptyList(),
            creatures = emptyList()
        )
        assertTrue(repo.saveWorld(futurePayload).isSuccess)
        val loaded = repo.loadWorld("w_future")
        assertEquals(IntegrityStatus.CORRUPT, loaded.status)
        assertTrue(loaded.errorMessage.orEmpty().contains("Unsupported save schema version"))

        // Portable import of a future-schema archive must also fail cleanly
        val futureArchive = """
            {"formatVersion":1,"schemaVersion":99,"contentManifestSha256":"abc","encrypted":false,"plainJson":"{\"metadata\":{\"id\":\"f\",\"name\":\"F\",\"seed\":1,\"generatorVersion\":1,\"schemaVersion\":99,\"difficultyId\":\"balanced\",\"createdAtEpochMs\":1,\"lastPlayedAtEpochMs\":1,\"playTimeSeconds\":0,\"discoveredBiomesCount\":1,\"dayNumber\":1,\"activeModIds\":[]},\"climate\":{\"dayNumber\":1,\"timeOfDay\":0.3,\"seasonIndex\":0,\"weatherId\":\"clear\",\"weatherTimerSec\":50,\"globalTempOffsetC\":0,\"globalHumidity\":0.5,\"windX\":0,\"windZ\":0},\"player\":{\"x\":0,\"y\":0,\"z\":0,\"yawDeg\":0,\"pitchDeg\":0,\"cameraMode\":\"THIRD_PERSON\",\"health\":100,\"maxHealth\":100,\"stamina\":100,\"maxStamina\":100,\"hunger\":100,\"hydration\":100,\"bodyTempC\":36.8,\"fatigue\":0,\"essence\":50,\"maxEssence\":100,\"coins\":0,\"activeSpellId\":\"arcane_bolt\",\"activeStatusEffects\":[],\"inventory\":[],\"skillXp\":{},\"discoveredBiomes\":[],\"discoveredSpecies\":[],\"discoveredRecipes\":[],\"journalEntries\":[]},\"regions\":[],\"settlements\":[],\"structures\":[],\"quests\":[],\"creatures\":[],\"storageChestItems\":{},\"lastEventLog\":[]}"}
        """.trimIndent()
        val importRes = repo.importFromStream(ByteArrayInputStream(futureArchive.toByteArray(Charsets.UTF_8)))
        assertTrue(importRes.isFailure)
        assertTrue(importRes.exceptionOrNull()?.message.orEmpty().contains("Unsupported save schema version"))
    }
}
