package com.example.geckominibrowser

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Xml
import org.json.JSONArray
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object NewsRepository {

    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Loads and parses the RSS feed in a worker thread.
     * The callback always runs on the main thread.
     */
    fun fetchNews(feedUrl: String, callback: (List<NewsItem>?, String?) -> Unit) {
        Thread {
            var items: List<NewsItem>? = null
            var error: String? = null
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
                    )
                    setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
                    setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                }
                val code = connection.responseCode
                if (code in 200..299) {
                    connection.inputStream.use { stream -> items = parse(stream) }
                } else {
                    error = "HTTP $code"
                }
            } catch (t: Throwable) {
                error = t.message ?: "Falha de rede"
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Throwable) {
                }
            }
            mainHandler.post { callback(items, error) }
        }.start()
    }

    fun parse(stream: InputStream): List<NewsItem> {
        val items = mutableListOf<NewsItem>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, null)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val item = parseItem(parser)
                if (item != null) items.add(item)
            }
            event = parser.next()
        }
        return items
    }

    private fun parseItem(parser: XmlPullParser): NewsItem? {
        var title = ""
        var link = ""
        var pubDate = ""
        var source = ""
        var imageUrl: String? = null

        var event = parser.next()
        while (!(event == XmlPullParser.END_TAG && parser.name == "item")) {
            if (event == XmlPullParser.END_DOCUMENT) break
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "title" -> title = parser.nextText().trim()
                    "link" -> link = parser.nextText().trim()
                    "pubDate" -> pubDate = parser.nextText().trim()
                    "source" -> source = parser.nextText().trim()
                    "description" -> {
                        val html = parser.nextText()
                        if (imageUrl == null) imageUrl = extractImage(html)
                    }
                    "media:content", "enclosure", "media:thumbnail" -> {
                        val url = parser.getAttributeValue(null, "url")
                        if (!url.isNullOrBlank() && imageUrl == null) imageUrl = url
                    }
                }
            }
            event = parser.next()
        }
        if (title.isBlank() || link.isBlank()) return null
        if (source.isBlank()) {
            source = try {
                val host = Uri.parse(link).host ?: ""
                host.removePrefix("www.")
            } catch (_: Throwable) {
                ""
            }
        }
        return NewsItem(
            title = title,
            link = link,
            source = source,
            pubDate = pubDate,
            imageUrl = imageUrl
        )
    }

    private val imageRegex = Regex("<img[^>]+src=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    private fun extractImage(html: String): String? {
        val match = imageRegex.find(html) ?: return null
        val url = match.groupValues.getOrNull(1)?.replace("&amp;", "&")?.trim()
        return url?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    private fun cacheKey(sourceId: String, categoryId: String) = "${sourceId}_$categoryId"

    fun loadCache(context: Context, sourceId: String, categoryId: String): List<NewsItem> {
        val raw = Prefs.get(context).getString(PrefsKeys.NEWS_CACHE_PREFIX + cacheKey(sourceId, categoryId), null)
            ?: return emptyList()
        val result = mutableListOf<NewsItem>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.let { NewsItem.fromJson(it)?.let(result::add) }
            }
        } catch (_: Throwable) {
            return emptyList()
        }
        return result
    }

    fun saveCache(context: Context, sourceId: String, categoryId: String, items: List<NewsItem>) {
        val array = JSONArray()
        for (item in items.take(80)) array.put(item.toJson())
        Prefs.get(context).edit()
            .putString(PrefsKeys.NEWS_CACHE_PREFIX + cacheKey(sourceId, categoryId), array.toString())
            .putLong(PrefsKeys.NEWS_CACHE_TIME_PREFIX + cacheKey(sourceId, categoryId), System.currentTimeMillis())
            .apply()
    }

    fun lastUpdated(context: Context, sourceId: String, categoryId: String): Long =
        Prefs.get(context).getLong(PrefsKeys.NEWS_CACHE_TIME_PREFIX + cacheKey(sourceId, categoryId), 0L)

    fun clearCache(context: Context) {
        val prefs = Prefs.get(context)
        val editor = prefs.edit()
        for (key in prefs.all.keys.toList()) {
            if (key.startsWith(PrefsKeys.NEWS_CACHE_PREFIX) || key.startsWith(PrefsKeys.NEWS_CACHE_TIME_PREFIX)) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun shouldRefresh(context: Context, sourceId: String, categoryId: String, hasCache: Boolean): Boolean {
        if (!hasCache) return true
        val mode = Prefs.get(context).getString(PrefsKeys.NEWS_REFRESH, "60") ?: "60"
        if (mode == "start") return true
        if (mode == "never") return false
        val minutes = mode.toLongOrNull() ?: 60L
        val age = System.currentTimeMillis() - lastUpdated(context, sourceId, categoryId)
        return age > minutes * 60_000L
    }

    fun suggest(query: String, callback: (List<String>) -> Unit) {
        if (query.isBlank()) {
            callback(emptyList())
            return
        }
        Thread {
            var result: List<String> = emptyList()
            var connection: HttpURLConnection? = null
            try {
                val url = "https://suggestqueries.google.com/complete/search?client=firefox&q=" +
                    Uri.encode(query)
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "Mozilla/5.0 GeckoMiniBrowser/1.2")
                }
                if (connection.responseCode in 200..299) {
                    connection.inputStream.use { stream ->
                        result = parseSuggestions(stream)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Throwable) {
                }
            }
            mainHandler.post { callback(result) }
        }.start()
    }

    private fun parseSuggestions(stream: InputStream): List<String> {
        val text = stream.bufferedReader().use { it.readText() }
        val list = mutableListOf<String>()
        try {
            val array = JSONArray(text)
            val suggestions = array.optJSONArray(1) ?: return emptyList()
            for (i in 0 until suggestions.length()) {
                val s = suggestions.optString(i)
                if (s.isNotBlank()) list.add(s)
            }
        } catch (_: Throwable) {
            return emptyList()
        }
        return list
    }
}
