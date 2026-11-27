package com.example.cinemamap

import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.CoordinateMath
import com.example.cinemamap.model.Point2
import com.example.cinemamap.model.SeatHitTester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeatHitTesterTest {
    private val seats = CinemaLayoutGenerator.generate()
    private fun seat(id: String) = seats.first { it.id == id }

    @Test
    fun `point just inside the right edge selects that seat, not its neighbour`() {
        val e2 = seat("E2")
        val hit = SeatHitTester.findSeat(seats, e2.bounds.right - 0.5f, e2.bounds.centerY, 3f)
        assertEquals("E2", hit?.id)
    }

    @Test
    fun `point just inside the bottom edge selects that seat, not the row below`() {
        val d2 = seat("D2")
        val hit = SeatHitTester.findSeat(seats, d2.bounds.centerX, d2.bounds.bottom - 0.5f, 3f)
        assertEquals("D2", hit?.id)
    }

    @Test
    fun `point in a gap selects the nearest seat`() {
        val e2 = seat("E2")
        val nearE2 = SeatHitTester.findSeat(seats, e2.bounds.right + 1f, e2.bounds.centerY, 3f)
        val nearE3 = SeatHitTester.findSeat(seats, e2.bounds.right + 5f, e2.bounds.centerY, 3f)
        assertEquals("E2", nearE2?.id)
        assertEquals("E3", nearE3?.id)
    }

    @Test
    fun `tolerance is capped at half the seat gap so aisles select nothing`() {
        val a5 = seat("A5")
        val inAisle = SeatHitTester.findSeat(
            seats,
            a5.bounds.right + CinemaLayoutGenerator.AISLE_WIDTH / 2f,
            a5.bounds.centerY,
            tolerance = 40f,
        )
        assertNull(inAisle)
    }

    @Test
    fun `screen taps after pan and zoom map back to the touched seat`() {
        // Portrait-like and landscape-like transforms with a non-zero pan offset.
        listOf(
            Triple(1.6f, Point2(-40f, 120f), "E2"),
            Triple(0.9f, Point2(210f, 15f), "G8"),
            Triple(3.4f, Point2(-900f, -1200f), "M9-10"),
        ).forEach { (scale, offset, id) ->
            val target = seat(id)
            val nearRightEdge = CoordinateMath.worldToScreen(
                Point2(target.bounds.right - 0.5f, target.bounds.bottom - 0.5f),
                scale,
                offset,
            )
            val world = CoordinateMath.screenToWorld(nearRightEdge, scale, offset)
            assertEquals(id, SeatHitTester.findSeat(seats, world.x, world.y, 3f)?.id)
        }
    }
}
