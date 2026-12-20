package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The in-app pause menu, in Sisyphus's paper style over the game: translucent paper, the pixel font, and the selected
 * entry drawn solid blue like a focused launcher button. Keys are routed in by the activity through [model].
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
        text = "PAUSED"; gravity = Gravity.CENTER
        PixelFont.style(this, PixelFont.unit(context, 2.6f), 2)
        setTextColor(Paper.INK)
    }

    init {
        isClickable = true // swallow touches meant for the game underneath
        setBackgroundColor(Color.argb(0xEE, Color.red(Paper.GROUND), Color.green(Paper.GROUND), Color.blue(Paper.GROUND)))
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(title, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (16 * density).toInt() })
        buttons.forEach { col.addView(it, LinearLayout.LayoutParams(-1, (64 * density).toInt()).apply { topMargin = (8 * density).toInt() }) }
        addView(col, LayoutParams((440 * density).toInt(), -2, Gravity.CENTER))
        refresh()
    }

    /** Kept for callers; the menu is always paper, so only the frame weight follows the game. */
    fun applyStyle(s: PixelStyle) { buttons.forEach { it.applyStyle(s) } }

    /** Redraws the selection highlight and the labels (the touch-controls entry shows its value). */
    fun refresh() {
        buttons.forEachIndexed { i, b -> b.highlighted = i == model.selected; b.invalidate() }
    }
}
