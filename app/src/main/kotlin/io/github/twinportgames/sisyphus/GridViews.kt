package io.github.twinportgames.sisyphus

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * The launcher's look: an off-white sheet of construction grid (the grid PuzzleScript games are built on), ink boxes,
 * one blue, and titles built cell by cell. The play screen, pause menu and companion keep each game's own palette.
 */
object Grid {
    const val GROUND = 0xFFF7F7F4.toInt()
    const val RULE = 0xFFD3DBFB.toInt()
    const val INK = 0xFF16181D.toInt()
    const val INK_SOFT = 0xFF4A4E5A.toInt()
    const val BLUE = 0xFF2F5BFF.toInt()
    const val BLUE_TINT = 0xFFE6ECFF.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()

    /** The visible grid pitch, in dp. Every margin and height is a multiple of [STEP]. */
    const val CELL = 24
    const val STEP = 8

    val SANS: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val SANS_BOLD: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    val SANS_MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
}

/**
 * Ground plus hairline grid. Lines sit on whole pixels at an integer pitch, offset so they meet the content's edges;
 * it is the view's own background, so it scrolls with the content.
 */
class GridBackground(private val pitch: Int, private val offX: Int, private val offY: Int, private val lineW: Int) : Drawable() {
    private val line = Paint().apply { color = Grid.RULE }
    override fun draw(c: Canvas) {
        val b = bounds
        c.drawColor(Grid.GROUND)
        var x = b.left + Math.floorMod(offX, pitch)
        while (x <= b.right) { c.drawRect(x.toFloat(), b.top.toFloat(), (x + lineW).toFloat(), b.bottom.toFloat(), line); x += pitch }
        var y = b.top + Math.floorMod(offY, pitch)
        while (y <= b.bottom) { c.drawRect(b.left.toFloat(), y.toFloat(), b.right.toFloat(), (y + lineW).toFloat(), line); y += pitch }
    }
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(cf: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}

/** 5x5 letterforms for the cell-built titles. Unknown characters draw as a gap. */
object CellFont {
    private val glyphs = mapOf(
        'A' to "#####|#...#|#####|#...#|#...#", 'B' to "####.|#...#|####.|#...#|####.", 'C' to "#####|#....|#....|#....|#####",
        'D' to "####.|#...#|#...#|#...#|####.", 'E' to "#####|#....|####.|#....|#####", 'F' to "#####|#....|####.|#....|#....",
        'G' to "#####|#....|#.###|#...#|#####", 'H' to "#...#|#...#|#####|#...#|#...#", 'I' to "#####|..#..|..#..|..#..|#####",
        'J' to "....#|....#|....#|#...#|#####", 'K' to "#...#|#..#.|###..|#..#.|#...#", 'L' to "#....|#....|#....|#....|#####",
        'M' to "#...#|##.##|#.#.#|#...#|#...#", 'N' to "#...#|##..#|#.#.#|#..##|#...#", 'O' to "#####|#...#|#...#|#...#|#####",
        'P' to "####.|#...#|####.|#....|#....", 'Q' to "#####|#...#|#.#.#|#..#.|###.#", 'R' to "####.|#...#|####.|#..#.|#...#",
        'S' to "#####|#....|#####|....#|#####", 'T' to "#####|..#..|..#..|..#..|..#..", 'U' to "#...#|#...#|#...#|#...#|#####",
        'V' to "#...#|#...#|#...#|.#.#.|..#..", 'W' to "#...#|#...#|#.#.#|##.##|#...#", 'X' to "#...#|.#.#.|..#..|.#.#.|#...#",
        'Y' to "#...#|.#.#.|..#..|..#..|..#..", 'Z' to "#####|...#.|..#..|.#...|#####",
    )

    /** Filled cells of [text] as (column, row) pairs, letters 5 wide with a 1-cell gap. */
    fun cells(text: String): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>()
        text.uppercase().forEachIndexed { i, ch ->
            val rows = glyphs[ch]?.split('|') ?: return@forEachIndexed
            rows.forEachIndexed { r, row -> row.forEachIndexed { c, px -> if (px == '#') out += (i * 6 + c) to r } }
        }
        return out
    }

    fun columns(text: String) = if (text.isEmpty()) 0 else text.length * 6 - 1
}

