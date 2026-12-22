package io.github.twinportgames.sisyphus

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherUpdatesTest {
    @Test fun notesLoseMarkdownHeadingsAndImages() {
        val notes = "## What's new\n\n- **Heavier** boulder\n- New `icon`\n![shot](x.png)\n"
        assertEquals("Heavier boulder\nNew icon", LauncherUpdates.shortNotes(notes))
    }

    @Test fun longNotesAreCut() {
        val notes = (1..9).joinToString("\n") { "- line $it" }
        val short = LauncherUpdates.shortNotes(notes, maxLines = 3)
        assertEquals("line 1\nline 2\nline 3\n...", short)
    }
}
