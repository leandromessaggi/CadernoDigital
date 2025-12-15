val abrirImagemBtn = Button(this).apply {
    text = "Abrir Imagem"
    setOnClickListener {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(Intent.createChooser(intent, "Escolha uma imagem"), 5001)
    }
}