package com.example.cinemamap.model

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure world-space hit-testing so it can be unit tested without a View.
 *
 * 1. A seat whose bounds contain the point always wins (no tolerance), so a tap near
 *    the edge of a seat never selects its neighbour.
 * 2. Only when the point falls in a gap is the nearest seat chosen, and only if it is
 *    within [tolerance], which is capped at half of the gap between two seats.
 */
object SeatHitTester {
    const val MAX_TOLERANCE = CinemaLayoutGenerator.SEAT_GAP / 2f

    fun findSeat(seats: List<Seat>, worldX: Float, worldY: Float, tolerance: Float): Seat? {
        for (index in seats.indices) {
            val seat = seats[index]
            if (seat.bounds.contains(worldX, worldY)) return seat
        }

        val cappedTolerance = min(tolerance, MAX_TOLERANCE)
        if (cappedTolerance <= 0f) return null
        var nearest: Seat? = null
        var nearestDistance = Float.MAX_VALUE
        for (index in seats.indices) {
            val seat = seats[index]
            val distance = distanceToBounds(seat.bounds, worldX, worldY)
            if (distance <= cappedTolerance && distance < nearestDistance) {
                nearest = seat
                nearestDistance = distance
            }
        }
        return nearest
    }

    fun distanceToBounds(bounds: WorldRect, x: Float, y: Float): Float {
        val dx = max(max(bounds.left - x, 0f), x - bounds.right)
        val dy = max(max(bounds.top - y, 0f), y - bounds.bottom)
        return hypot(dx, dy)
    }
}
