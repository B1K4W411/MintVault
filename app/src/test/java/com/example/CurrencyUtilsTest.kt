package com.example

import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AutoLockTimeout
import com.example.data.preferences.SupportedCurrency
import com.example.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CurrencyUtilsTest {

    private val sampleRates = mapOf(
        "USD" to 1.0,
        "EUR" to 0.90,
        "GBP" to 0.80,
        "JPY" to 150.0
    )

    @Test
    fun `usd converts cleanly to eur and back`() {
        val eur = CurrencyUtils.toDisplay(100.0, SupportedCurrency.EUR, sampleRates)
        assertEquals(90.0, eur, 0.001)
        val backToUsd = CurrencyUtils.toUsd(eur, SupportedCurrency.EUR, sampleRates)
        assertEquals(100.0, backToUsd, 0.001)
    }

    @Test
    fun `lse pence currency GBp converts properly to usd`() {
        // 8000 GBp = 80 GBP = 100 USD at 0.80 GBP/USD
        val usd = CurrencyUtils.nativeToUsd(8000.0, "GBp", sampleRates)
        assertEquals(100.0, usd, 0.001)
    }

    @Test
    fun `formatMoney includes sign and currency symbol`() {
        val formatted = CurrencyUtils.formatMoney(1250.5, SupportedCurrency.USD, includeSign = true, locale = Locale.US)
        assertEquals("+$1,250.50", formatted)
        val negFormatted = CurrencyUtils.formatMoney(-42.0, SupportedCurrency.EUR, locale = Locale.US)
        assertEquals("-€42.00", negFormatted)
    }

    @Test
    fun `formatMoney adapts separators for european locales`() {
        val deFormatted = CurrencyUtils.formatMoney(1250.5, SupportedCurrency.EUR, locale = Locale.GERMANY)
        assertEquals("€1.250,50", deFormatted)
    }

    @Test
    fun `app language supports all 24 official eu languages plus system default`() {
        val expectedEuTags = setOf(
            "bg", "hr", "cs", "da", "nl", "en", "et", "fi", "fr", "de", "el", "hu",
            "ga", "it", "lv", "lt", "mt", "pl", "pt", "ro", "sk", "sl", "es", "sv"
        )
        val europeanTags = AppLanguage.entries.filter { it.isEuropean }.map { it.tag }.toSet()
        assertTrue(europeanTags.containsAll(expectedEuTags))
        assertEquals(Locale.FRENCH, AppLanguage.SYSTEM.resolveLocale(Locale.FRENCH))
        assertEquals(Locale.forLanguageTag("el"), AppLanguage.EL.resolveLocale(Locale.US))
    }

    @Test
    fun `formatCompactMoney shortens millions and billions cleanly`() {
        assertEquals("$1.5M", CurrencyUtils.formatCompactMoney(1_500_000.0, SupportedCurrency.USD, locale = Locale.US))
        assertEquals("-$2.35B", CurrencyUtils.formatCompactMoney(-2_350_000_000.0, SupportedCurrency.USD, locale = Locale.US))
        assertEquals("€1,5M", CurrencyUtils.formatCompactMoney(1_500_000.0, SupportedCurrency.EUR, locale = Locale.GERMANY))
        assertEquals("$950,000", CurrencyUtils.formatCompactMoney(950_000.0, SupportedCurrency.USD, locale = Locale.US))
    }

    @Test
    fun `travel currencies convert and format properly`() {
        val rates = sampleRates + mapOf("CHF" to 0.88, "THB" to 34.5, "KRW" to 1390.0)
        val usdFromChf = CurrencyUtils.nativeToUsd(880.0, "CHF", rates)
        assertEquals(1000.0, usdFromChf, 0.001)
        assertEquals(880.0, CurrencyUtils.usdToNative(1000.0, "CHF", rates), 0.001)
        assertEquals("₩139,000", CurrencyUtils.formatNativeMoney(139000.0, "KRW", locale = Locale.US))
        assertEquals("฿3,450.00", CurrencyUtils.formatNativeMoney(3450.0, "THB", locale = Locale.US))
    }

    @Test
    fun `privacy masking hides sensitive formatted amounts and auto-lock maps cleanly`() {
        assertEquals("••••••", CurrencyUtils.maskIfPrivate("$12,345.67", true))
        assertEquals("$12,345.67", CurrencyUtils.maskIfPrivate("$12,345.67", false))
        assertEquals(AutoLockTimeout.IMMEDIATE, AutoLockTimeout.fromSeconds(0))
        assertEquals(AutoLockTimeout.ONE_MINUTE, AutoLockTimeout.fromSeconds(60))
        assertEquals(AutoLockTimeout.FIVE_MINUTES, AutoLockTimeout.fromSeconds(300))
    }
}
