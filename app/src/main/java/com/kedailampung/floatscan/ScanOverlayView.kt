package com.kedailampung.floatscan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class ScanOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class ScanMode {
        BARCODE,
        QR_CODE
    }

    var scanMode: ScanMode = ScanMode.BARCODE
        set(value) {
            field = value
            invalidate()
        }

    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8000000") // Gelap di luar kotak
    }

    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444") // Bingkai merah
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }

    private val cutRect = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun getCutoutRect(): RectF {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h * 0.42f

        if (scanMode == ScanMode.QR_CODE) {
            val size = (minOf(w, h) * 0.66f).coerceAtLeast(240f)
            val half = size / 2f
            cutRect.set(cx - half, cy - half, cx + half, cy + half)
        } else {
            val boxW = (w * 0.84f).coerceAtLeast(300f)
            val boxH = (h * 0.14f).coerceIn(130f, 240f)
            cutRect.set(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f)
        }
        return cutRect
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val rect = getCutoutRect()
        val corner = 12f

        // Gelapkan seluruh layar
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        // Lubangi area tengah agar terang (tembus ke kamera)
        canvas.drawRoundRect(rect, corner, corner, clearPaint)
        // Gambar garis kotak merah
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
    }
}
