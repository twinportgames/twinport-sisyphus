package io.github.twinportgames.sisyphus

import io.github.twinportgames.sisyphus.puzzlescript.GistId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class ShelfTest {
    @Test fun shippedShelfParsesAndHasOnlyIds() {
        val json = File("src/main/assets/shelf.json").readText()
        val shelf = Shelf.parse(json)
        assertEquals(25, shelf.size)
        assertEquals("Heroes of Sokoban", shelf[0].title)
        assertEquals("219a7db6511dad557b84", shelf.first { it.title == "Mirror Isles" }.id)
        shelf.forEach { assertNotNull(GistId.parse(it.id)) }
        assertEquals(true, json.length < 15000) // pointers only, never script text
    }
}
