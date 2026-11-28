package com.example.cinemamap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import androidx.test.espresso.matcher.ViewMatchers.Visibility.INVISIBLE
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.isNotEnabled
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinemamap.model.Point2
import com.example.cinemamap.model.CinemaLayoutGenerator
import com.example.cinemamap.ui.CinemaMapView
import com.example.cinemamap.ui.ThemePreference
import com.example.cinemamap.ui.ThemeSwitchSnapshot
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-port-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
class MainActivityUiTest {
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        idle()
    }

    @After
    fun close() {
        scenario.close()
    }

    @Test
    fun `portrait shows header, filter controls, legend and a disabled reset`() {
        onView(withText("Phi vụ bến cảng")).check(matches(isDisplayed()))
        onView(withText("Phòng 2, 19:30, 2D phụ đề")).check(matches(isDisplayed()))
        onView(withContentDescription("Quay lại")).check(matches(isDisplayed()))
        onView(withId(R.id.cinemaMap)).check(matches(isDisplayed()))
        onView(withId(R.id.seatTypeGroup)).check(matches(isDisplayed()))
        onView(withId(R.id.availableOnlySwitch)).check(matches(isNotChecked()))
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))
        onView(withId(R.id.activeFilterRow)).check(matches(withEffectiveVisibility(INVISIBLE)))
        onView(withId(R.id.resetButton)).check(matches(isNotEnabled()))
        onView(withId(R.id.selectionSummary)).check(matches(withText("Chưa chọn ghế")))
    }

    @Test
    fun `light theme keeps screen light geometry but does not draw it`() {
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            drawOnce(map)
            val bounds = map.debugScreenLightBounds
            assertEquals(44f, bounds.top, 0.01f)
            val rowEBottom = CinemaLayoutGenerator.REGULAR_TOP +
                4 * (CinemaLayoutGenerator.SEAT_HEIGHT + CinemaLayoutGenerator.SEAT_GAP) +
                CinemaLayoutGenerator.SEAT_HEIGHT
            assertTrue(bounds.bottom >= rowEBottom)
            assertTrue(bounds.left >= 0f)
            assertTrue(bounds.right <= 640f)
            assertFalse(map.debugDrewScreenLight)
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w400dp-h800dp-port-night-xxhdpi")
    fun `dark theme draws the screen light trapezoid`() {
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            drawOnce(map)
            assertTrue(map.debugDrewScreenLight)
        }
    }

    @Test
    fun `zoom controls are three separate circular touch targets`() {
        scenario.onActivity { activity ->
            val controls = activity.findViewById<LinearLayout>(R.id.zoomControls)
            val expectedTarget = activity.resources.getDimensionPixelSize(R.dimen.touch_target)
            val expectedGap = activity.resources.getDimensionPixelSize(R.dimen.space_2)
            val expectedElevation = activity.resources.getDimension(R.dimen.elevation_level_1)

            assertEquals(3, controls.childCount)
            assertEquals(null, controls.background)
            for (index in 0 until controls.childCount) {
                val button = controls.getChildAt(index)
                assertEquals(expectedTarget, button.width)
                assertEquals(expectedTarget, button.height)
                assertEquals(expectedElevation, button.elevation, 0.01f)
                if (index > 0) {
                    val previous = controls.getChildAt(index - 1)
                    assertEquals(expectedGap, button.top - previous.bottom)
                }
            }
        }
    }

    @Test
    fun `seat types and available-only combine and survive recreation`() {
        onView(withId(R.id.filterVipButton)).perform(click())
        onView(withId(R.id.filterStandardButton)).perform(click())
        onView(withId(R.id.availableOnlySwitch)).perform(click())
        onView(withId(R.id.activeFilterText))
            .check(matches(withText("Thường, VIP, Còn trống ·")))

        scenario.recreate()
        idle()

        onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        onView(withId(R.id.filterStandardButton)).check(matches(isChecked()))
        onView(withId(R.id.filterCoupleButton)).check(matches(isNotChecked()))
        onView(withId(R.id.availableOnlySwitch)).check(matches(isChecked()))
        onView(withId(R.id.activeFilterText))
            .check(matches(withText("Thường, VIP, Còn trống ·")))
    }

    @Test
    fun `theme toggle switches to dark, keeps the selection and is remembered`() {
        try {
            onView(withContentDescription("Chuyển sang giao diện tối")).check(matches(isDisplayed()))
            onView(withId(R.id.suggestPairButton)).perform(click())

            onView(withId(R.id.themeToggleButton)).perform(click())
            idle()

            scenario.onActivity { activity ->
                assertTrue(ThemePreference.isNight(activity))
            }
            onView(withContentDescription("Chuyển sang giao diện sáng")).check(matches(isDisplayed()))
            onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode())

            // A new launch reads the stored choice back.
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            scenario.recreate()
            idle()
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode())
        } finally {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            RuntimeEnvironment.getApplication()
                .getSharedPreferences("cinema_prefs", Context.MODE_PRIVATE)
                .edit().clear().commit()
        }
    }

    @Test
    fun `theme switch preserves selection filter and camera then removes snapshot`() {
        try {
            onView(withId(R.id.suggestPairButton)).perform(click())
            onView(withId(R.id.filterVipButton)).perform(click())
            lateinit var expected: Triple<Float, Float, Float>
            scenario.onActivity { activity ->
                activity.findViewById<CinemaMapView>(R.id.cinemaMap).focusOnSeat("M9-10")
            }
            idle()
            scenario.onActivity { activity ->
                expected = activity.findViewById<CinemaMapView>(R.id.cinemaMap).debugTransform
            }

            onView(withId(R.id.themeToggleButton)).perform(click())
            idle()

            scenario.onActivity { activity ->
                assertTrue(ThemePreference.isNight(activity))
                val actual = activity.findViewById<CinemaMapView>(R.id.cinemaMap).debugTransform
                assertEquals(expected.first, actual.first, TRANSFORM_TOLERANCE_PX)
                assertEquals(expected.second, actual.second, TRANSFORM_TOLERANCE_PX)
                assertEquals(expected.third, actual.third, TRANSFORM_TOLERANCE_PX)
                assertNull(
                    activity.window.decorView.findViewWithTag<View>(
                        ThemeSwitchSnapshot.OVERLAY_TAG,
                    ),
                )
            }
            onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
            onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        } finally {
            ThemeSwitchSnapshot.clear()
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            RuntimeEnvironment.getApplication()
                .getSharedPreferences("cinema_prefs", Context.MODE_PRIVATE)
                .edit().clear().commit()
        }
    }

    @Test
    fun `quick filter off and on keeps the active-filter line visible`() {
        onView(withId(R.id.filterVipButton)).perform(click())
        idle()
        onView(withId(R.id.filterVipButton)).perform(click())
        // Let the "off" state render and its fade-out start (it lasts 180ms).
        shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
        onView(withId(R.id.filterVipButton)).perform(click())
        idle()

        onView(withId(R.id.activeFilterRow)).check(matches(isDisplayed()))
        scenario.onActivity { activity ->
            assertEquals(1f, activity.findViewById<View>(R.id.activeFilterRow).alpha, 0.01f)
        }
    }

    @Test
    fun `clearing the filter keeps the selection`() {
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.filterVipButton)).perform(click())
        onView(withId(R.id.activeFilterRow)).check(matches(isDisplayed()))

        onView(withId(R.id.clearFilterAction)).perform(click())

        onView(withId(R.id.activeFilterRow)).check(matches(withEffectiveVisibility(INVISIBLE)))
        onView(withId(R.id.filterVipButton)).check(matches(isNotChecked()))
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
    }

    @Test
    fun `couple plus available shows the no-result message with a clear action`() {
        onView(withId(R.id.emptyState)).check(matches(withEffectiveVisibility(GONE)))

        onView(withId(R.id.filterCoupleButton)).perform(click())
        onView(withId(R.id.availableOnlySwitch)).perform(click())

        onView(withId(R.id.emptyState)).check(matches(isDisplayed()))
        onView(withText("Không có ghế phù hợp")).check(matches(isDisplayed()))

        onView(withId(R.id.clearFilterButton)).perform(click())

        onView(withId(R.id.emptyState)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.availableOnlySwitch)).check(matches(isNotChecked()))
    }

    @Test
    fun `reset view returns to the overview without clearing filter or selection`() {
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.filterVipButton)).perform(click())
        onView(withId(R.id.zoomInButton)).perform(click())
        idle()
        onView(withId(R.id.resetButton)).check(matches(isEnabled()))
        scenario.onActivity { activity ->
            assertFalse(activity.findViewById<CinemaMapView>(R.id.cinemaMap).isAtDefaultTransform)
        }

        onView(withId(R.id.resetButton)).perform(click())
        idle()

        scenario.onActivity { activity ->
            assertTrue(activity.findViewById<CinemaMapView>(R.id.cinemaMap).isAtDefaultTransform)
        }
        onView(withId(R.id.resetButton)).check(matches(isNotEnabled()))
        onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `portrait screen direction reveals the screen without selecting a seat`() {
        assertScreenDirectionInteraction()
    }

    @Test
    fun `portrait legend follows overview scale and opens the full legend`() {
        assertLegendScaleBehavior()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun `landscape legend follows overview scale and opens the full legend`() {
        assertLegendScaleBehavior()
    }

    @Test
    fun `portrait legend hides when the sheet reaches half height`() {
        scenario.onActivity { activity ->
            val sheet = activity.findViewById<View>(R.id.bottomSheet)
            BottomSheetBehavior.from(sheet).state = BottomSheetBehavior.STATE_HALF_EXPANDED
        }
        idle()
        scenario.onActivity { activity ->
            assertEquals(0f, activity.findViewById<View>(R.id.legendStrip).alpha, 0.01f)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun `landscape screen direction reveals the screen without selecting a seat`() {
        assertScreenDirectionInteraction()
    }

    @Test
    fun `portrait filter changes preserve the current map transform`() {
        assertFilterChangesPreserveTransform()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun `landscape filter changes preserve the current map transform`() {
        assertFilterChangesPreserveTransform()
    }

    @Test
    fun `sheet expands to at most 60 percent and keeps its state across recreation`() {
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummaryRow)).perform(click())
        idle()

        scenario.onActivity { activity ->
            val sheet = activity.findViewById<View>(R.id.bottomSheet)
            val root = activity.findViewById<View>(R.id.root)
            assertEquals(BottomSheetBehavior.STATE_EXPANDED, BottomSheetBehavior.from(sheet).state)
            assertTrue("The sheet must never cover the whole map", sheet.height <= root.height * 0.61f)
            assertTrue(sheet.top > 0)
        }

        scenario.recreate()
        idle()

        scenario.onActivity { activity ->
            val sheet = activity.findViewById<View>(R.id.bottomSheet)
            assertEquals(BottomSheetBehavior.STATE_EXPANDED, BottomSheetBehavior.from(sheet).state)
        }
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
    }

    @Test
    fun `tapping a booked seat shows the in-app notice, then it hides itself`() {
        onView(withId(R.id.seatNotice)).check(matches(withEffectiveVisibility(GONE)))
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            // A6 is booked in the mock data (every fifth seat).
            tap(map, map.screenPointInSeat("A6", 0.5f, 0.5f)!!, downTime = 0L)
        }
        idle()

        onView(withId(R.id.seatNotice)).check(matches(isDisplayed()))
        onView(withId(R.id.seatNoticeText)).check(matches(withText("Ghế A6 đã được đặt")))
        onView(withId(R.id.selectionSummary)).check(matches(withText("Chưa chọn ghế")))

        shadowOf(Looper.getMainLooper()).idleFor(3, TimeUnit.SECONDS)
        onView(withId(R.id.seatNotice)).check(matches(withEffectiveVisibility(GONE)))
    }

    @Test
    fun `two quick taps near seat edges select exactly the touched seats`() {
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            // Near the right/bottom edge of E7, then immediately E8 (well inside double-tap time).
            tap(map, map.screenPointInSeat("E7", 0.92f, 0.92f)!!, downTime = 0L)
            tap(map, map.screenPointInSeat("E8", 0.1f, 0.5f)!!, downTime = 80L)
        }
        idle()

        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
        onView(withId(R.id.selectionDetail)).check(matches(withText("E7, E8")))
        scenario.onActivity { activity ->
            val list = activity.findViewById<LinearLayout>(R.id.selectionList)
            assertEquals(2, list.childCount)
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun `landscape starts at a readable width, zooms before selecting when zoomed out and uses the inspector`() {
        onView(withText("Phi vụ bến cảng")).check(matches(isDisplayed()))
        onView(withId(R.id.seatTypeGroup)).check(matches(isDisplayed()))
        onView(withId(R.id.selectionPanelContainer)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.selectionPanelButton))
            .check(matches(withContentDescription(containsString("Mở danh sách ghế"))))
        onView(withId(R.id.selectionPanelButton)).check(matches(withText("0 ghế · 0 đ")))

        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue("Landscape opens with seats large enough to tap", map.currentSeatWidthDp >= 22f)
            assertFalse(map.shouldZoomBeforeSelection)
            assertTrue("The room is taller than the landscape viewport, so it pans", map.canPanVertically)
            assertTrue(map.isAtDefaultTransform)
        }
        onView(withId(R.id.resetButton)).check(matches(isNotEnabled()))

        onView(withId(R.id.zoomOutButton)).perform(click())
        idle()
        onView(withId(R.id.zoomOutButton)).perform(click())
        idle()
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue("Zoomed out far, a tap focuses before selecting", map.shouldZoomBeforeSelection)
            map.focusOnSeat("G8")
        }
        idle()

        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue(map.currentSeatWidthDp >= 32f)
            assertFalse(map.shouldZoomBeforeSelection)
            assertTrue("Focused seat mode should allow panning", map.canPanVertically)
        }
        onView(withId(R.id.resetButton)).check(matches(isEnabled()))

        onView(withId(R.id.selectionPanelButton)).perform(click())
        idle()
        onView(withId(R.id.selectionPanelContainer)).check(matches(isDisplayed()))
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
        onView(withId(R.id.continueButton)).check(matches(isEnabled()))

        onView(withId(R.id.closeSelectionPanelButton)).perform(click())
        idle()
        onView(withId(R.id.selectionPanelContainer)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.selectionPanelButton)).check(matches(withText(containsString("2 ghế"))))
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))

        onView(withId(R.id.resetButton)).perform(click())
        idle()
        onView(withId(R.id.resetButton)).check(matches(isNotEnabled()))
    }

    @Test
    fun `portrait state survives recreation into landscape`() {
        onView(withId(R.id.filterVipButton)).perform(click())
        onView(withId(R.id.suggestPairButton)).perform(click())

        RuntimeEnvironment.setQualifiers("w914dp-h411dp-land-xxhdpi")
        scenario.recreate()
        idle()

        onView(withId(R.id.selectionPanelContainer)).check(matches(withEffectiveVisibility(GONE)))
        onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        onView(withId(R.id.activeFilterText)).check(matches(withText("VIP ·")))
        onView(withId(R.id.selectionPanelButton)).check(matches(withText(containsString("2 ghế"))))
    }

    @Test
    fun `expanded sheet survives a round trip through landscape`() {
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummaryRow)).perform(click())
        idle()

        RuntimeEnvironment.setQualifiers("w914dp-h411dp-land-xxhdpi")
        scenario.recreate()
        idle()
        onView(withId(R.id.selectionPanelButton)).check(matches(withText(containsString("2 ghế"))))

        RuntimeEnvironment.setQualifiers("w400dp-h800dp-port-xxhdpi")
        scenario.recreate()
        idle()

        scenario.onActivity { activity ->
            val sheet = activity.findViewById<View>(R.id.bottomSheet)
            assertEquals(BottomSheetBehavior.STATE_EXPANDED, BottomSheetBehavior.from(sheet).state)
        }
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
    }

    @Test
    fun `collapsed sheet stays collapsed after a round trip through landscape`() {
        onView(withId(R.id.suggestPairButton)).perform(click())
        idle()

        RuntimeEnvironment.setQualifiers("w914dp-h411dp-land-xxhdpi")
        scenario.recreate()
        idle()
        RuntimeEnvironment.setQualifiers("w400dp-h800dp-port-xxhdpi")
        scenario.recreate()
        idle()

        scenario.onActivity { activity ->
            val sheet = activity.findViewById<View>(R.id.bottomSheet)
            assertEquals(BottomSheetBehavior.STATE_COLLAPSED, BottomSheetBehavior.from(sheet).state)
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w914dp-h411dp-land-xxhdpi")
    fun `landscape state survives recreation into portrait without crashing`() {
        onView(withId(R.id.filterVipButton)).perform(click())
        onView(withId(R.id.selectionPanelButton)).perform(click())
        idle()
        onView(withId(R.id.suggestPairButton)).perform(click())
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))

        RuntimeEnvironment.setQualifiers("w400dp-h800dp-port-xxhdpi")
        scenario.recreate()
        idle()

        onView(withId(R.id.bottomSheet)).check(matches(isDisplayed()))
        onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        onView(withId(R.id.selectionSummary)).check(matches(withText("2 ghế")))

        RuntimeEnvironment.setQualifiers("w914dp-h411dp-land-xxhdpi")
        scenario.recreate()
        idle()

        onView(withId(R.id.filterVipButton)).check(matches(isChecked()))
        onView(withId(R.id.selectionPanelContainer)).check(matches(isDisplayed()))
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
    }

    private fun assertFilterChangesPreserveTransform() {
        lateinit var expected: Triple<Float, Float, Float>
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue("The first layout must start at the default transform", map.isAtDefaultTransform)
            map.focusOnSeat("M9-10")
        }
        idle()
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertFalse(map.isAtDefaultTransform)
            expected = map.debugTransform
        }
        onView(withId(R.id.resetButton)).check(matches(isEnabled()))

        onView(withId(R.id.filterVipButton)).perform(click())
        idle()
        assertTransformEquals(expected)

        onView(withId(R.id.filterVipButton)).perform(click())
        idle()
        assertTransformEquals(expected)

        onView(withId(R.id.availableOnlySwitch)).perform(click())
        idle()
        assertTransformEquals(expected)
        onView(withId(R.id.resetButton)).check(matches(isEnabled()))
    }

    private fun assertLegendScaleBehavior() {
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))
        onView(withId(R.id.legendStrip))
            .check(matches(withContentDescription("Xem chú giải ghế")))

        onView(withId(R.id.zoomInButton)).perform(click())
        idle()
        scenario.onActivity { activity ->
            assertEquals(0f, activity.findViewById<View>(R.id.legendStrip).alpha, 0.01f)
        }

        onView(withId(R.id.zoomOutButton)).perform(click())
        idle()
        onView(withId(R.id.zoomOutButton)).perform(click())
        idle()
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertTrue(map.isOverviewOrWider)
            assertEquals(1f, activity.findViewById<View>(R.id.legendStrip).alpha, 0.01f)
        }

        onView(withId(R.id.resetButton)).perform(click())
        idle()
        onView(withId(R.id.legendStrip)).check(matches(isDisplayed()))
        onView(withId(R.id.legendStrip)).perform(click())
        idle()
        onView(withId(R.id.legendPopover)).check(matches(isDisplayed()))
    }

    private fun assertTransformEquals(expected: Triple<Float, Float, Float>) {
        scenario.onActivity { activity ->
            val actual = activity.findViewById<CinemaMapView>(R.id.cinemaMap).debugTransform
            assertEquals(expected.first, actual.first, TRANSFORM_TOLERANCE_PX)
            assertEquals(expected.second, actual.second, TRANSFORM_TOLERANCE_PX)
            assertEquals(expected.third, actual.third, TRANSFORM_TOLERANCE_PX)
        }
    }

    private fun assertScreenDirectionInteraction() {
        var focusedScale = 0f
        scenario.onActivity { activity ->
            activity.findViewById<CinemaMapView>(R.id.cinemaMap).focusOnSeat("E8")
        }
        idle()
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            focusedScale = map.debugTransform.first
            assertTrue(map.debugScreenDirectionAlpha > 0.5f)
            assertTrue(map.debugScreenDirectionTextSize >= 12f * activity.resources.displayMetrics.density)
            // The arrow must keep a real size: a 16dp Lucide chevron draws about 8dp x 4dp.
            val density = activity.resources.displayMetrics.density
            val icon = map.debugScreenDirectionIconBounds
            assertTrue("arrow width ${icon.width()}", icon.width() >= 7f * density)
            assertTrue("arrow height ${icon.height()}", icon.height() >= 3f * density)
            assertTrue(map.debugScreenDirectionRect.width() > icon.width() + map.debugScreenDirectionTextSize)
            tap(map, Point2(map.debugScreenDirectionRect.centerX(), map.debugScreenDirectionRect.centerY()), 0L)
        }
        idle()
        scenario.onActivity { activity ->
            val map = activity.findViewById<CinemaMapView>(R.id.cinemaMap)
            assertEquals(focusedScale, map.debugTransform.first, TRANSFORM_TOLERANCE_PX)
            assertTrue(map.debugScreenBaselineY >= 0f)
            assertTrue(map.debugScreenDirectionAlpha <= 0.5f)
            tap(map, map.screenPointInSeat("E8", 0.5f, 0.5f)!!, 100L)
        }
        idle()
        onView(withId(R.id.selectionDetail)).check(matches(withText("E8")))

        onView(withId(R.id.resetButton)).perform(click())
        idle()
        onView(withId(R.id.selectionDetail)).check(matches(withText("E8")))
    }

    private fun tap(view: View, point: Point2, downTime: Long) {
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, point.x, point.y, 0)
        val up = MotionEvent.obtain(downTime, downTime + 40L, MotionEvent.ACTION_UP, point.x, point.y, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun drawOnce(view: View) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        bitmap.recycle()
    }

    private companion object {
        const val TRANSFORM_TOLERANCE_PX = 0.5f
    }
}
