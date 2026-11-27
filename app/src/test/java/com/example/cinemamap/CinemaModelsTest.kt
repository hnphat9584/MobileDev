package com.example.cinemamap

import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.WorldRect
import com.example.cinemamap.model.matches
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaModelsTest {
    private val seat = Seat(
        id = "F7",
        row = "F",
        number = 7,
        zone = "Khu VIP",
        type = SeatType.VIP,
        status = SeatStatus.BOOKED,
        bounds = WorldRect(10f, 20f, 30f, 40f),
    )

    @Test
    fun `world rectangle includes edges and optional hit tolerance`() {
        assertTrue(seat.bounds.contains(10f, 20f))
        assertTrue(seat.bounds.contains(30f, 40f))
        assertFalse(seat.bounds.contains(8f, 19f))
        assertTrue(seat.bounds.contains(8f, 19f, tolerance = 2f))
    }

    @Test
    fun `seat filter matches type and status independently`() {
        val expectedMatches = setOf(
            SeatFilter.ALL,
            SeatFilter.VIP,
            SeatFilter.BOOKED,
        )

        SeatFilter.entries.forEach { filter ->
            if (filter in expectedMatches) {
                assertTrue("Expected $filter to match", seat.matches(filter))
            } else {
                assertFalse("Expected $filter not to match", seat.matches(filter))
            }
        }
    }
}
