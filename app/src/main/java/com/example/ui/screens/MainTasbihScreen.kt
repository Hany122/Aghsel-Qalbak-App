package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.data.local.DhikrConfigEntity
import com.example.domain.ActiveSheet
import com.example.domain.CompletionPhase
import com.example.domain.HeartPosition
import com.example.domain.HeartStage
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.StatsPeriod
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihUiState
import com.example.ui.components.AwradManagerSheet
import com.example.ui.components.CircularTasbihCounter
import com.example.ui.components.ClearHistoryConfirmDialog
import com.example.ui.components.CompletionCelebrationDialog
import com.example.ui.components.CreateGoalDialog
import com.example.ui.components.DeleteDhikrConfirmDialog
import com.example.ui.components.DhikrPickerSheet
import com.example.ui.components.EditDhikrDialog
import com.example.ui.components.ExternalDhikrAddDialog
import com.example.ui.components.ExternalDhikrHistorySheet
import com.example.ui.components.DeedsAndSinsHeaderRow
import com.example.ui.components.GoalDetailsDialog
import com.example.ui.components.GoodDeedsDetailsDialog
import com.example.ui.components.HeartStageIndicatorDots
import com.example.ui.components.IstighfarMeaningPopupOverlay
import com.example.ui.components.IstighfarMeaningsLibrarySheet
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SinsDetailsDialog
import com.example.ui.components.StarrySkyBackground
import com.example.ui.components.StatisticsSheet
import com.example.ui.components.TASBIH_BEAD_COUNT
import com.example.ui.components.TargetPickerSheet
import com.example.ui.components.TasbihBeadsArc
import com.example.ui.components.TransformingHeart
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NightVoid
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import kotlinx.coroutines.delay
import java.math.BigInteger

private enum class SecondaryActionTooltip {
    EXTERNAL_ADD,
    EXTERNAL_HISTORY
}

private const val TOOLTIP_AUTO_DISMISS_MS = 2400L

