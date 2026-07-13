package com.example.tvlauncherdemo.apps

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tvlauncherdemo.R
import com.example.tvlauncherdemo.input.ConfirmKeyPolicy

class AppListAdapter(
    private val onAppClick: (InstalledApp) -> Unit,
) : RecyclerView.Adapter<AppListAdapter.AppViewHolder>() {
    private val items = mutableListOf<InstalledApp>()

    fun replaceItems(newItems: List<InstalledApp>) {
        val previousSize = items.size
        items.clear()
        if (previousSize > 0) notifyItemRangeRemoved(0, previousSize)
        items.addAll(newItems)
        if (newItems.isNotEmpty()) notifyItemRangeInserted(0, newItems.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_installed_app, parent, false)
        return AppViewHolder(view, onAppClick)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class AppViewHolder(
        itemView: View,
        onAppClick: (InstalledApp) -> Unit,
    ) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.app_icon)
        private val label: TextView = itemView.findViewById(R.id.app_label)
        private var boundApp: InstalledApp? = null

        init {
            itemView.setOnClickListener {
                boundApp?.let(onAppClick)
            }
            itemView.setOnKeyListener { view, keyCode, event ->
                if (!ConfirmKeyPolicy.isConfirmKey(keyCode)) {
                    return@setOnKeyListener false
                }
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    view.performClick()
                }
                true
            }
            itemView.setOnFocusChangeListener { view, hasFocus ->
                view.animate().cancel()
                view.animate()
                    .scaleX(if (hasFocus) 1.05f else 1f)
                    .scaleY(if (hasFocus) 1.05f else 1f)
                    .translationZ(if (hasFocus) view.resources.displayMetrics.density * 8f else 0f)
                    .setDuration(150L)
                    .start()
            }
        }

        fun bind(app: InstalledApp) {
            boundApp = app
            icon.setImageDrawable(app.icon)
            label.text = app.descriptor.label
            itemView.contentDescription = app.descriptor.label
        }
    }
}
