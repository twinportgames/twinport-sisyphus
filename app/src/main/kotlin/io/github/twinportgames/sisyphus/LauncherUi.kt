package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.twinportgames.sisyphus.core.Immersive
import io.github.twinportgames.sisyphus.core.PixelFont

/**
 * Builds the launcher screens on the construction grid (see [Grid]). Every edge lands on a line of the visible 24 dp grid:
 * heights are whole cells and the side margins centre a whole number of columns. Game rows form one ruled table.
 * The D-pad or stick moves the focus, A taps, B goes back (ADR 0014).
 */
class LauncherUi(private val activity: Activity) {
    private val density = activity.resources.displayMetrics.density
    private fun dp(v: Int) = Math.round(v * density)

    /** One grid cell in whole pixels; every size below is a multiple of it. */
    private val cell = dp(Grid.CELL)
    private val cols = (activity.resources.displayMetrics.widthPixels - 2 * cell) / cell
    private val side = (activity.resources.displayMetrics.widthPixels - cols * cell) / 2
    private fun cells(n: Int) = n * cell

    /** The focusable views in screen order, for restoring focus after a re-render. */
    private val focusables = ArrayList<View>()
    private var lastRow: List<GridButton>? = null

    val column = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(side, cell, side, cells(2))
        background = GridBackground(cell, side, cell, maxOf(1, Math.round(density / 2)))
    }
    val scroll = ScrollView(activity).apply {
        setBackgroundColor(Grid.GROUND)
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        addView(column)
    }

    private fun place(v: View, lp: LinearLayout.LayoutParams) { lastRow = null; column.addView(v, lp) }

    /** Pixel-font text: [unit] screen pixels per font pixel; caps get two font pixels of tracking. */
    private fun label(t: TextView, unit: Int, color: Int, caps: Boolean) = t.apply {
        PixelFont.style(this, unit, if (caps) 2 else 0)
        setTextColor(color)
        setLineSpacing(0f, 1.25f)
    }

    /** Holds a text block and rounds its height up to whole cells, so whatever follows starts on a grid line. */
    private class CellSnap(context: Context, private val cell: Int) : FrameLayout(context) {
        override fun onMeasure(w: Int, h: Int) {
            super.onMeasure(w, h)
            val snapped = ((measuredHeight + cell - 1) / cell).coerceAtLeast(1) * cell
            setMeasuredDimension(measuredWidth, snapped)
        }
    }

    private fun snapped(t: TextView, topCells: Int): CellSnap = CellSnap(activity, cell).also {
        it.addView(t, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        place(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cells(topCells) })
    }

    /** The screen's header: a cell-built title on the left and any buttons on the right, two cells tall. */
    fun header(title: String, vararg buttons: GridButton) {
        val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(CellTitle(activity, title, dp(Grid.STEP)), LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.TOP })
        row.addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
        buttons.forEachIndexed { i, b ->
            if (i > 0) b.ruleLeft = false
            row.addView(b, LinearLayout.LayoutParams(cells(8), cells(2)))
            focusables += b
        }
        place(row, LinearLayout.LayoutParams(-1, cells(2)))
    }

    /** A short sentence under the header or at the foot of a list. */
    fun note(text: String): TextView = label(TextView(activity).apply { this.text = text }, Grid.bodyUnit(activity), Grid.INK_SOFT, false).also { snapped(it, 1) }

    /** A list heading: small tracked caps in blue, with a hairline running to the right edge. */
    fun section(text: String) {
        val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(TextView(activity).apply { this.text = text.uppercase() }, Grid.labelUnit(activity), Grid.BLUE, true), LinearLayout.LayoutParams(-2, -2))
        row.addView(View(activity).apply { setBackgroundColor(Grid.BLUE) }, LinearLayout.LayoutParams(0, dp(1), 1f).apply { leftMargin = dp(Grid.STEP * 2) })
        place(row, LinearLayout.LayoutParams(-1, cell).apply { topMargin = cell })
    }

    /** One line for progress and errors, in a pale blue band; hidden while empty. */
    fun status(): TextView {
        val t = label(TextView(activity), Grid.bodyUnit(activity), Grid.INK, true)
        t.setPadding(dp(Grid.STEP * 2), 0, dp(Grid.STEP * 2), 0)
        val box = snapped(t, 1)
        box.background = ColorDrawable(Grid.BLUE_TINT)
        box.visibility = View.GONE
        t.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { box.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        return t
    }

    fun button(label: () -> String, onTap: () -> Unit) = GridButton(activity, label, GridButton.Kind.ACTION, onTap).also { it.tag = "b:" + label() }

    fun primary(label: () -> String, onTap: () -> Unit) = GridButton(activity, label, GridButton.Kind.PRIMARY, onTap).also { it.tag = "b:" + label() }

    /** A full-width button, two cells tall, one cell below what precedes it. */
    fun add(b: GridButton) {
        place(b, LinearLayout.LayoutParams(-1, cells(2)).apply { topMargin = cell })
        focusables += b
    }

    /** Two buttons side by side on whole columns, sharing their middle rule. */
    fun buttonPair(a: GridButton, b: GridButton) {
        val r = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        b.ruleLeft = false
        r.addView(a, LinearLayout.LayoutParams(cells(cols / 2), cells(2)))
        r.addView(b, LinearLayout.LayoutParams(0, cells(2), 1f))
        place(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
        focusables += a; focusables += b
    }

    /** Three buttons side by side on whole columns, sharing their rules; the last takes what is left. */
    fun buttonTriple(a: GridButton, b: GridButton, c: GridButton) {
        val r = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        b.ruleLeft = false; c.ruleLeft = false
        r.addView(a, LinearLayout.LayoutParams(cells(cols / 3), cells(2)))
        r.addView(b, LinearLayout.LayoutParams(cells(cols / 3), cells(2)))
        r.addView(c, LinearLayout.LayoutParams(0, cells(2), 1f))
        place(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
        focusables += a; focusables += b; focusables += c
    }

    /**
     * A game row, three cells tall: the main button plus square cells for the side actions. Consecutive rows form one
     * ruled table: no gaps, and each rule is shared with the neighbour.
     */
    fun gameRow(main: GridButton, vararg side: GridButton) {
        val r = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val h = cells(3)
        r.addView(main, LinearLayout.LayoutParams(0, h, 1f))
        side.forEach { it.ruleLeft = false; r.addView(it, LinearLayout.LayoutParams(h, h)) }
        lastRow?.forEach { it.ruleBottom = false }
        column.addView(r, LinearLayout.LayoutParams(-1, -2))
        lastRow = listOf(main) + side
        focusables += main; focusables.addAll(side)
    }

    /**
     * A setting, three cells tall: the name and a one-line explanation, then one cell per value with the current one
     * solid. A on the name steps to the next value; A or a tap on a value picks it.
     */
    fun settingRow(key: String, title: String, detail: String, values: List<String>, current: () -> Int, onPick: (Int) -> Unit) {
        lateinit var cells: List<GridButton>
        fun refresh() = cells.forEachIndexed { i, c -> c.current = i == current() }
        val main = GridButton(activity, { title }, GridButton.Kind.ROW) { onPick((current() + 1) % values.size); refresh() }
            .also { it.detail = { detail }; it.tag = key }
        cells = values.mapIndexed { i, v ->
            GridButton(activity, { v }, GridButton.Kind.ACTION) { onPick(i); refresh() }
                .also { it.tag = "$key:$i"; it.labelUnit = Grid.labelUnit(activity); it.slashOnFocus = false }
        }
        refresh()
        gameRow(main, *cells.toTypedArray())
    }

    fun rowButton(key: String, title: String, author: String, status: String, onTap: () -> Unit) =
        GridButton(activity, { title }, GridButton.Kind.ROW, onTap).also { it.detail = { author }; it.status = { status }; it.tag = key }

    fun iconButton(key: String, glyph: GridButton.Glyph, description: String, onTap: () -> Unit) =
        GridButton(activity, { "" }, GridButton.Kind.ICON, onTap).also { it.glyph = glyph; it.contentDescription = description; it.tag = key }

    fun input(hint: String, onDone: () -> Unit): EditText = EditText(activity).apply {
        this.hint = hint
        tag = "i:$hint"
        setHintTextColor(Grid.INK_SOFT); setTextColor(Grid.INK)
        PixelFont.style(this, Grid.labelUnit(activity))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        setSingleLine()
        val box = GradientDrawable().apply { setColor(Grid.WHITE); setStroke(dp(2), Grid.INK) }
        background = box
        setPadding(dp(Grid.STEP * 2), 0, dp(Grid.STEP * 2), 0)
        gravity = Gravity.CENTER_VERTICAL
        highlightColor = Grid.BLUE_TINT
        textCursorDrawable = GradientDrawable().apply { setColor(Grid.INK); setSize(dp(2), dp(22)) }
        // Focus changes the fill and the rule weight, not only the colour.
        setOnFocusChangeListener { _, has ->
            box.setColor(if (has) Grid.BLUE_TINT else Grid.WHITE)
            box.setStroke(dp(if (has) 4 else 2), if (has) Grid.BLUE else Grid.INK)
        }
        setOnEditorActionListener { _, _, _ -> onDone(); true }
    }

    /** An input with its action button on the same row, two cells tall; they share a rule. */
    fun inputRow(field: EditText, action: GridButton) {
        val r = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        action.ruleLeft = false
        r.addView(field, LinearLayout.LayoutParams(0, cells(2), 1f))
        r.addView(action, LinearLayout.LayoutParams(cells(8), cells(2)))
        place(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
        focusables += field; focusables += action
    }

    /** Where focus and scrolling were, so a re-render can put the player back in the same place. */
    class Place(val key: Any?, val index: Int, val scrollY: Int)

    fun snapshot(): Place? {
        val f = focusables.indexOfFirst { it.isFocused }
        if (f < 0) return null
        return Place(focusables[f].tag, f, scroll.scrollY)
    }

    /** Shows this screen, restoring [place] if given (the same item, else the item now at its position). */
    fun show(place: Place?, default: View) {
        activity.setContentView(scroll)
        val w = activity.window
        w.setBackgroundDrawable(ColorDrawable(Grid.GROUND))
        @Suppress("DEPRECATION") run { w.statusBarColor = Grid.GROUND; w.navigationBarColor = Grid.GROUND }
        val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        w.insetsController?.setSystemBarsAppearance(light, light)
        Immersive.apply(w)
        if (place == null) { default.isFocusedByDefault = true; default.requestFocus(); return }
        val target = focusables.firstOrNull { place.key != null && it.tag == place.key }
            ?: focusables.getOrNull(place.index.coerceAtMost(focusables.size - 1)) ?: default
        target.requestFocus()
        if (place.scrollY >= 0) scroll.post { scroll.scrollTo(0, place.scrollY); target.requestFocus() }
    }

    companion object {
        /** The button printed B leaves a sub-screen (ADR 0022). Returns true when the key was used. */
        fun isBack(e: KeyEvent) = io.github.twinportgames.sisyphus.core.Pads.isBack(e)
    }
}
