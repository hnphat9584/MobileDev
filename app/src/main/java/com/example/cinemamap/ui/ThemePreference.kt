package com.example.cinemamap.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

/**
 * Light/dark choice made with the header toggle. Until the user taps it the app follows the
 * system setting; after that the explicit choice is stored and applied on every launch.
 */
object ThemePreference {
    private const val PREFS = "cinema_prefs"
    private const val KEY_NIGHT_MODE = "night_mode"

    /** Applies the stored choice. Call before `super.onCreate` so no extra recreation happens. */
    fun applySaved(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        if (AppCompatDelegate.getDefaultNightMode() != saved) {
            AppCompatDelegate.setDefaultNightMode(saved)
        }
    }

    fun isNight(context: Context): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    /** Switches to the opposite of what is on screen now and remembers it. */
    fun toggle(context: Context) {
        val mode = if (isNight(context)) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_NIGHT_MODE, mode)
            .apply()
        // Android 12+: also tell the system, so the launch splash uses the same theme next time.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
                if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
                    UiModeManager.MODE_NIGHT_YES
                } else {
                    UiModeManager.MODE_NIGHT_NO
                },
            )
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
