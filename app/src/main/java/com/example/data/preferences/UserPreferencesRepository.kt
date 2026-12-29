package com.example.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mintvault_settings")

enum class SupportedCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    @param:StringRes val nameResId: Int?,
    val fallbackRatePerUsd: Double,
    val zeroDecimals: Boolean = false
) {
    USD("USD", "$", "US Dollar", R.string.currency_usd, 1.0),
    EUR("EUR", "€", "Euro", R.string.currency_eur, 0.92),
    GBP("GBP", "£", "British Pound", R.string.currency_gbp, 0.79),
    CAD("CAD", "CA$", "Canadian Dollar", R.string.currency_cad, 1.38),
    AUD("AUD", "A$", "Australian Dollar", R.string.currency_aud, 1.54),
    JPY("JPY", "¥", "Japanese Yen", R.string.currency_jpy, 152.0, zeroDecimals = true),
    CHF("CHF", "CHF ", "Swiss Franc", null, 0.88),
    SEK("SEK", "kr ", "Swedish Krona", null, 10.60),
    NOK("NOK", "kr ", "Norwegian Krone", null, 10.90),
    DKK("DKK", "kr ", "Danish Krone", null, 6.86),
    PLN("PLN", "zł", "Polish Zloty", null, 4.00),
    CZK("CZK", "Kč", "Czech Koruna", null, 23.40),
    HUF("HUF", "Ft", "Hungarian Forint", null, 375.0, zeroDecimals = true),
    RON("RON", "lei", "Romanian Leu", null, 4.58),
    MXN("MXN", "MX$", "Mexican Peso", null, 20.10),
    THB("THB", "฿", "Thai Baht", null, 34.50),
    SGD("SGD", "S$", "Singapore Dollar", null, 1.34),
    KRW("KRW", "₩", "South Korean Won", null, 1390.0, zeroDecimals = true),
    TRY("TRY", "₺", "Turkish Lira", null, 34.50),
    INR("INR", "₹", "Indian Rupee", null, 84.40),
    BRL("BRL", "R$", "Brazilian Real", null, 5.80);

    fun localizedName(context: Context, locale: java.util.Locale = java.util.Locale.getDefault()): String {
        if (nameResId != null) {
            return context.getString(nameResId)
        }
        return runCatching {
            java.util.Currency.getInstance(code).getDisplayName(locale)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }.getOrDefault(displayName)
    }

    companion object {
        fun fromCode(code: String): SupportedCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
        }

        fun fromCodeOrNull(code: String): SupportedCurrency? {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
    }
}

enum class OverviewWidget(val key: String) {
    MONTHLY_INCOME("monthly_income"),
    MONTHLY_BUDGET("monthly_budget"),
    BUDGET_ALERTS("budget_alerts"),
    LIVE_PORTFOLIO("live_portfolio"),
    DEBTS_OVERVIEW("debts_overview"),
    GOALS_PROGRESS("goals_progress"),
    RECENT_EXPENSES("recent_expenses");

    companion object {
        fun fromKey(key: String): OverviewWidget? {
            return entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
        }

        fun deserialize(raw: String?): List<OverviewWidget> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(",")
                .mapNotNull { fromKey(it) }
                .distinct()
        }

        fun serialize(widgets: List<OverviewWidget>): String {
            return widgets.distinct().joinToString(",") { it.key }
        }
    }
}

enum class AutoLockTimeout(val seconds: Int) {
    IMMEDIATE(0),
    ONE_MINUTE(60),
    FIVE_MINUTES(300);

    companion object {
        fun fromSeconds(seconds: Int?): AutoLockTimeout {
            return entries.firstOrNull { it.seconds == seconds } ?: IMMEDIATE
        }
    }
}

