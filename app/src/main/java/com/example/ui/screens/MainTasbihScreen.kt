package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DhikrConfigEntity
import com.example.domain.ActiveSheet
import com.example.domain.CompletionPhase
import com.example.domain.HeartPosition
import com.example.domain.HeartStage
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.StatsPeriod
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihUiState
import java.math.BigInteger
import com.example.ui.components.CircularTasbihCounter
import com.example.ui.components.ClearHistoryConfirmDialog
import com.example.ui.components.CompletionCelebrationDialog
import com.example.ui.components.DeleteDhikrConfirmDialog
import com.example.ui.components.DhikrPickerSheet
import com.example.ui.components.EditDhikrDialog
import com.example.ui.components.ExternalDhikrAddDialog
import com.example.ui.components.ExternalDhikrHistorySheet
import com.example.ui.components.HeartStageIndicatorDots
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.StarrySkyBackground
import com.example.ui.components.StatisticsSheet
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
        TasbihNumberUtils.beadIndex(uiState.currentCount, com.example.ui.components.TASBIH_BEAD_COUNT)
    }
    val heartCd = stringResource(
        R.string.cd_heart_tasbih,
        formattedCurrent,
        formattedTarget
    )
    val stageTitleRes = when (uiState.heartStage) {
        HeartStage.STAGE_0 -> R.string.heart_stage_0
        HeartStage.STAGE_25 -> R.string.heart_stage_25
        HeartStage.STAGE_50 -> R.string.heart_stage_50
        HeartStage.STAGE_75 -> R.string.heart_stage_75
        HeartStage.STAGE_100 -> R.string.heart_stage_100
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
            val isCompactHeight = maxHeight < 700.dp
            val daylight = uiState.progress.coerceIn(0f, 1f)
            // Keep frosted glass cards crisp and readable across both starry night and bright daylight.
            val glassCardAlpha = 0.56f + daylight * 0.22f
            val heroSize = if (isCompactHeight) {
                minOf(maxWidth * 0.94f, maxHeight * 0.43f).coerceIn(196.dp, 330.dp)
            } else {
                minOf(maxWidth * 1.0f, maxHeight * 0.51f).coerceIn(274.dp, 424.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 4.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Minimal uncluttered top utility row.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GlassOverlay.copy(alpha = glassCardAlpha),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        IconButton(
                            onClick = { onOpenSheet(ActiveSheet.History) },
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
                                onClick = { onOpenSheet(ActiveSheet.Settings) },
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

                Spacer(modifier = Modifier.height(if (isCompactHeight) 0.dp else 4.dp))

                Text(
                    text = stringResource(R.string.title_wash_your_heart),
                    style = TextStyle(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactHeight) 34.sp else 40.sp,
                        color = androidx.compose.ui.graphics.lerp(
                            SoftMoonGold,
                            Color(0xFFFFF8E6),
                            daylight * 0.65f
                        ),
                        shadow = Shadow(
                            color = androidx.compose.ui.graphics.lerp(
                                ChampagneGold.copy(alpha = 0.55f),
                                Color(0xCC132642),
                                daylight
                            ),
                            offset = Offset(0f, daylight * 3.5f),
                            blurRadius = if (daylight > 0.35f) 14f else 22f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("app_main_title")
                )

                AnimatedVisibility(
                    visible = uiState.isAutoPlaying,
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.65f))

                // Center Hero Stage: aligned full-size Box so falling pearl drops start from exact bead centers.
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
                        maxSafeHeartFraction = if (isCompactHeight) 0.90f else 0.96f,
                        isHeartbeatEnabled = uiState.isHeartbeatEnabled,
                        isEffectsActive = isEffectsActive,
                        activeBeadIndex = beadIndex,
                        skyDaylight = uiState.progress,
                        externalCelebrationTrigger = uiState.externalCelebrationTrigger,
                        onCelebrationFinished = onCelebrationFinished,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = GlassOverlay.copy(alpha = glassCardAlpha),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isGoalReached) ChampagneGold.copy(alpha = 0.65f) else SubtleBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeartStageIndicatorDots(progress = uiState.progress)
                        Text(
                            text = "${stringResource(stageTitleRes)} • ${uiState.purityPercent}%",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 11.sp,
                            color = if (uiState.isGoalReached) SoftMoonGold else MutedSilver,
                            modifier = Modifier.testTag("heart_stage_label")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassOverlay.copy(alpha = (0.42f + daylight * 0.34f).coerceIn(0.42f, 0.78f)),
                    border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.25f + daylight * 0.20f)),
                    modifier = Modifier
                        .testTag("selected_dhikr_button")
                        .clickable { onOpenSheet(ActiveSheet.DhikrPicker) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.selectedDhikr,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (uiState.selectedDhikr.length > 26) 23.sp else 30.sp,
                            color = PearlWhite,
                            textAlign = TextAlign.Center,
                            maxLines = 2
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

                Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 8.dp))

                // Compact external dhikr tracking controls (sleek visual pills preserving 48.dp touch target).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_external_add_button")
                            .semantics { contentDescription = "إضافة عدد ذكر تم خارج التطبيق" }
                            .clickable { onOpenSheet(ActiveSheet.ExternalDhikrAdd) },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GlassOverlay.copy(alpha = (0.48f + daylight * 0.28f).coerceIn(0.48f, 0.78f)),
                            border = BorderStroke(0.9.dp, EmeraldBright.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_add_external_dhikr),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isCompactHeight) 10.sp else 10.5.sp,
                                    color = PearlWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_external_history_button")
                            .semantics { contentDescription = "عرض سجل الإضافات الخارجية" }
                            .clickable { onOpenSheet(ActiveSheet.ExternalDhikrHistory) },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GlassOverlay.copy(alpha = (0.46f + daylight * 0.28f).coerceIn(0.46f, 0.76f)),
                            border = BorderStroke(0.9.dp, GlassBorder.copy(alpha = 0.35f + daylight * 0.18f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = SoftMoonGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_external_history),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isCompactHeight) 10.sp else 10.5.sp,
                                    color = SoftMoonGold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.55f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactHeight) 8.dp else 18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = GlassOverlay.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .widthIn(min = 72.dp, max = 104.dp)
                                .testTag("open_target_button")
                                .clickable { onOpenSheet(ActiveSheet.TargetPicker) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.label_target_picker),
                                    fontSize = 11.sp,
                                    color = MutedSilver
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

                        val canDecrement = uiState.currentCount > BigInteger.ZERO
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlassOverlay.copy(alpha = if (canDecrement) 0.72f else 0.34f),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            IconButton(
                                onClick = onDecrement,
                                enabled = canDecrement,
                                modifier = Modifier.testTag("decrement_count_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_decrement),
                                    tint = if (canDecrement) SoftMoonGold else MutedSilver.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    CircularTasbihCounter(
                        currentCount = uiState.currentCount,
                        targetCount = uiState.safeTarget,
                        progress = uiState.progress,
                        pulseTick = uiState.pulseTick,
                        isGoalReached = uiState.isGoalReached,
                        accessibilityLabel = heartCd,
                        externalAdditionEvent = uiState.externalAdditionEvent,
                        onTap = onIncrement
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (uiState.isAutoPlaying) EmeraldBright else GlassOverlay.copy(alpha = 0.78f),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isAutoPlaying) Color.White.copy(alpha = 0.65f) else GlassBorder
                            )
                        ) {
                            IconButton(
                                onClick = onToggleAutoPlay,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("auto_play_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = if (uiState.isAutoPlaying) NightVoid else SoftMoonGold,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NightVoid.copy(alpha = 0.80f),
                            border = BorderStroke(
                                1.2.dp,
                                if (uiState.isAutoPlaying) {
                                    EmeraldBright.copy(alpha = 0.85f)
                                } else {
                                    ChampagneGold.copy(alpha = 0.68f)
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speed_cycle_button")
                                .semantics {
                                    contentDescription = "سرعة التشغيل التلقائي الحالية $speedLabel"
                                }
                                .clickable(onClick = onCycleSpeed)
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 66.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = speedLabel,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = if (uiState.isAutoPlaying) EmeraldBright else SoftMoonGold,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("home_speed_value_label")
                                )
                            }
                        }
                    }
                }
            }
        }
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
                onToggleHeartbeat = onToggleHeartbeat,
                onToggleNightMode = onToggleNightMode,
                onChangeHeartScale = onChangeHeartScale,
                onResetHeartScale = onResetHeartScale,
                onSelectHeartPosition = onSelectHeartPosition,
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
