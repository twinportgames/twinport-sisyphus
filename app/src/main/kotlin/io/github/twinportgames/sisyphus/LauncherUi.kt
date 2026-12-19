package io.github.twinportgames.sisyphus

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.twinportgames.sisyphus.core.PixelButton
import io.github.twinportgames.sisyphus.core.PixelStyle

/**
 * The launcher screens' look: flat, notched-corner pixel buttons on a dark page, in the same style as the pause menu and
 * the companion screen. The D-pad or stick moves the focus, A taps, B goes back (ADR 0014, ADR 0015).
 */
class LauncherUi(private val activity: Activity) {
    private val density = activity.resources.displayMetrics.density
    val style = PixelStyle(0xFF0E0E16.toInt(), 0xFFE9E2C4.toInt(), (3 * density).toInt().coerceAtLeast(2))
    private val dim = 0xFF8C8872.toInt()
    private fun dp(v: Int) = (v * density).toInt()

    val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(24)) }
    val scroll = ScrollView(activity).apply {
        setBackgroundColor(style.bg)
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        addView(column)
    }

    private fun mono(t: TextView, size: Float, color: Int, bold: Boolean) = t.apply {
        textSize = size; setTextColor(color)
        typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
        paint.isAntiAlias = false
    }

    fun title(text: String) = column.addView(mono(TextView(activity).apply { this.text = text }, 30f, style.fg, true),
        LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(4) })

    fun section(text: String) = column.addView(mono(TextView(activity).apply { this.text = text }, 16f, dim, true),
        LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20); bottomMargin = dp(6) })

    fun note(text: String): TextView = mono(TextView(activity).apply { this.text = text }, 13f, dim, false).also {
        column.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    fun status(): TextView = mono(TextView(activity), 14f, style.fg, false).also {
        column.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    fun button(label: () -> String, height: Int = 52, onTap: () -> Unit) = PixelButton(activity, label, onTap).also {
        it.textSizePx = 20f * density; it.applyStyle(style); it.filled = false; it.enableKeyFocus()
        it.layoutParams = LinearLayout.LayoutParams(-1, dp(height))
    }

    fun add(b: PixelButton, topMargin: Int = 8) {
        column.addView(b, LinearLayout.LayoutParams(-1, b.layoutParams?.height ?: dp(52)).apply { this.topMargin = dp(topMargin) })
    }

    /** A game row: a wide button for the main action plus small ones for the side actions. */
    fun gameRow(main: PixelButton, vararg side: PixelButton) {
        val r = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        r.addView(main, LinearLayout.LayoutParams(0, dp(64), 1f))
        side.forEach { r.addView(it, LinearLayout.LayoutParams(dp(78), dp(64)).apply { leftMargin = dp(6) }) }
        column.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    fun rowButton(label: String, detail: String, tag: String, onTap: () -> Unit) = button({ label }, 64, onTap).also {
        it.detail = { detail }; it.tag = { tag }; it.leftAligned = true; it.textSizePx = 21f * density
    }

    fun smallButton(label: String, onTap: () -> Unit) = button({ label }, 64, onTap).also { it.textSizePx = 15f * density }

    fun input(hint: String, onDone: () -> Unit): EditText = EditText(activity).apply {
        this.hint = hint
        setHintTextColor(dim); setTextColor(style.fg)
        typeface = Typeface.MONOSPACE; textSize = 16f
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        setSingleLine()
        setBackgroundColor(Color.argb(0x40, 0xFF, 0xFF, 0xFF))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnEditorActionListener { _, _, _ -> onDone(); true }
        column.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    companion object {
        /** B (and Back) leaves a sub-screen. Returns true when the key was used. */
        fun isBack(code: Int) = code == KeyEvent.KEYCODE_BUTTON_B
    }
}
