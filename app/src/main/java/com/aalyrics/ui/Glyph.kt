package com.aalyrics.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.aalyrics.R

/** Small line icons in a tinted circle; the colours always come from the phone's palette. */
class Glyph(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    /** One of: music, car, tune, timing, update, done, error. */
    var symbol = "music"
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        canvas.save()
        canvas.translate((width - size) / 2, (height - size) / 2)
        canvas.scale(size / 48, size / 48)
        val bad = symbol == "error"
        paint.style = Paint.Style.FILL
        paint.color = if (bad) context.getColor(R.color.lx_error) and 0xffffff or 0x26000000 else context.getColor(R.color.lx_icon_container)
        canvas.drawCircle(24f, 24f, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = context.getColor(if (bad) R.color.lx_error else R.color.lx_on_icon)
        paint.strokeWidth = 2f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        path.rewind()
        when (symbol) {
            "music" -> {
                canvas.drawCircle(20.5f, 31f, 4f, paint)
                path.moveTo(24.5f, 31f); path.lineTo(24.5f, 14f); path.lineTo(32f, 17f); path.lineTo(32f, 21f)
            }
            "car" -> {
                canvas.drawRoundRect(12f, 22f, 36f, 31f, 3f, 3f, paint)
                path.moveTo(15f, 22f); path.lineTo(18f, 15.5f); path.lineTo(30f, 15.5f); path.lineTo(33f, 22f)
                path.moveTo(16f, 31f); path.lineTo(16f, 34f); path.moveTo(32f, 31f); path.lineTo(32f, 34f)
                canvas.drawPoint(17f, 26.5f, paint); canvas.drawPoint(31f, 26.5f, paint)
            }
            "tune" -> {
                for ((y, x) in listOf(17f to 29f, 24f to 19f, 31f to 27f)) {
                    path.moveTo(14f, y); path.lineTo(x - 3f, y); path.moveTo(x + 3f, y); path.lineTo(34f, y)
                    canvas.drawCircle(x, y, 3f, paint)
                }
            }
            "timing" -> {
                canvas.drawCircle(24f, 24f, 11f, paint)
                path.moveTo(24f, 17.5f); path.lineTo(24f, 24f); path.lineTo(28.5f, 27f)
            }
            "done" -> { path.moveTo(15f, 24f); path.lineTo(21f, 30f); path.lineTo(33f, 18f) }
            "error" -> {
                canvas.drawCircle(24f, 24f, 11f, paint)
                path.moveTo(24f, 18f); path.lineTo(24f, 25f)
                canvas.drawPoint(24f, 30f, paint)
            }
            else -> { // update: an arrow into a tray
                path.moveTo(24f, 12f); path.lineTo(24f, 27f); path.moveTo(18f, 21f); path.lineTo(24f, 27f); path.lineTo(30f, 21f)
                path.moveTo(14f, 29f); path.lineTo(14f, 35f); path.lineTo(34f, 35f); path.lineTo(34f, 29f)
            }
        }
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}
