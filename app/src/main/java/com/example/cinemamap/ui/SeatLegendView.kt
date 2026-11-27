package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.example.cinemamap.R
import com.example.cinemamap.model.SeatType
import com.google.android.material.color.MaterialColors

/** Compact legend that delegates every seat sample to [SeatRenderer]. */
class SeatLegendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val scaledDensity = density * resources.configuration.fontScale
    private val seatRenderer = SeatRenderer(context)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorOnSurface,
            0,
        )
        textSize = 12f * scaledDensity
        typeface = android.graphics.Typeface.create(
            "sans-serif",
            android.graphics.Typeface.NORMAL,
        )
    }
    private val headingPaint = Paint(textPaint).apply {
        color = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            0,
        )
        textSize = 9f * scaledDensity
        letterSpacing = 0.12f
        typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.NORMAL,
        )
    }
    private val typeHeading = context.getString(R.string.legend_types)
    private val stateHeading = context.getString(R.string.legend_states)
    private val labels = arrayOf(
        context.getString(R.string.legend_standard),
        context.getString(R.string.legend_vip),
        context.getString(R.string.legend_couple),
        context.getString(R.string.legend_selected),
        context.getString(R.string.legend_booked),
        context.getString(R.string.legend_locked),
    )
    private val types = arrayOf(
        SeatType.STANDARD,
        SeatType.VIP,
        SeatType.COUPLE,
        SeatType.STANDARD,
        SeatType.STANDARD,
        SeatType.STANDARD,
    )
    private val states = arrayOf(
        SeatRenderState.AVAILABLE,
        SeatRenderState.AVAILABLE,
        SeatRenderState.AVAILABLE,
        SeatRenderState.SELECTED,
        SeatRenderState.BOOKED,
        SeatRenderState.LOCKED,
    )
    private val horizontalItemWidths = intArrayOf(74, 58, 64, 94, 78, 74)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = labels.joinToString(", ")
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val requestedHeight = MeasureSpec.getSize(heightMeasureSpec)
        val horizontal = requestedHeight <= 40f * density
        val desiredWidth = ((if (horizontal) 450f else 220f) * density).toInt()
        val desiredHeight = ((if (horizontal) 32f else 176f) * density).toInt()
        setMeasuredDimension(
            resolveSize(desiredWidth, widthMeasureSpec),
            resolveSize(desiredHeight, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (height <= 40f * density) {
            drawHorizontal(canvas)
        } else {
            val contentLeft = 12f * density
            val contentWidth = width - contentLeft * 2f
            drawColumn(canvas, contentLeft, 0f, typeHeading, 0)
            drawColumn(
                canvas,
                contentLeft + contentWidth / 2f + 4f * density,
                0f,
                stateHeading,
                3,
            )
        }
    }

    private fun drawHorizontal(canvas: Canvas) {
        var left = 8f * density
        for (index in labels.indices) {
            drawSample(canvas, left, 8f * density, types[index], states[index], 16f)
            canvas.drawText(
                labels[index],
                left + 22f * density,
                21f * density,
                textPaint,
            )
            left += horizontalItemWidths[index] * density
        }
    }

    private fun drawColumn(
        canvas: Canvas,
        left: Float,
        top: Float,
        heading: String,
        firstItem: Int,
    ) {
        canvas.drawText(heading, left, top + 18f * density, headingPaint)
        for (offset in 0..2) {
            val index = firstItem + offset
            val itemTop = top + (27f + offset * 20f) * density
            drawSample(canvas, left, itemTop, types[index], states[index], 18f)
            canvas.drawText(
                labels[index],
                left + 25f * density,
                itemTop + 12f * density,
                textPaint,
            )
        }
    }

    private fun drawSample(
        canvas: Canvas,
        left: Float,
        top: Float,
        type: SeatType,
        state: SeatRenderState,
        sampleSizeDp: Float,
    ) {
        val sampleWidth = sampleSizeDp * density
        val sampleScale = sampleWidth / seatRenderer.seatWidth(type)
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(sampleScale, sampleScale)
        seatRenderer.drawSeat(canvas, type, state, 255)
        canvas.restore()
    }
}
