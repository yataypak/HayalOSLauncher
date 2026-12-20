package com.hayalos.launcher

import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HayTvRemoteNavigationTest {
    @Test fun directionAndOkAlwaysMapToFocusedControlKeys() {
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, HayTvRemoteNavigation.keyCode("up"))
        assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, HayTvRemoteNavigation.keyCode("right"))
        for (action in listOf("ok", "select", "a")) assertEquals(KeyEvent.KEYCODE_DPAD_CENTER, HayTvRemoteNavigation.keyCode(action))
        assertEquals(KeyEvent.KEYCODE_BACK, HayTvRemoteNavigation.keyCode("b"))
        assertEquals(KeyEvent.KEYCODE_7, HayTvRemoteNavigation.keyCode("digit_7"))
        assertNull(HayTvRemoteNavigation.keyCode("digit_10"))
        assertNull(HayTvRemoteNavigation.keyCode("unknown"))
    }
    @Test fun reservedNavigationCannotBeReassigned() {
        for (code in listOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME))
            assertFalse(HayTvRemoteNavigation.canAssign(code))
        assertTrue(HayTvRemoteNavigation.canAssign(KeyEvent.KEYCODE_BUTTON_X))
    }
}