data class UserPreferences(
    val displayCurrency: SupportedCurrency = SupportedCurrency.USD,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val expenseNotificationsEnabled: Boolean = true,
    val themePreset: AppThemePreset = AppThemePreset.OBSIDIAN_MINT,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.MINT,
    val fxRatesPerUsd: Map<String, Double> = SupportedCurrency.entries.associate { it.code to it.fallbackRatePerUsd },
    val enabledOverviewWidgets: List<OverviewWidget> = emptyList(),
    val screenshotProtectionEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val biometricUnlockEnabled: Boolean = true,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val privacyMaskEnabled: Boolean = false,
    val offlineOnlyMode: Boolean = false,
    val privateNotificationsEnabled: Boolean = false,
    val autoHideBalancesOnStartup: Boolean = false,
    val autoStockUpdatesEnabled: Boolean = true,
    val monthlyBackupReminderEnabled: Boolean = false,
    val lastBackupTimestampMillis: Long = 0L,
    val darkSideUnlocked: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DISPLAY_CURRENCY = stringPreferencesKey("display_currency")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val EXPENSE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("expense_notifications_enabled")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val FX_RATES_SERIALIZED = stringPreferencesKey("fx_rates_serialized")
        val OVERVIEW_WIDGETS = stringPreferencesKey("overview_widgets")
        val SCREENSHOT_PROTECTION_ENABLED = booleanPreferencesKey("screenshot_protection_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val AUTO_LOCK_SECONDS = androidx.datastore.preferences.core.intPreferencesKey("auto_lock_seconds")
        val PRIVACY_MASK_ENABLED = booleanPreferencesKey("privacy_mask_enabled")
        val OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")
        val PRIVATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("private_notifications_enabled")
        val AUTO_HIDE_ON_STARTUP = booleanPreferencesKey("auto_hide_on_startup")
        val AUTO_STOCK_UPDATES_ENABLED = booleanPreferencesKey("auto_stock_updates_enabled")
        val MONTHLY_BACKUP_REMINDER = booleanPreferencesKey("monthly_backup_reminder")
        val LAST_BACKUP_TIMESTAMP = androidx.datastore.preferences.core.longPreferencesKey("last_backup_timestamp")
        val DARK_SIDE_UNLOCKED = booleanPreferencesKey("dark_side_unlocked")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val currency = SupportedCurrency.fromCode(prefs[Keys.DISPLAY_CURRENCY] ?: "USD")
        val language = AppLanguage.fromTag(prefs[Keys.LANGUAGE_TAG])
        val notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        val expenseNotificationsEnabled = prefs[Keys.EXPENSE_NOTIFICATIONS_ENABLED] ?: true
        val themePreset = AppThemePreset.fromKey(prefs[Keys.THEME_PRESET])
        val themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]) ?: themePreset.toThemeMode()
        val accentColor = AppAccentColor.fromKey(prefs[Keys.ACCENT_COLOR]) ?: themePreset.toAccentColor()
        val parsedRates = parseRates(prefs[Keys.FX_RATES_SERIALIZED])
        val widgets = OverviewWidget.deserialize(prefs[Keys.OVERVIEW_WIDGETS])
        val screenshotProtection = prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] ?: true
        val appLock = prefs[Keys.APP_LOCK_ENABLED] ?: false
        val biometricUnlock = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: true
        val autoLock = AutoLockTimeout.fromSeconds(prefs[Keys.AUTO_LOCK_SECONDS])
        val privacyMask = prefs[Keys.PRIVACY_MASK_ENABLED] ?: false
        val offlineOnly = prefs[Keys.OFFLINE_ONLY_MODE] ?: false
        val privateNotifications = prefs[Keys.PRIVATE_NOTIFICATIONS_ENABLED] ?: false
        val autoHideStartup = prefs[Keys.AUTO_HIDE_ON_STARTUP] ?: false
        val autoStockUpdates = prefs[Keys.AUTO_STOCK_UPDATES_ENABLED] ?: true
        val backupReminder = prefs[Keys.MONTHLY_BACKUP_REMINDER] ?: false
        val lastBackupMs = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L
        val darkSide = prefs[Keys.DARK_SIDE_UNLOCKED] ?: false
        UserPreferences(
            displayCurrency = currency,
            language = language,
            notificationsEnabled = notificationsEnabled,
            expenseNotificationsEnabled = expenseNotificationsEnabled,
            themePreset = themePreset,
            themeMode = themeMode,
            accentColor = accentColor,
            fxRatesPerUsd = parsedRates,
            enabledOverviewWidgets = widgets,
            screenshotProtectionEnabled = screenshotProtection,
            appLockEnabled = appLock,
            biometricUnlockEnabled = biometricUnlock,
            autoLockTimeout = autoLock,
            privacyMaskEnabled = privacyMask,
            offlineOnlyMode = offlineOnly,
            privateNotificationsEnabled = privateNotifications,
            autoHideBalancesOnStartup = autoHideStartup,
            autoStockUpdatesEnabled = autoStockUpdates,
            monthlyBackupReminderEnabled = backupReminder,
            lastBackupTimestampMillis = lastBackupMs,
            darkSideUnlocked = darkSide
        )
    }

    suspend fun setDisplayCurrency(currency: SupportedCurrency) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISPLAY_CURRENCY] = currency.code
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_TAG] = language.tag
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setExpenseNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXPENSE_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setThemePreset(preset: AppThemePreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.key
            prefs[Keys.THEME_MODE] = preset.toThemeMode().key
            prefs[Keys.ACCENT_COLOR] = preset.toAccentColor().key
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setAccentColor(accent: AppAccentColor) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCENT_COLOR] = accent.key
        }
    }

    suspend fun setScreenshotProtectionEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] = enabled
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_SECONDS] = timeout.seconds
        }
    }

    suspend fun setPrivacyMaskEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRIVACY_MASK_ENABLED] = enabled
        }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OFFLINE_ONLY_MODE] = enabled
        }
    }

    suspend fun setPrivateNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRIVATE_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setAutoHideBalancesOnStartup(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_HIDE_ON_STARTUP] = enabled
        }
    }

    suspend fun setAutoStockUpdatesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_STOCK_UPDATES_ENABLED] = enabled
        }
    }

    suspend fun setMonthlyBackupReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BACKUP_REMINDER] = enabled
        }
    }

    suspend fun setLastBackupTimestampMillis(timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = timestampMillis
        }
    }

    suspend fun setDarkSideUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_SIDE_UNLOCKED] = unlocked
        }
    }

    suspend fun toggleOverviewWidget(widget: OverviewWidget) {
        context.dataStore.edit { prefs ->
            val current = OverviewWidget.deserialize(prefs[Keys.OVERVIEW_WIDGETS]).toMutableList()
            if (current.contains(widget)) {
                current.remove(widget)
            } else {
                current.add(widget)
            }
            prefs[Keys.OVERVIEW_WIDGETS] = OverviewWidget.serialize(current)
        }
    }

    suspend fun clearOverviewWidgets() {
        context.dataStore.edit { prefs ->
            prefs[Keys.OVERVIEW_WIDGETS] = ""
        }
    }

    suspend fun updateFxRates(ratesPerUsd: Map<String, Double>) {
        context.dataStore.edit { prefs ->
            val serialized = ratesPerUsd.entries.joinToString(";") { "${it.key}:${it.value}" }
            prefs[Keys.FX_RATES_SERIALIZED] = serialized
        }
    }

    private fun parseRates(serialized: String?): Map<String, Double> {
        val base = SupportedCurrency.entries.associate { it.code to it.fallbackRatePerUsd }.toMutableMap()
        if (serialized.isNullOrBlank()) return base
        serialized.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val code = parts[0].trim().uppercase()
                val rate = parts[1].toDoubleOrNull()
                if (rate != null && rate > 0.0) {
                    base[code] = rate
                }
            }
        }
        base["USD"] = 1.0
        return base
    }
}
