package com.example.cinemamap.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatGuidance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CinemaUiState(
    val seats: List<Seat>,
    val selectedIds: Set<String>,
    val filter: SeatFilter,
)

class CinemaViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val seats = CinemaLayoutGenerator.generate()
    private val restoredSelection =
        savedStateHandle.get<Array<String>>(KEY_SELECTED)?.toSet().orEmpty()
    private val restoredFilter = savedStateHandle.get<String>(KEY_FILTER)
        ?.let { name -> SeatFilter.entries.firstOrNull { it.name == name } }
        ?: SeatFilter.ALL

    private val _uiState = MutableStateFlow(
        CinemaUiState(
            seats = seats,
            selectedIds = restoredSelection,
            filter = restoredFilter,
        )
    )
    val uiState: StateFlow<CinemaUiState> = _uiState.asStateFlow()

    fun toggleSeat(seat: Seat) {
        val nextSelection = _uiState.value.selectedIds.toMutableSet().apply {
            if (!add(seat.id)) remove(seat.id)
        }
        updateSelection(nextSelection)
    }

    fun removeSeat(seatId: String) {
        updateSelection(_uiState.value.selectedIds - seatId)
    }

    fun suggestPair(): List<Seat> {
        val state = _uiState.value
        val recommendation = SeatGuidance.recommendPair(state.seats, state.selectedIds)
        if (recommendation.isNotEmpty()) {
            updateSelection(state.selectedIds + recommendation.map(Seat::id))
        }
        return recommendation
    }

    fun setFilter(filter: SeatFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
        savedStateHandle[KEY_FILTER] = filter.name
    }

    private fun updateSelection(selection: Set<String>) {
        _uiState.value = _uiState.value.copy(selectedIds = selection)
        savedStateHandle[KEY_SELECTED] = selection.toTypedArray()
    }

    private companion object {
        const val KEY_SELECTED = "selected_ids"
        const val KEY_FILTER = "seat_filter"
    }
}
