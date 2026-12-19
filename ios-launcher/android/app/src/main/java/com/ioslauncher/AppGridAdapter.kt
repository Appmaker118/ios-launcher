package com.ioslauncher

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppGridAdapter(
    context: Context,
    private val packageNames: List<String>,
    private val onAppClick: (String) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val name: TextView = view.findViewById(R.id.appName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.app_grid_item, parent, false)
        return AppViewHolder(view)
    }

    override fun getItemCount(): Int = packageNames.size

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val packageName = packageNames[position]
        val pm = context.packageManager

        try {
            val info: ApplicationInfo = pm.getApplicationInfo(packageName, 0)
            holder.icon.setImageDrawable(info.loadIcon(pm))
            holder.name.text = pm.getApplicationLabel(info)
        } catch (e: Exception) {
            // Fallback for system apps not found by name
            holder.icon.setImageResource(android.R.drawable.ic_menu_add)
            holder.name.text = packageName
        }

        holder.itemView.setOnClickListener {
            onAppClick(packageName)
        }
    }
}