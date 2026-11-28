package com.example.cinemamap

import com.example.cinemamap.ui.filteredSeatAlpha
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterAlphaTest {
    @Test
    fun nonMatchingSeatUsesThemeSpecificAlpha() {
        assertEquals(77, filteredSeatAlpha(matchesFilter = false, isDarkTheme = false))
        assertEquals(115, filteredSeatAlpha(matchesFilter = false, isDarkTheme = true))
    }

    @Test
    fun matchingSeatRemainsOpaqueInBothThemes() {
        assertEquals(255, filteredSeatAlpha(matchesFilter = true, isDarkTheme = false))
        assertEquals(255, filteredSeatAlpha(matchesFilter = true, isDarkTheme = true))
    }
}
