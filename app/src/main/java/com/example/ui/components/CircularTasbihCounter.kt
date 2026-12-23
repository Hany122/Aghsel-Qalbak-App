package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.example.domain.ExternalAdditionEvent
import com.example.domain.TasbihNumberUtils
import kotlinx.coroutines.launch
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftMoonGold
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import java.math.BigInteger

@Composable
fun CircularTasbihCounter(
    currentCount: BigInteger,
    targetCount: BigInteger,
    progress: Float,
    pulseTick: Long,
    isGoalReached: Boolean,
    accessibilityLabel: String,
    externalAdditionEvent: ExternalAdditionEvent? = null,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 152.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    val numPop = remember { Animatable(1f) }
    val badgePop = remember { Animatable(0f) }
    val externalCountFraction = remember { Animatable(1f) }
    val externalBadgePop = remember { Animatable(0f) }
    var lastHandledExternalEventId by remember {
        mutableLongStateOf(externalAdditionEvent?.id ?: 0L)
    }

    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            numPop.snapTo(1.14f)
            numPop.animateTo(1f, animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            badgePop.snapTo(0f)
            badgePop.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(externalAdditionEvent?.id) {
        val event = externalAdditionEvent ?: return@LaunchedEffect
        if (event.id <= lastHandledExternalEventId) return@LaunchedEffect
        lastHandledExternalEventId = event.id
        externalCountFraction.snapTo(0f)
        externalCountFraction.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(externalAdditionEvent?.id) {
        val event = externalAdditionEvent ?: return@LaunchedEffect
        if (event.id <= lastHandledExternalEventId) return@LaunchedEffect
        numPop.snapTo(1.12f)
        numPop.animateTo(1f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(externalAdditionEvent?.id) {
        val event = externalAdditionEvent ?: return@LaunchedEffect
        if (event.id <= lastHandledExternalEventId) return@LaunchedEffect
        externalBadgePop.snapTo(0f)
        externalBadgePop.animateTo(1f, animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing))
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .testTag("circular_counter_button")
            .semantics { contentDescription = accessibilityLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = EmeraldBright),
                onClick = onTap
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleFactor = (size.minDimension / 152.dp.toPx()).coerceIn(0.72f, 1.35f)
            val strokePx = 10.dp.toPx() * scaleFactor
            val inset = strokePx + 6.dp.toPx() * scaleFactor
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val dialRadius = (size.minDimension / 2f) - inset + 2.dp.toPx() * scaleFactor

            // Outer ambient gold/emerald halo.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isGoalReached) ChampagneGold else EmeraldGlow).copy(alpha = if (isGoalReached) 0.34f else 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.54f
                ),
                radius = size.minDimension * 0.54f,
                center = center
            )

            // Deep obsidian black inner dial face.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF15222C),
                        ObsidianSurface,
                        Color(0xFF06090F)
                    ),
                    center = Offset(center.x, center.y - dialRadius * 0.28f),
                    radius = dialRadius * 1.2f
                ),
                radius = dialRadius,
                center = center
            )

            // Fine champagne-gold outer bezel trim.
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        SoftMoonGold.copy(alpha = 0.72f),
                        AntiqueGold.copy(alpha = 0.32f),
                        ChampagneGold.copy(alpha = 0.65f)
                    )
                ),
                radius = size.minDimension / 2f - 2.dp.toPx(),
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Subtle dark track ring.
            drawArc(
                color = Color(0xFF1C2736),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Luminous emerald -> gold progress sweep arc.
            val sweep = 360f * animatedProgress
            if (sweep > 0.5f) {
                val arcBrush = if (isGoalReached) {
                    Brush.sweepGradient(
                        colors = listOf(
                            ChampagneGold,
                            SoftMoonGold,
                            EmeraldBright,
                            ChampagneGold
                        ),
                        center = center
                    )
                } else {
                    Brush.sweepGradient(
                        colors = listOf(
                            EmeraldGlow,
                            EmeraldBright,
                            ChampagneGold,
                            EmeraldGlow
                        ),
                        center = center
                    )
                }
                drawArc(
                    brush = arcBrush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Glowing jewel tip at the leading edge of progress.
                val tipAngleRad = Math.toRadians((-90f + sweep).toDouble())
                val arcRadius = arcSize.width / 2f
                val tipX = center.x + (cos(tipAngleRad) * arcRadius).toFloat()
                val tipY = center.y + (sin(tipAngleRad) * arcRadius).toFloat()
                drawCircle(
                    color = SoftMoonGold.copy(alpha = 0.45f),
                    radius = strokePx * 0.95f,
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.34f,
                    center = Offset(tipX, tipY)
                )
            }
        }

        val displayedCount = if (
            externalAdditionEvent != null &&
            externalAdditionEvent.toCount == currentCount &&
            externalCountFraction.value < 0.999f
        ) {
            TasbihNumberUtils.interpolateBigInteger(
                from = externalAdditionEvent.fromCount,
                to = externalAdditionEvent.toCount,
                fraction = externalCountFraction.value
            )
        } else {
            currentCount
        }
        val formattedCount = remember(displayedCount) { TasbihNumberUtils.formatWithGrouping(displayedCount) }
        val formattedTarget = remember(targetCount) { TasbihNumberUtils.formatWithGrouping(targetCount) }
        val fontScale = (diameter.value / 152f).coerceIn(0.74f, 1.25f)
        val countFontSize = (when {
            formattedCount.length >= 17 -> 13f
            formattedCount.length >= 13 -> 16f
            formattedCount.length >= 10 -> 19f
            formattedCount.length >= 7 -> 23f
            formattedCount.length >= 5 -> 28f
            else -> 38f
        } * fontScale).sp
        val targetFontSize = (when {
            formattedTarget.length >= 17 -> 9f
            formattedTarget.length >= 13 -> 10f
            formattedTarget.length >= 10 -> 11f
            formattedTarget.length >= 7 -> 12f
            else -> 14f
        } * fontScale).sp

        Column(
            modifier = Modifier.size(diameter * 0.70f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formattedCount,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = countFontSize,
                lineHeight = (countFontSize.value * 1.15f).sp,
                color = if (isGoalReached) SoftMoonGold else PearlWhite,
                textAlign = TextAlign.Center,
                maxLines = if (formattedCount.length >= 13) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .scale(numPop.value)
                    .testTag("counter_value_text")
            )
            Text(
                text = "/ $formattedTarget",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = targetFontSize,
                lineHeight = (targetFontSize.value * 1.18f).sp,
                color = if (isGoalReached) ChampagneGold else MutedSilver,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("counter_target_text")
            )
        }

        // Inline subtle +1 confirmation flash near the dial top.
        val bp = badgePop.value
        val ep = externalBadgePop.value
        val showExternalBadge = externalAdditionEvent != null && ep > 0.02f && ep < 0.98f
        if (showExternalBadge) {
            val addedText = remember(externalAdditionEvent.id) {
                "+${TasbihNumberUtils.formatWithGrouping(externalAdditionEvent.addedAmount)}"
            }
            Text(
                text = addedText,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (addedText.length >= 9) 11.sp else 13.sp,
                color = SoftMoonGold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (12 - 26 * ep).roundToInt()) }
                    .alpha((1f - ep).coerceIn(0f, 1f))
                    .testTag("external_addition_badge")
            )
        } else if (bp > 0.02f && bp < 0.98f) {
            Text(
                text = "+1",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = EmeraldBright,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (12 - 22 * bp).roundToInt()) }
                    .alpha((1f - bp).coerceIn(0f, 1f))
            )
        }
    }
}
