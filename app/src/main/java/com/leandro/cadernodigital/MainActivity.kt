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
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var drawingView: DrawingView
    private val viewModel: DrawingViewModel by viewModels()

    private val getArquivoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                // Salva a URI no ViewModel para que ela sobreviva à rotação
                viewModel.backgroundUri = uri
                loadUriAsBackground(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = FrameLayout(this)
        drawingView = DrawingView(this)
        rootLayout.addView(drawingView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)

        // -- Configuração dos Botões --
        val leftButtonsLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val fundoBtn = Button(this).apply { text = "Fundo" }
        val textoBtn = Button(this).apply { text = "Texto" }
        val tracoBtn = Button(this).apply { text = "Traço" }
        val removerFundoBtn = Button(this).apply { text = "Remover Fundo" }
        leftButtonsLayout.addView(fundoBtn)
        leftButtonsLayout.addView(textoBtn)
        leftButtonsLayout.addView(tracoBtn)
        leftButtonsLayout.addView(removerFundoBtn)

        val rightButtonsLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val limparBtn = Button(this).apply { text = "Limpar" }
        val abrirBtn = Button(this).apply { text = "Abrir" }
        val salvarBtn = Button(this).apply { text = "Salvar" }
        rightButtonsLayout.addView(limparBtn)
        rightButtonsLayout.addView(abrirBtn)
        rightButtonsLayout.addView(salvarBtn)

        val leftParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.TOP or Gravity.START; marginStart = 16; topMargin = 16 }
        val rightParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.TOP or Gravity.END; marginEnd = 16; topMargin = 16 }
        rootLayout.addView(leftButtonsLayout, leftParams)
        rootLayout.addView(rightButtonsLayout, rightParams)
        setContentView(rootLayout)

        // -- Lógica de Restauração --
        // Restaura o estado completo: desenhos, textos, fundo pautado e a imagem carregada
        drawingView.restoreState(viewModel.strokes, viewModel.texts)
        drawingView.currentBackgroundStyle = viewModel.backgroundStyle
        viewModel.backgroundUri?.let { loadUriAsBackground(it) }


        // -- Lógica dos Botões --
        limparBtn.setOnClickListener { drawingView.clearCanvas(); viewModel.backgroundUri = null }
        removerFundoBtn.setOnClickListener { drawingView.removeBackground(); viewModel.backgroundUri = null }
        fundoBtn.setOnClickListener { drawingView.toggleBackgroundStyle() }
        textoBtn.setOnClickListener { drawingView.setMode(DrawingView.Mode.TEXT); Toast.makeText(this, "Modo Texto Ativado", Toast.LENGTH_SHORT).show() }
        tracoBtn.setOnClickListener { 
            drawingView.setMode(DrawingView.Mode.DRAW)
            val popup = PopupMenu(this, it)
            popup.menu.add("Fino").setOnMenuItemClickListener { drawingView.setStrokeWidth(4f); true }
            popup.menu.add("Médio").setOnMenuItemClickListener { drawingView.setStrokeWidth(12f); true }
            popup.menu.add("Grosso").setOnMenuItemClickListener { drawingView.setStrokeWidth(24f); true }
            popup.show()
        }

        drawingView.onTextRequested = { x, y -> showAddTextDialog(x, y) }

        salvarBtn.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Salvar como JPEG").setOnMenuItemClickListener { saveCanvasToGallery(Bitmap.CompressFormat.JPEG); true }
            popup.menu.add("Salvar como PNG").setOnMenuItemClickListener { saveCanvasToGallery(Bitmap.CompressFormat.PNG); true }
            popup.show()
        }

        abrirBtn.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "application/pdf"))
            }
            getArquivoLauncher.launch(Intent.createChooser(intent, "Escolha um arquivo"))
        }
    }

    override fun onPause() {
        super.onPause()
        // Salva o estado completo no ViewModel
        val (strokes, texts) = drawingView.saveState()
        viewModel.saveState(strokes, texts, drawingView.currentBackgroundStyle, viewModel.backgroundUri)
    }

    private fun showAddTextDialog(x: Float, y: Float) {
        val editText = EditText(this).apply { inputType = InputType.TYPE_CLASS_TEXT; hint = "Digite seu texto aqui" }
        AlertDialog.Builder(this).setTitle("Adicionar Texto").setView(editText)
            .setPositiveButton("Adicionar") { dialog, _ ->
                editText.text.toString().takeIf { it.isNotEmpty() }?.let { drawingView.addText(it, x, y) }
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ -> dialog.cancel() }.show()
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

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "CadernoDigital_${System.currentTimeMillis()}.$extension")
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

        uri?.let {
            try {
                resolver.openOutputStream(it)?.use { out -> bitmap.compress(format, 95, out) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(it, contentValues, null, null)
                }
                Toast.makeText(this, "Salvo na galeria!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(this, "Erro ao salvar: ${e.message}", Toast.LENGTH_LONG).show() }
        } ?: run {
            Toast.makeText(this, "Não foi possível criar o arquivo de imagem.", Toast.LENGTH_LONG).show()
        }
    }
}
