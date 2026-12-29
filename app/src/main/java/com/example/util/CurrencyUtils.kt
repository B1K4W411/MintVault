package com.example.util

import com.example.data.preferences.SupportedCurrency
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyUtils {

    fun toDisplay(
        usdAmount: Double,
        displayCurrency: SupportedCurrency,
        ratesPerUsd: Map<String, Double>
    ): Double {
        if (displayCurrency == SupportedCurrency.USD) return usdAmount
        val rate = ratesPerUsd[displayCurrency.code] ?: displayCurrency.fallbackRatePerUsd
        return usdAmount * rate
    }

    fun toUsd(
        displayAmount: Double,
        displayCurrency: SupportedCurrency,
        ratesPerUsd: Map<String, Double>
    ): Double {
        if (displayCurrency == SupportedCurrency.USD) return displayAmount
        val rate = ratesPerUsd[displayCurrency.code] ?: displayCurrency.fallbackRatePerUsd
        return if (rate > 0.0) displayAmount / rate else displayAmount
    }

    fun nativeToUsd(
        nativeAmount: Double,
        nativeCurrency: String,
        ratesPerUsd: Map<String, Double>
    ): Double {
        // Yahoo Finance reports London Stock Exchange quotes in GBp (pence)
        val normalizedCurrency = if (nativeCurrency == "GBp") "GBP" else nativeCurrency.uppercase()
        val normalizedAmount = if (nativeCurrency == "GBp") nativeAmount / 100.0 else nativeAmount
        if (normalizedCurrency == "USD") return normalizedAmount
        val ratePerUsd = ratesPerUsd[normalizedCurrency]
            ?: SupportedCurrency.entries.firstOrNull { it.code == normalizedCurrency }?.fallbackRatePerUsd
            ?: 1.0
        return if (ratePerUsd > 0.0) normalizedAmount / ratePerUsd else normalizedAmount
    }

    fun usdToNative(
        usdAmount: Double,
        nativeCurrency: String,
        ratesPerUsd: Map<String, Double>
    ): Double {
        val normalizedCurrency = if (nativeCurrency == "GBp") "GBP" else nativeCurrency.uppercase()
        if (normalizedCurrency == "USD") return usdAmount
        val ratePerUsd = ratesPerUsd[normalizedCurrency]
            ?: SupportedCurrency.fromCodeOrNull(normalizedCurrency)?.fallbackRatePerUsd
            ?: 1.0
        return usdAmount * ratePerUsd
    }

    fun formatMoney(
        amountInDisplayCurrency: Double,
        currency: SupportedCurrency,
        showDecimals: Boolean = !currency.zeroDecimals,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (showDecimals) 2 else 0
            maximumFractionDigits = if (showDecimals) 2 else 0
        }
        val absFormatted = formatter.format(abs(amountInDisplayCurrency))
        val sign = when {
            amountInDisplayCurrency < -0.004 -> "-"
            includeSign && amountInDisplayCurrency > 0.004 -> "+"
            else -> ""
        }
        return "$sign${currency.symbol}$absFormatted"
    }

    fun formatCompactMoney(
        amountInDisplayCurrency: Double,
        currency: SupportedCurrency,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val absVal = abs(amountInDisplayCurrency)
        if (absVal < 1_000_000.0) {
            return formatMoney(
                amountInDisplayCurrency = amountInDisplayCurrency,
                currency = currency,
                showDecimals = !currency.zeroDecimals && absVal < 10_000.0,
                includeSign = includeSign,
                locale = locale
            )
        }
        val (divisor, suffix) = if (absVal >= 1_000_000_000.0) {
            1_000_000_000.0 to "B"
        } else {
            1_000_000.0 to "M"
        }
        val scaled = absVal / divisor
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = if (scaled >= 100.0) 1 else 2
        }
        val numPart = formatter.format(scaled)
        val sign = when {
            amountInDisplayCurrency < -0.004 -> "-"
            includeSign && amountInDisplayCurrency > 0.004 -> "+"
            else -> ""
        }
        return "$sign${currency.symbol}$numPart$suffix"
    }

    fun formatUsdAsDisplay(
        usdAmount: Double,
        displayCurrency: SupportedCurrency,
        ratesPerUsd: Map<String, Double>,
        showDecimals: Boolean = !displayCurrency.zeroDecimals,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val converted = toDisplay(usdAmount, displayCurrency, ratesPerUsd)
        return formatMoney(converted, displayCurrency, showDecimals, includeSign, locale)
    }

    fun formatUsdAsCompactDisplay(
        usdAmount: Double,
        displayCurrency: SupportedCurrency,
        ratesPerUsd: Map<String, Double>,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val converted = toDisplay(usdAmount, displayCurrency, ratesPerUsd)
        return formatCompactMoney(converted, displayCurrency, includeSign, locale)
    }

    fun formatNativeMoney(
        amount: Double,
        currencyCode: String,
        showDecimals: Boolean? = null,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val normalized = if (currencyCode == "GBp") "GBP" else currencyCode.uppercase()
        val adjustedAmount = if (currencyCode == "GBp") amount / 100.0 else amount
        val known = SupportedCurrency.fromCodeOrNull(normalized)
        if (known != null) {
            return formatMoney(
                amountInDisplayCurrency = adjustedAmount,
                currency = known,
                showDecimals = showDecimals ?: !known.zeroDecimals,
                includeSign = includeSign,
                locale = locale
            )
        }
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            val decimals = if (showDecimals == false) 0 else 2
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val sign = when {
            adjustedAmount < -0.004 -> "-"
            includeSign && adjustedAmount > 0.004 -> "+"
            else -> ""
        }
        return "$sign$normalized ${formatter.format(abs(adjustedAmount))}"
    }

    fun formatNativePrice(
        amount: Double,
        nativeCurrency: String,
        locale: Locale = Locale.getDefault()
    ): String {
        val displayAmount = if (nativeCurrency == "GBp") amount / 100.0 else amount
        val known = SupportedCurrency.fromCodeOrNull(if (nativeCurrency == "GBp") "GBP" else nativeCurrency)
        val symbol = known?.symbol ?: "$nativeCurrency "
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            val decimals = if (known?.zeroDecimals == true) 0 else 2
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return "$symbol${formatter.format(displayAmount)}"
    }

    fun formatPercent(
        value: Double,
        includeSign: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val sign = when {
            value < -0.005 -> "-"
            includeSign && value > 0.005 -> "+"
            else -> ""
        }
        return String.format(locale, "%s%.2f%%", sign, abs(value))
    }

    fun maskIfPrivate(formatted: String, isPrivate: Boolean): String {
        return if (isPrivate) "••••••" else formatted
    }
}

