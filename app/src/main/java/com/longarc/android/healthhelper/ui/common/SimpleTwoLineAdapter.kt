package com.wilddream.wordwhisper.app.ui.common

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.wilddream.wordwhisper.app.R

class SimpleTwoLineAdapter(
    private var items: List<Pair<String, String>>,
    private val showArrow: Boolean = false,
    private val onClick: ((position: Int) -> Unit)? = null,
    private val onLongClick: ((position: Int) -> Unit)? = null
) : RecyclerView.Adapter<SimpleTwoLineAdapter.VH>() {

    fun submit(newItems: List<Pair<String, String>>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_simple_two_line, parent, false)
        return VH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.line1.text = item.first
        holder.line2.text = item.second
        holder.arrow.visibility = if (showArrow) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener {
            onClick?.invoke(position)
        }
        holder.itemView.setOnLongClickListener {
            if (onLongClick == null) return@setOnLongClickListener false
            onLongClick.invoke(position)
            true
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val line1: TextView = view.findViewById(R.id.tv_line_1)
        val line2: TextView = view.findViewById(R.id.tv_line_2)
        val arrow: ImageView = view.findViewById(R.id.iv_item_arrow)
    }
}
