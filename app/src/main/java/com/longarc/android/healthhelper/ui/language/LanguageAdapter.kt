package com.longarc.android.healthhelper.ui.language

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R

class LanguageAdapter(
    private val items: List<LanguageActivity.LangItem>,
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
        holder.itemView.setOnClickListener { onClick(item.tag) }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view.findViewById(R.id.tv_lang)
    }
}
