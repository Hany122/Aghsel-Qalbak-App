package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.GoalDeedsSummary
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NightVoid
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PureRuby
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftMoonGold
import com.example.ui.theme.SubtleBorder
import java.math.BigInteger
import kotlin.math.roundToInt

private val GoodDeedTintDeep = Color(0xFF062319)
private val GoodDeedBright = Color(0xFF5CF2B1)
private val GoodDeedLeafLight = Color(0xFF7BFFB8)
private val GoodDeedLeafMid = Color(0xFF28C97A)
private val GoodDeedLeafDark = Color(0xFF0E6F42)

private val SinsTintDeep = Color(0xFF24090D)
private val SinsBright = Color(0xFFFF5F6D)
private val SinsDropLight = Color(0xFFD93C49)
private val SinsDropMid = Color(0xFF8C1823)
private val SinsDropDark = Color(0xFF33080D)

/**
 * Horizontal header bar above the heart:
 *   Screen LEFT  = Sins capsule (red drop + السيئات + ▼ active mode value)
 *   Screen RIGHT = Good Deeds capsule (green sprout + الحسنات + ▲ cumulative)
 *
 * Uses forced LTR so Arabic RTL layout never swaps the visual sides.
 */
@Composable
fun DeedsAndSinsHeaderRow(
    goodDeedsCount: BigInteger,
    sinsCount: BigInteger,
    goodDeedsTick: Long,
    sinsTick: Long,
    isCompact: Boolean = false,
    isTablet: Boolean = false,
    onGoodDeedsClick: () -> Unit,
    onSinsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillHeight = when {
        isCompact -> 48.dp
        isTablet -> 60.dp
        else -> 52.dp
    }
    val capsuleGap = when {
        isCompact -> 8.dp
        isTablet -> 16.dp
        else -> 12.dp
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SymbolicHeaderCapsule(
                title = stringResource(R.string.label_sins),
                count = sinsCount,
                pulseTick = sinsTick,
                isIncrease = false,
                accentColor = SinsBright,
                borderColor = PureRuby,
                deepTint = SinsTintDeep,
                pillHeight = pillHeight,
                isCompact = isCompact,
                isTablet = isTablet,
                cardTag = "sins_card",
                valueTag = "sins_value",
                accessibilityTemplate = R.string.cd_sins_card,
                icon = { glowBoost, size ->
                    CalmCrimsonDropIcon(
                        glowBoost = glowBoost,
                        modifier = Modifier.size(size)
                    )
                },
                onClick = onSinsClick,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(capsuleGap))

            SymbolicHeaderCapsule(
                title = stringResource(R.string.label_good_deeds),
                count = goodDeedsCount,
                pulseTick = goodDeedsTick,
                isIncrease = true,
                accentColor = GoodDeedBright,
                borderColor = EmeraldGlow,
                deepTint = GoodDeedTintDeep,
                pillHeight = pillHeight,
                isCompact = isCompact,
                isTablet = isTablet,
                cardTag = "good_deeds_card",
                valueTag = "good_deeds_value",
                accessibilityTemplate = R.string.cd_good_deeds_card,
                icon = { glowBoost, size ->
                    GlowingSproutIcon(
                        glowBoost = glowBoost,
                        modifier = Modifier.size(size)
                    )
                },
                onClick = onGoodDeedsClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SymbolicHeaderCapsule(
    title: String,
    count: BigInteger,
    pulseTick: Long,
    isIncrease: Boolean,
    accentColor: Color,
    borderColor: Color,
    deepTint: Color,
    pillHeight: Dp,
    isCompact: Boolean,
    isTablet: Boolean,
    cardTag: String,
    valueTag: String,
    accessibilityTemplate: Int,
    icon: @Composable (glowBoost: Float, size: Dp) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedCount = remember(count) { TasbihNumberUtils.formatWithGrouping(count) }
    val accessibilityLabel = stringResource(accessibilityTemplate, formattedCount)
    val glowPulse = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }
    val numberShift = remember { Animatable(0f) }

    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            glowPulse.snapTo(1f)
            glowPulse.animateTo(0f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            iconScale.snapTo(if (isIncrease) 1.15f else 0.90f)
            iconScale.animateTo(1f, animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            numberShift.snapTo(if (isIncrease) -3.5f else 3.5f)
            numberShift.animateTo(0f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
    }

    val shape = RoundedCornerShape(50)
    val iconSize = when {
        isCompact -> 24.dp
        isTablet -> 34.dp
        else -> 29.dp
    }
    val titleSize = when {
        isCompact -> 10.sp
        isTablet -> 13.sp
        else -> 11.5.sp
    }
    val baseValueSize = when {
        isCompact -> 13f
        isTablet -> 18f
        else -> 15.5f
    }
    val valueSize = when {
        formattedCount.length >= 11 -> (baseValueSize * 0.62f).coerceAtLeast(9.5f).sp
        formattedCount.length >= 9 -> (baseValueSize * 0.72f).coerceAtLeast(10f).sp
        formattedCount.length >= 7 -> (baseValueSize * 0.84f).coerceAtLeast(11f).sp
        else -> baseValueSize.sp
    }

    Box(
        modifier = modifier
            .heightIn(min = maxOf(pillHeight, 48.dp))
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NightVoid.copy(alpha = 0.68f),
                        deepTint.copy(alpha = 0.80f + glowPulse.value * 0.12f)
                    )
                )
            )
            .border(
                width = (1.0f + glowPulse.value * 0.55f).dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor.copy(alpha = 0.48f + glowPulse.value * 0.28f),
                        borderColor.copy(alpha = 0.82f + glowPulse.value * 0.16f)
                    )
                ),
                shape = shape
            )
            .testTag(cardTag)
            .semantics { contentDescription = accessibilityLabel }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Subtle glowing bottom spark line inside the glass capsule.
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.42f + glowPulse.value * 0.36f),
                        Color.White.copy(alpha = 0.50f + glowPulse.value * 0.30f),
                        accentColor.copy(alpha = 0.42f + glowPulse.value * 0.36f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(w * 0.22f, h - 1.6.dp.toPx()),
                size = Size(w * 0.56f, 2.2.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp)
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                },
                contentAlignment = Alignment.Center
            ) {
                icon(glowPulse.value, iconSize)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * 1.15f).sp,
                    color = PearlWhite.copy(alpha = 0.96f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.offset { IntOffset(0, numberShift.value.dp.roundToPx()) }
                ) {
                    Icon(
                        imageVector = if (isIncrease) {
                            Icons.Rounded.ArrowDropUp
                        } else {
                            Icons.Rounded.ArrowDropDown
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                    )

                    AnimatedContent(
                        targetState = formattedCount,
                        transitionSpec = {
                            val direction = if (isIncrease) -1 else 1
                            (slideInVertically(tween(200)) { h -> direction * h / 2 } + fadeIn(tween(160)))
                                .togetherWith(
                                    slideOutVertically(tween(160)) { h -> -direction * h / 2 } + fadeOut(tween(120))
                                )
                        },
                        label = "header_capsule_value"
                    ) { valueText ->
                        Text(
                            text = valueText,
                            style = TextStyle(
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = valueSize,
                                color = accentColor,
                                shadow = Shadow(
                                    color = borderColor.copy(alpha = 0.55f + glowPulse.value * 0.30f),
                                    offset = Offset.Zero,
                                    blurRadius = 8f + glowPulse.value * 8f
                                )
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag(valueTag)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact dark glass details modal shown when tapping the Good Deeds header capsule.
 */
@Composable
fun GoodDeedsDetailsDialog(
    currentGoalGoodDeeds: BigInteger,
    cumulativeGoodDeeds: BigInteger,
    totalIstighfarAllGoals: BigInteger,
    directIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    externalIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    goalHistory: List<GoalDeedsSummary>,
    onDismiss: () -> Unit
) {
    SymbolicDetailsDialogFrame(
        title = stringResource(R.string.good_deeds_details_title),
        accentColor = GoodDeedBright,
        borderColor = EmeraldGlow,
        dialogTag = "good_deeds_details_dialog",
        icon = { GlowingSproutIcon(glowBoost = 0.25f, modifier = Modifier.size(34.dp)) },
        onDismiss = onDismiss
    ) {
        DetailStatRow(
            label = stringResource(R.string.label_current_goal_value),
            value = TasbihNumberUtils.formatWithGrouping(currentGoalGoodDeeds),
            valueColor = GoodDeedBright,
            valueTag = "details_current_goal_good_deeds"
        )
        DetailStatRow(
            label = stringResource(R.string.label_cumulative_total),
            value = TasbihNumberUtils.formatWithGrouping(cumulativeGoodDeeds),
            valueColor = PearlWhite,
            valueTag = "details_cumulative_good_deeds"
        )
        DetailStatRow(
            label = stringResource(R.string.label_total_istighfar),
            value = TasbihNumberUtils.formatWithGrouping(totalIstighfarAllGoals),
            valueColor = SoftMoonGold,
            valueTag = "details_total_istighfar"
        )
        DetailStatRow(
            label = stringResource(R.string.label_direct_istighfar),
            value = TasbihNumberUtils.formatWithGrouping(directIstighfarAllGoals),
            valueColor = PearlWhite.copy(alpha = 0.90f),
            valueTag = "details_direct_istighfar"
        )
        DetailStatRow(
            label = stringResource(R.string.label_external_istighfar),
            value = TasbihNumberUtils.formatWithGrouping(externalIstighfarAllGoals),
            valueColor = EmeraldGlow,
            valueTag = "details_external_istighfar"
        )
        PreviousGoalsSection(
            goalHistory = goalHistory,
            accentColor = GoodDeedBright,
            isGoodDeeds = true
        )
    }
}

/**
 * Compact dark glass details modal shown when tapping the Sins header capsule.
 */
@Composable
fun SinsDetailsDialog(
    currentSinsValue: BigInteger,
    sinsCalculationMode: SinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
    currentGoalDecreases: BigInteger,
    totalDecreasesAllGoals: BigInteger,
    goalHistory: List<GoalDeedsSummary>,
    onChangeSinsMode: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val modeLabel = stringResource(
        when (sinsCalculationMode) {
            SinsCalculationMode.DEFINED_BALANCE -> R.string.sins_mode_defined_balance
            SinsCalculationMode.OPEN_DECREMENT -> R.string.sins_mode_open_decrement_default
        }
    )
    val modeDesc = stringResource(
        when (sinsCalculationMode) {
            SinsCalculationMode.DEFINED_BALANCE -> R.string.sins_mode_defined_desc
            SinsCalculationMode.OPEN_DECREMENT -> R.string.sins_mode_open_desc
        }
    )

    SymbolicDetailsDialogFrame(
        title = stringResource(R.string.sins_details_title),
        accentColor = SinsBright,
        borderColor = PureRuby,
        dialogTag = "sins_details_dialog",
        icon = { CalmCrimsonDropIcon(glowBoost = 0.20f, modifier = Modifier.size(34.dp)) },
        onDismiss = onDismiss
    ) {
        DetailStatRow(
            label = stringResource(R.string.sins_mode_label),
            value = modeLabel,
            valueColor = SoftMoonGold,
            valueTag = "details_sins_mode"
        )
        Text(
            text = modeDesc,
            fontFamily = ReadexProFontFamily,
            fontSize = 11.5.sp,
            lineHeight = 17.sp,
            color = MutedSilver,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("details_sins_mode_desc")
        )
        DetailStatRow(
            label = stringResource(R.string.label_current_sins_balance),
            value = TasbihNumberUtils.formatWithGrouping(currentSinsValue),
            valueColor = SinsBright,
            valueTag = "details_current_sins_balance"
        )
        DetailStatRow(
            label = stringResource(R.string.label_current_goal_decreases),
            value = TasbihNumberUtils.formatWithGrouping(currentGoalDecreases),
            valueColor = PearlWhite,
            valueTag = "details_current_goal_sins_decreases"
        )
        DetailStatRow(
            label = stringResource(R.string.label_total_decreases_all_goals),
            value = TasbihNumberUtils.formatWithGrouping(totalDecreasesAllGoals),
            valueColor = SoftMoonGold,
            valueTag = "details_total_sins_decreases"
        )
        PreviousGoalsSection(
            goalHistory = goalHistory,
            accentColor = SinsBright,
            isGoodDeeds = false
        )
        Button(
            onClick = onChangeSinsMode,
            colors = ButtonDefaults.buttonColors(
                containerColor = ChampagneGold.copy(alpha = 0.16f),
                contentColor = SoftMoonGold
            ),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("change_sins_mode_button")
        ) {
            Text(
                text = stringResource(R.string.action_change_sins_mode),
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
            )
        }
    }
}

@Composable
private fun SymbolicDetailsDialogFrame(
    title: String,
    accentColor: Color,
    borderColor: Color,
    dialogTag: String,
    icon: @Composable () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianCard,
            border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(dialogTag)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    icon()
                    Text(
                        text = title,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = PearlWhite
                    )
                }

                HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

                content()

                Text(
                    text = stringResource(R.string.label_symbolic_disclaimer),
                    fontFamily = ReadexProFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MutedSilver,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor.copy(alpha = 0.20f),
                        contentColor = accentColor
                    ),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("close_deeds_details_button")
                ) {
                    Text(
                        text = stringResource(R.string.cd_close),
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailStatRow(
    label: String,
    value: String,
    valueColor: Color,
    valueTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NightVoid.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontSize = 12.5.sp,
                color = MutedSilver,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = valueColor,
                modifier = Modifier.testTag(valueTag)
            )
        }
    }
}

@Composable
private fun PreviousGoalsSection(
    goalHistory: List<GoalDeedsSummary>,
    accentColor: Color,
    isGoodDeeds: Boolean
) {
    if (goalHistory.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.label_previous_goals),
            fontFamily = ReadexProFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = SoftMoonGold
        )
        goalHistory.take(4).forEach { entry ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightVoid.copy(alpha = 0.38f),
                border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${entry.dhikrText} (${TasbihNumberUtils.formatWithGrouping(entry.targetCountBig)})",
                        fontFamily = ReadexProFontFamily,
                        fontSize = 11.5.sp,
                        color = PearlWhite.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGoodDeeds) {
                            "+${TasbihNumberUtils.formatWithGrouping(entry.goodDeedsBig)}"
                        } else {
                            "-${TasbihNumberUtils.formatWithGrouping(entry.sinsDecreasedBig)}"
                        },
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowingSproutIcon(
    glowBoost: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GoodDeedBright.copy(alpha = 0.38f + glowBoost * 0.32f),
                    EmeraldGlow.copy(alpha = 0.16f + glowBoost * 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.60f),
                radius = w * 0.56f
            ),
            center = Offset(w * 0.5f, h * 0.60f),
            radius = w * 0.56f
        )

        val stemPath = Path().apply {
            moveTo(w * 0.50f, h * 0.90f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.49f, h * 0.48f)
        }
        drawPath(
            path = stemPath,
            color = GoodDeedLeafLight,
            style = Stroke(width = (w * 0.055f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        )

        val leftLeaf = Path().apply {
            moveTo(w * 0.49f, h * 0.66f)
            cubicTo(w * 0.24f, h * 0.66f, w * 0.10f, h * 0.46f, w * 0.15f, h * 0.26f)
            cubicTo(w * 0.35f, h * 0.24f, w * 0.50f, h * 0.42f, w * 0.49f, h * 0.66f)
            close()
        }
        drawPath(
            path = leftLeaf,
            brush = Brush.linearGradient(
                colors = listOf(GoodDeedLeafLight, GoodDeedLeafMid, GoodDeedLeafDark),
                start = Offset(w * 0.15f, h * 0.24f),
                end = Offset(w * 0.50f, h * 0.66f)
            ),
            style = Fill
        )

        val rightLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.64f)
            cubicTo(w * 0.52f, h * 0.38f, w * 0.68f, h * 0.16f, w * 0.88f, h * 0.20f)
            cubicTo(w * 0.91f, h * 0.44f, w * 0.74f, h * 0.66f, w * 0.50f, h * 0.64f)
            close()
        }
        drawPath(
            path = rightLeaf,
            brush = Brush.linearGradient(
                colors = listOf(GoodDeedLeafLight, GoodDeedLeafMid, GoodDeedLeafDark),
                start = Offset(w * 0.88f, h * 0.18f),
                end = Offset(w * 0.50f, h * 0.64f)
            ),
            style = Fill
        )

        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(w * 0.22f, h * 0.34f),
            end = Offset(w * 0.46f, h * 0.60f),
            strokeWidth = (w * 0.025f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(w * 0.80f, h * 0.28f),
            end = Offset(w * 0.53f, h * 0.58f),
            strokeWidth = (w * 0.025f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CalmCrimsonDropIcon(
    glowBoost: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PureRuby.copy(alpha = 0.34f + glowBoost * 0.30f),
                    SinsDropMid.copy(alpha = 0.16f + glowBoost * 0.12f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.60f),
                radius = w * 0.52f
            ),
            center = Offset(w * 0.5f, h * 0.60f),
            radius = w * 0.52f
        )

        val dropPath = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.65f, h * 0.34f, w * 0.78f, h * 0.54f, w * 0.76f, h * 0.70f)
            cubicTo(w * 0.74f, h * 0.86f, w * 0.62f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.38f, h * 0.92f, w * 0.26f, h * 0.86f, w * 0.24f, h * 0.70f)
            cubicTo(w * 0.22f, h * 0.54f, w * 0.35f, h * 0.34f, w * 0.50f, h * 0.12f)
            close()
        }
        drawPath(
            path = dropPath,
            brush = Brush.radialGradient(
                colors = listOf(SinsDropLight, SinsDropMid, SinsDropDark),
                center = Offset(w * 0.42f, h * 0.50f),
                radius = w * 0.48f
            ),
            style = Fill
        )
        drawPath(
            path = dropPath,
            color = SoftDanger.copy(alpha = 0.42f + glowBoost * 0.25f),
            style = Stroke(width = (w * 0.028f).coerceAtLeast(1f))
        )

        val highlight = Path().apply {
            moveTo(w * 0.37f, h * 0.62f)
            quadraticTo(w * 0.38f, h * 0.45f, w * 0.47f, h * 0.32f)
        }
        drawPath(
            path = highlight,
            color = Color(0xFFFFBCC2).copy(alpha = 0.62f),
            style = Stroke(width = (w * 0.042f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
        )
    }
}
