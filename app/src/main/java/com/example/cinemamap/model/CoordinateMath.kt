package com.example.cinemamap.model

data class Point2(val x: Float, val y: Float)

object CoordinateMath {
    fun offsetForWorldYAtScreenY(worldY: Float, scale: Float, screenY: Float): Float =
        screenY - worldY * scale

    fun isAboveViewport(worldY: Float, scale: Float, offsetY: Float): Boolean =
        worldY * scale + offsetY < 0f

    fun worldToScreen(world: Point2, scale: Float, offset: Point2): Point2 = Point2(
        x = world.x * scale + offset.x,
        y = world.y * scale + offset.y,
    )

    fun screenToWorld(screen: Point2, scale: Float, offset: Point2): Point2 = Point2(
        x = (screen.x - offset.x) / scale,
        y = (screen.y - offset.y) / scale,
    )

    fun offsetAfterZoom(
        focus: Point2,
        oldScale: Float,
        newScale: Float,
        oldOffset: Point2,
    ): Point2 {
        val worldAtFocus = screenToWorld(focus, oldScale, oldOffset)
        return Point2(
            x = focus.x - worldAtFocus.x * newScale,
            y = focus.y - worldAtFocus.y * newScale,
        )
    }
}

