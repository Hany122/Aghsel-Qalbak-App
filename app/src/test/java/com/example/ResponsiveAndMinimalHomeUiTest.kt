package com.example

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.unit.DpRect
import com.example.domain.ActiveSheet
import com.example.domain.TasbihUiState
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger
import kotlin.math.abs

private fun DpRect.widthDp(): Float = (right - left).value
private fun DpRect.heightDp(): Float = (bottom - top).value

private fun DpRect.overlaps(other: DpRect, toleranceDp: Float = 1.5f): Boolean {
    val horizOverlap = minOf(right.value, other.right.value) - maxOf(left.value, other.left.value)
    val vertOverlap = minOf(bottom.value, other.bottom.value) - maxOf(top.value, other.top.value)
    return horizOverlap > toleranceDp && vertOverlap > toleranceDp
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MinimalSecondaryIconsAndTooltipTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun normalStateHidesButtonLabelsShowsTooltipsWithoutShiftingLayoutAndAutoDismisses() {
        var openedSheet: ActiveSheet? = null
        var autoPlayToggled = 0
        var speedCycled = 0
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(15L),
                        targetCount = BigInteger.valueOf(100L),
                        playbackSpeedMultiplier = 0.7f
                    ),
                    isEffectsActive = false,
                    onIncrement = {},
                    onDecrement = {},
                    onToggleAutoPlay = { autoPlayToggled++ },
                    onCycleSpeed = { speedCycled++ },
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = {},
                    onSelectDhikrItem = {},
                    onAddCustomDhikr = { _, _ -> true },
                    onRequestEditDhikr = {},
                    onUpdateDhikrConfig = { _, _, _ -> true },
                    onRequestDeleteDhikr = {},
                    onConfirmDeleteDhikr = {},
                    onSelectTarget = {},
                    onApplyCustomTarget = { true },
                    onToggleVibration = {},
                    onToggleSound = {},
                    onToggleHeartbeat = {},
                    onToggleNightMode = {},
                    onToggleContinueAfterTarget = {},
                    onToggleDhikrVoice = {},
                    onToggleIstighfarChant = {},
                    onToggleVoicePrompt = {},
                    onChangeVolume = {},
                    onPickCustomAudio = {},
                    onClearCustomAudio = {},
                    onPreviewAudio = {},
                    onSelectStatsPeriod = {},
                    onExportBackup = {},
                    onImportBackup = {},
                    onRequestClearHistory = {},
                    onConfirmClearHistory = {},
                    onOpenSheet = { openedSheet = it },
                    onCloseSheet = {},
                    onRequestReset = {},
                    onConfirmReset = {},
                    onStartNewWird = {},
                    onContinueAfterGoal = {},
                    onDismissCompletion = {},
                    onDeleteWirdSession = {},
                    onShareAchievement = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)

        // Normal state: NO text labels visible beside '+' or History icons.
        assertEquals(
            0,
            composeRule.onAllNodesWithText("إضافة ذكر خارج التطبيق").fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithText("سجل الإضافات").fetchSemanticsNodes().size
        )

        // Auto-play speed capsule ALWAYS shows the live speed clearly.
        composeRule.onNodeWithTag("home_speed_value_label", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("0.7X")
        composeRule.onNodeWithTag("auto_play_button").assertIsDisplayed().performClick()
        assertEquals(1, autoPlayToggled)
        composeRule.onNodeWithTag("speed_cycle_button").assertIsDisplayed().performClick()
        assertEquals(1, speedCycled)

        // Snapshot sibling positions BEFORE showing tooltips.
        val heartBefore = composeRule.onNodeWithTag("heart_tasbih_area").getUnclippedBoundsInRoot()
        val counterBefore = composeRule.onNodeWithTag("circular_counter_button").getUnclippedBoundsInRoot()
        val playBefore = composeRule.onNodeWithTag("auto_play_button").getUnclippedBoundsInRoot()

        // Tap '+' -> opens original sheet AND displays temporary floating tooltip without shifting layout.
        composeRule.onNodeWithTag("open_external_add_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(ActiveSheet.ExternalDhikrAdd, openedSheet)
        composeRule.onNodeWithTag("external_add_tooltip").assertIsDisplayed()
        composeRule.onNodeWithText("إضافة ذكر خارج التطبيق").assertIsDisplayed()

        // Verify zero layout shift.
        assertEquals(heartBefore.top.value, composeRule.onNodeWithTag("heart_tasbih_area").getUnclippedBoundsInRoot().top.value, 0.5f)
        assertEquals(counterBefore.top.value, composeRule.onNodeWithTag("circular_counter_button").getUnclippedBoundsInRoot().top.value, 0.5f)
        assertEquals(playBefore.left.value, composeRule.onNodeWithTag("auto_play_button").getUnclippedBoundsInRoot().left.value, 0.5f)

        // Auto-dismisses after timeout.
        composeRule.mainClock.advanceTimeBy(2600L)
        assertEquals(
            0,
            composeRule.onAllNodesWithText("إضافة ذكر خارج التطبيق").fetchSemanticsNodes().size
        )

        // Long-press History -> previews tooltip WITHOUT opening sheet and auto-dismisses.
        openedSheet = null
        composeRule.onNodeWithTag("open_external_history_button").performTouchInput { longClick() }
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(null, openedSheet)
        composeRule.onNodeWithTag("external_history_tooltip").assertIsDisplayed()
        composeRule.onNodeWithText("سجل الإضافات").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(2600L)
        assertEquals(
            0,
            composeRule.onAllNodesWithText("سجل الإضافات").fetchSemanticsNodes().size
        )

        // Tap History -> executes original action and opens history sheet.
        composeRule.onNodeWithTag("open_external_history_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(ActiveSheet.ExternalDhikrHistory, openedSheet)
    }
}

private fun assertResponsiveLayoutIntegrity(
    composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    expectTwoPane: Boolean,
    speedMultiplier: Float = 1.5f
) {
    val expectedSpeed = com.example.domain.PlaybackSpeedConfig.formatLabel(speedMultiplier)
    composeRule.setContent {
        WashHeartTheme(forceRtl = true) {
            MainTasbihScreen(
                uiState = TasbihUiState(
                    currentCount = BigInteger.valueOf(42L),
                    targetCount = BigInteger.valueOf(100L),
                    playbackSpeedMultiplier = speedMultiplier
                ),
                isEffectsActive = false,
                onIncrement = {},
                onDecrement = {},
                onToggleAutoPlay = {},
                onCycleSpeed = {},
                onSelectSpeed = {},
                onSelectSpeedMultiplier = {},
                onSelectDhikrItem = {},
                onAddCustomDhikr = { _, _ -> true },
                onRequestEditDhikr = {},
                onUpdateDhikrConfig = { _, _, _ -> true },
                onRequestDeleteDhikr = {},
                onConfirmDeleteDhikr = {},
                onSelectTarget = {},
                onApplyCustomTarget = { true },
                onToggleVibration = {},
                onToggleSound = {},
                onToggleHeartbeat = {},
                onToggleNightMode = {},
                onToggleContinueAfterTarget = {},
                onToggleDhikrVoice = {},
                onToggleIstighfarChant = {},
                onToggleVoicePrompt = {},
                onChangeVolume = {},
                onPickCustomAudio = {},
                onClearCustomAudio = {},
                onPreviewAudio = {},
                onSelectStatsPeriod = {},
                onExportBackup = {},
                onImportBackup = {},
                onRequestClearHistory = {},
                onConfirmClearHistory = {},
                onOpenSheet = {},
                onCloseSheet = {},
                onRequestReset = {},
                onConfirmReset = {},
                onStartNewWird = {},
                onContinueAfterGoal = {},
                onDismissCompletion = {},
                onDeleteWirdSession = {},
                onShareAchievement = {}
            )
        }
    }

    val requiredTags = listOf(
        "open_history_button",
        "open_reset_button",
        "open_settings_button",
        "app_main_title",
        "heart_tasbih_area",
        "heart_stage_label",
        "selected_dhikr_button",
        "open_external_add_button",
        "open_external_history_button",
        "auto_play_button",
        "speed_cycle_button",
        "open_target_button",
        "circular_counter_button",
        "decrement_count_button"
    )

    requiredTags.forEach { tag ->
        val node = composeRule.onNodeWithTag(tag).assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue(
            "[$tag] clipped horizontally on ${viewportWidthDp}x${viewportHeightDp}: $bounds",
            bounds.left.value >= -2f && bounds.right.value <= viewportWidthDp + 2f
        )
        assertTrue(
            "[$tag] clipped vertically on ${viewportWidthDp}x${viewportHeightDp}: $bounds",
            bounds.top.value >= -2f && bounds.bottom.value <= viewportHeightDp + 2f
        )
    }

    composeRule.onNodeWithTag("home_speed_value_label", useUnmergedTree = true)
        .assertIsDisplayed()
        .assertTextEquals(expectedSpeed)

    val heartBounds = composeRule.onNodeWithTag("heart_tasbih_area").getUnclippedBoundsInRoot()
    val counterBounds = composeRule.onNodeWithTag("circular_counter_button").getUnclippedBoundsInRoot()
    val dhikrBounds = composeRule.onNodeWithTag("selected_dhikr_button").getUnclippedBoundsInRoot()
    val addBounds = composeRule.onNodeWithTag("open_external_add_button").getUnclippedBoundsInRoot()
    val historyBounds = composeRule.onNodeWithTag("open_external_history_button").getUnclippedBoundsInRoot()

    // Heart & water-droplet ring container must stay strictly 1:1 square so nothing distorts.
    assertTrue(
        "Heart hero must remain square on ${viewportWidthDp}x${viewportHeightDp}, got ${heartBounds.widthDp()}x${heartBounds.heightDp()}",
        abs(heartBounds.widthDp() - heartBounds.heightDp()) <= 1.5f
    )

    // No overlaps between primary sections.
    assertFalse("Heart overlaps counter on ${viewportWidthDp}x${viewportHeightDp}", heartBounds.overlaps(counterBounds))
    assertFalse("Heart overlaps dhikr pill on ${viewportWidthDp}x${viewportHeightDp}", heartBounds.overlaps(dhikrBounds))
    assertFalse("Add icon overlaps history icon on ${viewportWidthDp}x${viewportHeightDp}", addBounds.overlaps(historyBounds))

    if (expectTwoPane) {
        // Two-pane adaptive layout places the heart hero and the controls in separate horizontal halves.
        val heartCenterX = (heartBounds.left.value + heartBounds.right.value) / 2f
        val counterCenterX = (counterBounds.left.value + counterBounds.right.value) / 2f
        assertTrue(
            "Expected side-by-side two-pane layout on ${viewportWidthDp}x${viewportHeightDp}, " +
                "heartCenterX=$heartCenterX counterCenterX=$counterCenterX",
            abs(heartCenterX - counterCenterX) > viewportWidthDp * 0.25f
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveSmallPhoneTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersCleanlyWithoutClippingOrOverlap() {
        assertResponsiveLayoutIntegrity(composeRule, 320f, 568f, expectTwoPane = false, speedMultiplier = 1.0f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveNormalPhoneTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersCleanlyWithoutClippingOrOverlap() {
        assertResponsiveLayoutIntegrity(composeRule, 411f, 915f, expectTwoPane = false, speedMultiplier = 1.5f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w448dp-h998dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveLargePhoneTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersCleanlyWithoutClippingOrOverlap() {
        assertResponsiveLayoutIntegrity(composeRule, 448f, 998f, expectTwoPane = false, speedMultiplier = 2.0f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsivePhoneLandscapeTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun switchesToSideBySideTwoPaneLayoutInLandscape() {
        assertResponsiveLayoutIntegrity(composeRule, 844f, 390f, expectTwoPane = true, speedMultiplier = 2.5f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w768dp-h1024dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveSmallTabletPortraitTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun scalesHeroAndControlsGracefullyOnTabletPortrait() {
        assertResponsiveLayoutIntegrity(composeRule, 768f, 1024f, expectTwoPane = false, speedMultiplier = 0.7f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveLargeTabletLandscapeTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun usesAdaptiveTwoPaneLayoutOnLargeTabletLandscape() {
        assertResponsiveLayoutIntegrity(composeRule, 1280f, 800f, expectTwoPane = true, speedMultiplier = 3.0f)
    }
}
