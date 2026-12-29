package com.example.data.repository

import com.example.data.local.MintVaultDatabase
import com.example.data.local.StockHoldingEntity
import com.example.data.preferences.SupportedCurrency
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.YahooFinanceApi
import com.example.data.remote.YahooSearchQuote
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

data class LiveQuoteResult(
    val symbol: String,
    val companyName: String,
    val currency: String,
    val regularMarketPrice: Double,
    val previousClose: Double,
    val sparklineCloses: List<Double>
)

data class TickerSearchResult(
    val symbol: String,
    val name: String,
    val exchange: String,
    val quoteType: String
)

class PortfolioRepository(
    private val db: MintVaultDatabase,
    private val api: YahooFinanceApi,
    private val prefsRepo: UserPreferencesRepository,
    private val financeRepo: FinanceRepository
) {
    private val holdingDao = db.stockHoldingDao()

    suspend fun searchTickers(query: String): Result<List<TickerSearchResult>> {
        if (prefsRepo.preferencesFlow.first().offlineOnlyMode) {
            return Result.success(emptyList())
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return runCatching {
            val response = api.searchSymbols(trimmed)
            response.quotes.orEmpty()
                .filter { !it.symbol.isNullOrBlank() }
                .filter { quote ->
                    val type = quote.quoteType?.uppercase() ?: ""
                    type in setOf("EQUITY", "ETF", "MUTUALFUND", "CRYPTOCURRENCY", "INDEX", "")
                }
                .map { quote: YahooSearchQuote ->
                    TickerSearchResult(
                        symbol = quote.symbol.orEmpty(),
                        name = quote.shortname ?: quote.longname ?: quote.symbol.orEmpty(),
                        exchange = quote.exchDisp ?: "",
                        quoteType = quote.quoteType ?: "EQUITY"
                    )
                }
        }
    }

    suspend fun fetchLiveQuote(symbol: String): Result<LiveQuoteResult> {
        val cleanSymbol = symbol.trim().uppercase()
        return runCatching {
            val response = api.getChartQuote(symbol = cleanSymbol, interval = "1d", range = "1mo")
            val payload = response.chart
            val error = payload?.error
            if (error != null) {
                throw IllegalStateException(error.description ?: "Ticker $cleanSymbol not found")
            }
            val result = payload?.result?.firstOrNull()
                ?: throw IllegalStateException("No market data returned for $cleanSymbol")
            val meta = result.meta
                ?: throw IllegalStateException("Missing quote metadata for $cleanSymbol")

            val closes = result.indicators?.quote?.firstOrNull()?.close
                ?.filterNotNull()
                ?.filter { it > 0.0 }
                .orEmpty()

            val livePrice = meta.regularMarketPrice
                ?: closes.lastOrNull()
                ?: throw IllegalStateException("Price unavailable for $cleanSymbol")

            val prevClose = meta.previousClose
                ?: meta.chartPreviousClose
                ?: closes.dropLast(1).lastOrNull()
                ?: livePrice

            val name = meta.shortName?.takeIf { it.isNotBlank() }
                ?: meta.longName?.takeIf { it.isNotBlank() }
                ?: cleanSymbol

            LiveQuoteResult(
                symbol = meta.symbol ?: cleanSymbol,
                companyName = name,
                currency = meta.currency ?: "USD",
                regularMarketPrice = livePrice,
                previousClose = prevClose,
                sparklineCloses = if (closes.isNotEmpty()) closes else listOf(prevClose, livePrice)
            )
        }
    }

    suspend fun addOrUpdateHolding(
        symbol: String,
        shares: Double,
        averageCostBasisNative: Double,
        fallbackCompanyName: String? = null
    ): Result<StockHoldingEntity> {
        val cleanSymbol = symbol.trim().uppercase()
        val quoteResult = fetchLiveQuote(cleanSymbol)
        val quote = quoteResult.getOrNull()

        val existing = holdingDao.getBySymbol(cleanSymbol)
        val now = System.currentTimeMillis()
        val entity = if (quote != null) {
            StockHoldingEntity(
                id = existing?.id ?: 0L,
                symbol = quote.symbol,
                companyName = quote.companyName,
                shares = shares,
                averageCostBasisNative = averageCostBasisNative,
                nativeCurrency = quote.currency,
                lastPriceNative = quote.regularMarketPrice,
                previousCloseNative = quote.previousClose,
                sparklineClosesCsv = quote.sparklineCloses.joinToString(","),
                lastUpdatedMillis = now
            )
        } else {
            if (existing == null && fallbackCompanyName == null) {
                return Result.failure(
                    quoteResult.exceptionOrNull()
                        ?: IllegalStateException("Could not verify ticker $cleanSymbol")
                )
            }
            StockHoldingEntity(
                id = existing?.id ?: 0L,
                symbol = cleanSymbol,
                companyName = existing?.companyName ?: fallbackCompanyName ?: cleanSymbol,
                shares = shares,
                averageCostBasisNative = averageCostBasisNative,
                nativeCurrency = existing?.nativeCurrency ?: "USD",
                lastPriceNative = existing?.lastPriceNative ?: averageCostBasisNative,
                previousCloseNative = existing?.previousCloseNative ?: averageCostBasisNative,
                sparklineClosesCsv = existing?.sparklineClosesCsv.orEmpty(),
                lastUpdatedMillis = existing?.lastUpdatedMillis ?: 0L
            )
        }

        val id = holdingDao.insert(entity)
        val rates = prefsRepo.preferencesFlow.first().fxRatesPerUsd
        financeRepo.recomputeTodaySnapshot(rates)
        return Result.success(entity.copy(id = if (entity.id == 0L) id else entity.id))
    }

    suspend fun deleteHolding(holdingId: Long) {
        holdingDao.deleteById(holdingId)
        val rates = prefsRepo.preferencesFlow.first().fxRatesPerUsd
        financeRepo.recomputeTodaySnapshot(rates)
    }

    suspend fun updateManualHoldingPrice(
        holding: StockHoldingEntity,
        manualPriceNative: Double,
        currencyCode: String
    ) {
        holdingDao.update(
            holding.copy(
                nativeCurrency = currencyCode,
                lastPriceNative = manualPriceNative.coerceAtLeast(0.0),
                previousCloseNative = if (holding.lastPriceNative > 0.0) holding.lastPriceNative else manualPriceNative,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        )
        val rates = prefsRepo.preferencesFlow.first().fxRatesPerUsd
        financeRepo.recomputeTodaySnapshot(rates)
    }

    suspend fun refreshAllQuotesAndFx(): Result<Int> = coroutineScope {
        val prefs = prefsRepo.preferencesFlow.first()
        if (prefs.offlineOnlyMode) {
            return@coroutineScope Result.failure(
                IllegalStateException("Offline Only Mode is active — using saved prices.")
            )
        }
        val holdings = holdingDao.getAllOnce()
        val currentRates = prefs.fxRatesPerUsd.toMutableMap()

        val fxPairs = SupportedCurrency.entries
            .filter { it != SupportedCurrency.USD }
            .associate { it.code to "${it.code}=X" }

        val fxDeferred = fxPairs.map { (code, fxSymbol) ->
            async {
                val quote = fetchLiveQuote(fxSymbol).getOrNull()
                if (quote != null && quote.regularMarketPrice > 0.0) {
                    code to quote.regularMarketPrice
                } else null
            }
        }

        val holdingDeferred = holdings.map { holding ->
            async {
                val quote = fetchLiveQuote(holding.symbol).getOrNull()
                if (quote != null) {
                    holding.copy(
                        companyName = quote.companyName,
                        nativeCurrency = quote.currency,
                        lastPriceNative = quote.regularMarketPrice,
                        previousCloseNative = quote.previousClose,
                        sparklineClosesCsv = quote.sparklineCloses.joinToString(","),
                        lastUpdatedMillis = System.currentTimeMillis()
                    )
                } else null
            }
        }

        val fxResults = fxDeferred.awaitAll().filterNotNull()
        if (fxResults.isNotEmpty()) {
            fxResults.forEach { (code, rate) ->
                if (rate in 0.0001..100_000.0) {
                    currentRates[code] = rate
                }
            }
            currentRates["USD"] = 1.0
            prefsRepo.updateFxRates(currentRates)
        }

        val updatedHoldings = holdingDeferred.awaitAll().filterNotNull()
        updatedHoldings.forEach { holdingDao.update(it) }

        financeRepo.recomputeTodaySnapshot(currentRates)

        return@coroutineScope if (holdings.isNotEmpty() && updatedHoldings.isEmpty()) {
            Result.failure(IllegalStateException("Unable to reach Yahoo Finance. Showing cached prices."))
        } else {
            Result.success(updatedHoldings.size)
        }
    }
}
