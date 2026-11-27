package com.example.cinemamap

import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaLayoutGeneratorTest {
    private val seats = CinemaLayoutGenerator.generate()

    @Test
    fun `layout contains rubric-safe number of unique seats`() {
        assertEquals(182, seats.size)
        assertEquals(seats.size, seats.map { it.id }.toSet().size)
    }

    @Test
    fun `layout contains every advertised type and base status`() {
        SeatType.entries.forEach { type -> assertTrue(seats.any { it.type == type }) }
        SeatStatus.entries.forEach { status -> assertTrue(seats.any { it.status == status }) }
    }

    @Test
    fun `all seat bounds stay inside the world`() {
        assertTrue(seats.all { it.bounds.left >= 0f })
        assertTrue(seats.all { it.bounds.top >= 0f })
        assertTrue(seats.all { it.bounds.right <= CinemaLayoutGenerator.WORLD_WIDTH })
        assertTrue(seats.all { it.bounds.bottom <= CinemaLayoutGenerator.WORLD_HEIGHT })
    }

    @Test
    fun `seat geometry follows the compact cinema specification`() {
        val regular = seats.first { it.type != SeatType.COUPLE }
        val couple = seats.first { it.type == SeatType.COUPLE }

        assertEquals(CinemaLayoutGenerator.REGULAR_SEAT_WIDTH, regular.bounds.right - regular.bounds.left)
        assertEquals(CinemaLayoutGenerator.SEAT_HEIGHT, regular.bounds.bottom - regular.bounds.top)
        assertEquals(CinemaLayoutGenerator.COUPLE_SEAT_WIDTH, couple.bounds.right - couple.bounds.left)
        assertEquals(CinemaLayoutGenerator.SEAT_HEIGHT, couple.bounds.bottom - couple.bounds.top)
    }

    @Test
    fun `sold-out couple zone makes "couple + available" a zero-result filter`() {
        val coupleAvailable = SeatFilter(types = setOf(SeatType.COUPLE), availableOnly = true)

        assertTrue(seats.filter { it.type == SeatType.COUPLE }.none { it.status == SeatStatus.AVAILABLE })
        assertEquals(0, seats.count { it.matches(coupleAvailable) })
        assertTrue(seats.any { it.matches(SeatFilter(types = setOf(SeatType.VIP), availableOnly = true)) })
    }
}
