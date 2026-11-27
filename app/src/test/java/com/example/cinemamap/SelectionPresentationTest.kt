package com.example.cinemamap

import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.WorldRect
import com.example.cinemamap.ui.CinemaUiState
import com.example.cinemamap.ui.toSelectionPresentation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionPresentationTest {
    private val standard = seat("B2", "B", 2, SeatType.STANDARD)
    private val vip = seat("A1", "A", 1, SeatType.VIP)
    private val couple = seat("K1-2", "K", 1, SeatType.COUPLE)

    @Test
    fun `empty selection offers suggestion and disables continue`() {
        val result = state(selectedIds = emptySet()).toSelectionPresentation()

        assertTrue(result.seats.isEmpty())
        assertEquals(0, result.total)
        assertEquals(0, result.visibleCount)
        assertEquals(3, result.matchingSeatCount)
        assertTrue(result.hasMatchingSeats)
        assertTrue(result.showPairSuggestion)
        assertFalse(result.canContinue)
    }

    @Test
    fun `selected seats are sorted and summarized against active filter`() {
        val result = state(
            selectedIds = setOf(standard.id, vip.id),
            filter = SeatFilter(types = setOf(SeatType.VIP)),
        ).toSelectionPresentation()

        assertEquals(listOf(vip.id, standard.id), result.seats.map(Seat::id))
        assertEquals(2, result.selectedCount)
        assertEquals(SeatType.VIP.price + SeatType.STANDARD.price, result.total)
        assertEquals(1, result.visibleCount)
        assertFalse(result.showPairSuggestion)
        assertTrue(result.canContinue)
    }

    @Test
    fun `presentation reports when an active filter has no matching seats`() {
        val onlyStandardState = CinemaUiState(
            seats = listOf(standard),
            selectedIds = setOf(standard.id),
            filter = SeatFilter(types = setOf(SeatType.VIP)),
        )

        val result = onlyStandardState.toSelectionPresentation()

        assertEquals(0, result.matchingSeatCount)
        assertFalse(result.hasMatchingSeats)
        assertEquals(listOf(standard.id), result.seats.map(Seat::id))
        assertTrue(result.canContinue)
    }

    @Test
    fun `single standard seat keeps pair suggestion available`() {
        val result = state(selectedIds = setOf(standard.id)).toSelectionPresentation()

        assertTrue(result.showPairSuggestion)
    }

    @Test
    fun `single couple seat does not offer another pair`() {
        val result = state(selectedIds = setOf(couple.id)).toSelectionPresentation()

        assertFalse(result.showPairSuggestion)
    }

    private fun state(
        selectedIds: Set<String>,
        filter: SeatFilter = SeatFilter.ALL,
    ) = CinemaUiState(
        seats = listOf(standard, vip, couple),
        selectedIds = selectedIds,
        filter = filter,
    )

    private fun seat(id: String, row: String, number: Int, type: SeatType) = Seat(
        id = id,
        row = row,
        number = number,
        type = type,
        status = SeatStatus.AVAILABLE,
        zone = "Khu ${type.label}",
        bounds = WorldRect(0f, 0f, 10f, 10f),
    )
}
