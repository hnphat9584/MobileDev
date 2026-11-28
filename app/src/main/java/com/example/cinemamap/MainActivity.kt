package com.example.cinemamap

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.ImageView
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.animation.doOnEnd
import androidx.core.view.drawToBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.cinemamap.model.PriceFormat
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
import com.example.cinemamap.ui.CinemaMapView
import com.example.cinemamap.ui.CinemaUiState
import com.example.cinemamap.ui.CinemaViewModel
import com.example.cinemamap.ui.SeatRenderState
import com.example.cinemamap.ui.SeatSwatchView
import com.example.cinemamap.ui.ThemePreference
import com.example.cinemamap.ui.ThemeSwitchSnapshot
import com.example.cinemamap.ui.toSelectionPresentation
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

/**
 * Hosts the map and the selection surface. Both read the same [CinemaViewModel] state, which is
 * backed by SavedStateHandle, so selection and filter survive rotation and process recreation.
 * Purely visual UI state (sheet/inspector expanded) is kept in the instance state bundle.
 */
class MainActivity : AppCompatActivity() {
    private val viewModel: CinemaViewModel by viewModels()

    private lateinit var cinemaMap: CinemaMapView
    private lateinit var seatTypeGroup: MaterialButtonToggleGroup
    private lateinit var availableOnlySwitch: MaterialSwitch
    private lateinit var activeFilterRow: View
    private lateinit var activeFilterText: TextView
    private lateinit var emptyState: View
    private lateinit var noticeView: View
    private lateinit var noticeIcon: ImageView
    private lateinit var noticeText: TextView
    private lateinit var selectionSummary: TextView
    private lateinit var selectionDetail: TextView
    private lateinit var selectionList: LinearLayout
    private lateinit var selectionTotalValue: TextView
    private lateinit var suggestPairButton: MaterialButton
    private lateinit var continueButton: MaterialButton
    private lateinit var resetButton: MaterialButton
    private var bottomSheetBehavior: BottomSheetBehavior<View>? = null
    private var selectionPanelButton: MaterialButton? = null
    private var selectionPanelContainer: View? = null
    private var legendPopup: PopupWindow? = null
    private var legendStrip: View? = null

