package io.github.twinportgames.sisyphus

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SaveArchiveTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun note(root: File, id: String, name: String, body: String) {
        File(root, "$id/notes/$name").also { it.parentFile.mkdirs() }.writeText(body)
        File(root, "$id/script.txt").writeText("title never exported\n")
    }

    @Test fun roundTripKeepsNotesProgressAndGameList() {
        val a = File(tmp.root, "a"); note(a, "abc123", "notebook.json", "{}"); note(a, "abc123", "p1.snap.png", "png")
        val zip = ByteArrayOutputStream()
        assertEquals(2, SaveArchive.export(a, listOf(GameRef("abc123", "T", "A")), """{"k":"v"}""", zip))
        val names = java.util.zip.ZipInputStream(ByteArrayInputStream(zip.toByteArray())).let { z -> generateSequence { z.nextEntry }.map { it.name }.toList() }
        assertFalse(names.any { it.endsWith("script.txt") })

        val b = File(tmp.root, "b"); File(b, "abc123/notes").mkdirs(); File(b, "abc123/notes/old.txt").writeText("old")
        val r = SaveArchive.import(ByteArrayInputStream(zip.toByteArray()), b)
        assertEquals(2, r.notebookFiles)
        assertEquals("abc123", r.games.single().id)
        assertEquals("""{"k":"v"}""", r.progressJson)
        assertEquals("{}", File(b, "abc123/notes/notebook.json").readText())
        assertFalse(File(b, "abc123/notes/old.txt").exists())
        assertFalse(File(tmp.root, "b.incoming").exists())
    }

    @Test fun rejectsForeignZipAndUnsafePaths() {
        val plain = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> z.putNextEntry(ZipEntry("x.txt")); z.write(1); z.closeEntry() } }
        val root = File(tmp.root, "r")
        assertThrows(SaveArchive.BadArchiveException::class.java) { SaveArchive.import(ByteArrayInputStream(plain.toByteArray()), root) }
        val evil = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z ->
            z.putNextEntry(ZipEntry(SaveArchive.MARKER)); z.closeEntry()
            z.putNextEntry(ZipEntry("notes/../../escape.txt")); z.write(1); z.closeEntry() } }
        assertThrows(SaveArchive.BadArchiveException::class.java) { SaveArchive.import(ByteArrayInputStream(evil.toByteArray()), root) }
        assertFalse(File(tmp.root, "escape.txt").exists())
    }
}
