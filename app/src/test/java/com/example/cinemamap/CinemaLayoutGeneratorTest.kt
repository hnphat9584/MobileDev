package com.example.cinemamap

import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
import com.example.cinemamap.model.spokenId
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
    fun `couple pills are numbered as seat pairs and every other seat singly`() {
        val coupleRowK = seats.filter { it.type == SeatType.COUPLE && it.row == "K" }.map { it.id }
        assertEquals(
            listOf("K1-2", "K3-4", "K5-6", "K7-8", "K9-10", "K11-12", "K13-14", "K15-16"),
            coupleRowK,
        )
        assertTrue(seats.filter { it.type == SeatType.COUPLE }.all { it.id.matches(Regex("[K-N]\\d+-\\d+")) })
        assertTrue(seats.filter { it.type != SeatType.COUPLE }.all { it.id.matches(Regex("[A-J]\\d+")) })
        assertEquals(listOf("F1", "F2", "F3"), seats.filter { it.row == "F" }.take(3).map { it.id })
        // TalkBack reads pairs as two seats instead of "K1 minus 2".
        assertEquals("K1 và K2", seats.first { it.id == "K1-2" }.spokenId)
        assertEquals("F3", seats.first { it.id == "F3" }.spokenId)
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
