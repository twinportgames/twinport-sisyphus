package io.github.twinportgames.sisyphus

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.twinportgames.sisyphus.puzzlescript.PlayerHtml
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Reads and writes the PuzzleScript player's saved progress, which the engine keeps in localStorage of the origin
 * https://www.puzzlescript.net (all games share it). A hidden WebView on the same origin sees the same storage.
 * Call from the main thread; callbacks run on it too.
 */
@SuppressLint("SetJavaScriptEnabled")
class ProgressStore(private val context: Context) {
    private var web: WebView? = null
    private val waiting = ArrayList<(WebView) -> Unit>()

    private fun withWeb(action: (WebView) -> Unit) {
        web?.let { action(it); return }
        waiting.add(action)
        if (waiting.size > 1) return
        val v = WebView(context)
        v.settings.javaScriptEnabled = true
        v.settings.domStorageEnabled = true
        v.settings.blockNetworkLoads = true
        v.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                if (web != null) return
                web = view
                val todo = ArrayList(waiting); waiting.clear()
                todo.forEach { it(view) }
            }
        }
        v.loadDataWithBaseURL(BASE, "<html><body></body></html>", "text/html", "utf-8", null)
    }

    /** All localStorage entries as a JSON object string. */
    fun dump(callback: (String) -> Unit) = withWeb { w ->
        w.evaluateJavascript("(function(){var o={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);o[k]=localStorage.getItem(k);}return JSON.stringify(o);})()") { r ->
            callback(try { JSONTokener(r).nextValue() as? String ?: "{}" } catch (e: Exception) { "{}" })
        }
    }

    /** Sets every entry of [json] (existing keys are overwritten, others are kept). */
    fun restore(json: String, callback: (Int) -> Unit) = withWeb { w ->
        val n = JSONObject(json).length()
        w.evaluateJavascript("(function(){var o=JSON.parse(${PlayerHtml.jsString(json)});for(var k in o){localStorage.setItem(k,o[k]);}return 1;})()") { callback(n) }
    }

    fun close() { web?.destroy(); web = null }

    companion object {
        const val BASE = "https://www.puzzlescript.net/storage.html"
    }
}
