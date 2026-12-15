package com.example.geckominibrowser

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.ListPopupWindow
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class HomeActivity : BaseActivity() {

    private data class NewsCategory(val id: String, val label: String)

    private lateinit var root: View
    private lateinit var scroll: NestedScrollView
    private lateinit var bottomBar: View
    private lateinit var newsSection: View
    private lateinit var quickItems: MutableList<QuickAccessItem>
    private lateinit var quickAdapter: QuickAccessAdapter
    private lateinit var newsAdapter: NewsAdapter
    private lateinit var newsRecycler: RecyclerView
    private lateinit var newsSwipe: SwipeRefreshLayout
    private lateinit var newsProgress: ProgressBar
    private lateinit var newsError: View
    private lateinit var loadMoreButton: Button
    private lateinit var categoryRecycler: RecyclerView
    private lateinit var categoryAdapter: CategoryRecyclerAdapter
    private lateinit var searchInput: EditText
    private lateinit var clearButton: ImageView
    private lateinit var suggestionPopup: ListPopupWindow
    private val suggestionList = mutableListOf<String>()
    private lateinit var suggestionAdapter: ArrayAdapter<String>
    private val suggestionHandler = Handler(Looper.getMainLooper())
    private var suggestionRunnable: Runnable? = null

    private val categories = mutableListOf<NewsCategory>()
    private var selectedCategory = 0
    private var allNews: List<NewsItem> = emptyList()
    private var shownNews = 0
    private var newsRequestSeq = 0
    private var prefsSnapshot: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        root = findViewById(R.id.home_root)
        scroll = findViewById(R.id.home_scroll)
        bottomBar = findViewById(R.id.home_bottom_bar)
        newsSection = findViewById(R.id.news_section)
        searchInput = findViewById(R.id.central_search_input)
        clearButton = findViewById(R.id.central_search_clear)
        newsRecycler = findViewById(R.id.news_recycler)
        newsSwipe = findViewById(R.id.news_swipe)
        newsProgress = findViewById(R.id.news_progress)
        newsError = findViewById(R.id.news_error)
        loadMoreButton = findViewById(R.id.news_load_more)
        categoryRecycler = findViewById(R.id.category_recycler)

        root.setBackgroundColor(Prefs.backgroundColor(this))
        setupInsets()
        setupHeader()
        setupSearch()
        setupQuickAccess()
        setupNews()
        setupBottomNav()
        applyDynamicTint()
        prefsSnapshot = snapshotPrefs()
        maybeBiometric()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun setupInsets() {
        val header = findViewById<View>(R.id.home_header)
        val pad = dp(12)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            header.setPadding(pad, pad + bars.top, pad, pad)
            if (bottomBar.visibility == View.VISIBLE) {
                bottomBar.setPadding(0, 0, 0, bars.bottom)
                scroll.setPadding(0, 0, 0, 0)
            } else {
                scroll.setPadding(0, 0, 0, bars.bottom)
            }
            insets
        }
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars =
            !isNightMode()
        ViewCompat.requestApplyInsets(root)
    }

    private fun setupHeader() {
        val badge = findViewById<TextView>(R.id.tabs_badge)
        badge.text = "1"
        val oval = GradientDrawable()
        oval.shape = GradientDrawable.OVAL
        oval.setColor(Prefs.accentColor(this))
        badge.background = oval

        findViewById<View>(R.id.header_search_pill).setOnClickListener {
            searchInput.requestFocus()
        }
        findViewById<View>(R.id.header_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.header_more).setOnClickListener {
            showMoreMenu()
        }
        findViewById<View>(R.id.header_tabs).setOnClickListener {
            openBrowser(SearchEngine.homeUrl(this))
        }
    }

    private fun showMoreMenu() {
        val options = arrayOf("Configurações", "Notícias", "Sobre")
        AlertDialog.Builder(this)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(this, SettingsActivity::class.java))
                    1 -> {
                        scroll.post { scroll.smoothScrollTo(0, newsSection.top) }
                    }
                    else -> startActivity(
                        Intent(this, SettingsActivity::class.java)
                            .putExtra(SettingsActivity.EXTRA_ROOT_KEY, "cat_about")
                    )
                }
            }
            .show()
    }

    private fun setupSearch() {
        val pill = findViewById<View>(R.id.central_search_pill)
        val searchIcon = findViewById<ImageView>(R.id.central_search_icon)
        searchIcon.setOnClickListener { submitCentralSearch() }
        pill.setOnClickListener { searchInput.requestFocus() }

        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                suggestionPopup.dismiss()
                submitCentralSearch()
                true
            } else {
                false
            }
        }

        clearButton.setOnClickListener {
            searchInput.setText("")
            suggestionPopup.dismiss()
        }

        suggestionAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, suggestionList)
        suggestionPopup = ListPopupWindow(this).apply {
            anchorView = pill
            width = ViewGroup.LayoutParams.MATCH_PARENT
            setModal(false)
            setAdapter(suggestionAdapter)
            setOnItemClickListener { _, _, position, _ ->
                val text = suggestionList.getOrNull(position)
                dismiss()
                if (text != null) {
                    searchInput.setText(text)
                    searchInput.setSelection(text.length)
                    openBrowser(SearchEngine.buildUrl(this@HomeActivity, text))
                }
            }
        }

        val suggestionsEnabled = Prefs.get(this).getBoolean(PrefsKeys.SUGGESTIONS, true)
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim().orEmpty()
                clearButton.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
                suggestionRunnable?.let { suggestionHandler.removeCallbacks(it) }
                if (!suggestionsEnabled || query.length < 2) {
                    suggestionPopup.dismiss()
                    return
                }
                val runnable = Runnable {
                    NewsRepository.suggest(query) { list ->
                        if (isFinishing || isDestroyed) return@suggest
                        if (searchInput.text.toString().trim() != query) return@suggest
                        suggestionList.clear()
                        suggestionList.addAll(list.take(8))
                        suggestionAdapter.notifyDataSetChanged()
                        if (suggestionList.isNotEmpty() && searchInput.hasFocus()) {
                            try {
                                suggestionPopup.show()
                            } catch (_: Throwable) {
                            }
                        } else {
                            suggestionPopup.dismiss()
                        }
                    }
                }
                suggestionRunnable = runnable
                suggestionHandler.postDelayed(runnable, 350)
            }
        })
    }

    private fun submitCentralSearch() {
        val text = searchInput.text.toString().trim()
        if (text.isEmpty()) {
            openBrowser(SearchEngine.homeUrl(this))
            return
        }
        openBrowser(SearchEngine.buildUrl(this, text))
    }

    private fun setupQuickAccess() {
        quickItems = QuickAccessStore.load(this)
        val recycler = findViewById<RecyclerView>(R.id.quick_access_recycler)
        recycler.layoutManager = GridLayoutManager(this, 4)
        quickAdapter = QuickAccessAdapter(
            items = quickItems,
            onClick = { item -> openBrowser(item.url) },
            onAdd = { showQuickDialog(null, -1) },
            onLongClick = { item, position -> showQuickOptions(item, position) }
        )
        recycler.adapter = quickAdapter
        recycler.isNestedScrollingEnabled = false
    }

    private fun showQuickOptions(item: QuickAccessItem, position: Int) {
        val options = arrayOf(getString(R.string.quick_edit), getString(R.string.quick_remove))
        AlertDialog.Builder(this)
            .setTitle(item.label)
            .setItems(options) { _, which ->
                if (which == 0) {
                    showQuickDialog(item, position)
                } else {
                    if (position in quickItems.indices) {
                        quickItems.removeAt(position)
                        QuickAccessStore.save(this, quickItems)
                        quickAdapter.notifyDataSetChanged()
                    }
                }
            }
            .show()
    }

    private fun showQuickDialog(existing: QuickAccessItem?, index: Int) {
        val view = layoutInflater.inflate(R.layout.dialog_add_quick_access, null)
        val nameInput = view.findViewById<EditText>(R.id.quick_name_input)
        val urlInput = view.findViewById<EditText>(R.id.quick_url_input)
        if (existing != null) {
            nameInput.setText(existing.label)
            urlInput.setText(existing.url)
        }
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) R.string.quick_add_title else R.string.quick_edit_title)
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = nameInput.text.toString().trim()
                var url = urlInput.text.toString().trim()
                if (name.isEmpty() || url.isEmpty()) {
                    Toast.makeText(this, R.string.quick_invalid, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://$url"
                }
                if (existing != null && index in quickItems.indices) {
                    quickItems[index] = existing.copy(
                        label = name,
                        url = url,
                        icon = QuickAccessStore.iconKeyFor(url)
                    )
                } else {
                    quickItems.add(QuickAccessItem(name, url, QuickAccessStore.iconKeyFor(url)))
                }
                QuickAccessStore.save(this, quickItems)
                quickAdapter.notifyDataSetChanged()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupNews() {
        val prefs = Prefs.get(this)
        val showFeed = prefs.getBoolean(PrefsKeys.SHOW_FEED, true)
        newsSection.visibility = if (showFeed) View.VISIBLE else View.GONE

        categories.clear()
        categories.add(NewsCategory("for_you", "Para Você"))
        val enabled = prefs.getStringSet(PrefsKeys.NEWS_CATEGORIES, null)
            ?: PrefsKeys.DEFAULT_NEWS_CATEGORIES
        for (category in ALL_CATEGORIES) {
            if (enabled.contains(category.first)) categories.add(NewsCategory(category.first, category.second))
        }

        categoryRecycler.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        categoryAdapter = CategoryRecyclerAdapter()
        categoryRecycler.adapter = categoryAdapter
        categoryRecycler.isNestedScrollingEnabled = false

        val showImages = prefs.getBoolean(PrefsKeys.NEWS_IMAGES, true)
        newsAdapter = NewsAdapter(mutableListOf(), showImages) { item ->
            openBrowser(item.link)
        }
        newsRecycler.layoutManager = LinearLayoutManager(this)
        newsRecycler.adapter = newsAdapter
        newsRecycler.isNestedScrollingEnabled = false

        newsSwipe.setColorSchemeColors(Prefs.accentColor(this))
        newsSwipe.setOnRefreshListener { loadNews(true) }
        newsSwipe.setOnChildScrollUpCallback { _, _ -> scroll.canScrollVertically(-1) }

        newsError.findViewById<Button>(R.id.news_retry).setOnClickListener { loadNews(true) }
        loadMoreButton.setOnClickListener { loadMore() }

        if (showFeed) loadNews(false)
    }

    private val ALL_CATEGORIES = listOf(
        "tech" to "Tech",
        "esportes" to "Esportes",
        "mundo" to "Mundo",
        "economia" to "Economia",
        "entretenimento" to "Entretenimento",
        "ciencia" to "Ciência",
        "saude" to "Saúde"
    )

    private fun newsSourceId(): String =
        Prefs.get(this).getString(PrefsKeys.NEWS_SOURCE, "google") ?: "google"

    private fun feedUrlFor(categoryId: String): String {
        val prefs = Prefs.get(this)
        val source = newsSourceId()
        if (source == "google") {
            val lang = prefs.getString(PrefsKeys.NEWS_LANG, "pt") ?: "pt"
            val hl = if (lang == "en") "en-US" else "pt-BR"
            val gl = if (lang == "en") "US" else "BR"
            val ceid = if (lang == "en") "US:en" else "BR:pt-419"
            return if (categoryId == "for_you") {
                "https://news.google.com/rss?hl=$hl&gl=$gl&ceid=$ceid"
            } else {
                val label = ALL_CATEGORIES.firstOrNull { it.first == categoryId }?.second
                    ?: categoryId
                "https://news.google.com/rss/search?q=${Uri.encode(label)}&hl=$hl&gl=$gl&ceid=$ceid"
            }
        }
        val url = when (source) {
            "g1" -> "https://g1.globo.com/rss/g1/"
            "bbc" -> "https://feeds.bbci.co.uk/portuguese/rss.xml"
            "reuters" -> "https://feeds.reuters.com/reuters/topNews"
            else -> prefs.getString(PrefsKeys.NEWS_SOURCE_CUSTOM, "") ?: ""
        }
        return if (url.isBlank()) {
            "https://news.google.com/rss?hl=pt-BR&gl=BR&ceid=BR:pt-419"
        } else {
            url
        }
    }

    private fun loadNews(forceRefresh: Boolean) {
        if (newsSection.visibility != View.VISIBLE) {
            newsSwipe.isRefreshing = false
            return
        }
        val category = categories.getOrNull(selectedCategory)?.id ?: "for_you"
        val source = newsSourceId()
        val cached = NewsRepository.loadCache(this, source, category)
        val hasCache = cached.isNotEmpty()
        if (hasCache) {
            showError(false)
            showNews(cached)
        }
        val needRefresh = forceRefresh ||
            NewsRepository.shouldRefresh(this, source, category, hasCache)
        if (!needRefresh) {
            newsSwipe.isRefreshing = false
            return
        }
        val token = ++newsRequestSeq
        if (!hasCache) {
            newsProgress.visibility = View.VISIBLE
            showError(false)
        }
        NewsRepository.fetchNews(feedUrlFor(category)) outer@{ items, _ ->
            if (isFinishing || isDestroyed) return@outer
            if (token != newsRequestSeq) return@outer
            val currentCategory = categories.getOrNull(selectedCategory)?.id ?: "for_you"
            if (currentCategory != category) return@outer
            val ok = items != null && items.isNotEmpty()
            if (ok) {
                finishNews(category, source, items!!)
            } else if (source == "google" && !hasCache) {
                // Google News may fail in some networks; fall back to a public RSS feed.
                NewsRepository.fetchNews("https://g1.globo.com/rss/g1/") fallback@{ fallbackItems, _ ->
                    if (isFinishing || isDestroyed) return@fallback
                    if (token != newsRequestSeq) return@fallback
                    val cur = categories.getOrNull(selectedCategory)?.id ?: "for_you"
                    if (cur != category) return@fallback
                    if (fallbackItems != null && fallbackItems.isNotEmpty()) {
                        finishNews(category, source, fallbackItems)
                    } else {
                        finishNewsFailure(hasCache)
                    }
                }
            } else {
                finishNewsFailure(hasCache)
            }
        }
    }

    private fun finishNews(category: String, source: String, items: List<NewsItem>) {
        newsProgress.visibility = View.GONE
        newsSwipe.isRefreshing = false
        NewsRepository.saveCache(this, source, category, items)
        showError(false)
        showNews(items)
    }

    private fun finishNewsFailure(hasCache: Boolean) {
        newsProgress.visibility = View.GONE
        newsSwipe.isRefreshing = false
        if (!hasCache) {
            showError(true)
            newsRecycler.visibility = View.GONE
            loadMoreButton.visibility = View.GONE
        }
    }

    private fun showNews(items: List<NewsItem>) {
        allNews = items
        shownNews = minOf(PrefsKeys.NEWS_PAGE_SIZE, items.size)
        newsAdapter.submit(items.take(shownNews))
        newsRecycler.visibility = View.VISIBLE
        loadMoreButton.visibility = if (items.size > shownNews) View.VISIBLE else View.GONE
    }

    private fun loadMore() {
        if (shownNews >= allNews.size) {
            loadMoreButton.visibility = View.GONE
            return
        }
        val next = minOf(shownNews + PrefsKeys.NEWS_PAGE_SIZE, allNews.size)
        val more = ArrayList(allNews.subList(shownNews, next))
        shownNews = next
        newsAdapter.append(more)
        loadMoreButton.visibility = if (shownNews < allNews.size) View.VISIBLE else View.GONE
    }

    private fun showError(show: Boolean) {
        newsError.visibility = if (show) View.VISIBLE else View.GONE
    }

    private inner class CategoryRecyclerAdapter : RecyclerView.Adapter<CategoryRecyclerAdapter.VH>() {
        inner class VH(val text: TextView) : RecyclerView.ViewHolder(text)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, dp(8), 0) }
                setPadding(dp(18), dp(8), dp(18), dp(8))
                textSize = 14f
                gravity = Gravity.CENTER
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val category = categories[position]
            holder.text.text = category.label
            val selected = position == selectedCategory
            val bg = GradientDrawable()
            bg.cornerRadius = dp(20).toFloat()
            if (selected) {
                bg.setColor(Prefs.accentColor(this@HomeActivity))
                holder.text.setTextColor(Color.WHITE)
                holder.text.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                bg.setColor(ContextCompat.getColor(this@HomeActivity, R.color.pill_bg))
                holder.text.setTextColor(
                    ContextCompat.getColor(this@HomeActivity, R.color.on_surface_muted)
                )
                holder.text.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
            holder.text.background = bg
            holder.text.setOnClickListener {
                if (selectedCategory != position) {
                    selectedCategory = position
                    notifyDataSetChanged()
                    loadNews(false)
                }
            }
        }

        override fun getItemCount(): Int = categories.size
    }

    private fun setupBottomNav() {
        val showBar = Prefs.get(this).getBoolean(PrefsKeys.SHOW_BOTTOM_BAR, true)
        bottomBar.visibility = if (showBar) View.VISIBLE else View.GONE

        findViewById<View>(R.id.nav_back).setOnClickListener { finish() }
        findViewById<View>(R.id.nav_forward).setOnClickListener { toastUnavailable() }
        findViewById<View>(R.id.nav_home).setOnClickListener { scroll.smoothScrollTo(0, 0) }
        findViewById<View>(R.id.nav_share).setOnClickListener { shareApp() }
        findViewById<View>(R.id.nav_tabs).setOnClickListener {
            openBrowser(SearchEngine.homeUrl(this))
        }
    }

    private fun applyDynamicTint() {
        val accent = Prefs.accentColor(this)
        val inactive = ContextCompat.getColor(this, R.color.nav_inactive)

        findViewById<ImageView>(R.id.nav_home_icon).setColorFilter(accent)
        findViewById<ImageView>(R.id.nav_back_icon).setColorFilter(inactive)
        findViewById<ImageView>(R.id.nav_forward_icon).setColorFilter(inactive)
        findViewById<ImageView>(R.id.nav_share_icon).setColorFilter(inactive)
        findViewById<ImageView>(R.id.nav_tabs_icon).setColorFilter(inactive)
        findViewById<TextView>(R.id.nav_home_label).setTextColor(accent)
        findViewById<TextView>(R.id.nav_back_label).setTextColor(inactive)
        findViewById<TextView>(R.id.nav_forward_label).setTextColor(inactive)
        findViewById<TextView>(R.id.nav_share_label).setTextColor(inactive)
        findViewById<TextView>(R.id.nav_tabs_label).setTextColor(inactive)

        findViewById<ImageView>(R.id.central_search_icon).setColorFilter(accent)
        findViewById<ImageView>(R.id.header_search_icon).setColorFilter(accent)
        val badge = findViewById<TextView>(R.id.tabs_badge)
        val oval = GradientDrawable()
        oval.shape = GradientDrawable.OVAL
        oval.setColor(accent)
        badge.background = oval
    }

    private fun shareApp() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_text))
        }
        try {
            startActivity(Intent.createChooser(send, getString(R.string.nav_share)))
        } catch (_: Throwable) {
            toastUnavailable()
        }
    }

    private fun maybeBiometric() {
        if (!Prefs.get(this).getBoolean(PrefsKeys.BIOMETRIC, false)) return
        try {
            val executor = ContextCompat.getMainExecutor(this)
            val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    root.alpha = 1f
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        finish()
                    } else {
                        root.alpha = 1f
                    }
                }

                override fun onAuthenticationFailed() {
                    // user can try again
                }
            })
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .build()
            root.alpha = 0f
            prompt.authenticate(info)
        } catch (_: Throwable) {
            root.alpha = 1f
        }
    }

    private fun snapshotPrefs(): String {
        val prefs = Prefs.get(this)
        val keys = listOf(
            PrefsKeys.THEME, PrefsKeys.ACCENT, PrefsKeys.BACKGROUND, PrefsKeys.FONT_SCALE,
            PrefsKeys.STATUS_BAR, PrefsKeys.SHOW_BOTTOM_BAR, PrefsKeys.SHOW_FEED,
            PrefsKeys.SEARCH_ENGINE, PrefsKeys.SEARCH_ENGINE_CUSTOM, PrefsKeys.REGION,
            PrefsKeys.SEARCH_LANG, PrefsKeys.SUGGESTIONS, PrefsKeys.NEWS_SOURCE,
            PrefsKeys.NEWS_SOURCE_CUSTOM, PrefsKeys.NEWS_CATEGORIES, PrefsKeys.NEWS_LANG,
            PrefsKeys.NEWS_IMAGES, PrefsKeys.NEWS_REFRESH, PrefsKeys.BIOMETRIC
        )
        return keys.joinToString("|") { k -> "$k=${prefs.all[k]}" }
    }

    override fun onResume() {
        super.onResume()
        val current = snapshotPrefs()
        if (prefsSnapshot.isNotEmpty() && current != prefsSnapshot) {
            recreate()
        }
    }

    private fun openBrowser(url: String?) {
        val intent = Intent(this, MainActivity::class.java)
        if (url != null) intent.putExtra("url", url)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun toastUnavailable() {
        Toast.makeText(this, R.string.nav_unavailable, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        suggestionRunnable?.let { suggestionHandler.removeCallbacks(it) }
        super.onDestroy()
    }
}