    private var selectionPanelExpanded = false
    private var restoredSheetState = BottomSheetBehavior.STATE_COLLAPSED
    private var selectedSeatCount = 0
    private var showedEmptyState = false
    private var renderingFilter = false
    private var sheetBottomInset = 0
    private var systemTopInset = 0
    private var sheetSlideOffset = 0f
    private var mapOverviewOrWider = true
    private var mapCoveredBottom = 0
    private var cinemaMapRightInset = 0
    private var hasRendered = false
    private var filterLineShown = false
    private var renderedSelectionIds: Set<String> = emptySet()
    private var continueButtonAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreference.applySaved(this)
        super.onCreate(savedInstanceState)
        selectionPanelExpanded =
            savedInstanceState?.getBoolean(KEY_SELECTION_PANEL_EXPANDED) ?: false
        restoredSheetState = savedInstanceState
            ?.getInt(KEY_SHEET_STATE, BottomSheetBehavior.STATE_COLLAPSED)
            ?: BottomSheetBehavior.STATE_COLLAPSED
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        bindViews()
        restoreMapTransform(savedInstanceState)
        configureSystemBars()
        configureActions()
        observeState()
        // Only on a real launch: rotation and process restore must not replay the entrance.
        if (savedInstanceState == null) playEntrance()
        showThemeSwitchSnapshot()
    }

    /**
     * Short entrance (about 240ms, no skeleton: the seat data is local and ready on the first
     * frame). The map settles up into place and the selection surface rises from the bottom edge,
     * which shows where the selection lives and that it can be pulled up. Uses the same
     * no-bounce deceleration as the rest of the app and is skipped when animations are off.
     */
    private fun playEntrance() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val root = findViewById<View>(R.id.root)
        root.doOnPreDraw {
            val rise = resources.getDimension(R.dimen.space_4)
            val easing = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            val sheetRise = resources.getDimension(R.dimen.sheet_peek_height)
            findViewById<View>(R.id.mapContainer).apply {
                alpha = 0f
                translationY = rise
                animate().alpha(1f).translationY(0f)
                    .setDuration(ENTRANCE_MS).setInterpolator(easing).start()
            }
            // Portrait: the bottom sheet; the legend/zoom band is anchored to it and follows.
            // Landscape: the "N ghế · total" pill.
            val surfaces = listOfNotNull(
                findViewById<View>(R.id.bottomSheet),
                selectionPanelButton,
            )
            surfaces.forEach { surface ->
                // The sheet rises by its peek height; the landscape pill drops in a little.
                val offset = if (surface === selectionPanelButton) -rise else sheetRise
                surface.alpha = 0f
                surface.translationY = offset
                surface.animate().alpha(1f).translationY(0f)
                    .setStartDelay(ENTRANCE_STAGGER_MS)
                    .setDuration(ENTRANCE_MS).setInterpolator(easing).start()
            }
        }
    }

    private fun bindViews() {
        cinemaMap = findViewById(R.id.cinemaMap)
        seatTypeGroup = findViewById(R.id.seatTypeGroup)
        availableOnlySwitch = findViewById(R.id.availableOnlySwitch)
        activeFilterRow = findViewById(R.id.activeFilterRow)
        activeFilterText = findViewById(R.id.activeFilterText)
        emptyState = findViewById(R.id.emptyState)
        noticeView = findViewById(R.id.seatNotice)
        noticeIcon = findViewById(R.id.seatNoticeIcon)
        noticeText = findViewById(R.id.seatNoticeText)
        selectionSummary = findViewById(R.id.selectionSummary)
        selectionDetail = findViewById(R.id.selectionDetail)
        selectionList = findViewById(R.id.selectionList)
        selectionTotalValue = findViewById(R.id.selectionTotalValue)
        suggestPairButton = findViewById(R.id.suggestPairButton)
        continueButton = findViewById(R.id.continueButton)
        resetButton = findViewById(R.id.resetButton)
        selectionPanelButton = findViewById(R.id.selectionPanelButton)
        selectionPanelContainer = findViewById(R.id.selectionPanelContainer)
        legendStrip = findViewById(R.id.legendStrip)

        emptyState.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> positionEmptyState() }
        findViewById<View>(R.id.bottomSheet)?.let(::configureBottomSheet)
        if (selectionPanelContainer != null) {
            setSelectionPanelExpanded(selectionPanelExpanded, animate = false)
        }
    }

    /** Pads the root by the system bars and display cutout (both rotations in landscape). */
    private fun configureSystemBars() {
        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            // The CoordinatorLayout itself is never padded vertically: BottomSheetBehavior
            // positions the sheet against the raw parent height. The content column takes the
            // top inset (and the bottom one in landscape); the sheet pads itself.
            val hasSheet = bottomSheetBehavior != null
            view.updatePadding(left = safe.left, right = safe.right)
            findViewById<View>(R.id.contentColumn).updatePadding(
                top = safe.top,
                bottom = if (hasSheet) 0 else safe.bottom,
            )
            systemTopInset = safe.top
            applySheetInsets(safe.bottom)
            val isNightMode = resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isNightMode
                isAppearanceLightNavigationBars = !isNightMode
            }
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    /**
     * Portrait sheet: peek 120dp, expands to at most 60% of the screen so the map is never
     * fully covered. The footer with "Tiếp tục" is translated so it always sits at the visible
     * bottom edge of the sheet.
     */
    private fun configureBottomSheet(sheet: View) {
        val behavior = BottomSheetBehavior.from(sheet)
        bottomSheetBehavior = behavior
        behavior.isHideable = false
        behavior.isFitToContents = true
        val footer = findViewById<View>(R.id.selectionFooter)
        val root = findViewById<View>(R.id.root)
        root.doOnLayout {
            val available = root.height - systemTopInset - sheetBottomInset
            sheet.updateLayoutParams<ViewGroup.LayoutParams> {
                height = (available * MAX_SHEET_FRACTION).toInt() + sheetBottomInset
            }
            val expanded = restoredSheetState == BottomSheetBehavior.STATE_EXPANDED
            behavior.state = if (expanded) {
                BottomSheetBehavior.STATE_EXPANDED
            } else {
                BottomSheetBehavior.STATE_COLLAPSED
            }
            sheetSlideOffset = if (expanded) 1f else 0f
            updateLegendStrip(animate = false)
            // Keep the default overview clear of the collapsed sheet and of the zoom pill /
            // legend band that floats just above it.
            val peek = resources.getDimensionPixelSize(R.dimen.sheet_peek_height)
            val overlay = findViewById<View>(R.id.mapOverlay)
            val coveredBottom = peek + sheetBottomInset + overlay.height
            cinemaMap.setViewportInsets(0, coveredBottom)
            mapCoveredBottom = coveredBottom
            positionEmptyState()
            sheet.post { pinFooter(sheet, footer) }
        }
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                pinFooter(bottomSheet, footer)
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                pinFooter(bottomSheet, footer)
                sheetSlideOffset = slideOffset
                updateLegendStrip(animate = false)
            }
        })
        // The behavior moves the sheet with offsetTopAndBottom (no layout pass), so re-pin the
        // footer before every frame; this is a cheap translation update, not an allocation.
        sheet.viewTreeObserver.addOnPreDrawListener {
            pinFooter(sheet, footer)
            true
        }
    }

    /**
     * The sheet reaches under the navigation bar. The inset is added to the peek and to the
     * footer padding, so the opaque footer also covers the area behind the navigation bar and
     * list rows never show through below the Continue button.
     */
    private fun applySheetInsets(bottomInset: Int) {
        val behavior = bottomSheetBehavior ?: return
        sheetBottomInset = bottomInset
        findViewById<View>(R.id.selectionFooter).updatePadding(
            bottom = resources.getDimensionPixelSize(R.dimen.space_2) + bottomInset,
        )
        behavior.peekHeight = resources.getDimensionPixelSize(R.dimen.sheet_peek_height) + bottomInset
    }

    /**
     * The compact status legend floats over the bottom of the map. It is shown on the overview,
     * where that area is empty, and fades out while the map is zoomed in or the sheet rises,
     * so it never sits on top of seats. The full legend stays one tap away (info button).
     */
    private fun updateLegendStrip(animate: Boolean) {
        val strip = legendStrip ?: return
        val target = if (mapOverviewOrWider) {
            (1f - sheetSlideOffset * 2f).coerceIn(0f, 1f)
        } else {
            0f
        }
        strip.animate().cancel()
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            strip.animate().alpha(target).setDuration(LEGEND_FADE_MS).start()
        } else {
            strip.alpha = target
        }
        strip.importantForAccessibility = if (target > 0f) {
            View.IMPORTANT_FOR_ACCESSIBILITY_YES
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    /**
     * Centres the no-result message in the part of the map that is actually visible (above the
     * collapsed sheet), but never lets it slide above the top of the map.
     */
    private fun positionEmptyState() {
        val container = emptyState.parent as? View ?: return
        if (container.height == 0 || emptyState.height == 0) return
        val visibleCenter = (container.height - mapCoveredBottom) / 2f
        val minTop = resources.getDimension(R.dimen.space_2)
        val naturalTop = (container.height - emptyState.height) / 2f
        val targetTop = (visibleCenter - emptyState.height / 2f).coerceAtLeast(minTop)
        emptyState.translationY = targetTop - naturalTop
    }

    private fun pinFooter(sheet: View, footer: View) {
        val parent = sheet.parent as? View ?: return
        val visibleHeight = parent.height - sheet.top
        footer.translationY = (visibleHeight - sheet.height).coerceAtMost(0).toFloat()
    }

    private fun configureActions() {
        findViewById<View>(R.id.backButton).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        findViewById<View>(R.id.legendButton).setOnClickListener(::showLegendPopover)
        legendStrip?.apply {
            contentDescription = getString(R.string.view_seat_legend)
            setOnClickListener(::showLegendPopover)
        }
        configureThemeToggle()

        cinemaMap.onSeatTapped = ::handleSeatTap
        cinemaMap.onOverviewSeatFocused = { seat ->
            showNotice(R.drawable.ic_lucide_info, getString(R.string.zoomed_to_select, seat.id))
        }
        cinemaMap.onTransformStateChanged = { transformed ->
            resetButton.isEnabled = transformed
        }
        cinemaMap.onOverviewOrWiderChanged = { overviewOrWider ->
            mapOverviewOrWider = overviewOrWider
            updateLegendStrip(animate = true)
        }

        findViewById<View>(R.id.zoomInButton).setOnClickListener { cinemaMap.zoomIn() }
        findViewById<View>(R.id.zoomOutButton).setOnClickListener { cinemaMap.zoomOut() }
        resetButton.setOnClickListener { cinemaMap.resetView() }

        seatTypeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (renderingFilter) return@addOnButtonCheckedListener
            val type = when (checkedId) {
                R.id.filterStandardButton -> SeatType.STANDARD
                R.id.filterVipButton -> SeatType.VIP
                R.id.filterCoupleButton -> SeatType.COUPLE
                else -> return@addOnButtonCheckedListener
            }
            viewModel.setTypeFilter(type, isChecked)
        }
        availableOnlySwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!renderingFilter) viewModel.setAvailableOnly(isChecked)
        }
        findViewById<View>(R.id.clearFilterAction).setOnClickListener { viewModel.clearFilter() }
        findViewById<View>(R.id.clearFilterButton).setOnClickListener { viewModel.clearFilter() }

        suggestPairButton.setOnClickListener {
            val recommendation = viewModel.suggestPair()
            // A found pair is already visible on the map and in the sheet; only a miss needs words.
            if (recommendation.isEmpty()) {
                showNotice(R.drawable.ic_lucide_info, getString(R.string.suggestion_unavailable))
            } else {
                suggestPairButton.announceForAccessibility(
                    getString(R.string.suggestion_applied, recommendation.joinToString(", ") { it.id }),
                )
            }
        }

        continueButton.setOnClickListener {
            if (selectedSeatCount > 0) {
                showNotice(
                    R.drawable.ic_lucide_info,
                    getString(R.string.continue_ready, selectedSeatCount),
                )
            }
        }

        findViewById<View>(R.id.selectionSummaryRow).setOnClickListener {
            bottomSheetBehavior?.let { behavior ->
                behavior.state = if (behavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                    BottomSheetBehavior.STATE_COLLAPSED
                } else {
                    BottomSheetBehavior.STATE_EXPANDED
                }
            }
        }
        selectionPanelButton?.setOnClickListener {
            setSelectionPanelExpanded(true, animate = true)
        }
        findViewById<View>(R.id.closeSelectionPanelButton)?.setOnClickListener {
            setSelectionPanelExpanded(false, animate = true)
        }
    }

    /**
     * Round sun/moon toggle in the header. It shows what a tap switches to (moon in light mode,
     * sun in dark mode). The icon turns a quarter and fades (160ms) before the theme changes; the
     * activity is then recreated, and selection, filter and sheet state survive like on rotation.
     */
    private fun configureThemeToggle() {
        val toggle = findViewById<MaterialButton>(R.id.themeToggleButton)
        val night = ThemePreference.isNight(this)
        toggle.setIconResource(if (night) R.drawable.ic_lucide_sun else R.drawable.ic_lucide_moon)
        toggle.contentDescription =
            getString(if (night) R.string.switch_to_light else R.string.switch_to_dark)
        toggle.setOnClickListener {
            toggle.isEnabled = false
            captureThemeSnapshotAndToggle()
        }
    }

    private fun captureThemeSnapshotAndToggle() {
        val decor = window.decorView
        if (decor.width <= 0 || decor.height <= 0) {
            switchThemeNow()
            return
        }
        val snapshot = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PixelCopy.request(window, snapshot, { result ->
                    if (result == PixelCopy.SUCCESS) {
                        ThemeSwitchSnapshot.put(snapshot)
                    } else {
                        snapshot.recycle()
                        ThemeSwitchSnapshot.put(decor.drawToBitmap(Bitmap.Config.ARGB_8888))
                    }
                    switchThemeNow()
                }, Handler(Looper.getMainLooper()))
                return
            } catch (_: IllegalArgumentException) {
                snapshot.recycle()
            }
        } else {
            snapshot.recycle()
        }
        ThemeSwitchSnapshot.put(decor.drawToBitmap(Bitmap.Config.ARGB_8888))
        switchThemeNow()
    }

    private fun switchThemeNow() {
        ThemePreference.toggle(this)
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun showThemeSwitchSnapshot() {
        val snapshot = ThemeSwitchSnapshot.take() ?: return
        val decor = window.decorView as ViewGroup
        val overlay = ImageView(this).apply {
            tag = ThemeSwitchSnapshot.OVERLAY_TAG
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            scaleType = ImageView.ScaleType.FIT_XY
            setImageBitmap(snapshot)
        }
        decor.addView(
            overlay,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        overlay.doOnPreDraw {
            if (ValueAnimator.areAnimatorsEnabled()) {
                overlay.animate().alpha(0f).setDuration(THEME_CROSSFADE_MS).withEndAction {
                    decor.removeView(overlay)
                    overlay.setImageDrawable(null)
                    snapshot.recycle()
                }.start()
            } else {
                decor.removeView(overlay)
                overlay.setImageDrawable(null)
                snapshot.recycle()
            }
        }
    }

    private fun restoreMapTransform(savedInstanceState: Bundle?) {
        val state = savedInstanceState ?: return
        if (!state.containsKey(KEY_MAP_SCALE)) return
        cinemaMap.restoreTransform(
            Triple(
                state.getFloat(KEY_MAP_SCALE),
                state.getFloat(KEY_MAP_OFFSET_X),
                state.getFloat(KEY_MAP_OFFSET_Y),
            ),
        )
    }

    /** Landscape inspector: floating panel, or a compact "N ghế · total" pill when collapsed. */
    private fun setSelectionPanelExpanded(expanded: Boolean, animate: Boolean) {
        val panel = selectionPanelContainer ?: return
        val pill = selectionPanelButton ?: return
        selectionPanelExpanded = expanded
        val edge = resources.getDimensionPixelSize(R.dimen.space_4)
        val inspectorSpace = resources.getDimensionPixelSize(R.dimen.inspector_width) + edge * 2
        findViewById<View>(R.id.zoomControls).updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginEnd = if (expanded) inspectorSpace else edge
        }
        cinemaMapRightInset = if (expanded) inspectorSpace else 0
        cinemaMap.setViewportInsets(cinemaMapRightInset, 0)

        panel.animate().cancel()
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            if (expanded) {
                panel.alpha = 0f
                panel.scaleX = POP_START_SCALE
                panel.scaleY = POP_START_SCALE
                panel.isVisible = true
                panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(POP_DURATION_MS).start()
            } else {
                panel.animate().alpha(0f).setDuration(POP_DURATION_MS)
                    .withEndAction {
                        panel.isVisible = false
                        panel.alpha = 1f
                    }
                    .start()
            }
        } else {
            panel.isVisible = expanded
            panel.alpha = 1f
            panel.scaleX = 1f
            panel.scaleY = 1f
        }
        pill.isVisible = !expanded
        ViewCompat.setStateDescription(
            pill,
            getString(
                if (expanded) R.string.selection_panel_expanded else R.string.selection_panel_collapsed,
            ),
        )
    }

    private fun showLegendPopover(anchor: View) {
        legendPopup?.dismiss()
        val content = LayoutInflater.from(this).inflate(
            R.layout.view_legend_popover,
            findViewById(R.id.root),
            false,
        )
        val popup = PopupWindow(
            content,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true,
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = resources.getDimension(R.dimen.elevation_level_1)
            isOutsideTouchable = true
            animationStyle = 0
            setOnDismissListener { legendPopup = null }
        }
        legendPopup = popup
        popup.showAsDropDown(anchor, 0, 0, Gravity.END)
        if (ValueAnimator.areAnimatorsEnabled()) {
            content.alpha = 0f
            content.scaleX = POP_START_SCALE
            content.scaleY = POP_START_SCALE
            content.post {
                content.pivotX = content.width.toFloat()
                content.pivotY = 0f
                content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(POP_DURATION_MS).start()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_SELECTION_PANEL_EXPANDED, selectionPanelExpanded)
        // Landscape has no sheet: carry the portrait sheet state through so a round trip
        // portrait -> landscape -> portrait reopens the sheet the way it was left.
        outState.putInt(KEY_SHEET_STATE, bottomSheetBehavior?.state ?: restoredSheetState)
        val (scale, offsetX, offsetY) = cinemaMap.debugTransform
        outState.putFloat(KEY_MAP_SCALE, scale)
        outState.putFloat(KEY_MAP_OFFSET_X, offsetX)
        outState.putFloat(KEY_MAP_OFFSET_Y, offsetY)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        legendPopup?.dismiss()
        noticeView.removeCallbacks(hideNotice)
        super.onDestroy()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::renderState)
            }
        }
    }

    private fun handleSeatTap(seat: Seat) {
        when (seat.status) {
            SeatStatus.AVAILABLE -> viewModel.toggleSeat(seat)
            SeatStatus.BOOKED ->
                showNotice(R.drawable.ic_lucide_x, getString(R.string.seat_booked, seat.id))
            SeatStatus.LOCKED ->
                showNotice(R.drawable.ic_lucide_lock, getString(R.string.seat_locked, seat.id))
        }
    }

    /**
     * Shows a short message on the in-app notice surface (same raised card as the no-result
     * message) at the top of the visible map. It pops in, stays [NOTICE_VISIBLE_MS] and fades out.
     * A new message replaces the current one and restarts the timer.
     */
    private fun showNotice(@DrawableRes icon: Int, message: String) {
        noticeIcon.setImageResource(icon)
        noticeText.text = message
        // Centre the card in the part of the map that the landscape inspector leaves visible.
        noticeView.translationX = -cinemaMapRightInset / 2f
        noticeView.removeCallbacks(hideNotice)
        noticeView.animate().cancel()
        val wasVisible = noticeView.isVisible && noticeView.alpha == 1f
        noticeView.isVisible = true
        if (!wasVisible && ValueAnimator.areAnimatorsEnabled()) {
            noticeView.alpha = 0f
            noticeView.scaleX = POP_START_SCALE
            noticeView.scaleY = POP_START_SCALE
            noticeView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(POP_DURATION_MS).start()
        } else {
            noticeView.alpha = 1f
            noticeView.scaleX = 1f
            noticeView.scaleY = 1f
        }
        noticeView.postDelayed(hideNotice, NOTICE_VISIBLE_MS)
    }

    private val hideNotice = Runnable {
        if (ValueAnimator.areAnimatorsEnabled()) {
            noticeView.animate().alpha(0f).setDuration(LEGEND_FADE_MS)
                .withEndAction { noticeView.isVisible = false }
                .start()
        } else {
            noticeView.isVisible = false
        }
    }

    private fun renderState(state: CinemaUiState) {
        cinemaMap.submitState(state.seats, state.selectedIds, state.filter)
        renderFilter(state.filter)

        val presentation = state.toSelectionPresentation()
        val showEmptyState = state.filter.isActive && !presentation.hasMatchingSeats
        if (showEmptyState && !showedEmptyState && hasRendered && ValueAnimator.areAnimatorsEnabled()) {
            popIn(emptyState)
        } else {
            emptyState.isVisible = showEmptyState
        }
        if (showEmptyState && !showedEmptyState) {
            emptyState.announceForAccessibility(getString(R.string.no_filter_results))
        }
        showedEmptyState = showEmptyState

        val selectedSeats = presentation.seats
        selectedSeatCount = presentation.selectedCount
        val totalText = if (presentation.total == 0) {
            getString(R.string.selection_total_zero)
        } else {
            PriceFormat.vnd(presentation.total)
        }
        val summaryText = if (selectedSeats.isEmpty()) {
            getString(R.string.no_selection)
        } else {
            resources.getQuantityString(R.plurals.selection_count, selectedSeats.size, selectedSeats.size)
        }
        // The count and the total crossfade (motion_instant) when the selection changes, so the
        // eye catches that the sheet followed the tap on the map.
        if (hasRendered && selectionSummary.text.toString() != summaryText) {
            crossfadeIn(selectionSummary)
            crossfadeIn(selectionTotalValue)
        }
        selectionSummary.text = summaryText
        selectionDetail.isVisible = selectedSeats.isNotEmpty()
        selectionDetail.text =
            selectedSeats.joinToString(getString(R.string.selection_ids_separator)) { it.id }
        selectionTotalValue.text = totalText
        selectionTotalValue.isVisible = selectedSeats.isNotEmpty()
        suggestPairButton.isVisible = presentation.showPairSuggestion
        updateContinueButtonEnabled(presentation.canContinue)

        selectionPanelButton?.apply {
            text = resources.getQuantityString(
                R.plurals.selection_pill,
                selectedSeats.size,
                selectedSeats.size,
                totalText,
            )
            contentDescription = getString(R.string.open_selection_panel) + ", " + text
        }

        renderSelectionRows(selectedSeats, state.filter)
        hasRendered = true
    }

    /** motion_instant: the new value fades in over 120ms. */
    private fun crossfadeIn(view: View) {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        view.animate().cancel()
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(SELECTION_FADE_MS).start()
    }

    private fun updateContinueButtonEnabled(enabled: Boolean) {
        val wasEnabled = continueButton.isEnabled
        if (wasEnabled == enabled) return
        val tint = continueButton.backgroundTintList
        val textColors = continueButton.textColors
        continueButton.isEnabled = enabled
        continueButtonAnimator?.cancel()
        if (!hasRendered || !enabled || !ValueAnimator.areAnimatorsEnabled() || tint == null) return

        val disabledState = intArrayOf(-android.R.attr.state_enabled)
        val enabledState = intArrayOf(android.R.attr.state_enabled)
        val backgroundFrom = tint.getColorForState(disabledState, tint.defaultColor)
        val backgroundTo = tint.getColorForState(enabledState, tint.defaultColor)
        val textFrom = textColors.getColorForState(disabledState, textColors.defaultColor)
        val textTo = textColors.getColorForState(enabledState, textColors.defaultColor)
        continueButtonAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SELECTION_FADE_MS
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                continueButton.backgroundTintList = ColorStateList.valueOf(
                    androidx.core.graphics.ColorUtils.blendARGB(backgroundFrom, backgroundTo, fraction),
                )
                continueButton.setTextColor(
                    androidx.core.graphics.ColorUtils.blendARGB(textFrom, textTo, fraction),
                )
            }
            doOnEnd {
                continueButton.backgroundTintList = tint
                continueButton.setTextColor(textColors)
                continueButtonAnimator = null
            }
            start()
        }
    }

    /** motion_pop: fade + scale 0.96 to 1 over 160ms. */
    private fun popIn(view: View) {
        view.animate().cancel()
        view.alpha = 0f
        view.scaleX = POP_START_SCALE
        view.scaleY = POP_START_SCALE
        view.isVisible = true
        view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(POP_DURATION_MS).start()
    }

    /** Mirrors the filter state into the controls without echoing changes back to the ViewModel. */
    private fun renderFilter(filter: SeatFilter) {
        renderingFilter = true
        setChecked(R.id.filterStandardButton, SeatType.STANDARD in filter.types)
        setChecked(R.id.filterVipButton, SeatType.VIP in filter.types)
        setChecked(R.id.filterCoupleButton, SeatType.COUPLE in filter.types)
        availableOnlySwitch.isChecked = filter.availableOnly
        renderingFilter = false
        syncSegmentStrokes()

        // Compared with the last requested state, not the current visibility: a fade-out keeps the
        // row VISIBLE until it ends, and a quick off/on must cancel it instead of being skipped.
        if (filterLineShown != filter.isActive) {
            filterLineShown = filter.isActive
            activeFilterRow.animate().cancel()
            if (hasRendered && ValueAnimator.areAnimatorsEnabled()) {
                // motion_fade: the "Đang lọc" line fades in and out instead of blinking.
                if (filter.isActive) {
                    if (activeFilterRow.visibility != View.VISIBLE) activeFilterRow.alpha = 0f
                    activeFilterRow.visibility = View.VISIBLE
                    activeFilterRow.animate().alpha(1f).setDuration(LEGEND_FADE_MS).start()
                } else {
                    activeFilterRow.animate().alpha(0f).setDuration(LEGEND_FADE_MS)
                        .withEndAction {
                            activeFilterRow.visibility = View.INVISIBLE
                            activeFilterRow.alpha = 1f
                        }
                        .start()
                }
            } else {
                activeFilterRow.alpha = 1f
                activeFilterRow.visibility = if (filter.isActive) View.VISIBLE else View.INVISIBLE
            }
        }
        if (filter.isActive) {
            val parts = buildList {
                if (SeatType.STANDARD in filter.types) add(getString(R.string.filter_standard))
                if (SeatType.VIP in filter.types) add(getString(R.string.filter_vip))
                if (SeatType.COUPLE in filter.types) add(getString(R.string.filter_couple))
                if (filter.availableOnly) add(getString(R.string.filter_available))
            }
            activeFilterText.text = getString(
                R.string.active_filter_line,
                parts.joinToString(getString(R.string.active_filter_separator)),
            )
        }
    }

    /** Only the selected segment gets the 1px border; unselected cells are flat on the track. */
    private fun syncSegmentStrokes() {
        val hairline = resources.getDimensionPixelSize(R.dimen.stroke_hairline)
        for (index in 0 until seatTypeGroup.childCount) {
            val button = seatTypeGroup.getChildAt(index) as MaterialButton
            button.strokeWidth = if (button.isChecked) hairline else 0
        }
    }

    private fun setChecked(buttonId: Int, checked: Boolean) {
        val button = findViewById<MaterialButton>(buttonId)
        if (button.isChecked != checked) {
            if (checked) seatTypeGroup.check(buttonId) else seatTypeGroup.uncheck(buttonId)
        }
    }

    private fun renderSelectionRows(selectedSeats: List<Seat>, filter: SeatFilter) {
        selectionList.removeAllViews()
        val inflater = LayoutInflater.from(this)
        // Only rows for seats that were just added fade in; the rest are rebuilt in place.
        val fadeNewRows = hasRendered && ValueAnimator.areAnimatorsEnabled()
        selectedSeats.forEach { seat ->
            val row = inflater.inflate(R.layout.item_selected_seat, selectionList, false)
            val rowAlpha = if (seat.matches(filter)) 1f else FILTERED_ROW_ALPHA
            if (fadeNewRows && seat.id !in renderedSelectionIds) {
                row.alpha = 0f
                row.animate().alpha(rowAlpha).setDuration(LEGEND_FADE_MS).start()
            } else {
                row.alpha = rowAlpha
            }
            row.findViewById<SeatSwatchView>(R.id.seatSwatch)
                .bind(seat.type, SeatRenderState.SELECTED)
            row.findViewById<TextView>(R.id.seatId).text = seat.id
            row.findViewById<TextView>(R.id.seatMeta).text = getString(
                R.string.selection_row_meta,
                seat.type.label,
                PriceFormat.vnd(seat.type.price),
            )
            row.contentDescription = getString(
                R.string.locate_seat_description,
                seat.id,
                seat.type.label,
                seat.zone,
            )
            row.setOnClickListener {
                bottomSheetBehavior?.state = BottomSheetBehavior.STATE_COLLAPSED
                cinemaMap.focusOnSeat(seat.id)
            }
            row.findViewById<MaterialButton>(R.id.removeSeatButton).apply {
                contentDescription = getString(R.string.remove_seat_description, seat.id)
                setOnClickListener { viewModel.removeSeat(seat.id) }
            }
            selectionList.addView(row)
        }
        renderedSelectionIds = selectedSeats.mapTo(HashSet()) { it.id }
    }

    private companion object {
        const val KEY_SELECTION_PANEL_EXPANDED = "selection_panel_expanded"
        const val KEY_SHEET_STATE = "sheet_state"
        const val KEY_MAP_SCALE = "map_scale"
        const val KEY_MAP_OFFSET_X = "map_offset_x"
        const val KEY_MAP_OFFSET_Y = "map_offset_y"
        const val MAX_SHEET_FRACTION = 0.6f
        const val FILTERED_ROW_ALPHA = 0.55f
        const val POP_START_SCALE = 0.96f
        const val POP_DURATION_MS = 160L
        const val LEGEND_FADE_MS = 180L
        const val NOTICE_VISIBLE_MS = 2500L
        const val SELECTION_FADE_MS = 120L
        const val ENTRANCE_MS = 240L
        const val ENTRANCE_STAGGER_MS = 60L
        const val THEME_CROSSFADE_MS = 240L
    }
}
