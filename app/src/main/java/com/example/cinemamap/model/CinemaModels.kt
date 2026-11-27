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
    STANDARD("Ghế Standard", "S", 90_000),
    VIP("Ghế VIP", "V", 130_000),
    COUPLE("Ghế đôi", "C", 220_000),
}

enum class SeatStatus(val label: String) {
    AVAILABLE("Trống"),
    BOOKED("Đã đặt"),
    LOCKED("Bị khóa"),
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

enum class SeatFilter(val label: String) {
    ALL("Tất cả"),
    STANDARD("Ghế Standard"),
    VIP("Ghế VIP"),
    COUPLE("Ghế đôi"),
    AVAILABLE("Chỉ ghế trống"),
    BOOKED("Đã đặt"),
    LOCKED("Bị khóa"),
}

fun Seat.matches(filter: SeatFilter): Boolean = when (filter) {
    SeatFilter.ALL -> true
    SeatFilter.STANDARD -> type == SeatType.STANDARD
    SeatFilter.VIP -> type == SeatType.VIP
    SeatFilter.COUPLE -> type == SeatType.COUPLE
    SeatFilter.AVAILABLE -> status == SeatStatus.AVAILABLE
    SeatFilter.BOOKED -> status == SeatStatus.BOOKED
    SeatFilter.LOCKED -> status == SeatStatus.LOCKED
}

