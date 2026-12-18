package io.github.twinportgames.sisyphus.core

import android.app.Presentation
import android.content.Context
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent

/** The companion screen window. Forwards key events so a controller still works with focus here. */
class CompanionPresentation(context: Context, display: Display, private val onKey: (KeyEvent) -> Boolean, private val onTouch: () -> Unit = {}) : Presentation(context, display) {
    override fun dispatchKeyEvent(event: KeyEvent): Boolean = onKey(event) || super.dispatchKeyEvent(event)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean { onTouch(); return super.dispatchTouchEvent(ev) }
}
