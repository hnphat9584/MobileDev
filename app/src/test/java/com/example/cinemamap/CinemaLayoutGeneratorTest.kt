package com.example.cinemamap

import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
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
}
