package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.example.R
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.effectiveAddedCountBig
import com.example.domain.TasbihNumberUtils
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface ExternalInputValidation {
    data class Valid(val value: BigInteger) : ExternalInputValidation
    data object Empty : ExternalInputValidation
    data object Zero : ExternalInputValidation
    data object Negative : ExternalInputValidation
    data object Invalid : ExternalInputValidation
}

object ExternalDhikrFormatter {
    fun validateInput(raw: String): ExternalInputValidation {
        val normalized = TasbihNumberUtils.normalizeDigits(raw).trim()
        if (normalized.isEmpty()) return ExternalInputValidation.Empty
        if (normalized.startsWith("-") || normalized.startsWith("\u2212")) {
            return ExternalInputValidation.Negative
        }
        val parsed = TasbihNumberUtils.parseNonNegativeBigInteger(normalized)
            ?: return ExternalInputValidation.Invalid
        return if (parsed == BigInteger.ZERO) {
            ExternalInputValidation.Zero
        } else {
            ExternalInputValidation.Valid(parsed)
        }
    }

    fun formatArabicDate(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))
        val raw = formatter.format(Date(timestampMillis))
        return TasbihNumberUtils.normalizeDigits(raw)
    }

    fun formatArabicTime(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val isAm = hour24 < 12
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (isAm) "صباحًا" else "مساءً"
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, period)
    }
}

