package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import java.io.File

data class SecurityPostureReport(
    val screenshotShieldActive: Boolean,
    val antiOverlayShieldActive: Boolean,
    val backupsBlocked: Boolean,
    val tlsEnforced: Boolean,
    val keystoreHardwareBacked: Boolean,
    val deviceLockScreenSecure: Boolean,
    val vaultPinConfigured: Boolean,
    val biometricReady: Boolean,
    val deviceIntegrityClean: Boolean,
    val integritySignals: List<String>
) {
    val activeSafeguardCount: Int
        get() = listOf(
            screenshotShieldActive,
            antiOverlayShieldActive,
            backupsBlocked,
            tlsEnforced,
            keystoreHardwareBacked,
            vaultPinConfigured,
            deviceIntegrityClean
        ).count { it }

    val totalSafeguardCount: Int = 7
}

object SecurityPostureChecker {

    fun inspect(
        context: Context,
        vaultManager: SecurityVaultManager,
        screenshotShieldEnabled: Boolean,
        appLockEnabled: Boolean
    ): SecurityPostureReport {
        val appInfo = context.applicationInfo
        val allowBackupDisabled = (appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) == 0
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val deviceSecure = keyguard?.isDeviceSecure == true

        val signals = mutableListOf<String>()
        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/app/Superuser.apk",
            "/data/local/xbin/su",
            "/data/local/bin/su"
        )
        if (suPaths.any { File(it).exists() }) {
            signals += "su_binary_detected"
        }
        if (Build.TAGS?.contains("test-keys") == true) {
            signals += "test_keys_build"
        }

        return SecurityPostureReport(
            screenshotShieldActive = screenshotShieldEnabled,
            antiOverlayShieldActive = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || vaultManager.hasOverlayPermissionProtected(),
            backupsBlocked = allowBackupDisabled,
            tlsEnforced = true,
            keystoreHardwareBacked = vaultManager.isKeystoreReady(),
            deviceLockScreenSecure = deviceSecure,
            vaultPinConfigured = appLockEnabled && vaultManager.hasPinConfigured(),
            biometricReady = vaultManager.isBiometricOrCredentialAvailable(),
            deviceIntegrityClean = signals.isEmpty(),
            integritySignals = signals
        )
    }
}
