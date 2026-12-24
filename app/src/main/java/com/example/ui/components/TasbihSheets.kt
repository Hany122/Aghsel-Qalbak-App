package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.effectiveTargetBig
import com.example.domain.GoodDeedsConfig
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import java.math.BigInteger
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NightVoid
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PureRuby
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrPickerSheet(
    selectedDhikr: String,
    dhikrItems: List<DhikrConfigEntity>,
    onSelectDhikrItem: (DhikrConfigEntity) -> Unit,
    onAddCustomDhikr: (String, String) -> Boolean,
    onEditDhikr: (DhikrConfigEntity) -> Unit,
    onRequestDeleteDhikr: (DhikrConfigEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("100") }
    var showError by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = PearlWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            SheetHeader(
                title = stringResource(R.string.label_dhikr_picker),
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Add new custom dhikr with its own unlimited target count.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = {
                        customInput = it
                        if (showError) showError = false
                    },
                    placeholder = { Text(stringResource(R.string.hint_custom_dhikr), color = MutedSilver) },
                    isError = showError,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { value ->
                            targetInput = TasbihNumberUtils.filterNumericInput(value)
                            if (showError) showError = false
                        },
                        placeholder = { Text(stringResource(R.string.label_dhikr_target), color = MutedSilver) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = outlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_dhikr_target_input")
                    )

                    Button(
                        onClick = {
                            if (onAddCustomDhikr(customInput, targetInput)) {
                                customInput = ""
                                targetInput = "100"
                                showError = false
                            } else {
                                showError = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("add_custom_dhikr_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.label_add_custom_dhikr))
                    }
                }
            }

            if (showError) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.error_empty_dhikr),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftDanger
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dhikrItems, key = { it.id }) { item ->
                    val isSelected = selectedDhikr == item.text
                    val lastDateLabel = item.lastUsedAtMillis?.let {
                        stringResource(R.string.label_dhikr_last_used, dateFormatter.format(Date(it)))
                    } ?: stringResource(R.string.label_dhikr_never_used)

                    DhikrItemCard(
                        item = item,
                        isSelected = isSelected,
                        lastDateLabel = lastDateLabel,
                        onSelect = { onSelectDhikrItem(item) },
                        onEdit = { onEditDhikr(item) },
                        onDelete = if (item.isCustom) ({ onRequestDeleteDhikr(item) }) else null
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrItemCard(
    item: DhikrConfigEntity,
    isSelected: Boolean,
    lastDateLabel: String,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) EmeraldDeep.copy(alpha = 0.72f) else ObsidianCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) EmeraldBright.copy(alpha = 0.65f) else SubtleBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_item_${item.id}")
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.text,
                        fontFamily = AmiriFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) SoftMoonGold else PearlWhite,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val formattedTarget = remember(item.targetCount, item.targetCountText) {
                        TasbihNumberUtils.formatWithGrouping(item.effectiveTargetBig)
                    }
                    val formattedTotal = remember(item.totalCount) {
                        TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(item.totalCount))
                    }
                    Text(
                        text = "${stringResource(R.string.label_target_picker)}: $formattedTarget",
                        fontFamily = ReadexProFontFamily,
                        fontSize = 11.sp,
                        color = ChampagneGold
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = MutedSilver
                    )
                    Text(
                        text = stringResource(R.string.label_dhikr_total, formattedTotal),
                        fontFamily = ReadexProFontFamily,
                        fontSize = 11.sp,
                        color = MutedSilver
                    )
                }
                Text(
                    text = lastDateLabel,
                    fontSize = 11.sp,
                    color = MutedSilver.copy(alpha = 0.8f)
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.cd_edit_dhikr),
                    tint = SoftMoonGold,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_dhikr),
                        tint = SoftDanger.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditDhikrDialog(
    item: DhikrConfigEntity,
    onSave: (String, String) -> Boolean,
    onDismiss: () -> Unit
) {
    var text by remember(item.id) { mutableStateOf(item.text) }
    var target by remember(item.id) { mutableStateOf(item.effectiveTargetBig.toString()) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = SoftMoonGold,
        textContentColor = PearlWhite,
        title = {
            Text(
                text = stringResource(R.string.action_edit_dhikr),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        if (showError) showError = false
                    },
                    label = { Text(stringResource(R.string.label_dhikr_name)) },
                    singleLine = true,
                    colors = outlinedTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_dhikr_name_input")
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { value ->
                        target = TasbihNumberUtils.filterNumericInput(value)
                        if (showError) showError = false
                    },
                    label = { Text(stringResource(R.string.label_dhikr_target)) },
                    supportingText = {
                        val preview = TasbihNumberUtils.parsePositiveBigInteger(target)
                        if (preview != null && preview >= BigInteger.valueOf(1000L)) {
                            Text(
                                text = "= ${TasbihNumberUtils.formatWithGrouping(preview)}",
                                color = ChampagneGold,
                                fontFamily = ReadexProFontFamily
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = outlinedTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_dhikr_target_input")
                )
                if (showError) {
                    Text(
                        text = stringResource(R.string.error_invalid_target),
                        color = SoftDanger,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = onSave(text, target)
                    if (!saved) showError = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = NightVoid
                ),
                modifier = Modifier.testTag("save_edit_dhikr_button")
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = PearlWhite)
            }
        }
    )
}

@Composable
fun DeleteDhikrConfirmDialog(
    item: DhikrConfigEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = SoftMoonGold,
        textContentColor = MutedSilver,
        title = {
            Text(
                text = stringResource(R.string.delete_dhikr_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_dhikr_message, item.text),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftDanger,
                    contentColor = NightVoid
                ),
                modifier = Modifier.testTag("confirm_delete_dhikr_button")
            ) {
                Text(stringResource(R.string.action_confirm_delete), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = PearlWhite)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TargetPickerSheet(
    currentTarget: BigInteger,
    onSelectTarget: (Int) -> Unit,
    onApplyCustomTarget: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val parsedPreview = remember(customInput) { TasbihNumberUtils.parsePositiveBigInteger(customInput) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = PearlWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            SheetHeader(
                title = stringResource(R.string.label_target_picker),
                onDismiss = onDismiss
            )

            Text(
                text = "${stringResource(R.string.label_target_picker)}: ${TasbihNumberUtils.formatWithGrouping(currentTarget)}",
                fontFamily = ReadexProFontFamily,
                fontSize = 13.sp,
                color = ChampagneGold
            )

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TasbihPresets.targetOptions.forEach { preset ->
                    val presetBig = BigInteger.valueOf(preset.toLong())
                    val selected = currentTarget == presetBig
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ChampagneGold else ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (selected) SoftMoonGold else SubtleBorder
                        ),
                        modifier = Modifier
                            .testTag("target_preset_$preset")
                            .clickable { onSelectTarget(preset) }
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = TasbihNumberUtils.formatWithGrouping(presetBig),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (selected) NightVoid else PearlWhite
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.label_custom_target),
                style = MaterialTheme.typography.titleMedium,
                color = SoftMoonGold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { value ->
                        customInput = TasbihNumberUtils.filterNumericInput(value)
                        if (showError) showError = false
                    },
                    placeholder = { Text(stringResource(R.string.hint_custom_target), color = MutedSilver) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showError,
                    supportingText = {
                        when {
                            showError -> Text(stringResource(R.string.error_invalid_target), color = SoftDanger)
                            parsedPreview != null && parsedPreview >= BigInteger.valueOf(1000L) -> Text(
                                text = "= ${TasbihNumberUtils.formatWithGrouping(parsedPreview)}",
                                color = ChampagneGold,
                                fontFamily = ReadexProFontFamily
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = outlinedTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_target_input")
                )

                Button(
                    onClick = {
                        val valid = onApplyCustomTarget(customInput)
                        if (!valid) showError = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGlow,
                        contentColor = NightVoid
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("apply_custom_target_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_apply),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    playbackSpeed: PlaybackSpeed,
    playbackSpeedMultiplier: Float = playbackSpeed.multiplier.toFloat(),
    isVibrationEnabled: Boolean,
    isSoundEnabled: Boolean,
    tasbihSoundOption: TasbihSoundOption = TasbihSoundOption.WATER_DROP_DEFAULT,
    isHeartbeatEnabled: Boolean,
    isNightModeEnabled: Boolean,
    heartScale: Float,
    heartPosition: HeartPosition,
    sinsCalculationMode: SinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
    definedSinsInitialBalance: BigInteger = BigInteger.ZERO,
    sinsCount: BigInteger = BigInteger.ZERO,
    openSinsCounter: BigInteger = BigInteger.ZERO,
    scrollToSinsTrigger: Long = 0L,
    continueAfterTarget: Boolean,
    isDhikrVoiceEnabled: Boolean,
    isIstighfarChantEnabled: Boolean,
    isVoicePromptEnabled: Boolean,
    audioVolume: Float,
    customAudioName: String?,
    ttsAvailable: Boolean,
    onSelectSpeed: (PlaybackSpeed) -> Unit,
    onSelectSpeedMultiplier: (Float) -> Unit = { multiplier ->
        onSelectSpeed(PlaybackSpeed.fromMultiplier(multiplier))
    },
    onToggleVibration: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTasbihSoundOption: (TasbihSoundOption) -> Unit = {},
    onPreviewTasbihSoundOption: (TasbihSoundOption) -> Unit = {},
    onRestoreDefaultSound: () -> Unit = {},
    onToggleHeartbeat: () -> Unit,
    onToggleNightMode: () -> Unit,
    onChangeHeartScale: (Float) -> Unit,
    onResetHeartScale: () -> Unit,
    onSelectHeartPosition: (HeartPosition) -> Unit,
    onSetSinsCalculationMode: (SinsCalculationMode) -> Unit = {},
    onSetSymbolicSinsBalance: (String) -> Boolean = { false },
    onOpenMeaningsLibrary: () -> Unit = {},
    onToggleContinueAfterTarget: () -> Unit,
    onToggleDhikrVoice: () -> Unit,
    onToggleIstighfarChant: () -> Unit,
    onToggleVoicePrompt: () -> Unit,
    onChangeVolume: (Float) -> Unit,
    onPickCustomAudio: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onPreviewAudio: () -> Unit,
    onRequestReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    var sinsCardOffsetY by remember { mutableIntStateOf(0) }

    LaunchedEffect(scrollToSinsTrigger, sinsCardOffsetY) {
        if (scrollToSinsTrigger > 0L && sinsCardOffsetY > 0) {
            scrollState.animateScrollTo(sinsCardOffsetY)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = PearlWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SheetHeader(
                title = stringResource(R.string.label_settings),
                onDismiss = onDismiss
            )

            // Auto-play speed slider section (0.5X .. 3.0X in 0.1X increments + quick presets).
            val normalizedSpeed = remember(playbackSpeedMultiplier) {
                PlaybackSpeedConfig.normalize(playbackSpeedMultiplier)
            }
            val currentSpeedLabel = remember(normalizedSpeed) {
                PlaybackSpeedConfig.formatLabel(normalizedSpeed)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speed_settings_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.label_auto_play_speed),
                                style = MaterialTheme.typography.titleMedium,
                                color = PearlWhite
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldDeep,
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = currentSpeedLabel,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = EmeraldBright,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("speed_value_label")
                            )
                        }
                    }

                    Slider(
                        value = normalizedSpeed,
                        onValueChange = { rawValue ->
                            onSelectSpeedMultiplier(PlaybackSpeedConfig.normalize(rawValue))
                        },
                        valueRange = PlaybackSpeedConfig.MIN_MULTIPLIER..PlaybackSpeedConfig.MAX_MULTIPLIER,
                        steps = PlaybackSpeedConfig.SLIDER_STEPS,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = EmeraldBright,
                            inactiveTrackColor = DeepIndigo,
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        ),
                        modifier = Modifier.testTag("playback_speed_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = PlaybackSpeedConfig.formatLabel(PlaybackSpeedConfig.MIN_MULTIPLIER),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = SoftMoonGold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = DeepIndigo,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectSpeedMultiplier(PlaybackSpeedConfig.stepDown(normalizedSpeed))
                                    },
                                    enabled = normalizedSpeed > PlaybackSpeedConfig.MIN_MULTIPLIER,
                                    modifier = Modifier.testTag("decrease_speed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_decrease_speed),
                                        tint = if (normalizedSpeed > PlaybackSpeedConfig.MIN_MULTIPLIER) {
                                            SoftMoonGold
                                        } else {
                                            MutedSilver.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    onSelectSpeedMultiplier(PlaybackSpeedConfig.DEFAULT_MULTIPLIER)
                                },
                                border = BorderStroke(1.dp, SubtleBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_speed_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_reset_speed),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SoftMoonGold,
                                    fontSize = 12.sp
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = DeepIndigo,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectSpeedMultiplier(PlaybackSpeedConfig.stepUp(normalizedSpeed))
                                    },
                                    enabled = normalizedSpeed < PlaybackSpeedConfig.MAX_MULTIPLIER,
                                    modifier = Modifier.testTag("increase_speed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_increase_speed),
                                        tint = if (normalizedSpeed < PlaybackSpeedConfig.MAX_MULTIPLIER) {
                                            SoftMoonGold
                                        } else {
                                            MutedSilver.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = PlaybackSpeedConfig.formatLabel(PlaybackSpeedConfig.MAX_MULTIPLIER),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = SoftMoonGold
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlaybackSpeedConfig.QUICK_PRESETS.forEach { preset ->
                            val label = PlaybackSpeedConfig.formatLabel(preset)
                            val selected = kotlin.math.abs(normalizedSpeed - preset) < 0.01f
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ChampagneGold else DeepIndigo,
                                border = BorderStroke(1.dp, if (selected) SoftMoonGold else SubtleBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("speed_option_$label")
                                    .clickable { onSelectSpeedMultiplier(preset) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (selected) NightVoid else PearlWhite
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = PlaybackSpeedConfig.formatIntervalArabic(normalizedSpeed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        modifier = Modifier.testTag("speed_interval_desc")
                    )
                }
            }

            SettingsToggleRow(
                icon = Icons.Rounded.Vibration,
                title = stringResource(R.string.label_vibration),
                checked = isVibrationEnabled,
                testTag = "toggle_vibration",
                onToggle = onToggleVibration
            )

            HorizontalDivider(color = SubtleBorder)
            Text(
                text = stringResource(R.string.label_sound_effects_section),
                style = MaterialTheme.typography.titleLarge,
                color = SoftMoonGold,
                modifier = Modifier.testTag("sound_effects_section_title")
            )

            SettingsToggleRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.label_sound),
                checked = isSoundEnabled,
                testTag = "toggle_sound",
                onToggle = onToggleSound
            )

            // Tasbih sound options picker (includes classic soft click + 3 user-uploaded water/ember effects).
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tasbih_sound_options_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_tasbih_sound_options),
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftMoonGold
                    )
                    val soundEntries = listOf(
                        TasbihSoundOption.WATER_DROP_DEFAULT to R.string.sound_option_water_drop_default,
                        TasbihSoundOption.WATER_DRIP_SINGLE to R.string.sound_option_water_drip_single,
                        TasbihSoundOption.WATER_DRIPS_SOFT to R.string.sound_option_water_drips_soft,
                        TasbihSoundOption.MATCH_SIZZLE to R.string.sound_option_match_sizzle,
                        TasbihSoundOption.EMBER_EXTINGUISH to R.string.sound_option_ember_extinguish,
                        TasbihSoundOption.STEAM_EXTINGUISH to R.string.sound_option_steam_extinguish,
                        TasbihSoundOption.SOFT_CLICK to R.string.sound_option_soft_click
                    )
                    soundEntries.forEach { (option, labelRes) ->
                        val selected = tasbihSoundOption == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ChampagneGold.copy(alpha = 0.16f) else DeepIndigo.copy(alpha = 0.72f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ChampagneGold else SubtleBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sound_option_${option.id}")
                                .clickable {
                                    onSelectTasbihSoundOption(option)
                                    onPreviewTasbihSoundOption(option)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.VolumeUp,
                                        contentDescription = null,
                                        tint = if (selected) ChampagneGold else MutedSilver,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) SoftMoonGold else PearlWhite
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewTasbihSoundOption(option) },
                                    modifier = Modifier.testTag("preview_sound_${option.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_preview_sound),
                                        tint = if (selected) EmeraldBright else ChampagneGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onRestoreDefaultSound,
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("restore_default_sound_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = SoftMoonGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_restore_default_sound),
                            color = SoftMoonGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            SettingsToggleRow(
                icon = Icons.Outlined.FavoriteBorder,
                title = stringResource(R.string.label_heartbeat_toggle),
                checked = isHeartbeatEnabled,
                testTag = "toggle_heartbeat",
                onToggle = onToggleHeartbeat
            )

            SettingsToggleRow(
                icon = Icons.Outlined.DarkMode,
                title = stringResource(R.string.label_night_mode),
                checked = isNightModeEnabled,
                testTag = "toggle_night_mode",
                onToggle = onToggleNightMode
            )

            SettingsToggleRow(
                icon = Icons.Rounded.PlayArrow,
                title = stringResource(R.string.label_continue_after_target),
                checked = continueAfterTarget,
                testTag = "toggle_continue_after_target",
                onToggle = onToggleContinueAfterTarget
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = SubtleBorder)
            Spacer(modifier = Modifier.height(2.dp))

            // Custom Heart Size & Position section.
            Text(
                text = stringResource(R.string.label_heart_appearance_section),
                style = MaterialTheme.typography.titleLarge,
                color = SoftMoonGold
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AspectRatio,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.label_heart_size),
                                style = MaterialTheme.typography.titleMedium,
                                color = PearlWhite
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldDeep
                        ) {
                            Text(
                                text = "${(heartScale * 100f).toInt()}%",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = EmeraldBright,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("heart_scale_value_label")
                            )
                        }
                    }

                    Slider(
                        value = heartScale.coerceIn(
                            HeartAppearanceDefaults.MIN_SCALE,
                            HeartAppearanceDefaults.MAX_SCALE
                        ),
                        onValueChange = onChangeHeartScale,
                        valueRange = HeartAppearanceDefaults.MIN_SCALE..HeartAppearanceDefaults.MAX_SCALE,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = EmeraldBright,
                            inactiveTrackColor = DeepIndigo
                        ),
                        modifier = Modifier.testTag("heart_scale_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "70%",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 11.sp,
                            color = MutedSilver
                        )
                        OutlinedButton(
                            onClick = onResetHeartScale,
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_heart_scale_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_reset_heart_size),
                                color = SoftMoonGold,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "180%",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 11.sp,
                            color = MutedSilver
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.label_heart_position),
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val posItems = listOf(
                            Triple(HeartPosition.TOP, R.string.heart_pos_top, "heart_pos_top"),
                            Triple(HeartPosition.CENTER, R.string.heart_pos_center, "heart_pos_center"),
                            Triple(HeartPosition.BOTTOM, R.string.heart_pos_bottom, "heart_pos_bottom")
                        )
                        posItems.forEach { (position, labelRes, tag) ->
                            val selected = heartPosition == position
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ChampagneGold else DeepIndigo,
                                border = BorderStroke(1.dp, if (selected) SoftMoonGold else SubtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tag)
                                    .clickable { onSelectHeartPosition(position) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) NightVoid else PearlWhite,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = SubtleBorder)
            Spacer(modifier = Modifier.height(2.dp))

            // Real Audio & TTS System section (no fake recordings).
            Text(
                text = stringResource(R.string.label_audio_section),
                style = MaterialTheme.typography.titleLarge,
                color = SoftMoonGold
            )

            Text(
                text = if (ttsAvailable) {
                    stringResource(R.string.label_tts_ready)
                } else {
                    stringResource(R.string.label_tts_unavailable)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (ttsAvailable) EmeraldBright else MutedSilver
            )

            SettingsToggleRow(
                icon = Icons.Outlined.RecordVoiceOver,
                title = stringResource(R.string.label_dhikr_voice_tts),
                checked = isDhikrVoiceEnabled,
                testTag = "toggle_dhikr_voice",
                onToggle = onToggleDhikrVoice
            )

            SettingsToggleRow(
                icon = Icons.Outlined.VolumeUp,
                title = stringResource(R.string.label_istighfar_chant),
                subtitle = stringResource(R.string.label_istighfar_chant_hint),
                checked = isIstighfarChantEnabled,
                testTag = "toggle_istighfar_chant",
                onToggle = onToggleIstighfarChant
            )

            SettingsToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.label_voice_prompt),
                checked = isVoicePromptEnabled,
                testTag = "toggle_voice_prompt",
                onToggle = onToggleVoicePrompt
            )

            // Volume slider.
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.label_audio_volume, (audioVolume * 100f).toInt()),
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlWhite
                    )
                    Slider(
                        value = audioVolume,
                        onValueChange = onChangeVolume,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = EmeraldBright,
                            inactiveTrackColor = DeepIndigo
                        ),
                        modifier = Modifier.testTag("audio_volume_slider")
                    )
                }
            }

            // Real optional user-imported audio file card.
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.label_custom_audio_file),
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlWhite
                        )
                    }
                    Text(
                        text = customAudioName ?: stringResource(R.string.label_no_audio_attached),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (customAudioName != null) EmeraldBright else MutedSilver
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickCustomAudio,
                            border = BorderStroke(1.dp, GlassBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pick_audio_file_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_pick_audio_file),
                                color = SoftMoonGold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }

                        if (customAudioName != null) {
                            TextButton(
                                onClick = onClearCustomAudio,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.action_remove_audio_file), color = SoftDanger)
                            }
                        } else if (ttsAvailable || isIstighfarChantEnabled) {
                            OutlinedButton(
                                onClick = onPreviewAudio,
                                border = BorderStroke(1.dp, SubtleBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preview_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.label_istighfar_chant),
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Symbolic sins calculation mode & settings section (motivational indicator only).
            var sinsInput by remember(definedSinsInitialBalance, sinsCount) {
                val initial = if (definedSinsInitialBalance > BigInteger.ZERO) {
                    definedSinsInitialBalance
                } else {
                    sinsCount
                }
                mutableStateOf(initial.toString())
            }
            var sinsError by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, PureRuby.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        sinsCardOffsetY = coords.positionInParent().y.toInt()
                    }
                    .testTag("sins_settings_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_sins_settings_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlWhite
                    )
                    Text(
                        text = stringResource(R.string.label_sins_settings_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )

                    Text(
                        text = stringResource(R.string.sins_mode_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftMoonGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isDefinedSelected = sinsCalculationMode == SinsCalculationMode.DEFINED_BALANCE
                        val isOpenSelected = sinsCalculationMode == SinsCalculationMode.OPEN_DECREMENT

                        OutlinedButton(
                            onClick = { onSetSinsCalculationMode(SinsCalculationMode.OPEN_DECREMENT) },
                            border = BorderStroke(
                                1.2.dp,
                                if (isOpenSelected) PureRuby else SubtleBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isOpenSelected) PureRuby.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (isOpenSelected) SoftDanger else MutedSilver
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sins_mode_open_decrement_button")
                        ) {
                            Text(
                                text = stringResource(R.string.sins_mode_open_decrement_default),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        OutlinedButton(
                            onClick = { onSetSinsCalculationMode(SinsCalculationMode.DEFINED_BALANCE) },
                            border = BorderStroke(
                                1.2.dp,
                                if (isDefinedSelected) PureRuby else SubtleBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDefinedSelected) PureRuby.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (isDefinedSelected) SoftDanger else MutedSilver
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sins_mode_defined_balance_button")
                        ) {
                            Text(
                                text = stringResource(R.string.sins_mode_defined_balance),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    if (sinsCalculationMode == SinsCalculationMode.DEFINED_BALANCE) {
                        Text(
                            text = stringResource(R.string.sins_mode_defined_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSilver
                        )
                        Text(
                            text = stringResource(R.string.label_sins_initial_balance),
                            style = MaterialTheme.typography.labelLarge,
                            color = PearlWhite
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GoodDeedsConfig.SYMBOLIC_SINS_PRESETS.forEach { preset ->
                                val isSelected = sinsCount == BigInteger.valueOf(preset.toLong())
                                OutlinedButton(
                                    onClick = {
                                        sinsInput = preset.toString()
                                        sinsError = false
                                        onSetSymbolicSinsBalance(preset.toString())
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) PureRuby else SubtleBorder
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sins_preset_$preset")
                                ) {
                                    Text(
                                        text = TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(preset.toLong())),
                                        color = if (isSelected) SoftDanger else MutedSilver,
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = sinsInput,
                                onValueChange = { raw ->
                                    sinsInput = TasbihNumberUtils.filterNumericInput(raw)
                                    if (sinsError) sinsError = false
                                },
                                label = { Text(stringResource(R.string.label_sins_input_hint)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = sinsError,
                                colors = outlinedTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sins_balance_input")
                            )
                            Button(
                                onClick = {
                                    val applied = onSetSymbolicSinsBalance(sinsInput)
                                    sinsError = !applied
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = NightVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_sins_balance_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_apply_sins_balance),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (sinsError) {
                            Text(
                                text = stringResource(R.string.error_invalid_sins_balance),
                                color = SoftDanger,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NightVoid.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_sins_mode_info_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.sins_mode_open_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_current_open_value),
                                        fontFamily = ReadexProFontFamily,
                                        fontSize = 12.5.sp,
                                        color = PearlWhite.copy(alpha = 0.90f)
                                    )
                                    Text(
                                        text = TasbihNumberUtils.formatWithGrouping(openSinsCounter),
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = SoftDanger,
                                        modifier = Modifier.testTag("settings_open_sins_value")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenMeaningsLibrary)
                    .testTag("settings_meanings_library_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.meanings_library_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlWhite
                        )
                        Text(
                            text = stringResource(R.string.meanings_settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSilver
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onRequestReset,
                border = BorderStroke(1.dp, SoftDanger.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("settings_reset_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = SoftDanger)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_reset),
                    color = SoftDanger,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    subtitle: String? = null,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PearlWhite
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NightVoid,
                    checkedTrackColor = EmeraldBright,
                    uncheckedThumbColor = MutedSilver,
                    uncheckedTrackColor = DeepIndigo
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
fun CompletionCelebrationDialog(
    dhikrText: String,
    count: BigInteger,
    onStartNewWird: () -> Unit,
    onContinueDhikr: () -> Unit,
    onShareAchievement: () -> Unit,
    onDismiss: () -> Unit
) {
    val glowPulse by rememberInfiniteTransition(label = "completion_glow").animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val entryAlpha = remember { Animatable(0f) }
    val entryScale = remember { Animatable(0.95f) }
    LaunchedEffect(Unit) {
        entryAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(Unit) {
        entryScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = entryAlpha.value
                    scaleX = entryScale.value
                    scaleY = entryScale.value
                }
                .testTag("completion_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ChampagneGold.copy(alpha = 0.55f * glowPulse),
                                    EmeraldGlow.copy(alpha = 0.25f * glowPulse),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_heart_pure),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(82.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.completion_title),
                    fontFamily = AmiriFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftMoonGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.completion_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepIndigo,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dhikrText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = PearlWhite
                        )
                        Text(
                            text = TasbihNumberUtils.formatWithGrouping(count),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = EmeraldBright,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onStartNewWird,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = NightVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("start_new_wird_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_new_wird),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onShareAchievement,
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_achievement_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = SoftMoonGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_share_achievement),
                            color = SoftMoonGold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    TextButton(
                        onClick = onContinueDhikr,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("continue_dhikr_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue_dhikr),
                            color = EmeraldBright,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = SoftMoonGold,
        textContentColor = MutedSilver,
        title = {
            Text(
                text = stringResource(R.string.reset_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.reset_dialog_message),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftDanger,
                    contentColor = NightVoid
                ),
                modifier = Modifier.testTag("confirm_reset_button")
            ) {
                Text(stringResource(R.string.action_confirm_reset), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = PearlWhite)
            }
        }
    )
}

@Composable
private fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ChampagneGold,
    unfocusedBorderColor = SubtleBorder,
    focusedTextColor = PearlWhite,
    unfocusedTextColor = PearlWhite,
    focusedLabelColor = SoftMoonGold,
    unfocusedLabelColor = MutedSilver,
    cursorColor = ChampagneGold
)

@Composable
internal fun SheetHeader(
    title: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = SoftMoonGold,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close),
                tint = MutedSilver
            )
        }
    }
}
