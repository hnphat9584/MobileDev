package com.example.cinemamap

import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.WorldRect
import com.example.cinemamap.model.matches
import org.junit.Assert.assertEquals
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
    fun `empty filter matches everything`() {
        assertTrue(seat.matches(SeatFilter.ALL))
        assertFalse(SeatFilter.ALL.isActive)
    }

    @Test
    fun `seat types combine with OR`() {
        assertTrue(seat.matches(SeatFilter(types = setOf(SeatType.VIP))))
        assertTrue(seat.matches(SeatFilter(types = setOf(SeatType.STANDARD, SeatType.VIP))))
        assertFalse(seat.matches(SeatFilter(types = setOf(SeatType.STANDARD, SeatType.COUPLE))))
    }

    @Test
    fun `available only combines with the type set using AND`() {
        val bookedVip = SeatFilter(types = setOf(SeatType.VIP), availableOnly = true)
        assertFalse(seat.matches(bookedVip))
        assertTrue(seat.copy(status = SeatStatus.AVAILABLE).matches(bookedVip))
        assertFalse(seat.copy(status = SeatStatus.LOCKED).matches(SeatFilter(availableOnly = true)))
    }

    @Test
    fun `toggling a type keeps the other filter parts`() {
        val filter = SeatFilter(availableOnly = true)
            .withType(SeatType.VIP, enabled = true)
            .withType(SeatType.COUPLE, enabled = true)
            .withType(SeatType.VIP, enabled = false)
        assertEquals(setOf(SeatType.COUPLE), filter.types)
        assertTrue(filter.availableOnly)
        assertTrue(filter.isActive)
    }
}
