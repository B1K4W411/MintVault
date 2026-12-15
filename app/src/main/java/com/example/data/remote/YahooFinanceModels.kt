package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
    val chart: YahooChartPayload?
)

@JsonClass(generateAdapter = true)
data class YahooChartPayload(
    val result: List<YahooChartResult>?,
    val error: YahooChartError?
)

@JsonClass(generateAdapter = true)
data class YahooChartError(
    val code: String?,
    val description: String?
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
    val meta: YahooChartMeta?,
    val timestamp: List<Long>?,
    val indicators: YahooChartIndicators?
)

@JsonClass(generateAdapter = true)
data class YahooChartMeta(
    val symbol: String?,
    val currency: String?,
    val exchangeName: String?,
    val shortName: String?,
    val longName: String?,
    val regularMarketPrice: Double?,
    val chartPreviousClose: Double?,
    val previousClose: Double?
)

@JsonClass(generateAdapter = true)
data class YahooChartIndicators(
    val quote: List<YahooQuoteIndicator>?
)

@JsonClass(generateAdapter = true)
data class YahooQuoteIndicator(
    val close: List<Double?>?
)

@JsonClass(generateAdapter = true)
data class YahooSearchResponse(
    val quotes: List<YahooSearchQuote>?
)

@JsonClass(generateAdapter = true)
data class YahooSearchQuote(
    val symbol: String?,
    val shortname: String?,
    val longname: String?,
    val quoteType: String?,
    val exchDisp: String?
)
