package com.aalyrics.ui

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.aalyrics.R

/** The phone's Material You colours (or the 7X fallback before Android 12), in light or dark. */
class Palette(context: Context) {
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val panel = context.getColor(R.color.lx_panel)
    val text = context.getColor(R.color.lx_text)
    val muted = context.getColor(R.color.lx_muted)
    val primary = context.getColor(R.color.lx_primary)
    val onPrimary = context.getColor(R.color.lx_on_primary)
    val outline = context.getColor(R.color.lx_outline)
    val error = context.getColor(R.color.lx_error)
    val errorContainer = context.getColor(R.color.lx_error_container)
    val onErrorContainer = context.getColor(R.color.lx_on_error_container)
    val iconContainer = context.getColor(R.color.lx_icon_container)
    val onIcon = context.getColor(R.color.lx_on_icon)
    val selection = context.getColor(R.color.lx_selection)
    val onSelection = context.getColor(R.color.lx_on_selection)

    /** Dark Material You has one neutral for page and cards; the page is darkened so cards stand out. */
    val surface = context.getColor(R.color.lx_surface).let {
        if (night && Build.VERSION.SDK_INT >= 31) Color.rgb((Color.red(it) * .65f).toInt(), (Color.green(it) * .65f).toInt(), (Color.blue(it) * .65f).toInt())
        else it
    }
}

enum class ButtonStyle { Filled, Tonal, Text }

/**
 * Builds the phone screens in code from a few Material You pieces: rounded cards on a tinted page,
 * pill buttons, and line icons, all coloured from [Palette].
 */
class Ui(val context: Context) {
    val colors = Palette(context)
    private val density = context.resources.displayMetrics.density

    fun dp(n: Int) = Math.round(n * density)

    fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    fun row() = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }

    fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun ripple(on: Int, fill: Int, radius: Int) =
        RippleDrawable(ColorStateList.valueOf(on and 0xffffff or 0x22000000), shape(fill, radius), shape(Color.WHITE, radius))

    fun label(text: CharSequence = "", sp: Int = 14, color: Int = colors.text, medium: Boolean = false) = TextView(context).apply {
        this.text = text
        textSize = sp.toFloat()
        setTextColor(color)
        typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        setLineSpacing(dp(2).toFloat(), 1f)
        // Lyrics and song names may be right-to-left.
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
    }

    /** A rounded card; [tonal] ones use the accent tint, for things that need attention. */
    fun card(tonal: Boolean = false) = column().apply {
        setPadding(dp(20), dp(20), dp(20), dp(20))
        background = shape(if (tonal) colors.selection else colors.panel, 28)
    }

    /** Icon in a tinted circle, a title and a line of detail under it: the top of most cards. */
    fun heading(symbol: String, title: CharSequence, detail: TextView? = null, glyph: Glyph = Glyph(context)): LinearLayout = row().apply {
        glyph.symbol = symbol
        addView(glyph, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(16) })
        addView(column().apply {
            addView(label(title, 18))
            if (detail != null) add(detail, top = 2)
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    fun button(text: CharSequence, style: ButtonStyle = ButtonStyle.Tonal, onClick: () -> Unit = {}): Button = PillButton(context).apply {
        this.text = text
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        elevation = 0f
        stateListAnimator = null
        minHeight = dp(48)
        minimumHeight = dp(48)
        minWidth = 0
        minimumWidth = 0
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(if (style == ButtonStyle.Text) 14 else 24), 0, dp(if (style == ButtonStyle.Text) 14 else 24), 0)
        style(this, style)
        setOnClickListener { onClick() }
    }

    fun style(button: Button, style: ButtonStyle, radius: Int = 24) {
        val (on, fill) = when (style) {
            ButtonStyle.Filled -> colors.onPrimary to colors.primary
            ButtonStyle.Tonal -> colors.onSelection to colors.selection
            ButtonStyle.Text -> colors.primary to Color.TRANSPARENT
        }
        button.setTextColor(on)
        button.background = ripple(on, fill, radius)
    }

    /** A title, an optional explanation, and a switch; the whole row toggles it. */
    fun switchRow(title: CharSequence, summary: CharSequence? = null, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout = row().apply {
        val toggle = PillSwitch(context, colors).apply {
            isChecked = checked
            this.onChange = onChange
            contentDescription = title
        }
        addView(column().apply {
            addView(label(title, 16))
            if (summary != null) add(label(summary, 13, colors.muted), top = 2)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(12) })
        addView(toggle)
        minimumHeight = dp(56)
        background = ripple(colors.primary, Color.TRANSPARENT, 16)
        setOnClickListener { toggle.toggle() }
    }

    /** A pill with one choice highlighted, like a row of tabs. */
    fun segmented(labels: List<CharSequence>, selected: Int, onSelect: (Int) -> Unit): LinearLayout = row().apply {
        setPadding(dp(4), dp(4), dp(4), dp(4))
        background = shape(colors.surface, 26)
        val buttons = labels.map { button(it) }
        fun mark(chosen: Int) = buttons.forEachIndexed { i, b ->
            b.setTextColor(if (i == chosen) colors.onSelection else colors.muted)
            b.background = ripple(colors.primary, if (i == chosen) colors.selection else Color.TRANSPARENT, 22)
        }
        buttons.forEachIndexed { i, b ->
            b.setPadding(dp(8), 0, dp(8), 0)
            b.minHeight = dp(44)
            b.minimumHeight = dp(44)
            b.setOnClickListener { mark(i); onSelect(i) }
            addView(b, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        mark(selected)
    }

    fun field(hint: CharSequence? = null) = EditText(context).apply {
        this.hint = hint
        textSize = 16f
        setTextColor(colors.text)
        setHintTextColor(colors.muted and 0xffffff or 0x99000000.toInt())
        background = shape(colors.surface, 16)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
    }

    fun progressBar() = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 100
        progressTintList = ColorStateList.valueOf(colors.primary)
        indeterminateTintList = ColorStateList.valueOf(colors.primary)
        progressBackgroundTintList = ColorStateList.valueOf(colors.outline)
    }

    /**
     * Sets [activity]'s content to a scrolling page in the palette's colours, kept clear of the
     * status bar, navigation bar and keyboard, and returns the column to fill.
     */
    fun page(activity: Activity): LinearLayout {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION") // ignored where Android draws edge to edge by itself
        run { window.statusBarColor = colors.surface; window.navigationBarColor = colors.surface }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !colors.night
            isAppearanceLightNavigationBars = !colors.night
        }
        val body = column().apply { setPadding(dp(16), dp(8), dp(16), dp(28)) }
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            setBackgroundColor(colors.surface)
            addView(body)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        activity.setContentView(scroll)
        return body
    }
}

/** Adds [view] full width (or [width]) with a top margin in dp. */
fun LinearLayout.add(view: View, top: Int = 0, width: Int = -1, height: Int = -2, weight: Float = 0f) {
    val density = resources.displayMetrics.density
    addView(view, LinearLayout.LayoutParams(width, if (height > 0) Math.round(height * density) else height, weight).apply {
        topMargin = Math.round(top * density)
    })
}

/** A button that fades when it can't be pressed. */
private class PillButton(context: Context) : Button(context) {
    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else .4f
    }
}
