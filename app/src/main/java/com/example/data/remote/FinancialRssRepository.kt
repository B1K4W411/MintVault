package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class NewsSource(
    val id: String,
    val displayName: String,
    val shortName: String,
    val feedUrl: String
)

data class RssArticle(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val summary: String,
    val link: String,
    val publishedAtMillis: Long
)

data class RssFeedResult(
    val articles: List<RssArticle>,
    val failedSources: List<String>,
    val fetchedAtMillis: Long
)

class FinancialRssRepository(
    private val isOfflineModeEnabled: () -> Boolean
) {
    private val client = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS, ConnectionSpec.MODERN_TLS))
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            if (isOfflineModeEnabled()) {
                throw IOException("Offline Only Mode is active — news requests are blocked.")
            }
            val request = chain.request().newBuilder()
                .header(
                    "User-Agent",
                    "MintVault/1.0.0.4 (Android RSS Reader)"
                )
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchNews(selectedSourceId: String? = null): RssFeedResult = coroutineScope {
        if (isOfflineModeEnabled()) {
            throw IOException("Offline Only Mode is active — turn it off in Privacy Dashboard to load live news.")
        }
        val targets = if (selectedSourceId == null || selectedSourceId == SOURCE_ALL_ID) {
            curatedSources
        } else {
            curatedSources.filter { it.id == selectedSourceId }
        }
        val results = targets.map { source ->
            async(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder().url(source.feedUrl).get().build()
                    client.newCall(req).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code}")
                        }
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) emptyList()
                        else parseFeedXml(body, source).take(12)
                    }
                }.fold(
                    onSuccess = { items -> items to null },
                    onFailure = { _ -> emptyList<RssArticle>() to source.shortName }
                )
            }
        }.awaitAll()

        val allArticles = results.flatMap { it.first }
            .distinctBy { it.link.ifBlank { it.title } }
            .sortedByDescending { it.publishedAtMillis }
        val failed = results.mapNotNull { it.second }

        RssFeedResult(
            articles = allArticles,
            failedSources = failed,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    companion object {
        const val SOURCE_ALL_ID = "all"

        val curatedSources: List<NewsSource> = listOf(
            NewsSource("bloomberg", "Bloomberg Markets", "Bloomberg", "https://feeds.bloomberg.com/markets/news.rss"),
            NewsSource("wsj", "Wall Street Journal", "WSJ", "https://feeds.a.dj.com/rss/RSSMarketsMain.xml"),
            NewsSource("nytimes", "The New York Times", "NY Times", "https://rss.nytimes.com/services/xml/rss/nyt/Business.xml"),
            NewsSource("brusselstimes", "The Brussels Times", "Brussels Times", "https://www.brusselstimes.com/feed"),
            NewsSource("ft", "Financial Times", "FT", "https://www.ft.com/rss/home"),
            NewsSource("cnbc", "CNBC Finance", "CNBC", "https://www.cnbc.com/id/10000664/device/rss/rss.html"),
            NewsSource("marketwatch", "MarketWatch", "MarketWatch", "https://feeds.content.dowjones.io/public/rss/mw_topstories"),
            NewsSource("bbc", "BBC Business", "BBC", "https://feeds.bbci.co.uk/news/business/rss.xml"),
            NewsSource("economist", "The Economist", "Economist", "https://www.economist.com/finance-and-economics/rss.xml"),
            NewsSource("yahoo", "Yahoo Finance", "Yahoo", "https://finance.yahoo.com/news/rssindex")
        )

        /**
         * Safely parses RSS 2.0 and Atom XML without external entity resolution or DTD expansion.
         */
        internal fun parseFeedXml(xml: String, source: NewsSource): List<RssArticle> {
            val sanitizedXml = xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
            val factory = XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
                isValidating = false
                runCatching { setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(sanitizedXml))

            val articles = mutableListOf<RssArticle>()
            var inItem = false
            var title = ""
            var summary = ""
            var link = ""
            var pubDateRaw = ""

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name?.lowercase(Locale.US).orEmpty()
                        if (tag == "item" || tag == "entry") {
                            inItem = true
                            title = ""
                            summary = ""
                            link = ""
                            pubDateRaw = ""
                        } else if (inItem) {
                            when (tag) {
                                "title" -> title = readTextSafely(parser)
                                "description", "summary", "content:encoded", "content" -> {
                                    if (summary.isBlank()) {
                                        summary = readTextSafely(parser)
                                    }
                                }
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    val text = if (!href.isNullOrBlank()) href else readTextSafely(parser)
                                    if (link.isBlank()) {
                                        link = validateSafeHttpUrl(text) ?: ""
                                    }
                                }
                                "pubdate", "published", "updated", "dc:date" -> {
                                    if (pubDateRaw.isBlank()) {
                                        pubDateRaw = readTextSafely(parser)
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name?.lowercase(Locale.US).orEmpty()
                        if ((tag == "item" || tag == "entry") && inItem) {
                            val cleanTitle = stripHtmlAndEntities(title).trim()
                            val cleanSummary = stripHtmlAndEntities(summary).trim().take(240)
                            val safeLink = validateSafeHttpUrl(link)
                            if (cleanTitle.isNotBlank() && safeLink != null) {
                                articles.add(
                                    RssArticle(
                                        id = "${source.id}_${safeLink.hashCode()}",
                                        sourceId = source.id,
                                        sourceName = source.shortName,
                                        title = cleanTitle,
                                        summary = cleanSummary,
                                        link = safeLink,
                                        publishedAtMillis = parseDateMillis(pubDateRaw)
                                    )
                                )
                            }
                            inItem = false
                        }
                    }
                }
                eventType = parser.next()
            }
            return articles
        }

        private fun readTextSafely(parser: XmlPullParser): String {
            return runCatching {
                val sb = StringBuilder()
                var depth = 1
                while (depth > 0) {
                    when (parser.next()) {
                        XmlPullParser.TEXT, XmlPullParser.CDSECT -> sb.append(parser.text.orEmpty())
                        XmlPullParser.START_TAG -> depth++
                        XmlPullParser.END_TAG -> depth--
                        XmlPullParser.END_DOCUMENT -> break
                    }
                }
                sb.toString()
            }.getOrDefault("")
        }

        internal fun validateSafeHttpUrl(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            return runCatching {
                val uri = URI(trimmed)
                val scheme = uri.scheme?.lowercase(Locale.US)
                val host = uri.host
                if ((scheme == "https" || scheme == "http") && !host.isNullOrBlank()) {
                    trimmed
                } else {
                    null
                }
            }.getOrNull()
        }

        internal fun stripHtmlAndEntities(raw: String): String {
            if (raw.isBlank()) return ""
            val noTags = raw.replace(Regex("<[^>]*>"), " ")
            return noTags
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace(Regex("&#(\\d+);")) { m ->
                    m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
                }
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private val datePatterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )

        private fun parseDateMillis(raw: String): Long {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return 0L
            for (pattern in datePatterns) {
                val parsed = runCatching {
                    val sdf = SimpleDateFormat(pattern, Locale.US)
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                    sdf.parse(trimmed)?.time
                }.getOrNull()
                if (parsed != null && parsed > 0L) return parsed
            }
            return 0L
        }
    }
}
