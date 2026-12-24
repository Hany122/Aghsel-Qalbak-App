package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.IstighfarMeaning
import com.example.domain.IstighfarMeaningsLibrary
import com.example.domain.TasbihNumberUtils
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NightVoid
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import java.math.BigInteger
import java.util.Locale

private val NightNavyDeep = Color(0xFF071124)
private val NightNavyCard = Color(0xFF0F1E3A)
private val WaterDropCore = Color(0xFFD8F3FF)
private val WaterDropMid = Color(0xFF68C5F2)
private val WaterDropEdge = Color(0xFF2874A6)

/**
 * Non-blocking night-blue & gold floating card displaying an educational Istighfar meaning.
 * Does not pause auto-play, block heart taps outside the card, or affect any counter.
 */
@Composable
fun IstighfarMeaningPopupOverlay(
    meaning: IstighfarMeaning?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (meaning != null) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = meaning != null,
        enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        val current = meaning ?: return@AnimatedVisibility
        val shape = RoundedCornerShape(24.dp)
        val numberFormatted = String.format(Locale.US, "%02d", current.number)
        val batchFormatted = String.format(Locale.US, "%02d", current.batchNumber)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = shape,
                color = Color.Transparent,
                shadowElevation = 18.dp,
                border = BorderStroke(1.3.dp, ChampagneGold.copy(alpha = 0.78f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                NightNavyCard.copy(alpha = 0.97f),
                                NightNavyDeep.copy(alpha = 0.98f)
                            )
                        ),
                        shape = shape
                    )
                    .testTag("istighfar_meaning_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GlowingWaterDropIcon(modifier = Modifier.size(30.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.meanings_popup_title),
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = SoftMoonGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.meanings_badge_format,
                                        numberFormatted,
                                        batchFormatted
                                    ),
                                    fontFamily = ReadexProFontFamily,
                                    fontSize = 11.sp,
                                    color = MutedSilver,
                                    modifier = Modifier.testTag("meaning_popup_badge")
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("meaning_popup_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = MutedSilver,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = ChampagneGold.copy(alpha = 0.28f))

                    Text(
                        text = current.title,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = PearlWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meaning_popup_title")
                    )

                    Text(
                        text = current.text,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 23.sp,
                        color = PearlWhite.copy(alpha = 0.94f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meaning_popup_text")
                    )

                    if (!current.reference.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NightVoid.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = stringResource(R.string.meanings_reference_label, current.reference),
                                fontFamily = ReadexProFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = SoftMoonGold.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("meaning_popup_reference")
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = NightVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("meaning_popup_continue_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_understood_continue_istighfar),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Independent «معاني الاستغفار» library sheet letting users browse all user-provided meanings,
 * read full texts and references, and navigate between entries without mutating any counters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IstighfarMeaningsLibrarySheet(
    meanings: List<IstighfarMeaning> = IstighfarMeaningsLibrary.allMeanings,
    shownMeaningIds: Set<String>,
    totalIstighfarAllGoals: BigInteger,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedNumber by remember { mutableStateOf<Int?>(null) }
    val orderedMeanings = remember(meanings) { meanings.sortedBy { it.number } }
    val shownCount = remember(orderedMeanings, shownMeaningIds) {
        orderedMeanings.count { it.id in shownMeaningIds }
    }
    val nextThreshold = remember(orderedMeanings, shownMeaningIds, totalIstighfarAllGoals) {
        IstighfarMeaningsLibrary.nextMeaningThreshold(
            shownMeaningIds = shownMeaningIds,
            meanings = orderedMeanings,
            totalIstighfarAllGoals = totalIstighfarAllGoals
        )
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
                .testTag("meanings_library_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = stringResource(R.string.meanings_library_title),
                onDismiss = onDismiss
            )

            // Progress summary header
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NightNavyCard.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlowingWaterDropIcon(modifier = Modifier.size(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.meanings_progress_summary,
                                shownCount,
                                orderedMeanings.size
                            ),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = PearlWhite,
                            modifier = Modifier.testTag("meanings_progress_summary")
                        )
                        Text(
                            text = if (nextThreshold != null) {
                                stringResource(
                                    R.string.meanings_next_at_format,
                                    TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(nextThreshold))
                                )
                            } else {
                                stringResource(R.string.meanings_awaiting_next_batch)
                            },
                            fontFamily = ReadexProFontFamily,
                            fontSize = 11.5.sp,
                            color = SoftMoonGold.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            if (orderedMeanings.isEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.meanings_empty_library),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val activeIndex = selectedNumber?.let { target ->
                    orderedMeanings.indexOfFirst { it.number == target }.takeIf { it >= 0 }
                }

                if (activeIndex != null) {
                    val activeMeaning = orderedMeanings[activeIndex]
                    val numberFormatted = String.format(Locale.US, "%02d", activeMeaning.number)
                    val batchFormatted = String.format(Locale.US, "%02d", activeMeaning.batchNumber)
                    val isShown = activeMeaning.id in shownMeaningIds

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { selectedNumber = null },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("meanings_back_to_list_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = SoftMoonGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.meanings_nav_back_to_list),
                                    fontFamily = ReadexProFontFamily,
                                    color = SoftMoonGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = stringResource(
                                    R.string.meanings_badge_format,
                                    numberFormatted,
                                    batchFormatted
                                ),
                                fontFamily = ReadexProFontFamily,
                                fontSize = 11.5.sp,
                                color = MutedSilver
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = NightNavyCard,
                            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.58f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meanings_reader_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isShown) EmeraldGlow.copy(alpha = 0.16f) else ChampagneGold.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isShown) EmeraldBright.copy(alpha = 0.5f) else ChampagneGold.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Text(
                                        text = if (isShown) {
                                            stringResource(R.string.meanings_status_shown)
                                        } else {
                                            stringResource(R.string.meanings_status_available)
                                        },
                                        fontFamily = ReadexProFontFamily,
                                        fontSize = 11.sp,
                                        color = if (isShown) EmeraldBright else SoftMoonGold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = activeMeaning.title,
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = SoftMoonGold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("meanings_reader_title")
                                )

                                Text(
                                    text = activeMeaning.text,
                                    fontFamily = ReadexProFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 25.sp,
                                    color = PearlWhite.copy(alpha = 0.95f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("meanings_reader_text")
                                )

                                if (!activeMeaning.reference.isNullOrBlank()) {
                                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.55f))
                                    Text(
                                        text = stringResource(R.string.meanings_reference_label, activeMeaning.reference),
                                        fontFamily = ReadexProFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MutedSilver,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("meanings_reader_reference")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (activeIndex > 0) {
                                        selectedNumber = orderedMeanings[activeIndex - 1].number
                                    }
                                },
                                enabled = activeIndex > 0,
                                border = BorderStroke(
                                    1.dp,
                                    if (activeIndex > 0) ChampagneGold.copy(alpha = 0.55f) else SubtleBorder
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("meanings_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.meanings_nav_previous),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    if (activeIndex < orderedMeanings.lastIndex) {
                                        selectedNumber = orderedMeanings[activeIndex + 1].number
                                    }
                                },
                                enabled = activeIndex < orderedMeanings.lastIndex,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = NightVoid,
                                    disabledContainerColor = ObsidianCard,
                                    disabledContentColor = MutedSilver.copy(alpha = 0.5f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("meanings_next_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.meanings_nav_next),
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .testTag("meanings_library_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(orderedMeanings, key = { it.id }) { item ->
                            val isShown = item.id in shownMeaningIds
                            val numberFormatted = String.format(Locale.US, "%02d", item.number)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isShown) NightNavyCard.copy(alpha = 0.85f) else ObsidianCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isShown) ChampagneGold.copy(alpha = 0.45f) else SubtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedNumber = item.number }
                                    .testTag("meaning_list_item_${item.number}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isShown) ChampagneGold.copy(alpha = 0.18f) else NightVoid.copy(alpha = 0.55f)
                                            )
                                            .border(
                                                1.dp,
                                                if (isShown) ChampagneGold.copy(alpha = 0.65f) else SubtleBorder,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = numberFormatted,
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isShown) SoftMoonGold else MutedSilver
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = PearlWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!item.reference.isNullOrBlank()) {
                                            Text(
                                                text = item.reference,
                                                fontFamily = ReadexProFontFamily,
                                                fontSize = 11.sp,
                                                color = MutedSilver,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (isShown) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.meanings_status_shown),
                                            tint = EmeraldBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlowingWaterDropIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WaterDropMid.copy(alpha = 0.42f),
                    ChampagneGold.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.56f),
                radius = w * 0.55f
            ),
            center = Offset(w * 0.5f, h * 0.56f),
            radius = w * 0.55f
        )

        val drop = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.65f, h * 0.36f, w * 0.78f, h * 0.56f, w * 0.75f, h * 0.71f)
            cubicTo(w * 0.72f, h * 0.85f, w * 0.62f, h * 0.90f, w * 0.50f, h * 0.90f)
            cubicTo(w * 0.38f, h * 0.90f, w * 0.28f, h * 0.85f, w * 0.25f, h * 0.71f)
            cubicTo(w * 0.22f, h * 0.56f, w * 0.35f, h * 0.36f, w * 0.50f, h * 0.12f)
            close()
        }
        drawPath(
            path = drop,
            brush = Brush.radialGradient(
                colors = listOf(WaterDropCore, WaterDropMid, WaterDropEdge),
                center = Offset(w * 0.44f, h * 0.48f),
                radius = w * 0.46f
            ),
            style = Fill
        )
        drawPath(
            path = drop,
            color = Color.White.copy(alpha = 0.55f),
            style = Stroke(width = (w * 0.03f).coerceAtLeast(1f))
        )
        val shine = Path().apply {
            moveTo(w * 0.38f, h * 0.62f)
            quadraticTo(w * 0.39f, h * 0.47f, w * 0.47f, h * 0.34f)
        }
        drawPath(
            path = shine,
            color = Color.White.copy(alpha = 0.75f),
            style = Stroke(width = (w * 0.042f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
    }
}
