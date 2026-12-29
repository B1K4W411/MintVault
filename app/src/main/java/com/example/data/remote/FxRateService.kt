package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class FxHistoryRange(val label: String, val daysBack: Int, val yahooRange: String) {
    ONE_WEEK("1W", 7, "5d"),
    ONE_MONTH("1M", 30, "1mo"),
    THREE_MONTHS("3M", 90, "3mo"),
    SIX_MONTHS("6M", 180, "6mo"),
    ONE_YEAR("1Y", 365, "1y")
}

data class FxHistoryPoint(
    val dateIso: String,
    val rate: Double
)

data class FxConversionSnapshot(
    val fromCode: String,
    val toCode: String,
    val liveRate: Double,
    val liveDateIso: String,
    val sourceLabel: String,
    val rangePoints: List<FxHistoryPoint>,
    val rangeMin: Double,
    val rangeMax: Double,
    val rangeAvg: Double,
    val rangeChangePercent: Double
)

data class FxHistoricalDateQuote(
    val fromCode: String,
    val toCode: String,
    val requestedDateIso: String,
    val actualDateIso: String,
    val historicalRate: Double,
    val sourceLabel: String
)

/**
 * Online-only currency conversion & historical exchange rate lookup service.
 * Uses ECB reference rates via Frankfurter (no API key required) with automatic
 * fallback to Yahoo Finance chart history for non-ECB currency pairs.
 * Strictly blocked whenever Offline Only Mode is active.
 */
