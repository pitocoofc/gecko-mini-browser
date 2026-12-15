package com.example.geckominibrowser

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class QuickAccessAdapter(
    private val items: MutableList<QuickAccessItem>,
    private val onClick: (QuickAccessItem) -> Unit,
    private val onAdd: () -> Unit,
    private val onLongClick: (QuickAccessItem, Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_ITEM = 0
        private const val TYPE_ADD = 1
    }

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.quick_icon)
        val label: TextView = view.findViewById(R.id.quick_label)
    }

    override fun getItemCount(): Int = items.size + 1

    override fun getItemViewType(position: Int): Int =
        if (position == items.size) TYPE_ADD else TYPE_ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quick_access, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val vh = holder as ItemViewHolder
        val context = holder.itemView.context
        if (position == items.size) {
            vh.icon.setImageResource(R.drawable.ic_add)
            vh.icon.setColorFilter(context.getColor(R.color.on_surface_muted))
            vh.label.text = context.getString(R.string.quick_add)
            vh.itemView.setOnClickListener { onAdd() }
            vh.itemView.setOnLongClickListener { false }
            return
        }
        val item = items[position]
        vh.icon.setImageResource(item.iconRes())
        vh.icon.clearColorFilter()
        vh.label.text = item.label
        vh.itemView.setOnClickListener { onClick(item) }
        vh.itemView.setOnLongClickListener {
            onLongClick(item, position)
            true
        }
    }
}
