package io.github.twinportgames.sisyphus.puzzlescript

import java.net.URI

/** Parses the ways a user can name a PuzzleScript game into a bare gist ID. */
object GistId {
    private val ID = Regex("^[0-9a-f]{5,40}$")

    /** Returns the lowercase gist ID, or null if [input] names none. */
    fun parse(input: String): String? {
        val s = input.trim()
        if (s.isEmpty()) return null
        val bare = s.lowercase()
        if (ID.matches(bare)) return bare

        val withScheme = if (s.contains("://")) s else "https://$s"
        val uri = try { URI(withScheme) } catch (e: Exception) { return null }
        val host = uri.host?.lowercase() ?: return null

        when {
            host.endsWith("puzzlescript.net") || host.endsWith("puzzlescript.com") -> {
                val q = queryParams(uri.rawQuery)
                return (q["p"] ?: q["hack"])?.lowercase()?.takeIf { ID.matches(it) }
            }
            host == "gist.github.com" || host == "gist.githubusercontent.com" -> {
                val segs = uri.path.split('/').filter { it.isNotEmpty() }
                return segs.firstOrNull { ID.matches(it.lowercase()) && it.length >= 6 }?.lowercase()
                    ?: segs.firstOrNull { ID.matches(it.lowercase()) }?.lowercase()
            }
            host == "api.github.com" -> {
                val segs = uri.path.split('/').filter { it.isNotEmpty() }
                if (segs.size >= 2 && segs[0] == "gists") return segs[1].lowercase().takeIf { ID.matches(it) }
            }
        }
        return null
    }

    fun isValid(id: String): Boolean = ID.matches(id)

    private fun queryParams(raw: String?): Map<String, String> =
        raw.orEmpty().split('&').mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
        }.toMap()
}
