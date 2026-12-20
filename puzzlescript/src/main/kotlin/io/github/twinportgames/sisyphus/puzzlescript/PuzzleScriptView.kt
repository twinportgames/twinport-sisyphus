package io.github.twinportgames.sisyphus.puzzlescript

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.twinportgames.sisyphus.core.CompanionState

/** Runs the vendored official PuzzleScript player in a WebView, fully offline. */
@SuppressLint("SetJavaScriptEnabled", "ViewConstructor")
class PuzzleScriptView(context: Context) : WebView(context) {
    private var baseUrl = ""
    var onPageLoaded: (() -> Unit)? = null

    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true // the engine saves level progress in localStorage
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.blockNetworkLoads = true
        settings.mediaPlaybackRequiresUserGesture = false
        setBackgroundColor(0xFF000000.toInt())
        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                Log.d("PuzzleScriptView", "console ${m.messageLevel()}: ${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                return true
            }
        }
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                onPageLoaded?.invoke()
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // The player's footer links back to the author's page: open it in the browser.
                val u = request.url
                if (u.scheme == "http" || u.scheme == "https") {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                }
                return true
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                // Everything is inline. Refuse any sub-resource fetch.
                val u = request.url.toString()
                return if (request.isForMainFrame || u == baseUrl) null else WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), "".byteInputStream())
            }
        }
    }

    fun loadGame(game: CachedGame) {
        val template = context.assets.open("puzzlescript/player_template.html").bufferedReader().use { it.readText() }
        // A stable per-game URL: the engine keys saved progress on document.URL.
        baseUrl = CachedGameUrl.base(game.id)
        loadDataWithBaseURL(baseUrl, PlayerHtml.build(template, game), "text/html", "utf-8", null)
    }

    /** Press and release one PuzzleScript key. */
    fun tapKey(psKey: Int) {
        key(psKey, true)
        key(psKey, false)
    }

    fun key(psKey: Int, down: Boolean) {
        val handler = if (down) "onKeyDown" else "onKeyUp"
        evaluateJavascript(
            "(function(){if(typeof canvas==='undefined'||!canvas)return;lastDownTarget=canvas;" +
                "$handler({keyCode:$psKey,preventDefault:function(){}});})()", null,
        )
    }

    /**
     * The game's own pixels: the engine's canvas as a PNG, so the shot has no drawer, menu or
     * system bars in it. Calls [callback] on the main thread, null on failure.
     */
    fun captureCanvas(callback: (android.graphics.Bitmap?) -> Unit) {
        evaluateJavascript("(function(){try{return (typeof canvas!=='undefined'&&canvas)?canvas.toDataURL('image/png'):null;}catch(e){return null;}})()") { r ->
            val bmp = try {
                val b64 = r?.trim('"')?.substringAfter("base64,", "").orEmpty()
                if (b64.isEmpty()) null else android.util.Base64.decode(b64, android.util.Base64.DEFAULT).let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
            } catch (e: Exception) { null }
            callback(bmp)
        }
    }

    /** [countFrames] installs the frame counter for the optional FPS display; without it no extra loop runs. */
    fun pollState(countFrames: Boolean = false, callback: (CompanionState?) -> Unit) {
        evaluateJavascript(if (countFrames) "window.__twfOn=true;$POLL_JS" else POLL_JS) { callback(EngineState.parse(it)) }
    }

    companion object {
        /**
         * Reads only what the game itself shows: reached level number, palette, pixel size. Also the page's frame rate,
         * counted by a requestAnimationFrame loop installed on the first poll that asks for it (the optional FPS counter).
         * This is the page's drawing rate, the rate the player is refreshed at.
         */
        const val POLL_JS = "(function(){try{if(window.__twfOn&&!window.__twf){window.__twf={n:0,t:performance.now(),f:0};" +
            "(function l(){window.__twf.n++;requestAnimationFrame(l);})();}" +
            "var F=window.__twf||{f:0},now=performance.now();if(window.__twf)if(now-F.t>=1000){F.f=Math.round(F.n*1000/(now-F.t));F.n=0;F.t=now;}" +
            "if(typeof state==='undefined'||!state||typeof curlevel==='undefined'||!state.levels)return null;" +
            "var lv=0;for(var i=0;i<=curlevel&&i<state.levels.length;i++){if(state.levels[i].message===undefined)lv++;}" +
            "var ss=state.sprite_size||5;var cw=(typeof cellwidth==='number'&&cellwidth>0)?cellwidth:ss*4;" +
            "return {inLevel:!textMode&&!titleScreen," +
            "level:lv,bg:state.bgcolor,fg:state.fgcolor,scale:Math.round(cw/ss),fps:F.f};}catch(e){return null;}})()"
    }
}

internal object CachedGameUrl {
    fun base(id: String): String = Uri.Builder().scheme("https").authority("www.puzzlescript.net")
        .path("/play.html").appendQueryParameter("p", id).build().toString()
}
