package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput

private enum class Gesture { Tap, Cancelled }

/**
 * A tap or a long press that must stay put. Unlike `detectTapGestures`, a finger that moves farther than the touch slop
 * from where it went down cancels the gesture (no tap, no long press), so a sideways or diagonal brush, or the start of
 * a scroll, never counts. The finger lifting within the slop before the long-press timeout is a tap ([onTap], skipped
 * when null); staying within the slop until the timeout is a long press ([onLongPress]) and the lift that follows does
 * nothing. [key] restarts the detector when it changes. Only the first pointer is followed.
 */
internal fun Modifier.tapOrLongPressWithinSlop(
    key: Any?,
    onTap: (() -> Unit)? = null,
    onLongPress: () -> Unit,
): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        val outcome = try {
            withTimeout(viewConfiguration.longPressTimeoutMillis) {
                var result: Gesture? = null
                while (result == null) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    result = when {
                        change == null || change.isConsumed -> Gesture.Cancelled
                        (change.position - down.position).getDistance() > slop -> Gesture.Cancelled
                        !change.pressed -> Gesture.Tap
                        else -> null
                    }
                }
                result
            }
        } catch (e: PointerEventTimeoutCancellationException) {
            null   // still down, within the slop, when the timeout ran out: a long press
        }
        when (outcome) {
            Gesture.Tap -> onTap?.invoke()
            Gesture.Cancelled -> Unit
            null -> onLongPress()
        }
    }
}
