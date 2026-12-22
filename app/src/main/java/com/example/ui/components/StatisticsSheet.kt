package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.WirdSessionEntity
import com.example.data.local.effectiveCountBig
import com.example.data.local.effectiveTargetBig
import com.example.domain.PeriodStatBar
import com.example.domain.StatsPeriod
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihStatistics
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HealingRose
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NightVoid
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsSheet(
    statistics: TasbihStatistics,
    selectedPeriod: StatsPeriod,
    completedWirds: List<WirdSessionEntity>,
    statusMessage: String?,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onRequestClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.getDefault()) }

    val activeBars = when (selectedPeriod) {
        StatsPeriod.DAILY -> statistics.dailyBars
        StatsPeriod.WEEKLY -> statistics.weeklyBars
        StatsPeriod.MONTHLY -> statistics.monthlyBars
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = PearlWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 20.dp)
                .testTag("statistics_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_statistics_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftMoonGold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MutedSilver
                        )
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldDeep,
                        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage,
                            color = EmeraldBright,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Primary KPI Grid.
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        label = stringResource(R.string.label_total_tasbih),
                        value = statistics.totalTasbihs.toString(),
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = stringResource(R.string.label_completed_wirds),
                        value = statistics.completedWirdsCount.toString(),
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatKpiCard(
                        label = stringResource(R.string.stat_istighfar),
                        value = statistics.totalIstighfar.toString(),
                        accent = HealingRose,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = stringResource(R.string.stat_salawat),
                        value = statistics.totalSalawat.toString(),
                        accent = SoftMoonGold,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = stringResource(R.string.stat_today),
                        value = statistics.todayCount.toString(),
                        accent = EmeraldGlow,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Daily / Weekly / Monthly Selector + Real Bar Chart.
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                StatsPeriod.DAILY to R.string.period_daily,
                                StatsPeriod.WEEKLY to R.string.period_weekly,
                                StatsPeriod.MONTHLY to R.string.period_monthly
                            ).forEach { (period, labelRes) ->
                                val active = selectedPeriod == period
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) ChampagneGold else DeepIndigo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stats_period_${period.name}")
                                ) {
                                    TextButton(
                                        onClick = { onSelectPeriod(period) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            color = if (active) NightVoid else PearlWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val periodTotal = when (selectedPeriod) {
                            StatsPeriod.DAILY -> statistics.todayCount
                            StatsPeriod.WEEKLY -> statistics.weekCount
                            StatsPeriod.MONTHLY -> statistics.monthCount
                        }
                        val periodTitleRes = when (selectedPeriod) {
                            StatsPeriod.DAILY -> R.string.stat_today
                            StatsPeriod.WEEKLY -> R.string.stat_week
                            StatsPeriod.MONTHLY -> R.string.stat_month
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(periodTitleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = MutedSilver
                            )
                            Text(
                                text = periodTotal.toString(),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = SoftMoonGold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        StatsBarChart(
                            bars = activeBars,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        )
                    }
                }
            }

            // Export & Import JSON Backup Section.
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_backup_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftMoonGold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportBackup,
                                border = BorderStroke(1.dp, GlassBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_export_backup),
                                    color = SoftMoonGold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = onImportBackup,
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_import_backup),
                                    color = EmeraldBright,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Recent Sessions Header + Clear All Confirmation trigger.
            item {
                HorizontalDivider(color = SubtleBorder)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.label_recent_sessions),
                        style = MaterialTheme.typography.titleLarge,
                        color = SoftMoonGold
                    )
                    if (completedWirds.isNotEmpty()) {
                        TextButton(
                            onClick = onRequestClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear_history),
                                color = SoftDanger,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (completedWirds.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MutedSilver.copy(alpha = 0.55f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_history),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(completedWirds, key = { it.id }) { session ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.dhikrText,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftMoonGold
                                )
                                Text(
                                    text = dateFormatter.format(Date(session.completedAtMillis)),
                                    fontFamily = ReadexProFontFamily,
                                    fontSize = 11.sp,
                                    color = MutedSilver
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldDeep
                            ) {
                                Text(
                                    text = "${TasbihNumberUtils.formatWithGrouping(session.effectiveCountBig)} / ${TasbihNumberUtils.formatWithGrouping(session.effectiveTargetBig)}",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = EmeraldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteSession(session.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_dhikr),
                                    tint = MutedSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun StatKpiCard(
    label: String,
    value: String,
    accent: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 19.sp else 24.sp,
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatsBarChart(
    bars: List<PeriodStatBar>,
    modifier: Modifier = Modifier
) {
    val maxVal = (bars.maxOfOrNull { it.count } ?: 0L).coerceAtLeast(1L)

    Column(modifier = modifier, verticalArrangement = Arrangement.Bottom) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (bars.isEmpty()) return@Canvas
            val barSlot = size.width / bars.size
            val barWidth = (barSlot * 0.56f).coerceIn(14f, 44f)
            val baseY = size.height - 4f

            // Subtle baseline rule.
            drawLine(
                color = SubtleBorder,
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 2f
            )

            bars.forEachIndexed { idx, bar ->
                val heightFrac = (bar.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = if (bar.count == 0L) 6f else (heightFrac * (baseY - 12f)).coerceAtLeast(12f)
                val left = idx * barSlot + (barSlot - barWidth) * 0.5f

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (bar.count > 0L) {
                            listOf(ChampagneGold, EmeraldGlow)
                        } else {
                            listOf(MutedSilver.copy(alpha = 0.22f), MutedSilver.copy(alpha = 0.12f))
                        }
                    ),
                    topLeft = Offset(left, baseY - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { bar ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bar.label,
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

@Composable
fun ClearHistoryConfirmDialog(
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
                text = stringResource(R.string.clear_history_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.clear_history_message),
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
                modifier = Modifier.testTag("confirm_clear_history_button")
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
