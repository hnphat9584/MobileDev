package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.cinemamap.R
import com.example.cinemamap.model.PriceFormat
import com.example.cinemamap.model.SeatType
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Legend whose samples are drawn by [SeatRenderer], so it always matches the map.
 *
 * - `strip`: one row of the four seat states, used under the portrait map.
 * - `full`: two groups, seat types with prices and seat states, used in the legend popover.
 *
 * All text widths are measured once in the constructor; onDraw only draws.
 */
class SeatLegendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val scaledDensity = density * resources.configuration.fontScale
    private val renderer = SeatRenderer(context)
    private val fullMode: Boolean

    private val regularFont: Typeface = loadFont(R.font.geist_regular)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_primary)
        textSize = 14f * scaledDensity
        typeface = regularFont
    }
    private val secondaryPaint = Paint(labelPaint).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
    }
    /** The strip is a compact, canvas-drawn legend, so it uses the 12sp canvas label size. */
    private val stripPaint = Paint(labelPaint).apply { textSize = 12f * scaledDensity }
    private val headingPaint = Paint(secondaryPaint).apply {
        typeface = loadFont(R.font.geist_medium)
    }

    private val typeHeading = context.getString(R.string.legend_types)
    private val stateHeading = context.getString(R.string.legend_states)
    private val typeLabels = arrayOf(
        context.getString(R.string.legend_standard),
        context.getString(R.string.legend_vip),
        context.getString(R.string.legend_couple),
    )
    private val typeValues = arrayOf(SeatType.STANDARD, SeatType.VIP, SeatType.COUPLE)
    private val typePrices = Array(typeValues.size) { PriceFormat.vnd(typeValues[it].price) }
    private val stateLabels = arrayOf(
        context.getString(R.string.legend_available),
        context.getString(R.string.legend_selected),
        context.getString(R.string.legend_booked),
        context.getString(R.string.legend_locked),
    )
    private val stateValues = arrayOf(
        SeatRenderState.AVAILABLE,
        SeatRenderState.SELECTED,
        SeatRenderState.BOOKED,
        SeatRenderState.LOCKED,
    )

    private val stripSample = 16f * density
    private val fullSampleBox = 32f * density
    private val fullSampleHeight = 20f * density
    private val labelGap = 8f * density
    private val itemGap = 12f * density
    private val groupGap = 24f * density
    private val rowHeight = 32f * density
    private val stripRowHeight = 28f * density
    private val headingHeight = 20f * density
    private val stripItemWidths = FloatArray(stateLabels.size) { index ->
        stripSample + labelGap + stripPaint.measureText(stateLabels[index]) + itemGap
    }
    private val maxLabelWidth = (typeLabels + stateLabels).maxOf { labelPaint.measureText(it) }
    private val maxPriceWidth = typePrices.maxOf { secondaryPaint.measureText(it) }
    private val typePriceWidths = FloatArray(typePrices.size) { secondaryPaint.measureText(typePrices[it]) }

    init {
        val attributes = context.obtainStyledAttributes(attrs, R.styleable.SeatLegendView)
        fullMode = attributes.getInt(R.styleable.SeatLegendView_legendMode, 0) == 1
        attributes.recycle()
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = if (fullMode) {
            typeHeading + ": " + typeLabels.indices.joinToString(", ") {
                typeLabels[it] + " " + typePrices[it]
            } + ". " + stateHeading + ": " + stateLabels.joinToString(", ")
        } else {
            stateHeading + ": " + stateLabels.joinToString(", ")
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth: Float
        val desiredHeight: Float
        if (fullMode) {
            desiredWidth = fullSampleBox + labelGap * 1.5f + maxLabelWidth + groupGap + maxPriceWidth
            desiredHeight = headingHeight * 2 + rowHeight * (typeLabels.size + stateLabels.size) +
                groupGap
        } else {
            // Never drop a state: when the row does not fit (large font scale, narrow screen)
            // the items wrap onto extra rows and the strip grows taller.
            desiredWidth = stripContentWidth
            val availableWidth = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                desiredWidth
            } else {
                MeasureSpec.getSize(widthMeasureSpec).toFloat()
            }
            desiredHeight = stripRowHeight * stripRowCount(availableWidth)
        }
        setMeasuredDimension(
            resolveSize(ceil(desiredWidth).toInt(), widthMeasureSpec),
            resolveSize(ceil(desiredHeight).toInt(), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (fullMode) drawFull(canvas) else drawStrip(canvas)
    }

    private fun drawStrip(canvas: Canvas) {
        var left = 0f
        var centerY = (height - stripRowHeight * stripRowCount(width.toFloat())) / 2f +
            stripRowHeight / 2f
        val baselineOffset = -(stripPaint.ascent() + stripPaint.descent()) / 2f
        for (index in stateLabels.indices) {
            if (left > 0f && left + stripItemWidths[index] - itemGap > width) {
                left = 0f
                centerY += stripRowHeight
            }
            drawSample(canvas, left, centerY, stripSample, stripSample, SeatType.STANDARD, stateValues[index])
            canvas.drawText(
                stateLabels[index],
                left + stripSample + labelGap,
                centerY + baselineOffset,
                stripPaint,
            )
            left += stripItemWidths[index]
        }
    }

    private fun stripRowCount(availableWidth: Float): Int {
        var rows = 1
        var left = 0f
        for (index in stripItemWidths.indices) {
            if (left > 0f && left + stripItemWidths[index] - itemGap > availableWidth) {
                rows++
                left = 0f
            }
            left += stripItemWidths[index]
        }
        return rows
    }

    private fun drawFull(canvas: Canvas) {
        var top = 0f
        top = drawHeading(canvas, typeHeading, top)
        for (index in typeLabels.indices) {
            drawRow(
                canvas,
                top,
                typeValues[index],
                SeatRenderState.AVAILABLE,
                typeLabels[index],
                index,
            )
            top += rowHeight
        }
        top += groupGap
        top = drawHeading(canvas, stateHeading, top)
        for (index in stateLabels.indices) {
            drawRow(canvas, top, SeatType.STANDARD, stateValues[index], stateLabels[index], NO_PRICE)
            top += rowHeight
        }
    }

    private fun drawHeading(canvas: Canvas, text: String, top: Float): Float {
        canvas.drawText(text, 0f, top - headingPaint.ascent(), headingPaint)
        return top + headingHeight
    }

    private fun drawRow(
        canvas: Canvas,
        top: Float,
        type: SeatType,
        state: SeatRenderState,
        label: String,
        priceIndex: Int,
    ) {
        val centerY = top + rowHeight / 2f
        val baseline = centerY - (labelPaint.ascent() + labelPaint.descent()) / 2f
        drawSample(canvas, 0f, centerY, fullSampleBox, fullSampleHeight, type, state)
        canvas.drawText(label, fullSampleBox + labelGap * 1.5f, baseline, labelPaint)
        if (priceIndex != NO_PRICE) {
            canvas.drawText(
                typePrices[priceIndex],
                width - typePriceWidths[priceIndex],
                baseline,
                secondaryPaint,
            )
        }
    }

    /** Fits a seat sample into a [boxWidth] x [boxHeight] box, left-aligned and vertically centred. */
    private fun drawSample(
        canvas: Canvas,
        left: Float,
        centerY: Float,
        boxWidth: Float,
        boxHeight: Float,
        type: SeatType,
        state: SeatRenderState,
    ) {
        val seatWidth = renderer.seatWidth(type)
        val scale = min(boxWidth / seatWidth, boxHeight / renderer.seatHeight)
        canvas.save()
        canvas.translate(left, centerY - renderer.seatHeight * scale / 2f)
        canvas.scale(scale, scale)
        renderer.drawSeat(canvas, type, state, 255)
        canvas.restore()
    }

    private fun loadFont(id: Int): Typeface = try {
        ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
    } catch (_: Exception) {
        Typeface.DEFAULT
    }

    internal val stripContentWidth: Float
        get() = max(0f, stripItemWidths.sum() - itemGap)

    private companion object {
        const val NO_PRICE = -1
    }
}
