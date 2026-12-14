package com.example.geckominibrowser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeActivity : AppCompatActivity() {

    private data class Shortcut(val label: String, val url: String?, val letter: String)
    private data class DiscoverCard(val title: String, val meta: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        findViewById<View>(R.id.header_search_pill).setOnClickListener { openBrowser(null) }
        findViewById<View>(R.id.central_search_pill).setOnClickListener {
            findViewById<EditText>(R.id.central_search_input).requestFocus()
        }
        findViewById<ImageView>(R.id.central_search_icon).setOnClickListener { submitCentralSearch() }
        val input = findViewById<EditText>(R.id.central_search_input)
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                submitCentralSearch(); true
            } else false
        }

        findViewById<View>(R.id.header_more).setOnClickListener { toast() }
        findViewById<View>(R.id.header_tabs).setOnClickListener { openBrowser(null) }

        findViewById<ImageButton>(R.id.nav_back).setOnClickListener { toast() }
        findViewById<ImageButton>(R.id.nav_forward).setOnClickListener { toast() }
        findViewById<ImageButton>(R.id.nav_home).setOnClickListener { }
        findViewById<ImageButton>(R.id.nav_share).setOnClickListener { toast() }
        findViewById<ImageButton>(R.id.nav_tabs).setOnClickListener { openBrowser(null) }

        val shortcuts = listOf(
            Shortcut("Google", "https://www.google.com", "G"),
            Shortcut("YouTube", "https://www.youtube.com", "Y"),
            Shortcut("Wikipedia", "https://www.wikipedia.org", "W"),
            Shortcut("Amazon", "https://www.amazon.com.br", "A"),
            Shortcut("Reddit", "https://www.reddit.com", "R"),
            Shortcut("Not\u00edcias", "https://news.google.com", "N"),
            Shortcut("Clima", "https://www.google.com/search?q=clima", "C"),
            Shortcut("Adicionar", null, "+")
        )
        val quick = findViewById<RecyclerView>(R.id.quick_access_recycler)
        quick.layoutManager = GridLayoutManager(this, 4)
        quick.adapter = QuickAdapter(shortcuts) { item -> item.url?.let { openBrowser(it) } }
        quick.isNestedScrollingEnabled = false

        val categories = listOf("Para Voc\u00ea", "Tech", "Esportes", "Mundo")
        val catList = findViewById<RecyclerView>(R.id.category_recycler)
        catList.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        catList.adapter = CategoryAdapter(categories)

        val cards = listOf(
            DiscoverCard("The Green Cities of 2027: How Urban Forests Are Reshaping Our Future", "Tech \u2022 5 min \u2022 2h atr\u00e1s"),
            DiscoverCard("Global Space Mission Announces New Lunar Base Plans", "Mundo \u2022 3 min \u2022 1h atr\u00e1s")
        )
        val discover = findViewById<RecyclerView>(R.id.discover_recycler)
        discover.layoutManager = LinearLayoutManager(this)
        discover.adapter = DiscoverAdapter(cards) { card -> openBrowser(buildUrl(card.title)) }
        discover.isNestedScrollingEnabled = false
    }

    private fun submitCentralSearch() {
        val text = findViewById<EditText>(R.id.central_search_input).text.toString().trim()
        if (text.isEmpty()) { openBrowser(null); return }
        openBrowser(buildUrl(text))
    }

    private fun openBrowser(url: String?) {
        val intent = Intent(this, MainActivity::class.java)
        if (url != null) intent.putExtra("url", url)
        startActivity(intent)
    }

    private fun toast() = Toast.makeText(this, "Dispon\u00edvel na navega\u00e7\u00e3o", Toast.LENGTH_SHORT).show()

    private fun buildUrl(input: String): String {
        val value = input.trim()
        return when {
            value.startsWith("http://") || value.startsWith("https://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> SearchEngine.GOOGLE.template.format(Uri.encode(value))
        }
    }

    private inner class QuickAdapter(
        private val items: List<Shortcut>,
        private val onClick: (Shortcut) -> Unit
    ) : RecyclerView.Adapter<QuickAdapter.VH>() {
        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val icon: TextView = view.findViewById(R.id.quick_icon)
            val label: TextView = view.findViewById(R.id.quick_label)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_quick_access, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.icon.text = item.letter
            holder.icon.setTextColor(ContextCompat.getColor(this@HomeActivity, if (item.url == null) R.color.on_surface_muted else R.color.on_background))
            holder.label.text = item.label
            holder.itemView.setOnClickListener { onClick(item) }
        }
        override fun getItemCount(): Int = items.size
    }

    private inner class CategoryAdapter(private val items: List<String>) : RecyclerView.Adapter<CategoryAdapter.VH>() {
        inner class VH(val text: TextView) : RecyclerView.ViewHolder(text)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                setPadding(36, 16, 36, 16)
                textSize = 14f
                gravity = Gravity.CENTER
            }
            val lp = tv.layoutParams as RecyclerView.LayoutParams
            lp.setMargins(0, 0, 24, 0)
            tv.layoutParams = lp
            return VH(tv)
        }
        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.text.text = items[position]
            if (position == 0) {
                holder.text.background = ContextCompat.getDrawable(this@HomeActivity, R.drawable.bg_category_pill_selected)
                holder.text.setTextColor(ContextCompat.getColor(this@HomeActivity, R.color.on_background))
            } else {
                holder.text.background = ContextCompat.getDrawable(this@HomeActivity, R.drawable.bg_category_pill)
                holder.text.setTextColor(ContextCompat.getColor(this@HomeActivity, R.color.on_surface_muted))
            }
        }
        override fun getItemCount(): Int = items.size
    }

    private inner class DiscoverAdapter(
        private val items: List<DiscoverCard>,
        private val onClick: (DiscoverCard) -> Unit
    ) : RecyclerView.Adapter<DiscoverAdapter.VH>() {
        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.discover_title)
            val meta: TextView = view.findViewById(R.id.discover_meta)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_discover_card, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.text = item.title
            holder.meta.text = item.meta
            holder.itemView.setOnClickListener { onClick(item) }
        }
        override fun getItemCount(): Int = items.size
    }
}
