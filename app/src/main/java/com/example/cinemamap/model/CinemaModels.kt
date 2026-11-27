package com.example.cinemamap.model

data class WorldRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun contains(x: Float, y: Float, tolerance: Float = 0f): Boolean =
        x >= left - tolerance && x <= right + tolerance &&
            y >= top - tolerance && y <= bottom + tolerance
}

enum class SeatType(val label: String, val shortLabel: String, val price: Int) {
    STANDARD("Ghế thường", "S", 90_000),
    VIP("Ghế VIP", "V", 130_000),
    COUPLE("Ghế đôi", "C", 220_000),
}

enum class SeatStatus(val label: String) {
    AVAILABLE("Trống"),
    BOOKED("Đã đặt"),
    LOCKED("Bị khoá"),
}

data class Seat(
    val id: String,
    val row: String,
    val number: Int,
    val zone: String,
    val type: SeatType,
    val status: SeatStatus,
    val bounds: WorldRect,
)

/**
 * Combined filter: a seat matches when its type is one of [types] (an empty set means
 * every type) AND, when [availableOnly] is on, it is still available.
 */
data class SeatFilter(
    val types: Set<SeatType> = emptySet(),
    val availableOnly: Boolean = false,
) {
    val isActive: Boolean
        get() = types.isNotEmpty() || availableOnly

    fun withType(type: SeatType, enabled: Boolean): SeatFilter =
        copy(types = if (enabled) types + type else types - type)

    companion object {
        val ALL = SeatFilter()
    }
}

fun Seat.matches(filter: SeatFilter): Boolean =
    (filter.types.isEmpty() || type in filter.types) &&
        (!filter.availableOnly || status == SeatStatus.AVAILABLE)
