package com.longarc.android.healthhelper.ui.language

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R

class LanguageAdapter(
    private val items: List<LanguageActivity.LangItem>,
    private var selectedTag: String,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.VH>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_language, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.text.text = item.name
        val selected = item.tag == selectedTag
        holder.text.setBackgroundResource(
            if (selected) R.drawable.bg_lang_selected else R.drawable.bg_lang_unselected
        )
        holder.text.setTextColor(
            holder.itemView.context.getColor(if (selected) R.color.primary_green_dark else R.color.text_primary)
        )
        holder.text.setTypeface(holder.text.typeface, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)

        holder.itemView.setOnClickListener {
            if (selectedTag != item.tag) {
                val oldTag = selectedTag
                selectedTag = item.tag
                val oldIndex = items.indexOfFirst { it.tag == oldTag }
                if (oldIndex >= 0) notifyItemChanged(oldIndex)
                notifyItemChanged(position)
            }
            onClick(item.tag)
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view.findViewById(R.id.tv_lang)
    }
}
