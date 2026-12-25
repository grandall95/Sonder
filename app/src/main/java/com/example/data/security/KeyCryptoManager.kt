package com.example.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayloadBlob(
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String
)

/**
 * Handles:
 * 1) Hardware-backed Android Keystore AES-256-GCM encryption for resting on-device BYOK API keys.
 * 2) Passphrase-based PBKDF2-HMAC-SHA256 + AES-256-GCM encryption for encrypted Sonder backups.
 * 3) PBKDF2-HMAC-SHA256 salted passcode hashing with seamless legacy SHA-256 verification.
 */
object KeyCryptoManager {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "sonder_byok_master_key_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val LOCAL_PREFIX = "ks1:"
    private const val BACKUP_PBKDF2_ITERATIONS = 120_000
    private const val PIN_PBKDF2_ITERATIONS = 100_000
    private const val PIN_V2_PREFIX = "pbkdf2_v2:"

    private fun getOrCreateKeystoreSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encryptLocalSecret(plaintext: String): String {
        val clean = plaintext.trim()
        if (clean.isEmpty()) return ""
        val key = getOrCreateKeystoreSecretKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$LOCAL_PREFIX$ivB64:$ctB64"
    }

    fun decryptLocalSecret(encoded: String?): String {
        if (encoded.isNullOrBlank()) return ""
        if (!encoded.startsWith(LOCAL_PREFIX)) return ""
        return runCatching {
            val parts = encoded.removePrefix(LOCAL_PREFIX).split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateKeystoreSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun maskKeyPreview(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.length <= 4) {
            "••••"
        } else {
            "••••${trimmed.takeLast(4)}"
        }
    }

    fun encryptTextWithPassphrase(plaintext: String, passphrase: String): EncryptedPayloadBlob {
        require(passphrase.length >= 6) { "Use a passphrase of at least 6 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt, BACKUP_PBKDF2_ITERATIONS)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return EncryptedPayloadBlob(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
    }

    fun decryptTextWithPassphrase(blob: EncryptedPayloadBlob, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "Enter your passphrase to decrypt this backup." }
        val salt = Base64.decode(blob.saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(blob.ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(blob.ciphertextBase64, Base64.NO_WRAP)
        val key = deriveAesKey(passphrase, salt, BACKUP_PBKDF2_ITERATIONS)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return try {
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (e: Exception) {
            throw IllegalArgumentException("Incorrect passphrase or corrupted backup file.", e)
        }
    }

    fun hashPinV2(pin: String, saltHex: String): String {
        val saltBytes = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val key = deriveAesKey(pin, saltBytes, PIN_PBKDF2_ITERATIONS)
        val hex = key.encoded.joinToString("") { "%02x".format(it) }
        return "$PIN_V2_PREFIX$hex"
    }

    fun verifyPinHash(pin: String, saltHex: String, storedHash: String): Pair<Boolean, Boolean> {
        return if (storedHash.startsWith(PIN_V2_PREFIX)) {
            val candidate = hashPinV2(pin, saltHex)
            val ok = MessageDigest.isEqual(candidate.toByteArray(), storedHash.toByteArray())
            ok to false
        } else {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$saltHex:$pin".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val ok = MessageDigest.isEqual(digest.toByteArray(), storedHash.toByteArray())
            ok to ok
        }
    }

    fun generateSaltHex(bytes: Int = 16): String {
        val raw = ByteArray(bytes)
        SecureRandom().nextBytes(raw)
        return raw.joinToString("") { "%02x".format(it) }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val encoded = try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return SecretKeySpec(encoded, "AES")
    }
}
