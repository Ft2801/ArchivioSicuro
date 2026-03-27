package com.archiviosicuro.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "archive_items")
data class ArchiveItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val type: ItemType = ItemType.NOTE,
    val filePath: String = "",
    val thumbnailPath: String = "",
    val parentFolderId: Long = 0,
    val folderColor: String = "#FFA726",
    val isFavorite: Boolean = false,
    val isInTrash: Boolean = false,
    val trashedDate: Long = 0,
    val createdDate: Long = System.currentTimeMillis(),
    val fileSize: Long = 0
)

enum class ItemType {
    IMAGE, PDF, NOTE, FOLDER
}