package com.archiviosicuro.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivityNoteViewerBinding

class NoteViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoteViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) setTheme(R.style.Theme_ArchivioSicuro_Dark)
        super.onCreate(savedInstanceState)
        binding = ActivityNoteViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = intent.getStringExtra("title") ?: "Nota"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvNoteContent.text = intent.getStringExtra("content") ?: ""
    }
}