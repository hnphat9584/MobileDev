package com.example.cinemamap.ui

import android.graphics.Bitmap

/** Holds one short-lived frame while AppCompat recreates the activity for a theme change. */
object ThemeSwitchSnapshot {
    const val OVERLAY_TAG = "theme_switch_snapshot_overlay"

    private var bitmap: Bitmap? = null

    @Synchronized
    fun put(snapshot: Bitmap) {
        bitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
        bitmap = snapshot
    }

    @Synchronized
    fun take(): Bitmap? = bitmap.also { bitmap = null }

    @Synchronized
    fun clear() {
        bitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
        bitmap = null
    }
}
