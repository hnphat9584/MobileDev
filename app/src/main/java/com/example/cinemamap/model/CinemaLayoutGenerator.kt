package com.example.cinemamap.model

object CinemaLayoutGenerator {
    const val WORLD_WIDTH = 1_420f
    const val WORLD_HEIGHT = 1_280f

    fun generate(): List<Seat> {
        val seats = mutableListOf<Seat>()
        val regularRows = ('A'..'J').toList()

        regularRows.forEachIndexed { rowIndex, rowChar ->
            val type = if (rowIndex < 5) SeatType.STANDARD else SeatType.VIP
            val zone = if (type == SeatType.STANDARD) "Khu Standard" else "Khu VIP"
            val y = 260f + rowIndex * 67f

            repeat(15) { columnIndex ->
                val aisleOffset = when {
                    columnIndex >= 10 -> 128f
                    columnIndex >= 5 -> 64f
                    else -> 0f
                }
                val x = 116f + columnIndex * 72f + aisleOffset
                val serial = seats.size
                seats += Seat(
                    id = "$rowChar${columnIndex + 1}",
                    row = rowChar.toString(),
                    number = columnIndex + 1,
                    zone = zone,
                    type = type,
                    status = statusFor(serial),
                    bounds = WorldRect(x, y, x + 52f, y + 44f),
                )
            }
        }

        ('K'..'N').forEachIndexed { rowIndex, rowChar ->
            val y = 990f + rowIndex * 66f
            repeat(8) { columnIndex ->
                val aisleOffset = if (columnIndex >= 4) 68f else 0f
                val x = 116f + columnIndex * 142f + aisleOffset
                val serial = seats.size
                seats += Seat(
                    id = "$rowChar${columnIndex + 1}",
                    row = rowChar.toString(),
                    number = columnIndex + 1,
                    zone = "Khu ghế đôi",
                    type = SeatType.COUPLE,
                    status = statusFor(serial),
                    bounds = WorldRect(x, y, x + 116f, y + 44f),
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

