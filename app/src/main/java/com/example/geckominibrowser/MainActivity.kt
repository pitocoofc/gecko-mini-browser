package com.example.geckominibrowser

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView

class MainActivity : AppCompatActivity() {

    private lateinit var geckoView: GeckoView
    private lateinit var urlInput: EditText
    private lateinit var goButton: Button
    private var session: GeckoSession? = null
    private var canGoBack = false
    private var blockPopups = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = Prefs.get(this)
        if (prefs.getBoolean(PrefsKeys.SECURE_SCREEN, false)) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        window.statusBarColor = Prefs.statusBarColor(this)

        geckoView = findViewById(R.id.gecko_view)
        urlInput = findViewById(R.id.url_input)
        goButton = findViewById(R.id.go_button)
        val homeButton = findViewById<ImageButton?>(R.id.home_button)
        homeButton?.setOnClickListener { finish() }

        blockPopups = prefs.getBoolean(PrefsKeys.BLOCK_POPUPS, true)

        // GeckoRuntime can only be initialized once per process.
        // Creating a second runtime throws and closes the app ("internal error").
        val runtime = sRuntime ?: createRuntime(prefs).also { sRuntime = it }

        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(prefs.getBoolean(PrefsKeys.INCOGNITO, false))
            .userAgentMode(
                if (prefs.getString(PrefsKeys.USER_AGENT, "mobile") == "desktop") {
                    GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                } else {
                    GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                }
            )
            .build()

        val newSession = GeckoSession(sessionSettings)
        session = newSession
        newSession.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@MainActivity.canGoBack = canGoBack
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                if (blockPopups &&
                    request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW
                ) {
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }
        }
        newSession.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int>? {
                return if (Prefs.get(this@MainActivity).getBoolean(PrefsKeys.BLOCK_CAMERA, false)) {
                    GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                } else {
                    null
                }
            }
        }
        // Workaround for Bug 1758212 (some pages crash without a content delegate).
        newSession.contentDelegate = object : GeckoSession.ContentDelegate {}
        newSession.open(runtime)
        geckoView.setSession(newSession)

        loadInitialUrl(intent)

        goButton.setOnClickListener { loadUrl() }

        urlInput.setOnEditorActionListener { _, actionId, event ->
            val isEnter = event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE || isEnter) {
                loadUrl()
                true
            } else {
                false
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (Prefs.get(this@MainActivity).getString(PrefsKeys.BACK_BEHAVIOR, "page")) {
                    "home" -> finish()
                    "close" -> finishAffinity()
                    else -> {
                        val current = session
                        if (canGoBack && current != null && current.isOpen) {
                            current.goBack()
                        } else {
                            finish()
                        }
                    }
                }
            }
        })
    }

    private fun createRuntime(prefs: android.content.SharedPreferences): GeckoRuntime {
        val blockTrackers = prefs.getBoolean(PrefsKeys.BLOCK_TRACKERS, true)
        val cookieBehavior = when (prefs.getString(PrefsKeys.COOKIES, "site")) {
            "all" -> ContentBlocking.CookieBehavior.ACCEPT_ALL
            "none" -> ContentBlocking.CookieBehavior.ACCEPT_NONE
            else -> ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
        }
        val contentBlocking = ContentBlocking.Settings.Builder()
            .enhancedTrackingProtectionLevel(
                if (blockTrackers) ContentBlocking.EtpLevel.STRICT else ContentBlocking.EtpLevel.NONE
            )
            .cookieBehavior(cookieBehavior)
            .build()
        val settings = GeckoRuntimeSettings.Builder()
            .aboutConfigEnabled(prefs.getBoolean(PrefsKeys.ABOUT_CONFIG, false))
            .remoteDebuggingEnabled(prefs.getBoolean(PrefsKeys.REMOTE_DEBUG, false))
            .consoleOutput(prefs.getBoolean(PrefsKeys.CONSOLE_LOGS, false))
            .javaScriptEnabled(prefs.getBoolean(PrefsKeys.JAVASCRIPT, true))
            .contentBlocking(contentBlocking)
            .build()
        return GeckoRuntime.create(applicationContext, settings)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadInitialUrl(intent)
    }

    private fun loadInitialUrl(source: Intent?) {
        val initialUrl = source?.getStringExtra("url")
        if (!initialUrl.isNullOrBlank()) {
            urlInput.setText(initialUrl)
            session?.takeIf { it.isOpen }?.loadUri(initialUrl)
            return
        }
        val prefs = Prefs.get(this)
        when (prefs.getString(PrefsKeys.HOMEPAGE, "home")) {
            "newtab" -> session?.takeIf { it.isOpen }?.loadUri("about:blank")
            "custom" -> {
                val custom = prefs.getString(PrefsKeys.HOMEPAGE_URL, "") ?: ""
                if (custom.isNotBlank()) {
                    val url = SearchEngine.buildUrl(this, custom)
                    urlInput.setText(url)
                    session?.takeIf { it.isOpen }?.loadUri(url)
                }
            }
        }
    }

    private fun loadUrl() {
        val input = urlInput.text.toString().trim()
        if (input.isEmpty()) return
        val current = session?.takeIf { it.isOpen } ?: return
        current.loadUri(SearchEngine.buildUrl(this, input))
    }

    override fun onDestroy() {
        // Free the page and the native objects before the view goes away.
        // Without this, every visit leaks a session and memory grows until the app is killed.
        session?.navigationDelegate = null
        session?.contentDelegate = null
        session?.permissionDelegate = null
        if (::geckoView.isInitialized) {
            geckoView.releaseSession()
        }
        session?.close()
        session = null
        super.onDestroy()
    }

    companion object {
        // Lives for the whole process lifetime; never create a second runtime.
        @Volatile
        private var sRuntime: GeckoRuntime? = null
    }
}
