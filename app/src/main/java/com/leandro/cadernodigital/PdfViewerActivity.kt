package com.leandro.cadernodigital

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.widget.Button
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class PdfViewerActivity : AppCompatActivity() {
    private lateinit var pdfRenderer: PdfRenderer
    private lateinit var currentPage: PdfRenderer.Page
    private lateinit var fileDescriptor: ParcelFileDescriptor
    private var pageIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pdf_viewer)

        val imageView = findViewById<ImageView>(R.id.pdfImageView)
        val nextPageBtn = findViewById<Button>(R.id.nextPageBtn)

        val filePath = intent.getStringExtra("pdfPath") ?: return
        val file = File(filePath)
        fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pdfRenderer = PdfRenderer(fileDescriptor)

        showPage(imageView, pageIndex)

        nextPageBtn.setOnClickListener {
            if (pageIndex < pdfRenderer.pageCount - 1) {
                pageIndex++
                showPage(imageView, pageIndex)
            }
        }
    }

    private fun showPage(imageView: ImageView, index: Int) {
        if (::currentPage.isInitialized) currentPage.close()
        currentPage = pdfRenderer.openPage(index)
        val bitmap = Bitmap.createBitmap(currentPage.width, currentPage.height, Bitmap.Config.ARGB_8888)
        currentPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        imageView.setImageBitmap(bitmap)
    }

    override fun onDestroy() {
        if (::currentPage.isInitialized) currentPage.close()
        pdfRenderer.close()
        fileDescriptor.close()
        super.onDestroy()
    }
}