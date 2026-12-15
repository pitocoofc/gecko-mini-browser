package com.example.geckominibrowser

import android.content.Context
import android.net.Uri

enum class SearchEngine(val template: String, val home: String) {
    GOOGLE("https://www.google.com/search?q=%s", "https://www.google.com"),
    DUCKDUCKGO("https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    BING("https://www.bing.com/search?q=%s", "https://www.bing.com"),
    BRAVE("https://search.brave.com/search?q=%s", "https://search.brave.com"),
    STARTPAGE("https://www.startpage.com/sp/search?query=%s", "https://www.startpage.com"),
    YAHOO("https://search.yahoo.com/search?p=%s", "https://search.yahoo.com"),
    ECOSIA("https://www.ecosia.org/search?q=%s", "https://www.ecosia.org"),
    QWANT("https://www.qwant.com/?q=%s", "https://www.qwant.com"),
    YANDEX("https://yandex.com/search/?text=%s", "https://yandex.com"),
    CUSTOM("", "");

    companion object {
        fun fromName(name: String?): SearchEngine =
            values().firstOrNull { it.name == name } ?: GOOGLE

        /** Returns the configured search URL template with %s as the query placeholder. */
        fun templateFor(context: Context): String {
            val prefs = Prefs.get(context)
            val engine = fromName(prefs.getString(PrefsKeys.SEARCH_ENGINE, "GOOGLE"))
            var template = if (engine == CUSTOM) {
                prefs.getString(PrefsKeys.SEARCH_ENGINE_CUSTOM, GOOGLE.template) ?: GOOGLE.template
            } else {
                engine.template
            }
            template = template.trim()
            if (template.isEmpty()) template = GOOGLE.template
            if (!template.contains("%s")) {
                template = if (template.contains("?")) "$template=%s" else "${template.trimEnd('/')}/search?q=%s"
            }
            val lang = prefs.getString(PrefsKeys.SEARCH_LANG, "pt") ?: "pt"
            val region = prefs.getString(PrefsKeys.REGION, "BR") ?: "BR"
            val sep = if (template.contains("?")) "&" else "?"
            val extra = StringBuilder()
            if (lang.isNotBlank()) extra.append("hl=").append(lang)
            if (region.isNotBlank()) {
                if (extra.isNotEmpty()) extra.append("&")
                extra.append("gl=").append(region)
            }
            return if (extra.isEmpty()) template else template + sep + extra
        }

        /** Home page of the configured search engine. */
        fun homeUrl(context: Context): String {
            val prefs = Prefs.get(context)
            val engine = fromName(prefs.getString(PrefsKeys.SEARCH_ENGINE, "GOOGLE"))
            if (engine != CUSTOM && engine.home.isNotBlank()) return engine.home
            val custom = prefs.getString(PrefsKeys.SEARCH_ENGINE_CUSTOM, "") ?: ""
            val uri = try {
                Uri.parse(custom)
            } catch (_: Throwable) {
                null
            }
            if (uri != null && !uri.host.isNullOrBlank()) {
                return "${uri.scheme ?: "https"}://${uri.host}"
            }
            return GOOGLE.home
        }

        /** Builds a URL from free text using the search engine from the settings. */
        fun buildUrl(context: Context, input: String): String {
            val value = input.trim()
            return when {
                value.startsWith("http://") || value.startsWith("https://") -> value
                value.contains(".") && !value.contains(" ") -> "https://$value"
                else -> templateFor(context).format(Uri.encode(value))
            }
        }
    }
}
