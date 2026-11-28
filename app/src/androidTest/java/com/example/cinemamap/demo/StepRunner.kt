package com.example.cinemamap.demo

import android.graphics.PointF
import android.graphics.RectF
import android.os.SystemClock
import android.util.Log
import androidx.test.uiautomator.UiDevice
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Runs scene steps at the scene tempo, checks each `expect` against real app state and writes
 * one JSON line per step to logcat tag DEMO. Times are milliseconds from the start of the
 * segment being recorded.
 */
class StepRunner(
    private val sceneId: String,
    private val probe: AppProbe,
    private val device: UiDevice,
    private val recorder: ScreenRecorder,
    private val tempo: Tempo,
) {
    var fast = false
    var allOk = true
        private set
    var expectTotal = 0
        private set
    var expectOk = 0
        private set
    val segments = mutableListOf<String>()

    private var segment = 'a'
    private var segmentStart = 0L
    private var stepNo = 0
    private var lastDetail: String? = null

    private fun scaled(ms: Long): Long = (ms * tempo.speed * if (fast) 0.25 else 1.0).toLong()
    private fun now(): Long = if (recorder.isRunning) SystemClock.uptimeMillis() - segmentStart else -1

    fun startSegment() {
        segments += segment.toString()
        segmentStart = recorder.start("/sdcard/demo/${sceneId}_$segment.mp4")
        SystemClock.sleep(tempo.ms("recordLeadMs", 1000))
    }

    fun captionHold() = SystemClock.sleep(scaled(tempo.ms("captionHoldMs", 1400)))

    fun run(step: Step) {
        stepNo++
        val before = probe.snapshot()
        val focusSeat = step.expects.firstOrNull { it.startsWith("seatFixedOnScreen=") }?.substringAfter('=')
        val seatBefore = focusSeat?.let { probe.seatPoint(it, .5f, .5f, requireVisible = false) }
        var t0 = now()
        var note: String? = null
        var error: Throwable? = null
        try {
            when (step.op) {
                "wait" -> SystemClock.sleep(scaled(step.long("ms") ?: 0))
                "tapSeat" -> {
                    beforeTap(step)
                    val point = probe.seatPoint(step.str("id")!!, step.float("fx", .5f), step.float("fy", .5f))
                        ?: error("seat not visible: ${step.str("id")}")
                    t0 = now()
                    GestureInjector.tap(point, tempo.ms("tapHoldMs", 70))
                }
                "tapView" -> {
                    beforeTap(step)
                    val point = probe.viewCenter(step.str("view")!!) ?: error("view not shown: ${step.str("view")}")
                    t0 = now()
                    GestureInjector.tap(point, tempo.ms("tapHoldMs", 70))
                }
                "tapListItem", "tapListRemove" -> {
                    val point = listTarget(step.str("id")!!, step.op == "tapListRemove")
                    beforeTap(step)
                    t0 = now()
                    GestureInjector.tap(point, tempo.ms("tapHoldMs", 70))
                }
                "tapScreenLabel" -> {
                    val rect = probe.screenLabelRect()
                    if (rect == null) {
                        note = "label hidden, skipped"
                    } else {
                        beforeTap(step)
                        t0 = now()
                        GestureInjector.tap(PointF(rect.centerX(), rect.centerY()), tempo.ms("tapHoldMs", 70))
                    }
                }
                "drag" -> {
                    val from = resolve(step.obj("from")) ?: error("drag needs from")
                    val to = resolveTarget(step, from)
                    GestureInjector.drag(from, to, scaled(step.long("ms") ?: tempo.ms("dragMs", 900)), tempo.easing)
                }
                "pinch" -> pinch(step)
                "pressBack" -> if (probe.hasWindowFocus()) note = "no popover, skipped" else device.pressBack()
                "rotate" -> rotate(step.str("to") ?: step.str("rotate")!!)
                "segment" -> {
                    recorder.stop()
                    rotate(step.str("rotate") ?: step.str("to")!!)
                    segment++
                    startSegment()
                    t0 = 0
                }
                else -> error("unknown op ${step.op}")
            }
        } catch (t: Throwable) {
            error = t
        }

        val failed = mutableListOf<String>()
        if (error == null) {
            val pollStart = SystemClock.uptimeMillis()
            step.expects.forEach { expect ->
                expectTotal++
                val ok = poll(expect, before, seatBefore)
                if (ok) expectOk++ else failed += expect
            }
            val t1 = now()
            val defaultAfter = when (step.op) {
                "tapSeat", "tapView", "tapListItem", "tapListRemove", "tapScreenLabel", "pressBack" -> tempo.ms("afterTapMs", 850)
                "drag", "pinch" -> tempo.ms("afterGestureMs", 700)
                else -> 0
            }
            val after = scaled(step.long("after") ?: defaultAfter)
            val spent = SystemClock.uptimeMillis() - pollStart
            if (after > spent) SystemClock.sleep(after - spent)
            log(step, t0, t1, failed, note, null, now())
        } else {
            log(step, t0, now(), step.expects, note, error, now())
        }
        if (failed.isNotEmpty() || error != null) allOk = false
        if (error != null) throw error
    }

    private fun beforeTap(step: Step) = SystemClock.sleep(scaled(step.long("before") ?: tempo.ms("beforeTapMs", 450)))

    private fun log(step: Step, t0: Long, t1: Long, failed: List<String>, note: String?, error: Throwable?, t2: Long) {
        val line = JSONObject()
            .put("scene", sceneId)
            .put("seg", if (fast) "prep" else segment.toString())
            .put("step", stepNo)
            .put("op", step.op)
            .put("arg", step.arg)
            .put("t0", t0)
            .put("t1", t1)
            .put("t2", t2)
            .put("expect", JSONArray(step.expects))
            .put("ok", failed.isEmpty() && error == null)
        if (failed.isNotEmpty()) line.put("failed", JSONArray(failed)).put("state", describe(probe.snapshot()))
        note?.let { line.put("note", it) }
        error?.let { line.put("error", it.toString()) }
        Log.i(TAG, line.toString())
    }

    private fun describe(s: Snapshot) = JSONObject()
        .put("selected", JSONArray(s.selected.sorted()))
        .put("filter", s.filterLabel).put("availableOnly", s.availableOnly)
        .put("scale", s.scale.toDouble()).put("ox", s.offsetX.toDouble()).put("oy", s.offsetY.toDouble()).put("min", s.minScale.toDouble()).put("max", s.maxScale.toDouble())
        .put("atDefault", s.atDefault).put("empty", s.emptyVisible)
        .put("sheet", s.sheetState ?: -1).put("sheetFraction", (s.sheetFraction ?: -1f).toDouble())
        .put("landscape", s.landscape).put("panel", s.panelExpanded ?: false)
        .put("detail", lastDetail ?: "")

    private fun poll(expect: String, before: Snapshot, seatBefore: PointF?, timeoutMs: Long = 1500): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (true) {
            val ok = runCatching { check(expect, before, seatBefore) }.getOrDefault(false)
            if (ok || SystemClock.uptimeMillis() >= deadline) return ok
            SystemClock.sleep(50)
        }
    }

    private fun check(expect: String, before: Snapshot, seatBefore: PointF?): Boolean {
        val s = probe.snapshot()
        if (!expect.startsWith("seatFixed")) lastDetail = "before scale=${before.scale} ox=${before.offsetX} oy=${before.offsetY}"
        val value = expect.substringAfter('=', "")
        return when {
            expect.startsWith("selected+") -> expect.removePrefix("selected+") in s.selected
            expect.startsWith("selected-") -> expect.removePrefix("selected-") !in s.selected
            expect.startsWith("selectedCount=") -> s.selected.size == value.toInt()
            expect == "selectedSame" -> s.selected == before.selected
            expect.startsWith("filter=") -> s.filterLabel == value.split(',').sorted().joinToString(",")
            expect.startsWith("availableOnly=") -> s.availableOnly == value.toBoolean()
            expect == "emptyState=visible" -> s.emptyVisible
            expect == "emptyState=gone" -> !s.emptyVisible
            expect == "transformChanged" -> abs(s.scale - before.scale) > 1e-3f ||
                abs(s.offsetX - before.offsetX) > 1f || abs(s.offsetY - before.offsetY) > 1f
            expect == "transformSame" -> abs(s.scale - before.scale) < 1e-4f &&
                abs(s.offsetX - before.offsetX) <= 0.5f && abs(s.offsetY - before.offsetY) <= 0.5f
            expect == "atDefault" -> s.atDefault
            expect == "notDefault" -> !s.atDefault
            expect == "resetEnabled" -> s.resetEnabled == true
            expect == "resetDisabled" -> s.resetEnabled == false
            expect.startsWith("seatFixedOnScreen=") -> {
                probe.waitStable(200, 1500)
                val after = probe.seatPoint(value, .5f, .5f, requireVisible = false) ?: return false
                lastDetail = "before=$seatBefore after=$after scale ${before.scale}->${s.scale}"
                seatBefore != null && abs(s.scale - before.scale) > 1e-3f &&
                    hypot(after.x - seatBefore.x, after.y - seatBefore.y) <= 12f
            }
            expect == "scaleAtMax" -> abs(s.scale - s.maxScale) <= s.maxScale * 0.005f
            expect == "scaleAtMin" -> abs(s.scale - s.minScale) <= s.minScale * 0.005f
            expect == "sheetExpanded" -> s.sheetState == BottomSheetBehavior.STATE_EXPANDED
            expect == "sheetCollapsed" -> s.sheetState == BottomSheetBehavior.STATE_COLLAPSED
            expect.startsWith("sheetHeight<=") -> (s.sheetFraction ?: 1f) <= expect.substringAfter("<=").toFloat() + 0.02f
            expect == "panelExpanded" -> s.panelExpanded == true
            expect == "panelCollapsed" -> s.panelExpanded == false
            expect.startsWith("orientation=") -> s.landscape == (value == "landscape")
            expect == "stateSameAsBefore" -> s.selected == before.selected &&
                s.filterTypes == before.filterTypes && s.availableOnly == before.availableOnly
            else -> error("unknown expect $expect")
        }
    }

    // --- Points ---------------------------------------------------------------------------------

    private fun resolve(o: JSONObject?): PointF? {
        if (o == null) return null
        o.optString("seat").takeIf { it.isNotEmpty() }?.let { seat ->
            return probe.seatPoint(seat, o.optDouble("fx", .5).toFloat(), o.optDouble("fy", .5).toFloat())
                ?: error("seat not visible: $seat")
        }
        o.optString("view").takeIf { it.isNotEmpty() }?.let { view ->
            return probe.viewCenter(view) ?: error("view not shown: $view")
        }
        if (o.has("fx") || o.has("x") || o.has("fy") || o.has("y")) {
            val rect = probe.mapRect()
            val fx = o.optDouble("fx", o.optDouble("x", .5)).toFloat()
            val fy = o.optDouble("fy", o.optDouble("y", .5)).toFloat()
            return PointF(rect.left + rect.width() * fx, rect.top + rect.height() * fy)
        }
        return null
    }

    /** `to` as a point, or `dx`/`dy` in dp (on the step or inside `to`). */
    private fun resolveTarget(step: Step, from: PointF): PointF {
        val to = step.obj("to")
        resolve(to)?.let { return it }
        val density = probe.density()
        val dx = (to?.optDouble("dx") ?: Double.NaN).takeUnless { it.isNaN() } ?: step.json.optDouble("dx", 0.0)
        val dy = (to?.optDouble("dy") ?: Double.NaN).takeUnless { it.isNaN() } ?: step.json.optDouble("dy", 0.0)
        val screen = device.displayWidth.toFloat() to device.displayHeight.toFloat()
        return PointF(
            (from.x + dx.toFloat() * density).coerceIn(8f, screen.first - 8f),
            (from.y + dy.toFloat() * density).coerceIn(8f, screen.second - 8f),
        )
    }

    private fun pinch(step: Step) {
        val focus = resolve(step.obj("focus") ?: step.obj("from")) ?: error("pinch needs focus")
        val factor = step.float("factor", 1f)
        val rect: RectF = probe.mapRect().apply { inset(24f, 24f) }
        val hx = min(focus.x - rect.left, rect.right - focus.x).coerceAtLeast(1f)
        val hy = min(focus.y - rect.top, rect.bottom - focus.y).coerceAtLeast(1f)
        val angle = if (step.json.has("angleDeg")) Math.toRadians(step.json.getDouble("angleDeg")) else atan2(hy, hx).toDouble()
        val maxSpan = 2f * min(hx / abs(Math.cos(angle)).toFloat().coerceAtLeast(1e-3f), hy / abs(Math.sin(angle)).toFloat().coerceAtLeast(1e-3f))
        // ScaleGestureDetector ignores spans under the system minimum scaling span.
        val minSpan = probe.minScalingSpan() + 40f
        val preferred = (step.json.optDouble("startSpanDp", 200.0) * probe.density()).toFloat()
        var start: Float
        var end: Float
        if (factor >= 1f) {
            start = max(minSpan, min(preferred, maxSpan / factor))
            end = min(maxSpan, start * factor)
        } else {
            start = maxSpan
            end = max(minSpan, start * factor)
        }
        if (start > maxSpan) start = maxSpan
        GestureInjector.pinch(focus, start, end, scaled(step.long("ms") ?: tempo.ms("pinchMs", 1400)), angle, tempo.easing)
    }

    private fun listTarget(seatId: String, remove: Boolean): PointF {
        var seen = ""
        repeat(8) {
            val (row, viewport) = probe.listRow(seatId, remove) ?: error("row not shown: $seatId")
            seen += " row=$row viewport=$viewport;"
            val visibleTop = max(row.top, viewport.top)
            val visibleBottom = min(row.bottom, viewport.bottom)
            if (row.centerY() in viewport.top..viewport.bottom && visibleBottom - visibleTop >= min(row.height(), 40f)) {
                return PointF(row.centerX(), (visibleTop + visibleBottom) / 2f)
            }
            val delta = (row.centerY() - viewport.centerY()).coerceIn(-420f, 420f)
            val x = viewport.centerX()
            // Start inside the scroll viewport; the finger may leave it while dragging.
            val startY = if (delta > 0) viewport.bottom - 6f else viewport.top + 6f
            GestureInjector.drag(
                PointF(x, startY),
                PointF(x, startY - delta),
                scaled(500), tempo.easing,
            )
            SystemClock.sleep(scaled(300))
        }
        error("could not scroll to row $seatId:$seen")
    }

    private fun rotate(to: String) {
        val landscape = to == "landscape"
        if (landscape) device.setOrientationLeft() else device.setOrientationNatural()
        val deadline = SystemClock.uptimeMillis() + 6000
        while (SystemClock.uptimeMillis() < deadline) {
            if (runCatching { probe.snapshot().landscape == landscape }.getOrDefault(false)) break
            SystemClock.sleep(100)
        }
        SystemClock.sleep(300)
        probe.waitStable(400, 4000)
    }

    companion object {
        const val TAG = "DEMO"
    }
}
