package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser
import com.example.cinemamap.R
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.SeatType
import com.google.android.material.color.MaterialColors

enum class SeatRenderState {
    AVAILABLE,
    SELECTED,
    BOOKED,
    LOCKED,
}

/**
 * Shared, allocation-free seat renderer used by the map, the legend and the selection rows.
 *
 * Seat type and state are told apart by shape and icon, not by colour alone:
 * standard = 28dp square, VIP = dark 1.5dp outline + crown, couple = 60x28 pill with a divider;
 * selected = accent fill + check, booked = grey fill + x, locked = dashed outline + lock.
 * Every Path (including the Lucide icon paths) is built once in the constructor.
 */
class SeatRenderer(context: Context) {
    val regularWidth = CinemaLayoutGenerator.REGULAR_SEAT_WIDTH
    val coupleWidth = CinemaLayoutGenerator.COUPLE_SEAT_WIDTH
    val seatHeight = CinemaLayoutGenerator.SEAT_HEIGHT

    @ColorInt
    val colorAccent = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0)

    @ColorInt private val colorOnAccent = ContextCompat.getColor(context, R.color.on_accent)
    @ColorInt private val colorBg = ContextCompat.getColor(context, R.color.surface_raised)
    @ColorInt private val colorBorderSubtle = ContextCompat.getColor(context, R.color.border_subtle)
    @ColorInt private val colorBorderDefault = ContextCompat.getColor(context, R.color.border_default)
    @ColorInt private val colorIconMuted = ContextCompat.getColor(context, R.color.icon_muted)
    @ColorInt private val colorTextPrimary = ContextCompat.getColor(context, R.color.text_primary)
    @ColorInt private val colorTextSecondary = ContextCompat.getColor(context, R.color.text_secondary)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ICON_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val lockedDash = DashPathEffect(floatArrayOf(3f, 3f), 0f)

    private val regularBody = roundedRectPath(regularWidth, SEAT_RADIUS)
    private val coupleBody = roundedRectPath(coupleWidth, seatHeight / 2f)
    private val coupleDivider = Path().apply {
        moveTo(coupleWidth / 2f, 7f)
        lineTo(coupleWidth / 2f, seatHeight - 7f)
    }

    private val regularCheck = iconPath(LucidePaths.CHECK, regularWidth, CHECK_SIZE)
    private val coupleCheck = iconPath(LucidePaths.CHECK, coupleWidth, CHECK_SIZE)
    private val regularCross = iconPath(LucidePaths.X, regularWidth, SMALL_ICON_SIZE)
    private val coupleCross = iconPath(LucidePaths.X, coupleWidth, SMALL_ICON_SIZE)
    private val regularLock = iconPath(LucidePaths.LOCK, regularWidth, SMALL_ICON_SIZE)
    private val coupleLock = iconPath(LucidePaths.LOCK, coupleWidth, SMALL_ICON_SIZE)
    private val crown = iconPath(LucidePaths.CROWN, regularWidth, SMALL_ICON_SIZE)

    fun seatWidth(type: SeatType): Float = if (type == SeatType.COUPLE) coupleWidth else regularWidth

    /** True when the seat face already carries an icon, so no seat-id text is drawn on top. */
    fun hasIcon(type: SeatType, state: SeatRenderState): Boolean =
        state != SeatRenderState.AVAILABLE || type == SeatType.VIP

    @ColorInt
    fun labelColor(state: SeatRenderState): Int =
        if (state == SeatRenderState.SELECTED) colorOnAccent else colorTextSecondary

    /** Draws a seat with its top-left corner at the canvas origin, in world units. */
    fun drawSeat(canvas: Canvas, type: SeatType, state: SeatRenderState, alpha: Int) {
        val a = alpha.coerceIn(0, 255)
        val couple = type == SeatType.COUPLE
        val body = if (couple) coupleBody else regularBody

        when (state) {
            SeatRenderState.AVAILABLE -> {
                fill(canvas, body, colorBg, a)
                if (type == SeatType.VIP) {
                    stroke(canvas, body, colorTextPrimary, VIP_STROKE, a)
                    icon(canvas, crown, colorTextPrimary, a)
                } else {
                    stroke(canvas, body, colorBorderDefault, SEAT_STROKE, a)
                    if (couple) stroke(canvas, coupleDivider, colorBorderDefault, SEAT_STROKE, a)
                }
            }

            SeatRenderState.SELECTED -> {
                fill(canvas, body, colorAccent, a)
                icon(canvas, if (couple) coupleCheck else regularCheck, colorOnAccent, a)
            }

            SeatRenderState.BOOKED -> {
                fill(canvas, body, colorBorderSubtle, a)
                icon(canvas, if (couple) coupleCross else regularCross, colorIconMuted, a)
            }

            SeatRenderState.LOCKED -> {
                fill(canvas, body, colorBg, a)
                strokePaint.pathEffect = lockedDash
                stroke(canvas, body, colorBorderDefault, SEAT_STROKE, a)
                strokePaint.pathEffect = null
                icon(canvas, if (couple) coupleLock else regularLock, colorIconMuted, a)
            }
        }
    }

    /** Draws a 2dp accent ring around a seat (used for the "it is here" locate highlight). */
    fun drawHighlightRing(canvas: Canvas, type: SeatType, alpha: Int) {
        val width = seatWidth(type)
        val radius = if (type == SeatType.COUPLE) seatHeight / 2f + RING_GAP else SEAT_RADIUS + RING_GAP
        strokePaint.color = colorAccent
        strokePaint.alpha = alpha.coerceIn(0, 255)
        strokePaint.strokeWidth = RING_STROKE
        canvas.drawRoundRect(
            -RING_GAP,
            -RING_GAP,
            width + RING_GAP,
            seatHeight + RING_GAP,
            radius,
            radius,
            strokePaint,
        )
        strokePaint.alpha = 255
    }

    private fun fill(canvas: Canvas, path: Path, @ColorInt color: Int, alpha: Int) {
        fillPaint.color = color
        fillPaint.alpha = alpha
        canvas.drawPath(path, fillPaint)
    }

    private fun stroke(canvas: Canvas, path: Path, @ColorInt color: Int, width: Float, alpha: Int) {
        strokePaint.color = color
        strokePaint.alpha = alpha
        strokePaint.strokeWidth = width
        canvas.drawPath(path, strokePaint)
    }

    private fun icon(canvas: Canvas, path: Path, @ColorInt color: Int, alpha: Int) {
        iconPaint.color = color
        iconPaint.alpha = alpha
        canvas.drawPath(path, iconPaint)
    }

    private fun roundedRectPath(width: Float, radius: Float) = Path().apply {
        // Inset by half the stroke so the outline stays inside the seat bounds.
        addRoundRect(0.5f, 0.5f, width - 0.5f, seatHeight - 0.5f, radius, radius, Path.Direction.CW)
    }

    /** Parses a 24x24 Lucide path once and scales it to [size], centred in a seat of [seatWidth]. */
    private fun iconPath(pathData: String, seatWidth: Float, size: Float): Path {
        val path = PathParser.createPathFromPathData(pathData)
        val scale = size / LUCIDE_VIEWPORT
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate((seatWidth - size) / 2f, (seatHeight - size) / 2f)
        }
        path.transform(matrix)
        return path
    }

    private companion object {
        const val LUCIDE_VIEWPORT = 24f
        const val SEAT_RADIUS = 8f
        const val SEAT_STROKE = 1f
        const val VIP_STROKE = 1.5f
        const val ICON_STROKE = 1.5f
        const val CHECK_SIZE = 14f
        const val SMALL_ICON_SIZE = 12f
        const val RING_GAP = 3f
        const val RING_STROKE = 2f
    }
}
