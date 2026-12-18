package io.github.twinportgames.sisyphus.puzzlescript

import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.FaceLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputMapperTest {
    @Test fun xboxLayout() {
        assertEquals(PsKey.ACTION, InputMapper.map(KeyEvent.KEYCODE_BUTTON_A, FaceLayout.XBOX))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_BUTTON_B, FaceLayout.XBOX))
    }

    @Test fun nintendoLayoutSwapsConfirmAndCancel() {
        assertEquals(PsKey.ACTION, InputMapper.map(KeyEvent.KEYCODE_BUTTON_B, FaceLayout.NINTENDO))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_BUTTON_A, FaceLayout.NINTENDO))
    }

    @Test fun dpadKeyboardAndUnmapped() {
        assertEquals(PsKey.LEFT, InputMapper.map(KeyEvent.KEYCODE_DPAD_LEFT, FaceLayout.XBOX))
        assertEquals(PsKey.RESTART, InputMapper.map(KeyEvent.KEYCODE_R, FaceLayout.NINTENDO))
        assertEquals(PsKey.UNDO, InputMapper.map(KeyEvent.KEYCODE_Z, FaceLayout.NINTENDO))
        assertNull(InputMapper.map(KeyEvent.KEYCODE_VOLUME_UP, FaceLayout.XBOX))
    }
}
