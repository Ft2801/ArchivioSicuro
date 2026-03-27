package com.archiviosicuro.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivityImageViewerBinding
import com.bumptech.glide.Glide
import java.io.File

class ImageViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) setTheme(R.style.Theme_ArchivioSicuro_Dark)
        super.onCreate(savedInstanceState)
        binding = ActivityImageViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val filePath = intent.getStringExtra("file_path") ?: return finish()
        val title = intent.getStringExtra("title") ?: ""

        binding.toolbar.title = title
        binding.toolbar.setNavigationOnClickListener { finish() }

        val file = File(filePath)
        if (file.exists()) {
            Glide.with(this).load(file).into(binding.photoView)
        }
    }
}