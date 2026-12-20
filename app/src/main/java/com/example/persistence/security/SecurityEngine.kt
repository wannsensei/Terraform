package com.example.persistence.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.BiomeType
import com.squareup.moshi.JsonClass
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface CipherKeyProvider {
    fun getOrCreateKey(): SecretKey
}

/**
 * Hardware/platform-backed Android Keystore key provider for AES-256-GCM save encryption.
 * Never embeds or hardcodes secret keys in source code.
 */
class AndroidKeystoreKeyProvider(private val alias: String = "terrafold_save_aes256_v1") : CipherKeyProvider {
    override fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}

@JsonClass(generateAdapter = true)
data class EncryptedEnvelope(
    val ciphertextBase64: String,
    val ivBase64: String,
    val algorithm: String = "AES-256-GCM",
    val plaintextSha256: String
)

object SecurityEngine {
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
        }
        return sb.toString()
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    /**
     * Computes deterministic SHA-256 fingerprint of static game definitions (biomes, items, recipes).
     * Separates static content integrity from mutable user save payloads.
     */
    fun computeStaticManifestFingerprint(): String {
        val sb = StringBuilder()
        sb.append("terrafold_manifest_v1|")
        BiomeType.entries.forEach { sb.append(it.id).append(':').append(it.baseTempC).append('|') }
        GameCatalog.items.keys.sorted().forEach { sb.append(it).append(',') }
        sb.append('|')
        GameCatalog.recipes.forEach { sb.append(it.id).append(',') }
        return sha256Hex(sb.toString())
    }

    fun encryptAes256Gcm(
        plaintext: ByteArray,
        keyProvider: CipherKeyProvider,
        customIv: ByteArray? = null
    ): EncryptedEnvelope {
        val key = keyProvider.getOrCreateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (customIv != null) {
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, customIv))
        } else {
            // Let Android Keystore generate randomized IV when randomizedEncryptionRequired = true
            cipher.init(Cipher.ENCRYPT_MODE, key)
        }
        val iv = cipher.iv ?: ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedEnvelope(
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            plaintextSha256 = sha256Hex(plaintext)
        )
    }

    fun decryptAes256Gcm(
        envelope: EncryptedEnvelope,
        keyProvider: CipherKeyProvider
    ): ByteArray {
        val key = keyProvider.getOrCreateKey()
        val iv = Base64.decode(envelope.ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.ciphertextBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)
        val computedHash = sha256Hex(plaintext)
        if (!computedHash.equals(envelope.plaintextSha256, ignoreCase = true)) {
            throw SecurityException("SHA-256 mismatch after decrypt")
        }
        return plaintext
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
