package io.github.twinportgames.notebook

/** A rectangle in whatever unit the port lays its notebook out in (canvas pixels, view pixels). */
data class Zone(val x: Int, val y: Int, val w: Int, val h: Int) {
    fun contains(px: Int, py: Int) = px in x until x + w && py in y until y + h
    val centerX get() = x + w / 2
    val centerY get() = y + h / 2
    fun overlaps(o: Zone) = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h
}

/**
 * The rule behind every YES/NO question asked before something is destroyed: a companion notebook's "DELETE THIS PAGE?"
 * (touch only, ADR 0015) and a launcher's "REMOVE GAME DATA?" (touch and pad, ADR 0014). No port confirms by pressing the
 * same button again.
 *
 * NO is the default and a tap outside the box is NO. For [deadMs] after the box opens every tap is ignored, so the second
 * tap of a double tap on DELETE PAGE neither deletes nor dismisses the question. Times are the touch events' own
 * (`MotionEvent.eventTime`, uptime milliseconds), so a tap that waited in the queue is judged by when it happened.
 *
 * The box never draws itself: each port draws [QUESTION], [YES] and [NO] with its own font and shades (ADR 0012), NO
 * filled. A port whose YES and NO are its own buttons calls [tap] with a [Tap]; a port that draws on a canvas gives a
 * [Layout] and calls [tap] with the position. Android-free.
 *
 * **Pad (launchers only).** The [focus] starts on NO at every [open]. YES needs a deliberate [move] and then a [press];
 * [back] (B or Back) is NO wherever the focus is. Presses and moves inside the dead time are ignored, and so are key
 * repeats (`KeyEvent.repeatCount > 0`), so pressing A again and again, or holding it, never answers YES. Times are
 * `KeyEvent.eventTime`, the same clock as the touch events. The port draws the focused button filled.
 */
class DeleteConfirm(val deadMs: Long = DEAD_MS) {
    /** What was tapped: the YES button, the NO button, or anywhere outside the box. */
    enum class Tap { YES, NO, OUTSIDE }
    /** NONE: nothing happens and the box stays as it was. DELETE: delete the page. CANCEL: keep it. The last two close the box. */
    enum class Answer { NONE, DELETE, CANCEL }

    /** Where a port draws the box and its two buttons. Check it against the rules with [problems] in a test. */
    class Layout(val box: Zone, val yes: Zone, val no: Zone) {
        /** What a tap at ([x], [y]) is on. Null for the blank part of the box, which answers nothing. */
        fun at(x: Int, y: Int): Tap? = when {
            yes.contains(x, y) -> Tap.YES
            no.contains(x, y) -> Tap.NO
            box.contains(x, y) -> null
            else -> Tap.OUTSIDE
        }

        /**
         * What is wrong with this layout, given the zone of the DELETE PAGE control that opens the box. Empty when it follows
         * the rules: both buttons inside the box and apart, NO in line with the DELETE PAGE tap (same column or row, so a
         * repeated tap heads for NO), YES farther from it than NO.
         */
        fun problems(deleteTap: Zone): List<String> = buildList {
            for ((name, z) in listOf(YES to yes, NO to no))
                if (z.x < box.x || z.y < box.y || z.x + z.w > box.x + box.w || z.y + z.h > box.y + box.h) add("$name is not inside the box")
            if (yes.overlaps(no)) add("YES and NO overlap")
            else {
                val gap = maxOf(maxOf(no.x - (yes.x + yes.w), yes.x - (no.x + no.w)), maxOf(no.y - (yes.y + yes.h), yes.y - (no.y + no.h)))
                val need = minOf(minOf(yes.w, no.w), maxOf(yes.h, no.h) * 2) / 2
                if (gap < need) add("YES is not far enough from NO (gap $gap, need $need)")
            }
            val inColumn = deleteTap.centerX in no.x until no.x + no.w
            val inRow = deleteTap.centerY in no.y until no.y + no.h
            if (!inColumn && !inRow) add("NO is not in line with the DELETE PAGE tap")
            fun dist(z: Zone) = Math.abs(z.centerX - deleteTap.centerX) + Math.abs(z.centerY - deleteTap.centerY)
            if (dist(yes) <= dist(no)) add("YES is as near to the DELETE PAGE tap as NO")
        }
    }

