package com.archiviosicuro.app.ui.adapter

import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.data.ArchiveItem
import com.archiviosicuro.app.data.ItemType
import com.archiviosicuro.app.databinding.ItemArchiveBinding
import com.archiviosicuro.app.utils.FileHelper
import com.archiviosicuro.app.viewmodel.ArchiveViewModel
import com.bumptech.glide.Glide
import java.io.File

class ArchiveAdapter(
    private val context: Context,
    private val onItemClick: (ArchiveItem) -> Unit,
    private val onItemLongClick: (ArchiveItem) -> Unit,
    private val onFavoriteClick: (ArchiveItem) -> Unit,
    private val onItemCountRequest: (Long, (Int) -> Unit) -> Unit,
    private val viewModel: ArchiveViewModel
) : ListAdapter<ArchiveItem, ArchiveAdapter.ViewHolder>(DIFF) {

    var selectionMode = false
        set(value) { field = value; notifyDataSetChanged() }

    var selectedIds: MutableSet<Long> = mutableSetOf()
        set(value) { field = value; notifyDataSetChanged() }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ArchiveItem>() {
            override fun areItemsTheSame(a: ArchiveItem, b: ArchiveItem) = a.id == b.id
            override fun areContentsTheSame(a: ArchiveItem, b: ArchiveItem) = a == b
        }
    }

    inner class ViewHolder(val binding: ItemArchiveBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemArchiveBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val isDark = (context.applicationContext as ArchivioApp).preferencesManager.isDarkTheme()

        // Selection checkbox
        b.cbSelect.visibility = if (selectionMode) View.VISIBLE else View.GONE
        b.cbSelect.setOnCheckedChangeListener(null)
        b.cbSelect.isChecked = selectedIds.contains(item.id)
        b.cbSelect.setOnCheckedChangeListener { _, _ -> viewModel.toggleItemSelection(item.id) }

        // Card background
        b.card.setCardBackgroundColor(
            if (selectedIds.contains(item.id))
                ContextCompat.getColor(context, R.color.selection_overlay)
            else ContextCompat.getColor(context, if (isDark) R.color.card_dark else R.color.card_light)
        )

        // Title
        b.tvTitle.text = item.title.ifBlank {
            when (item.type) {
                ItemType.IMAGE -> "Immagine"
                ItemType.PDF -> "Documento PDF"
                ItemType.NOTE -> "Nota"
                ItemType.FOLDER -> "Cartella"
            }
        }

        // Type icon
        when (item.type) {
            ItemType.IMAGE -> {
                b.ivTypeIcon.setImageResource(R.drawable.ic_image)
                b.ivTypeIcon.colorFilter = PorterDuffColorFilter(ContextCompat.getColor(context, R.color.primary), PorterDuff.Mode.SRC_IN)
            }
            ItemType.PDF -> {
                b.ivTypeIcon.setImageResource(R.drawable.ic_pdf)
                b.ivTypeIcon.colorFilter = null
            }
            ItemType.NOTE -> {
                b.ivTypeIcon.setImageResource(R.drawable.ic_note)
                b.ivTypeIcon.colorFilter = PorterDuffColorFilter(ContextCompat.getColor(context, R.color.primary), PorterDuff.Mode.SRC_IN)
            }
            ItemType.FOLDER -> {
                b.ivTypeIcon.setImageResource(R.drawable.ic_folder)
                try {
                    b.ivTypeIcon.colorFilter = PorterDuffColorFilter(Color.parseColor(item.folderColor), PorterDuff.Mode.SRC_IN)
                } catch (_: Exception) {
                    b.ivTypeIcon.colorFilter = PorterDuffColorFilter(ContextCompat.getColor(context, R.color.folder_default), PorterDuff.Mode.SRC_IN)
                }
            }
        }

        // Favorite star
        b.ivFavorite.setImageResource(if (item.isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline)
        b.ivFavorite.setOnClickListener { onFavoriteClick(item) }

        // Content
        when (item.type) {
            ItemType.FOLDER -> {
                b.contentRow.visibility = View.GONE
                b.tvNoteContent.visibility = if (item.description.isNotBlank()) {
                    b.tvNoteContent.text = item.description; View.VISIBLE
                } else View.GONE
                b.tvItemCount.visibility = View.VISIBLE
                onItemCountRequest(item.id) { count ->
                    b.tvItemCount.text = context.getString(R.string.items_count, count)
                }
            }
            ItemType.NOTE -> {
                b.contentRow.visibility = View.GONE
                b.tvNoteContent.visibility = View.VISIBLE
                b.tvNoteContent.text = item.description
                b.tvItemCount.visibility = View.GONE
            }
            ItemType.IMAGE, ItemType.PDF -> {
                b.tvNoteContent.visibility = View.GONE
                b.tvItemCount.visibility = View.GONE
                val thumbPath = item.thumbnailPath.ifBlank { item.filePath }
                val hasPreview = thumbPath.isNotBlank() && File(thumbPath).exists()
                val hasDesc = item.description.isNotBlank()

                if (hasPreview || hasDesc) {
                    b.contentRow.visibility = View.VISIBLE
                    if (hasPreview) {
                        b.previewCard.visibility = View.VISIBLE
                        Glide.with(context).load(File(thumbPath)).centerCrop().into(b.ivPreview)
                    } else b.previewCard.visibility = View.GONE

                    if (hasDesc) {
                        b.tvDescription.visibility = View.VISIBLE
                        b.tvDescription.text = item.description
                    } else b.tvDescription.visibility = View.GONE
                } else {
                    b.contentRow.visibility = View.GONE
                }
            }
        }

        // Date
        b.tvDate.text = FileHelper.formatDate(item.createdDate)

        // Clicks
        b.card.setOnClickListener { onItemClick(item) }
        b.card.setOnLongClickListener { onItemLongClick(item); true }
    }
}