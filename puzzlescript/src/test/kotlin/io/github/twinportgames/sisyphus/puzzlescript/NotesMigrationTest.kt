package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Notebooks move out of the game folders on first start, verified, so deleting a game keeps them (user, 24 Dec). */
class NotesMigrationTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun setup(): Pair<File, GameCache> {
        val files = tmp.newFolder("files")
        val cache = GameCache(File(files, "puzzlescript").also { it.mkdirs() })
        cache.save("abc123", "title T\n", null, "u")
        File(cache.dir("abc123"), "notes").apply { mkdirs(); File(this, "notebook.json").writeText("""{"version":1}""") }
        File(cache.dir("abc123"), "notes/p1.ink.png").writeBytes(byteArrayOf(1, 2, 3, 4))
        return files to cache
    }

    @Test fun oldNotesAreUsedUntilMovedThenTheNewPlace() {
        val (files, cache) = setup()
        assertEquals(File(cache.dir("abc123"), "notes"), cache.notesDir("abc123"))
        val r = cache.migrateNotes()
        assertEquals(listOf("abc123"), r.moved); assertTrue(r.failed.isEmpty())
        val new = File(files, "notes/abc123")
        assertEquals(new, cache.notesDir("abc123"))
        assertEquals("""{"version":1}""", File(new, "notebook.json").readText())
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), File(new, "p1.ink.png").readBytes())
        assertFalse(File(cache.dir("abc123"), "notes").exists())
        assertTrue(File(files, "notes-backup/abc123/notebook.json").isFile) // kept until the next start
    }

    @Test fun deletingAGameKeepsItsNotes() {
        val (files, cache) = setup()
        cache.migrateNotes()
        assertTrue(cache.delete("abc123"))
        assertTrue(File(files, "notes/abc123/notebook.json").isFile)
        cache.save("abc123", "title T\n", null, "u")
        assertEquals(File(files, "notes/abc123"), cache.notesDir("abc123")) // downloaded again: same notebook
    }

    @Test fun theBackupGoesAtTheNextStartAndRunningAgainIsHarmless() {
        val (files, cache) = setup()
        cache.migrateNotes()
        val again = cache.migrateNotes()
        assertTrue(again.moved.isEmpty()); assertTrue(again.failed.isEmpty())
        assertFalse(File(files, "notes-backup").exists())
        assertTrue(File(files, "notes/abc123/p1.ink.png").isFile)
    }

    @Test fun differingNotesAlreadyAtTheNewPlaceAreNeverOverwritten() {
        val (files, cache) = setup()
        File(files, "notes/abc123").apply { mkdirs(); File(this, "notebook.json").writeText("newer") }
        val r = cache.migrateNotes()
        assertEquals(listOf("abc123"), r.failed)
        assertEquals("newer", File(files, "notes/abc123/notebook.json").readText())
        assertTrue(File(cache.dir("abc123"), "notes/notebook.json").isFile) // the old copy stays too
    }
}
