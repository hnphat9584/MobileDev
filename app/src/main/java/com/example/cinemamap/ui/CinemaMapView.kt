package com.example.cinemamap.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withSave
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.example.cinemamap.R
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.CoordinateMath
import com.example.cinemamap.model.Point2
import com.example.cinemamap.model.PriceFormat
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatHitTester
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.matches
import com.example.cinemamap.model.spokenId
import com.google.android.material.color.MaterialColors
import kotlin.math.abs
import kotlin.math.min

/**
 * The whole seat map, drawn on a single Canvas (no View per seat).
 *
 * Transform: screen = world * scale + offset. Pinch zoom keeps the world point under the focal
 * point fixed ([CoordinateMath.offsetAfterZoom]); pan is clamped to the room bounds inside the
 * visible viewport (the view minus [setViewportInsets]); taps are converted back to world space
 * and resolved by [SeatHitTester].
 */
class CinemaMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onSeatTapped: ((Seat) -> Unit)? = null
    var onOverviewSeatFocused: ((Seat) -> Unit)? = null
    var onTransformInteractionStarted: (() -> Unit)? = null
    var onTransformStateChanged: ((Boolean) -> Unit)? = null
    var onOverviewOrWiderChanged: ((Boolean) -> Unit)? = null

    private var seats: List<Seat> = emptyList()
    private var selectedIds: Set<String> = emptySet()
    private var filter: SeatFilter = SeatFilter.ALL

    // --- Transform -------------------------------------------------------------------------
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var defaultScale = 1f
    private var defaultOffsetX = 0f
    private var defaultOffsetY = 0f
    private var minScale = 0.5f
    private var maxScale = 4f
    private var transformInitialized = false
    private var lastReportedTransformState: Boolean? = null
    private var insetRight = 0f
    private var insetBottom = 0f
    private val worldMatrix = Matrix()

    private val density = resources.displayMetrics.density
    private val fontScale = resources.configuration.fontScale
    private val isLandscape =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // --- Static world geometry (allocated once) ----------------------------------------------
    private val roomBounds = RectF(
        0f,
        0f,
        CinemaLayoutGenerator.WORLD_WIDTH,
        CinemaLayoutGenerator.WORLD_HEIGHT,
    )
    private val vipZoneRect = RectF(
        ZONE_LEFT,
        CinemaLayoutGenerator.VIP_ZONE_TOP,
        ZONE_RIGHT,
        CinemaLayoutGenerator.VIP_ZONE_BOTTOM,
    )
    private val coupleZoneRect = RectF(
        ZONE_LEFT,
        CinemaLayoutGenerator.COUPLE_ZONE_TOP,
        ZONE_RIGHT,
        CinemaLayoutGenerator.COUPLE_ZONE_BOTTOM,
    )
    private val screenPath = Path().apply {
        moveTo(SCREEN_LEFT, SCREEN_BASELINE)
        quadTo(SCREEN_CENTER, SCREEN_BASELINE - SCREEN_CURVE, SCREEN_RIGHT, SCREEN_BASELINE)
    }
    private val screenLightPath = Path().apply {
        moveTo(SCREEN_LEFT, SCREEN_BASELINE)
        lineTo(SCREEN_RIGHT, SCREEN_BASELINE)
        lineTo(roomBounds.right - SCREEN_LIGHT_SIDE_INSET, SCREEN_LIGHT_BOTTOM)
        lineTo(roomBounds.left + SCREEN_LIGHT_SIDE_INSET, SCREEN_LIGHT_BOTTOM)
        close()
    }
    @Suppress("DEPRECATION")
    private val screenLightBounds = RectF().apply { screenLightPath.computeBounds(this, true) }
    private val floorStepPath = Path().apply {
        moveTo(ZONE_LEFT, CinemaLayoutGenerator.VIP_ZONE_TOP - FLOOR_STEP_GAP)
        lineTo(ZONE_RIGHT, CinemaLayoutGenerator.VIP_ZONE_TOP - FLOOR_STEP_GAP)
        moveTo(ZONE_LEFT, CinemaLayoutGenerator.COUPLE_ZONE_TOP - FLOOR_STEP_GAP)
        lineTo(ZONE_RIGHT, CinemaLayoutGenerator.COUPLE_ZONE_TOP - FLOOR_STEP_GAP)
    }
    private var rowLabels: Array<String> = emptyArray()
    private var rowCenters: FloatArray = FloatArray(0)
    private val minimapRect = RectF()
    private val minimapViewport = RectF()
    private val screenDirectionRect = RectF()
    private val a11yRect = Rect()

    private val screenLabel = context.getString(R.string.map_screen_label)
    private val standardLabel = context.getString(R.string.map_zone_standard)
    private val vipLabel = context.getString(R.string.map_zone_vip)
    private val coupleLabel = context.getString(R.string.map_zone_couple)

    // --- Colours and paints (allocated once) ---------------------------------------------------
    private val colorBg = ContextCompat.getColor(context, R.color.bg)
    private val colorRaised = ContextCompat.getColor(context, R.color.surface_raised)
    private val colorSunken = ContextCompat.getColor(context, R.color.surface_sunken)
    private val colorBorderSubtle = ContextCompat.getColor(context, R.color.border_subtle)
    private val colorTextSecondary = ContextCompat.getColor(context, R.color.text_secondary)
    private val colorTextPrimary = ContextCompat.getColor(context, R.color.text_primary)
    private val colorAccent =
        MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0)
    private val isDarkTheme =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    private val seatRenderer = SeatRenderer(context)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val minimapShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ColorUtils.setAlphaComponent(colorBorderSubtle, MINIMAP_SHADOW_ALPHA)
    }
    private val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = colorAccent
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
    }
    private val floorStepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = colorBorderSubtle
        strokeWidth = FLOOR_STEP_WIDTH
        strokeCap = Paint.Cap.ROUND
    }
    private val screenLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = colorTextPrimary
        alpha = SCREEN_LIGHT_ALPHA
    }
    private val labelTypeface: Typeface = try {
        ResourcesCompat.getFont(context, R.font.geist_regular) ?: Typeface.DEFAULT
    } catch (_: Exception) {
        Typeface.DEFAULT
    }
    private val mapLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorTextSecondary
        textAlign = Paint.Align.CENTER
        textSize = CANVAS_LABEL_SIZE * fontScale
        typeface = labelTypeface
    }
    private val screenDirectionTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorTextPrimary
        textAlign = Paint.Align.LEFT
        textSize = 12f * resources.displayMetrics.scaledDensity
        typeface = labelTypeface
    }
    /**
     * The chevron only fills the middle quarter of its 24-unit Lucide box, so the path is moved
     * to start at (0, 0) and centred by its real bounds; otherwise the arrow sits high and small.
     */
    private val screenDirectionIcon = PathParser.createPathFromPathData(LucidePaths.CHEVRON_UP).apply {
        val iconScale = DIRECTION_ICON_SIZE * density / 24f
        transform(Matrix().apply { setScale(iconScale, iconScale) })
        val bounds = RectF().also { computeBounds(it, true) }
        offset(-bounds.left, -bounds.top)
    }
    internal val debugScreenDirectionIconBounds =
        RectF().apply { screenDirectionIcon.computeBounds(this, true) }
    private val screenDirectionIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = colorTextPrimary
        strokeWidth = 1.5f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // --- Motion --------------------------------------------------------------------------------
    private var cameraStartScale = 1f
    private var cameraStartX = 0f
    private var cameraStartY = 0f
    private var cameraTargetScale = 1f
    private var cameraTargetX = 0f
    private var cameraTargetY = 0f
    private var pendingHighlightSeat: Seat? = null
    private val cameraHolder = FloatValueHolder(0f)
    private val cameraSpring = SpringAnimation(cameraHolder).apply {
        spring = SpringForce(1f)
            .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
            .setStiffness(CAMERA_STIFFNESS)
        setMinimumVisibleChange(CAMERA_MIN_VISIBLE_CHANGE)
        addUpdateListener { _, value, _ -> applyCameraProgress(value) }
        addEndListener { _, canceled, _, _ ->
            if (!canceled) {
                applyCameraProgress(1f)
                pendingHighlightSeat?.let(::startHighlight)
            }
            pendingHighlightSeat = null
            accessibilityHelper.invalidateRoot()
        }
    }

    private var previousFilter: SeatFilter = SeatFilter.ALL
    private var filterProgress = 1f
    private val filterAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = FILTER_FADE_MS
        interpolator = LinearInterpolator()
        addUpdateListener {
            filterProgress = it.animatedValue as Float
            invalidate()
        }
    }

    private var previousSelectedIds: Set<String> = emptySet()
    private var changedSelectionIds: Set<String> = emptySet()
    private var selectionProgress = 1f
    private val selectionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = SELECTION_FADE_MS
        interpolator = LinearInterpolator()
        addUpdateListener {
            selectionProgress = it.animatedValue as Float
            invalidate()
        }
    }

    private var highlightSeat: Seat? = null
    private var highlightAlpha = 0f
    private val highlightAnimator = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = HIGHLIGHT_FADE_MS
        addUpdateListener {
            highlightAlpha = it.animatedValue as Float
            if (highlightAlpha <= 0f) highlightSeat = null
            invalidate()
        }
    }
    private var screenDirectionAlpha = 0f
    private var screenDirectionShown = false
    private var lastReportedOverviewOrWider: Boolean? = null
    private val screenDirectionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = DIRECTION_FADE_MS
        interpolator = LinearInterpolator()
        addUpdateListener {
            screenDirectionAlpha = it.animatedValue as Float
            invalidate()
        }
    }

    private var pressedSeatId: String? = null

    // --- Gestures ------------------------------------------------------------------------------
    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                cancelCamera()
                clearPressed()
                onTransformInteractionStarted?.invoke()
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val oldScale = scale
                val newScale = (oldScale * detector.scaleFactor).coerceIn(minScale, maxScale)
                if (newScale == oldScale) return true

                val newOffset = CoordinateMath.offsetAfterZoom(
                    focus = Point2(detector.focusX, detector.focusY),
                    oldScale = oldScale,
                    newScale = newScale,
                    oldOffset = Point2(offsetX, offsetY),
                )
                scale = newScale
                offsetX = newOffset.x
                offsetY = newOffset.y
                onTransformChanged()
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                accessibilityHelper.invalidateRoot()
            }
        },
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                cancelCamera()
                pressedSeatId = if (isScreenDirectionInteractive && screenDirectionRect.contains(e.x, e.y)) {
                    null
                } else {
                    findSeatAt(e.x, e.y)?.id
                }
                if (pressedSeatId != null) invalidate()
                return true
            }

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float,
            ): Boolean {
                if (e2.pointerCount != 1 || scaleDetector.isInProgress) return false
                clearPressed()
                onTransformInteractionStarted?.invoke()
                offsetX -= distanceX
                offsetY -= distanceY
                onTransformChanged()
                return true
            }

            // Selection runs on onSingleTapUp (double-tap detection is disabled below) so two
            // quick taps on neighbouring seats are both delivered instead of being merged.
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                performClick()
                if (isMinimapVisible && minimapRect.contains(e.x, e.y)) {
                    resetView()
                    return true
                }
                if (isScreenDirectionInteractive && screenDirectionRect.contains(e.x, e.y)) {
                    revealScreen()
                    return true
                }
                findSeatAt(e.x, e.y)?.let(::activateSeat)
                return true
            }
        },
    ).apply { setOnDoubleTapListener(null) }

    private val accessibilityHelper = SeatAccessibilityHelper()

    init {
        ViewCompat.setAccessibilityDelegate(this, accessibilityHelper)
    }

    // --- Public API ----------------------------------------------------------------------------

    fun submitState(seats: List<Seat>, selectedIds: Set<String>, filter: SeatFilter) {
        val firstState = this.seats.isEmpty()
        if (this.seats !== seats) {
            val rows = seats.groupBy(Seat::row)
            rowLabels = rows.keys.toTypedArray()
            rowCenters = FloatArray(rowLabels.size) { rows.getValue(rowLabels[it]).first().bounds.centerY }
        }
        this.seats = seats
        if (!firstState && animationsEnabled && filter != this.filter) {
            previousFilter = this.filter
            filterProgress = 0f
            filterAnimator.cancel()
            filterAnimator.start()
        }
        if (!firstState && animationsEnabled && selectedIds != this.selectedIds) {
            previousSelectedIds = this.selectedIds
            changedSelectionIds = (selectedIds - this.selectedIds) + (this.selectedIds - selectedIds)
            selectionProgress = 0f
            selectionAnimator.cancel()
            selectionAnimator.start()
        }
        this.selectedIds = selectedIds
        this.filter = filter
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    /** Area covered by floating UI (sheet, inspector) that the default view and pan should avoid. */
    fun setViewportInsets(right: Int, bottom: Int) {
        if (insetRight == right.toFloat() && insetBottom == bottom.toFloat()) return
        val wasAtDefault = !transformInitialized || isAtDefaultTransform
        val worldCenterX = (visibleWidth / 2f - offsetX) / scale
        val worldCenterY = (visibleHeight / 2f - offsetY) / scale
        insetRight = right.toFloat()
        insetBottom = bottom.toFloat()
        updateScreenDirectionBounds()
        if (width > 0 && height > 0) {
            calculateDefaultTransform(width, height)
            if (wasAtDefault) {
                scale = defaultScale
                offsetX = defaultOffsetX
                offsetY = defaultOffsetY
            } else {
                offsetX = visibleWidth / 2f - worldCenterX * scale
                offsetY = visibleHeight / 2f - worldCenterY * scale
            }
            onTransformChanged(force = true)
        }
    }

    /** Reset View: animates back to the overview. Never touches filter or selection state. */
    fun resetView() {
        animateCameraTo(defaultScale, defaultOffsetX, defaultOffsetY)
    }

    private fun revealScreen() {
        onTransformInteractionStarted?.invoke()
        val targetOffsetY = CoordinateMath.offsetForWorldYAtScreenY(
            SCREEN_BASELINE,
            scale,
            SCREEN_REVEAL_Y_DP * density,
        )
        animateCameraTo(scale, offsetX, targetOffsetY)
    }

    fun zoomIn() = zoomBy(BUTTON_ZOOM_FACTOR)

    fun zoomOut() = zoomBy(1f / BUTTON_ZOOM_FACTOR)

    fun focusOnSeat(seatId: String) {
        val seat = seats.firstOrNull { it.id == seatId } ?: return
        onTransformInteractionStarted?.invoke()
        val selectableScale =
            MIN_FOCUSED_SEAT_DP * density / CinemaLayoutGenerator.REGULAR_SEAT_WIDTH
        val targetScale = maxOf(defaultScale * 2.1f, selectableScale, scale)
            .coerceIn(minScale, maxScale)
        val targetOffsetX = visibleWidth / 2f - seat.bounds.centerX * targetScale
        val targetOffsetY = visibleHeight / 2f - seat.bounds.centerY * targetScale
        animateCameraTo(targetScale, targetOffsetX, targetOffsetY, highlight = seat)
    }

    internal val currentSeatWidthDp: Float
        get() = CinemaLayoutGenerator.REGULAR_SEAT_WIDTH * scale / density

    internal val shouldZoomBeforeSelection: Boolean
        get() = isLandscape && currentSeatWidthDp < MIN_SELECTABLE_SEAT_DP

    internal val canPanVertically: Boolean
        get() = roomBounds.height() * scale > visibleHeight

    internal val isAtDefaultTransform: Boolean
        get() = transformInitialized &&
            abs(scale - defaultScale) < SCALE_EPSILON &&
            abs(offsetX - defaultOffsetX) < OFFSET_EPSILON &&
            abs(offsetY - defaultOffsetY) < OFFSET_EPSILON

    internal val isOverviewOrWider: Boolean
        get() = transformInitialized && scale <= defaultScale + SCALE_EPSILON

    internal val debugTransform: Triple<Float, Float, Float>
        get() = Triple(scale, offsetX, offsetY)

    internal val debugScreenDirectionRect: RectF
        get() = RectF(screenDirectionRect)

    internal val debugScreenDirectionAlpha: Float
        get() = screenDirectionAlpha

    internal val debugScreenDirectionTextSize: Float
        get() = screenDirectionTextPaint.textSize

    internal val debugScreenBaselineY: Float
        get() = SCREEN_BASELINE * scale + offsetY

    internal val debugScreenLightBounds: RectF
        get() = RectF(screenLightBounds)

    private var drewScreenLight = false
    internal val debugDrewScreenLight: Boolean
        get() = drewScreenLight

    /** Restores a camera captured before an activity recreation once this view has dimensions. */
    internal fun restoreTransform(transform: Triple<Float, Float, Float>) {
        val applyTransform = {
            scale = transform.first.coerceIn(minScale, maxScale)
            offsetX = transform.second
            offsetY = transform.third
            onTransformChanged(force = true)
            invalidate()
        }
        if (transformInitialized) applyTransform() else post { applyTransform() }
    }

    /** Screen position of a world point inside a seat; used by UI tests to tap real seats. */
    internal fun screenPointInSeat(seatId: String, fractionX: Float, fractionY: Float): Point2? {
        val bounds = seats.firstOrNull { it.id == seatId }?.bounds ?: return null
        return CoordinateMath.worldToScreen(
            Point2(
                bounds.left + (bounds.right - bounds.left) * fractionX,
                bounds.top + (bounds.bottom - bounds.top) * fractionY,
            ),
            scale,
            Point2(offsetX, offsetY),
        )
    }

    // --- Layout and drawing --------------------------------------------------------------------

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val wasAtDefault = !transformInitialized || isAtDefaultTransform
        val oldVisibleWidth = (oldw - insetRight).coerceAtLeast(1f)
        val oldVisibleHeight = (oldh - insetBottom).coerceAtLeast(1f)
        val worldCenterX = (oldVisibleWidth / 2f - offsetX) / scale
        val worldCenterY = (oldVisibleHeight / 2f - offsetY) / scale
        calculateDefaultTransform(w, h)
        if (wasAtDefault) {
            scale = defaultScale
            offsetX = defaultOffsetX
            offsetY = defaultOffsetY
        } else {
            offsetX = visibleWidth / 2f - worldCenterX * scale
            offsetY = visibleHeight / 2f - worldCenterY * scale
        }
        transformInitialized = true
        updateMinimapBounds()
        updateScreenDirectionBounds()
        onTransformChanged(force = true)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drewScreenLight = false
        canvas.drawColor(colorBg)
        if (!transformInitialized) return

        canvas.withSave {
            concat(worldMatrix)
            drawRoom(this)
            for (index in seats.indices) drawSeat(this, seats[index])
            highlightSeat?.let { seat ->
                save()
                translate(seat.bounds.left, seat.bounds.top)
                seatRenderer.drawHighlightRing(this, seat.type, (highlightAlpha * 255).toInt())
                restore()
            }
        }
        if (screenDirectionAlpha > 0f) drawScreenDirection(canvas)
        if (isMinimapVisible) drawMinimap(canvas)
    }

    private fun drawScreenDirection(canvas: Canvas) {
        val horizontalPadding = DIRECTION_PADDING_DP * density
        val gap = DIRECTION_GAP_DP * density
        val iconWidth = debugScreenDirectionIconBounds.width()
        val iconHeight = debugScreenDirectionIconBounds.height()
        val left = screenDirectionRect.left
        fillPaint.color = colorRaised
        fillPaint.alpha = (screenDirectionAlpha * 255).toInt()
        canvas.drawRoundRect(screenDirectionRect, 12f * density, 12f * density, fillPaint)
        strokePaint.color = colorBorderSubtle
        strokePaint.alpha = fillPaint.alpha
        strokePaint.strokeWidth = resources.getDimension(R.dimen.stroke_hairline)
        canvas.drawRoundRect(screenDirectionRect, 12f * density, 12f * density, strokePaint)
        canvas.withSave {
            translate(left + horizontalPadding, screenDirectionRect.centerY() - iconHeight / 2f)
            screenDirectionIconPaint.alpha = fillPaint.alpha
            drawPath(screenDirectionIcon, screenDirectionIconPaint)
        }
        screenDirectionTextPaint.alpha = fillPaint.alpha
        canvas.drawText(
            screenLabel,
            left + horizontalPadding + iconWidth + gap,
            screenDirectionRect.centerY() -
                (screenDirectionTextPaint.ascent() + screenDirectionTextPaint.descent()) / 2f,
            screenDirectionTextPaint,
        )
        screenDirectionTextPaint.alpha = 255
        fillPaint.alpha = 255
        strokePaint.alpha = 255
    }

    private fun drawRoom(canvas: Canvas) {
        fillPaint.color = colorSunken
        canvas.drawRoundRect(roomBounds, ROOM_RADIUS, ROOM_RADIUS, fillPaint)

        if (isDarkTheme) {
            canvas.drawPath(screenLightPath, screenLightPaint)
            drewScreenLight = true
        }
        fillPaint.color = colorRaised
        canvas.drawRoundRect(vipZoneRect, ZONE_RADIUS, ZONE_RADIUS, fillPaint)
        canvas.drawRoundRect(coupleZoneRect, ZONE_RADIUS, ZONE_RADIUS, fillPaint)
        canvas.drawPath(floorStepPath, floorStepPaint)

        canvas.drawPath(screenPath, screenPaint)
        canvas.drawText(screenLabel, SCREEN_CENTER, SCREEN_LABEL_BASELINE, mapLabelPaint)
        canvas.drawText(
            standardLabel,
            SCREEN_CENTER,
            CinemaLayoutGenerator.REGULAR_TOP - STANDARD_LABEL_GAP,
            mapLabelPaint,
        )
        canvas.drawText(
            vipLabel,
            SCREEN_CENTER,
            CinemaLayoutGenerator.VIP_ZONE_TOP + ZONE_LABEL_OFFSET,
            mapLabelPaint,
        )
        canvas.drawText(
            coupleLabel,
            SCREEN_CENTER,
            CinemaLayoutGenerator.COUPLE_ZONE_TOP + ZONE_LABEL_OFFSET,
            mapLabelPaint,
        )

        for (index in rowLabels.indices) {
            val baseline = rowCenters[index] + 4f
            mapLabelPaint.alpha = rowLabelAlpha(rowLabels[index])
            canvas.drawText(rowLabels[index], ROW_LABEL_LEFT, baseline, mapLabelPaint)
            canvas.drawText(rowLabels[index], ROW_LABEL_RIGHT, baseline, mapLabelPaint)
        }
        mapLabelPaint.alpha = 255
    }

    private fun drawSeat(canvas: Canvas, seat: Seat) {
        val alpha = seatAlpha(seat)
        val bounds = seat.bounds
        val state = renderStateFor(seat, seat.id in selectedIds)
        // Detail level is decided once for the whole map (by the regular seat size), so couple
        // pills never show numbers that are too small to read while the other seats show none.
        val label = if (showSeatLabels) seat.id else null
        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        if (seat.id == pressedSeatId) {
            canvas.scale(
                PRESSED_SCALE,
                PRESSED_SCALE,
                (bounds.right - bounds.left) / 2f,
                (bounds.bottom - bounds.top) / 2f,
            )
        }
        if (selectionProgress < 1f && seat.id in changedSelectionIds) {
            // Crossfade between the previous and the new state; no scale animation.
            val previousState = renderStateFor(seat, seat.id in previousSelectedIds)
            val previousAlpha = (alpha * (1f - selectionProgress)).toInt()
            seatRenderer.drawSeat(canvas, seat.type, previousState, previousAlpha, label)
            seatRenderer.drawSeat(canvas, seat.type, state, (alpha * selectionProgress).toInt(), label)
        } else {
            seatRenderer.drawSeat(canvas, seat.type, state, alpha, label)
        }
        if (state == SeatRenderState.SELECTED) {
            val ringProgress = if (seat.id in changedSelectionIds) selectionProgress else 1f
            seatRenderer.drawHighlightRing(
                canvas,
                seat.type,
                (alpha / 255f * SELECTED_RING_ALPHA * ringProgress).toInt(),
            )
        }
        canvas.restore()
    }

    private val showSeatLabels: Boolean
        get() = seatRenderer.regularWidth * scale / density >= LABEL_DETAIL_THRESHOLD_DP

    private fun seatAlpha(seat: Seat): Int {
        val target = filteredSeatAlpha(seat.matches(filter), isDarkTheme)
        if (filterProgress >= 1f) return target
        val previous = filteredSeatAlpha(seat.matches(previousFilter), isDarkTheme)
        return (previous + (target - previous) * filterProgress).toInt()
    }

    private fun rowLabelAlpha(row: String): Int {
        val target = filteredSeatAlpha(rowMatchesFilter(row, filter), isDarkTheme)
        if (filterProgress >= 1f) return target
        val previous = filteredSeatAlpha(rowMatchesFilter(row, previousFilter), isDarkTheme)
        return (previous + (target - previous) * filterProgress).toInt()
    }

    private fun rowMatchesFilter(row: String, candidateFilter: SeatFilter): Boolean {
        for (index in seats.indices) {
            val seat = seats[index]
            if (seat.row == row && seat.matches(candidateFilter)) return true
        }
        return false
    }

    private fun drawMinimap(canvas: Canvas) {
        val radius = MINIMAP_RADIUS_DP * density
        val shadowOffset = resources.getDimension(R.dimen.elevation_level_1) / 2f
        canvas.drawRoundRect(
            minimapRect.left,
            minimapRect.top + shadowOffset,
            minimapRect.right,
            minimapRect.bottom + shadowOffset,
            radius,
            radius,
            minimapShadowPaint,
        )
        fillPaint.color = colorRaised
        canvas.drawRoundRect(minimapRect, radius, radius, fillPaint)

        val inset = 8f * density
        val contentLeft = minimapRect.left + inset
        val contentTop = minimapRect.top + inset
        val miniScale = (minimapRect.width() - inset * 2f) / roomBounds.width()
        canvas.withSave {
            clipRect(minimapRect)
            translate(contentLeft, contentTop)
            scale(miniScale, miniScale)
            drawPath(screenPath, screenPaint)
            for (index in seats.indices) {
                val seat = seats[index]
                save()
                translate(seat.bounds.left, seat.bounds.top)
                seatRenderer.drawSeat(
                    this,
                    seat.type,
                    renderStateFor(seat, seat.id in selectedIds),
                    seatAlpha(seat),
                )
                restore()
            }
        }

        strokePaint.color = colorBorderSubtle
        strokePaint.strokeWidth = 1f * density
        canvas.drawRoundRect(minimapRect, radius, radius, strokePaint)

        val worldLeft = (-offsetX / scale).coerceIn(0f, roomBounds.right)
        val worldTop = (-offsetY / scale).coerceIn(0f, roomBounds.bottom)
        val worldRight = ((visibleWidth - offsetX) / scale).coerceIn(0f, roomBounds.right)
        val worldBottom = ((visibleHeight - offsetY) / scale).coerceIn(0f, roomBounds.bottom)
        minimapViewport.set(
            contentLeft + worldLeft * miniScale,
            contentTop + worldTop * miniScale,
            contentLeft + worldRight * miniScale,
            contentTop + worldBottom * miniScale,
        )
        strokePaint.color = colorAccent
        strokePaint.strokeWidth = 2f * density
        canvas.drawRect(minimapViewport, strokePaint)
    }

    private fun renderStateFor(seat: Seat, isSelected: Boolean): SeatRenderState = when {
        isSelected -> SeatRenderState.SELECTED
        seat.status == SeatStatus.BOOKED -> SeatRenderState.BOOKED
        seat.status == SeatStatus.LOCKED -> SeatRenderState.LOCKED
        else -> SeatRenderState.AVAILABLE
    }

    // --- Transform helpers ---------------------------------------------------------------------

    private val visibleWidth: Float
        get() = (width - insetRight).coerceAtLeast(1f)

    private val visibleHeight: Float
        get() = (height - insetBottom).coerceAtLeast(1f)

    /** The minimap appears whenever part of the room is out of view. */
    private val isMinimapVisible: Boolean
        get() = transformInitialized &&
            (!isAtDefaultTransform || roomBounds.height() * scale > visibleHeight ||
                roomBounds.width() * scale > visibleWidth)

    private val animationsEnabled: Boolean
        get() = ValueAnimator.areAnimatorsEnabled()

    private val isScreenDirectionInteractive: Boolean
        get() = screenDirectionAlpha > 0.5f

    private fun findSeatAt(screenX: Float, screenY: Float): Seat? {
        val world = CoordinateMath.screenToWorld(
            screen = Point2(screenX, screenY),
            scale = scale,
            offset = Point2(offsetX, offsetY),
        )
        val tolerance = TOUCH_SLOP_DP * density / scale
        return SeatHitTester.findSeat(seats, world.x, world.y, tolerance)
    }

    private fun activateSeat(seat: Seat) {
        if (shouldZoomBeforeSelection) {
            focusOnSeat(seat.id)
            onOverviewSeatFocused?.invoke(seat)
        } else {
            onSeatTapped?.invoke(seat)
        }
        clearPressed()
    }

    private fun calculateDefaultTransform(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val usableWidth = (w - insetRight).coerceAtLeast(w * 0.4f)
        val usableHeight = (h - insetBottom).coerceAtLeast(h * 0.4f)
        val viewportInset = VIEWPORT_PADDING_DP * density
        val availableWidth = (usableWidth - viewportInset * 2f).coerceAtLeast(1f)
        val availableHeight = (usableHeight - viewportInset * 2f).coerceAtLeast(1f)
        val fitAllScale = min(
            availableWidth / roomBounds.width(),
            availableHeight / roomBounds.height(),
        )
        // Landscape is short: fitting the whole room makes seats tiny. Instead fit the room
        // width between side margins (room for the minimap on the left, controls on the right),
        // start at the screen and let the user pan down. The minimap shows where they are.
        defaultScale = if (isLandscape) {
            val sideReserve = LANDSCAPE_SIDE_RESERVE_DP * density
            maxOf(fitAllScale, (usableWidth - sideReserve * 2f) / roomBounds.width())
        } else {
            fitAllScale
        }
        minScale = fitAllScale * 0.82f
        maxScale = fitAllScale * 4.2f
        defaultOffsetX = usableWidth / 2f - roomBounds.centerX() * defaultScale
        defaultOffsetY = clampedOffsetY(defaultScale, 0f, usableHeight)
    }

    /** Bounded pan: the room can never be dragged out of the visible viewport. */
    private fun clampedOffsetX(forScale: Float, x: Float): Float {
        val scaledWidth = roomBounds.width() * forScale
        return if (scaledWidth <= visibleWidth) {
            visibleWidth / 2f - roomBounds.centerX() * forScale
        } else {
            x.coerceIn(visibleWidth - roomBounds.right * forScale, -roomBounds.left * forScale)
        }
    }

    /**
     * Vertically the room is top-aligned (screen first) when it fits, so spare height ends up
     * between the room and the sheet instead of above the screen line.
     */
    private fun clampedOffsetY(forScale: Float, y: Float, viewport: Float = visibleHeight): Float {
        val scaledHeight = roomBounds.height() * forScale
        val padding = VIEWPORT_PADDING_DP * density
        return if (scaledHeight + padding * 2f <= viewport) {
            padding - roomBounds.top * forScale
        } else if (scaledHeight <= viewport) {
            viewport / 2f - roomBounds.centerY() * forScale
        } else {
            y.coerceIn(viewport - roomBounds.bottom * forScale, -roomBounds.top * forScale)
        }
    }

    private fun onTransformChanged(force: Boolean = false) {
        offsetX = clampedOffsetX(scale, offsetX)
        offsetY = clampedOffsetY(scale, offsetY)
        worldMatrix.setScale(scale, scale)
        worldMatrix.postTranslate(offsetX, offsetY)
        updateScreenDirection()
        notifyTransformState(force)
        invalidate()
    }

    private fun updateScreenDirection() {
        val shouldShow = CoordinateMath.isAboveViewport(SCREEN_BASELINE, scale, offsetY)
        if (shouldShow == screenDirectionShown) return
        screenDirectionShown = shouldShow
        val target = if (shouldShow) 1f else 0f
        screenDirectionAnimator.cancel()
        if (animationsEnabled) {
            screenDirectionAnimator.setFloatValues(screenDirectionAlpha, target)
            screenDirectionAnimator.start()
        } else {
            screenDirectionAlpha = target
        }
    }

    private fun zoomBy(factor: Float) {
        onTransformInteractionStarted?.invoke()
        val running = cameraSpring.isRunning
        val baseScale = if (running) cameraTargetScale else scale
        val baseX = if (running) cameraTargetX else offsetX
        val baseY = if (running) cameraTargetY else offsetY
        val targetScale = (baseScale * factor).coerceIn(minScale, maxScale)
        val focus = Point2(visibleWidth / 2f, visibleHeight / 2f)
        val target = CoordinateMath.offsetAfterZoom(focus, baseScale, targetScale, Point2(baseX, baseY))
        animateCameraTo(targetScale, target.x, target.y)
    }

    private fun animateCameraTo(
        targetScale: Float,
        targetX: Float,
        targetY: Float,
        highlight: Seat? = null,
    ) {
        cancelCamera()
        cameraTargetScale = targetScale
        cameraTargetX = clampedOffsetX(targetScale, targetX)
        cameraTargetY = clampedOffsetY(targetScale, targetY)
        if (!animationsEnabled || !isAttachedToWindow) {
            applyCameraTarget()
            return
        }
        cameraStartScale = scale
        cameraStartX = offsetX
        cameraStartY = offsetY
        pendingHighlightSeat = highlight
        cameraHolder.value = 0f
        cameraSpring.setStartValue(0f)
        cameraSpring.animateToFinalPosition(1f)
    }

    private fun applyCameraTarget() {
        scale = cameraTargetScale
        offsetX = cameraTargetX
        offsetY = cameraTargetY
        onTransformChanged(force = true)
        accessibilityHelper.invalidateRoot()
    }

    private fun applyCameraProgress(progress: Float) {
        scale = cameraStartScale + (cameraTargetScale - cameraStartScale) * progress
        offsetX = cameraStartX + (cameraTargetX - cameraStartX) * progress
        offsetY = cameraStartY + (cameraTargetY - cameraStartY) * progress
        onTransformChanged()
    }

    /** Any touch cancels a running camera spring, leaving the camera where it is. */
    private fun cancelCamera() {
        if (cameraSpring.isRunning) cameraSpring.cancel()
    }

    private fun startHighlight(seat: Seat) {
        if (!animationsEnabled) return
        highlightSeat = seat
        highlightAlpha = 1f
        highlightAnimator.cancel()
        highlightAnimator.start()
    }

    private fun clearPressed() {
        if (pressedSeatId != null) {
            pressedSeatId = null
            invalidate()
        }
    }

    private fun notifyTransformState(force: Boolean = false) {
        if (!transformInitialized) return
        val transformed = !isAtDefaultTransform
        if (force || lastReportedTransformState != transformed) {
            lastReportedTransformState = transformed
            onTransformStateChanged?.invoke(transformed)
        }
        val overviewOrWider = isOverviewOrWider
        if (force || lastReportedOverviewOrWider != overviewOrWider) {
            lastReportedOverviewOrWider = overviewOrWider
            onOverviewOrWiderChanged?.invoke(overviewOrWider)
        }
    }

    private fun updateMinimapBounds() {
        val left = 12f * density
        val top = 12f * density
        val miniWidth = 96f * density
        val miniHeight = miniWidth * roomBounds.height() / roomBounds.width()
        minimapRect.set(left, top, left + miniWidth, top + miniHeight)
    }

    private fun updateScreenDirectionBounds() {
        val horizontalPadding = DIRECTION_PADDING_DP * density
        val gap = DIRECTION_GAP_DP * density
        val width = horizontalPadding * 2f + debugScreenDirectionIconBounds.width() + gap +
            screenDirectionTextPaint.measureText(screenLabel)
        val height = 32f * density
        val edge = 8f * density
        var left = (visibleWidth - width) / 2f
        val centeredRight = left + width
        if (centeredRight > minimapRect.left && left < minimapRect.right + edge) {
            left = (minimapRect.right + edge).coerceAtMost(visibleWidth - width - edge)
        }
        val finalLeft = left.coerceAtLeast(edge)
        screenDirectionRect.set(finalLeft, edge, finalLeft + width, edge + height)
        accessibilityHelper.invalidateRoot()
    }

    // --- Input and lifecycle -------------------------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(event.actionMasked != MotionEvent.ACTION_UP)
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            clearPressed()
            parent?.requestDisallowInterceptTouchEvent(false)
            accessibilityHelper.invalidateRoot()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean =
        accessibilityHelper.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        accessibilityHelper.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        accessibilityHelper.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
    }

    override fun onDetachedFromWindow() {
        cameraSpring.cancel()
        filterAnimator.cancel()
        selectionAnimator.cancel()
        highlightAnimator.cancel()
        filterProgress = 1f
        selectionProgress = 1f
        super.onDetachedFromWindow()
    }

    /** TalkBack: one virtual node per seat (id, type, status, price, selected or not). */
    private inner class SeatAccessibilityHelper : ExploreByTouchHelper(this@CinemaMapView) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            if (isScreenDirectionInteractive && screenDirectionRect.contains(x, y)) {
                return SCREEN_DIRECTION_VIRTUAL_ID
            }
            val seat = findSeatAt(x, y) ?: return INVALID_ID
            return seats.indexOf(seat)
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            if (isScreenDirectionInteractive) virtualViewIds.add(SCREEN_DIRECTION_VIRTUAL_ID)
            for (index in seats.indices) {
                if (screenBoundsOf(seats[index], a11yRect)) virtualViewIds.add(index)
            }
        }

        override fun onPopulateNodeForVirtualView(
            virtualViewId: Int,
            node: AccessibilityNodeInfoCompat,
        ) {
            if (virtualViewId == SCREEN_DIRECTION_VIRTUAL_ID) {
                screenDirectionRect.roundOut(a11yRect)
                @Suppress("DEPRECATION")
                node.setBoundsInParent(a11yRect)
                node.contentDescription = context.getString(R.string.screen_direction_a11y)
                node.className = android.widget.Button::class.java.name
                node.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
                return
            }
            val seat = seats.getOrNull(virtualViewId)
            if (seat == null || !screenBoundsOf(seat, a11yRect)) a11yRect.set(0, 0, 1, 1)
            @Suppress("DEPRECATION")
            node.setBoundsInParent(a11yRect)
            if (seat == null) {
                node.contentDescription = ""
                return
            }
            node.contentDescription = describe(seat)
            node.className = SEAT_CLASS_NAME
            node.isSelected = seat.id in selectedIds
            node.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
        }

        override fun onPerformActionForVirtualView(
            virtualViewId: Int,
            action: Int,
            arguments: Bundle?,
        ): Boolean {
            if (virtualViewId == SCREEN_DIRECTION_VIRTUAL_ID) {
                if (action != AccessibilityNodeInfoCompat.ACTION_CLICK) return false
                revealScreen()
                invalidateVirtualView(virtualViewId)
                return true
            }
            val seat = seats.getOrNull(virtualViewId) ?: return false
            if (action != AccessibilityNodeInfoCompat.ACTION_CLICK) return false
            onSeatTapped?.invoke(seat)
            invalidateVirtualView(virtualViewId)
            return true
        }

        private fun describe(seat: Seat): String {
            val price = PriceFormat.vnd(seat.type.price)
            val base = if (seat.id in selectedIds) {
                context.getString(R.string.seat_a11y_selected, seat.spokenId, seat.type.label, price)
            } else {
                context.getString(
                    R.string.seat_a11y,
                    seat.spokenId,
                    seat.type.label,
                    seat.status.label,
                    price,
                )
            }
            return if (seat.matches(filter)) {
                base
            } else {
                base + context.getString(R.string.seat_a11y_filtered)
            }
        }

        private fun screenBoundsOf(seat: Seat, out: Rect): Boolean {
            out.set(
                (seat.bounds.left * scale + offsetX).toInt(),
                (seat.bounds.top * scale + offsetY).toInt(),
                (seat.bounds.right * scale + offsetX).toInt(),
                (seat.bounds.bottom * scale + offsetY).toInt(),
            )
            return out.intersect(0, 0, width, height) && !out.isEmpty
        }
    }

    private companion object {
        const val SEAT_CLASS_NAME = "android.widget.Button"
        const val ZONE_LEFT = 20f
        const val ZONE_RIGHT = 620f
        const val ZONE_RADIUS = 16f
        const val ZONE_LABEL_OFFSET = 18f
        const val STANDARD_LABEL_GAP = 8f
        const val SCREEN_LEFT = 99f
        const val SCREEN_CENTER = 320f
        const val SCREEN_RIGHT = 541f
        const val SCREEN_BASELINE = 44f
        private const val SCREEN_REVEAL_Y_DP = 24f
        private const val SCREEN_DIRECTION_VIRTUAL_ID = Int.MAX_VALUE
        private const val SCREEN_LIGHT_BOTTOM = 288f
        private const val SCREEN_LIGHT_SIDE_INSET = 16f
        private const val SCREEN_LIGHT_ALPHA = 20
        private const val ROOM_RADIUS = 24f
        private const val FLOOR_STEP_GAP = 12f
        private const val FLOOR_STEP_WIDTH = 1f
        const val SCREEN_CURVE = 16f
        const val SCREEN_LABEL_BASELINE = 68f
        const val ROW_LABEL_LEFT = 30f
        const val ROW_LABEL_RIGHT = 610f
        const val CANVAS_LABEL_SIZE = 12f
        const val TOUCH_SLOP_DP = 8f
        const val MIN_SELECTABLE_SEAT_DP = 22f
        const val LANDSCAPE_SIDE_RESERVE_DP = 176f
        const val MIN_FOCUSED_SEAT_DP = 32f
        const val LABEL_DETAIL_THRESHOLD_DP = 22f
        const val SELECTED_RING_ALPHA = 102
        const val PRESSED_SCALE = 0.94f
        const val VIEWPORT_PADDING_DP = 16f
        const val MINIMAP_RADIUS_DP = 12f
        const val MINIMAP_SHADOW_ALPHA = 128
        const val BUTTON_ZOOM_FACTOR = 1.5f
        const val CAMERA_STIFFNESS = 400f
        const val CAMERA_MIN_VISIBLE_CHANGE = 0.001f
        const val FILTER_FADE_MS = 180L
        const val SELECTION_FADE_MS = 120L
        const val HIGHLIGHT_FADE_MS = 450L
        const val DIRECTION_FADE_MS = 180L
        const val DIRECTION_ICON_SIZE = 16f
        const val DIRECTION_PADDING_DP = 10f
        const val DIRECTION_GAP_DP = 6f
        const val SCALE_EPSILON = 0.001f
        const val OFFSET_EPSILON = 0.75f
    }
}
