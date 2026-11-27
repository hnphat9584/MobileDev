package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.example.cinemamap.R

/** A compact visual key that uses the same colors and non-color state cues as the map. */
class SeatLegendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val scaledDensity = density * resources.configuration.fontScale
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.on_surface)
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }
    private val headingPaint = Paint(textPaint).apply {
        color = context.getColor(R.color.on_surface_muted)
        textSize = 9f * scaledDensity
        letterSpacing = 0.12f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val foldPath = Path()
    private val swatch = RectF()

    private val surface = context.getColor(R.color.surface)
    private val surfaceBorder = context.getColor(R.color.surface_variant)
    private val standard = context.getColor(R.color.seat_standard)
    private val vip = context.getColor(R.color.seat_vip)
    private val couple = context.getColor(R.color.seat_couple)
    private val selected = context.getColor(R.color.seat_selected)
    private val booked = context.getColor(R.color.seat_booked)
    private val locked = context.getColor(R.color.seat_locked)
    private val seatBorder = context.getColor(R.color.seat_border)
    private val pattern = context.getColor(R.color.seat_pattern)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = listOf(
            context.getString(R.string.legend_standard),
            context.getString(R.string.legend_vip),
            context.getString(R.string.legend_couple),
            context.getString(R.string.legend_selected),
            context.getString(R.string.legend_booked),
            context.getString(R.string.legend_locked),
        ).joinToString(", ")
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = 16f * density
        fillPaint.color = surface
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, fillPaint)
        strokePaint.color = surfaceBorder
        canvas.drawRoundRect(
            strokePaint.strokeWidth / 2f,
            strokePaint.strokeWidth / 2f,
            width - strokePaint.strokeWidth / 2f,
            height - strokePaint.strokeWidth / 2f,
            radius,
            radius,
            strokePaint,
        )

        val typeItems = listOf(
            LegendItem(R.string.legend_standard, standard, Cue.PLAIN),
            LegendItem(R.string.legend_vip, vip, Cue.PLAIN),
            LegendItem(R.string.legend_couple, couple, Cue.COUPLE),
        )
        val stateItems = listOf(
            LegendItem(R.string.legend_selected, selected, Cue.FOLD),
            LegendItem(R.string.legend_booked, booked, Cue.HATCH),
            LegendItem(R.string.legend_locked, locked, Cue.CROSS_HATCH),
        )
        val contentLeft = 58f * density
        val contentWidth = width - contentLeft - 8f * density
        if (contentWidth / density >= 160f) {
            drawColumn(canvas, contentLeft, R.string.legend_types, typeItems)
            drawColumn(
                canvas,
                contentLeft + contentWidth / 2f + 2f * density,
                R.string.legend_states,
                stateItems,
            )
        } else {
            drawColumn(canvas, contentLeft, R.string.legend_types, typeItems)
            drawColumn(canvas, contentLeft, R.string.legend_states, stateItems, 88f * density)
        }
    }

    private fun drawColumn(
        canvas: Canvas,
        left: Float,
        heading: Int,
        items: List<LegendItem>,
        top: Float = 0f,
    ) {
        canvas.drawText(context.getString(heading), left, top + 18f * density, headingPaint)
        items.forEachIndexed { index, item ->
            val itemTop = top + (27f + index * 20f) * density
            drawSwatch(canvas, left, itemTop, item)
            textPaint.textSize = 10f * scaledDensity
            canvas.drawText(
                context.getString(item.label),
                left + 25f * density,
                itemTop + 12f * density,
                textPaint,
            )
        }
    }

    private fun drawSwatch(canvas: Canvas, left: Float, top: Float, item: LegendItem) {
        val swatchWidth = if (item.cue == Cue.COUPLE) 22f * density else 18f * density
        swatch.set(left, top, left + swatchWidth, top + 15f * density)
        fillPaint.color = item.color
        canvas.drawRoundRect(swatch, 4f * density, 4f * density, fillPaint)
        strokePaint.color = seatBorder
        strokePaint.strokeWidth = 1f * density
        canvas.drawRoundRect(swatch, 4f * density, 4f * density, strokePaint)

        when (item.cue) {
            Cue.FOLD -> {
                foldPath.reset()
                foldPath.moveTo(swatch.right - 7f * density, swatch.top)
                foldPath.lineTo(swatch.right, swatch.top)
                foldPath.lineTo(swatch.right, swatch.top + 7f * density)
                foldPath.close()
                fillPaint.color = surface
                canvas.drawPath(foldPath, fillPaint)
            }
            Cue.HATCH, Cue.CROSS_HATCH -> {
                strokePaint.color = pattern
                strokePaint.strokeWidth = 1.2f * density
                canvas.save()
                canvas.clipRect(swatch)
                var x = swatch.left - swatch.height()
                while (x < swatch.right) {
                    canvas.drawLine(x, swatch.bottom, x + swatch.height(), swatch.top, strokePaint)
                    x += 5f * density
                }
                if (item.cue == Cue.CROSS_HATCH) {
                    x = swatch.left
                    while (x < swatch.right + swatch.height()) {
                        canvas.drawLine(x, swatch.top, x - swatch.height(), swatch.bottom, strokePaint)
                        x += 5f * density
                    }
                }
                canvas.restore()
            }
            else -> Unit
        }
    }

    private data class LegendItem(val label: Int, val color: Int, val cue: Cue)
    private enum class Cue { PLAIN, COUPLE, FOLD, HATCH, CROSS_HATCH }
}