/** A title built cell by cell on the grid. On first show the cells fill in a quick left-to-right sweep. */
class CellTitle(context: Context, private val text: String, private val cellPx: Int) : View(context) {
    private val ink = Paint().apply { color = Grid.INK }
    private val seam = Paint().apply { color = 0x33FFFFFF; strokeWidth = 1f }
    private val cells = CellFont.cells(text)
    private val cols = CellFont.columns(text)
    private var start = 0L
    private val duration = 420L
    private val ease = DecelerateInterpolator(2f)

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(cols * cellPx, 5 * cellPx)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // The sweep plays once per title per launch, not on every re-render.
        start = if (swept.add(text)) SystemClock.uptimeMillis() else 0L
    }

    companion object { private val swept = HashSet<String>() }

    override fun onDraw(c: Canvas) {
        val t = ((SystemClock.uptimeMillis() - start).toFloat() / duration).coerceIn(0f, 1f)
        val reach = ease.getInterpolation(t) * (cols + 5)
        for ((x, y) in cells) {
            if (x + y > reach) continue
            c.drawRect((x * cellPx).toFloat(), (y * cellPx).toFloat(), ((x + 1) * cellPx).toFloat(), ((y + 1) * cellPx).toFloat(), ink)
        }
        // The grid stays visible through the letters, as on a construction sheet.
        for (x in 1 until cols) c.drawLine((x * cellPx).toFloat(), 0f, (x * cellPx).toFloat(), (5 * cellPx).toFloat(), seam)
        for (y in 1 until 5) c.drawLine(0f, (y * cellPx).toFloat(), (cols * cellPx).toFloat(), (y * cellPx).toFloat(), seam)
        if (t < 1f) postInvalidateOnAnimation()
    }
}

/**
 * A square-cornered button on the grid. Kinds: [Kind.ROW] (game row: title, author, status on the right),
 * [Kind.ACTION] (outlined, label centred), [Kind.PRIMARY] (blue outline and the diagonal slash), [Kind.ICON] (a drawn
 * glyph). Focus fills the box blue and adds a filled cursor cell at the left edge, so it never relies on colour alone.
 * Rows in a ruled table share rules: a row followed by another leaves its bottom rule to the next one.
 */
class GridButton(context: Context, private val label: () -> String, val kind: Kind, private val onTap: () -> Unit) : View(context) {
    enum class Kind { ROW, ACTION, PRIMARY, ICON }
    enum class Glyph { SOURCE, DELETE }

