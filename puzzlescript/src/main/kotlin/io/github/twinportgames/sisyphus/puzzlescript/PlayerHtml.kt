package io.github.twinportgames.sisyphus.puzzlescript

/**
 * Fills the vendored standalone player template, mirroring `buildStandalone.js` of the official
 * engine. All replacements are literal (game text contains `$`).
 */
object PlayerHtml {
    private val COLOR = Regex("^(#[0-9a-fA-F]{3,8}|[a-zA-Z]{3,20})$")

    fun build(template: String, game: CachedGame): String {
        val script = game.script
        val bg = ScriptHeader.field(script, "background_color")?.takeIf { COLOR.matches(it) } ?: "black"
        val fg = ScriptHeader.field(script, "text_color")?.takeIf { COLOR.matches(it) } ?: "lightblue"
        val homepage = ScriptHeader.field(script, "homepage")
            ?.let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: game.sourceUrl
        val homepageText = homepage.removePrefix("https://").removePrefix("http://")
        return template
            .replace("___BGCOLOR___", bg)
            .replace("___TEXTCOLOR___", fg)
            .replace("__GAMETITLE__", escapeHtml(game.title))
            .replace("href=\"__HOMEPAGE__\"", "href=\"${escapeHtml(homepage)}\"")
            .replace("__HOMEPAGE_STRIPPED_PROTOCOL__", escapeHtml(homepageText))
            .replace("__HACK_LINK__", "")
            .replace("\"__GAMEDAT__\"", jsString(script))
    }

    /** A JavaScript string literal safe to embed inside a `<script>` element. */
    fun jsString(s: String): String {
        val sb = StringBuilder("\"")
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003c")
                ' ' -> sb.append("\\u2028")
                ' ' -> sb.append("\\u2029")
                else -> if (c < ' ') sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
            }
        }
        return sb.append('"').toString()
    }

    fun escapeHtml(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#039;")
}
