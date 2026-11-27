package com.example.cinemamap

import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatGuidance
import com.example.cinemamap.model.SeatStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeatGuidanceTest {
    @Test
    fun `recommended pair is available adjacent and does not cross an aisle`() {
        val recommendation = SeatGuidance.recommendPair(
            CinemaLayoutGenerator.generate(),
            emptySet(),
        )

        assertEquals(2, recommendation.size)
        assertTrue(recommendation.all { it.status == SeatStatus.AVAILABLE })
        assertEquals(recommendation.first().row, recommendation.last().row)
        assertEquals(1, recommendation.last().number - recommendation.first().number)
        assertTrue(
            recommendation.last().bounds.left - recommendation.first().bounds.right <= 32f,
        )
    }

    @Test
    fun `recommendation completes one selected seat without replacing it`() {
        val seats = CinemaLayoutGenerator.generate()
        val initialPair = SeatGuidance.recommendPair(seats, emptySet())

        val completedPair = SeatGuidance.recommendPair(
            seats,
            setOf(initialPair.first().id),
        )

        assertEquals(2, completedPair.size)
        assertTrue(initialPair.first().id in completedPair.map(Seat::id))
    }

}
