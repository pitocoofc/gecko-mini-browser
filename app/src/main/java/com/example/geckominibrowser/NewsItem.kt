package com.example.geckominibrowser

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NewsItem(
    val title: String,
    val link: String,
    val source: String,
    val pubDate: String,
    val imageUrl: String?
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("link", link)
        put("source", source)
        put("pubDate", pubDate)
        if (imageUrl != null) put("imageUrl", imageUrl)
    }

    fun relativeTime(): String = relativeTime(pubDate)

    companion object {
        fun fromJson(o: JSONObject): NewsItem? {
            val title = o.optString("title")
            val link = o.optString("link")
            if (title.isBlank() || link.isBlank()) return null
            return NewsItem(
                title = title,
                link = link,
                source = o.optString("source"),
                pubDate = o.optString("pubDate"),
                imageUrl = o.optString("imageUrl").takeIf { it.isNotBlank() }
            )
        }

        private val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd HH:mm:ss"
        )

        fun parseDate(pubDate: String): Long {
            if (pubDate.isBlank()) return 0L
            for (pattern in patterns) {
                try {
                    val format = SimpleDateFormat(pattern, Locale.US)
                    val date: Date = format.parse(pubDate.trim()) ?: continue
                    return date.time
                } catch (_: Throwable) {
                    // try next pattern
                }
            }
            return 0L
        }

        fun relativeTime(pubDate: String): String {
            val time = parseDate(pubDate)
            if (time <= 0L) return ""
            val diff = System.currentTimeMillis() - time
            if (diff < 60_000L) return "agora"
            val minutes = diff / 60_000L
            if (minutes < 60L) return "há ${minutes}min"
            val hours = minutes / 60L
            if (hours < 24L) return "há ${hours}h"
            val days = hours / 24L
            if (days < 30L) return if (days == 1L) "há 1 dia" else "há ${days} dias"
            val months = (days / 30L).coerceAtLeast(1L)
            return if (months == 1L) "há 1 mês" else "há $months meses"
        }
    }
}
