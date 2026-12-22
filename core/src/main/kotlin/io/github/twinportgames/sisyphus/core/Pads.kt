package io.github.twinportgames.sisyphus.core

import android.view.InputDevice

/** Reads the connected gamepads for [ButtonLayout.detect]. */
object Pads {
    fun detect(): ButtonLayout = try {
        val pads = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }
            .filter { !it.isVirtual && it.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD }
            .map { ButtonLayout.Companion.Pad(it.vendorId, it.productId, it.name ?: "") }
        ButtonLayout.detect(pads)
    } catch (e: Exception) { ButtonLayout.XBOX }
}
