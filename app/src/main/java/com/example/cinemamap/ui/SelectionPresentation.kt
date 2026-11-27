package com.example.cinemamap.ui

import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches

data class SelectionPresentation(
    val seats: List<Seat>,
    val total: Int,
    val visibleCount: Int,
    val matchingSeatCount: Int,
    val showPairSuggestion: Boolean,
) {
    val selectedCount: Int
        get() = seats.size

    val canContinue: Boolean
        get() = seats.isNotEmpty()

    val hasMatchingSeats: Boolean
        get() = matchingSeatCount > 0
}

fun CinemaUiState.toSelectionPresentation(): SelectionPresentation {
    val selectedSeats = seats
        .filter { seat -> seat.id in selectedIds }
        .sortedWith(compareBy<Seat> { seat -> seat.row }.thenBy { seat -> seat.number })

    return SelectionPresentation(
        seats = selectedSeats,
        total = selectedSeats.sumOf { seat -> seat.type.price },
        visibleCount = selectedSeats.count { seat -> seat.matches(filter) },
        matchingSeatCount = seats.count { seat -> seat.matches(filter) },
        showPairSuggestion = when {
            selectedSeats.isEmpty() -> true
            selectedSeats.size == 1 -> selectedSeats.single().type != SeatType.COUPLE
            else -> false
        },
    )
}
