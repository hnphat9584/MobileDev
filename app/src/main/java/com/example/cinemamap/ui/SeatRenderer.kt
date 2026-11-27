package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.example.cinemamap.R
import com.example.cinemamap.model.SeatType
import com.google.android.material.color.MaterialColors

enum class SeatRenderState {
    AVAILABLE,
    SELECTED,
    BOOKED,
    LOCKED,
}

/** Shared, allocation-free renderer for map, legend, and selection summaries. */
class SeatRenderer(context: Context) {
    val regularWidth = 28f
    val coupleWidth = 62f
    val seatHeight = 28f

    @ColorInt
    val colorPrimary = MaterialColors.getColor(
        context,
        androidx.appcompat.R.attr.colorPrimary,
        0,
    )

    @ColorInt
    private val colorOnPrimary = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOnPrimary,
        0,
    )

    @ColorInt
    private val colorSurface = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurface,
        0,
    )

    @ColorInt
    private val colorSurfaceVariant = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurfaceVariant,
        0,
    )

    @ColorInt
    private val colorOnSurfaceVariant = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOnSurfaceVariant,
        0,
    )

    @ColorInt
    private val colorOutline = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOutline,
        0,
    )

    @ColorInt
    private val colorTertiary = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorTertiary,
        0,
    )

    @ColorInt
    private val colorVip = ContextCompat.getColor(context, R.color.seat_vip)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val regularBody = roundedRectPath(regularWidth, seatHeight, 8f)
    private val coupleBody = roundedRectPath(coupleWidth, seatHeight, 8f)
    private val regularBackrest = roundedRectPath(regularWidth, 6f, 6f)
    private val coupleBackrest = roundedRectPath(coupleWidth, 6f, 6f)
    private val regularOuterRing = outerRingPath(regularWidth)
    private val coupleOuterRing = outerRingPath(coupleWidth)
    private val regularTick = tickPath(regularWidth / 2f)
    private val coupleTick = tickPath(coupleWidth / 2f)
    private val regularCross = crossPath(regularWidth / 2f)
    private val coupleCross = crossPath(coupleWidth / 2f)
    private val regularLock = lockPath(regularWidth / 2f)
    private val coupleLock = lockPath(coupleWidth / 2f)
    private val regularDivider = dividerPath(regularWidth / 2f)
    private val coupleDivider = dividerPath(coupleWidth / 2f)
    private val lockedDash = DashPathEffect(floatArrayOf(4f, 4f), 0f)

    fun seatWidth(type: SeatType): Float = if (type == SeatType.COUPLE) coupleWidth else regularWidth

    @ColorInt
    fun labelColor(state: SeatRenderState): Int = when (state) {
        SeatRenderState.SELECTED -> colorOnPrimary
        SeatRenderState.AVAILABLE -> colorOnSurfaceVariant
        SeatRenderState.BOOKED, SeatRenderState.LOCKED -> colorOnSurfaceVariant
    }

    fun drawSeat(
        canvas: Canvas,
        type: SeatType,
        state: SeatRenderState,
        alpha: Int,
    ) {
        val body = bodyPath(type)
        val backrest = backrestPath(type)
        val clampedAlpha = alpha.coerceIn(0, 255)
        strokePaint.pathEffect = null

        when (state) {
            SeatRenderState.AVAILABLE -> {
                drawFilledBody(canvas, body, colorSurface, clampedAlpha)
                strokePaint.color = when (type) {
                    SeatType.VIP -> colorVip
                    SeatType.COUPLE -> colorTertiary
                    SeatType.STANDARD -> colorOutline
                }
                strokePaint.strokeWidth = if (type == SeatType.VIP) 2f else 1.5f
                strokePaint.alpha = clampedAlpha
                canvas.drawPath(body, strokePaint)
                if (type == SeatType.VIP) {
                    fillPaint.color = colorVip
                    fillPaint.alpha = clampedAlpha
                    canvas.drawPath(backrest, fillPaint)
                } else if (type == SeatType.COUPLE) {
                    strokePaint.color = colorTertiary
                    strokePaint.strokeWidth = 1f
                    canvas.drawPath(coupleDivider, strokePaint)
                }
            }

            SeatRenderState.SELECTED -> {
                strokePaint.color = colorPrimary
                strokePaint.strokeWidth = 2f
                strokePaint.alpha = clampedAlpha * SELECTED_RING_ALPHA / 255
                canvas.drawPath(outerRingPath(type), strokePaint)
                drawFilledBody(canvas, body, colorPrimary, clampedAlpha)
                iconPaint.color = colorOnPrimary
                iconPaint.alpha = clampedAlpha
                canvas.drawPath(tickPath(type), iconPaint)
                if (type == SeatType.VIP) {
                    fillPaint.color = colorVip
                    fillPaint.alpha = clampedAlpha
                    canvas.drawPath(backrest, fillPaint)
                }
            }

            SeatRenderState.BOOKED -> {
                drawFilledBody(canvas, body, colorSurfaceVariant, clampedAlpha)
                iconPaint.color = colorOnSurfaceVariant
                iconPaint.alpha = clampedAlpha * BOOKED_ICON_ALPHA / 255
                canvas.drawPath(crossPath(type), iconPaint)
            }

            SeatRenderState.LOCKED -> {
                strokePaint.color = colorOutline
                strokePaint.strokeWidth = 1.5f
                strokePaint.alpha = clampedAlpha * LOCKED_OUTLINE_ALPHA / 255
                strokePaint.pathEffect = lockedDash
                canvas.drawPath(body, strokePaint)
                strokePaint.pathEffect = null
                iconPaint.color = colorOutline
                iconPaint.alpha = clampedAlpha
                canvas.drawPath(lockPath(type), iconPaint)
            }
        }

        fillPaint.alpha = 255
        strokePaint.alpha = 255
        iconPaint.alpha = 255
        strokePaint.pathEffect = null
    }

    private fun drawFilledBody(canvas: Canvas, path: Path, color: Int, alpha: Int) {
        fillPaint.color = color
        fillPaint.alpha = alpha
        canvas.drawPath(path, fillPaint)
    }

    private fun bodyPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleBody else regularBody

    private fun backrestPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleBackrest else regularBackrest

    private fun outerRingPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleOuterRing else regularOuterRing

    private fun tickPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleTick else regularTick

    private fun crossPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleCross else regularCross

    private fun lockPath(type: SeatType): Path =
        if (type == SeatType.COUPLE) coupleLock else regularLock

    private fun roundedRectPath(width: Float, height: Float, radius: Float) = Path().apply {
        addRoundRect(0f, 0f, width, height, radius, radius, Path.Direction.CW)
    }

    private fun outerRingPath(width: Float) = Path().apply {
        addRoundRect(-3f, -3f, width + 3f, seatHeight + 3f, 11f, 11f, Path.Direction.CW)
    }

    private fun tickPath(centerX: Float) = Path().apply {
        moveTo(centerX - 6f, 14f)
        lineTo(centerX - 2f, 18f)
        lineTo(centerX + 7f, 9f)
    }

    private fun crossPath(centerX: Float) = Path().apply {
        moveTo(centerX - 5f, 9f)
        lineTo(centerX + 5f, 19f)
        moveTo(centerX + 5f, 9f)
        lineTo(centerX - 5f, 19f)
    }

    private fun lockPath(centerX: Float) = Path().apply {
        addRoundRect(centerX - 5f, 13f, centerX + 5f, 21f, 2f, 2f, Path.Direction.CW)
        moveTo(centerX - 3.5f, 13f)
        lineTo(centerX - 3.5f, 10.5f)
        quadTo(centerX, 6.5f, centerX + 3.5f, 10.5f)
        lineTo(centerX + 3.5f, 13f)
    }

    private fun dividerPath(centerX: Float) = Path().apply {
        moveTo(centerX, 6f)
        lineTo(centerX, seatHeight - 4f)
    }

    private companion object {
        const val SELECTED_RING_ALPHA = 77
        const val BOOKED_ICON_ALPHA = 153
        const val LOCKED_OUTLINE_ALPHA = 97
    }
}
