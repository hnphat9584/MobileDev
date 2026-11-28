package com.example.cinemamap.demo

import android.content.res.Configuration
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import com.example.cinemamap.MainActivity
import com.example.cinemamap.R
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.ui.CinemaMapView
import com.example.cinemamap.ui.CinemaViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlin.math.abs

/** Real app state, read on the main thread. */
data class Snapshot(
    val selected: Set<String>,
    val filterTypes: Set<SeatType>,
    val availableOnly: Boolean,
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val atDefault: Boolean,
    val minScale: Float,
    val maxScale: Float,
    val resetEnabled: Boolean?,
    val emptyVisible: Boolean,
    val sheetState: Int?,
    val sheetFraction: Float?,
    val landscape: Boolean,
    val panelExpanded: Boolean?,
) {
    val filterLabel: String
        get() = if (filterTypes.isEmpty()) "none" else filterTypes.map { it.name }.sorted().joinToString(",")
}

class AppProbe(private val scenario: ActivityScenario<MainActivity>) {

    fun <T> on(block: (MainActivity) -> T): T {
        var result: Result<T>? = null
        scenario.onActivity { activity -> result = runCatching { block(activity) } }
        return result!!.getOrThrow()
    }

    private fun MainActivity.map() = findViewById<CinemaMapView>(R.id.cinemaMap)

    private fun MainActivity.viewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id == 0) null else findViewById(id)
    }

    private fun View.screenRect(): RectF {
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        return RectF(loc[0].toFloat(), loc[1].toFloat(), loc[0] + width.toFloat(), loc[1] + height.toFloat())
    }

    /** The part of the map not covered by the sheet, the overlay row or the landscape inspector. */
    fun mapRect(): RectF = on { activity -> activity.mapRectInternal() }

    private fun MainActivity.mapRectInternal(): RectF {
        val rect = map().screenRect()
        listOf("mapOverlay", "bottomSheet").forEach { name ->
            viewByName(name)?.takeIf { it.isShown }?.screenRect()?.let { cover ->
                if (cover.top > rect.top && cover.top < rect.bottom) rect.bottom = cover.top
            }
        }
        viewByName("selectionPanelContainer")?.takeIf { it.isShown && it.alpha > 0.5f }?.screenRect()?.let { panel ->
            if (panel.left > rect.left && panel.left < rect.right) rect.right = panel.left
        }
        return rect
    }

    /** Absolute screen point inside a seat, or null when that point is not in the visible map. */
    fun seatPoint(id: String, fx: Float, fy: Float, requireVisible: Boolean = true): PointF? = on { activity ->
        val map = activity.map()
        val local = map.screenPointInSeat(id, fx, fy) ?: error("unknown seat $id")
        val loc = IntArray(2)
        map.getLocationOnScreen(loc)
        val point = PointF(local.x + loc[0], local.y + loc[1])
        val visible = activity.mapRectInternal().apply { inset(4f, 4f) }
        if (!requireVisible || visible.contains(point.x, point.y)) point else null
    }

    fun viewCenter(name: String): PointF? = on { activity ->
        activity.viewByName(name)?.takeIf { it.isShown }?.screenRect()?.let { PointF(it.centerX(), it.centerY()) }
    }

    fun density(): Float = on { it.resources.displayMetrics.density }

    fun minScalingSpan(): Int = on { android.view.ViewConfiguration.get(it).scaledMinimumScalingSpan }

    fun screenLabelRect(): RectF? = on { activity ->
        val map = activity.map()
        if (map.debugScreenDirectionAlpha < 0.5f) return@on null
        val loc = IntArray(2)
        map.getLocationOnScreen(loc)
        RectF(map.debugScreenDirectionRect).apply { offset(loc[0].toFloat(), loc[1].toFloat()) }
    }

    /** Selection row for [seatId] (screen rect) and the scroll viewport that holds it. */
    fun listRow(seatId: String, removeButton: Boolean): Pair<RectF, RectF>? = on { activity ->
        val list = activity.findViewById<android.view.ViewGroup>(R.id.selectionList) ?: return@on null
        if (!list.isShown) return@on null
        val scroll = activity.findViewById<View>(R.id.selectionScroll)
        val viewport = scroll.screenRect()
        val row = (0 until list.childCount).map { list.getChildAt(it) }
            .firstOrNull { it.findViewById<TextView>(R.id.seatId)?.text?.toString() == seatId } ?: return@on null
        val target = if (removeButton) row.findViewById<View>(R.id.removeSeatButton) else row
        target.screenRect() to viewport
    }

    fun snapshot(): Snapshot = on { activity ->
        val map = activity.map()
        val state = ViewModelProvider(activity)[CinemaViewModel::class.java].uiState.value
        val sheet = activity.viewByName("bottomSheet")
        val behavior = sheet?.let { runCatching { BottomSheetBehavior.from(it) }.getOrNull() }
        val root = activity.findViewById<View>(R.id.root)
        val (scale, ox, oy) = map.debugTransform
        Snapshot(
            selected = state.selectedIds,
            filterTypes = state.filter.types,
            availableOnly = state.filter.availableOnly,
            scale = scale,
            offsetX = ox,
            offsetY = oy,
            atDefault = map.isAtDefaultTransform,
            minScale = map.privateFloat("minScale"),
            maxScale = map.privateFloat("maxScale"),
            resetEnabled = activity.viewByName("resetButton")?.isEnabled,
            emptyVisible = activity.findViewById<View>(R.id.emptyState)?.let { it.isVisible && it.alpha > 0.5f } ?: false,
            sheetState = behavior?.state,
            sheetFraction = sheet?.let { (root.height - it.top).toFloat() / root.height },
            landscape = activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            panelExpanded = activity.viewByName("selectionPanelContainer")?.let { it.isVisible && it.alpha > 0.5f },
        )
    }

    private fun CinemaMapView.privateFloat(name: String): Float =
        CinemaMapView::class.java.getDeclaredField(name).apply { isAccessible = true }.getFloat(this)

    fun hasWindowFocus(): Boolean = on { it.hasWindowFocus() }

    /** Waits until the camera has not moved for [quietMs] (and the sheet is not settling). */
    fun waitStable(quietMs: Long = 300, timeoutMs: Long = 5000): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        var last: Snapshot? = null
        var quietSince = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() < deadline) {
            val now = runCatching { snapshot() }.getOrNull()
            val moving = now == null || last == null ||
                abs(now.scale - last.scale) > 1e-4f || abs(now.offsetX - last.offsetX) > 0.5f ||
                abs(now.offsetY - last.offsetY) > 0.5f ||
                now.sheetState == BottomSheetBehavior.STATE_SETTLING ||
                now.sheetState == BottomSheetBehavior.STATE_DRAGGING
            if (moving) quietSince = SystemClock.uptimeMillis()
            if (!moving && SystemClock.uptimeMillis() - quietSince >= quietMs) return true
            last = now
            SystemClock.sleep(50)
        }
        return false
    }
}
