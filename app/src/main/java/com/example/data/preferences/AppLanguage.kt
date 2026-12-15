package com.example.data.preferences

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
    override fun getAssets(): AssetManager = localizedResources.assets
}

enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isEuropean: Boolean
) {
    SYSTEM("system", "System Default", "System Default", false),
    EN("en", "English", "English", true),
    DE("de", "Deutsch", "German", true),
    FR("fr", "Français", "French", true),
    ES("es", "Español", "Spanish", true),
    IT("it", "Italiano", "Italian", true),
    NL("nl", "Nederlands", "Dutch", true),
    PT("pt", "Português", "Portuguese", true),
    PL("pl", "Polski", "Polish", true),
    SV("sv", "Svenska", "Swedish", true),
    DA("da", "Dansk", "Danish", true),
    FI("fi", "Suomi", "Finnish", true),
    NB("nb", "Norsk", "Norwegian", true),
    CS("cs", "Čeština", "Czech", true),
    SK("sk", "Slovenčina", "Slovak", true),
    HU("hu", "Magyar", "Hungarian", true),
    RO("ro", "Română", "Romanian", true),
    BG("bg", "Български", "Bulgarian", true),
    EL("el", "Ελληνικά", "Greek", true),
    HR("hr", "Hrvatski", "Croatian", true),
    SL("sl", "Slovenščina", "Slovenian", true),
    ET("et", "Eesti", "Estonian", true),
    LV("lv", "Latviešu", "Latvian", true),
    LT("lt", "Lietuvių", "Lithuanian", true),
    MT("mt", "Malti", "Maltese", true),
    GA("ga", "Gaeilge", "Irish", true),
    JA("ja", "日本語", "Japanese", false);

    fun resolveLocale(systemLocale: Locale = getDeviceSystemLocale()): Locale {
        return if (this == SYSTEM) {
            systemLocale
        } else {
            Locale.forLanguageTag(tag)
        }
    }

    fun createLocalizedContext(baseContext: Context): Context {
        val targetLocale = resolveLocale()
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
        val configContext = baseContext.createConfigurationContext(config)
        return LocalizedContextWrapper(baseContext, configContext.resources)
    }

    companion object {
        fun getDeviceSystemLocale(): Locale {
            val locales = Resources.getSystem().configuration.locales
            return if (!locales.isEmpty) locales[0] else Locale.getDefault()
        }

        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return SYSTEM
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: SYSTEM
        }
    }
}
