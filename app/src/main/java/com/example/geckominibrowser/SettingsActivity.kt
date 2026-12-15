package com.example.geckominibrowser

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen

class SettingsActivity : BaseActivity(), PreferenceFragmentCompat.OnPreferenceStartScreenCallback {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<View>(R.id.settings_root).setBackgroundColor(Prefs.backgroundColor(this))
        findViewById<View>(R.id.settings_back).setOnClickListener {
            if (supportFragmentManager.backStackEntryCount > 0) {
                supportFragmentManager.popBackStack()
            } else {
                finish()
            }
        }
        supportFragmentManager.addOnBackStackChangedListener {
            if (supportFragmentManager.backStackEntryCount == 0) {
                findViewById<TextView>(R.id.settings_title).text = getString(R.string.settings_title)
            }
        }

        if (savedInstanceState == null) {
            val rootKey = intent.getStringExtra(EXTRA_ROOT_KEY)
            val fragment = SettingsFragment().apply {
                if (!rootKey.isNullOrBlank()) {
                    arguments = Bundle().apply {
                        putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, rootKey)
                    }
                }
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, fragment)
                .commit()
        }
    }

    override fun onPreferenceStartScreen(
        caller: PreferenceFragmentCompat,
        pref: PreferenceScreen
    ): Boolean {
        val key = pref.key ?: return false
        val fragment = SettingsFragment().apply {
            arguments = Bundle().apply {
                putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, key)
            }
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.settings_container, fragment)
            .addToBackStack(key)
            .commit()
        findViewById<TextView>(R.id.settings_title).text = pref.title
        return true
    }

    override fun onDestroy() {
        if (isFinishing) {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ROOT_KEY = "root_key"
    }
}
