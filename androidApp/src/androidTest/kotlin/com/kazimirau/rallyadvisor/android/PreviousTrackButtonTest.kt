package com.kazimirau.rallyadvisor.android

import android.media.session.MediaController
import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Keys go straight to the session, so the test does not depend on which app holds the media buttons. */
class PreviousTrackButtonTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var presses = 0
    private val button = PreviousTrackButton(instrumentation.targetContext) { presses++ }

    private fun hold(on: Boolean) = instrumentation.runOnMainSync { button.hold(on) }

    private fun send(action: Int, code: Int, repeat: Int = 0) {
        val token = button.sessionToken ?: return
        MediaController(instrumentation.targetContext, token).dispatchMediaButtonEvent(KeyEvent(0L, 0L, action, code, repeat))
        Thread.sleep(200)   // the session gets the key through the system
        instrumentation.waitForIdleSync()
    }

    private fun press(code: Int) {
        send(KeyEvent.ACTION_DOWN, code)
        send(KeyEvent.ACTION_UP, code)
    }

    @After
    fun release() = hold(false)

    @Test
    fun onePressOfPreviousTrackCountsOnce() {
        hold(true)
        press(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        assertEquals(1, presses)
    }

    @Test
    fun aHeldButtonCountsOnce() {
        hold(true)
        send(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        send(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS, repeat = 1)
        send(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        assertEquals(1, presses)
    }

    @Test
    fun otherMediaButtonsDoNothing() {
        hold(true)
        press(KeyEvent.KEYCODE_MEDIA_NEXT)
        press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        press(KeyEvent.KEYCODE_MEDIA_PLAY)
        press(KeyEvent.KEYCODE_MEDIA_PAUSE)
        assertEquals(0, presses)
    }

    @Test
    fun thereIsNoSessionUnlessHeld() {
        assertNull(button.sessionToken)
        hold(true)
        hold(false)
        assertNull(button.sessionToken)
    }
}
