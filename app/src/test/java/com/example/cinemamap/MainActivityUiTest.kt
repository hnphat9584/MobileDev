package com.example.cinemamap

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinemamap.ui.CinemaMapView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.hamcrest.Matchers.containsString
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.Shadows.shadowOf
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class MainActivityUiTest {
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun close() {
        scenario.close()
    }

    @Test
    fun `compact legend and primary controls remain visible`() {
        onView(withText("Sơ đồ ghế")).check(matches(isDisplayed()))
        onView(withText("Phòng 2 • 19:30 • 2D Phụ đề")).check(matches(isDisplayed()))
        onView(withContentDescription("Quay lại")).check(matches(isDisplayed()))
        onView(withId(R.id.cinemaMap)).check(matches(isDisplayed()))
        onView(withId(R.id.filterButton)).check(matches(isDisplayed()))
        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế")))
        onView(withId(R.id.resetButton)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))
    }

    @Test
    fun `filter survives activity recreation`() {
        onView(withId(R.id.filterButton)).perform(click())
        onView(withText("Ghế VIP")).perform(click())
        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế: Ghế VIP")))

        scenario.recreate()

        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế: Ghế VIP")))
    }

    @Test
    fun `quick filter exposes a clear action without losing the map`() {
        onView(withId(R.id.clearFilterChip)).check(matches(withEffectiveVisibility(GONE)))

        onView(withId(R.id.filterVipChip)).perform(click())

        onView(withId(R.id.filterVipChip)).check(matches(isChecked()))
        onView(withId(R.id.clearFilterChip)).check(matches(isDisplayed()))
        onView(withId(R.id.cinemaMap)).check(matches(isDisplayed()))

        onView(withId(R.id.clearFilterChip)).perform(click())

        onView(withId(R.id.clearFilterChip)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.filterVipChip)).check(matches(org.hamcrest.Matchers.not(isChecked())))
        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế")))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-xxhdpi")
    fun `landscape starts with room overview then focuses a seat for selection`() {
        onView(withId(R.id.landscapeHeader)).check(matches(isDisplayed()))
        onView(withText("PHI VỤ BÊN CẢNG")).check(matches(isDisplayed()))
        onView(withId(R.id.backButton)).check(matches(isDisplayed()))
        onView(withId(R.id.quickFilterGroup)).check(matches(isDisplayed()))
        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế")))
        onView(withId(R.id.legendCard)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.root))
            .check(matches(isAssignableFrom(androidx.coordinatorlayout.widget.CoordinatorLayout::class.java)))
        onView(withId(R.id.legendToggleButton))
            .check(matches(withContentDescription("Mở chú giải")))
        onView(withId(R.id.selectionPanelButton))
            .check(matches(withContentDescription(containsString("Mở danh sách ghế"))))
        onView(withId(R.id.resetButton)).check(matches(withEffectiveVisibility(GONE)))

        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue(
                "Overview seats should stay compact enough to show the whole room",
                map.currentSeatWidthDp < 28f,
            )
            assertTrue(map.shouldZoomBeforeSelection)
            assertFalse("The default landscape overview should not require panning", map.canPanVertically)
            map.focusOnSeat("G8")
        }

        shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)

        onView(withId(R.id.legendToggleButton))
            .check(matches(withContentDescription("Mở chú giải")))
        onView(withId(R.id.resetButton)).check(matches(isDisplayed()))

        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue(map.currentSeatWidthDp >= 32f)
            assertFalse(map.shouldZoomBeforeSelection)
            assertTrue("Focused seat mode should allow panning", map.canPanVertically)
        }

        onView(withId(R.id.selectionPanelButton)).perform(click())
        onView(withId(R.id.landscapeSelectionPanel)).check(matches(isDisplayed()))
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummary))
            .check(matches(withText(containsString("Đã chọn 2 ghế"))))
        onView(withId(R.id.suggestPairButton))
            .check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.continueButton)).check(matches(isEnabled()))
        onView(withId(R.id.selectionPanelButton)).perform(click())
        onView(withId(R.id.selectionPanelButton))
            .check(matches(withContentDescription(containsString("Mở danh sách ghế"))))
        onView(withId(R.id.resetButton)).perform(click())
        shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)
        onView(withId(R.id.resetButton)).check(matches(withEffectiveVisibility(GONE)))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-port-xxhdpi")
    fun `portrait state and collapsed legend survive recreation into landscape`() {
        onView(withId(R.id.filterButton)).perform(click())
        onView(withText("Ghế VIP")).perform(click())
        onView(withId(R.id.selectionSummary)).perform(click())
        shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)
        onView(withId(R.id.suggestPairButton)).perform(click())
        RuntimeEnvironment.setQualifiers("w800dp-h400dp-land-xxhdpi")
        scenario.recreate()

        onView(withId(R.id.landscapeHeader)).check(matches(isDisplayed()))
        onView(withId(R.id.root))
            .check(matches(isAssignableFrom(androidx.coordinatorlayout.widget.CoordinatorLayout::class.java)))
        onView(withId(R.id.filterButton)).check(matches(withText("Loại ghế: Ghế VIP")))
        onView(withId(R.id.legendToggleButton))
            .check(matches(withContentDescription("Mở chú giải")))
        onView(withId(R.id.legendCard)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.selectionPanelButton)).perform(click())
        onView(withId(R.id.selectionSummary))
            .check(matches(withText(containsString("Đã chọn 2 ghế"))))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-port-xxhdpi")
    fun `two quick taps near seat edges select exactly the touched seats`() {
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            // Near the right/bottom edge of E7, then immediately E8 (well inside double-tap time).
            tap(map, map.screenPointInSeat("E7", 0.92f, 0.92f)!!, downTime = 0L)
            tap(map, map.screenPointInSeat("E8", 0.1f, 0.5f)!!, downTime = 80L)
        }
        shadowOf(Looper.getMainLooper()).idle()

        onView(withId(R.id.selectionSummary))
            .check(matches(withText(containsString("Đã chọn 2 ghế"))))
        scenario.onActivity { activity ->
            val list = activity.findViewById<android.widget.LinearLayout>(R.id.selectionList)
            assertEquals(2, list.childCount)
            assertTrue(list.getChildAt(0).contentDescription.contains("E7"))
            assertTrue(list.getChildAt(1).contentDescription.contains("E8"))
        }
    }

    private fun tap(view: android.view.View, point: com.example.cinemamap.model.Point2, downTime: Long) {
        val down = android.view.MotionEvent.obtain(
            downTime, downTime, android.view.MotionEvent.ACTION_DOWN, point.x, point.y, 0,
        )
        val up = android.view.MotionEvent.obtain(
            downTime, downTime + 40L, android.view.MotionEvent.ACTION_UP, point.x, point.y, 0,
        )
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-xxhdpi")
    fun `landscape state survives recreation into portrait without crashing`() {
        onView(withId(R.id.filterVipChip)).perform(click())
        onView(withId(R.id.selectionPanelButton)).perform(click())
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummary))
            .check(matches(withText(containsString("Đã chọn 2 ghế"))))

        RuntimeEnvironment.setQualifiers("w400dp-h800dp-port-xxhdpi")
        scenario.recreate()

        onView(withId(R.id.bottomSheet)).check(matches(isDisplayed()))
        onView(withId(R.id.filterVipChip)).check(matches(isChecked()))
        onView(withId(R.id.selectionSummary))
            .check(matches(withText(containsString("Đã chọn 2 ghế"))))

        RuntimeEnvironment.setQualifiers("w800dp-h400dp-land-xxhdpi")
        scenario.recreate()

        onView(withId(R.id.filterVipChip)).check(matches(isChecked()))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h400dp-land-xxhdpi")
    fun `quick seat type filters remain explicit and survive recreation`() {
        onView(withId(R.id.filterVipChip)).perform(click())
        onView(withId(R.id.filterVipChip)).check(matches(isChecked()))
        onView(withId(R.id.filterButton))
            .check(matches(withText("Loại ghế: Ghế VIP")))

        scenario.recreate()

        onView(withId(R.id.filterVipChip)).check(matches(isChecked()))
        onView(withId(R.id.filterButton))
            .check(matches(withText("Loại ghế: Ghế VIP")))
    }
}

