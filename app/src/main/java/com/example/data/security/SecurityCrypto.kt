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

object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    fun generateSaltBase64(): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        } catch (_: Exception) {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        }
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (password.isEmpty() || saltBase64.isEmpty() || expectedHashBase64.isEmpty()) return false
        val computed = Base64.decode(hashPassword(password, saltBase64), Base64.NO_WRAP)
        val expected = runCatching { Base64.decode(expectedHashBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
        return MessageDigest.isEqual(computed, expected)
    }
}

object CryptoManager {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "MargoAdminTokenAesKey"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_ENC = "ENC_V1:"
    private const val PREFIX_FALLBACK = "ENC_JVM:"

    private val fallbackKey: SecretKey by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("MargoBotStudio_LocalFallbackKey_v1".toByteArray(Charsets.UTF_8))
        SecretKeySpec(digest, "AES")
    }

    private fun getOrCreateSecretKey(): Pair<SecretKey, Boolean> {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing to true

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            keyGen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            keyGen.generateKey() to true
        } catch (_: Exception) {
            fallbackKey to false
        }
    }

    fun encrypt(plainText: String): String {
        val clean = plainText.trim()
        if (clean.isEmpty()) return ""
        if (clean.startsWith(PREFIX_ENC) || clean.startsWith(PREFIX_FALLBACK)) return clean
        return runCatching {
            val (key, isKeystore) = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            val prefix = if (isKeystore) PREFIX_ENC else PREFIX_FALLBACK
            prefix + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decrypt(cipherText: String): String {
        val raw = cipherText.trim()
        if (raw.isEmpty()) return ""
        val (payload, useKeystore) = when {
            raw.startsWith(PREFIX_ENC) -> raw.removePrefix(PREFIX_ENC) to true
            raw.startsWith(PREFIX_FALLBACK) -> raw.removePrefix(PREFIX_FALLBACK) to false
            else -> return raw
        }
        return runCatching {
            val bytes = Base64.decode(payload, Base64.NO_WRAP)
            if (bytes.size <= 12) return ""
            val iv = bytes.copyOfRange(0, 12)
            val data = bytes.copyOfRange(12, bytes.size)
            val key = if (useKeystore) getOrCreateSecretKey().first else fallbackKey
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun maskSecret(plainOrEncrypted: String): String {
        val plain = decrypt(plainOrEncrypted)
        if (plain.isBlank()) return "تنظیم نشده"
        if (plain.length <= 8) return "••••••••"
        return "${plain.take(4)}••••••••${plain.takeLast(4)}"
    }
}

object SessionTokenGenerator {
    private val random = SecureRandom()

    fun generateHexToken(byteCount: Int = 24): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object LogSanitizer {
    private val tgTokenRegex = Regex("""\b\d{6,14}:[A-Za-z0-9_-]{20,}\b""")
    private val rubikaTokenRegex = Regex("""\b[A-Z]{24,80}\b""")
    private val cfTokenRegex = Regex("""\bcfut_[A-Za-z0-9_-]{16,}\b""")
    private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9._-]{12,}""")
    private val jsonSecretRegex = Regex("""(?i)"?(password|token|secret|api_?key|authorization)"?\s*[:=]\s*"?[^",\s\}]{6,}"?""")
    private val htmlTagRegex = Regex("""<[^>]*>""")
    private val scriptProtocolRegex = Regex("""(?i)(javascript:|data:text/html|vbscript:|on\w+\s*=)""")

    fun sanitizeLogText(raw: String?): String {
        var text = raw.orEmpty()
        if (text.isBlank()) return ""
        text = tgTokenRegex.replace(text, "[TG_TOKEN_REDACTED]")
        text = rubikaTokenRegex.replace(text, "[RUBIKA_TOKEN_REDACTED]")
        text = cfTokenRegex.replace(text, "[CF_TOKEN_REDACTED]")
        text = bearerRegex.replace(text, "Bearer [REDACTED]")
        text = jsonSecretRegex.replace(text) { m ->
            val keyName = m.groupValues.getOrNull(1).orEmpty().ifBlank { "secret" }
            "$keyName=[REDACTED]"
        }
        return text.take(2000)
    }

    fun sanitizeUserInput(raw: String?, maxLength: Int = 500): String {
        var text = raw.orEmpty().trim()
        text = htmlTagRegex.replace(text, "")
        text = scriptProtocolRegex.replace(text, "")
        return text.take(maxLength)
    }

    fun csvEscape(value: String?): String {
        var safe = sanitizeLogText(value)
        // Protect Excel/Sheets against CSV formula injection
        if (safe.startsWith("=") || safe.startsWith("+") || safe.startsWith("-") || safe.startsWith("@")) {
            safe = "'$safe"
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
