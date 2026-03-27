package com.archiviosicuro.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.data.ArchiveItem
import com.archiviosicuro.app.data.ItemType
import com.archiviosicuro.app.databinding.ActivityMainBinding
import com.archiviosicuro.app.ui.adapter.ArchiveAdapter
import com.archiviosicuro.app.ui.adapter.ColorAdapter
import com.archiviosicuro.app.ui.adapter.FolderPickAdapter
import com.archiviosicuro.app.utils.FileHelper
import com.archiviosicuro.app.viewmodel.ArchiveViewModel
import com.archiviosicuro.app.viewmodel.FilterType
import com.archiviosicuro.app.viewmodel.SortOrder
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: ArchiveViewModel
    private lateinit var adapter: ArchiveAdapter
    private lateinit var app: ArchivioApp
    private var fabMenuOpen = false
    private var backPressedTime = 0L
    private var pendingFileUri: Uri? = null
    private var alphaAsc = true
    private var dateAsc = false

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        // Quando torniamo dal file picker, aggiorniamo il timestamp
        // così onResume non triggera il lock
        app.lastForegroundTime = System.currentTimeMillis()
        uri?.let { handleFileSelected(it) }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        app.lastForegroundTime = System.currentTimeMillis()
        if (granted) launchFilePicker()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) {
            setTheme(R.style.Theme_ArchivioSicuro_Dark)
        } else {
            setTheme(R.style.Theme_ArchivioSicuro_Light)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[ArchiveViewModel::class.java]

        setupToolbar()
        setupRecyclerView()
        setupSearchAndFilter()
        setupFab()
        setupSelectionBar()
        observeData()
    }

    override fun onResume() {
        super.onResume()
        // Controlla se deve bloccare l'app
        if (app.shouldLock()) {
            app.isAuthenticated = false
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        // Aggiorna il timestamp ogni volta che torniamo in foreground
        app.lastForegroundTime = System.currentTimeMillis()
    }

    override fun onPause() {
        super.onPause()
        // Salva il momento in cui lasciamo il foreground
        app.lastForegroundTime = System.currentTimeMillis()
    }

    // RIMOSSO onStop() - non serve più resettare isAuthenticated qui

    private fun setupToolbar() {
        binding.btnSettings.setOnClickListener {
            // Aggiorna timestamp prima di aprire settings
            app.lastForegroundTime = System.currentTimeMillis()
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnTrash.setOnClickListener {
            app.lastForegroundTime = System.currentTimeMillis()
            startActivity(Intent(this, TrashActivity::class.java))
        }
    }

    private fun setupRecyclerView() {
        adapter = ArchiveAdapter(
            context = this,
            onItemClick = { item -> handleItemClick(item) },
            onItemLongClick = { item -> handleItemLongClick(item) },
            onFavoriteClick = { item -> viewModel.toggleFavorite(item.id, item.isFavorite) },
            onItemCountRequest = { folderId, callback ->
                lifecycleScope.launch {
                    val count = viewModel.getItemCount(folderId)
                    callback(count)
                }
            },
            viewModel = viewModel
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSearchAndFilter() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val filterOptions = arrayOf(
            getString(R.string.filter_all),
            getString(R.string.filter_images),
            getString(R.string.filter_pdf),
            getString(R.string.filter_notes),
            getString(R.string.filter_favorites)
        )
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterOptions)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerFilter.adapter = spinnerAdapter
        binding.spinnerFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                (view as? TextView)?.setTextColor(
                    ContextCompat.getColor(this@MainActivity, R.color.on_primary)
                )
                val filter = when (pos) {
                    1 -> FilterType.IMAGES
                    2 -> FilterType.PDF
                    3 -> FilterType.NOTES
                    4 -> FilterType.FAVORITES
                    else -> FilterType.ALL
                }
                viewModel.setFilter(filter)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.btnSortAlpha.setOnClickListener {
            alphaAsc = !alphaAsc
            viewModel.setSortOrder(if (alphaAsc) SortOrder.NAME_ASC else SortOrder.NAME_DESC)
        }
        binding.btnSortDate.setOnClickListener {
            dateAsc = !dateAsc
            viewModel.setSortOrder(if (dateAsc) SortOrder.DATE_ASC else SortOrder.DATE_DESC)
        }
    }

    private fun setupFab() {
        binding.fabMain.setOnClickListener { toggleFabMenu() }
        binding.fabAddFile.setOnClickListener {
            toggleFabMenu()
            checkPermissionAndPickFile()
        }
        binding.fabAddNote.setOnClickListener {
            toggleFabMenu()
            showAddNoteDialog()
        }
        binding.fabAddFolder.setOnClickListener {
            toggleFabMenu()
            showAddFolderDialog()
        }
    }

    private fun toggleFabMenu() {
        fabMenuOpen = !fabMenuOpen
        val vis = if (fabMenuOpen) View.VISIBLE else View.GONE
        binding.fabAddFile.visibility = vis
        binding.fabAddNote.visibility = vis
        binding.fabAddFolder.visibility = vis
        binding.labelAddFile.visibility = vis
        binding.labelAddNote.visibility = vis
        binding.labelAddFolder.visibility = vis
        binding.fabMain.animate().rotation(if (fabMenuOpen) 45f else 0f).setDuration(200).start()
    }

    private fun setupSelectionBar() {
        binding.btnCancelSelection.setOnClickListener { viewModel.clearSelection() }
        binding.btnDeleteSelected.setOnClickListener { deleteSelectedItems() }
        binding.btnSelectAll.setOnClickListener {
            val allIds = adapter.currentList.map { it.id }
            viewModel.selectAll(allIds)
        }
        binding.btnMoveSelected.setOnClickListener { showMoveDialog() }
    }

    private fun observeData() {
        viewModel.items.observe(this) { items ->
            adapter.submitList(items)
            binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerView.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.selectionMode.observe(this) { inSelection ->
            binding.selectionBar.visibility = if (inSelection) View.VISIBLE else View.GONE
            adapter.selectionMode = inSelection
        }

        viewModel.selectedItems.observe(this) { selected ->
            binding.tvSelectionCount.text = "${selected.size} selezionati"
            adapter.selectedIds = selected
        }

        viewModel.folderPath.observe(this) { path ->
            updateBreadcrumb(path)
        }
    }

    private fun updateBreadcrumb(path: List<Pair<Long, String>>) {
        binding.breadcrumbContainer.removeAllViews()
        path.forEachIndexed { index, (_, name) ->
            if (index > 0) {
                val sep = TextView(this).apply {
                    text = " › "
                    textSize = 14f
                }
                binding.breadcrumbContainer.addView(sep)
            }
            val tv = TextView(this).apply {
                text = name
                textSize = 14f
                setPadding(16, 8, 16, 8)
                if (index < path.lastIndex) {
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.primary))
                    background = ContextCompat.getDrawable(
                        this@MainActivity, R.drawable.bg_breadcrumb
                    )
                }
                setOnClickListener { viewModel.navigateToPathIndex(index) }
            }
            binding.breadcrumbContainer.addView(tv)
        }
        binding.breadcrumbScroll.post {
            binding.breadcrumbScroll.fullScroll(View.FOCUS_RIGHT)
        }
    }

    private fun handleItemClick(item: ArchiveItem) {
        if (viewModel.selectionMode.value == true) {
            viewModel.toggleItemSelection(item.id)
            return
        }
        // Aggiorna timestamp prima di aprire altri activity
        app.lastForegroundTime = System.currentTimeMillis()
        when (item.type) {
            ItemType.FOLDER -> viewModel.navigateToFolder(item.id, item.title)
            ItemType.IMAGE -> startActivity(
                Intent(this, ImageViewerActivity::class.java).apply {
                    putExtra("file_path", item.filePath)
                    putExtra("title", item.title)
                }
            )
            ItemType.PDF -> startActivity(
                Intent(this, PdfViewerActivity::class.java).apply {
                    putExtra("file_path", item.filePath)
                    putExtra("title", item.title)
                }
            )
            ItemType.NOTE -> startActivity(
                Intent(this, NoteViewerActivity::class.java).apply {
                    putExtra("title", item.title)
                    putExtra("content", item.description)
                }
            )
        }
    }

    private fun handleItemLongClick(item: ArchiveItem) {
        if (viewModel.selectionMode.value == true) {
            viewModel.toggleItemSelection(item.id)
            return
        }
        showItemContextMenu(item)
    }

    private fun showItemContextMenu(item: ArchiveItem) {
        val options = mutableListOf<String>()
        options.add("Modifica")
        options.add(if (item.isFavorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti")
        options.add(getString(R.string.move_to))
        if (item.type != ItemType.FOLDER) options.add(getString(R.string.duplicate))
        options.add(getString(R.string.info))
        options.add(getString(R.string.delete))

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(item.title.ifBlank { "Elemento" })
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    "Modifica" -> showEditDialog(item)
                    "Aggiungi ai preferiti", "Rimuovi dai preferiti" ->
                        viewModel.toggleFavorite(item.id, item.isFavorite)
                    getString(R.string.move_to) -> showMoveDialogImpl(listOf(item.id))
                    getString(R.string.duplicate) -> viewModel.duplicateItem(item)
                    getString(R.string.info) -> showInfoDialog(item)
                    getString(R.string.delete) -> {
                        AlertDialog.Builder(this, R.style.DialogStyle)
                            .setTitle(R.string.confirm_delete)
                            .setMessage(
                                if (item.type == ItemType.FOLDER)
                                    R.string.confirm_delete_folder_msg
                                else R.string.confirm_delete_msg
                            )
                            .setPositiveButton(R.string.delete) { _, _ ->
                                viewModel.moveToTrash(listOf(item.id))
                            }
                            .setNegativeButton(R.string.cancel, null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun showEditDialog(item: ArchiveItem) {
        when (item.type) {
            ItemType.NOTE -> showEditNoteDialog(item)
            ItemType.FOLDER -> showEditFolderDialog(item)
            ItemType.IMAGE, ItemType.PDF -> showEditFileDialog(item)
        }
    }

    private fun showEditNoteDialog(item: ArchiveItem) {
        val view = layoutInflater.inflate(R.layout.dialog_add_note, null)
        val etTitle = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etNoteTitle
        )
        val etContent = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etNoteContent
        )

        // Pre-popola i campi con i valori esistenti
        etTitle.setText(item.title)
        etContent.setText(item.description)

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle("Modifica Nota")
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val newTitle = etTitle.text.toString().trim()
                val newContent = etContent.text.toString().trim()

                if (newContent.isBlank()) {
                    Toast.makeText(this, "Il testo non può essere vuoto", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updated = item.copy(
                    title = newTitle.ifBlank { "Nota" },
                    description = newContent
                )
                viewModel.updateItem(updated)
                Toast.makeText(this, "Nota aggiornata!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showEditFileDialog(item: ArchiveItem) {
        val view = layoutInflater.inflate(R.layout.dialog_add_file, null)
        val etTitle = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFileTitle
        )
        val etDesc = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFileDescription
        )

        // Pre-popola i campi con i valori esistenti
        etTitle.setText(item.title)
        etDesc.setText(item.description)

        val typeLabel = if (item.type == ItemType.IMAGE) "Immagine" else "PDF"

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle("Modifica $typeLabel")
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val newTitle = etTitle.text.toString().trim()
                val newDesc = etDesc.text.toString().trim()

                val updated = item.copy(
                    title = newTitle.ifBlank { item.title },
                    description = newDesc
                )
                viewModel.updateItem(updated)
                Toast.makeText(this, "$typeLabel aggiornata!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showEditFolderDialog(item: ArchiveItem) {
        val colors = listOf(
            "#FFA726", "#EF5350", "#EC407A", "#AB47BC", "#7E57C2",
            "#5C6BC0", "#42A5F5", "#26C6DA", "#26A69A", "#66BB6A",
            "#D4E157", "#FFEE58", "#8D6E63", "#BDBDBD"
        )
        var selectedColor = item.folderColor

        val view = layoutInflater.inflate(R.layout.dialog_add_folder, null)
        val etName = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFolderName
        )
        val etDesc = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFolderDescription
        )
        val rvColors = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvColors)

        // Pre-popola i campi con i valori esistenti
        etName.setText(item.title)
        etDesc.setText(item.description)

        rvColors.layoutManager = GridLayoutManager(this, 7)
        rvColors.adapter = ColorAdapter(colors, selectedColor) { color ->
            selectedColor = color
        }

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle("Modifica Cartella")
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val newName = etName.text.toString().trim()

                if (newName.isBlank()) {
                    Toast.makeText(this, "Il nome è obbligatorio", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updated = item.copy(
                    title = newName,
                    description = etDesc.text.toString().trim(),
                    folderColor = selectedColor
                )
                viewModel.updateItem(updated)
                Toast.makeText(this, "Cartella aggiornata!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showInfoDialog(item: ArchiveItem) {
        val typeStr = when (item.type) {
            ItemType.IMAGE -> "Immagine"
            ItemType.PDF -> "PDF"
            ItemType.NOTE -> "Nota Testuale"
            ItemType.FOLDER -> "Cartella"
        }
        val info = buildString {
            appendLine(getString(R.string.created_on, FileHelper.formatDate(item.createdDate)))
            appendLine(getString(R.string.file_type, typeStr))
            if (item.fileSize > 0) appendLine(
                getString(R.string.file_size, FileHelper.formatFileSize(item.fileSize))
            )
            if (item.filePath.isNotBlank()) appendLine(
                getString(R.string.file_path, item.filePath)
            )
        }
        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(R.string.info)
            .setMessage(info)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showColorPickerDialog(item: ArchiveItem) {
        val colors = listOf(
            "#FFA726", "#EF5350", "#EC407A", "#AB47BC", "#7E57C2",
            "#5C6BC0", "#42A5F5", "#26C6DA", "#26A69A", "#66BB6A",
            "#D4E157", "#FFEE58", "#8D6E63", "#BDBDBD"
        )
        var selectedColor = item.folderColor
        val rv = androidx.recyclerview.widget.RecyclerView(this)
        rv.layoutManager = GridLayoutManager(this, 7)
        rv.setPadding(32, 16, 32, 16)
        val colorAdapter = ColorAdapter(colors, selectedColor) { color -> selectedColor = color }
        rv.adapter = colorAdapter

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(R.string.folder_color)
            .setView(rv)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.setFolderColor(item.id, selectedColor)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showMoveDialog() {
        val ids = viewModel.selectedItems.value?.toList() ?: return
        showMoveDialogImpl(ids)
    }

    private fun showMoveDialogImpl(itemIds: List<Long>) {
        lifecycleScope.launch {
            val folders = viewModel.getAllFolders().filter { it.id !in itemIds }
            val options = mutableListOf(
                ArchiveItem(id = 0, title = "📁 Archivio (Root)", type = ItemType.FOLDER)
            )
            options.addAll(folders)

            val view = layoutInflater.inflate(R.layout.dialog_move_to, null)
            val rv = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvFolders)

            val dialog = AlertDialog.Builder(this@MainActivity, R.style.DialogStyle)
                .setTitle(R.string.select_destination)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .create()

            rv.layoutManager = LinearLayoutManager(this@MainActivity)
            rv.adapter = FolderPickAdapter(options) { folder ->
                viewModel.moveItems(itemIds, folder.id)
                viewModel.clearSelection()
                dialog.dismiss()
                Toast.makeText(this@MainActivity, "Spostato!", Toast.LENGTH_SHORT).show()
            }
            dialog.show()
        }
    }

    private fun deleteSelectedItems() {
        val ids = viewModel.selectedItems.value?.toList() ?: return
        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(R.string.confirm_delete)
            .setMessage(R.string.confirm_delete_msg)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.moveToTrash(ids) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun checkPermissionAndPickFile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.READ_MEDIA_IMAGES
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
            } else launchFilePicker()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.READ_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else launchFilePicker()
        } else launchFilePicker()
    }

    private fun launchFilePicker() {
        filePickerLauncher.launch("*/*")
    }

    private fun handleFileSelected(uri: Uri) {
        val mimeType = contentResolver.getType(uri) ?: return
        when {
            mimeType.startsWith("image/") -> {
                val ext = FileHelper.getFileExtension(this, uri)
                if (ext !in listOf("png", "jpg", "jpeg")) {
                    Toast.makeText(this, "Formato non supportato", Toast.LENGTH_SHORT).show()
                    return
                }
                pendingFileUri = uri
                showAddFileDetailsDialog(ItemType.IMAGE)
            }
            mimeType == "application/pdf" -> {
                pendingFileUri = uri
                showAddFileDetailsDialog(ItemType.PDF)
            }
            else -> Toast.makeText(
                this,
                "Formato non supportato. Usa immagini (PNG/JPG) o PDF.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showAddFileDetailsDialog(type: ItemType) {
        val view = layoutInflater.inflate(R.layout.dialog_add_file, null)
        val etTitle = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFileTitle
        )
        val etDesc = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFileDescription
        )

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(if (type == ItemType.IMAGE) "Aggiungi Immagine" else "Aggiungi PDF")
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                saveFile(type, etTitle.text.toString().trim(), etDesc.text.toString().trim())
            }
            .setNegativeButton(R.string.cancel) { _, _ -> pendingFileUri = null }
            .setOnCancelListener { pendingFileUri = null }
            .show()
    }

    private fun saveFile(type: ItemType, title: String, description: String) {
        val uri = pendingFileUri ?: return
        pendingFileUri = null
        lifecycleScope.launch {
            val fileName = FileHelper.generateUniqueFileName(
                FileHelper.getFileName(this@MainActivity, uri)
            )
            val file = FileHelper.copyFileFromUri(this@MainActivity, uri, fileName)
            if (file == null) {
                Toast.makeText(this@MainActivity, "Errore nel salvataggio", Toast.LENGTH_SHORT)
                    .show()
                return@launch
            }
            val thumbFile = when (type) {
                ItemType.PDF -> FileHelper.generatePdfThumbnail(this@MainActivity, file)
                ItemType.IMAGE -> FileHelper.generateImageThumbnail(this@MainActivity, file)
                else -> null
            }
            val item = ArchiveItem(
                title = title.ifBlank { fileName.substringBeforeLast(".") },
                description = description,
                type = type,
                filePath = file.absolutePath,
                thumbnailPath = thumbFile?.absolutePath ?: "",
                parentFolderId = viewModel.currentFolderId.value ?: 0L,
                fileSize = file.length(),
                createdDate = System.currentTimeMillis()
            )
            viewModel.insertItem(item)
            Toast.makeText(this@MainActivity, "File aggiunto!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAddNoteDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_note, null)
        val etTitle = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etNoteTitle
        )
        val etContent = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etNoteContent
        )

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(R.string.add_note)
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val content = etContent.text.toString().trim()
                if (content.isBlank()) {
                    Toast.makeText(this, "La nota non può essere vuota", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val item = ArchiveItem(
                    title = etTitle.text.toString().trim().ifBlank { "Nota" },
                    description = content,
                    type = ItemType.NOTE,
                    parentFolderId = viewModel.currentFolderId.value ?: 0L,
                    createdDate = System.currentTimeMillis()
                )
                viewModel.insertItem(item)
                Toast.makeText(this, "Nota aggiunta!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showAddFolderDialog() {
        val colors = listOf(
            "#FFA726", "#EF5350", "#EC407A", "#AB47BC", "#7E57C2",
            "#5C6BC0", "#42A5F5", "#26C6DA", "#26A69A", "#66BB6A",
            "#D4E157", "#FFEE58", "#8D6E63", "#BDBDBD"
        )
        var selectedColor = colors[0]

        val view = layoutInflater.inflate(R.layout.dialog_add_folder, null)
        val etName = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFolderName
        )
        val etDesc = view.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etFolderDescription
        )
        val rvColors = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvColors)

        rvColors.layoutManager = GridLayoutManager(this, 7)
        rvColors.adapter = ColorAdapter(colors, selectedColor) { color -> selectedColor = color }

        AlertDialog.Builder(this, R.style.DialogStyle)
            .setTitle(R.string.add_folder)
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isBlank()) {
                    Toast.makeText(this, "Il nome è obbligatorio", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val item = ArchiveItem(
                    title = name,
                    description = etDesc.text.toString().trim(),
                    type = ItemType.FOLDER,
                    parentFolderId = viewModel.currentFolderId.value ?: 0L,
                    folderColor = selectedColor,
                    createdDate = System.currentTimeMillis()
                )
                viewModel.insertItem(item)
                Toast.makeText(this, "Cartella creata!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    @Suppress("DEPRECATION")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (fabMenuOpen) { toggleFabMenu(); return }
        if (viewModel.selectionMode.value == true) { viewModel.clearSelection(); return }
        if (viewModel.navigateUp()) return
        if (System.currentTimeMillis() - backPressedTime < 2000) {
            super.onBackPressed()
        } else {
            backPressedTime = System.currentTimeMillis()
            Toast.makeText(this, R.string.press_back_again, Toast.LENGTH_SHORT).show()
        }
    }
}