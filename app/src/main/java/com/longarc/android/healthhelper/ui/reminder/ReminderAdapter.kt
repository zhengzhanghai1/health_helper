package com.longarc.android.healthhelper.ui.reminder

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.model.Reminder

class ReminderAdapter(
    private var items: List<ReminderRow>,
    private val onToggle: (Reminder, Boolean) -> Unit,
    private val onLongClick: (Reminder) -> Unit
) : RecyclerView.Adapter<ReminderAdapter.VH>() {

    data class ReminderRow(
        val reminder: Reminder,
        val line1: String,
        val line2: String
    )

    fun submit(newItems: List<ReminderRow>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_reminder, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.line1.text = item.line1
        holder.line2.text = item.line2

        holder.switch.setOnCheckedChangeListener(null)
        holder.switch.isChecked = item.reminder.enabled
        holder.switch.setOnCheckedChangeListener { _, isChecked ->
            onToggle(item.reminder, isChecked)
        }

        holder.itemView.setOnLongClickListener {
            onLongClick(item.reminder)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val line1: TextView = view.findViewById(R.id.tv_line_1)
        val line2: TextView = view.findViewById(R.id.tv_line_2)
        val switch: Switch = view.findViewById(R.id.sw_enabled)
    }
}