    private var openedAt = 0L
    var isOpen = false
        private set
    /** The button the pad is on: [Tap.NO] at every [open], [Tap.YES] only after a [move]. Draw it filled. */
    var focus = Tap.NO
        private set

    /** Opens the box at event time [at]; the dead time starts here and the pad focus is on NO. */
    fun open(at: Long) { isOpen = true; openedAt = at; focus = Tap.NO }

    /** Closed without an answer (the notebook closed, the page changed): nothing is deleted. */
    fun dismiss() { isOpen = false }

    /** A tap on [t] at event time [at]. NONE while closed or inside the dead time; otherwise the box closes. */
    fun tap(t: Tap, at: Long): Answer {
        if (!isOpen || at - openedAt < deadMs) return Answer.NONE
        isOpen = false
        return if (t == Tap.YES) Answer.DELETE else Answer.CANCEL
    }

    /** A tap at ([x], [y]) on a box drawn at [layout], at event time [at]. */
    fun tap(x: Int, y: Int, layout: Layout, at: Long): Answer = layout.at(x, y)?.let { tap(it, at) } ?: Answer.NONE

    private fun live(at: Long, repeat: Int) = isOpen && repeat == 0 && at - openedAt >= deadMs

    /** The pad moves the focus to [to] (YES or NO) at event time [at]. False, and nothing moves, while closed, in the dead time or on a key repeat. */
    fun move(to: Tap, at: Long, repeat: Int = 0): Boolean {
        if (to == Tap.OUTSIDE || !live(at, repeat) || to == focus) return false
        focus = to
        return true
    }

    /**
     * A D-pad or stick push ([dx], [dy]: -1, 0 or 1) on a box drawn at [layout]: the focus moves only when the other button
     * lies that way, so a port never has to know which side its YES is on.
     */
    fun move(dx: Int, dy: Int, layout: Layout, at: Long, repeat: Int = 0): Boolean {
        val (from, to) = if (focus == Tap.YES) layout.yes to layout.no else layout.no to layout.yes
        val towards = when {
            dx != 0 && dy == 0 -> from.y < to.y + to.h && to.y < from.y + from.h && (to.centerX - from.centerX) * dx > 0
            dy != 0 && dx == 0 -> from.x < to.x + to.w && to.x < from.x + from.w && (to.centerY - from.centerY) * dy > 0
            else -> false
        }
        return towards && move(if (focus == Tap.YES) Tap.NO else Tap.YES, at, repeat)
    }

    /** A (or Enter) at event time [at]: answers the focused button. NONE while closed, in the dead time or on a key repeat. */
    fun press(at: Long, repeat: Int = 0): Answer = if (live(at, repeat)) tap(focus, at) else Answer.NONE

    /** B or Back at event time [at]: NO, wherever the focus is. NONE while closed, in the dead time or on a key repeat. */
    fun back(at: Long, repeat: Int = 0): Answer = if (live(at, repeat)) tap(Tap.NO, at) else Answer.NONE

    companion object {
        const val DEAD_MS = 300L
        /** A launcher's question before it removes the imported game files, and the line under it. */
        const val REMOVE_QUESTION = "REMOVE GAME DATA?"
        const val REMOVE_NOTE = "SAVES ARE KEPT"
        /** The wording is the same in every port; the font and shades are the port's. */
        const val QUESTION = "DELETE THIS PAGE?"
        const val YES = "YES"
        const val NO = "NO"
        const val UNDO = "UNDO"
        const val DELETED = "PAGE DELETED"
        const val RESTORED = "PAGE RESTORED"

        /** The layout for the 256-wide native companion canvas with the page drawn at [pageY] (Void Stranger's sheet). */
        fun canvasLayout(pageY: Int) = Layout(Zone(40, pageY + 34, 176, 60), yes = Zone(54, pageY + 67, 56, 18), no = Zone(138, pageY + 67, 64, 18))
    }
}