class FxRateService(
    private val yahooApi: YahooFinanceApi,
    private val isOfflineModeEnabled: () -> Boolean
) {
    private val client = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS, ConnectionSpec.MODERN_TLS))
        .addInterceptor { chain ->
            if (isOfflineModeEnabled()) {
                throw IOException("Offline Only Mode is active — live currency conversion is disabled.")
            }
            val request = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("User-Agent", "MintVault/1.0.0.4 (Android)")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveAndHistory(
        fromCode: String,
        toCode: String,
        range: FxHistoryRange
    ): FxConversionSnapshot = withContext(Dispatchers.IO) {
        if (isOfflineModeEnabled()) {
            throw IOException("Offline Only Mode is active — turn it off in Privacy Dashboard to convert online.")
        }
        val cleanFrom = fromCode.uppercase(Locale.US)
        val cleanTo = toCode.uppercase(Locale.US)
        if (cleanFrom == cleanTo) {
            val today = isoFormat().format(Date())
            return@withContext FxConversionSnapshot(
                fromCode = cleanFrom,
                toCode = cleanTo,
                liveRate = 1.0,
                liveDateIso = today,
                sourceLabel = "Identity",
                rangePoints = listOf(FxHistoryPoint(today, 1.0)),
                rangeMin = 1.0,
                rangeMax = 1.0,
                rangeAvg = 1.0,
                rangeChangePercent = 0.0
            )
        }

        // Primary: Frankfurter (ECB daily rates + clean date ranges)
        val frankfurter = runCatching {
            val endCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            val startCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                add(Calendar.DAY_OF_YEAR, -range.daysBack)
            }
            val fmt = isoFormat()
            val startStr = fmt.format(startCal.time)
            val endStr = fmt.format(endCal.time)
            val url = "https://api.frankfurter.app/$startStr..$endStr?from=$cleanFrom&to=$cleanTo"
            val json = fetchJson(url)
            val ratesObj = json.getJSONObject("rates")
            val points = mutableListOf<FxHistoryPoint>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val dayObj = ratesObj.optJSONObject(dateKey)
                val value = dayObj?.optDouble(cleanTo, Double.NaN) ?: Double.NaN
                if (!value.isNaN() && value > 0.0) {
                    points.add(FxHistoryPoint(dateKey, value))
                }
            }
            points.sortBy { it.dateIso }
            if (points.isEmpty()) error("No ECB rate points returned")

            // Latest quote
            val latestJson = runCatching {
                fetchJson("https://api.frankfurter.app/latest?from=$cleanFrom&to=$cleanTo")
            }.getOrNull()
            val latestDate = latestJson?.optString("date").takeIf { !it.isNullOrBlank() } ?: points.last().dateIso
            val latestRate = latestJson?.optJSONObject("rates")?.optDouble(cleanTo, Double.NaN)
                ?.takeIf { !it.isNaN() && it > 0.0 }
                ?: points.last().rate

            buildSnapshot(cleanFrom, cleanTo, latestRate, latestDate, "ECB · Frankfurter", points)
        }.getOrNull()

        if (frankfurter != null) return@withContext frankfurter

        // Fallback: Yahoo Finance FX chart history (covers additional global pairs)
        val yahooPair = "$cleanFrom$cleanTo=X"
        val chart = yahooApi.getChartQuote(symbol = yahooPair, interval = "1d", range = range.yahooRange)
        val result = chart.chart?.result?.firstOrNull()
            ?: throw IOException("No live exchange rate available for $cleanFrom → $cleanTo.")
        val timestamps = result.timestamp.orEmpty()
        val closes = result.indicators?.quote?.firstOrNull()?.close.orEmpty()
        val fmt = isoFormat()
        val points = timestamps.zip(closes).mapNotNull { (ts, close) ->
            if (close != null && close > 0.0) {
                FxHistoryPoint(fmt.format(Date(ts * 1000L)), close)
            } else {
                null
            }
        }
        val liveRate = result.meta?.regularMarketPrice?.takeIf { it > 0.0 }
            ?: points.lastOrNull()?.rate
            ?: throw IOException("Unable to read rate for $cleanFrom → $cleanTo.")
        val liveDate = points.lastOrNull()?.dateIso ?: fmt.format(Date())
        buildSnapshot(cleanFrom, cleanTo, liveRate, liveDate, "Yahoo Finance", points.ifEmpty { listOf(FxHistoryPoint(liveDate, liveRate)) })
    }

    suspend fun fetchRateOnDate(
        fromCode: String,
        toCode: String,
        dateMillis: Long
    ): FxHistoricalDateQuote = withContext(Dispatchers.IO) {
        if (isOfflineModeEnabled()) {
            throw IOException("Offline Only Mode is active — turn it off in Privacy Dashboard to look up historical rates.")
        }
        val cleanFrom = fromCode.uppercase(Locale.US)
        val cleanTo = toCode.uppercase(Locale.US)
        val fmt = isoFormat()
        val requestedIso = fmt.format(Date(dateMillis))
        if (cleanFrom == cleanTo) {
            return@withContext FxHistoricalDateQuote(cleanFrom, cleanTo, requestedIso, requestedIso, 1.0, "Identity")
        }

        val frankfurter = runCatching {
            val url = "https://api.frankfurter.app/$requestedIso?from=$cleanFrom&to=$cleanTo"
            val json = fetchJson(url)
            val actualDate = json.optString("date").ifBlank { requestedIso }
            val rate = json.getJSONObject("rates").getDouble(cleanTo)
            FxHistoricalDateQuote(cleanFrom, cleanTo, requestedIso, actualDate, rate, "ECB · Frankfurter")
        }.getOrNull()

        if (frankfurter != null) return@withContext frankfurter

        // Fallback: fetch 5y chart from Yahoo Finance and find the closest date on or before requestedIso
        val chart = yahooApi.getChartQuote(symbol = "$cleanFrom$cleanTo=X", interval = "1d", range = "5y")
        val result = chart.chart?.result?.firstOrNull()
            ?: throw IOException("Historical rate unavailable for $cleanFrom → $cleanTo.")
        val timestamps = result.timestamp.orEmpty()
        val closes = result.indicators?.quote?.firstOrNull()?.close.orEmpty()
        val candidates = timestamps.zip(closes).mapNotNull { (ts, close) ->
            if (close != null && close > 0.0) {
                FxHistoryPoint(fmt.format(Date(ts * 1000L)), close)
            } else {
                null
            }
        }
        val match = candidates.lastOrNull { it.dateIso <= requestedIso }
            ?: candidates.firstOrNull()
            ?: throw IOException("No rate recorded near $requestedIso.")
        FxHistoricalDateQuote(cleanFrom, cleanTo, requestedIso, match.dateIso, match.rate, "Yahoo Finance")
    }

    private fun buildSnapshot(
        fromCode: String,
        toCode: String,
        liveRate: Double,
        liveDateIso: String,
        sourceLabel: String,
        points: List<FxHistoryPoint>
    ): FxConversionSnapshot {
        val values = points.map { it.rate }
        val min = values.minOrNull() ?: liveRate
        val max = values.maxOrNull() ?: liveRate
        val avg = if (values.isNotEmpty()) values.average() else liveRate
        val first = points.firstOrNull()?.rate ?: liveRate
        val pct = if (first > 0.0) ((liveRate - first) / first) * 100.0 else 0.0
        return FxConversionSnapshot(
            fromCode = fromCode,
            toCode = toCode,
            liveRate = liveRate,
            liveDateIso = liveDateIso,
            sourceLabel = sourceLabel,
            rangePoints = points,
            rangeMin = min,
            rangeMax = max,
            rangeAvg = avg,
            rangeChangePercent = pct
        )
    }

    private fun fetchJson(url: String): JSONObject {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            return JSONObject(body)
        }
    }

    private fun isoFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
}
