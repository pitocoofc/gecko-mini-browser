package com.example.geckominibrowser

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class NewsAdapter(
    private val items: MutableList<NewsItem>,
    private val showImages: Boolean,
    private val onClick: (NewsItem) -> Unit
) : RecyclerView.Adapter<NewsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.news_image)
        val title: TextView = view.findViewById(R.id.news_title)
        val meta: TextView = view.findViewById(R.id.news_meta)
    }

    fun submit(list: List<NewsItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    fun append(list: List<NewsItem>) {
        if (list.isEmpty()) return
        val start = items.size
        items.addAll(list)
        notifyItemRangeInserted(start, list.size)
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_news_card, parent, false)
        )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        val time = item.relativeTime()
        val meta = if (time.isBlank()) item.source else "${item.source} \u2022 $time"
        holder.meta.text = meta
        if (showImages) {
            holder.image.visibility = View.VISIBLE
            ImageLoader.load(item.imageUrl, holder.image, 0)
        } else {
            holder.image.setImageDrawable(null)
            holder.image.visibility = View.INVISIBLE
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }
}
