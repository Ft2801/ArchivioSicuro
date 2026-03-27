package com.archiviosicuro.app.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.appcompat.app.AppCompatActivity
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivityPdfViewerBinding
import java.io.File

class PdfViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPdfViewerBinding
    private var pdfRenderer: PdfRenderer? = null
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var currentPage = 0
    private var totalPages = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) setTheme(R.style.Theme_ArchivioSicuro_Dark)
        super.onCreate(savedInstanceState)
        binding = ActivityPdfViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val filePath = intent.getStringExtra("file_path") ?: return finish()
        val title = intent.getStringExtra("title") ?: "PDF"

        binding.toolbar.title = title
        binding.toolbar.setNavigationOnClickListener { finish() }

        openPdf(filePath)

        binding.btnPrevPage.setOnClickListener {
            if (currentPage > 0) { currentPage--; renderPage(currentPage) }
        }
        binding.btnNextPage.setOnClickListener {
            if (currentPage < totalPages - 1) { currentPage++; renderPage(currentPage) }
        }
    }

    private fun openPdf(path: String) {
        try {
            val file = File(path)
            fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pdfRenderer = PdfRenderer(fileDescriptor!!)
            totalPages = pdfRenderer!!.pageCount
            currentPage = 0
            renderPage(0)
        } catch (e: Exception) {
            e.printStackTrace()
            finish()
        }
    }

    private fun renderPage(pageIndex: Int) {
        pdfRenderer?.let { renderer ->
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return
            val page = renderer.openPage(pageIndex)
            val scale = 3
            val bitmap = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            binding.pdfPageView.setImageBitmap(bitmap)
            binding.tvPageInfo.text = "${pageIndex + 1} / $totalPages"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { pdfRenderer?.close(); fileDescriptor?.close() } catch (_: Exception) {}
    }
}