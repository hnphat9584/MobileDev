package com.example.cinemamap.ui

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.example.cinemamap.model.SeatType
import kotlin.math.min

/** Small seat sample for the selection list; drawn by the same [SeatRenderer] as the map. */
class SeatSwatchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val renderer = SeatRenderer(context)
    private var type = SeatType.STANDARD
    private var state = SeatRenderState.SELECTED

    fun bind(type: SeatType, state: SeatRenderState) {
        this.type = type
        this.state = state
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val seatWidth = renderer.seatWidth(type)
        val scale = min(width / seatWidth, height / renderer.seatHeight)
        canvas.save()
        canvas.translate(
            (width - seatWidth * scale) / 2f,
            (height - renderer.seatHeight * scale) / 2f,
        )
        canvas.scale(scale, scale)
        renderer.drawSeat(canvas, type, state, 255)
        canvas.restore()
    }
}