    private val d = resources.displayMetrics.density
    private val stroke = Math.round(2 * d).toFloat()
    private val fill = Paint()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * d; strokeCap = Paint.Cap.SQUARE }
    private var down = false

    var detail: (() -> String)? = null
    var status: (() -> String)? = null
    var glyph: Glyph? = null
    var textSizePx = 18f * d
    var ruleBottom = true
    var ruleLeft = true

    /** When set, the first press arms the button (drawn ink, showing this word) and only a second press acts. */
    var confirmWord: String? = null
    private var armed = false

    // No platform focus highlight over the drawing: focus is drawn by the button itself (fill plus cursor cell).
    init { isClickable = true; isFocusable = true; isFocusableInTouchMode = false; defaultFocusHighlightEnabled = false }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        if (!gainFocus) armed = false
        invalidate()
    }

    private fun fire() {
        if (confirmWord != null && !armed) { armed = true; invalidate(); return }
        armed = false; invalidate(); onTap()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(keyCode)) { if (event.repeatCount == 0) { down = true; invalidate() }; return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(keyCode)) { down = false; fire(); return true }
        return super.onKeyUp(keyCode, event)
    }

    private fun isConfirm(k: Int) = k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_DPAD_CENTER

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { down = true; invalidate(); return true }
            MotionEvent.ACTION_UP -> { down = false; invalidate(); if (e.x in 0f..width.toFloat() && e.y in 0f..height.toFloat()) fire(); return true }
            MotionEvent.ACTION_CANCEL -> { down = false; invalidate(); return true }
        }
        return super.onTouchEvent(e)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val focused = isFocused
        val solid = down || focused || armed
        fill.color = when { down || armed -> Grid.INK; focused -> Grid.BLUE; else -> Grid.GROUND }
        val fg = when { solid -> Grid.WHITE; kind == Kind.PRIMARY -> Grid.BLUE; else -> Grid.INK }
        c.drawRect(0f, 0f, w, h, fill)

        // Rules: top and right always; bottom and left unless a neighbour draws them.
        fill.color = when { down || armed -> Grid.INK; focused || kind == Kind.PRIMARY -> Grid.BLUE; else -> Grid.INK }
        c.drawRect(0f, 0f, w, stroke, fill)
        c.drawRect(w - stroke, 0f, w, h, fill)
        if (ruleBottom) c.drawRect(0f, h - stroke, w, h, fill)
        if (ruleLeft) c.drawRect(0f, 0f, stroke, h, fill)

        if (armed) {
            text.typeface = Grid.SANS_BOLD; text.textSize = 15f * d; text.letterSpacing = 0.08f; text.color = Grid.WHITE
            val word = confirmWord ?: ""
            fit(word, w - 8 * d)
            c.drawText(word, (w - text.measureText(word)) / 2, baseline(h / 2), text)
            return
        }

        val pad = 16 * d
        val cursor = 8 * d
        var left = pad
        if (kind == Kind.ROW || (focused && kind != Kind.ICON)) {
            // Cursor cell: a filled square at the left edge, visible without colour. Rows keep its gutter at rest too,
            // so the title does not move when focus arrives.
            if (focused) { fill.color = Grid.WHITE; c.drawRect(pad, (h - cursor) / 2, pad + cursor, (h + cursor) / 2, fill) }
            left = pad + cursor + 12 * d
        }

        if (kind == Kind.ICON) { drawGlyph(c, w, h, fg); return }

        var right = w - pad
        if (kind == Kind.PRIMARY || (focused && kind == Kind.ACTION)) {
            // The diagonal slash: the one mark the primary actions carry.
            pen.color = fg
            val sz = h * 0.36f
            c.drawLine(right - sz, (h + sz) / 2, right, (h - sz) / 2, pen)
            right -= sz + 16 * d
        }

        val st = status?.invoke()
        if (st != null) {
            text.typeface = Grid.SANS_MEDIUM; text.textSize = 14f * d; text.letterSpacing = 0.12f
            text.color = fg
            val sw = text.measureText(st)
            c.drawText(st, right - sw, baseline(h / 2), text)
            right -= sw + 20 * d
        }

        val main = label()
        val det = detail?.invoke()
        text.letterSpacing = if (kind == Kind.ROW) 0f else 0.1f
        text.typeface = if (kind == Kind.ROW) Grid.SANS_BOLD else Grid.SANS_MEDIUM
        text.textSize = if (kind == Kind.ROW) 20f * d else textSizePx
        text.color = fg
        val room = right - left
        fit(main, room)
        if (kind == Kind.ROW) {
            val y = if (det != null) h * 0.40f else h / 2
            c.drawText(main, left, baseline(y), text)
            if (det != null) {
                text.typeface = Grid.SANS; text.textSize = 14f * d; text.letterSpacing = 0f
                text.color = if (solid) Grid.WHITE else Grid.INK_SOFT
                fit(det, room)
                c.drawText(det, left, baseline(h * 0.70f), text)
            }
        } else {
            val x = if (kind == Kind.PRIMARY) left else left + (room - text.measureText(main)) / 2
            c.drawText(main, x, baseline(h / 2), text)
        }
    }

    private fun fit(s: String, room: Float) { val m = text.measureText(s); if (m > room && m > 0) text.textSize *= room / m }
    private fun baseline(cy: Float) = cy - (text.ascent() + text.descent()) / 2

    private fun drawGlyph(c: Canvas, w: Float, h: Float, color: Int) {
        pen.color = color
        val s = minOf(w, h) * 0.17f
        val cx = w / 2; val cy = h / 2
        when (glyph) {
            Glyph.SOURCE -> { // an arrow leaving its box: open the author's page
                c.drawLine(cx - s, cy + s, cx + s, cy - s, pen)
                c.drawLine(cx + s, cy - s, cx + s * 0.1f, cy - s, pen)
                c.drawLine(cx + s, cy - s, cx + s, cy - s * 0.1f, pen)
            }
            Glyph.DELETE -> {
                c.drawLine(cx - s, cy - s, cx + s, cy + s, pen)
                c.drawLine(cx - s, cy + s, cx + s, cy - s, pen)
            }
            null -> {}
        }
    }
}
