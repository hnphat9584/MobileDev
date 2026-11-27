package com.example.cinemamap.model

object CinemaLayoutGenerator {
    const val WORLD_WIDTH = 640f
    const val WORLD_HEIGHT = 638f
    const val REGULAR_SEAT_WIDTH = 28f
    const val COUPLE_SEAT_WIDTH = 62f
    const val SEAT_HEIGHT = 28f
    const val SEAT_GAP = 6f
    const val AISLE_WIDTH = 24f
    const val SEAT_AREA_LEFT = 44f
    const val REGULAR_TOP = 92f
    const val VIP_TOP = 290f
    const val COUPLE_TOP = 488f

    fun generate(): List<Seat> {
        val seats = mutableListOf<Seat>()
        val regularRows = ('A'..'J').toList()

        regularRows.forEachIndexed { rowIndex, rowChar ->
            val type = if (rowIndex < 5) SeatType.STANDARD else SeatType.VIP
            val zone = if (type == SeatType.STANDARD) "Khu Standard" else "Khu VIP"
            val y = if (rowIndex < 5) {
                REGULAR_TOP + rowIndex * (SEAT_HEIGHT + SEAT_GAP)
            } else {
                VIP_TOP + (rowIndex - 5) * (SEAT_HEIGHT + SEAT_GAP)
            }

            repeat(15) { columnIndex ->
                val aisleOffset = when {
                    columnIndex >= 10 -> AISLE_WIDTH * 2f
                    columnIndex >= 5 -> AISLE_WIDTH
                    else -> 0f
                }
                val x = SEAT_AREA_LEFT + columnIndex * (REGULAR_SEAT_WIDTH + SEAT_GAP) +
                    aisleOffset
                val serial = seats.size
                seats += Seat(
                    id = "$rowChar${columnIndex + 1}",
                    row = rowChar.toString(),
                    number = columnIndex + 1,
                    zone = zone,
                    type = type,
                    status = statusFor(serial),
                    bounds = WorldRect(
                        x,
                        y,
                        x + REGULAR_SEAT_WIDTH,
                        y + SEAT_HEIGHT,
                    ),
                )
            }
        }

        ('K'..'N').forEachIndexed { rowIndex, rowChar ->
            val y = COUPLE_TOP + rowIndex * (SEAT_HEIGHT + SEAT_GAP)
            repeat(8) { columnIndex ->
                val aisleOffset = if (columnIndex >= 4) AISLE_WIDTH else 0f
                val x = SEAT_AREA_LEFT + columnIndex * (COUPLE_SEAT_WIDTH + SEAT_GAP) +
                    aisleOffset
                val serial = seats.size
                seats += Seat(
                    id = "$rowChar${columnIndex + 1}",
                    row = rowChar.toString(),
                    number = columnIndex + 1,
                    zone = "Khu ghế đôi",
                    type = SeatType.COUPLE,
                    status = statusFor(serial),
                    bounds = WorldRect(
                        x,
                        y,
                        x + COUPLE_SEAT_WIDTH,
                        y + SEAT_HEIGHT,
                    ),
                )
            }
        }

        return seats
    }

    private fun statusFor(serial: Int): SeatStatus = when {
        serial % 19 == 0 -> SeatStatus.LOCKED
        serial % 5 == 0 -> SeatStatus.BOOKED
        else -> SeatStatus.AVAILABLE
    }
}

