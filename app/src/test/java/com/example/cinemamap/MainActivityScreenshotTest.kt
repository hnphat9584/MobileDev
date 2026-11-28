package com.example.cinemamap

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityScreenshotTest {
    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun defaultPortrait() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun defaultLandscape() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun landscapeSelectionPanel() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.selectionPanelButton)).perform(click())
            onView(withId(R.id.suggestPairButton)).perform(click())
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun portraitSelectionSheet() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.suggestPairButton)).perform(click())
            onView(withId(R.id.selectionSummaryRow)).perform(click())
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun portraitNoFilterResults() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.filterCoupleButton)).perform(click())
            onView(withId(R.id.availableOnlySwitch)).perform(click())
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-night-xxhdpi")
    fun darkPortrait() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-night-xxhdpi")
    fun darkPortraitCoupleFilter() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.filterCoupleButton)).perform(click())
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-night-xxhdpi")
    fun darkLandscape() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun portraitZoomedVip() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.filterVipButton)).perform(click())
            scenario.onActivity { activity ->
                activity.findViewById<com.example.cinemamap.ui.CinemaMapView>(R.id.cinemaMap)
                    .focusOnSeat("E8")
            }
            settle(scenario)
            onView(isRoot()).captureRoboImage()
        }
    }

    /**
     * Lets the entrance and other short UI animations finish, then dispatches one pre-draw pass
     * like a real frame would. Robolectric does not draw frames on its own, and CoordinatorLayout
     * re-anchors the legend/zoom band to the bottom sheet during pre-draw.
     */
    private fun settle(scenario: ActivityScenario<MainActivity>) {
        shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        scenario.onActivity { activity ->
            activity.window.decorView.viewTreeObserver.dispatchOnPreDraw()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }
}
