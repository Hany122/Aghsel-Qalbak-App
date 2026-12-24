package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.WirdGoalEntity
import com.example.data.local.WirdGoalStatus
import com.example.data.local.effectiveCurrentCountBig
import com.example.data.local.effectivePercent
import com.example.data.local.effectiveProgress
import com.example.data.local.effectiveRemainingBig
import com.example.data.local.effectiveStatus
import com.example.data.local.effectiveTargetBig
import com.example.domain.TasbihNumberUtils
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
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AwradPresetDhikrList = listOf(
    "أستغفر الله",
    "سبحان الله",
    "الحمد لله",
    "الله أكبر",
    "لا إله إلا الله",
    "اللهم صل وسلم على نبينا محمد"
)

private val AwradPresetTargets = listOf(100, 300, 500, 1000)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwradManagerSheet(
    goals: List<WirdGoalEntity>,
    activeGoalId: Long?,
    onOpenCreateGoal: () -> Unit,
    onSelectGoalDetails: (Long) -> Unit,
    onActivateGoal: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeGoal = remember(goals, activeGoalId) {
        goals.firstOrNull { it.id == activeGoalId } ?: goals.firstOrNull()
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("awrad_manager_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ChampagneGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bookmarks,
                            contentDescription = null,
                            tint = SoftMoonGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.awrad_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SoftMoonGold
                        )
                        Text(
                            text = stringResource(R.string.awrad_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_awrad_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MutedSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact summary banner showing total goals count & active goal indicator
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DeepIndigo.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.awrad_total_goals, goals.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlWhite,
                            modifier = Modifier.testTag("awrad_total_goals_label")
                        )
                        if (activeGoal != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${stringResource(R.string.awrad_active_goal_badge)}: ${activeGoal.dhikrText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("awrad_active_goal_indicator")
                            )
                        }
                    }

                    Button(
                        onClick = onOpenCreateGoal,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_create_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.awrad_add_goal),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (goals.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bookmarks,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.awrad_empty_state),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .testTag("awrad_goals_list")
                ) {
                    items(goals, key = { it.id }) { goal ->
                        AwradGoalCard(
                            goal = goal,
                            isActive = goal.id == activeGoalId,
                            onCardClick = { onSelectGoalDetails(goal.id) },
                            onActivateClick = { onActivateGoal(goal.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AwradGoalCard(
    goal: WirdGoalEntity,
    isActive: Boolean,
    onCardClick: () -> Unit,
    onActivateClick: () -> Unit
) {
    val currentBig = remember(goal.currentCountText) { goal.effectiveCurrentCountBig }
    val targetBig = remember(goal.targetCountText) { goal.effectiveTargetBig }
    val remainingBig = remember(goal.currentCountText, goal.targetCountText) { goal.effectiveRemainingBig }
    val progress = remember(goal.currentCountText, goal.targetCountText) { goal.effectiveProgress }
    val percent = remember(goal.currentCountText, goal.targetCountText) { goal.effectivePercent }
    val status = remember(goal.status, goal.currentCountText, goal.targetCountText) { goal.effectiveStatus }

    val formattedCurrent = remember(currentBig) { TasbihNumberUtils.formatWithGrouping(currentBig) }
    val formattedTarget = remember(targetBig) { TasbihNumberUtils.formatWithGrouping(targetBig) }
    val formattedRemaining = remember(remainingBig) { TasbihNumberUtils.formatWithGrouping(remainingBig) }

    val borderColor = when {
        isActive -> ChampagneGold
        status == WirdGoalStatus.COMPLETED -> EmeraldBright.copy(alpha = 0.55f)
        else -> SubtleBorder
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) ChampagneGold.copy(alpha = 0.09f) else ObsidianCard,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("awrad_goal_card_${goal.id}")
            .clickable { onCardClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = goal.dhikrText,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (isActive) SoftMoonGold else PearlWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ChampagneGold,
                                modifier = Modifier.testTag("awrad_active_chip_${goal.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.awrad_active_goal_badge),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NightVoid,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (goal.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = goal.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                GoalStatusChip(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.awrad_progress_summary, formattedCurrent, formattedTarget),
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = PearlWhite,
                    modifier = Modifier.testTag("awrad_goal_progress_${goal.id}")
                )
                Text(
                    text = "${stringResource(R.string.awrad_remaining_format, formattedRemaining)} • ${stringResource(R.string.awrad_percent_format, percent)}",
                    fontFamily = ReadexProFontFamily,
                    fontSize = 12.sp,
                    color = if (status == WirdGoalStatus.COMPLETED) EmeraldBright else MutedSilver
                )
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = when (status) {
                    WirdGoalStatus.COMPLETED -> EmeraldBright
                    WirdGoalStatus.PAUSED -> MutedSilver
                    WirdGoalStatus.ACTIVE -> if (isActive) ChampagneGold else EmeraldGlow
                },
                trackColor = DeepIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )

            if (!isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onActivateClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("awrad_quick_activate_${goal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = SoftMoonGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.awrad_action_set_active),
                            color = SoftMoonGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalStatusChip(status: WirdGoalStatus) {
    val (labelRes, bgColor, fgColor, icon) = when (status) {
        WirdGoalStatus.ACTIVE -> Quad(
            R.string.awrad_status_active,
            EmeraldDeep.copy(alpha = 0.85f),
            EmeraldBright,
            Icons.Rounded.PlayCircle
        )
        WirdGoalStatus.COMPLETED -> Quad(
            R.string.awrad_status_completed,
            ChampagneGold.copy(alpha = 0.18f),
            SoftMoonGold,
            Icons.Rounded.CheckCircle
        )
        WirdGoalStatus.PAUSED -> Quad(
            R.string.awrad_status_paused,
            DeepIndigo,
            MutedSilver,
            Icons.Rounded.PauseCircle
        )
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(labelRes),
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateGoalDialog(
    onCreateGoal: (dhikrText: String, rawTarget: String, description: String, activateImmediately: Boolean) -> Boolean,
    onDismiss: () -> Unit
) {
    var dhikrInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("100") }
    var descriptionInput by remember { mutableStateOf("") }
    var activateImmediately by remember { mutableStateOf(false) }
    var dhikrError by remember { mutableStateOf(false) }
    var targetError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("create_goal_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.awrad_create_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftMoonGold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_create_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MutedSilver
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.awrad_preset_dhikr_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedSilver
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AwradPresetDhikrList.forEachIndexed { index, preset ->
                        val selected = dhikrInput.trim() == preset
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ChampagneGold else ObsidianCard,
                            border = BorderStroke(1.dp, if (selected) SoftMoonGold else SubtleBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_goal_preset_$index")
                                .clickable {
                                    dhikrInput = preset
                                    dhikrError = false
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (preset == "اللهم صل وسلم على نبينا محمد") {
                                        "الصلاة على النبي ﷺ"
                                    } else {
                                        preset
                                    },
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (selected) NightVoid else PearlWhite
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = dhikrInput,
                    onValueChange = {
                        dhikrInput = it
                        dhikrError = false
                    },
                    label = { Text(stringResource(R.string.awrad_dhikr_name_label)) },
                    placeholder = { Text(stringResource(R.string.awrad_dhikr_name_hint)) },
                    isError = dhikrError,
                    supportingText = if (dhikrError) {
                        { Text(stringResource(R.string.awrad_error_empty_dhikr), color = SoftDanger) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = awradTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_goal_dhikr_input")
                )

                OutlinedTextField(
                    value = targetInput,
                    onValueChange = {
                        targetInput = it
                        targetError = false
                    },
                    label = { Text(stringResource(R.string.awrad_target_label)) },
                    placeholder = { Text(stringResource(R.string.awrad_target_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = targetError,
                    supportingText = if (targetError) {
                        { Text(stringResource(R.string.awrad_error_invalid_target), color = SoftDanger) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = awradTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_goal_target_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AwradPresetTargets.forEach { presetTarget ->
                        val selected = targetInput.trim() == presetTarget.toString()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldDeep else DeepIndigo,
                            border = BorderStroke(1.dp, if (selected) EmeraldBright else SubtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("create_goal_target_preset_$presetTarget")
                                .clickable {
                                    targetInput = presetTarget.toString()
                                    targetError = false
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(presetTarget.toLong())),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (selected) EmeraldBright else PearlWhite
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = descriptionInput,
                    onValueChange = { descriptionInput = it },
                    label = { Text(stringResource(R.string.awrad_description_label)) },
                    placeholder = { Text(stringResource(R.string.awrad_description_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = awradTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_goal_description_input")
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activateImmediately = !activateImmediately }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.awrad_activate_now),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PearlWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = activateImmediately,
                            onCheckedChange = { activateImmediately = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NightVoid,
                                checkedTrackColor = EmeraldBright,
                                uncheckedThumbColor = MutedSilver,
                                uncheckedTrackColor = DeepIndigo
                            ),
                            modifier = Modifier.testTag("create_goal_activate_toggle")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = MutedSilver
                        )
                    }
                    Button(
                        onClick = {
                            val cleanDhikr = dhikrInput.trim()
                            val parsedTarget = TasbihNumberUtils.parsePositiveBigInteger(targetInput)
                            dhikrError = cleanDhikr.isEmpty()
                            targetError = parsedTarget == null
                            if (!dhikrError && !targetError) {
                                val ok = onCreateGoal(
                                    cleanDhikr,
                                    targetInput,
                                    descriptionInput.trim(),
                                    activateImmediately
                                )
                                if (!ok) {
                                    targetError = true
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGlow,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_create_goal_button")
                    ) {
                        Text(
                            text = stringResource(R.string.awrad_action_create),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GoalDetailsDialog(
    goal: WirdGoalEntity,
    isActive: Boolean,
    canDelete: Boolean,
    onActivateGoal: (Long) -> Unit,
    onUpdateTarget: (Long, String) -> Boolean,
    onTogglePaused: (Long) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onBackToManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentBig = remember(goal.currentCountText) { goal.effectiveCurrentCountBig }
    val targetBig = remember(goal.targetCountText) { goal.effectiveTargetBig }
    val remainingBig = remember(goal.currentCountText, goal.targetCountText) { goal.effectiveRemainingBig }
    val progress = remember(goal.currentCountText, goal.targetCountText) { goal.effectiveProgress }
    val percent = remember(goal.currentCountText, goal.targetCountText) { goal.effectivePercent }
    val status = remember(goal.status, goal.currentCountText, goal.targetCountText) { goal.effectiveStatus }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    val createdDate = remember(goal.createdAtMillis) { dateFormatter.format(Date(goal.createdAtMillis)) }
    val updatedDate = remember(goal.updatedAtMillis) { dateFormatter.format(Date(goal.updatedAtMillis)) }

    var showEditTarget by remember { mutableStateOf(false) }
    var targetInput by remember(goal.targetCountText) { mutableStateOf(targetBig.toString()) }
    var targetError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, if (isActive) ChampagneGold else GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("goal_details_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.awrad_details_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftMoonGold
                    )
                    IconButton(
                        onClick = onBackToManager,
                        modifier = Modifier.testTag("close_goal_details_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MutedSilver
                        )
                    }
                }

                // Dhikr header card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = goal.dhikrText,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = SoftMoonGold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            GoalStatusChip(status = status)
                        }
                        if (goal.description.isNotBlank()) {
                            Text(
                                text = goal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = if (status == WirdGoalStatus.COMPLETED) EmeraldBright else ChampagneGold,
                            trackColor = DeepIndigo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                // Metrics grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalMetricBox(
                        label = stringResource(R.string.awrad_details_completed),
                        value = TasbihNumberUtils.formatWithGrouping(currentBig),
                        valueColor = EmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                    GoalMetricBox(
                        label = stringResource(R.string.awrad_details_target),
                        value = TasbihNumberUtils.formatWithGrouping(targetBig),
                        valueColor = SoftMoonGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalMetricBox(
                        label = stringResource(R.string.awrad_details_remaining),
                        value = TasbihNumberUtils.formatWithGrouping(remainingBig),
                        valueColor = PearlWhite,
                        modifier = Modifier.weight(1f)
                    )
                    GoalMetricBox(
                        label = stringResource(R.string.awrad_details_percent),
                        value = stringResource(R.string.awrad_percent_format, percent),
                        valueColor = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Timestamps
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepIndigo.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GoalInfoRow(
                            label = stringResource(R.string.awrad_details_created),
                            value = createdDate
                        )
                        HorizontalDivider(color = SubtleBorder)
                        GoalInfoRow(
                            label = stringResource(R.string.awrad_details_updated),
                            value = updatedDate
                        )
                    }
                }

                // Inline target editor
                if (showEditTarget) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = targetInput,
                                onValueChange = {
                                    targetInput = it
                                    targetError = false
                                },
                                label = { Text(stringResource(R.string.awrad_target_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = targetError,
                                supportingText = {
                                    Text(
                                        text = if (targetError) {
                                            stringResource(R.string.awrad_error_invalid_target)
                                        } else {
                                            stringResource(R.string.awrad_edit_target_note)
                                        },
                                        color = if (targetError) SoftDanger else MutedSilver
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = awradTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_goal_target_input")
                            )
                            Button(
                                onClick = {
                                    val saved = onUpdateTarget(goal.id, targetInput)
                                    if (saved) {
                                        showEditTarget = false
                                        targetError = false
                                    } else {
                                        targetError = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = NightVoid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_goal_target_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.awrad_action_save_target),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Primary Activate Action
                if (!isActive) {
                    Button(
                        onClick = { onActivateGoal(goal.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGlow,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("activate_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.awrad_action_set_active),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ChampagneGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ChampagneGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.awrad_active_goal_badge),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = SoftMoonGold
                            )
                        }
                    }
                }

                // Secondary actions row: Edit Target + Pause/Resume
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditTarget = !showEditTarget },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("edit_goal_target_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = SoftMoonGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.awrad_action_edit_target),
                            color = SoftMoonGold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { onTogglePaused(goal.id) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_pause_goal_button")
                    ) {
                        Icon(
                            imageVector = if (status == WirdGoalStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.PauseCircle,
                            contentDescription = null,
                            tint = PearlWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (status == WirdGoalStatus.PAUSED) R.string.awrad_action_resume
                                else R.string.awrad_action_pause
                            ),
                            color = PearlWhite,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }

                // Delete action (disabled safely when sole remaining goal)
                if (canDelete) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .testTag("delete_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = SoftDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.awrad_action_delete),
                            color = SoftDanger,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.awrad_cannot_delete_sole_goal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianSurface,
            titleContentColor = SoftMoonGold,
            textContentColor = PearlWhite,
            title = {
                Text(
                    text = stringResource(R.string.awrad_delete_confirm_title),
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.awrad_delete_confirm_message,
                        goal.dhikrText,
                        TasbihNumberUtils.formatWithGrouping(currentBig),
                        TasbihNumberUtils.formatWithGrouping(targetBig)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGoal(goal.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoftDanger,
                        contentColor = NightVoid
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_goal_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_delete),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = MutedSilver
                    )
                }
            }
        )
    }
}

@Composable
private fun GoalMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GoalInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSilver
        )
        Text(
            text = value,
            fontFamily = ReadexProFontFamily,
            fontSize = 12.sp,
            color = PearlWhite
        )
    }
}

@Composable
private fun awradTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ChampagneGold,
    unfocusedBorderColor = SubtleBorder,
    focusedTextColor = PearlWhite,
    unfocusedTextColor = PearlWhite,
    focusedLabelColor = SoftMoonGold,
    unfocusedLabelColor = MutedSilver,
    cursorColor = ChampagneGold,
    errorBorderColor = SoftDanger,
    errorLabelColor = SoftDanger
)
