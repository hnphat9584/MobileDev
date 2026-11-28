package com.example.cinemamap

import com.example.cinemamap.model.CoordinateMath
import com.example.cinemamap.model.Point2
import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateMathTest {
    @Test
    fun `screen reveal offset places baseline at requested screen position`() {
        val offset = CoordinateMath.offsetForWorldYAtScreenY(44f, 2.5f, 72f)

        assertEquals(72f, 44f * 2.5f + offset, 0.001f)
    }

    @Test
    fun `screen direction appears only after baseline moves above viewport`() {
        assertEquals(false, CoordinateMath.isAboveViewport(44f, 2f, -80f))
        assertEquals(true, CoordinateMath.isAboveViewport(44f, 2f, -90f))
    }

    @Test
    fun `screen and world conversions are inverse operations`() {
        val world = Point2(412.5f, 807.25f)
        val offset = Point2(-133f, 49f)
        val scale = 1.73f

        val screen = CoordinateMath.worldToScreen(world, scale, offset)
        val restored = CoordinateMath.screenToWorld(screen, scale, offset)

        assertEquals(world.x, restored.x, 0.001f)
        assertEquals(world.y, restored.y, 0.001f)
    }

    @Test
    fun `zoom keeps world coordinate under focal point stable`() {
        val focus = Point2(540f, 360f)
        val oldOffset = Point2(-215f, -90f)
        val oldScale = 0.9f
        val newScale = 2.4f
        val worldBefore = CoordinateMath.screenToWorld(focus, oldScale, oldOffset)

        val newOffset = CoordinateMath.offsetAfterZoom(
            focus = focus,
            oldScale = oldScale,
            newScale = newScale,
            oldOffset = oldOffset,
        )
        val worldAfter = CoordinateMath.screenToWorld(focus, newScale, newOffset)

        assertEquals(worldBefore.x, worldAfter.x, 0.001f)
        assertEquals(worldBefore.y, worldAfter.y, 0.001f)
    }
}