object DateUtils {
    fun currentMonthBoundsMillis(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        return start to end
    }

    fun dateKeyForMillis(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun formatShortDate(millis: Long, locale: Locale = Locale.getDefault()): String {
        return SimpleDateFormat("MMM d", locale).format(Date(millis))
    }

    fun formatExactDate(millis: Long, locale: Locale = Locale.getDefault()): String {
        return SimpleDateFormat("EEE, MMM d, yyyy", locale).format(Date(millis))
    }

    fun formatMonthYear(
        millis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault()
    ): String {
        return SimpleDateFormat("MMMM yyyy", locale).format(Date(millis))
    }

    fun formatTimeAgo(millis: Long, locale: Locale = Locale.getDefault()): String {
        if (millis <= 0L) return "—"
        val diffSeconds = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60 -> "< 1m"
            diffSeconds < 3600 -> "${diffSeconds / 60}m"
            diffSeconds < 86400 -> "${diffSeconds / 3600}h"
            else -> formatShortDate(millis, locale)
        }
    }

    fun currentDayOfMonth(nowMillis: Long = System.currentTimeMillis()): Int {
        return Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_MONTH)
    }

    fun daysInCurrentMonth(nowMillis: Long = System.currentTimeMillis()): Int {
        return Calendar.getInstance().apply { timeInMillis = nowMillis }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}
