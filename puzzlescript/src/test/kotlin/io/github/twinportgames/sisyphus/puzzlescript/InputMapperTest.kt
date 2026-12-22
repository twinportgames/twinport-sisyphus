package io.github.twinportgames.sisyphus.puzzlescript

import android.view.InputDevice
import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.ButtonLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputMapperTest {
    @Test fun gamepadButtonsMapDirectly() {
        assertEquals(PsKey.ACTION, InputMapper.map(KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals(PsKey.RESTART, InputMapper.map(KeyEvent.KEYCODE_BUTTON_Y))
        assertEquals(PsKey.LEFT, InputMapper.map(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(PsKey.UP, InputMapper.map(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(PsKey.RIGHT, InputMapper.map(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(PsKey.DOWN, InputMapper.map(KeyEvent.KEYCODE_DPAD_DOWN))
    }

    @Test fun keyboard() {
        assertEquals(PsKey.ACTION, InputMapper.map(KeyEvent.KEYCODE_X))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_Z))
        assertEquals(PsKey.RESTART, InputMapper.map(KeyEvent.KEYCODE_R))
    }

    @Test fun startAndSelectAreMenuKeysNotGameKeys() {
        for (k in listOf(KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT)) {
            assertTrue(InputMapper.isMenuKey(k))
            assertNull(InputMapper.map(k))
        }
        assertFalse(InputMapper.isMenuKey(KeyEvent.KEYCODE_BUTTON_A))
    }

    @Test fun unmappedKeys() {
        assertNull(InputMapper.map(KeyEvent.KEYCODE_VOLUME_UP))
        assertNull(InputMapper.map(KeyEvent.KEYCODE_BUTTON_X))
        assertNull(InputMapper.map(KeyEvent.KEYCODE_BUTTON_L1))
    }

    @Test fun controlsReferenceMatchesTheMapping() {
        assertEquals(
            listOf(
                "MOVE      D-PAD / STICK / ARROWS",
                "ACTION    A  /  X",
                "UNDO      B  /  Z",
                "RESTART   Y  /  R",
                "MENU      START / SELECT / BACK",
            ),
            InputMapper.controlsReference(ButtonLayout.XBOX),
        )
        assertEquals(InputMapper.controlsReference(ButtonLayout.XBOX), InputMapper.controlsReference(ButtonLayout.AUTO))
    }

    @Test fun nintendoLayoutRelabelsButtonsThatStayPut() {
        assertEquals(
            listOf(
                "MOVE      D-PAD / STICK / ARROWS",
                "ACTION    B  /  X",
                "UNDO      A  /  Z",
                "RESTART   X  /  R",
                "MENU      START / SELECT / BACK",
            ),
            InputMapper.controlsReference(ButtonLayout.NINTENDO),
        )
        // The mapping itself does not depend on the layout.
        assertEquals(PsKey.ACTION, InputMapper.map(KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_BUTTON_B))
    }

    @Test fun physicalGamepadIgnoresVirtualDevice() {
        val pad = InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_DPAD
        assertTrue(InputMapper.isPhysicalGamepad(pad, 10))
        assertTrue(InputMapper.isPhysicalGamepad(InputDevice.SOURCE_JOYSTICK, 10))
        assertFalse(InputMapper.isPhysicalGamepad(pad, -1))
        assertFalse(InputMapper.isPhysicalGamepad(InputDevice.SOURCE_KEYBOARD, 3))
        assertFalse(InputMapper.isPhysicalGamepad(InputDevice.SOURCE_TOUCHSCREEN, 4))
    }

    @Test fun axisDirectionDeadzoneAndDominantAxis() {
        assertNull(AxisDirection.resolve(0f, 0f, 0.3f, -0.4f))
        assertEquals(PsKey.RIGHT, AxisDirection.resolve(0f, 0f, 0.9f, 0.4f))
        assertEquals(PsKey.UP, AxisDirection.resolve(0f, 0f, 0.2f, -0.8f))
        assertEquals(PsKey.LEFT, AxisDirection.resolve(-1f, 0f, 0f, 0f))
        assertEquals(PsKey.DOWN, AxisDirection.resolve(0f, 1f, -0.9f, 0f)) // hat beats stick
    }

    @Test fun repeaterFiresThenDelaysThenRepeats() {
        val r = DirectionRepeater(initialDelayMs = 300, repeatMs = 100)
        assertEquals(PsKey.RIGHT, r.update(PsKey.RIGHT, 0))
        assertNull(r.update(PsKey.RIGHT, 100))
        assertNull(r.update(PsKey.RIGHT, 299))
        assertEquals(PsKey.RIGHT, r.update(PsKey.RIGHT, 300))
        assertNull(r.update(PsKey.RIGHT, 350))
        assertEquals(PsKey.RIGHT, r.update(PsKey.RIGHT, 400))
        assertNull(r.update(null, 410))
        assertFalse(r.isHeld)
        assertEquals(PsKey.UP, r.update(PsKey.UP, 420)) // a new direction fires at once
    }
}
