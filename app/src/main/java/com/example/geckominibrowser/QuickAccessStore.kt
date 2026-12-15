package com.example.geckominibrowser

import android.content.Context
import androidx.annotation.DrawableRes
import org.json.JSONArray
import org.json.JSONObject

data class QuickAccessItem(val label: String, val url: String, val icon: String) {
    @DrawableRes
    fun iconRes(): Int = when (icon) {
        "google" -> R.drawable.ic_quick_google
        "youtube" -> R.drawable.ic_quick_youtube
        "wikipedia" -> R.drawable.ic_quick_wikipedia
        "amazon" -> R.drawable.ic_quick_amazon
        "reddit" -> R.drawable.ic_quick_reddit
        "news" -> R.drawable.ic_quick_news
        "weather" -> R.drawable.ic_quick_weather
        else -> R.drawable.ic_quick_news
    }
}

object QuickAccessStore {
    private const val KEY = PrefsKeys.QUICK_ACCESS

    fun defaults(): List<QuickAccessItem> = listOf(
        QuickAccessItem("Google", "https://www.google.com", "google"),
        QuickAccessItem("YouTube", "https://www.youtube.com", "youtube"),
        QuickAccessItem("Wikipedia", "https://www.wikipedia.org", "wikipedia"),
        QuickAccessItem("Amazon", "https://www.amazon.com.br", "amazon"),
        QuickAccessItem("Reddit", "https://www.reddit.com", "reddit"),
        QuickAccessItem("Notícias", "https://news.google.com", "news"),
        QuickAccessItem("Clima", "https://www.google.com/search?q=clima", "weather")
    )

    fun load(context: Context): MutableList<QuickAccessItem> {
        val raw = Prefs.get(context).getString(KEY, null)
        if (raw == null) {
            val items = defaults().toMutableList()
            save(context, items)
            return items
        }
        val result = mutableListOf<QuickAccessItem>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val label = o.optString("label")
                val url = o.optString("url")
                val icon = o.optString("icon", "news")
                if (label.isNotBlank() && url.isNotBlank()) {
                    result.add(QuickAccessItem(label, url, icon))
                }
            }
        } catch (_: Throwable) {
            return defaults().toMutableList()
        }
        return result
    }

    fun save(context: Context, items: List<QuickAccessItem>) {
        val array = JSONArray()
        for (item in items) {
            val o = JSONObject()
            o.put("label", item.label)
            o.put("url", item.url)
            o.put("icon", item.icon)
            array.put(o)
        }
        Prefs.get(context).edit().putString(KEY, array.toString()).apply()
    }

    fun iconKeyFor(url: String): String {
        val host = url.lowercase()
        return when {
            host.contains("google") -> "google"
            host.contains("youtube") || host.contains("youtu.be") -> "youtube"
            host.contains("wikipedia") -> "wikipedia"
            host.contains("amazon") -> "amazon"
            host.contains("reddit") -> "reddit"
            host.contains("clima") || host.contains("weather") || host.contains("tempo") -> "weather"
            else -> "news"
        }
    }
}
