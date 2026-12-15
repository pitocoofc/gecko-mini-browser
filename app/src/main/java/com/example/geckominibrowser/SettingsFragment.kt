package com.example.geckominibrowser

import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import org.json.JSONArray
import org.json.JSONObject

class SettingsFragment : PreferenceFragmentCompat() {

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val items = QuickAccessStore.load(requireContext())
            val array = JSONArray()
            for (item in items) {
                val o = JSONObject()
                o.put("label", item.label)
                o.put("url", item.url)
                o.put("icon", item.icon)
                array.put(o)
            }
            requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(array.toString().toByteArray())
            }
            toast("Favoritos exportados")
        } catch (t: Throwable) {
            toast("Falha ao exportar: ${t.message}")
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val text = requireContext().contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            val array = JSONArray(text)
            val items = mutableListOf<QuickAccessItem>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val label = o.optString("label")
                val url = o.optString("url")
                if (label.isNotBlank() && url.isNotBlank()) {
                    items.add(QuickAccessItem(label, url, o.optString("icon", QuickAccessStore.iconKeyFor(url))))
                }
            }
            if (items.isNotEmpty()) {
                QuickAccessStore.save(requireContext(), items)
                toast("${items.size} favoritos importados")
            } else {
                toast("Nenhum favorito encontrado")
            }
        } catch (t: Throwable) {
            toast("Falha ao importar: ${t.message}")
        }
    }

    private val folderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val folder = uri.toString()
        Prefs.get(requireContext()).edit().putString(PrefsKeys.DOWNLOAD_DIR, folder).apply()
        findPreference<Preference>(PrefsKeys.DOWNLOAD_DIR)?.summary = folder
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        val prefs = Prefs.get(requireContext())

        if (!prefs.contains(PrefsKeys.NEWS_CATEGORIES)) {
            prefs.edit()
                .putStringSet(PrefsKeys.NEWS_CATEGORIES, PrefsKeys.DEFAULT_NEWS_CATEGORIES)
                .apply()
        }

        // Aparência: aplica imediatamente
        findPreference<ListPreference>(PrefsKeys.THEME)?.setOnPreferenceChangeListener { _, value ->
            prefs.edit().putString(PrefsKeys.THEME, value.toString()).apply()
            AppCompatDelegate.setDefaultNightMode(
                when (value.toString()) {
                    "light" -> AppCompatDelegate.MODE_NIGHT_NO
                    "system" -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    else -> AppCompatDelegate.MODE_NIGHT_YES
                }
            )
            true
        }
        findPreference<ListPreference>(PrefsKeys.ACCENT)?.setOnPreferenceChangeListener { _, value ->
            prefs.edit().putString(PrefsKeys.ACCENT, value.toString()).apply()
            recreateActivity()
            true
        }
        findPreference<ListPreference>(PrefsKeys.BACKGROUND)?.setOnPreferenceChangeListener { _, value ->
            prefs.edit().putString(PrefsKeys.BACKGROUND, value.toString()).apply()
            recreateActivity()
            true
        }
        findPreference<ListPreference>(PrefsKeys.STATUS_BAR)?.setOnPreferenceChangeListener { _, value ->
            prefs.edit().putString(PrefsKeys.STATUS_BAR, value.toString()).apply()
            recreateActivity()
            true
        }
        findPreference<SeekBarPreference>(PrefsKeys.FONT_SCALE)?.setOnPreferenceChangeListener { _, value ->
            prefs.edit().putInt(PrefsKeys.FONT_SCALE, (value as? Int) ?: 100).apply()
            recreateActivity()
            true
        }

        // Pesquisa: campo personalizado ativo só com "Personalizado"
        findPreference<ListPreference>(PrefsKeys.SEARCH_ENGINE)?.setOnPreferenceChangeListener { _, value ->
            findPreference<EditTextPreference>(PrefsKeys.SEARCH_ENGINE_CUSTOM)?.isEnabled =
                value.toString() == "CUSTOM"
            true
        }
        findPreference<EditTextPreference>(PrefsKeys.SEARCH_ENGINE_CUSTOM)?.isEnabled =
            (prefs.getString(PrefsKeys.SEARCH_ENGINE, "GOOGLE") == "CUSTOM")

        findPreference<ListPreference>(PrefsKeys.USER_AGENT)?.setOnPreferenceChangeListener { _, value ->
            findPreference<EditTextPreference>(PrefsKeys.USER_AGENT_CUSTOM)?.isEnabled =
                value.toString() == "custom"
            true
        }
        findPreference<EditTextPreference>(PrefsKeys.USER_AGENT_CUSTOM)?.isEnabled =
            (prefs.getString(PrefsKeys.USER_AGENT, "mobile") == "custom")

        findPreference<ListPreference>(PrefsKeys.HOMEPAGE)?.setOnPreferenceChangeListener { _, value ->
            findPreference<EditTextPreference>(PrefsKeys.HOMEPAGE_URL)?.isEnabled =
                value.toString() == "custom"
            true
        }
        findPreference<EditTextPreference>(PrefsKeys.HOMEPAGE_URL)?.isEnabled =
            (prefs.getString(PrefsKeys.HOMEPAGE, "home") == "custom")

        findPreference<ListPreference>(PrefsKeys.NEWS_SOURCE)?.setOnPreferenceChangeListener { _, value ->
            findPreference<EditTextPreference>(PrefsKeys.NEWS_SOURCE_CUSTOM)?.isEnabled =
                value.toString() == "custom"
            true
        }
        findPreference<EditTextPreference>(PrefsKeys.NEWS_SOURCE_CUSTOM)?.isEnabled =
            (prefs.getString(PrefsKeys.NEWS_SOURCE, "google") == "custom")

        // Ações
        findPreference<Preference>(PrefsKeys.ACTION_CLEAR_NEWS_CACHE)?.setOnPreferenceClickListener {
            NewsRepository.clearCache(requireContext())
            ImageLoader.clear()
            toast(getString(R.string.news_cache_cleared))
            true
        }

        findPreference<Preference>(PrefsKeys.ACTION_CLEAR_HISTORY)?.setOnPreferenceClickListener {
            HistoryStore.clear(requireContext())
            toast(getString(R.string.history_cleared))
            true
        }

        findPreference<Preference>(PrefsKeys.ACTION_EXPORT_FAVORITES)?.setOnPreferenceClickListener {
            exportLauncher.launch("favoritos.json")
            true
        }

        findPreference<Preference>(PrefsKeys.ACTION_IMPORT_FAVORITES)?.setOnPreferenceClickListener {
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            true
        }

        findPreference<Preference>(PrefsKeys.DOWNLOAD_DIR)?.setOnPreferenceClickListener {
            folderLauncher.launch(null)
            true
        }
        prefs.getString(PrefsKeys.DOWNLOAD_DIR, null)?.let { saved ->
            findPreference<Preference>(PrefsKeys.DOWNLOAD_DIR)?.summary = saved
        }

        findPreference<Preference>(PrefsKeys.ACTION_RESET)?.setOnPreferenceClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setPositiveButton(R.string.reset_title) { _, _ ->
                    val dir = prefs.getString(PrefsKeys.DOWNLOAD_DIR, null)
                    prefs.edit().clear().apply()
                    if (dir != null) prefs.edit().putString(PrefsKeys.DOWNLOAD_DIR, dir).apply()
                    toast(getString(R.string.reset_done))
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                    activity?.recreate()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
            true
        }

        // Sobre
        findPreference<Preference>("pref_about_version")?.summary = BuildConfig.VERSION_NAME
        findPreference<Preference>("pref_geckoview_version")?.summary = "121.0.20240108143603"

        findPreference<Preference>("action_licenses")?.setOnPreferenceClickListener {
            showLicenses()
            true
        }

        findPreference<Preference>("action_privacy")?.setOnPreferenceClickListener {
            openUrl("https://www.mozilla.org/privacy/")
            true
        }

        findPreference<Preference>("action_feedback")?.setOnPreferenceClickListener {
            try {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:feedback@example.com")
                    putExtra(Intent.EXTRA_SUBJECT, "Feedback Gecko Mini Browser")
                }
                startActivity(intent)
            } catch (_: Throwable) {
                toast("Nenhum app de e-mail encontrado")
            }
            true
        }

        findPreference<Preference>("action_rate")?.setOnPreferenceClickListener {
            try {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${requireContext().packageName}"))
                )
            } catch (_: Throwable) {
                toast("Play Store não encontrada")
            }
            true
        }
    }

    private fun recreateActivity() {
        val act = activity ?: return
        act.window.decorView.post { if (!act.isFinishing && !act.isDestroyed) act.recreate() }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
            toast("Não foi possível abrir o link")
        }
    }

    private fun showLicenses() {
        val webView = WebView(requireContext())
        webView.setBackgroundColor(0xFF0A0A0A.toInt())
        webView.settings.javaScriptEnabled = false
        webView.loadUrl("file:///android_asset/licenses.html")
        val dialog: Dialog = AlertDialog.Builder(requireContext())
            .setTitle("Licenças open-source")
            .setView(webView)
            .setPositiveButton("Fechar", null)
            .create()
        dialog.setOnDismissListener { webView.destroy() }
        dialog.show()
        val width = (resources.displayMetrics.widthPixels * 0.92f).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
