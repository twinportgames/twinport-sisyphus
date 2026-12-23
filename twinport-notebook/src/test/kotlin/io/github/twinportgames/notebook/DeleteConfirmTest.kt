package io.github.twinportgames.notebook

import io.github.twinportgames.notebook.DeleteConfirm.Answer
import io.github.twinportgames.notebook.DeleteConfirm.Tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteConfirmTest {
    private val py = 24
    private val l = DeleteConfirm.canvasLayout(py)
    private fun open() = DeleteConfirm().also { it.open(10_000) }

    // ---- the rule, for a port whose YES and NO are its own buttons ----

    @Test fun everyTapIsIgnoredDuringTheDeadTime() {
        val c = open()
        for (t in Tap.values()) { assertEquals(Answer.NONE, c.tap(t, 10_299)); assertTrue(c.isOpen) }
        assertEquals(Answer.DELETE, c.tap(Tap.YES, 10_300)); assertFalse(c.isOpen)
    }

    /** The second tap of a double tap on DELETE PAGE lands in the dead time: nothing is deleted and the question stays up. */
    @Test fun aDoubleTapOnDeletePageLeavesTheQuestionOpen() {
        val c = open()
        assertEquals(Answer.NONE, c.tap(Tap.OUTSIDE, 10_120)); assertTrue(c.isOpen)
    }

    @Test fun noIsTheDefaultAndOutsideIsNo() {
        assertEquals(Answer.CANCEL, open().tap(Tap.NO, 10_300))
        val c = open()
        assertEquals(Answer.CANCEL, c.tap(Tap.OUTSIDE, 12_000)); assertFalse(c.isOpen)
    }

    @Test fun aClosedBoxAnswersNothing() {
        val c = DeleteConfirm()
        assertEquals(Answer.NONE, c.tap(Tap.YES, 5_000))
        val d = open(); d.dismiss(); assertFalse(d.isOpen)
        assertEquals(Answer.NONE, d.tap(Tap.YES, 11_000))
        val e = open(); e.tap(Tap.YES, 11_000)
        assertEquals(Answer.NONE, e.tap(Tap.YES, 11_100))
    }

    @Test fun reopeningStartsTheDeadTimeAgain() {
        val c = open(); c.tap(Tap.NO, 10_300); c.open(10_400)
        assertEquals(Answer.NONE, c.tap(Tap.YES, 10_500))
        assertEquals(Answer.DELETE, c.tap(Tap.YES, 10_700))
    }

    @Test fun theDeadTimeCanBeSet() {
        assertEquals(300L, DeleteConfirm.DEAD_MS); assertEquals(300L, DeleteConfirm().deadMs)
        val c = DeleteConfirm(deadMs = 50).also { it.open(0) }
        assertEquals(Answer.DELETE, c.tap(Tap.YES, 50))
    }

    // ---- the same rule by position, for a port that draws the box on a canvas ----

    @Test fun positionsMapToYesNoAndOutside() {
        assertEquals(Tap.YES, l.at(l.yes.x + 1, l.yes.y + 1))
        assertEquals(Tap.NO, l.at(l.no.x + 1, l.no.y + 1))
        assertEquals(Tap.OUTSIDE, l.at(2, 2))
        assertEquals(Tap.OUTSIDE, l.at(l.box.x + l.box.w, l.box.y))       // just outside
        assertEquals(null, l.at(l.box.x + 2, l.box.y + 2))                // blank inside the box
    }

    @Test fun tapByPosition() {
        fun ans(x: Int, y: Int, at: Long = 10_300) = open().let { c -> c.tap(x, y, l, at) to c.isOpen }
        assertEquals(Answer.DELETE to false, ans(l.yes.x + 5, l.yes.y + 5))
        assertEquals(Answer.NONE to true, ans(l.yes.x + 5, l.yes.y + 5, 10_299))
        assertEquals(Answer.CANCEL to false, ans(l.no.x + 1, l.no.y + 1))
        assertEquals(Answer.CANCEL to false, ans(0, 0))
        assertEquals(Answer.NONE to true, ans(0, 0, 10_299))
        assertEquals(Answer.NONE to true, ans(l.box.x + 2, l.box.y + 2))  // blank inside the box keeps it open
    }

    // ---- layout rules ----

    /** The native canvas layout is Void Stranger's: NO above its DELETE PAGE menu box (x 120, width 90), YES on the far side. */
    @Test fun canvasLayoutFollowsTheRules() {
        val deleteTap = Zone(120, 152, 90, 18)
        assertEquals(emptyList<String>(), l.problems(deleteTap))
        assertEquals(Zone(40, py + 34, 176, 60), l.box)
        assertEquals(Zone(54, py + 67, 56, 18), l.yes)
        assertEquals(Zone(138, py + 67, 64, 18), l.no)
    }

    /** A view layout like Sisyphus's: NO on the DELETE PAGE button's own row, YES well to the left. */
    @Test fun aRowLayoutFollowsTheRules() {
        val deleteTap = Zone(500, 300, 600, 136)
        val row = DeleteConfirm.Layout(Zone(0, 200, 1600, 260), yes = Zone(20, 290, 500, 150), no = Zone(790, 290, 500, 150))
        assertEquals(emptyList<String>(), row.problems(deleteTap))
    }

    @Test fun problemsNameALayoutThatBreaksTheRules() {
        val deleteTap = Zone(120, 152, 90, 18)
        val box = Zone(40, 58, 176, 60)
        // YES and NO swapped: YES is now where a second tap on DELETE PAGE lands
        val swapped = DeleteConfirm.Layout(box, yes = Zone(138, 91, 64, 18), no = Zone(54, 91, 56, 18))
        assertTrue(swapped.problems(deleteTap).any { it.startsWith("NO is not in line") })
        assertTrue(swapped.problems(deleteTap).any { it.startsWith("YES is as near") })
        val outside = DeleteConfirm.Layout(box, yes = Zone(0, 91, 30, 18), no = Zone(138, 91, 64, 18))
        assertTrue(outside.problems(deleteTap).any { "inside" in it })
        val touching = DeleteConfirm.Layout(box, yes = Zone(110, 91, 40, 18), no = Zone(138, 91, 64, 18))
        assertTrue(touching.problems(deleteTap).any { "overlap" in it })
        val close = DeleteConfirm.Layout(box, yes = Zone(110, 91, 26, 18), no = Zone(138, 91, 64, 18))
        assertTrue(close.problems(deleteTap).any { "far" in it })
    }

    @Test fun wordingIsShared() {
        assertEquals("DELETE THIS PAGE?", DeleteConfirm.QUESTION)
        assertEquals("YES", DeleteConfirm.YES); assertEquals("NO", DeleteConfirm.NO); assertEquals("UNDO", DeleteConfirm.UNDO)
        assertEquals("PAGE DELETED", DeleteConfirm.DELETED); assertEquals("PAGE RESTORED", DeleteConfirm.RESTORED)
    }
}
