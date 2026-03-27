package com.archiviosicuro.app.ui.adapter

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.archiviosicuro.app.R
import com.archiviosicuro.app.data.ArchiveItem

class FolderPickAdapter(
    private val folders: List<ArchiveItem>,
    private val onFolderPicked: (ArchiveItem) -> Unit
) : RecyclerView.Adapter<FolderPickAdapter.ViewHolder>() {

    inner class ViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val ivFolder: ImageView = view.findViewById(R.id.ivFolder)
        val tvName: TextView = view.findViewById(R.id.tvFolderName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_folder_pick, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val folder = folders[position]
        holder.tvName.text = folder.title
        try {
            holder.ivFolder.colorFilter = PorterDuffColorFilter(Color.parseColor(folder.folderColor), PorterDuff.Mode.SRC_IN)
        } catch (_: Exception) {}
        holder.itemView.setOnClickListener { onFolderPicked(folder) }
    }

    override fun getItemCount() = folders.size
}