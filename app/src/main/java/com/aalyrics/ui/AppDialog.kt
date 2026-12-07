package com.aalyrics.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView

/** A rounded Material You dialog: optional icon, title, a few lines, and stacked pill buttons. */
class AppDialog(private val activity: Activity) : Dialog(activity) {
    private val ui = Ui(activity)
    private val root = ui.column().apply {
        setPadding(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(16))
        background = ui.shape(ui.colors.panel, 28)
    }
    private var blurred = false

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(ScrollView(activity).apply { isVerticalScrollBarEnabled = false; addView(root) })
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(.4f)
        }
    }

    fun content(symbol: String?, title: CharSequence, message: CharSequence) = apply {
        if (symbol != null) {
            val glyph = Glyph(activity).apply { this.symbol = symbol }
            root.addView(glyph, LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)).apply { bottomMargin = ui.dp(16) })
        }
        root.addView(ui.label(title, 24))
        root.add(ui.label(message, 14, ui.colors.muted).apply { setLineSpacing(ui.dp(4).toFloat(), 1f) }, top = 12)
        root.add(android.view.View(activity), height = 12)
    }

    /** Adds a button under the earlier ones; pressing it closes the dialog, then runs [onClick]. */
    fun action(label: CharSequence, style: ButtonStyle = ButtonStyle.Text, onClick: () -> Unit = {}) = apply {
        val button = ui.button(label, style) { dismiss(); onClick() }
        button.gravity = Gravity.CENTER
        root.add(button, top = 8, height = 48)
    }

    override fun show() {
        super.show()
        window?.setLayout(minOf(context.resources.displayMetrics.widthPixels - ui.dp(32), ui.dp(400)), -2)
        // Blur our own screen behind the dialog where Android can.
        if (Build.VERSION.SDK_INT >= 31 && !blurred) {
            val radius = 16 * context.resources.displayMetrics.density
            activity.window.decorView.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
            blurred = true
        }
    }

    override fun dismiss() {
        super.dismiss()
        if (Build.VERSION.SDK_INT >= 31 && blurred) {
            activity.window.decorView.setRenderEffect(null)
            blurred = false
        }
    }
}
