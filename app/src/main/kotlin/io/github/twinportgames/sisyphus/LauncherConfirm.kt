package io.github.twinportgames.sisyphus

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import io.github.twinportgames.notebook.DeleteConfirm
import io.github.twinportgames.sisyphus.core.PixelFont

/**
 * A yes/no question over the launcher before something is deleted for good (user, 23 Dec: deletes need a confirm "to avoid
 * accidents"). The same rule as the notebook's DELETE THIS PAGE? ([DeleteConfirm], shared): NO is focused and is the
 * default, YES sits away from it on the left, B or a tap outside is NO, and for 0.3 s after the box opens nothing counts,
 * so a double press on the ✕ neither deletes nor closes it. Controller first (ADR 0014): the screen behind takes no focus
 * while the box is up.
 */
class LauncherConfirm(private val activity: Activity) {
    private val rule = DeleteConfirm()
    private var layer: FrameLayout? = null
    private var behind: ViewGroup? = null
    private var onYes: (() -> Unit)? = null
    private var returnTo: View? = null

    val isOpen get() = layer != null

    fun show(question: String, detail: String, behind: ViewGroup, returnTo: View?, onYes: () -> Unit) {
        close()
        this.returnTo = returnTo
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = Math.round(v * density)
        val cell = dp(Grid.CELL)
        this.onYes = onYes
        // The screen behind (a ScrollView) would take focus itself once its children are blocked, so it stops being focusable too.
        this.behind = behind.also { it.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS; it.isFocusable = false; it.clearFocus() }

        fun text(s: String, unit: Int, color: Int, caps: Boolean) = TextView(activity).apply {
            PixelFont.style(this, unit, if (caps) 2 else 0); setTextColor(color); text = s; setLineSpacing(0f, 1.25f)
        }
        val yes = GridButton(activity, { DeleteConfirm.YES }, GridButton.Kind.ACTION) { answer(DeleteConfirm.Tap.YES) }
        val no = GridButton(activity, { DeleteConfirm.NO }, GridButton.Kind.ACTION) { answer(DeleteConfirm.Tap.NO) }
        for (b in listOf(yes, no)) { b.isFocusableInTouchMode = false; b.ruleLeft = true }
        // NO is the default: drawn filled, and where focus lands on the first pad press (touch mode keeps no focus).
        no.current = true; no.isFocusedByDefault = true
        yes.nextFocusRightId = View.generateViewId().also { no.id = it }
        no.nextFocusLeftId = View.generateViewId().also { yes.id = it }

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; isClickable = true
            setPadding(cell, cell, cell, cell)
            background = GradientDrawable().apply { setColor(Grid.WHITE); setStroke(dp(2), Grid.INK) }
            addView(text(question, Grid.labelUnit(activity), Grid.INK, true), LinearLayout.LayoutParams(-1, -2))
            addView(text(detail, Grid.bodyUnit(activity), Grid.INK_SOFT, false), LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell / 2 })
            addView(LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                // YES on the far left, NO on the right where the ✕ was.
                addView(yes, LinearLayout.LayoutParams(0, cell * 2, 1f))
                addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
                addView(no, LinearLayout.LayoutParams(0, cell * 2, 1f))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
        }
        val l = object : FrameLayout(activity) {
            override fun onTouchEvent(e: MotionEvent): Boolean {
                if (e.actionMasked == MotionEvent.ACTION_UP) answer(DeleteConfirm.Tap.OUTSIDE, e.eventTime)
                return true
            }
        }.apply {
            setBackgroundColor((Grid.GROUND and 0x00FFFFFF) or (0xE0 shl 24))
            addView(box, FrameLayout.LayoutParams(minOf(dp(640), activity.resources.displayMetrics.widthPixels - 2 * cell), -2, Gravity.CENTER))
        }
        activity.findViewById<FrameLayout>(android.R.id.content).addView(l, FrameLayout.LayoutParams(-1, -1))
        layer = l
        rule.open(SystemClock.uptimeMillis())
        no.requestFocus()
    }

    /** B (or Back) while the box is up: NO. */
    fun back(at: Long) = answer(DeleteConfirm.Tap.NO, at)

    private fun answer(t: DeleteConfirm.Tap, at: Long = SystemClock.uptimeMillis()) {
        when (rule.tap(t, at)) {
            DeleteConfirm.Answer.NONE -> {}
            DeleteConfirm.Answer.CANCEL -> { val r = returnTo; close(); r?.requestFocus() }
            DeleteConfirm.Answer.DELETE -> { val go = onYes; close(); go?.invoke() }
        }
    }

    fun close() {
        rule.dismiss()
        layer?.let { (it.parent as? ViewGroup)?.removeView(it) }
        layer = null; onYes = null; returnTo = null
        behind?.let { it.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS; it.isFocusable = true }
        behind = null
    }
}
