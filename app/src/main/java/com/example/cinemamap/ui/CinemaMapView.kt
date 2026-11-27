package com.example.cinemamap.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.core.graphics.withSave
import androidx.core.graphics.ColorUtils
import android.view.accessibility.AccessibilityEvent
import com.example.cinemamap.R
import android.view.animation.DecelerateInterpolator
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.CoordinateMath
import com.example.cinemamap.model.Point2
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatHitTester
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
import com.google.android.material.color.MaterialColors
import kotlin.math.abs
import kotlin.math.min

class CinemaMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onSeatTapped: ((Seat) -> Unit)? = null
    var onOverviewSeatFocused: ((Seat) -> Unit)? = null
    var onTransformInteractionStarted: (() -> Unit)? = null
    var onTransformStateChanged: ((Boolean) -> Unit)? = null

    private var seats: List<Seat> = emptyList()
    private var selectedIds: Set<String> = emptySet()
    private var filter: SeatFilter = SeatFilter.ALL

    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var defaultScale = 1f
    private var defaultOffsetX = 0f
    private var defaultOffsetY = 0f
    private var minScale = 0.5f
    private var maxScale = 4f
    private var transformInitialized = false
    private var transformAnimator: ValueAnimator? = null
    private var lastReportedTransformState: Boolean? = null
    private var rowMarkers: List<Pair<String, Float>> = emptyList()

    private val density = resources.displayMetrics.density
    private val fontScale = resources.configuration.fontScale
    private val reservedBottom = if (
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    ) {
        0f
    } else {
        112f * density
    }
    private val worldMatrix = Matrix()
    private val floorRect = RectF(FLOOR_LEFT, FLOOR_TOP, FLOOR_RIGHT, FLOOR_BOTTOM)
    private val vipZoneRect = RectF(ZONE_LEFT, VIP_ZONE_TOP, ZONE_RIGHT, VIP_ZONE_BOTTOM)
    private val coupleZoneRect = RectF(
        ZONE_LEFT,
        COUPLE_ZONE_TOP,
        ZONE_RIGHT,
        COUPLE_ZONE_BOTTOM,
    )
    private val screenPath = Path().apply {
        moveTo(SCREEN_LEFT, SCREEN_BASELINE)
        quadTo(SCREEN_CENTER, SCREEN_BASELINE - SCREEN_CURVE, SCREEN_RIGHT, SCREEN_BASELINE)
    }
    private val lightPath = Path().apply {
        moveTo(SCREEN_LEFT, SCREEN_BASELINE + 4f)
        lineTo(SCREEN_RIGHT, SCREEN_BASELINE + 4f)
        lineTo(LIGHT_BOTTOM_RIGHT, LIGHT_BOTTOM)
        lineTo(LIGHT_BOTTOM_LEFT, LIGHT_BOTTOM)
        close()
    }
    private val aislePath = Path().apply {
        moveTo(FIRST_AISLE_CENTER, CinemaLayoutGenerator.REGULAR_TOP)
        lineTo(FIRST_AISLE_CENTER, REGULAR_SEATS_BOTTOM)
        moveTo(SECOND_AISLE_CENTER, CinemaLayoutGenerator.REGULAR_TOP)
        lineTo(SECOND_AISLE_CENTER, REGULAR_SEATS_BOTTOM)
        moveTo(COUPLE_AISLE_CENTER, CinemaLayoutGenerator.COUPLE_TOP)
        lineTo(COUPLE_AISLE_CENTER, COUPLE_SEATS_BOTTOM)
        moveTo(ZONE_LEFT, HORIZONTAL_AISLE_CENTER)
        lineTo(ZONE_RIGHT, HORIZONTAL_AISLE_CENTER)
    }
    private val minimapRect = RectF()
    private val minimapViewport = RectF()
    private val isPortrait = resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

    private val colorSurface = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurface,
        0,
    )
    private val colorSurfaceContainerLow = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurfaceContainerLow,
        colorSurface,
    )
    private val colorPrimary = MaterialColors.getColor(
        context,
        androidx.appcompat.R.attr.colorPrimary,
        0,
    )
    private val colorTertiary = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorTertiary,
        colorPrimary,
    )
    private val colorOutlineVariant = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOutlineVariant,
        colorPrimary,
    )
    private val colorOnSurfaceVariant = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOnSurfaceVariant,
        colorPrimary,
    )
    private val colorVip = context.getColor(R.color.seat_vip)
    private val seatRenderer = SeatRenderer(context)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
            0f,
            SCREEN_BASELINE,
            0f,
            LIGHT_BOTTOM,
            ColorUtils.setAlphaComponent(colorPrimary, LIGHT_START_ALPHA),
            ColorUtils.setAlphaComponent(colorPrimary, 0),
            Shader.TileMode.CLAMP,
        )
    }
    private val aislePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = colorOutlineVariant
        strokeWidth = 1f
        pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOnSurfaceVariant
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-condensed",
            android.graphics.Typeface.BOLD,
        )
    }
    private val mapLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOnSurfaceVariant
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.NORMAL,
        )
    }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                transformAnimator?.cancel()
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
                clampOffsets()
                updateWorldMatrix()
                notifyTransformState()
                invalidate()
                return true
            }
        },
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                transformAnimator?.cancel()
                return true
            }

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float,
            ): Boolean {
                if (e2.pointerCount != 1 || scaleDetector.isInProgress) return false
                onTransformInteractionStarted?.invoke()
                offsetX -= distanceX
                offsetY -= distanceY
                clampOffsets()
                updateWorldMatrix()
                notifyTransformState()
                invalidate()
                return true
            }

            // Selection runs on onSingleTapUp (double-tap detection is disabled below) so two
            // quick taps on neighbouring seats are both delivered instead of being merged.
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                performClick()
                if (isPortrait && minimapRect.contains(e.x, e.y)) {
                    resetView()
                    return true
                }
                findSeatAt(e.x, e.y)?.let { seat ->
                    if (shouldZoomBeforeSelection) {
                        focusOnSeat(seat.id)
                        onOverviewSeatFocused?.invoke(seat)
                    } else {
                        onSeatTapped?.invoke(seat)
                    }
                    contentDescription = context.getString(
                        R.string.seat_description,
                        seat.id,
                        seat.type.label,
                        seat.status.label,
                    )
                    sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
                }
                return true
            }
        },
    ).apply { setOnDoubleTapListener(null) }

    fun submitState(
        seats: List<Seat>,
        selectedIds: Set<String>,
        filter: SeatFilter,
    ) {
        if (this.seats !== seats) {
            rowMarkers = seats
                .groupBy(Seat::row)
                .map { (row, rowSeats) -> row to rowSeats.first().bounds.centerY }
        }
        this.seats = seats
        this.selectedIds = selectedIds
        this.filter = filter
        invalidate()
    }

    fun resetView() {
        animateTransformTo(defaultScale, defaultOffsetX, defaultOffsetY)
    }

    internal val currentSeatWidthDp: Float
        get() = CinemaLayoutGenerator.REGULAR_SEAT_WIDTH * scale / density

    internal val shouldZoomBeforeSelection: Boolean
        get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            currentSeatWidthDp < MIN_SELECTABLE_SEAT_DP

    internal val canPanVertically: Boolean
        get() = CinemaLayoutGenerator.WORLD_HEIGHT * scale >
            (height - reservedBottom).coerceAtLeast(1f)

    internal val isAtDefaultTransform: Boolean
        get() = transformInitialized &&
            abs(scale - defaultScale) < SCALE_EPSILON &&
            abs(offsetX - defaultOffsetX) < OFFSET_EPSILON &&
            abs(offsetY - defaultOffsetY) < OFFSET_EPSILON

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

    fun focusOnSeat(seatId: String) {
        val seat = seats.firstOrNull { it.id == seatId } ?: return
        onTransformInteractionStarted?.invoke()
        val selectableScale = MIN_FOCUSED_SEAT_DP * density /
            CinemaLayoutGenerator.REGULAR_SEAT_WIDTH
        val targetScale = maxOf(defaultScale * 2.1f, selectableScale)
            .coerceIn(minScale, maxScale)
        val usableHeight = (height - reservedBottom).coerceAtLeast(1f)
        val targetOffsetX = width / 2f - seat.bounds.centerX * targetScale
        val targetOffsetY = usableHeight / 2f - seat.bounds.centerY * targetScale
        animateTransformTo(targetScale, targetOffsetX, targetOffsetY)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateDefaultTransform(w, h)
        scale = defaultScale
        offsetX = defaultOffsetX
        offsetY = defaultOffsetY
        transformInitialized = true
        updateWorldMatrix()
        updateMinimapBounds()
        notifyTransformState(force = true)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(colorSurface)
        if (!transformInitialized) return

        canvas.withSave {
            concat(worldMatrix)
            drawRoom(this)
            seats.forEach { seat -> drawSeat(this, seat) }
        }
        if (isPortrait || !isAtDefaultTransform) drawMinimap(canvas)
    }

    private fun drawRoom(canvas: Canvas) {
        fillPaint.color = colorSurfaceContainerLow
        canvas.drawRoundRect(floorRect, 24f, 24f, fillPaint)

        canvas.drawPath(lightPath, lightPaint)

        fillPaint.color = colorVip
        fillPaint.alpha = ZONE_ALPHA
        canvas.drawRoundRect(vipZoneRect, 12f, 12f, fillPaint)
        fillPaint.color = colorTertiary
        canvas.drawRoundRect(coupleZoneRect, 12f, 12f, fillPaint)
        fillPaint.alpha = 255

        canvas.drawPath(aislePath, aislePaint)

        strokePaint.color = colorPrimary
        strokePaint.strokeWidth = 4f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawPath(screenPath, strokePaint)
        strokePaint.strokeCap = Paint.Cap.BUTT

        mapLabelPaint.textSize = 10f * fontScale
        mapLabelPaint.letterSpacing = 0.2f
        canvas.drawText(SCREEN_LABEL, SCREEN_CENTER, SCREEN_LABEL_BASELINE, mapLabelPaint)
        mapLabelPaint.letterSpacing = 0f

        mapLabelPaint.textSize = 11f * fontScale
        rowMarkers.forEach { (row, centerY) ->
            canvas.drawText(row, ROW_LABEL_LEFT, centerY + 4f, mapLabelPaint)
            canvas.drawText(row, ROW_LABEL_RIGHT, centerY + 4f, mapLabelPaint)
        }

        mapLabelPaint.textSize = 11f * fontScale
        mapLabelPaint.letterSpacing = 0.08f
        canvas.drawText(VIP_LABEL, SCREEN_CENTER, VIP_LABEL_BASELINE, mapLabelPaint)
        canvas.drawText(COUPLE_LABEL, SCREEN_CENTER, COUPLE_LABEL_BASELINE, mapLabelPaint)
        mapLabelPaint.letterSpacing = 0f
    }

    private fun drawSeat(canvas: Canvas, seat: Seat) {
        val isSelected = seat.id in selectedIds
        val matchesFilter = seat.matches(filter)
        val alpha = if (matchesFilter) 255 else FILTERED_ALPHA
        val bounds = seat.bounds
        val renderState = renderStateFor(seat, isSelected)
        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        seatRenderer.drawSeat(canvas, seat.type, renderState, alpha)
        canvas.restore()

        if (seatRenderer.seatWidth(seat.type) * scale / density >= LABEL_DETAIL_THRESHOLD_DP) {
            textPaint.color = seatRenderer.labelColor(renderState)
            textPaint.alpha = alpha
            textPaint.textSize = if (seat.type == SeatType.COUPLE) 10f else 9f
            canvas.drawText(seat.id, bounds.centerX, bounds.centerY + 3f, textPaint)
            textPaint.alpha = 255
        }
    }

    private fun drawMinimap(canvas: Canvas) {
        fillPaint.color = colorSurfaceContainerLow
        fillPaint.alpha = 245
        canvas.drawRoundRect(minimapRect, 14f * density, 14f * density, fillPaint)
        fillPaint.alpha = 255

        val inset = 7f * density
        val contentLeft = minimapRect.left + inset
        val contentTop = minimapRect.top + inset
        val contentWidth = minimapRect.width() - inset * 2f
        val miniScale = contentWidth / CinemaLayoutGenerator.WORLD_WIDTH
        canvas.withSave {
            clipRect(minimapRect)
            translate(contentLeft, contentTop)
            scale(miniScale, miniScale)
            strokePaint.color = colorPrimary
            strokePaint.strokeWidth = 4f
            drawPath(screenPath, strokePaint)
            seats.forEach { seat ->
                val isSelected = seat.id in selectedIds
                val bounds = seat.bounds
                save()
                translate(bounds.left, bounds.top)
                seatRenderer.drawSeat(
                    this,
                    seat.type,
                    renderStateFor(seat, isSelected),
                    if (seat.matches(filter)) 255 else FILTERED_ALPHA,
                )
                restore()
            }
        }

        strokePaint.color = colorOutlineVariant
        strokePaint.strokeWidth = 1f * density
        canvas.drawRoundRect(minimapRect, 14f * density, 14f * density, strokePaint)

        val usableHeight = (height - reservedBottom).coerceAtLeast(1f)
        val worldLeft = (-offsetX / scale).coerceIn(0f, CinemaLayoutGenerator.WORLD_WIDTH)
        val worldTop = (-offsetY / scale).coerceIn(0f, CinemaLayoutGenerator.WORLD_HEIGHT)
        val worldRight = ((width - offsetX) / scale)
            .coerceIn(0f, CinemaLayoutGenerator.WORLD_WIDTH)
        val worldBottom = ((usableHeight - offsetY) / scale)
            .coerceIn(0f, CinemaLayoutGenerator.WORLD_HEIGHT)
        minimapViewport.set(
            contentLeft + worldLeft * miniScale,
            contentTop + worldTop * miniScale,
            contentLeft + worldRight * miniScale,
            contentTop + worldBottom * miniScale,
        )
        strokePaint.color = colorPrimary
        strokePaint.strokeWidth = 2f * density
        canvas.drawRect(minimapViewport, strokePaint)
    }

    private fun renderStateFor(seat: Seat, isSelected: Boolean): SeatRenderState = when {
        isSelected -> SeatRenderState.SELECTED
        seat.status == SeatStatus.BOOKED -> SeatRenderState.BOOKED
        seat.status == SeatStatus.LOCKED -> SeatRenderState.LOCKED
        else -> SeatRenderState.AVAILABLE
    }

    private fun findSeatAt(screenX: Float, screenY: Float): Seat? {
        val world = CoordinateMath.screenToWorld(
            screen = Point2(screenX, screenY),
            scale = scale,
            offset = Point2(offsetX, offsetY),
        )
        val tolerance = TOUCH_SLOP_DP * density / scale
        return SeatHitTester.findSeat(seats, world.x, world.y, tolerance)
    }

    private fun calculateDefaultTransform(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val usableHeight = (h - reservedBottom).coerceAtLeast(h * 0.55f)
        val viewportInset = 16f * density
        val availableWidth = (w - viewportInset * 2f).coerceAtLeast(1f)
        val availableHeight = (usableHeight - viewportInset * 2f).coerceAtLeast(1f)
        val overviewScale = min(
            availableWidth / floorRect.width(),
            availableHeight / floorRect.height(),
        )

        defaultScale = overviewScale
        minScale = defaultScale * 0.82f
        maxScale = defaultScale * 4.2f
        defaultOffsetX = w / 2f - floorRect.centerX() * defaultScale
        defaultOffsetY = usableHeight / 2f - floorRect.centerY() * defaultScale
    }

    private fun clampOffsets() {
        val usableHeight = (height - reservedBottom).coerceAtLeast(1f)
        val scaledWidth = floorRect.width() * scale
        val scaledHeight = floorRect.height() * scale

        offsetX = if (scaledWidth <= width) {
            width / 2f - floorRect.centerX() * scale
        } else {
            offsetX.coerceIn(
                width - floorRect.right * scale,
                -floorRect.left * scale,
            )
        }

        offsetY = if (scaledHeight <= usableHeight) {
            usableHeight / 2f - floorRect.centerY() * scale
        } else {
            offsetY.coerceIn(
                usableHeight - floorRect.bottom * scale,
                -floorRect.top * scale,
            )
        }
    }

    private fun animateTransformTo(targetScale: Float, targetX: Float, targetY: Float) {
        transformAnimator?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            scale = targetScale
            offsetX = targetX
            offsetY = targetY
            clampOffsets()
            updateWorldMatrix()
            notifyTransformState(force = true)
            invalidate()
            return
        }
        val startScale = scale
        val startX = offsetX
        val startY = offsetY

        transformAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 360L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val progress = animator.animatedValue as Float
                scale = startScale + (targetScale - startScale) * progress
                offsetX = startX + (targetX - startX) * progress
                offsetY = startY + (targetY - startY) * progress
                clampOffsets()
                updateWorldMatrix()
                notifyTransformState()
                invalidate()
            }
            start()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(event.actionMasked != MotionEvent.ACTION_UP)
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        transformAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun notifyTransformState(force: Boolean = false) {
        if (!transformInitialized) return
        val transformed = !isAtDefaultTransform
        if (force || lastReportedTransformState != transformed) {
            lastReportedTransformState = transformed
            onTransformStateChanged?.invoke(transformed)
        }
    }

    private fun updateWorldMatrix() {
        worldMatrix.reset()
        worldMatrix.setScale(scale, scale)
        worldMatrix.postTranslate(offsetX, offsetY)
    }

    private fun updateMinimapBounds() {
        val left = 12f * density
        val top = 12f * density
        val miniWidth = 112f * density
        val miniHeight = miniWidth * CinemaLayoutGenerator.WORLD_HEIGHT /
            CinemaLayoutGenerator.WORLD_WIDTH
        minimapRect.set(left, top, left + miniWidth, top + miniHeight)
    }

    private companion object {
        const val FLOOR_LEFT = 8f
        const val FLOOR_TOP = 8f
        const val FLOOR_RIGHT = 632f
        const val FLOOR_BOTTOM = 634f
        const val ZONE_LEFT = 20f
        const val ZONE_RIGHT = 620f
        const val VIP_ZONE_TOP = 272f
        const val VIP_ZONE_BOTTOM = 470f
        const val COUPLE_ZONE_TOP = 464f
        const val COUPLE_ZONE_BOTTOM = 630f
        const val SCREEN_LEFT = 99f
        const val SCREEN_CENTER = 320f
        const val SCREEN_RIGHT = 541f
        const val SCREEN_BASELINE = 44f
        const val SCREEN_CURVE = 16f
        const val SCREEN_LABEL_BASELINE = 72f
        const val LIGHT_BOTTOM_LEFT = 44f
        const val LIGHT_BOTTOM_RIGHT = 596f
        const val LIGHT_BOTTOM = 188f
        const val ROW_LABEL_LEFT = 24f
        const val ROW_LABEL_RIGHT = 616f
        const val FIRST_AISLE_CENTER = 223f
        const val SECOND_AISLE_CENTER = 417f
        const val COUPLE_AISLE_CENTER = 325f
        const val REGULAR_SEATS_BOTTOM = 454f
        const val COUPLE_SEATS_BOTTOM = 618f
        const val HORIZONTAL_AISLE_CENTER = 471f
        const val VIP_LABEL_BASELINE = 284f
        const val COUPLE_LABEL_BASELINE = 480f
        const val SCREEN_LABEL = "M À N H Ì N H"
        const val VIP_LABEL = "VIP"
        const val COUPLE_LABEL = "GHẾ ĐÔI"
        const val LIGHT_START_ALPHA = 36
        const val ZONE_ALPHA = 20
        const val TOUCH_SLOP_DP = 8f
        const val MIN_SELECTABLE_SEAT_DP = 28f
        const val MIN_FOCUSED_SEAT_DP = 32f
        const val LABEL_DETAIL_THRESHOLD_DP = 22f
        const val FILTERED_ALPHA = 64
        const val SCALE_EPSILON = 0.001f
        const val OFFSET_EPSILON = 0.75f
    }
}
