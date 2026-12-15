package com.example.geckominibrowser

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager

object PrefsKeys {
    const val THEME = "pref_theme"
    const val ACCENT = "pref_accent"
    const val BACKGROUND = "pref_background"
    const val FONT_SCALE = "pref_font_scale"
    const val STATUS_BAR = "pref_status_bar"
    const val SHOW_BOTTOM_BAR = "pref_show_bottom_bar"
    const val SHOW_FEED = "pref_show_feed"

    const val SEARCH_ENGINE = "pref_search_engine"
    const val SEARCH_ENGINE_CUSTOM = "pref_search_engine_custom"
    const val SUGGESTIONS = "pref_suggestions"
    const val OPEN_NEW_TAB = "pref_open_new_tab"
    const val REGION = "pref_region"
    const val SEARCH_LANG = "pref_search_lang"

    const val HOMEPAGE = "pref_homepage"
    const val HOMEPAGE_URL = "pref_homepage_url"
    const val BACK_BEHAVIOR = "pref_back_behavior"
    const val EXTERNAL_LINKS = "pref_external_links"
    const val BLOCK_POPUPS = "pref_block_popups"
    const val BLOCK_TRACKERS = "pref_block_trackers"
    const val JAVASCRIPT = "pref_javascript"
    const val COOKIES = "pref_cookies"
    const val PINCH_ZOOM = "pref_pinch_zoom"
    const val ZOOM_CONTROLS = "pref_zoom_controls"
    const val READER_MODE = "pref_reader_mode"
    const val USER_AGENT = "pref_user_agent"
    const val USER_AGENT_CUSTOM = "pref_user_agent_custom"

    const val BLOCK_ADS = "pref_block_ads"
    const val INCOGNITO = "pref_incognito"
    const val CLEAR_COOKIES_ON_EXIT = "pref_clear_cookies"
    const val CLEAR_CACHE_ON_EXIT = "pref_clear_cache"
    const val CLEAR_HISTORY_ON_EXIT = "pref_clear_history"
    const val HTTPS_ONLY = "pref_https_only"
    const val WARN_CERTS = "pref_warn_certs"
    const val BIOMETRIC = "pref_biometric"
    const val SECURE_SCREEN = "pref_secure_screen"
    const val BLOCK_CAMERA = "pref_block_camera"
    const val DNT = "pref_dnt"

    const val NEWS_SOURCE = "pref_news_source"
    const val NEWS_SOURCE_CUSTOM = "pref_news_source_custom"
    const val NEWS_CATEGORIES = "pref_news_categories"
    const val NEWS_REFRESH = "pref_news_refresh"
    const val NEWS_IMAGES = "pref_news_images"
    const val NEWS_LANG = "pref_news_lang"
    const val NEWS_CACHE_PREFIX = "news_cache_"
    const val NEWS_CACHE_TIME_PREFIX = "news_cache_time_"

    const val MAX_TABS = "pref_max_tabs"
    const val RESTORE_TABS = "pref_restore_tabs"
    const val SAVE_HISTORY = "pref_save_history"
    const val HISTORY_DAYS = "pref_history_days"

    const val DOWNLOAD_DIR = "pref_download_dir"
    const val ASK_DOWNLOAD_DIR = "pref_ask_download_dir"
    const val WIFI_ONLY = "pref_wifi_only"
    const val DOWNLOAD_NOTIFY = "pref_download_notify"

    const val ABOUT_CONFIG = "pref_about_config"
    const val GECKO_VERSION = "pref_gecko_version"
    const val HW_ACCEL = "pref_hw_accel"
    const val REMOTE_DEBUG = "pref_remote_debug"
    const val CONSOLE_LOGS = "pref_console_logs"
    const val ACTION_RESET = "action_reset"
    const val ACTION_CLEAR_NEWS_CACHE = "action_clear_news_cache"
    const val ACTION_CLEAR_HISTORY = "action_clear_history"
    const val ACTION_EXPORT_FAVORITES = "action_export_favorites"
    const val ACTION_IMPORT_FAVORITES = "action_import_favorites"

    const val QUICK_ACCESS = "pref_quick_access_json"
    const val HISTORY = "history_entries"
    const val NEWS_PAGE_SIZE = 15

    val DEFAULT_NEWS_CATEGORIES = setOf("tech", "esportes", "mundo", "economia", "entretenimento")
}

object Prefs {
    fun get(context: Context): SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    fun nightMode(context: Context): Int {
        return when (get(context).getString(PrefsKeys.THEME, "dark")) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "system" -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_YES
        }
    }

    fun accentColor(context: Context): Int {
        val res = when (get(context).getString(PrefsKeys.ACCENT, "purple")) {
            "blue" -> R.color.accent_blue
            "green" -> R.color.accent_green
            "orange" -> R.color.accent_orange
            "pink" -> R.color.accent_pink
            else -> R.color.accent_purple
        }
        return context.getColor(res)
    }

    fun backgroundColor(context: Context): Int {
        val res = when (get(context).getString(PrefsKeys.BACKGROUND, "dark_gray")) {
            "black" -> R.color.bg_pure_black
            "graphite" -> R.color.bg_graphite
            else -> R.color.bg_dark_gray
        }
        return context.getColor(res)
    }

    fun fontScale(context: Context): Float {
        val percent = get(context).getInt(PrefsKeys.FONT_SCALE, 100)
        return percent.coerceIn(80, 130) / 100f
    }

    fun statusBarColor(context: Context): Int {
        val mode = get(context).getString(PrefsKeys.STATUS_BAR, "transparent")
        return if (mode == "colored") accentColor(context) else backgroundColor(context)
    }
}
