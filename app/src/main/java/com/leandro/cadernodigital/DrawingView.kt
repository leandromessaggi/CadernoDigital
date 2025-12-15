package com.leandro.cadernodigital

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import java.util.ArrayList

class DrawingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // --- Enums and Data Classes for State ---
    enum class Mode { DRAW, TEXT }
    enum class BackgroundStyle { BLANK, LINED }
    private data class Stroke(val path: Path, val paint: Paint)
    private data class TextObject(val text: String, val x: Float, val y: Float, val paint: Paint)

    // --- State Variables ---
    private var currentMode = Mode.DRAW
    private var currentBackgroundStyle = BackgroundStyle.BLANK
    private var currentStroke: Stroke? = null
    private val strokes = ArrayList<Stroke>()
    private val texts = ArrayList<TextObject>()
    private var backgroundBitmap: Bitmap? = null

    // --- Listeners for MainActivity ---
    var onTextRequested: ((Float, Float) -> Unit)? = null

    // --- Paint Objects ---
    private var currentPaint = Paint().apply {
        color = Color.BLACK
        isAntiAlias = true
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint().apply {
        color = Color.BLACK
        isAntiAlias = true
        textSize = 48f
    }
    private val backgroundLinePaint = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 2f
    }

    // --- Public API ---
    fun setMode(newMode: Mode) {
        currentMode = newMode
    }

    fun clearCanvas() {
        strokes.clear()
        texts.clear()
        currentStroke = null
        invalidate()
    }

    fun setStrokeWidth(newWidth: Float) {
        currentPaint = Paint(currentPaint).apply { strokeWidth = newWidth }
    }

    fun setBackground(bitmap: Bitmap) {
        backgroundBitmap = bitmap
        invalidate()
    }

    fun removeBackground() {
        backgroundBitmap = null
        invalidate()
    }

    fun toggleBackgroundStyle() {
        currentBackgroundStyle = if (currentBackgroundStyle == BackgroundStyle.BLANK) BackgroundStyle.LINED else BackgroundStyle.BLANK
        invalidate()
    }

    fun addText(text: String, x: Float, y: Float) {
        texts.add(TextObject(text, x, y, Paint(textPaint)))
        invalidate()
    }

    fun getCanvasAsBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        draw(canvas)
        return bitmap
    }

    // --- Drawing Logic ---
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // 1. Draw base background (white or lined)
        canvas.drawColor(Color.WHITE)
        if (currentBackgroundStyle == BackgroundStyle.LINED) {
            val lineHeight = 60f
            for (i in 0..(height / lineHeight).toInt()) {
                canvas.drawLine(0f, i * lineHeight, width.toFloat(), i * lineHeight, backgroundLinePaint)
            }
        }

        // 2. Draw the loaded image/pdf background
        backgroundBitmap?.let {
            val viewRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val bitmapRect = RectF(0f, 0f, it.width.toFloat(), it.height.toFloat())
            val matrix = Matrix()
            matrix.setRectToRect(bitmapRect, viewRect, Matrix.ScaleToFit.CENTER)
            canvas.drawBitmap(it, matrix, null)
        }

        // 3. Draw all committed strokes and texts
        for (stroke in strokes) { canvas.drawPath(stroke.path, stroke.paint) }
        for (textObj in texts) { canvas.drawText(textObj.text, textObj.x, textObj.y, textObj.paint) }

        // 4. Draw the stroke currently in progress
        currentStroke?.let { canvas.drawPath(it.path, it.paint) }
    }

    // --- Touch Handling ---
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        return when (currentMode) {
            Mode.DRAW -> handleDrawEvent(event, x, y)
            Mode.TEXT -> handleTextEvent(event, x, y)
        }
    }

    private fun handleTextEvent(event: MotionEvent, x: Float, y: Float): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            onTextRequested?.invoke(x, y)
            return true
        }
        return false
    }

    private fun handleDrawEvent(event: MotionEvent, x: Float, y: Float): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val newPath = Path().apply { moveTo(x, y) }
                currentStroke = Stroke(newPath, Paint(currentPaint))
                return true
            }
            MotionEvent.ACTION_MOVE -> currentStroke?.path?.lineTo(x, y)
            MotionEvent.ACTION_UP -> {
                currentStroke?.let { strokes.add(it) }
                currentStroke = null
            }
            else -> return false
        }
        invalidate()
        return true
    }
}