package com.leandro.cadernodigital

import android.graphics.Path
import androidx.lifecycle.ViewModel
import java.util.ArrayList

class DrawingViewModel : ViewModel() {
    // Guarda a lista de caminhos (o desenho) para sobreviver a mudanças de configuração (como rotação)
    val paths = ArrayList<Path>()

    fun savePaths(currentPaths: ArrayList<Path>) {
        paths.clear()
        // É crucial salvar cópias dos Paths, não as referências originais
        paths.addAll(currentPaths.map { Path(it) })
    }
}