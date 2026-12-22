package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.local.ExternalDhikrLogEntity
import com.example.domain.ActiveSheet
import com.example.domain.TasbihUiState
import com.example.ui.components.ExternalDhikrAddDialog
import com.example.ui.components.ExternalDhikrHistorySheet
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExternalDhikrUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainScreenShowsCompactExternalDhikrAndHistoryButtons() {
        var openedSheet: ActiveSheet? = null
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(2000L),
                        targetCount = BigInteger.valueOf(10000L)
                    ),
                    isEffectsActive = false,
                    onIncrement = {},
                    onDecrement = {},
                    onToggleAutoPlay = {},
                    onCycleSpeed = {},
                    onSelectSpeed = {},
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

        composeRule.onNodeWithTag("open_external_add_button").assertIsDisplayed().performClick()
        assertEquals(ActiveSheet.ExternalDhikrAdd, openedSheet)

        composeRule.onNodeWithTag("open_external_history_button").assertIsDisplayed().performClick()
        assertEquals(ActiveSheet.ExternalDhikrHistory, openedSheet)
    }

    @Test
    fun externalDhikrDialogValidatesAndConfirmsAddition() {
        var submittedAmount: String? = null
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                ExternalDhikrAddDialog(
                    selectedDhikr = "أستغفر الله",
                    currentCount = BigInteger.valueOf(2000L),
                    targetCount = BigInteger.valueOf(10000L),
                    isSaving = false,
                    externalSaveError = null,
                    onConfirmAdd = { raw, _ -> submittedAmount = raw },
                    onClearError = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("أضف ذكرك").assertIsDisplayed()
        // Empty submission displays validation error.
        composeRule.onNodeWithTag("external_dialog_submit").performClick()
        composeRule.onNodeWithTag("external_dhikr_error").assertIsDisplayed()

        // Valid input displays preview card, confirmation step, and submits once.
        composeRule.onNodeWithTag("external_dhikr_input").performTextInput("2000")
        composeRule.onNodeWithTag("external_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("external_dialog_submit").performClick()

        composeRule.onNodeWithTag("external_confirm_amount").assertIsDisplayed()
        composeRule.onNodeWithTag("external_confirm_button").performClick()
        assertEquals("2000", submittedAmount)
    }

    @Test
    fun historySheetShowsEmptyStateAndPopulatedSummaryAccurately() {
        val sampleLogs = listOf(
            ExternalDhikrLogEntity(
                id = 2L,
                operationId = "op-new",
                dhikrText = "أستغفر الله",
                addedCount = 2000,
                addedCountText = "2000",
                previousCountText = "1500",
                newCountText = "3500",
                targetCountText = "10000",
                createdAtMillis = Calendar.getInstance().apply {
                    set(2026, Calendar.DECEMBER, 22, 20, 30, 0)
                }.timeInMillis
            ),
            ExternalDhikrLogEntity(
                id = 1L,
                operationId = "op-old",
                dhikrText = "أستغفر الله",
                addedCount = 500,
                addedCountText = "500",
                previousCountText = "1000",
                newCountText = "1500",
                targetCountText = "10000",
                createdAtMillis = Calendar.getInstance().apply {
                    set(2026, Calendar.DECEMBER, 21, 11, 15, 0)
                }.timeInMillis
            )
        )

        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                ExternalDhikrHistorySheet(
                    logs = sampleLogs,
                    externalTotalCount = BigInteger.valueOf(2500L),
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("external_history_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("سجل الإضافات الخارجية").assertIsDisplayed()
        composeRule.onNodeWithText("2,500").assertIsDisplayed()
        composeRule.onNodeWithText("08:30 مساءً").assertIsDisplayed()
        composeRule.onNodeWithText("11:15 صباحًا").assertIsDisplayed()
        composeRule.onNodeWithTag("external_history_item_op-new").assertIsDisplayed()
        composeRule.onNodeWithTag("external_history_item_op-old").assertIsDisplayed()
    }

    @Test
    fun historySheetShowsFriendlyEmptyMessageWhenNoEntriesExist() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                ExternalDhikrHistorySheet(
                    logs = emptyList(),
                    externalTotalCount = BigInteger.ZERO,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("external_history_empty").assertIsDisplayed()
        composeRule.onNodeWithText("لا توجد إضافات خارجية حتى الآن").assertIsDisplayed()
    }
}
