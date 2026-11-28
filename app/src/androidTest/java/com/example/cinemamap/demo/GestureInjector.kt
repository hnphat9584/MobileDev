package com.example.cinemamap.demo

import android.graphics.PointF
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.pow

/**
 * Injects real touch events through UiAutomation, so they pass through InputManager like a
 * finger would (and the "Show taps" dots appear in the recording). Every frame is ~16 ms of
 * real time, so the tempo in the scene JSON is what the video shows.
 */
object GestureInjector {
    private const val FRAME_MS = 16L
    private const val END_HOLD_MS = 120L

    private val automation get() = InstrumentationRegistry.getInstrumentation().uiAutomation

    fun ease(name: String, t: Float): Float = when (name) {
        "linear" -> t
        "easeOutCubic" -> 1f - (1f - t).pow(3)
        else -> if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f
    }

    private fun obtain(downTime: Long, action: Int, points: List<PointF>): MotionEvent {
        val properties = Array(points.size) { index ->
            MotionEvent.PointerProperties().apply {
                id = index
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(points.size) { index ->
            MotionEvent.PointerCoords().apply {
                x = points[index].x
                y = points[index].y
                pressure = 1f
                size = 1f
            }
        }
        return MotionEvent.obtain(
            downTime, SystemClock.uptimeMillis(), action, points.size, properties, coords,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
    }

    private fun inject(downTime: Long, action: Int, points: List<PointF>) {
        val event = obtain(downTime, action, points)
        try {
            check(automation.injectInputEvent(event, true)) { "injectInputEvent failed for action $action" }
        } finally {
            event.recycle()
        }
    }

    fun tap(point: PointF, holdMs: Long) {
        val down = SystemClock.uptimeMillis()
        inject(down, MotionEvent.ACTION_DOWN, listOf(point))
        SystemClock.sleep(holdMs.coerceAtLeast(1))
        inject(down, MotionEvent.ACTION_UP, listOf(point))
    }

    /** One finger. Holds still at the end before lifting so nothing flings. */
    fun drag(from: PointF, to: PointF, durationMs: Long, easing: String) {
        val down = SystemClock.uptimeMillis()
        inject(down, MotionEvent.ACTION_DOWN, listOf(from))
        val duration = durationMs.coerceAtLeast(FRAME_MS)
        while (true) {
            SystemClock.sleep(FRAME_MS)
            val p = ((SystemClock.uptimeMillis() - down).toFloat() / duration).coerceAtMost(1f)
            inject(down, MotionEvent.ACTION_MOVE, listOf(lerp(from, to, ease(easing, p))))
            if (p >= 1f) break
        }
        SystemClock.sleep(END_HOLD_MS)
        inject(down, MotionEvent.ACTION_MOVE, listOf(to))
        SystemClock.sleep(FRAME_MS)
        inject(down, MotionEvent.ACTION_UP, listOf(to))
    }

    /** Two fingers symmetric around [focus] along [angleRad]; span goes from [startSpan] to [endSpan]. */
    fun pinch(focus: PointF, startSpan: Float, endSpan: Float, durationMs: Long, angleRad: Double, easing: String) {
        val cos = Math.cos(angleRad).toFloat()
        val sin = Math.sin(angleRad).toFloat()
        fun points(span: Float) = listOf(
            PointF(focus.x + span / 2f * cos, focus.y + span / 2f * sin),
            PointF(focus.x - span / 2f * cos, focus.y - span / 2f * sin),
        )
        val pointerIndex1 = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        val down = SystemClock.uptimeMillis()
        val start = points(startSpan)
        inject(down, MotionEvent.ACTION_DOWN, start.take(1))
        SystemClock.sleep(FRAME_MS)
        inject(down, MotionEvent.ACTION_POINTER_DOWN or pointerIndex1, start)
        val moveStart = SystemClock.uptimeMillis()
        val duration = durationMs.coerceAtLeast(FRAME_MS)
        while (true) {
            SystemClock.sleep(FRAME_MS)
            val p = ((SystemClock.uptimeMillis() - moveStart).toFloat() / duration).coerceAtMost(1f)
            inject(down, MotionEvent.ACTION_MOVE, points(startSpan + (endSpan - startSpan) * ease(easing, p)))
            if (p >= 1f) break
        }
        val end = points(endSpan)
        SystemClock.sleep(END_HOLD_MS)
        inject(down, MotionEvent.ACTION_MOVE, end)
        SystemClock.sleep(FRAME_MS)
        inject(down, MotionEvent.ACTION_POINTER_UP or pointerIndex1, end)
        SystemClock.sleep(FRAME_MS)
        inject(down, MotionEvent.ACTION_UP, end.take(1))
    }

    private fun lerp(a: PointF, b: PointF, t: Float) = PointF(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}
