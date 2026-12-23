package io.github.twinportgames.sisyphus.core

/**
 * The rule behind the notebook's delete confirm (user, 23 Dec: every notepad gets Void Stranger's confirm, VD1 / R4).
 * NO is the default and a tap outside the box is NO, so a double tap on DELETE PAGE cancels. YES counts only once
 * [deadMs] have passed since the box opened, so a quick second tap that drifts onto YES does nothing. Times are the
 * touch events' own (uptime milliseconds). Android-free, so it runs in JUnit; swap it for the shared Twinport rule when
 * that lands.
 */
class DeleteConfirm(val deadMs: Long = 300) {
    enum class Tap { YES, NO, OUTSIDE }
    enum class Answer { NONE, DELETE, CANCEL }

    var isOpen = false
        private set
    private var openedAt = 0L

    fun open(at: Long) { isOpen = true; openedAt = at }

    /** A tap on the confirm at [at]. NO and outside close it; YES closes it only after the dead time. */
    fun tap(t: Tap, at: Long): Answer {
        if (!isOpen) return Answer.NONE
        return when (t) {
            Tap.YES -> if (at - openedAt < deadMs) Answer.NONE else { isOpen = false; Answer.DELETE }
            Tap.NO, Tap.OUTSIDE -> { isOpen = false; Answer.CANCEL }
        }
    }

    /** Closed without an answer (the notebook closed, the page changed): nothing is deleted. */
    fun dismiss() { isOpen = false }
}
