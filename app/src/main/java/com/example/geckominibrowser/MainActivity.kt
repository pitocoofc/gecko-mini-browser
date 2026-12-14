package com.example.geckominibrowser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class MainActivity : AppCompatActivity() {

    private lateinit var geckoView: GeckoView
    private lateinit var urlInput: EditText
    private lateinit var goButton: Button
    private var session: GeckoSession? = null
    private var canGoBack = false

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        geckoView = findViewById(R.id.gecko_view)
        urlInput = findViewById(R.id.url_input)
        goButton = findViewById(R.id.go_button)
        val homeButton = findViewById<ImageButton?>(R.id.home_button)
        homeButton?.setOnClickListener { finish() }

        // GeckoRuntime can only be initialized once per process.
        // Creating a second runtime throws and closes the app ("internal error").
        val runtime = sRuntime ?: GeckoRuntime.create(applicationContext).also { sRuntime = it }

        val newSession = GeckoSession()
        session = newSession
        newSession.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@MainActivity.canGoBack = canGoBack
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
                val current = session
                if (canGoBack && current != null && current.isOpen) {
                    current.goBack()
                } else {
                    finish()
                }
            }
        })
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
        }
    }

    private fun loadUrl() {
        val input = urlInput.text.toString().trim()
        if (input.isEmpty()) return
        val current = session?.takeIf { it.isOpen } ?: return
        val url = when {
            input.startsWith("http://") || input.startsWith("https://") -> input
            input.contains(".") && !input.contains(" ") -> "https://$input"
            else -> SearchEngine.GOOGLE.template.format(Uri.encode(input))
        }
        current.loadUri(url)
    }

    override fun onDestroy() {
        // Free the page and the native objects before the view goes away.
        // Without this, every visit leaks a session and memory grows until the app is killed.
        session?.navigationDelegate = null
        session?.contentDelegate = null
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
