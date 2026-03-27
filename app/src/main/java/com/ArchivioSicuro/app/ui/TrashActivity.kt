package com.archiviosicuro.app.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivityTrashBinding
import com.archiviosicuro.app.ui.adapter.TrashAdapter
import com.archiviosicuro.app.viewmodel.ArchiveViewModel

class TrashActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrashBinding
    private lateinit var viewModel: ArchiveViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) setTheme(R.style.Theme_ArchivioSicuro_Dark)
        else setTheme(R.style.Theme_ArchivioSicuro_Light)
        super.onCreate(savedInstanceState)
        binding = ActivityTrashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[ArchiveViewModel::class.java]

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.navigationIcon?.setTint(getColor(R.color.on_primary))

        val adapter = TrashAdapter(
            onRestore = { item ->
                viewModel.restoreFromTrash(listOf(item.id))
                Toast.makeText(this, "Ripristinato!", Toast.LENGTH_SHORT).show()
            },
            onDeleteForever = { item ->
                AlertDialog.Builder(this, R.style.DialogStyle)
                    .setTitle(R.string.delete_permanently)
                    .setMessage(R.string.confirm_delete_permanent_msg)
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.deletePermanently(listOf(item.id)) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.getTrashItems().observe(this) { items ->
            adapter.submitList(items)
            binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        binding.btnEmptyTrash.setOnClickListener {
            AlertDialog.Builder(this, R.style.DialogStyle)
                .setTitle(R.string.empty_trash)
                .setMessage("Eliminare definitivamente tutto?")
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewModel.emptyTrash()
                    Toast.makeText(this, "Cestino svuotato", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}