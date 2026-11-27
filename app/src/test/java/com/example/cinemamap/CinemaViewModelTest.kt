package com.example.cinemamap

import androidx.lifecycle.SavedStateHandle
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.ui.CinemaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaViewModelTest {
    @Test
    fun `selection and filter restore from saved state`() {
        val savedState = SavedStateHandle()
        val initial = CinemaViewModel(savedState)
        val availableSeat = initial.uiState.value.seats.first {
            it.status == SeatStatus.AVAILABLE
        }

        initial.toggleSeat(availableSeat)
        initial.setTypeFilter(SeatType.VIP, enabled = true)
        initial.setTypeFilter(SeatType.STANDARD, enabled = true)
        initial.setAvailableOnly(true)

        val restored = CinemaViewModel(savedState).uiState.value

        assertTrue(availableSeat.id in restored.selectedIds)
        assertEquals(
            SeatFilter(types = setOf(SeatType.VIP, SeatType.STANDARD), availableOnly = true),
            restored.filter,
        )
    }

    @Test
    fun `toggling the same seat twice leaves no duplicate selection`() {
        val viewModel = CinemaViewModel(SavedStateHandle())
        val seat = viewModel.uiState.value.seats.first {
            it.status == SeatStatus.AVAILABLE
        }

        viewModel.toggleSeat(seat)
        viewModel.toggleSeat(seat)

        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `remove seat updates current and persisted selection`() {
        val savedState = SavedStateHandle()
        val viewModel = CinemaViewModel(savedState)
        val seat = viewModel.uiState.value.seats.first()

        viewModel.toggleSeat(seat)
        viewModel.removeSeat(seat.id)

        assertFalse(seat.id in viewModel.uiState.value.selectedIds)
        assertFalse(seat.id in CinemaViewModel(savedState).uiState.value.selectedIds)
    }

    @Test
    fun `unknown saved seat types are ignored`() {
        val savedState = SavedStateHandle(
            mapOf("seat_filter_types" to arrayOf("REMOVED_TYPE", SeatType.VIP.name)),
        )

        assertEquals(
            SeatFilter(types = setOf(SeatType.VIP)),
            CinemaViewModel(savedState).uiState.value.filter,
        )
    }

    @Test
    fun `clearing the filter keeps the selection`() {
        val viewModel = CinemaViewModel(SavedStateHandle())
        val pair = viewModel.suggestPair()
        viewModel.setTypeFilter(SeatType.COUPLE, enabled = true)
        viewModel.setAvailableOnly(true)

        viewModel.clearFilter()

        assertEquals(SeatFilter.ALL, viewModel.uiState.value.filter)
        assertEquals(pair.map { it.id }.toSet(), viewModel.uiState.value.selectedIds)
    }

    @Test
    fun `suggested pair is selected and restored`() {
        val savedState = SavedStateHandle()
        val viewModel = CinemaViewModel(savedState)

        val recommendation = viewModel.suggestPair()
        val restoredSelection = CinemaViewModel(savedState).uiState.value.selectedIds

        assertEquals(2, recommendation.size)
        assertEquals(recommendation.map { it.id }.toSet(), restoredSelection)
    }
}

