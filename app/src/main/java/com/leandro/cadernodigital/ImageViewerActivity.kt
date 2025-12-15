package com.leandro.cadernodigital

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class ImageViewerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cria um ImageView para preencher a tela
        val imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        // Pega a URI da imagem que foi passada pela MainActivity
        val imageUri: Uri? = intent.data

        // Define a imagem no ImageView
        imageView.setImageURI(imageUri)

        // Define o ImageView como o conteúdo da tela
        setContentView(imageView)
    }
}
