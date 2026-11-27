package com.example.cinemamap

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.example.cinemamap.model.Seat
import com.example.cinemamap.model.SeatFilter
import com.example.cinemamap.model.SeatGuidance
import com.example.cinemamap.model.SeatStatus
import com.example.cinemamap.model.SeatType
import com.example.cinemamap.model.matches
import com.example.cinemamap.ui.CinemaMapView
import com.example.cinemamap.ui.CinemaUiState
import com.example.cinemamap.ui.CinemaViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val viewModel: CinemaViewModel by viewModels()

    private lateinit var cinemaMap: CinemaMapView
    private lateinit var filterButton: MaterialButton
    private lateinit var selectionSummary: TextView
    private lateinit var selectionDetail: TextView
    private lateinit var selectionList: LinearLayout
    private lateinit var selectionTotalValue: TextView
    private lateinit var suggestPairButton: MaterialButton
    private lateinit var legendContainer: View
    private lateinit var legendCard: View
    private lateinit var legendToggleButton: MaterialButton
    private var bottomSheetBehavior: BottomSheetBehavior<LinearLayout>? = null
    private var usesLandscapeLayout = false
    private var legendExpanded = true

    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        legendExpanded = savedInstanceState?.getBoolean(KEY_LEGEND_EXPANDED, true) ?: true
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        configureSystemBars()
        bindViews()
        configureActions()
        observeState()
    }

    private fun configureSystemBars() {
        val root = findViewById<View>(R.id.root)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val rootPaddingLeft = root.paddingLeft
        val rootPaddingTop = root.paddingTop
        val rootPaddingRight = root.paddingRight
        val rootPaddingBottom = root.paddingBottom
        val toolbarHeight = toolbar?.layoutParams?.height ?: 0
        val toolbarPaddingTop = toolbar?.paddingTop ?: 0

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout(),
            )
            if (toolbar != null) {
                root.updatePadding(
                    left = rootPaddingLeft + safeInsets.left,
                    top = rootPaddingTop,
                    right = rootPaddingRight + safeInsets.right,
                    bottom = rootPaddingBottom + safeInsets.bottom,
                )
                toolbar.updatePadding(top = toolbarPaddingTop + safeInsets.top)
                toolbar.updateLayoutParams {
                    height = toolbarHeight + safeInsets.top
                }
            } else {
                root.updatePadding(
                    left = rootPaddingLeft + safeInsets.left,
                    top = rootPaddingTop + safeInsets.top,
                    right = rootPaddingRight + safeInsets.right,
                    bottom = rootPaddingBottom + safeInsets.bottom,
                )
            }

            val isNightMode = resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            WindowCompat.getInsetsController(window, root).apply {
                isAppearanceLightStatusBars = toolbar == null && !isNightMode
                isAppearanceLightNavigationBars = !isNightMode
            }
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun bindViews() {
        cinemaMap = findViewById(R.id.cinemaMap)
        filterButton = findViewById(R.id.filterButton)
        selectionSummary = findViewById(R.id.selectionSummary)
        selectionDetail = findViewById(R.id.selectionDetail)
        selectionList = findViewById(R.id.selectionList)
        selectionTotalValue = findViewById(R.id.selectionTotalValue)
        suggestPairButton = findViewById(R.id.suggestPairButton)
        legendContainer = findViewById(R.id.legendContainer)
        legendCard = findViewById(R.id.legendCard)
        legendToggleButton = findViewById(R.id.legendToggleButton)
        usesLandscapeLayout = findViewById<View>(R.id.landscapeRail) != null
        if (!usesLandscapeLayout) {
            val bottomSheet = findViewById<LinearLayout>(R.id.bottomSheet)
            bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet)
                .also { behavior ->
                    behavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    behavior.isHideable = false
                }
        }
        setLegendExpanded(legendExpanded, animate = false)
    }

    private fun configureActions() {
        findViewById<MaterialToolbar>(R.id.toolbar)?.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        findViewById<MaterialButton>(R.id.backButton)?.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        cinemaMap.onSeatTapped = { seat -> handleSeatTap(seat) }
        cinemaMap.onOverviewSeatFocused = { seat ->
            Toast.makeText(
                this,
                getString(R.string.zoomed_to_select, seat.id),
                Toast.LENGTH_SHORT,
            ).show()
        }
        cinemaMap.onTransformInteractionStarted = {
            if (legendExpanded) setLegendExpanded(expanded = false, animate = true)
        }

        legendToggleButton.setOnClickListener {
            setLegendExpanded(expanded = !legendExpanded, animate = true)
        }

        findViewById<MaterialButton>(R.id.resetButton).setOnClickListener {
            cinemaMap.resetView()
            Toast.makeText(this, R.string.view_reset_done, Toast.LENGTH_SHORT).show()
        }

        filterButton.setOnClickListener { anchor ->
            showFilterMenu(anchor)
        }

        suggestPairButton.setOnClickListener {
            val recommendation = viewModel.suggestPair()
            val message = if (recommendation.isEmpty()) {
                getString(R.string.suggestion_unavailable)
            } else {
                getString(
                    R.string.suggestion_applied,
                    recommendation.joinToString(" • ") { seat -> seat.id },
                )
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.selectionPanelButton)?.setOnClickListener {
            toggleLandscapeSelectionPanel()
        }

        findViewById<MaterialButton>(R.id.closeSelectionPanelButton)?.setOnClickListener {
            setLandscapeSelectionPanelVisible(false)
        }

        selectionSummary.setOnClickListener {
            bottomSheetBehavior?.let { behavior ->
                behavior.state = if (behavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                    BottomSheetBehavior.STATE_COLLAPSED
                } else {
                    BottomSheetBehavior.STATE_HALF_EXPANDED
                }
            }
        }
    }

    private fun toggleLandscapeSelectionPanel() {
        findViewById<View>(R.id.landscapeSelectionPanel)?.let { panel ->
            setLandscapeSelectionPanelVisible(!panel.isVisible)
        }
    }

    private fun setLandscapeSelectionPanelVisible(visible: Boolean) {
        findViewById<View>(R.id.landscapeSelectionPanel)?.isVisible = visible
    }

    private fun setLegendExpanded(expanded: Boolean, animate: Boolean) {
        legendExpanded = expanded
        val hiddenDistance = legendCard.layoutParams.width.toFloat()
        val targetTranslation = if (expanded) 0f else hiddenDistance
        legendContainer.animate().cancel()
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            legendContainer.animate()
                .translationX(targetTranslation)
                .setDuration(if (expanded) LEGEND_ENTER_DURATION_MS else LEGEND_EXIT_DURATION_MS)
                .setInterpolator(
                    if (expanded) DecelerateInterpolator() else AccelerateInterpolator(),
                )
                .start()
        } else {
            legendContainer.translationX = targetTranslation
        }

        legendToggleButton.rotation = if (expanded) 0f else 180f
        legendToggleButton.contentDescription = getString(
            if (expanded) R.string.hide_legend else R.string.show_legend,
        )
        ViewCompat.setStateDescription(
            legendToggleButton,
            getString(if (expanded) R.string.legend_expanded else R.string.legend_collapsed),
        )
        legendCard.importantForAccessibility = if (expanded) {
            View.IMPORTANT_FOR_ACCESSIBILITY_YES
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_LEGEND_EXPANDED, legendExpanded)
        super.onSaveInstanceState(outState)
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
            SeatStatus.BOOKED -> Toast.makeText(
                this,
                getString(R.string.seat_booked, seat.id),
                Toast.LENGTH_SHORT,
            ).show()
            SeatStatus.LOCKED -> Toast.makeText(
                this,
                getString(R.string.seat_locked, seat.id),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun showFilterMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            SeatFilter.entries.forEachIndexed { index, filter ->
                menu.add(0, index, index, filter.label)
            }
            setOnMenuItemClickListener { item ->
                viewModel.setFilter(SeatFilter.entries[item.itemId])
                true
            }
            show()
        }
    }

    private fun renderState(state: CinemaUiState) {
        cinemaMap.submitState(state.seats, state.selectedIds, state.filter)
        filterButton.text = if (usesLandscapeLayout) {
            getString(R.string.filter_active_short, state.filter.label)
        } else {
            getString(R.string.filter_active, state.filter.label)
        }

        val selectedSeats = state.seats
            .filter { it.id in state.selectedIds }
            .sortedWith(compareBy<Seat> { it.row }.thenBy { it.number })
        val total = selectedSeats.sumOf { it.type.price }
        val visibleCount = selectedSeats.count { it.matches(state.filter) }

        selectionSummary.text = if (selectedSeats.isEmpty()) {
            getString(R.string.no_selection)
        } else {
            getString(R.string.selection_summary, selectedSeats.size)
        }
        selectionTotalValue.text = if (total == 0) {
            getString(R.string.selection_total_zero)
        } else {
            currencyFormatter.format(total)
        }
        selectionDetail.text = when {
            selectedSeats.isEmpty() -> getString(R.string.selection_hint)
            state.filter == SeatFilter.ALL -> getString(R.string.selection_locate_hint)
            else -> getString(
                R.string.selection_filtered_count,
                visibleCount,
                selectedSeats.size,
            )
        }
        suggestPairButton.isVisible = when {
            selectedSeats.isEmpty() -> true
            selectedSeats.size == 1 -> selectedSeats.single().type != SeatType.COUPLE
            else -> false
        }
        findViewById<MaterialButton>(R.id.selectionPanelButton)?.text =
            getString(R.string.selected_count_short, selectedSeats.size)

        renderSelectionRows(selectedSeats, state.filter)
    }

    private fun renderSelectionRows(selectedSeats: List<Seat>, filter: SeatFilter) {
        selectionList.removeAllViews()
        if (selectedSeats.isEmpty()) {
            return
        }

        selectedSeats.forEach { seat ->
            selectionList.addView(createSelectionRow(seat, seat.matches(filter)))
        }
    }

    private fun createSelectionRow(seat: Seat, matchesFilter: Boolean): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(68)
            alpha = if (matchesFilter) 1f else 0.55f
            setPadding(0, dp(6), dp(4), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(getColor(R.color.surface))
                setStroke(dp(1), getColor(R.color.surface_variant))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(8) }
            contentDescription = getString(
                R.string.seat_description,
                seat.id,
                seat.type.label,
                seat.zone,
            )
            setOnClickListener {
                cinemaMap.focusOnSeat(seat.id)
                bottomSheetBehavior?.state = BottomSheetBehavior.STATE_COLLAPSED
                setLandscapeSelectionPanelVisible(false)
            }
        }

        row.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(5), dp(44)).apply {
                marginStart = dp(8)
                marginEnd = dp(12)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(3).toFloat()
                setColor(
                    getColor(
                        when (seat.type) {
                            SeatType.STANDARD -> R.color.seat_standard
                            SeatType.VIP -> R.color.seat_vip
                            SeatType.COUPLE -> R.color.seat_couple
                        },
                    ),
                )
                setStroke(dp(1), getColor(R.color.seat_border))
            }
        })

        row.addView(TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = getString(
                R.string.selection_row,
                seat.id,
                seat.type.label,
                seat.zone,
                currencyFormatter.format(seat.type.price),
            )
            setTextColor(getColor(R.color.on_surface))
            textSize = 14f
            typeface = android.graphics.Typeface.create(
                "sans-serif-medium",
                android.graphics.Typeface.NORMAL,
            )
        })

        row.addView(MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle,
        ).apply {
            minWidth = 0
            minimumWidth = dp(48)
            minHeight = dp(48)
            insetTop = 0
            insetBottom = 0
            icon = getDrawable(R.drawable.ic_close_24)
            iconTint = ColorStateList.valueOf(getColor(R.color.on_surface_muted))
            iconPadding = 0
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            backgroundTintList = ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
            strokeWidth = 0
            contentDescription = getString(R.string.remove_seat_description, seat.id)
            setOnClickListener { viewModel.removeSeat(seat.id) }
        })

        return row
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val KEY_LEGEND_EXPANDED = "legend_expanded"
        const val LEGEND_ENTER_DURATION_MS = 220L
        const val LEGEND_EXIT_DURATION_MS = 150L
    }

}

