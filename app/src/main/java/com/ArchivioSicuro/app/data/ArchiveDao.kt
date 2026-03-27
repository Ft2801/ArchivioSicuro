package com.archiviosicuro.app.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface ArchiveDao {

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND parentFolderId = :folderId ORDER BY type ASC, createdDate DESC")
    fun getItemsInFolder(folderId: Long): LiveData<List<ArchiveItem>>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND parentFolderId = :folderId")
    suspend fun getItemsInFolderSync(folderId: Long): List<ArchiveItem>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND parentFolderId = :folderId AND type = :type ORDER BY createdDate DESC")
    fun getItemsByType(type: ItemType, folderId: Long): LiveData<List<ArchiveItem>>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND parentFolderId = :folderId AND isFavorite = 1 ORDER BY type ASC, createdDate DESC")
    fun getFavoritesInFolder(folderId: Long): LiveData<List<ArchiveItem>>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%') AND parentFolderId = :folderId ORDER BY type ASC, createdDate DESC")
    fun searchItems(query: String, folderId: Long): LiveData<List<ArchiveItem>>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 1 ORDER BY trashedDate DESC")
    fun getTrashItems(): LiveData<List<ArchiveItem>>

    @Query("SELECT * FROM archive_items WHERE id = :id")
    suspend fun getItemById(id: Long): ArchiveItem?

    @Query("SELECT COUNT(*) FROM archive_items WHERE isInTrash = 0 AND parentFolderId = :folderId")
    suspend fun getItemCountInFolder(folderId: Long): Int

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0 AND type = 'FOLDER' ORDER BY title ASC")
    suspend fun getAllFolders(): List<ArchiveItem>

    @Query("SELECT * FROM archive_items WHERE isInTrash = 0")
    suspend fun getAllActiveItems(): List<ArchiveItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ArchiveItem): Long

    @Update
    suspend fun update(item: ArchiveItem)

    @Delete
    suspend fun delete(item: ArchiveItem)

    @Query("UPDATE archive_items SET isInTrash = 1, trashedDate = :date WHERE id = :id")
    suspend fun moveToTrash(id: Long, date: Long = System.currentTimeMillis())

    @Query("UPDATE archive_items SET isInTrash = 0, trashedDate = 0 WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("DELETE FROM archive_items WHERE isInTrash = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM archive_items WHERE isInTrash = 1 AND trashedDate < :cutoff")
    suspend fun deleteOldTrashItems(cutoff: Long)

    @Query("UPDATE archive_items SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE archive_items SET parentFolderId = :newParent WHERE id = :id")
    suspend fun moveItem(id: Long, newParent: Long)

    @Query("UPDATE archive_items SET title = :title WHERE id = :id")
    suspend fun renameItem(id: Long, title: String)

    @Query("UPDATE archive_items SET folderColor = :color WHERE id = :id")
    suspend fun setFolderColor(id: Long, color: String)
}