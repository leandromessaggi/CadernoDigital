package com.leandro.cadernodigital

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var drawingView: DrawingView

    private val getArquivoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                loadUriAsBackground(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. Infla o novo layout XML
        setContentView(R.layout.activity_main)

        // 2. Encontra os componentes da nova UI pelos seus IDs
        drawingView = findViewById(R.id.drawing_view)
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        val fab: FloatingActionButton = findViewById(R.id.fab_abrir)

        // 3. Configura a Toolbar como a barra de ações principal
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Caderno Digital" // Opcional: Define um título

        // 4. Configura o listener do botão flutuante
        fab.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "application/pdf"))
            }
            getArquivoLauncher.launch(Intent.createChooser(intent, "Escolha um arquivo"))
        }

        // 5. Configura o listener para o pop-up de texto
        drawingView.onTextRequested = { x, y ->
            showAddTextDialog(x, y)
        }
    }

    // 6. Cria o menu de opções na Toolbar
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    // 7. Lida com os cliques nos itens do menu
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_limpar -> { drawingView.clearCanvas(); true }
            R.id.action_remover_fundo -> { drawingView.removeBackground(); true }
            R.id.action_fundo -> { drawingView.toggleBackgroundStyle(); true }
            R.id.action_texto -> { drawingView.setMode(DrawingView.Mode.TEXT); Toast.makeText(this, "Modo Texto Ativado", Toast.LENGTH_SHORT).show(); true }
            R.id.action_salvar -> { showSaveMenu(); true }
            R.id.action_traco -> { showStrokeMenu(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showStrokeMenu() {
        val anchorView = findViewById<Toolbar>(R.id.toolbar)
        val popup = PopupMenu(this, anchorView, Gravity.END)
        popup.menu.add("Fino").setOnMenuItemClickListener { drawingView.setMode(DrawingView.Mode.DRAW); drawingView.setStrokeWidth(4f); true }
        popup.menu.add("Médio").setOnMenuItemClickListener { drawingView.setMode(DrawingView.Mode.DRAW); drawingView.setStrokeWidth(12f); true }
        popup.menu.add("Grosso").setOnMenuItemClickListener { drawingView.setMode(DrawingView.Mode.DRAW); drawingView.setStrokeWidth(24f); true }
        popup.show()
    }

    private fun showSaveMenu() {
        val anchorView = findViewById<Toolbar>(R.id.toolbar)
        val popup = PopupMenu(this, anchorView, Gravity.END)
        popup.menu.add("Salvar como JPEG").setOnMenuItemClickListener { saveCanvasToGallery(Bitmap.CompressFormat.JPEG); true }
        popup.menu.add("Salvar como PNG").setOnMenuItemClickListener { saveCanvasToGallery(Bitmap.CompressFormat.PNG); true }
        popup.show()
    }

    private fun showAddTextDialog(x: Float, y: Float) {
        val editText = EditText(this).apply { inputType = InputType.TYPE_CLASS_TEXT; hint = "Digite seu texto aqui" }
        AlertDialog.Builder(this).setTitle("Adicionar Texto").setView(editText)
            .setPositiveButton("Adicionar") { d, _ -> editText.text.toString().takeIf { it.isNotEmpty() }?.let { drawingView.addText(it, x, y) }; d.dismiss() }
            .setNegativeButton("Cancelar") { d, _ -> d.cancel() }.show()
    }

    private fun loadUriAsBackground(uri: Uri) {
        try {
            val bitmap = when (contentResolver.getType(uri)) {
                "application/pdf" -> pdfToBitmap(uri)
                else -> MediaStore.Images.Media.getBitmap(contentResolver, uri)
            }
            drawingView.setBackground(bitmap)
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao carregar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun pdfToBitmap(uri: Uri): Bitmap {
        val pfd = contentResolver.openFileDescriptor(uri, "r")!!
        return PdfRenderer(pfd).use { renderer ->
            renderer.openPage(0).use { page ->
                Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888).also {
                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                }
            }
        }
    }

    private fun saveCanvasToGallery(format: Bitmap.CompressFormat) {
        val bitmap = drawingView.getCanvasAsBitmap()
        val extension = if (format == Bitmap.CompressFormat.JPEG) "jpg" else "png"
        val mimeType = if (format == Bitmap.CompressFormat.JPEG) "image/jpeg" else "image/png"

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "CadernoDigital_${System.currentTimeMillis()}.$extension")
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        uri?.let {
            try {
                contentResolver.openOutputStream(it)?.use { out -> bitmap.compress(format, 95, out) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    contentResolver.update(it, values, null, null)
                }
                Toast.makeText(this, "Salvo na galeria!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(this, "Erro ao salvar: ${e.message}", Toast.LENGTH_LONG).show() }
        } ?: Toast.makeText(this, "Erro ao criar arquivo.", Toast.LENGTH_LONG).show()
    }
}
