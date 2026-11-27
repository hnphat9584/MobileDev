package com.example.cinemamap.model

import kotlin.math.abs

object SeatGuidance {
    fun recommendPair(seats: List<Seat>, selectedIds: Set<String>): List<Seat> {
        val selectedSeats = seats.filter { it.id in selectedIds }
        return when (selectedSeats.size) {
            0 -> availablePairs(seats).minByOrNull(::pairScore).orEmpty()
            1 -> adjacentSeatFor(selectedSeats.single(), seats)?.let { adjacent ->
                listOf(selectedSeats.single(), adjacent).sortedBy(Seat::number)
            }.orEmpty()
            else -> emptyList()
        }
    }

    private fun availablePairs(seats: List<Seat>): List<List<Seat>> = seats
        .asSequence()
        .filter { seat ->
            seat.status == SeatStatus.AVAILABLE && seat.type != SeatType.COUPLE
        }
        .groupBy(Seat::row)
        .values
        .flatMap { rowSeats ->
            rowSeats.sortedBy(Seat::number)
                .zipWithNext()
                .filter { (first, second) -> areAdjacent(first, second) }
                .map { (first, second) -> listOf(first, second) }
        }

    private fun adjacentSeatFor(selected: Seat, seats: List<Seat>): Seat? {
        if (selected.type == SeatType.COUPLE) return null
        return seats.asSequence()
            .filter { candidate ->
                candidate.status == SeatStatus.AVAILABLE &&
                    candidate.id != selected.id &&
                    areAdjacent(selected, candidate)
            }
            .minByOrNull { candidate -> pairScore(listOf(selected, candidate)) }
    }

    private fun areAdjacent(first: Seat, second: Seat): Boolean {
        if (first.row != second.row || first.type != second.type) return false
        if (abs(first.number - second.number) != 1) return false
        val (left, right) = if (first.bounds.left <= second.bounds.left) {
            first to second
        } else {
            second to first
        }
        return right.bounds.left - left.bounds.right <= MAX_PAIR_GAP
    }

    private fun pairScore(pair: List<Seat>): Float {
        val centerX = pair.map { it.bounds.centerX }.average().toFloat()
        val centerY = pair.map { it.bounds.centerY }.average().toFloat()
        val horizontalPenalty = abs(centerX - ROOM_CENTER_X) / CinemaLayoutGenerator.WORLD_WIDTH
        val distancePenalty = abs(centerY - IDEAL_VIEWING_Y) / CinemaLayoutGenerator.WORLD_HEIGHT
        return horizontalPenalty * 2f + distancePenalty
    }

    private const val MAX_PAIR_GAP = 32f
    private const val IDEAL_VIEWING_Y = 720f
    private const val ROOM_CENTER_X = CinemaLayoutGenerator.WORLD_WIDTH / 2f
}
