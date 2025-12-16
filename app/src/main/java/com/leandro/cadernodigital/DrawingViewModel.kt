package com.leandro.cadernodigital

import android.net.Uri
import androidx.lifecycle.ViewModel

class DrawingViewModel : ViewModel() {

    // Guarda o estado do desenho (traços e textos)
    internal var strokes = ArrayList<DrawingView.Stroke>()
    internal var texts = ArrayList<DrawingView.TextObject>()

    // Novo: Guarda o estado do fundo
    internal var backgroundStyle: DrawingView.BackgroundStyle = DrawingView.BackgroundStyle.BLANK
    internal var backgroundUri: Uri? = null

    internal fun saveState(
        currentStrokes: ArrayList<DrawingView.Stroke>,
        currentTexts: ArrayList<DrawingView.TextObject>,
        currentStyle: DrawingView.BackgroundStyle,
        currentUri: Uri?
    ) {
        strokes = ArrayList(currentStrokes)
        texts = ArrayList(currentTexts)
        backgroundStyle = currentStyle
        backgroundUri = currentUri
    }
}
