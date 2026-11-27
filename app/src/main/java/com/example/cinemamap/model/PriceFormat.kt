package com.example.cinemamap.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formats VND as "90.000 đ" (dot grouping, no decimals), independent of the device locale. */
object PriceFormat {
    private val formatter = DecimalFormat(
        "#,##0",
        DecimalFormatSymbols(Locale.ROOT).apply { groupingSeparator = '.' },
    )

    fun vnd(amount: Int): String = formatter.format(amount.toLong()) + " đ"
}
