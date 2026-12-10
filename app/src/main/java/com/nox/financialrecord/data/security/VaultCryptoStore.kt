package com.nox.financialrecord.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

class VaultCryptoStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun saveHashedSecret(key: String, rawSecret: String) {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val (algo, hash) = deriveHash(rawSecret, salt, null)
        val payload = listOf(algo, encode(salt), encode(hash)).joinToString(":")
        val encrypted = encryptWithKeystore(payload.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(key, encrypted).apply()
    }

    fun verifyHashedSecret(key: String, candidate: String): Boolean {
        val encrypted = prefs.getString(key, null) ?: return false
        val decrypted = runCatching { decryptWithKeystore(encrypted) }.getOrNull() ?: return false
        val parts = String(decrypted, Charsets.UTF_8).split(":")
        if (parts.size != 3) return false

        val algo = parts[0]
        val salt = runCatching { decode(parts[1]) }.getOrNull() ?: return false
        val expectedHash = runCatching { decode(parts[2]) }.getOrNull() ?: return false
        val (_, candidateHash) = deriveHash(candidate, salt, algo)
        return MessageDigest.isEqual(expectedHash, candidateHash)
    }

    fun hasKey(key: String): Boolean = prefs.contains(key)

    fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()

    fun getLong(key: String, defaultValue: Long = 0L): Long = prefs.getLong(key, defaultValue)

    fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()

    fun getInt(key: String, defaultValue: Int = 0): Int = prefs.getInt(key, defaultValue)

    fun remove(key: String) = prefs.edit().remove(key).apply()

    private fun deriveHash(secret: String, salt: ByteArray, forcedAlgo: String?): Pair<String, ByteArray> {
        val algo = forcedAlgo ?: preferredPbkdf2Algorithm()
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            val hash = SecretKeyFactory.getInstance(algo).generateSecret(spec).encoded
            algo to hash
        } finally {
            spec.clearPassword()
        }
    }

    private fun preferredPbkdf2Algorithm(): String = try {
        SecretKeyFactory.getInstance(ALGO_SHA256)
        ALGO_SHA256
    } catch (_: NoSuchAlgorithmException) {
        ALGO_SHA1
    }

    private fun encryptWithKeystore(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainBytes)
        return "${encode(iv)}.${encode(cipherText)}"
    }

    private fun decryptWithKeystore(encodedBlob: String): ByteArray {
        val parts = encodedBlob.split(".")
        require(parts.size == 2) { "Invalid encrypted blob" }
        val iv = decode(parts[0])
        val cipherText = decode(parts[1])
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)

    companion object {
        private const val PREFS_NAME = "nox_vault_security_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nox_vault_aes256_key"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ALGO_SHA256 = "PBKDF2WithHmacSHA256"
        private const val ALGO_SHA1 = "PBKDF2WithHmacSHA1"
        private const val SALT_BYTES = 16
        private const val PBKDF2_ITERATIONS = 65_536
        private const val HASH_BITS = 256
        private const val GCM_TAG_BITS = 128
    }
}
