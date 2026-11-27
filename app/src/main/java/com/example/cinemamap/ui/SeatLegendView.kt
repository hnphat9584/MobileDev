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
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorOnSurface,
            0,
        )
        textSize = 10f * scaledDensity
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
    private val surface = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorSurface,
        0,
    )
    private val outlineVariant = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorOutlineVariant,
        0,
    )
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

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = labels.joinToString(", ")
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = 16f * density
        fillPaint.color = surface
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, fillPaint)
        strokePaint.color = outlineVariant
        canvas.drawRoundRect(
            strokePaint.strokeWidth / 2f,
            strokePaint.strokeWidth / 2f,
            width - strokePaint.strokeWidth / 2f,
            height - strokePaint.strokeWidth / 2f,
            radius,
            radius,
            strokePaint,
        )

        val contentLeft = 58f * density
        val contentWidth = width - contentLeft - 8f * density
        if (contentWidth / density >= 160f) {
            drawColumn(canvas, contentLeft, 0f, typeHeading, 0)
            drawColumn(
                canvas,
                contentLeft + contentWidth / 2f + 2f * density,
                0f,
                stateHeading,
                3,
            )
        } else {
            drawColumn(canvas, contentLeft, 0f, typeHeading, 0)
            drawColumn(canvas, contentLeft, 88f * density, stateHeading, 3)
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
            drawSample(canvas, left, itemTop, types[index], states[index])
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
    ) {
        val sampleWidth = if (type == SeatType.COUPLE) 22f * density else 18f * density
        val sampleScale = sampleWidth / seatRenderer.seatWidth(type)
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(sampleScale, sampleScale)
        seatRenderer.drawSeat(canvas, type, state, 255)
        canvas.restore()
    }
}
