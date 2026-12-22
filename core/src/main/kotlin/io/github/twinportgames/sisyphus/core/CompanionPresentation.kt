package io.github.twinportgames.sisyphus.core

import android.app.Presentation
import android.content.Context
import android.view.Display
import android.view.KeyEvent
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager

/** The companion screen window. Forwards key events so a controller still works with focus here. */
class CompanionPresentation(context: Context, display: Display, private val onKey: (KeyEvent) -> Boolean, private val onTouch: () -> Unit = {}) : Presentation(context, display) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(NO_FOCUS)
        Immersive.apply(window)
    }

    /**
     * The companion window never takes key focus (the game activity keeps it, so held buttons get their
     * key-up). It may be focusable only while a text note is typed, so the soft keyboard can attach.
     */
    fun setTyping(typing: Boolean) {
        if (typing) window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) else window?.addFlags(NO_FOCUS)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean = onKey(event) || super.dispatchKeyEvent(event)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean { onTouch(); return super.dispatchTouchEvent(ev) }

    private companion object {
        const val NO_FOCUS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    }
}
