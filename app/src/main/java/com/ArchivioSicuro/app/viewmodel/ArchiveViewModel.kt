package com.archiviosicuro.app.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.archiviosicuro.app.data.*
import com.archiviosicuro.app.utils.FileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).archiveDao()

    private val _currentFolderId = MutableLiveData(0L)
    val currentFolderId: LiveData<Long> = _currentFolderId

    private val _filterType = MutableLiveData(FilterType.ALL)

    private val _sortOrder = MutableLiveData(SortOrder.DATE_DESC)

    private val _searchQuery = MutableLiveData("")

    private val _selectionMode = MutableLiveData(false)
    val selectionMode: LiveData<Boolean> = _selectionMode

    private val _selectedItems = MutableLiveData<MutableSet<Long>>(mutableSetOf())
    val selectedItems: LiveData<MutableSet<Long>> = _selectedItems

    private val _folderPath = MutableLiveData<List<Pair<Long, String>>>(listOf(0L to "Archivio"))
    val folderPath: LiveData<List<Pair<Long, String>>> = _folderPath

    // Trigger che si aggiorna quando cambia qualsiasi parametro di filtro
    private val trigger = MediatorLiveData<Long>().apply {
        var counter = 0L
        addSource(_currentFolderId) { value = ++counter }
        addSource(_filterType) { value = ++counter }
        addSource(_sortOrder) { value = ++counter }
        addSource(_searchQuery) { value = ++counter }
    }

    val items: LiveData<List<ArchiveItem>> = trigger.switchMap {
        val folderId = _currentFolderId.value ?: 0L
        val filter = _filterType.value ?: FilterType.ALL
        val sort = _sortOrder.value ?: SortOrder.DATE_DESC
        val query = _searchQuery.value ?: ""

        val source: LiveData<List<ArchiveItem>> = when {
            query.isNotBlank() -> dao.searchItems(query, folderId)
            filter == FilterType.IMAGES -> dao.getItemsByType(ItemType.IMAGE, folderId)
            filter == FilterType.PDF -> dao.getItemsByType(ItemType.PDF, folderId)
            filter == FilterType.NOTES -> dao.getItemsByType(ItemType.NOTE, folderId)
            filter == FilterType.FAVORITES -> dao.getFavoritesInFolder(folderId)
            else -> dao.getItemsInFolder(folderId)
        }

        source.map { list -> sortItems(list, sort) }
    }

    private fun sortItems(list: List<ArchiveItem>, sort: SortOrder): List<ArchiveItem> {
        val folders = list.filter { it.type == ItemType.FOLDER }
        val files = list.filter { it.type != ItemType.FOLDER }

        val sortedFolders = when (sort) {
            SortOrder.NAME_ASC -> folders.sortedBy { it.title.lowercase() }
            SortOrder.NAME_DESC -> folders.sortedByDescending { it.title.lowercase() }
            SortOrder.DATE_ASC -> folders.sortedBy { it.createdDate }
            SortOrder.DATE_DESC -> folders.sortedByDescending { it.createdDate }
        }

        val sortedFiles = when (sort) {
            SortOrder.NAME_ASC -> files.sortedBy { it.title.lowercase() }
            SortOrder.NAME_DESC -> files.sortedByDescending { it.title.lowercase() }
            SortOrder.DATE_ASC -> files.sortedBy { it.createdDate }
            SortOrder.DATE_DESC -> files.sortedByDescending { it.createdDate }
        }

        return sortedFolders + sortedFiles
    }

    fun navigateToFolder(folderId: Long, folderName: String) {
        _currentFolderId.value = folderId
        val path = _folderPath.value?.toMutableList() ?: mutableListOf()
        path.add(folderId to folderName)
        _folderPath.value = path
        clearSelection()
    }

    fun updateItem(item: ArchiveItem) {
        viewModelScope.launch { dao.update(item) }
    }

    fun navigateUp(): Boolean {
        val path = _folderPath.value?.toMutableList() ?: return false
        if (path.size <= 1) return false
        path.removeAt(path.lastIndex)
        _folderPath.value = path
        _currentFolderId.value = path.last().first
        clearSelection()
        return true
    }

    fun navigateToPathIndex(index: Int) {
        val path = _folderPath.value?.toMutableList() ?: return
        if (index >= path.size) return
        val newPath = path.subList(0, index + 1).toMutableList()
        _folderPath.value = newPath
        _currentFolderId.value = newPath.last().first
        clearSelection()
    }

    fun setFilter(filter: FilterType) {
        _filterType.value = filter
    }

    fun setSortOrder(sort: SortOrder) {
        _sortOrder.value = sort
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleItemSelection(id: Long) {
        val set = _selectedItems.value?.toMutableSet() ?: mutableSetOf()
        if (set.contains(id)) set.remove(id) else set.add(id)
        _selectedItems.value = set
        _selectionMode.value = set.isNotEmpty()
    }

    fun selectAll(ids: List<Long>) {
        _selectedItems.value = ids.toMutableSet()
        _selectionMode.value = true
    }

    fun clearSelection() {
        _selectedItems.value = mutableSetOf()
        _selectionMode.value = false
    }

    fun insertItem(item: ArchiveItem, callback: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val id = dao.insert(item)
            callback?.invoke(id)
        }
    }

    fun moveToTrash(ids: List<Long>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val item = dao.getItemById(id)
                if (item?.type == ItemType.FOLDER) {
                    moveToTrashRecursive(id)
                }
                dao.moveToTrash(id)
            }
            clearSelection()
        }
    }

    private suspend fun moveToTrashRecursive(folderId: Long) {
        val children = dao.getItemsInFolderSync(folderId)
        children.forEach { child ->
            if (child.type == ItemType.FOLDER) {
                moveToTrashRecursive(child.id)
            }
            dao.moveToTrash(child.id)
        }
    }

    fun restoreFromTrash(ids: List<Long>) {
        viewModelScope.launch {
            ids.forEach { dao.restoreFromTrash(it) }
        }
    }

    fun deletePermanently(ids: List<Long>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val item = dao.getItemById(id)
                item?.let {
                    FileHelper.deleteFileIfExists(it.filePath)
                    FileHelper.deleteFileIfExists(it.thumbnailPath)
                    dao.delete(it)
                }
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch { dao.emptyTrash() }
    }

    fun toggleFavorite(id: Long, current: Boolean) {
        viewModelScope.launch { dao.setFavorite(id, !current) }
    }

    fun moveItems(ids: List<Long>, targetFolderId: Long) {
        viewModelScope.launch {
            ids.forEach { dao.moveItem(it, targetFolderId) }
            clearSelection()
        }
    }

    fun renameItem(id: Long, newTitle: String) {
        viewModelScope.launch { dao.renameItem(id, newTitle) }
    }

    fun setFolderColor(id: Long, color: String) {
        viewModelScope.launch { dao.setFolderColor(id, color) }
    }

    fun duplicateItem(item: ArchiveItem) {
        viewModelScope.launch {
            val copy = item.copy(
                id = 0,
                title = item.title + " (copia)",
                createdDate = System.currentTimeMillis()
            )
            dao.insert(copy)
        }
    }

    suspend fun getItemCount(folderId: Long): Int {
        return withContext(Dispatchers.IO) {
            dao.getItemCountInFolder(folderId)
        }
    }

    fun getTrashItems(): LiveData<List<ArchiveItem>> = dao.getTrashItems()

    suspend fun getAllFolders(): List<ArchiveItem> {
        return withContext(Dispatchers.IO) { dao.getAllFolders() }
    }
}

enum class FilterType {
    ALL, IMAGES, PDF, NOTES, FAVORITES
}

enum class SortOrder {
    NAME_ASC, NAME_DESC, DATE_ASC, DATE_DESC
}