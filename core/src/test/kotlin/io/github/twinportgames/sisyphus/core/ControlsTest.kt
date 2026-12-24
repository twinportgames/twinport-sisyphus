package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchControlsPolicyTest {
    @Test fun autoHidesAfterGamepadAndShowsAfterTouch() {
        val p = TouchControlsPolicy(TouchControlsMode.AUTO)
        assertTrue(p.buttonsVisible)
        p.onGamepadInput()
        assertFalse(p.buttonsVisible)
        p.onGamepadInput()
        assertFalse(p.buttonsVisible)
        p.onTouch()
        assertTrue(p.buttonsVisible)
    }

    @Test fun onAndOffIgnoreInput() {
        val p = TouchControlsPolicy(TouchControlsMode.ON)
        p.onGamepadInput()
        assertTrue(p.buttonsVisible)
        p.mode = TouchControlsMode.OFF
        p.onTouch()
        assertFalse(p.buttonsVisible)
    }

    @Test fun switchingBackToAutoKeepsLastInput() {
        val p = TouchControlsPolicy(TouchControlsMode.OFF)
        p.onGamepadInput()
        p.mode = TouchControlsMode.AUTO
        assertFalse(p.buttonsVisible)
    }

    @Test fun modeCyclesAndParses() {
        assertEquals(TouchControlsMode.ON, TouchControlsMode.AUTO.next())
        assertEquals(TouchControlsMode.OFF, TouchControlsMode.ON.next())
        assertEquals(TouchControlsMode.AUTO, TouchControlsMode.OFF.next())
        assertEquals(TouchControlsMode.AUTO, TouchControlsMode.parse(null))
        assertEquals(TouchControlsMode.AUTO, TouchControlsMode.parse("junk"))
        assertEquals(TouchControlsMode.OFF, TouchControlsMode.parse("OFF"))
    }
}

class PauseMenuModelTest {
    @Test fun movesWrapAndOrderIsFixed() {
        val m = PauseMenuModel()
        assertEquals(listOf(PauseItem.RESUME, PauseItem.RESTART, PauseItem.TOUCH_CONTROLS, PauseItem.FPS_COUNTER, PauseItem.BACK_TO_SHELF), m.items)
        assertEquals(PauseItem.RESUME, m.current)
        m.move(-1)
        assertEquals(PauseItem.BACK_TO_SHELF, m.current)
        m.move(1)
        assertEquals(PauseItem.RESUME, m.current)
        m.move(2)
        assertEquals(PauseItem.TOUCH_CONTROLS, m.current)
        m.reset()
        assertEquals(PauseItem.RESUME, m.current)
    }
}
