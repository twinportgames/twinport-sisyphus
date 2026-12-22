package io.github.twinportgames.sisyphus.core

import android.view.InputDevice
import android.view.KeyEvent
import java.util.concurrent.ConcurrentHashMap

/**
 * Finds the pad behind each key for [ButtonLayout]. Pads are cached by device id; the Retroid's Controller-style tile
 * re-creates its pad under a new id, which simply gets a new entry. [refresh] runs on every screen's resume.
 */
object Pads {
    private val byId = ConcurrentHashMap<Int, ButtonLayout.Companion.Pad>()

    private fun padOf(d: InputDevice) = ButtonLayout.Companion.Pad(d.vendorId, d.productId, d.name ?: "")

    private fun isGamepad(d: InputDevice) = !d.isVirtual && d.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD

    /** Forgets cached pads and picks the primary one from those connected now. */
    fun refresh() {
        byId.clear()
        ButtonLayout.primary = try {
            ButtonLayout.primaryOf(InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }.filter(::isGamepad).map(::padOf))
        } catch (e: Exception) { null }
    }

    /**
     * The pad that sent [e]. Keys from a keyboard or from no real device (`adb shell input`) count as coming from the
     * primary pad, so injected test keys behave as the handheld's own buttons do.
     */
    fun of(e: KeyEvent): ButtonLayout.Companion.Pad? {
        val id = e.deviceId
        byId[id]?.let { return it }
        val d = try { InputDevice.getDevice(id) } catch (x: Exception) { null }
        if (d == null || !isGamepad(d)) return ButtonLayout.primary
        return padOf(d).also { byId[id] = it }
    }

    fun isAccept(e: KeyEvent) = ButtonLayout.isAccept(e.keyCode, of(e))

    fun isBack(e: KeyEvent) = ButtonLayout.isBack(e.keyCode, of(e))
}
