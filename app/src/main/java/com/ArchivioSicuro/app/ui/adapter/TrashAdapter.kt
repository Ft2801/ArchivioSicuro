package com.archiviosicuro.app.ui.adapter

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.archiviosicuro.app.R
import com.archiviosicuro.app.data.ArchiveItem
import com.archiviosicuro.app.data.ItemType
import com.archiviosicuro.app.databinding.ItemTrashBinding
import com.archiviosicuro.app.utils.FileHelper

class TrashAdapter(
    private val onRestore: (ArchiveItem) -> Unit,
    private val onDeleteForever: (ArchiveItem) -> Unit
) : ListAdapter<ArchiveItem, TrashAdapter.ViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ArchiveItem>() {
            override fun areItemsTheSame(a: ArchiveItem, b: ArchiveItem) = a.id == b.id
            override fun areContentsTheSame(a: ArchiveItem, b: ArchiveItem) = a == b
        }
    }

    inner class ViewHolder(val binding: ItemTrashBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemTrashBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val ctx = holder.itemView.context

        b.tvTitle.text = item.title.ifBlank { "Senza titolo" }
        b.tvDate.text = "Eliminato il ${FileHelper.formatDate(item.trashedDate)}"

        val icon = when (item.type) {
            ItemType.IMAGE -> R.drawable.ic_image
            ItemType.PDF -> R.drawable.ic_pdf
            ItemType.NOTE -> R.drawable.ic_note
            ItemType.FOLDER -> R.drawable.ic_folder
        }
        b.ivTypeIcon.setImageResource(icon)
        if (item.type != ItemType.PDF) {
            b.ivTypeIcon.colorFilter = PorterDuffColorFilter(ContextCompat.getColor(ctx, R.color.primary), PorterDuff.Mode.SRC_IN)
        } else {
            b.ivTypeIcon.colorFilter = null
        }

        b.btnRestore.setOnClickListener { onRestore(item) }
        b.btnDeleteForever.setOnClickListener { onDeleteForever(item) }
    }
}