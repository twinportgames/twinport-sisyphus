package io.github.twinportgames.sisyphus

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import io.github.twinportgames.sisyphus.core.Paper
import io.github.twinportgames.sisyphus.core.PixelFont
import io.github.twinportgames.sisyphus.core.pixelLine

/**
 * Sisyphus's one look (launcher, gallery, companion, pause menu): an off-white sheet of construction grid (the grid
 * PuzzleScript games are built on), ink boxes, one blue, titles built cell by cell, and all text in the PuzzleScript
 * engine's own pixel font ([PixelFont]). PuzzleScript games have no house style of their own, so the companion uses this
 * look too, with only a title plate in the running game's colours (DESIGN.md, ADR 0012 Sisyphus exception).
 */
object Grid {
    const val GROUND = Paper.GROUND
    const val RULE = Paper.RULE
    const val INK = Paper.INK
    const val INK_SOFT = Paper.INK_SOFT
    const val BLUE = Paper.BLUE
    const val BLUE_TINT = Paper.BLUE_TINT
    const val WHITE = Paper.WHITE

    /** The visible grid pitch, in dp. Every margin and height is a multiple of [STEP]. */
    const val CELL = 24
    const val STEP = 8

    /** Font units (screen pixels per font pixel) for each text role, from dp so they scale with the screen. */
    fun titleUnit(c: Context) = PixelFont.unit(c, 2.2f)
    fun labelUnit(c: Context) = PixelFont.unit(c, 1.75f)
    fun bodyUnit(c: Context) = PixelFont.unit(c, 1.3f)
    /** Cell size of the stair-drawn icons. */
    fun iconBlock(c: Context) = PixelFont.unit(c, 2.4f)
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
    private val text = Paint().also { PixelFont.style(it, context, Grid.labelUnit(context)) }
    private val pen = Paint()
    private val uTitle = Grid.titleUnit(context)
    private val uLabel = Grid.labelUnit(context)
    private val uBody = Grid.bodyUnit(context)
    private val block = Grid.iconBlock(context)
    private var down = false

    var detail: (() -> String)? = null
    var status: (() -> String)? = null
    var glyph: Glyph? = null
    /** Font unit for ACTION and PRIMARY labels. */
    var labelUnit = Grid.titleUnit(context)
    var ruleBottom = true
    var ruleLeft = true

    /** A setting's current value: drawn as a solid ink cell when not focused. */
    var current = false
        set(v) { field = v; invalidate() }

    /** ACTION buttons show the diagonal slash when focused; narrow value cells turn it off. */
    var slashOnFocus = true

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
        if (isConfirm(event)) { if (event.repeatCount == 0) { down = true; invalidate() }; return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(event)) { down = false; fire(); return true }
        return super.onKeyUp(keyCode, event)
    }

    private fun isConfirm(e: KeyEvent) = io.github.twinportgames.sisyphus.core.Pads.isAccept(e) || e.keyCode == KeyEvent.KEYCODE_ENTER || e.keyCode == KeyEvent.KEYCODE_DPAD_CENTER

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
        val solid = down || focused || armed || current
        fill.color = when { down || armed -> Grid.INK; focused -> Grid.BLUE; current -> Grid.INK; else -> Grid.GROUND }
        val fg = when { solid -> Grid.WHITE; kind == Kind.PRIMARY -> Grid.BLUE; else -> Grid.INK }
        c.drawRect(0f, 0f, w, h, fill)

        // Rules: top and right always; bottom and left unless a neighbour draws them.
        fill.color = when { down || armed -> Grid.INK; focused || kind == Kind.PRIMARY -> Grid.BLUE; else -> Grid.INK }
        c.drawRect(0f, 0f, w, stroke, fill)
        c.drawRect(w - stroke, 0f, w, h, fill)
        if (ruleBottom) c.drawRect(0f, h - stroke, w, h, fill)
        if (ruleLeft) c.drawRect(0f, 0f, stroke, h, fill)

        if (armed) {
            text.letterSpacing = PixelFont.tracking(1); text.color = Grid.WHITE
            val word = confirmWord ?: ""
            val u = PixelFont.fit(text, word, w - 8 * d, uLabel)
            PixelFont.draw(c, word, (w - text.measureText(word)) / 2, PixelFont.capBaseline(h / 2, u), text)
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
        if (kind == Kind.PRIMARY || (focused && kind == Kind.ACTION && slashOnFocus)) {
            // The diagonal slash: the one mark the primary actions carry, drawn as a pixel stair.
            pen.color = fg
            val sz = h * 0.36f
            c.pixelLine(right - sz, (h + sz) / 2, right, (h - sz) / 2, block, pen)
            right -= sz + 16 * d
        }

        val st = status?.invoke()
        if (st != null) {
            text.textSize = PixelFont.size(uLabel); text.letterSpacing = PixelFont.tracking(2)
            text.color = fg
            val sw = text.measureText(st)
            PixelFont.draw(c, st, right - sw, PixelFont.capBaseline(h / 2, uLabel), text)
            right -= sw + 20 * d
        }

        val main = label()
        val det = detail?.invoke()
        text.letterSpacing = if (kind == Kind.ROW) 0f else PixelFont.tracking(2)
        text.color = fg
        val room = right - left
        if (kind == Kind.ROW) {
            val u = PixelFont.fit(text, main, room, uTitle)
            val y = if (det != null) h * 0.38f else h / 2
            PixelFont.draw(c, main, left, PixelFont.capBaseline(y, u), text)
            if (det != null) {
                text.color = if (solid) Grid.WHITE else Grid.INK_SOFT
                val ud = PixelFont.fit(text, det, room, uBody)
                PixelFont.draw(c, det, left, PixelFont.capBaseline(h * 0.72f, ud), text)
            }
        } else {
            val u = PixelFont.fit(text, main, room, labelUnit)
            val x = if (kind == Kind.PRIMARY) left else left + (room - text.measureText(main)) / 2
            PixelFont.draw(c, main, x, PixelFont.capBaseline(h / 2, u), text)
        }
    }

    private fun drawGlyph(c: Canvas, w: Float, h: Float, color: Int) {
        pen.color = color
        val s = minOf(w, h) * 0.17f
        val cx = w / 2; val cy = h / 2
        when (glyph) {
            Glyph.SOURCE -> { // an arrow leaving its box: open the author's page
                c.pixelLine(cx - s, cy + s, cx + s, cy - s, block, pen)
                c.pixelLine(cx + s, cy - s, cx + s * 0.1f, cy - s, block, pen)
                c.pixelLine(cx + s, cy - s, cx + s, cy - s * 0.1f, block, pen)
            }
            Glyph.DELETE -> {
                c.pixelLine(cx - s, cy - s, cx + s, cy + s, block, pen)
                c.pixelLine(cx - s, cy + s, cx + s, cy - s, block, pen)
            }
            null -> {}
        }
    }
}
