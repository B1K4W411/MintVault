package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Invalid(val attemptsRemainingBeforeLockout: Int) : PinVerifyResult
    data class LockedOut(val secondsRemaining: Long) : PinVerifyResult
}

class SecurityVaultManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasPinConfigured(): Boolean {
        val blob = prefs.getString(KEY_ENCRYPTED_PIN_BLOB, null)
        return !blob.isNullOrBlank()
    }

    fun setPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length !in 4..6 || !clean.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val chars = clean.toCharArray()
        val hash = pbkdf2Hash(chars, salt)
        chars.fill('\u0000')

        val payload = "${Base64.encodeToString(salt, Base64.NO_WRAP)}:${Base64.encodeToString(hash, Base64.NO_WRAP)}"
        val encrypted = encryptWithKeystore(payload.toByteArray(Charsets.UTF_8)) ?: return false
        prefs.edit()
            .putString(KEY_ENCRYPTED_PIN_BLOB, encrypted)
            .putBoolean(KEY_APP_LOCK_MIRROR, true)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MILLIS, 0L)
            .apply()
        return true
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val lockoutRem = remainingLockoutSeconds()
        if (lockoutRem > 0L) {
            return PinVerifyResult.LockedOut(lockoutRem)
        }
        val encrypted = prefs.getString(KEY_ENCRYPTED_PIN_BLOB, null) ?: return PinVerifyResult.Invalid(MAX_ATTEMPTS_BEFORE_LOCKOUT)
        val decrypted = decryptWithKeystore(encrypted)?.toString(Charsets.UTF_8) ?: return PinVerifyResult.Invalid(MAX_ATTEMPTS_BEFORE_LOCKOUT)
        val parts = decrypted.split(":")
        if (parts.size != 2) return PinVerifyResult.Invalid(MAX_ATTEMPTS_BEFORE_LOCKOUT)

        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)
        val chars = pin.trim().toCharArray()
        val candidateHash = pbkdf2Hash(chars, salt)
        chars.fill('\u0000')

        val match = MessageDigest.isEqual(expectedHash, candidateHash)
        candidateHash.fill(0)

        return if (match) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MILLIS, 0L)
                .apply()
            PinVerifyResult.Success
        } else {
            val newFailed = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val lockoutDurationSec = when {
                newFailed >= 10 -> 300L
                newFailed >= 8 -> 120L
                newFailed >= MAX_ATTEMPTS_BEFORE_LOCKOUT -> 30L
                else -> 0L
            }
            if (lockoutDurationSec > 0L) {
                val until = System.currentTimeMillis() + lockoutDurationSec * 1000L
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, newFailed)
                    .putLong(KEY_LOCKOUT_UNTIL_MILLIS, until)
                    .apply()
                PinVerifyResult.LockedOut(lockoutDurationSec)
            } else {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, newFailed)
                    .apply()
                PinVerifyResult.Invalid((MAX_ATTEMPTS_BEFORE_LOCKOUT - newFailed).coerceAtLeast(1))
            }
        }
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_ENCRYPTED_PIN_BLOB)
            .putBoolean(KEY_APP_LOCK_MIRROR, false)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MILLIS, 0L)
            .apply()
    }

    fun isAppLockActiveMirror(): Boolean {
        return hasPinConfigured() && prefs.getBoolean(KEY_APP_LOCK_MIRROR, false)
    }

    fun setAppLockActiveMirror(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_MIRROR, enabled).apply()
    }

    fun remainingLockoutSeconds(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_MILLIS, 0L)
        val diff = until - System.currentTimeMillis()
        return if (diff > 0L) ((diff + 999L) / 1000L) else 0L
    }

    fun isBiometricOrCredentialAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isStrongBiometricEnrolled(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isKeystoreReady(): Boolean {
        return runCatching {
            getOrCreateAesKey()
            true
        }.getOrDefault(false)
    }

    fun hasOverlayPermissionProtected(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.packageManager.checkPermission(
                android.Manifest.permission.HIDE_OVERLAY_WINDOWS,
                context.packageName
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
    }

    private fun pbkdf2Hash(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin, salt, PBKDF2_ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun getOrCreateAesKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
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

    private fun encryptWithKeystore(plain: ByteArray): String? {
        return runCatching {
            val key = getOrCreateAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plain)
            "${Base64.encodeToString(iv, Base64.NO_WRAP)}:${Base64.encodeToString(ciphertext, Base64.NO_WRAP)}"
        }.getOrNull()
    }

    private fun decryptWithKeystore(encoded: String): ByteArray? {
        return runCatching {
            val parts = encoded.split(":")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext)
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "mintvault_security_vault"
        private const val KEY_ENCRYPTED_PIN_BLOB = "enc_pin_blob"
        private const val KEY_APP_LOCK_MIRROR = "app_lock_mirror"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_MILLIS = "lockout_until"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "mintvault_pin_master_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ITERATIONS = 120_000
        const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
    }
}
