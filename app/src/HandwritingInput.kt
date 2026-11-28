package com.example.notebook.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

/** 手写优先的输入状态机：手写笔锁定滚动，手指负责页面导航。 */
internal fun Modifier.handwritingInput(
    scrollState: ScrollableState,
    onStylusInteractionChanged: (Boolean) -> Unit,
    onTouchScrollBlocked: () -> Unit = {},
    onPalmDetected: () -> Unit = {},
    onStylusDown: suspend AwaitPointerEventScope.(PointerInputChange) -> Unit,
    onStylusMove: suspend AwaitPointerEventScope.(PointerInputChange) -> Unit,
    onStylusUp: suspend AwaitPointerEventScope.(PointerInputChange) -> Unit
): Modifier = pointerInput(scrollState) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        when (down.type) {
            PointerType.Stylus, PointerType.Eraser -> {
                down.consume()
                onStylusInteractionChanged(true)
                try {
                    onStylusDown(down)
                    var change = down
                    while (change.pressed) {
                        change = awaitPointerEvent(PointerEventPass.Main)
                            .changes
                            .firstOrNull { it.id == down.id }
                            ?: break
                        change.consume()
                        if (change.pressed) onStylusMove(change)
                    }
                    onStylusUp(change)
                } finally {
                    onStylusInteractionChanged(false)
                }
            }
            PointerType.Touch -> {
                if (down.pressed) {
                    onPalmDetected()
                    consumeGesture(down)
                } else {
                    onTouchScrollBlocked()
                    consumeGesture(down)
                }
            }
            else -> consumeGesture(down)
        }
    }
}

private suspend fun AwaitPointerEventScope.consumeGesture(down: PointerInputChange) {
    down.consume()
    var change = down
    while (change.pressed) {
        change = awaitPointerEvent(PointerEventPass.Main)
            .changes
            .firstOrNull { it.id == down.id }
            ?: break
        change.consume()
    }
}
