package com.example.cinemamap.ui

internal const val FILTERED_SEAT_ALPHA_LIGHT = 77
internal const val FILTERED_SEAT_ALPHA_DARK = 115

internal fun filteredSeatAlpha(matchesFilter: Boolean, isDarkTheme: Boolean): Int =
    if (matchesFilter) 255 else if (isDarkTheme) FILTERED_SEAT_ALPHA_DARK else FILTERED_SEAT_ALPHA_LIGHT
