package com.example.cinemamap

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityScreenshotTest {
    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun defaultPortrait() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-xxhdpi")
    fun defaultLandscape() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-xxhdpi")
    fun landscapeSelectionPanel() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.selectionPanelButton)).perform(click())
            onView(withId(R.id.suggestPairButton)).perform(click())
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun portraitSelectionSheet() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.suggestPairButton)).perform(click())
            onView(withId(R.id.selectionSummaryRow)).perform(click())
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-xxhdpi")
    fun portraitNoFilterResults() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.filterCoupleButton)).perform(click())
            onView(withId(R.id.availableOnlySwitch)).perform(click())
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-night-xxhdpi")
    fun darkPortrait() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(isRoot()).captureRoboImage()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-night-xxhdpi")
    fun darkLandscape() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(isRoot()).captureRoboImage()
        }
    }
}

