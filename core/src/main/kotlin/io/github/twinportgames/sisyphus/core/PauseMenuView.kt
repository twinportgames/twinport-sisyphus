package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The in-app pause menu, drawn in the running game's own palette and pixel style (ADR 0012). The
 * selected entry is the filled button. Keys are routed in by the activity through [model].
 */
class PauseMenuView(
    context: Context,
    private val model: PauseMenuModel,
    private val label: (PauseItem) -> String,
    private val onChoose: (PauseItem) -> Unit,
) : FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val buttons = model.items.map { item ->
        PixelButton(context, { label(item) }) { model.select(item.ordinal); onChoose(item) }.also { it.textSizePx = 30f * density }
    }
    private val title = TextView(context).apply {
        text = "PAUSED"; textSize = 28f; gravity = Gravity.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.isAntiAlias = false
    }

    init {
        isClickable = true // swallow touches meant for the game underneath
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(title, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (12 * density).toInt() })
        buttons.forEach { col.addView(it, LinearLayout.LayoutParams(-1, (64 * density).toInt()).apply { topMargin = (8 * density).toInt() }) }
        addView(col, LayoutParams((420 * density).toInt(), -2, Gravity.CENTER))
        applyStyle(PixelStyle.from(CompanionState.EMPTY, density))
        refresh()
    }

    fun applyStyle(s: PixelStyle) {
        setBackgroundColor(Color.argb(0xE6, Color.red(s.bg), Color.green(s.bg), Color.blue(s.bg)))
        title.setTextColor(s.fg)
        buttons.forEach { it.applyStyle(s) }
    }

    /** Redraws the selection highlight and the labels (the touch-controls entry shows its value). */
    fun refresh() {
        buttons.forEachIndexed { i, b -> b.filled = i == model.selected; b.invalidate() }
    }
}
