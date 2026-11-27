package com.example.cinemamap.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.core.graphics.withRotation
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
import kotlin.math.min

class CinemaMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onSeatTapped: ((Seat) -> Unit)? = null
    var onOverviewSeatFocused: ((Seat) -> Unit)? = null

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

    private val density = resources.displayMetrics.density
    private val reservedBottom = if (
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    ) {
        0f
    } else {
        106f * density
    }
    private val seatRect = RectF()

    private val colorBackground = context.getColor(R.color.map_background)
    private val colorRoom = context.getColor(R.color.map_room)
    private val colorScreen = context.getColor(R.color.map_screen)
    private val colorOnScreen = context.getColor(R.color.map_on_screen)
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

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorText
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD,
        )
    }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                transformAnimator?.cancel()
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
                offsetX -= distanceX
                offsetY -= distanceY
                clampOffsets()
                invalidate()
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                performClick()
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

    fun focusOnSeat(seatId: String) {
        val seat = seats.firstOrNull { it.id == seatId } ?: return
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

        fillPaint.color = colorScreen
        canvas.drawRoundRect(250f, 70f, 1_170f, 132f, 24f, 24f, fillPaint)
        textPaint.textSize = 28f
        textPaint.color = colorOnScreen
        canvas.drawText("MÀN HÌNH", 710f, 111f, textPaint)

        textPaint.color = colorText
        textPaint.textSize = 25f
        drawVerticalZoneLabel(canvas, "STANDARD", 418f)
        drawVerticalZoneLabel(canvas, "VIP", 752f)
        drawVerticalZoneLabel(canvas, "GHẾ ĐÔI", 1_088f)

        fillPaint.color = colorAisle
        canvas.drawRect(466f, 238f, 528f, 932f, fillPaint)
        canvas.drawRect(890f, 238f, 952f, 932f, fillPaint)
        canvas.drawRect(40f, 925f, 1_380f, 958f, fillPaint)
    }

    private fun drawVerticalZoneLabel(canvas: Canvas, label: String, centerY: Float) {
        canvas.withRotation(-90f, 72f, centerY) {
            drawText(label, 72f, centerY + 8f, textPaint)
        }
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

        textPaint.color = when {
            isSelected -> colorSelectedLabel
            seat.status == SeatStatus.LOCKED -> colorLockedLabel
            else -> colorSeatLabel
        }
        textPaint.alpha = if (matchesFilter || isSelected) 255 else 70
        textPaint.textSize = if (seat.type == SeatType.COUPLE) 19f else 17f
        val label = when {
            seat.status == SeatStatus.LOCKED -> "× ${seat.id}"
            isSelected -> "✓ ${seat.id}"
            seat.status == SeatStatus.BOOKED -> "– ${seat.id}"
            else -> seat.id
        }
        canvas.drawText(label, bounds.centerX, bounds.centerY + 6f, textPaint)
        textPaint.alpha = 255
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

    private companion object {
        const val REGULAR_SEAT_WIDTH = 52f
        const val MIN_SELECTABLE_SEAT_DP = 28f
        const val MIN_FOCUSED_SEAT_DP = 32f
    }
}
