package io.github.twinportgames.sisyphus

import io.github.twinportgames.updater.CheckResult
import io.github.twinportgames.updater.TwinportUpdater
import io.github.twinportgames.updater.UpdateChoices
import io.github.twinportgames.updater.UpdateOffer
import io.github.twinportgames.updater.UpdateUi

/**
 * The start screen's side of the shared updater (ADR 0021). There is no pop-up: an offer becomes an "Update" section at
 * the top of the start screen, drawn with the same grid parts as everything else, and progress and errors use the
 * status band. Checks run only from the start screen, never during a game.
 */
class LauncherUpdates(
    private val updater: TwinportUpdater,
    /** Shows a line in the status band. */
    private val say: (String) -> Unit,
    /** Re-draws the start screen, keeping the focus. */
    private val redraw: () -> Unit,
) : UpdateUi {
    /** The offer on screen, with the user's three choices, or null. */
    var offer: Pair<UpdateOffer, UpdateChoices>? = null
        private set

    /** Set while Android's "install unknown apps" is off for Sisyphus: opens that setting for the user. */
    var allowInstalls: (() -> Unit)? = null
        private set

    val autoCheckDetail: String
        get() = updater.managedByText ?: "Looks for a new Sisyphus release on GitHub on the first start of each day."

    /** The update manager (e.g. Obtainium) that installed Sisyphus, or null. It updates the app, so the manual check is hidden. */
    val manager: String? get() = updater.managerLabel

    var autoCheck: Boolean
        get() = updater.prefs.autoCheck
        set(v) { updater.prefs.autoCheck = v }

    var includeTestBuilds: Boolean
        get() = updater.prefs.includeTestBuilds
        set(v) { updater.prefs.includeTestBuilds = v }

    fun checkIfDue() = updater.checkIfDue(this)

    fun checkNow() { say("CHECKING FOR UPDATES ..."); updater.checkNow(this) }

    /** The user's choice from the Update section. */
    fun choose(pick: (UpdateChoices) -> Unit) {
        val c = offer?.second ?: return
        offer = null
        redraw()
        pick(c)
    }

    fun openInstallSetting() {
        val open = allowInstalls ?: return
        allowInstalls = null
        redraw()
        open()
    }

    override fun showAvailable(offer: UpdateOffer, choices: UpdateChoices) {
        this.offer = offer to choices
        redraw()
        say("SISYPHUS ${offer.release.tag} IS OUT: UPDATE, LATER OR SKIP AT THE TOP OF THIS SCREEN.")
    }

    override fun showUpToDate() = say("SISYPHUS IS UP TO DATE.")

    override fun showCheckProblem(result: CheckResult) = say(
        when (result) {
            is CheckResult.Unsupported -> "${result.offer.release.tag} NEEDS A NEWER ANDROID OR APP: GET IT FROM THE RELEASE PAGE."
            is CheckResult.Failed -> "COULD NOT CHECK FOR UPDATES. CHECK THE CONNECTION AND TRY AGAIN."
            else -> "NO UPDATE CHECK RAN."
        }
    )

    override fun showProgress(done: Long, total: Long) =
        say(if (total > 0) "DOWNLOADING THE UPDATE: ${done * 100 / total}%" else "DOWNLOADING THE UPDATE: ${done / 1024} KB")

    override fun showError(message: String) = say("UPDATE FAILED, NOTHING WAS INSTALLED: ${message.uppercase()}")

    override fun showNeedsInstallPermission(openSettings: () -> Unit) {
        allowInstalls = openSettings
        redraw()
        say("ANDROID NEEDS YOUR OK TO INSTALL UPDATES: SEE THE TOP OF THIS SCREEN.")
    }

    override fun showInstalling() = say("UPDATE VERIFIED. ANDROID WILL ASK TO INSTALL IT.")

    companion object {
        /** Release notes trimmed to a few lines for the start screen; the full notes are on the release page. */
        fun shortNotes(notes: String, maxLines: Int = 6): String {
            val lines = notes.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("![") }
                .map { it.removePrefix("- ").removePrefix("* ").replace("**", "").replace("`", "") }
            val shown = lines.take(maxLines)
            return (shown + if (lines.size > maxLines) listOf("...") else emptyList()).joinToString("\n")
        }
    }
}
