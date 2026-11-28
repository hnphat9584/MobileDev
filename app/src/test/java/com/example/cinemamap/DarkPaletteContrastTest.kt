package com.example.cinemamap

import android.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "night")
class DarkPaletteContrastTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `dark surface tokens match the approved palette`() {
        assertColor(R.color.bg, "#1C1814")
        assertColor(R.color.surface_raised, "#28221D")
        assertColor(R.color.surface_sunken, "#231E1A")
        assertColor(R.color.border_subtle, "#3A332C")
        assertColor(R.color.border_default, "#5A5147")
    }

    @Test
    fun `dark text and icon pairs meet WCAG contrast`() {
        val surfaces = intArrayOf(R.color.bg, R.color.surface_raised, R.color.surface_sunken)
        surfaces.forEach { surface ->
            assertContrast(R.color.text_primary, surface, 4.5)
            assertContrast(R.color.text_secondary, surface, 4.5)
            assertContrast(R.color.icon_muted, surface, 3.0)
        }
        assertContrast(R.color.on_primary, R.color.primary, 4.5)
    }

    private fun assertColor(resource: Int, expected: String) {
        assertEquals(Color.parseColor(expected), ContextCompat.getColor(context, resource))
    }

    private fun assertContrast(foreground: Int, background: Int, minimum: Double) {
        val ratio = ColorUtils.calculateContrast(
            ContextCompat.getColor(context, foreground),
            ContextCompat.getColor(context, background),
        )
        assertTrue("Expected contrast >= $minimum but was $ratio", ratio >= minimum)
    }
}