@Composable
fun MainTasbihScreen(
    uiState: TasbihUiState,
    isEffectsActive: Boolean = true,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSelectSpeed: (PlaybackSpeed) -> Unit,
    onSelectSpeedMultiplier: (Float) -> Unit = {},
    onSelectDhikrItem: (DhikrConfigEntity) -> Unit,
    onAddCustomDhikr: (String, String) -> Boolean,
    onRequestEditDhikr: (DhikrConfigEntity) -> Unit,
    onUpdateDhikrConfig: (DhikrConfigEntity, String, String) -> Boolean,
    onRequestDeleteDhikr: (DhikrConfigEntity) -> Unit,
    onConfirmDeleteDhikr: (DhikrConfigEntity) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onApplyCustomTarget: (String) -> Boolean,
    onToggleVibration: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTasbihSoundOption: (TasbihSoundOption) -> Unit = {},
    onPreviewTasbihSoundOption: (TasbihSoundOption) -> Unit = {},
    onToggleHeartbeat: () -> Unit,
    onToggleNightMode: () -> Unit,
    onChangeHeartScale: (Float) -> Unit = {},
    onResetHeartScale: () -> Unit = {},
    onSelectHeartPosition: (HeartPosition) -> Unit = {},
    onSetSinsCalculationMode: (SinsCalculationMode) -> Unit = {},
    onSetSymbolicSinsBalance: (String) -> Boolean = { false },
    onOpenSinsSettings: () -> Unit = {},
    onToggleContinueAfterTarget: () -> Unit,
    onToggleDhikrVoice: () -> Unit,
    onToggleIstighfarChant: () -> Unit,
    onToggleVoicePrompt: () -> Unit,
    onChangeVolume: (Float) -> Unit,
    onPickCustomAudio: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onPreviewAudio: () -> Unit,
    onSelectStatsPeriod: (StatsPeriod) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onConfirmClearHistory: () -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onCloseSheet: () -> Unit,
    onRequestReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onStartNewWird: () -> Unit,
    onContinueAfterGoal: () -> Unit,
    onDismissCompletion: () -> Unit,
    onDeleteWirdSession: (Long) -> Unit,
    onShareAchievement: () -> Unit,
    onCelebrationFinished: () -> Unit = {},
    onAddExternalDhikr: (rawInput: String, operationId: String) -> Unit = { _, _ -> },
    onClearExternalAddError: () -> Unit = {},
    onDismissMeaningPopup: () -> Unit = {},
    onCreateGoal: (dhikrText: String, rawTarget: String, description: String, activateImmediately: Boolean) -> Boolean = { _, _, _, _ -> false },
    onActivateGoal: (Long) -> Unit = {},
    onUpdateGoalTarget: (Long, String) -> Boolean = { _, _ -> false },
    onToggleGoalPaused: (Long) -> Unit = {},
    onDeleteGoal: (Long) -> Unit = {},
    onRestoreDefaultSound: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val heartTapSource = remember { MutableInteractionSource() }
    val speedLabel = remember(uiState.playbackSpeedMultiplier) {
        PlaybackSpeedConfig.formatLabel(uiState.playbackSpeedMultiplier)
    }
    val formattedCurrent = remember(uiState.currentCount) {
        TasbihNumberUtils.formatWithGrouping(uiState.currentCount)
    }
    val formattedTarget = remember(uiState.safeTarget) {
        TasbihNumberUtils.formatWithGrouping(uiState.safeTarget)
    }
    val beadIndex = remember(uiState.currentCount) {
        TasbihNumberUtils.beadIndex(uiState.currentCount, TASBIH_BEAD_COUNT)
    }
    val heartCd = stringResource(
        R.string.cd_heart_tasbih,
        formattedCurrent,
        formattedTarget
    )
    val stageTitle = stringResource(
        when (uiState.heartStage) {
            HeartStage.STAGE_0 -> R.string.heart_stage_0
            HeartStage.STAGE_25 -> R.string.heart_stage_25
            HeartStage.STAGE_50 -> R.string.heart_stage_50
            HeartStage.STAGE_75 -> R.string.heart_stage_75
            HeartStage.STAGE_100 -> R.string.heart_stage_100
        }
    )

    var activeTooltip by remember { mutableStateOf<SecondaryActionTooltip?>(null) }
    var tooltipToken by remember { mutableIntStateOf(0) }

    val showTooltip: (SecondaryActionTooltip) -> Unit = { target ->
        activeTooltip = target
        tooltipToken++
    }
    val dismissTooltip: () -> Unit = { activeTooltip = null }

    LaunchedEffect(activeTooltip, tooltipToken) {
        if (activeTooltip != null) {
            delay(TOOLTIP_AUTO_DISMISS_MS)
            activeTooltip = null
        }
    }

    LaunchedEffect(uiState.activeSheet) {
        if (uiState.activeSheet != null) {
            activeTooltip = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        StarrySkyBackground(
            progress = uiState.progress,
            isNightModeEnabled = uiState.isNightModeEnabled
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight
            val daylight = uiState.progress.coerceIn(0f, 1f)
            val glassCardAlpha = 0.56f + daylight * 0.22f

            // Adaptive form-factor classification driven strictly by container constraints.
            val useTwoPaneLayout = availableWidth >= 600.dp &&
                (availableWidth > availableHeight * 1.08f || availableWidth >= 840.dp)
            val isTablet = availableWidth >= 600.dp && availableHeight >= 560.dp
            val isShortHeight = availableHeight < 460.dp
            val isCompactHeight = availableHeight < 700.dp
            val isNarrowWidth = availableWidth < 360.dp

            val horizontalPad = when {
                isTablet -> 20.dp
                isNarrowWidth -> 4.dp
                else -> 4.dp
            }
            val verticalPad = when {
                isShortHeight -> 4.dp
                isCompactHeight -> 4.dp
                isTablet -> 14.dp
                else -> 8.dp
            }

            if (useTwoPaneLayout) {
                val topBarBudget = if (isShortHeight) 48.dp else 52.dp
                val paneHeight = (availableHeight - topBarBudget - verticalPad * 2).coerceAtLeast(220.dp)
                val innerWidth = (availableWidth - horizontalPad * 2).coerceAtLeast(480.dp)
                val heroPaneWidth = innerWidth * 0.58f
                val controlsPaneWidth = innerWidth * 0.42f

                val headerCapsuleReserve = if (isShortHeight) 52.dp else 64.dp
                val stageReserve = if (isShortHeight) 30.dp else 40.dp
                val maxHeroWidth = (heroPaneWidth - 8.dp).coerceAtLeast(180.dp)
                val heroSize = minOf(
                    maxHeroWidth,
                    paneHeight - headerCapsuleReserve - stageReserve
                ).coerceIn(180.dp, if (isTablet) 500.dp else 340.dp)

                val counterDiameter = when {
                    isShortHeight -> (paneHeight * 0.32f).coerceIn(98.dp, 120.dp)
                    isTablet && availableWidth >= 1000.dp -> 168.dp
                    isTablet -> 154.dp
                    else -> 124.dp
                }
                val titleFontSize = when {
                    isShortHeight -> 26.sp
                    isTablet && availableWidth >= 1000.dp -> 46.sp
                    isTablet -> 38.sp
                    else -> 32.sp
                }
                val dhikrFontSize = when {
                    isShortHeight -> if (uiState.selectedDhikr.length > 26) 17.sp else 20.sp
                    isTablet -> if (uiState.selectedDhikr.length > 26) 25.sp else 32.sp
                    else -> if (uiState.selectedDhikr.length > 26) 21.sp else 26.sp
                }
                val iconVisualSize = when {
                    isShortHeight -> 34.dp
                    isTablet -> 42.dp
                    else -> 38.dp
                }
                val actionGap = if (isShortHeight) 6.dp else if (isTablet) 14.dp else 10.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalPad, vertical = verticalPad),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopUtilityBar(
                        glassCardAlpha = glassCardAlpha,
                        onOpenAwrad = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.AwradManager)
                        },
                        onOpenHistory = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.History)
                        },
                        onOpenMeanings = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.MeaningsLibrary)
                        },
                        onRequestReset = {
                            dismissTooltip()
                            onRequestReset()
                        },
                        onOpenSettings = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.Settings)
                        }
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 1280.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 12.dp)
                    ) {
                        // Hero Pane: horizontal deeds/sins bar above the full-size centered heart & droplet ring.
                        Column(
                            modifier = Modifier
                                .weight(1.12f)
                                .fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            DeedsAndSinsHeaderRow(
                                goodDeedsCount = uiState.goodDeedsCount,
                                sinsCount = uiState.displayedSinsValue,
                                goodDeedsTick = uiState.goodDeedsTick,
                                sinsTick = uiState.sinsTick,
                                isCompact = isShortHeight,
                                isTablet = isTablet,
                                onGoodDeedsClick = {
                                    dismissTooltip()
                                    onOpenSheet(ActiveSheet.GoodDeedsDetails)
                                },
                                onSinsClick = {
                                    dismissTooltip()
                                    onOpenSheet(ActiveSheet.SinsDetails)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = if (isTablet) 460.dp else 360.dp)
                            )

                            Spacer(modifier = Modifier.height(if (isShortHeight) 2.dp else 8.dp))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                HeartHeroStage(
                                    heroSize = heroSize,
                                    beadIndex = beadIndex,
                                    uiState = uiState,
                                    isCompact = isShortHeight,
                                    isEffectsActive = isEffectsActive,
                                    heartCd = heartCd,
                                    heartTapSource = heartTapSource,
                                    onIncrement = onIncrement,
                                    onCelebrationFinished = onCelebrationFinished
                                )
                            }

                            Spacer(modifier = Modifier.height(if (isShortHeight) 2.dp else 6.dp))

                            HeartStageBadge(
                                stageTitle = stageTitle,
                                purityPercent = uiState.purityPercent,
                                progress = uiState.progress,
                                isGoalReached = uiState.isGoalReached,
                                glassCardAlpha = glassCardAlpha
                            )
                        }

                        // Controls Pane: title, dhikr picker, minimal action row, and counter controls.
                        Box(
                            modifier = Modifier
                                .weight(0.88f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = minOf(controlsPaneWidth, 460.dp))
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(actionGap)
                            ) {
                                MainScreenTitle(
                                    fontSize = titleFontSize,
                                    daylight = daylight
                                )

                                if (!isShortHeight) {
                                    AutoPlayStatusBanner(
                                        visible = uiState.isAutoPlaying,
                                        speedLabel = speedLabel
                                    )
                                }

                                SelectedDhikrPill(
                                    dhikrText = uiState.selectedDhikr,
                                    fontSize = dhikrFontSize,
                                    daylight = daylight,
                                    horizontalPad = if (isShortHeight) 14.dp else 20.dp,
                                    verticalPad = if (isShortHeight) 4.dp else 6.dp,
                                    onClick = {
                                        dismissTooltip()
                                        onOpenSheet(ActiveSheet.DhikrPicker)
                                    }
                                )

                                SecondaryActionRow(
                                    iconVisualSize = iconVisualSize,
                                    daylight = daylight,
                                    isAutoPlaying = uiState.isAutoPlaying,
                                    speedLabel = speedLabel,
                                    isCompact = isShortHeight,
                                    isTablet = isTablet,
                                    activeTooltip = activeTooltip,
                                    onShowTooltip = showTooltip,
                                    onDismissTooltip = dismissTooltip,
                                    onOpenExternalAdd = { onOpenSheet(ActiveSheet.ExternalDhikrAdd) },
                                    onOpenExternalHistory = { onOpenSheet(ActiveSheet.ExternalDhikrHistory) },
                                    onToggleAutoPlay = onToggleAutoPlay,
                                    onCycleSpeed = onCycleSpeed
                                )

                                BottomCounterRow(
                                    currentCount = uiState.currentCount,
                                    safeTarget = uiState.safeTarget,
                                    formattedTarget = formattedTarget,
                                    progress = uiState.progress,
                                    pulseTick = uiState.pulseTick,
                                    isGoalReached = uiState.isGoalReached,
                                    heartCd = heartCd,
                                    externalAdditionEvent = uiState.externalAdditionEvent,
                                    counterDiameter = counterDiameter,
                                    targetMaxWidth = if (isTablet) 128.dp else if (isShortHeight) 92.dp else 108.dp,
                                    glassCardAlpha = glassCardAlpha,
                                    onOpenTarget = {
                                        dismissTooltip()
                                        onOpenSheet(ActiveSheet.TargetPicker)
                                    },
                                    onIncrement = onIncrement,
                                    onDecrement = onDecrement
                                )
                            }
                        }
                    }
                }
            } else {
                // Single-column Portrait Layout (small phone, normal phone, tall phone, tablet portrait).
                val isTabletPortrait = availableWidth >= 600.dp
                val maxContainerWidth = if (isTabletPortrait) 760.dp else 560.dp
                val usableWidth = (minOf(availableWidth, maxContainerWidth) - horizontalPad * 2)
                    .coerceAtLeast(240.dp)

                val headerCapsuleHeight = when {
                    isCompactHeight || isNarrowWidth -> 48.dp
                    isTabletPortrait -> 60.dp
                    else -> 52.dp
                }
                val counterDiameter = when {
                    availableHeight < 610.dp || isNarrowWidth -> 100.dp
                    isCompactHeight -> 110.dp
                    isTabletPortrait -> 152.dp
                    availableHeight > 880.dp -> 128.dp
                    else -> 122.dp
                }
                val titleFontSize = when {
                    availableHeight < 610.dp || isNarrowWidth -> 28.sp
                    isCompactHeight -> 32.sp
                    isTabletPortrait -> 44.sp
                    else -> 36.sp
                }
                val dhikrFontSize = when {
                    isNarrowWidth -> if (uiState.selectedDhikr.length > 26) 18.sp else 21.sp
                    isCompactHeight -> if (uiState.selectedDhikr.length > 26) 19.sp else 23.sp
                    isTabletPortrait -> if (uiState.selectedDhikr.length > 26) 26.sp else 32.sp
                    else -> if (uiState.selectedDhikr.length > 26) 22.sp else 26.sp
                }
                val iconVisualSize = when {
                    isCompactHeight || isNarrowWidth -> 34.dp
                    isTabletPortrait -> 42.dp
                    else -> 38.dp
                }

                // Heart-first budget: capsules sit cleanly above the heart, freeing the FULL screen width for the heart.
                val bottomPad = when {
                    isCompactHeight -> 4.dp
                    isTabletPortrait -> 16.dp
                    else -> 8.dp
                }
                val chromeHeightBudget = headerCapsuleHeight +
                    (if (isCompactHeight) 206.dp else if (isTabletPortrait) 270.dp else 238.dp) +
                    counterDiameter + bottomPad + verticalPad * 2
                val remainingHeightForHero = (availableHeight - chromeHeightBudget).coerceAtLeast(180.dp)
                val heroSize = minOf(
                    usableWidth,
                    remainingHeightForHero
                ).coerceIn(180.dp, if (isTabletPortrait) 500.dp else 390.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = maxContainerWidth)
                        .padding(horizontal = horizontalPad, vertical = verticalPad),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopUtilityBar(
                        glassCardAlpha = glassCardAlpha,
                        onOpenAwrad = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.AwradManager)
                        },
                        onOpenHistory = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.History)
                        },
                        onOpenMeanings = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.MeaningsLibrary)
                        },
                        onRequestReset = {
                            dismissTooltip()
                            onRequestReset()
                        },
                        onOpenSettings = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.Settings)
                        }
                    )

                    MainScreenTitle(
                        fontSize = titleFontSize,
                        daylight = daylight
                    )

                    AutoPlayStatusBanner(
                        visible = uiState.isAutoPlaying && availableHeight >= 600.dp,
                        speedLabel = speedLabel
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 6.dp))

                    // Horizontal Sins (left) and Good Deeds (right) capsules above the heart.
                    DeedsAndSinsHeaderRow(
                        goodDeedsCount = uiState.goodDeedsCount,
                        sinsCount = uiState.displayedSinsValue,
                        goodDeedsTick = uiState.goodDeedsTick,
                        sinsTick = uiState.sinsTick,
                        isCompact = isCompactHeight || isNarrowWidth,
                        isTablet = isTabletPortrait,
                        onGoodDeedsClick = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.GoodDeedsDetails)
                        },
                        onSinsClick = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.SinsDetails)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isNarrowWidth) 2.dp else 6.dp)
                            .widthIn(max = if (isTabletPortrait) 520.dp else 440.dp)
                    )

                    // Full-width hero canvas keeping the 3D heart & complete droplet ring at original full scale.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HeartHeroStage(
                            heroSize = heroSize,
                            beadIndex = beadIndex,
                            uiState = uiState,
                            isCompact = isCompactHeight,
                            isEffectsActive = isEffectsActive,
                            heartCd = heartCd,
                            heartTapSource = heartTapSource,
                            onIncrement = onIncrement,
                            onCelebrationFinished = onCelebrationFinished
                        )
                    }

                    // Compact lower dock: stage badge, dhikr selector with flourishes, secondary icons, counter ring.
                    HeartStageBadge(
                        stageTitle = stageTitle,
                        purityPercent = uiState.purityPercent,
                        progress = uiState.progress,
                        isGoalReached = uiState.isGoalReached,
                        glassCardAlpha = glassCardAlpha
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 3.dp else 6.dp))

                    SelectedDhikrPill(
                        dhikrText = uiState.selectedDhikr,
                        fontSize = dhikrFontSize,
                        daylight = daylight,
                        horizontalPad = if (isNarrowWidth) 14.dp else 20.dp,
                        verticalPad = if (isCompactHeight) 3.dp else 5.dp,
                        onClick = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.DhikrPicker)
                        }
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 0.dp else 2.dp))

                    SecondaryActionRow(
                        iconVisualSize = iconVisualSize,
                        daylight = daylight,
                        isAutoPlaying = uiState.isAutoPlaying,
                        speedLabel = speedLabel,
                        isCompact = isCompactHeight || isNarrowWidth,
                        isTablet = isTabletPortrait,
                        activeTooltip = activeTooltip,
                        onShowTooltip = showTooltip,
                        onDismissTooltip = dismissTooltip,
                        onOpenExternalAdd = { onOpenSheet(ActiveSheet.ExternalDhikrAdd) },
                        onOpenExternalHistory = { onOpenSheet(ActiveSheet.ExternalDhikrHistory) },
                        onToggleAutoPlay = onToggleAutoPlay,
                        onCycleSpeed = onCycleSpeed
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 6.dp))

                    BottomCounterRow(
                        currentCount = uiState.currentCount,
                        safeTarget = uiState.safeTarget,
                        formattedTarget = formattedTarget,
                        progress = uiState.progress,
                        pulseTick = uiState.pulseTick,
                        isGoalReached = uiState.isGoalReached,
                        heartCd = heartCd,
                        externalAdditionEvent = uiState.externalAdditionEvent,
                        counterDiameter = counterDiameter,
                        targetMaxWidth = when {
                            isNarrowWidth -> 82.dp
                            isTabletPortrait -> 136.dp
                            else -> 106.dp
                        },
                        glassCardAlpha = glassCardAlpha,
                        onOpenTarget = {
                            dismissTooltip()
                            onOpenSheet(ActiveSheet.TargetPicker)
                        },
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        modifier = Modifier.padding(bottom = bottomPad)
                    )
                }
            }
        }

        // Non-blocking educational Istighfar meaning overlay (never pauses auto-play or affects counters).
        IstighfarMeaningPopupOverlay(
            meaning = uiState.activeMeaningPopup,
            onDismiss = onDismissMeaningPopup,
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        )
    }

    when (val sheet = uiState.activeSheet) {
        ActiveSheet.DhikrPicker -> {
            DhikrPickerSheet(
                selectedDhikr = uiState.selectedDhikr,
                dhikrItems = uiState.dhikrItems,
                onSelectDhikrItem = onSelectDhikrItem,
                onAddCustomDhikr = onAddCustomDhikr,
                onEditDhikr = onRequestEditDhikr,
                onRequestDeleteDhikr = onRequestDeleteDhikr,
                onDismiss = onCloseSheet
            )
        }

        is ActiveSheet.EditDhikr -> {
            EditDhikrDialog(
                item = sheet.item,
                onSave = { newName, newTarget -> onUpdateDhikrConfig(sheet.item, newName, newTarget) },
                onDismiss = { onOpenSheet(ActiveSheet.DhikrPicker) }
            )
        }

        is ActiveSheet.DeleteDhikrConfirm -> {
            DeleteDhikrConfirmDialog(
                item = sheet.item,
                onConfirm = { onConfirmDeleteDhikr(sheet.item) },
                onDismiss = { onOpenSheet(ActiveSheet.DhikrPicker) }
            )
        }

        ActiveSheet.TargetPicker -> {
            TargetPickerSheet(
                currentTarget = uiState.safeTarget,
                onSelectTarget = onSelectTarget,
                onApplyCustomTarget = onApplyCustomTarget,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.Settings -> {
            SettingsSheet(
                playbackSpeed = uiState.playbackSpeed,
                playbackSpeedMultiplier = uiState.playbackSpeedMultiplier,
                isVibrationEnabled = uiState.isVibrationEnabled,
                isSoundEnabled = uiState.isSoundEnabled,
                tasbihSoundOption = uiState.tasbihSoundOption,
                isHeartbeatEnabled = uiState.isHeartbeatEnabled,
                isNightModeEnabled = uiState.isNightModeEnabled,
                heartScale = uiState.heartScale,
                heartPosition = uiState.heartPosition,
                sinsCalculationMode = uiState.sinsCalculationMode,
                definedSinsInitialBalance = uiState.definedSinsInitialBalance,
                sinsCount = uiState.sinsCount,
                openSinsCounter = uiState.openSinsCounter,
                scrollToSinsTrigger = uiState.settingsScrollToSinsTrigger,
                continueAfterTarget = uiState.continueAfterTarget,
                isDhikrVoiceEnabled = uiState.isDhikrVoiceEnabled,
                isIstighfarChantEnabled = uiState.isIstighfarChantEnabled,
                isVoicePromptEnabled = uiState.isVoicePromptEnabled,
                audioVolume = uiState.audioVolume,
                customAudioName = uiState.customAudioName,
                ttsAvailable = uiState.ttsAvailable,
                onSelectSpeed = onSelectSpeed,
                onSelectSpeedMultiplier = onSelectSpeedMultiplier,
                onToggleVibration = onToggleVibration,
                onToggleSound = onToggleSound,
                onSelectTasbihSoundOption = onSelectTasbihSoundOption,
                onPreviewTasbihSoundOption = onPreviewTasbihSoundOption,
                onRestoreDefaultSound = onRestoreDefaultSound,
                onToggleHeartbeat = onToggleHeartbeat,
                onToggleNightMode = onToggleNightMode,
                onChangeHeartScale = onChangeHeartScale,
                onResetHeartScale = onResetHeartScale,
                onSelectHeartPosition = onSelectHeartPosition,
                onSetSinsCalculationMode = onSetSinsCalculationMode,
                onSetSymbolicSinsBalance = onSetSymbolicSinsBalance,
                onOpenMeaningsLibrary = { onOpenSheet(ActiveSheet.MeaningsLibrary) },
                onToggleContinueAfterTarget = onToggleContinueAfterTarget,
                onToggleDhikrVoice = onToggleDhikrVoice,
                onToggleIstighfarChant = onToggleIstighfarChant,
                onToggleVoicePrompt = onToggleVoicePrompt,
                onChangeVolume = onChangeVolume,
                onPickCustomAudio = onPickCustomAudio,
                onClearCustomAudio = onClearCustomAudio,
                onPreviewAudio = onPreviewAudio,
                onRequestReset = onRequestReset,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.History -> {
            StatisticsSheet(
                statistics = uiState.statistics,
                selectedPeriod = uiState.statsPeriod,
                completedWirds = uiState.completedWirds,
                statusMessage = uiState.statusMessage,
                onSelectPeriod = onSelectStatsPeriod,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onDeleteSession = onDeleteWirdSession,
                onRequestClearHistory = onRequestClearHistory,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.ClearHistoryConfirm -> {
            ClearHistoryConfirmDialog(
                onConfirm = onConfirmClearHistory,
                onDismiss = { onOpenSheet(ActiveSheet.History) }
            )
        }

        ActiveSheet.ResetConfirm -> {
            ResetConfirmDialog(
                onConfirm = onConfirmReset,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.ExternalDhikrAdd -> {
            ExternalDhikrAddDialog(
                selectedDhikr = uiState.selectedDhikr,
                currentCount = uiState.currentCount,
                targetCount = uiState.safeTarget,
                isSaving = uiState.isAddingExternalCount,
                externalSaveError = uiState.externalAddError,
                onConfirmAdd = onAddExternalDhikr,
                onClearError = onClearExternalAddError,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.ExternalDhikrHistory -> {
            ExternalDhikrHistorySheet(
                logs = uiState.externalDhikrLogs,
                externalTotalCount = uiState.externalTotalCount,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.GoodDeedsDetails -> {
            GoodDeedsDetailsDialog(
                currentGoalGoodDeeds = uiState.currentGoalGoodDeeds,
                cumulativeGoodDeeds = uiState.goodDeedsCount,
                totalIstighfarAllGoals = maxOf(uiState.totalDhikrAllGoals, uiState.totalIstighfarAllGoals),
                directIstighfarAllGoals = maxOf(uiState.directDhikrAllGoals, uiState.directIstighfarAllGoals),
                externalIstighfarAllGoals = maxOf(uiState.externalDhikrAllGoals, uiState.externalIstighfarAllGoals),
                goalHistory = uiState.goalHistory,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.SinsDetails -> {
            SinsDetailsDialog(
                currentSinsValue = uiState.displayedSinsValue,
                sinsCalculationMode = uiState.sinsCalculationMode,
                currentGoalDecreases = uiState.currentGoalSinsDecreased,
                totalDecreasesAllGoals = uiState.totalSinsDecreasedAllGoals,
                goalHistory = uiState.goalHistory,
                onChangeSinsMode = onOpenSinsSettings,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.MeaningsLibrary -> {
            IstighfarMeaningsLibrarySheet(
                shownMeaningIds = uiState.shownMeaningIds,
                totalIstighfarAllGoals = uiState.totalIstighfarAllGoals,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.AwradManager -> {
            AwradManagerSheet(
                goals = uiState.goals,
                activeGoalId = uiState.activeGoalId,
                onOpenCreateGoal = { onOpenSheet(ActiveSheet.CreateGoal) },
                onSelectGoalDetails = { goalId -> onOpenSheet(ActiveSheet.GoalDetails(goalId)) },
                onActivateGoal = onActivateGoal,
                onDismiss = onCloseSheet
            )
        }

        ActiveSheet.CreateGoal -> {
            CreateGoalDialog(
                onCreateGoal = onCreateGoal,
                onDismiss = { onOpenSheet(ActiveSheet.AwradManager) }
            )
        }

        is ActiveSheet.GoalDetails -> {
            val selectedGoal = uiState.goals.firstOrNull { it.id == sheet.goalId }
            if (selectedGoal != null) {
                GoalDetailsDialog(
                    goal = selectedGoal,
                    isActive = selectedGoal.id == uiState.activeGoalId,
                    canDelete = uiState.goals.size > 1,
                    onActivateGoal = onActivateGoal,
                    onUpdateTarget = onUpdateGoalTarget,
                    onTogglePaused = onToggleGoalPaused,
                    onDeleteGoal = onDeleteGoal,
                    onBackToManager = { onOpenSheet(ActiveSheet.AwradManager) },
                    onDismiss = onCloseSheet
                )
            }
        }

        null -> Unit
    }

    if (uiState.completionPhase == CompletionPhase.COMPLETION_DIALOG ||
        (uiState.completionPhase != CompletionPhase.CELEBRATION && uiState.showCompletionDialog)
    ) {
        CompletionCelebrationDialog(
            dhikrText = uiState.selectedDhikr,
            count = uiState.currentCount,
            onStartNewWird = onStartNewWird,
            onContinueDhikr = onContinueAfterGoal,
            onShareAchievement = onShareAchievement,
            onDismiss = onDismissCompletion
        )
    }
}

@Composable
private fun TopUtilityBar(
    glassCardAlpha: Float,
    onOpenAwrad: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMeanings: () -> Unit,
    onRequestReset: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = CircleShape,
                color = GlassOverlay.copy(alpha = glassCardAlpha),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                IconButton(
                    onClick = onOpenAwrad,
                    modifier = Modifier.testTag("open_awrad_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bookmarks,
                        contentDescription = stringResource(R.string.cd_open_awrad),
                        tint = SoftMoonGold,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = GlassOverlay.copy(alpha = glassCardAlpha),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("open_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = stringResource(R.string.cd_history),
                        tint = SoftMoonGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = GlassOverlay.copy(alpha = glassCardAlpha),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                IconButton(
                    onClick = onOpenMeanings,
                    modifier = Modifier.testTag("open_meanings_library_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = stringResource(R.string.cd_open_meanings_library),
                        tint = SoftMoonGold,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = CircleShape,
                color = GlassOverlay.copy(alpha = glassCardAlpha),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                IconButton(
                    onClick = onRequestReset,
                    modifier = Modifier.testTag("open_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_reset),
                        tint = MutedSilver,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = GlassOverlay.copy(alpha = glassCardAlpha),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = SoftMoonGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScreenTitle(
    fontSize: TextUnit,
    daylight: Float
) {
    Text(
        text = stringResource(R.string.title_wash_your_heart),
        style = TextStyle(
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = lerp(SoftMoonGold, Color(0xFFFFF8E6), daylight * 0.65f),
            shadow = Shadow(
                color = lerp(ChampagneGold.copy(alpha = 0.55f), Color(0xCC132642), daylight),
                offset = Offset(0f, daylight * 3.5f),
                blurRadius = if (daylight > 0.35f) 14f else 22f
            )
        ),
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("app_main_title")
    )
}

@Composable
private fun AutoPlayStatusBanner(
    visible: Boolean,
    speedLabel: String
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldDeep.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.6f)),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Text(
                text = "${stringResource(R.string.label_auto_active)} • $speedLabel",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = EmeraldBright,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HeartHeroStage(
    heroSize: Dp,
    beadIndex: Int,
    uiState: TasbihUiState,
    isCompact: Boolean,
    isEffectsActive: Boolean,
    heartCd: String,
    heartTapSource: MutableInteractionSource,
    onIncrement: () -> Unit,
    onCelebrationFinished: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(heroSize)
            .testTag("heart_tasbih_area")
            .semantics { contentDescription = heartCd }
            .clickable(
                interactionSource = heartTapSource,
                indication = null,
                onClick = onIncrement
            ),
        contentAlignment = Alignment.Center
    ) {
        TasbihBeadsArc(
            currentCount = beadIndex,
            pulseTick = uiState.pulseTick,
            progress = uiState.progress,
            isGoalReached = uiState.isGoalReached,
            modifier = Modifier.fillMaxSize()
        )

        TransformingHeart(
            progress = uiState.progress,
            pulseTick = uiState.pulseTick,
            isGoalReached = uiState.isGoalReached,
            healingSpots = uiState.healingSpots,
            heartScale = uiState.heartScale,
            heartPosition = uiState.heartPosition,
            maxSafeHeartFraction = if (isCompact) 0.90f else 0.96f,
            isHeartbeatEnabled = uiState.isHeartbeatEnabled,
            isEffectsActive = isEffectsActive,
            activeBeadIndex = beadIndex,
            skyDaylight = uiState.progress,
            externalCelebrationTrigger = uiState.externalCelebrationTrigger,
            onCelebrationFinished = onCelebrationFinished,
            modifier = Modifier.fillMaxSize()
        )
    }
}

// HeroWithDeedsRow removed: Deeds & Sins header capsules now live cleanly above the full-size HeartHeroStage.

@Composable
private fun HeartStageBadge(
    stageTitle: String,
    purityPercent: Int,
    progress: Float,
    isGoalReached: Boolean,
    glassCardAlpha: Float
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = GlassOverlay.copy(alpha = glassCardAlpha),
        border = BorderStroke(
            1.dp,
            if (isGoalReached) ChampagneGold.copy(alpha = 0.65f) else SubtleBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeartStageIndicatorDots(progress = progress)
            Text(
                text = "$stageTitle • $purityPercent%",
                fontFamily = ReadexProFontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                color = if (isGoalReached) SoftMoonGold else MutedSilver,
                modifier = Modifier.testTag("heart_stage_label")
            )
        }
    }
}

@Composable
private fun SelectedDhikrPill(
    dhikrText: String,
    fontSize: TextUnit,
    daylight: Float,
    horizontalPad: Dp,
    verticalPad: Dp,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassOverlay.copy(alpha = (0.48f + daylight * 0.30f).coerceIn(0.48f, 0.80f)),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f + daylight * 0.20f)),
        modifier = Modifier
            .testTag("selected_dhikr_button")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = dhikrText,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = (fontSize.value * 1.2f).sp,
                color = PearlWhite,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_dhikr_list),
                tint = ChampagneGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Calm minimal secondary action bar:
 * 1) Icon-only green '+' button (shows temporary floating tooltip on touch/long-press).
 * 2) Icon-only gold history button (shows temporary floating tooltip on touch/long-press).
 * 3) Compact auto-play capsule displaying play/pause icon beside the live speed (e.g. ▶ 1.0X).
 */
@Composable
private fun SecondaryActionRow(
    iconVisualSize: Dp,
    daylight: Float,
    isAutoPlaying: Boolean,
    speedLabel: String,
    isCompact: Boolean,
    isTablet: Boolean,
    activeTooltip: SecondaryActionTooltip?,
    onShowTooltip: (SecondaryActionTooltip) -> Unit,
    onDismissTooltip: () -> Unit,
    onOpenExternalAdd: () -> Unit,
    onOpenExternalHistory: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    val addTooltipText = stringResource(R.string.action_add_external_dhikr)
    val historyTooltipText = stringResource(R.string.action_external_history)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinimalIconWithTooltip(
            icon = Icons.Rounded.Add,
            iconTint = EmeraldBright,
            borderColor = EmeraldBright.copy(alpha = 0.58f),
            backgroundColor = GlassOverlay.copy(alpha = (0.50f + daylight * 0.28f).coerceIn(0.50f, 0.80f)),
            visualSize = iconVisualSize,
            iconSize = iconVisualSize * 0.55f,
            tooltipText = addTooltipText,
            isTooltipVisible = activeTooltip == SecondaryActionTooltip.EXTERNAL_ADD,
            buttonTag = "open_external_add_button",
            tooltipTag = "external_add_tooltip",
            onClick = {
                onShowTooltip(SecondaryActionTooltip.EXTERNAL_ADD)
                onOpenExternalAdd()
            },
            onLongClick = { onShowTooltip(SecondaryActionTooltip.EXTERNAL_ADD) },
            onDismissTooltip = onDismissTooltip
        )

        MinimalIconWithTooltip(
            icon = Icons.Outlined.History,
            iconTint = SoftMoonGold,
            borderColor = ChampagneGold.copy(alpha = 0.58f),
            backgroundColor = GlassOverlay.copy(alpha = (0.48f + daylight * 0.28f).coerceIn(0.48f, 0.78f)),
            visualSize = iconVisualSize,
            iconSize = iconVisualSize * 0.52f,
            tooltipText = historyTooltipText,
            isTooltipVisible = activeTooltip == SecondaryActionTooltip.EXTERNAL_HISTORY,
            buttonTag = "open_external_history_button",
            tooltipTag = "external_history_tooltip",
            onClick = {
                onShowTooltip(SecondaryActionTooltip.EXTERNAL_HISTORY)
                onOpenExternalHistory()
            },
            onLongClick = { onShowTooltip(SecondaryActionTooltip.EXTERNAL_HISTORY) },
            onDismissTooltip = onDismissTooltip
        )

        AutoPlaySpeedCapsule(
            isAutoPlaying = isAutoPlaying,
            speedLabel = speedLabel,
            capsuleHeight = iconVisualSize,
            isCompact = isCompact,
            isTablet = isTablet,
            onToggleAutoPlay = {
                onDismissTooltip()
                onToggleAutoPlay()
            },
            onCycleSpeed = {
                onDismissTooltip()
                onCycleSpeed()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalIconWithTooltip(
    icon: ImageVector,
    iconTint: Color,
    borderColor: Color,
    backgroundColor: Color,
    visualSize: Dp,
    iconSize: Dp,
    tooltipText: String,
    isTooltipVisible: Boolean,
    buttonTag: String,
    tooltipTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDismissTooltip: () -> Unit
) {
    val density = LocalDensity.current
    val tooltipOffsetYPx = remember(density) { with(density) { 50.dp.roundToPx() } }

    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(buttonTag)
            .semantics { contentDescription = tooltipText }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.size(visualSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        if (isTooltipVisible) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, tooltipOffsetYPx),
                onDismissRequest = onDismissTooltip,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightVoid.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.72f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .testTag(tooltipTag)
                ) {
                    Text(
                        text = tooltipText,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = PearlWhite,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoPlaySpeedCapsule(
    isAutoPlaying: Boolean,
    speedLabel: String,
    capsuleHeight: Dp,
    isCompact: Boolean,
    isTablet: Boolean,
    onToggleAutoPlay: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    val accentColor = if (isAutoPlaying) EmeraldBright else SoftMoonGold
    val borderColor = if (isAutoPlaying) {
        EmeraldBright.copy(alpha = 0.85f)
    } else {
        ChampagneGold.copy(alpha = 0.62f)
    }
    val containerColor = if (isAutoPlaying) {
        EmeraldDeep.copy(alpha = 0.92f)
    } else {
        NightVoid.copy(alpha = 0.80f)
    }

    // Force LTR inside this compact badge so the play triangle sits cleanly beside the value (e.g. ▶ 1.0X).
    val outerHeight = maxOf(capsuleHeight, 48.dp)
    val visualVerticalInset = ((outerHeight - capsuleHeight) / 2f).coerceAtLeast(0.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.height(outerHeight),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = containerColor,
                border = BorderStroke(1.1.dp, borderColor),
                modifier = Modifier
                    .matchParentSize()
                    .padding(vertical = visualVerticalInset)
            ) {}

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .height(outerHeight)
                        .widthIn(min = if (isCompact) 38.dp else 44.dp)
                        .testTag("auto_play_button")
                        .semantics {
                            contentDescription = if (isAutoPlaying) {
                                "إيقاف التشغيل التلقائي ($speedLabel)"
                            } else {
                                "تشغيل تلقائي بسرعة $speedLabel"
                            }
                        }
                        .clickable(onClick = onToggleAutoPlay)
                        .padding(start = 12.dp, end = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = accentColor,
                        modifier = Modifier.size(if (isTablet) 22.dp else 19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(capsuleHeight * 0.48f)
                        .background(borderColor.copy(alpha = 0.40f))
                )

                Box(
                    modifier = Modifier
                        .height(outerHeight)
                        .widthIn(min = if (isCompact) 48.dp else 54.dp)
                        .testTag("speed_cycle_button")
                        .semantics {
                            contentDescription = "سرعة التشغيل التلقائي الحالية $speedLabel"
                        }
                        .clickable(onClick = onCycleSpeed)
                        .padding(start = 8.dp, end = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speedLabel,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = when {
                            isCompact -> 13.sp
                            isTablet -> 16.sp
                            else -> 14.5.sp
                        },
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("home_speed_value_label")
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomCounterRow(
    currentCount: BigInteger,
    safeTarget: BigInteger,
    formattedTarget: String,
    progress: Float,
    pulseTick: Long,
    isGoalReached: Boolean,
    heartCd: String,
    externalAdditionEvent: com.example.domain.ExternalAdditionEvent?,
    counterDiameter: Dp,
    targetMaxWidth: Dp,
    glassCardAlpha: Float,
    onOpenTarget: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = GlassOverlay.copy(alpha = glassCardAlpha.coerceAtLeast(0.68f)),
            border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(min = 68.dp, max = targetMaxWidth)
                .heightIn(min = 48.dp)
                .testTag("open_target_button")
                .clickable(onClick = onOpenTarget)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.label_target_picker),
                    fontSize = 11.sp,
                    color = MutedSilver,
                    maxLines = 1
                )
                Text(
                    text = formattedTarget,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = when {
                        formattedTarget.length >= 13 -> 11.sp
                        formattedTarget.length >= 9 -> 13.sp
                        formattedTarget.length >= 6 -> 15.sp
                        else -> 17.sp
                    },
                    color = SoftMoonGold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        CircularTasbihCounter(
            currentCount = currentCount,
            targetCount = safeTarget,
            progress = progress,
            pulseTick = pulseTick,
            isGoalReached = isGoalReached,
            accessibilityLabel = heartCd,
            externalAdditionEvent = externalAdditionEvent,
            onTap = onIncrement,
            diameter = counterDiameter
        )

        val canDecrement = currentCount > BigInteger.ZERO
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassOverlay.copy(alpha = if (canDecrement) 0.72f else 0.34f),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("decrement_count_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_decrement),
                    tint = if (canDecrement) SoftMoonGold else MutedSilver.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
