package com.example.geckominibrowser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object HistoryStore {
    private const val MAX_ENTRIES = 200

    fun add(context: Context, url: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        val prefs = Prefs.get(context)
        if (!prefs.getBoolean(PrefsKeys.SAVE_HISTORY, true)) return
        val days = prefs.getInt(PrefsKeys.HISTORY_DAYS, 30).coerceIn(1, 90)
        val now = System.currentTimeMillis()
        val cutoff = now - days * 24L * 60L * 60L * 1000L
        val list = loadArray(prefs).filter { it.optLong("time", 0L) >= cutoff }.toMutableList()
        val last = list.lastOrNull()
        if (last != null && last.optString("url") == url) {
            last.put("time", now)
        } else {
            list.add(JSONObject().put("url", url).put("time", now))
        }
        while (list.size > MAX_ENTRIES) list.removeAt(0)
        val array = JSONArray()
        for (item in list) array.put(item)
        prefs.edit().putString(PrefsKeys.HISTORY, array.toString()).apply()
    }

    fun entries(context: Context): List<Pair<String, Long>> {
        val prefs = Prefs.get(context)
        return loadArray(prefs).mapNotNull { o ->
            val url = o.optString("url")
            if (url.isBlank()) null else url to o.optLong("time", 0L)
        }
    }

    fun clear(context: Context) {
        Prefs.get(context).edit().remove(PrefsKeys.HISTORY).apply()
    }

    private fun loadArray(prefs: android.content.SharedPreferences): List<JSONObject> {
        val raw = prefs.getString(PrefsKeys.HISTORY, null) ?: return emptyList()
        val result = mutableListOf<JSONObject>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.let(result::add)
            }
        } catch (_: Throwable) {
            return emptyList()
        }
        return result
    }
}
