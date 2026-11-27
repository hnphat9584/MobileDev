package com.example.cinemamap.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.core.graphics.withSave
import android.view.accessibility.AccessibilityEvent
import com.example.cinemamap.R
import android.view.animation.DecelerateInterpolator
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.CoordinateMath
import com.example.cinemamap.model.Point2
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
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
    private val reservedBottom = if (
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    ) {
        0f
    } else {
        106f * density
    }
    private val seatRect = RectF()
    private val seatPath = Path()
    private val foldPath = Path()
    private val screenPath = Path()
    private val minimapRect = RectF()
    private val minimapViewport = RectF()
    private val isPortrait = resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

    private val colorBackground = context.getColor(R.color.map_background)
    private val colorRoom = context.getColor(R.color.map_room)
    private val colorScreen = context.getColor(R.color.map_screen)
    private val colorText = context.getColor(R.color.map_text)
    private val colorSeatLabel = context.getColor(R.color.map_seat_label)
    private val colorSelectedLabel = context.getColor(R.color.map_selected_label)
    private val colorLockedLabel = context.getColor(R.color.map_locked_label)
    private val colorAisle = context.getColor(R.color.map_aisle)
    private val colorStandard = context.getColor(R.color.seat_standard)
    private val colorVip = context.getColor(R.color.seat_vip)
    private val colorCouple = context.getColor(R.color.seat_couple)
    private val colorBooked = context.getColor(R.color.seat_booked)
    private val colorLocked = context.getColor(R.color.seat_locked)
    private val colorSelected = context.getColor(R.color.seat_selected)
    private val colorSelectedBorder = context.getColor(R.color.seat_selected_border)
    private val colorLockedBorder = context.getColor(R.color.seat_locked_border)
    private val colorSeatBorder = context.getColor(R.color.seat_border)
    private val colorVipLabel = context.getColor(R.color.seat_vip_label)
    private val colorCoupleLabel = context.getColor(R.color.seat_couple_label)
    private val colorPattern = context.getColor(R.color.seat_pattern)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorText
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-condensed",
            android.graphics.Typeface.BOLD,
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
                notifyTransformState()
                invalidate()
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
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
    )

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
        get() = REGULAR_SEAT_WIDTH * scale / density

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

    fun focusOnSeat(seatId: String) {
        val seat = seats.firstOrNull { it.id == seatId } ?: return
        onTransformInteractionStarted?.invoke()
        val selectableScale = MIN_FOCUSED_SEAT_DP * density / REGULAR_SEAT_WIDTH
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
        notifyTransformState(force = true)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(colorBackground)
        if (!transformInitialized) return

        canvas.withSave {
            translate(offsetX, offsetY)
            scale(scale, scale)
            drawRoom(this)
            seats.forEach { seat -> drawSeat(this, seat) }
        }
        if (isPortrait || !isAtDefaultTransform) drawMinimap(canvas)
    }

    private fun drawRoom(canvas: Canvas) {
        fillPaint.color = colorRoom
        canvas.drawRoundRect(
            40f,
            24f,
            CinemaLayoutGenerator.WORLD_WIDTH - 40f,
            CinemaLayoutGenerator.WORLD_HEIGHT - 24f,
            28f,
            28f,
            fillPaint,
        )

        screenPath.reset()
        screenPath.moveTo(250f, 128f)
        screenPath.quadTo(710f, 72f, 1_170f, 128f)
        strokePaint.color = colorScreen
        strokePaint.strokeWidth = 10f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawPath(screenPath, strokePaint)
        strokePaint.strokeCap = Paint.Cap.BUTT

        textPaint.textSize = 26f
        textPaint.color = colorText
        textPaint.letterSpacing = 0.18f
        canvas.drawText("M À N  H Ì N H", 710f, 174f, textPaint)
        textPaint.letterSpacing = 0f

        textPaint.textSize = 23f
        rowMarkers.forEach { (row, centerY) ->
            canvas.drawText(row, 86f, centerY + 7f, textPaint)
            canvas.drawText(row, CinemaLayoutGenerator.WORLD_WIDTH - 86f, centerY + 7f, textPaint)
        }

        fillPaint.color = colorAisle
        canvas.drawRect(466f, 238f, 528f, 932f, fillPaint)
        canvas.drawRect(890f, 238f, 952f, 932f, fillPaint)
        canvas.drawRect(40f, 925f, 1_380f, 958f, fillPaint)
    }

    private fun drawSeat(canvas: Canvas, seat: Seat) {
        val isSelected = seat.id in selectedIds
        val matchesFilter = seat.matches(filter)
        val alpha = if (matchesFilter) 255 else 48
        val bounds = seat.bounds
        seatRect.set(bounds.left, bounds.top, bounds.right, bounds.bottom)

        fillPaint.color = when {
            isSelected -> colorSelected
            seat.status == SeatStatus.BOOKED -> colorBooked
            seat.status == SeatStatus.LOCKED -> colorLocked
            seat.type == SeatType.STANDARD -> colorStandard
            seat.type == SeatType.VIP -> colorVip
            else -> colorCouple
        }
        fillPaint.alpha = alpha
        canvas.drawRoundRect(seatRect, 9f, 9f, fillPaint)
        fillPaint.alpha = 255

        strokePaint.color = when {
            isSelected -> colorSelectedBorder
            seat.status == SeatStatus.LOCKED -> colorLockedBorder
            else -> colorSeatBorder
        }
        strokePaint.alpha = if (matchesFilter || isSelected) 255 else 60
        strokePaint.strokeWidth = if (isSelected) 6f / scale else 2f / scale
        canvas.drawRoundRect(seatRect, 9f, 9f, strokePaint)
        strokePaint.alpha = 255

        if (!isSelected && seat.status != SeatStatus.AVAILABLE) {
            drawSeatPattern(
                canvas,
                seatRect,
                crossHatch = seat.status == SeatStatus.LOCKED,
                alpha = alpha,
            )
        }

        if (isSelected) {
            foldPath.reset()
            foldPath.moveTo(seatRect.right - 16f, seatRect.top)
            foldPath.lineTo(seatRect.right, seatRect.top)
            foldPath.lineTo(seatRect.right, seatRect.top + 16f)
            foldPath.close()
            fillPaint.color = colorRoom
            fillPaint.alpha = if (matchesFilter) 255 else 90
            canvas.drawPath(foldPath, fillPaint)
            fillPaint.alpha = 255
        }

        textPaint.color = when {
            isSelected -> colorSelectedLabel
            seat.status == SeatStatus.LOCKED -> colorLockedLabel
            seat.status == SeatStatus.BOOKED -> colorText
            seat.type == SeatType.VIP -> colorVipLabel
            seat.type == SeatType.COUPLE -> colorCoupleLabel
            else -> colorSeatLabel
        }
        textPaint.alpha = if (matchesFilter || isSelected) 255 else 70
        textPaint.textSize = if (seat.type == SeatType.COUPLE) 19f else 17f
        canvas.drawText(seat.id, bounds.centerX, bounds.centerY + 6f, textPaint)
        textPaint.alpha = 255
    }

    private fun drawSeatPattern(
        canvas: Canvas,
        rect: RectF,
        crossHatch: Boolean,
        alpha: Int,
    ) {
        seatPath.reset()
        seatPath.addRoundRect(rect, 9f, 9f, Path.Direction.CW)
        strokePaint.color = colorPattern
        strokePaint.alpha = alpha.coerceAtMost(190)
        strokePaint.strokeWidth = 2.2f / scale
        canvas.withSave {
            clipPath(seatPath)
            var x = rect.left - rect.height()
            while (x < rect.right) {
                drawLine(x, rect.bottom, x + rect.height(), rect.top, strokePaint)
                x += 13f
            }
            if (crossHatch) {
                x = rect.left
                while (x < rect.right + rect.height()) {
                    drawLine(x, rect.top, x - rect.height(), rect.bottom, strokePaint)
                    x += 13f
                }
            }
        }
        strokePaint.alpha = 255
    }

    private fun drawMinimap(canvas: Canvas) {
        val left = 12f * density
        val top = 12f * density
        val miniWidth = 112f * density
        val miniHeight = miniWidth * CinemaLayoutGenerator.WORLD_HEIGHT /
            CinemaLayoutGenerator.WORLD_WIDTH
        minimapRect.set(left, top, left + miniWidth, top + miniHeight)

        fillPaint.color = colorRoom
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
            fillPaint.color = colorScreen
            drawRoundRect(250f, 70f, 1_170f, 132f, 18f, 18f, fillPaint)
            seats.forEach { seat ->
                val isSelected = seat.id in selectedIds
                fillPaint.color = seatColor(seat, isSelected)
                val bounds = seat.bounds
                drawRoundRect(
                    bounds.left,
                    bounds.top,
                    bounds.right,
                    bounds.bottom,
                    6f,
                    6f,
                    fillPaint,
                )
            }
        }

        strokePaint.color = colorSeatBorder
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
        strokePaint.color = colorSelected
        strokePaint.strokeWidth = 2f * density
        canvas.drawRect(minimapViewport, strokePaint)
    }

    private fun seatColor(seat: Seat, isSelected: Boolean): Int = when {
        isSelected -> colorSelected
        seat.status == SeatStatus.BOOKED -> colorBooked
        seat.status == SeatStatus.LOCKED -> colorLocked
        seat.type == SeatType.STANDARD -> colorStandard
        seat.type == SeatType.VIP -> colorVip
        else -> colorCouple
    }

    private fun findSeatAt(screenX: Float, screenY: Float): Seat? {
        val world = CoordinateMath.screenToWorld(
            screen = Point2(screenX, screenY),
            scale = scale,
            offset = Point2(offsetX, offsetY),
        )
        val toleranceDp = if (shouldZoomBeforeSelection) 4f else 10f
        val tolerance = toleranceDp * density / scale
        return seats.asReversed().firstOrNull { seat ->
            seat.bounds.contains(world.x, world.y, tolerance)
        }
    }

    private fun calculateDefaultTransform(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val usableHeight = (h - reservedBottom).coerceAtLeast(h * 0.55f)
        val overviewScale = min(
            w / CinemaLayoutGenerator.WORLD_WIDTH,
            usableHeight / CinemaLayoutGenerator.WORLD_HEIGHT,
        ) * 0.96f

        defaultScale = overviewScale
        minScale = defaultScale * 0.82f
        maxScale = defaultScale * 4.2f
        defaultOffsetX = (w - CinemaLayoutGenerator.WORLD_WIDTH * defaultScale) / 2f
        defaultOffsetY = (usableHeight - CinemaLayoutGenerator.WORLD_HEIGHT * defaultScale) / 2f
    }

    private fun clampOffsets() {
        val usableHeight = (height - reservedBottom).coerceAtLeast(1f)
        val scaledWidth = CinemaLayoutGenerator.WORLD_WIDTH * scale
        val scaledHeight = CinemaLayoutGenerator.WORLD_HEIGHT * scale

        offsetX = if (scaledWidth <= width) {
            (width - scaledWidth) / 2f
        } else {
            offsetX.coerceIn(width - scaledWidth, 0f)
        }

        offsetY = if (scaledHeight <= usableHeight) {
            (usableHeight - scaledHeight) / 2f
        } else {
            offsetY.coerceIn(usableHeight - scaledHeight, 0f)
        }
    }

    private fun animateTransformTo(targetScale: Float, targetX: Float, targetY: Float) {
        transformAnimator?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            scale = targetScale
            offsetX = targetX
            offsetY = targetY
            clampOffsets()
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

    private companion object {
        const val REGULAR_SEAT_WIDTH = 52f
        const val MIN_SELECTABLE_SEAT_DP = 28f
        const val MIN_FOCUSED_SEAT_DP = 32f
        const val SCALE_EPSILON = 0.001f
        const val OFFSET_EPSILON = 0.75f
    }
}