@Composable
fun ExternalDhikrAddDialog(
    selectedDhikr: String,
    currentCount: BigInteger,
    targetCount: BigInteger,
    isSaving: Boolean,
    externalSaveError: String?,
    onConfirmAdd: (rawInput: String, operationId: String) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    var rawInput by remember { mutableStateOf("") }
    var localErrorRes by remember { mutableStateOf<Int?>(null) }
    var pendingConfirmationAmount by remember { mutableStateOf<BigInteger?>(null) }
    var pendingOperationId by remember { mutableStateOf("") }
    var confirmSubmitted by remember { mutableStateOf(false) }

    val liveValidation = remember(rawInput) { ExternalDhikrFormatter.validateInput(rawInput) }
    val validPreviewAmount = (liveValidation as? ExternalInputValidation.Valid)?.value

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, GlassBorder),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .testTag("external_dhikr_dialog")
        ) {
            val confirmAmount = pendingConfirmationAmount
            if (confirmAmount == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.external_dialog_title),
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = SoftMoonGold,
                                    modifier = Modifier.testTag("external_dialog_title")
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                enabled = !isSaving,
                                modifier = Modifier.testTag("external_dialog_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    tint = MutedSilver
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.external_dialog_description),
                            fontFamily = ReadexProFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = MutedSilver,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedDhikr,
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = PearlWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${TasbihNumberUtils.formatWithGrouping(currentCount)} / ${
                                        TasbihNumberUtils.formatWithGrouping(targetCount)
                                    }",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = SoftMoonGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val errorMessage = when {
                            externalSaveError != null -> externalSaveError
                            localErrorRes != null -> stringResource(localErrorRes!!)
                            else -> null
                        }

                        OutlinedTextField(
                            value = rawInput,
                            onValueChange = { updated ->
                                rawInput = updated
                                localErrorRes = null
                                if (externalSaveError != null) onClearError()
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.external_input_placeholder),
                                    fontFamily = ReadexProFontFamily,
                                    fontSize = 13.sp,
                                    color = MutedSilver.copy(alpha = 0.72f)
                                )
                            },
                            singleLine = true,
                            isError = errorMessage != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = SubtleBorder,
                                errorBorderColor = SoftDanger,
                                focusedTextColor = PearlWhite,
                                unfocusedTextColor = PearlWhite,
                                cursorColor = SoftMoonGold,
                                focusedContainerColor = ObsidianCard,
                                unfocusedContainerColor = ObsidianCard
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("external_dhikr_input")
                        )

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage,
                                fontFamily = ReadexProFontFamily,
                                fontSize = 12.sp,
                                color = SoftDanger,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("external_dhikr_error")
                            )
                        } else if (validPreviewAmount != null) {
                            val projectedTotal = currentCount.add(validPreviewAmount)
                            Spacer(modifier = Modifier.height(10.dp))
                            ExternalCalculationPreviewCard(
                                currentCount = currentCount,
                                projectedTotal = projectedTotal,
                                targetCount = targetCount,
                                addedAmount = validPreviewAmount
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("external_dialog_cancel")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_cancel),
                                    fontFamily = ReadexProFontFamily,
                                    color = MutedSilver,
                                    fontSize = 14.sp
                                )
                            }

                            Button(
                                onClick = {
                                    when (val result = ExternalDhikrFormatter.validateInput(rawInput)) {
                                        is ExternalInputValidation.Valid -> {
                                            localErrorRes = null
                                            confirmSubmitted = false
                                            pendingOperationId = UUID.randomUUID().toString()
                                            pendingConfirmationAmount = result.value
                                        }
                                        ExternalInputValidation.Empty -> localErrorRes = R.string.external_error_empty
                                        ExternalInputValidation.Zero -> localErrorRes = R.string.external_error_zero
                                        ExternalInputValidation.Negative -> localErrorRes = R.string.external_error_negative
                                        ExternalInputValidation.Invalid -> localErrorRes = R.string.external_error_invalid
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = NightVoid
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("external_dialog_submit")
                            ) {
                                Text(
                                    text = stringResource(R.string.external_action_submit),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    val projectedTotal = currentCount.add(confirmAmount)
                    val formattedAdded = TasbihNumberUtils.formatWithGrouping(confirmAmount)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldDeep.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.external_confirm_heading),
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = SoftMoonGold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "+$formattedAdded",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = EmeraldBright,
                            modifier = Modifier.testTag("external_confirm_amount")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.external_confirm_summary, formattedAdded),
                            fontFamily = ReadexProFontFamily,
                            fontSize = 12.sp,
                            color = MutedSilver,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        ExternalCalculationPreviewCard(
                            currentCount = currentCount,
                            projectedTotal = projectedTotal,
                            targetCount = targetCount,
                            addedAmount = confirmAmount
                        )

                        if (externalSaveError != null) {
                            Text(
                                text = externalSaveError,
                                fontFamily = ReadexProFontFamily,
                                fontSize = 12.sp,
                                color = SoftDanger,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .testTag("external_dhikr_error")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSaving) {
                                        pendingConfirmationAmount = null
                                        confirmSubmitted = false
                                        onClearError()
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("external_confirm_back")
                            ) {
                                Text(
                                    text = stringResource(R.string.external_action_edit),
                                    fontFamily = ReadexProFontFamily,
                                    color = MutedSilver,
                                    fontSize = 14.sp
                                )
                            }

                            Button(
                                onClick = {
                                    if (!isSaving && !confirmSubmitted) {
                                        confirmSubmitted = true
                                        onConfirmAdd(confirmAmount.toString(), pendingOperationId)
                                    }
                                },
                                enabled = !isSaving && !confirmSubmitted,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = NightVoid
                                ),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .heightIn(min = 48.dp)
                                    .testTag("external_confirm_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        color = NightVoid,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.external_action_confirm),
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = onDismiss,
                            enabled = !isSaving,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .heightIn(min = 48.dp)
                                .testTag("external_confirm_cancel")
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                fontFamily = ReadexProFontFamily,
                                fontSize = 12.sp,
                                color = MutedSilver
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun ExternalCalculationPreviewCard(
    currentCount: BigInteger,
    projectedTotal: BigInteger,
    targetCount: BigInteger,
    addedAmount: BigInteger
) {
    val safeTarget = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE
    val currentStr = TasbihNumberUtils.formatWithGrouping(currentCount)
    val projectedStr = TasbihNumberUtils.formatWithGrouping(projectedTotal)
    val targetStr = TasbihNumberUtils.formatWithGrouping(safeTarget)
    val addedStr = TasbihNumberUtils.formatWithGrouping(addedAmount)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("external_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "+$addedStr  •  ${stringResource(R.string.external_preview_before_after, currentStr, projectedStr)}",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = PearlWhite
            )
            Text(
                text = stringResource(R.string.external_preview_target_kept, targetStr),
                fontFamily = ReadexProFontFamily,
                fontSize = 11.sp,
                color = SoftMoonGold
            )
            val statusText = when {
                projectedTotal < safeTarget -> {
                    val remaining = safeTarget.subtract(projectedTotal)
                    stringResource(
                        R.string.external_preview_remaining,
                        TasbihNumberUtils.formatWithGrouping(remaining)
                    )
                }
                projectedTotal == safeTarget -> stringResource(R.string.external_preview_goal_exact)
                else -> {
                    val overflow = projectedTotal.subtract(safeTarget)
                    stringResource(
                        R.string.external_preview_goal_reached,
                        TasbihNumberUtils.formatWithGrouping(overflow)
                    )
                }
            }
            Text(
                text = statusText,
                fontFamily = ReadexProFontFamily,
                fontSize = 11.sp,
                color = EmeraldBright
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExternalDhikrHistorySheet(
    logs: List<ExternalDhikrLogEntity>,
    externalTotalCount: BigInteger,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val latest = logs.firstOrNull()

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
                .padding(bottom = 26.dp)
                .testTag("external_history_sheet")
        ) {
            SheetHeader(
                title = stringResource(R.string.external_history_title),
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Independent external dhikr summary card.
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("external_history_summary_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMetricItem(
                            label = stringResource(R.string.external_history_total),
                            value = TasbihNumberUtils.formatWithGrouping(externalTotalCount),
                            valueColor = EmeraldBright,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("external_history_total_value")
                        )
                        SummaryMetricItem(
                            label = stringResource(R.string.external_history_ops_count),
                            value = TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(logs.size.toLong())),
                            valueColor = SoftMoonGold,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("external_history_ops_value")
                        )
                        SummaryMetricItem(
                            label = stringResource(R.string.external_history_last_addition),
                            value = if (latest != null) {
                                "+${TasbihNumberUtils.formatWithGrouping(latest.effectiveAddedCountBig)}"
                            } else {
                                stringResource(R.string.external_history_none)
                            },
                            valueColor = PearlWhite,
                            subValue = latest?.let { ExternalDhikrFormatter.formatArabicDate(it.createdAtMillis) },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("external_history_last_value")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.external_history_note),
                        fontFamily = ReadexProFontFamily,
                        fontSize = 11.sp,
                        color = MutedSilver.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .testTag("external_history_empty")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MutedSilver.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.external_history_empty),
                            fontFamily = ReadexProFontFamily,
                            fontSize = 14.sp,
                            color = MutedSilver,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Table header row matching requested structure: العملية | العدد | التاريخ
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.external_history_col_operation),
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = ChampagneGold,
                        modifier = Modifier.weight(1.35f)
                    )
                    Text(
                        text = stringResource(R.string.external_history_col_count),
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = ChampagneGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        text = stringResource(R.string.external_history_col_date),
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = ChampagneGold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.25f)
                    )
                }
                HorizontalDivider(color = SubtleBorder)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .testTag("external_history_list"),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(logs, key = { it.operationId }) { entry ->
                        ExternalHistoryRow(entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    label: String,
    value: String,
    valueColor: Color,
    subValue: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = ReadexProFontFamily,
            fontSize = 10.sp,
            color = MutedSilver,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = ReadexProFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (value.length >= 10) 13.sp else 16.sp,
            color = valueColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subValue.isNullOrBlank()) {
            Text(
                text = subValue,
                fontFamily = ReadexProFontFamily,
                fontSize = 9.sp,
                color = MutedSilver.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExternalHistoryRow(entry: ExternalDhikrLogEntity) {
    val formattedCount = remember(entry.addedCountText, entry.addedCount) {
        "+${TasbihNumberUtils.formatWithGrouping(entry.effectiveAddedCountBig)}"
    }
    val dateLabel = remember(entry.createdAtMillis) {
        ExternalDhikrFormatter.formatArabicDate(entry.createdAtMillis)
    }
    val timeLabel = remember(entry.createdAtMillis) {
        ExternalDhikrFormatter.formatArabicTime(entry.createdAtMillis)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("external_history_item_${entry.operationId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.35f)) {
                Text(
                    text = stringResource(R.string.external_history_item_type),
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = PearlWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.dhikrText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 13.sp,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier.weight(0.9f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formattedCount,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (formattedCount.length >= 9) 12.sp else 14.sp,
                    color = EmeraldBright,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier.weight(1.25f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = dateLabel,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = SoftMoonGold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MutedSilver.copy(alpha = 0.8f),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = timeLabel,
                        fontFamily = ReadexProFontFamily,
                        fontSize = 10.sp,
                        color = MutedSilver,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
