package com.aalyrics.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo

/** A Material You switch: a wide pill whose thumb grows and slides across when it's on. */
class PillSwitch(context: Context, private val colors: Palette) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private var position = 0f // 0 = off, 1 = on
    private var animator: ValueAnimator? = null
    var onChange: (Boolean) -> Unit = {}

    var isChecked = false
        set(value) {
            if (field == value) return
            field = value
            animator?.cancel()
            if (isLaidOut && ValueAnimator.areAnimatorsEnabled()) {
                animator = ValueAnimator.ofFloat(position, if (value) 1f else 0f).apply {
                    duration = 150
                    addUpdateListener { position = it.animatedValue as Float; invalidate() }
                    start()
                }
            } else {
                position = if (value) 1f else 0f
                invalidate()
            }
        }

    init {
        isClickable = true
        isFocusable = true
        setOnClickListener { toggle() }
    }

    fun toggle() {
        isChecked = !isChecked
        onChange(isChecked)
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) = setMeasuredDimension((52 * density).toInt(), (32 * density).toInt())

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val stroke = 2 * density
        // Track: outlined when off, filled with the accent when on.
        paint.style = Paint.Style.FILL
        paint.color = blend(colors.surface, colors.primary, position)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), h, h / 2, h / 2, paint)
        if (position < 1f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = blend(colors.muted, colors.primary, position)
            canvas.drawRoundRect(stroke / 2, stroke / 2, width - stroke / 2, h - stroke / 2, h / 2, h / 2, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = blend(colors.muted, colors.onPrimary, position)
        val radius = (8 + 4 * position) * density
        canvas.drawCircle(h / 2 + (width - h) * position, h / 2, radius, paint)
    }

    private fun blend(from: Int, to: Int, t: Float): Int {
        fun channel(shift: Int) = ((from shr shift and 255) + ((to shr shift and 255) - (from shr shift and 255)) * t).toInt() shl shift
        return 0xff000000.toInt() or channel(16) or channel(8) or channel(0)
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Switch"

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = isChecked
    }
}
