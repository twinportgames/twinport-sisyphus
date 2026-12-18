package io.github.twinportgames.sisyphus

import android.content.Context
import org.json.JSONObject

/** A hand-picked game listed in `assets/shelf.json`. Only a pointer: the script is never bundled. */
data class ShelfEntry(val id: String, val title: String, val author: String, val sourcePage: String)

object Shelf {
    fun parse(json: String): List<ShelfEntry> {
        val arr = JSONObject(json).getJSONArray("shelf")
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ShelfEntry(o.getString("id"), o.getString("title"), o.getString("author"), o.getString("sourcePage"))
        }
    }

    fun load(context: Context): List<ShelfEntry> =
        parse(context.assets.open("shelf.json").bufferedReader().use { it.readText() })
}
