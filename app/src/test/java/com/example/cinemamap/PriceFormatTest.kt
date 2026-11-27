package com.example.cinemamap

import com.example.cinemamap.model.PriceFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceFormatTest {
    @Test
    fun `formats VND with dot grouping and the dong sign`() {
        assertEquals("0 đ", PriceFormat.vnd(0))
        assertEquals("90.000 đ", PriceFormat.vnd(90_000))
        assertEquals("1.220.000 đ", PriceFormat.vnd(1_220_000))
    }
}
