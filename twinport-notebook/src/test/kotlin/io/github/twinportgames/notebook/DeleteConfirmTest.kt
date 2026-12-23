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

    // ---- the pad, for a launcher (ADR 0014); the companion stays touch-only (ADR 0015) ----

    @Test fun theFocusStartsOnNoSoAPressAloneKeepsTheData() {
        val c = open()
        assertEquals(Tap.NO, c.focus)
        assertEquals(Answer.CANCEL, c.press(10_300)); assertFalse(c.isOpen)
    }

    /** The old launchers removed the game data on a second press of the same button. Now any number of presses never does. */
    @Test fun pressingAgainAndAgainNeverDeletes() {
        val c = DeleteConfirm()
        var at = 10_000L
        repeat(20) {
            if (!c.isOpen) c.open(at) else assertTrue(c.press(at) != Answer.DELETE)
            at += 80
        }
    }

    @Test fun yesNeedsAMoveAndThenAPress() {
        val c = open()
        assertTrue(c.move(Tap.YES, 10_400)); assertEquals(Tap.YES, c.focus); assertTrue(c.isOpen)
        assertEquals(Answer.DELETE, c.press(10_500)); assertFalse(c.isOpen)
        val d = open()
        d.move(Tap.YES, 10_400); d.move(Tap.NO, 10_500)
        assertEquals(Answer.CANCEL, d.press(10_600))
    }

    @Test fun pressesAndMovesInTheDeadTimeAreIgnored() {
        val c = open()
        assertFalse(c.move(Tap.YES, 10_299)); assertEquals(Tap.NO, c.focus)
        assertEquals(Answer.NONE, c.press(10_299)); assertEquals(Answer.NONE, c.back(10_299)); assertTrue(c.isOpen)
        assertTrue(c.move(Tap.YES, 10_300))
    }

    /** A held D-pad or a held A repeats; a repeat is not a deliberate move or press. */
    @Test fun keyRepeatsAreIgnored() {
        val c = open()
        assertFalse(c.move(Tap.YES, 11_000, repeat = 3)); assertEquals(Tap.NO, c.focus)
        c.move(Tap.YES, 11_100)
        assertEquals(Answer.NONE, c.press(11_200, repeat = 1)); assertTrue(c.isOpen)
        assertEquals(Answer.NONE, c.back(11_200, repeat = 1)); assertTrue(c.isOpen)
    }

    @Test fun bOrBackIsNoWhereverTheFocusIs() {
        val c = open(); c.move(Tap.YES, 10_400)
        assertEquals(Answer.CANCEL, c.back(10_500)); assertFalse(c.isOpen)
        assertEquals(Answer.NONE, c.back(10_600))
    }

    @Test fun onlyYesAndNoTakeTheFocus() {
        val c = open()
        assertFalse(c.move(Tap.OUTSIDE, 11_000)); assertEquals(Tap.NO, c.focus)
    }

    @Test fun everyOpenPutsTheFocusBackOnNo() {
        val c = open(); c.move(Tap.YES, 10_400); c.back(10_500); c.open(11_000)
        assertEquals(Tap.NO, c.focus)
        val d = open(); d.move(Tap.YES, 10_400); d.dismiss(); d.open(11_000)
        assertEquals(Tap.NO, d.focus)
        assertFalse(DeleteConfirm().move(Tap.YES, 5_000))   // closed: no focus to move
        assertEquals(Answer.NONE, DeleteConfirm().press(5_000))
    }

    /** A D-pad direction moves the focus to the button that lies that way in the port's layout; any other direction does nothing. */
    @Test fun aDirectionMovesTowardsTheButtonThatLiesThatWay() {
        val c = open()                                         // canvas layout: YES left of NO, same row
        assertFalse(c.move(1, 0, l, 10_400)); assertFalse(c.move(0, 1, l, 10_400)); assertFalse(c.move(0, -1, l, 10_400))
        assertTrue(c.move(-1, 0, l, 10_400)); assertEquals(Tap.YES, c.focus)
        assertFalse(c.move(-1, 0, l, 10_500)); assertEquals(Tap.YES, c.focus)
        assertTrue(c.move(1, 0, l, 10_600)); assertEquals(Tap.NO, c.focus)
        val stacked = DeleteConfirm.Layout(Zone(0, 0, 100, 100), yes = Zone(10, 10, 80, 20), no = Zone(10, 60, 80, 20))
        val d = open()
        assertFalse(d.move(-1, 0, stacked, 10_400)); assertTrue(d.move(0, -1, stacked, 10_400)); assertEquals(Tap.YES, d.focus)
        assertFalse(open().move(-1, 0, l, 10_299))            // dead time
        assertFalse(open().move(-1, 0, l, 10_400, repeat = 2))
    }

    /** Touch and pad answer the same box: a touch on YES deletes without a pad move, as on the companion. */
    @Test fun touchAndPadShareTheBox() {
        val c = open(); c.move(Tap.YES, 10_400)
        assertEquals(Answer.CANCEL, c.tap(Tap.OUTSIDE, 10_500))
        assertEquals(Answer.DELETE, open().tap(Tap.YES, 10_300))
    }

    @Test fun launcherWordingIsShared() {
        assertEquals("REMOVE GAME DATA?", DeleteConfirm.REMOVE_QUESTION)
        assertEquals("SAVES ARE KEPT", DeleteConfirm.REMOVE_NOTE)
    }

    @Test fun wordingIsShared() {
        assertEquals("DELETE THIS PAGE?", DeleteConfirm.QUESTION)
        assertEquals("YES", DeleteConfirm.YES); assertEquals("NO", DeleteConfirm.NO); assertEquals("UNDO", DeleteConfirm.UNDO)
        assertEquals("PAGE DELETED", DeleteConfirm.DELETED); assertEquals("PAGE RESTORED", DeleteConfirm.RESTORED)
    }
}
