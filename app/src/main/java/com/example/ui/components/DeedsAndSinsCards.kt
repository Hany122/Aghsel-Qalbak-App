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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.graphics.Shadow
import com.example.R
import com.example.domain.TasbihNumberUtils
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NightVoid
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.PureRuby
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftDanger
import java.math.BigInteger
import kotlin.math.roundToInt

private val GoodDeedTintDeep = Color(0xFF062319)
private val GoodDeedBright = Color(0xFF5CF2B1)
private val GoodDeedLeafLight = Color(0xFF7BFFB8)
private val GoodDeedLeafMid = Color(0xFF28C97A)
private val GoodDeedLeafDark = Color(0xFF0E6F42)

private val SinsTintDeep = Color(0xFF24090D)
private val SinsBright = Color(0xFFFF5F6D)
private val SinsDropLight = Color(0xFFC93B47)
private val SinsDropMid = Color(0xFF7B1620)
private val SinsDropDark = Color(0xFF2E070B)

/**
 * Right-side Good Deeds Glassmorphism card inspired by the reference design:
 * glowing green sprout crowning a dark frosted glass card with emerald rim light
 * and a soft emerald spark along the bottom edge.
 */
@Composable
fun GoodDeedsCard(
    count: BigInteger,
    pulseTick: Long,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val formattedCount = remember(count) { TasbihNumberUtils.formatWithGrouping(count) }
    val accessibilityLabel = stringResource(R.string.cd_good_deeds_card, formattedCount)
    val glowPulse = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }
    val numberLift = remember { Animatable(0f) }

    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            glowPulse.snapTo(1f)
            glowPulse.animateTo(0f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            iconScale.snapTo(1.16f)
            iconScale.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            numberLift.snapTo(-4.5f)
            numberLift.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    SymbolicCounterCardFrame(
        title = stringResource(R.string.label_good_deeds),
        formattedValue = formattedCount,
        isIncrease = true,
        accentColor = GoodDeedBright,
        borderColor = EmeraldGlow,
        deepTint = GoodDeedTintDeep,
        glowAlpha = glowPulse.value,
        valueOffsetYDp = numberLift.value,
        iconScale = iconScale.value,
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cardTag = "good_deeds_card",
        valueTag = "good_deeds_value",
        accessibilityLabel = accessibilityLabel,
        topIcon = { iconSize ->
            GlowingSproutIcon(
                glowBoost = glowPulse.value,
                modifier = Modifier.size(iconSize)
            )
        },
        modifier = modifier
    )
}

/**
 * Left-side Sins Glassmorphism card inspired by the reference design:
 * calm deep-ruby droplet crowning a dark frosted glass card with ruby rim light
 * and a soft crimson spark along the bottom edge.
 */
@Composable
fun SinsCard(
    count: BigInteger,
    pulseTick: Long,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val formattedCount = remember(count) { TasbihNumberUtils.formatWithGrouping(count) }
    val accessibilityLabel = stringResource(R.string.cd_sins_card, formattedCount)
    val glowPulse = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }
    val numberDip = remember { Animatable(0f) }

    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            glowPulse.snapTo(1f)
            glowPulse.animateTo(0f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            iconScale.snapTo(0.88f)
            iconScale.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            numberDip.snapTo(4.5f)
            numberDip.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    SymbolicCounterCardFrame(
        title = stringResource(R.string.label_sins),
        formattedValue = formattedCount,
        isIncrease = false,
        accentColor = SinsBright,
        borderColor = PureRuby,
        deepTint = SinsTintDeep,
        glowAlpha = glowPulse.value,
        valueOffsetYDp = numberDip.value,
        iconScale = iconScale.value,
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cardTag = "sins_card",
        valueTag = "sins_value",
        accessibilityLabel = accessibilityLabel,
        topIcon = { iconSize ->
            CalmCrimsonDropIcon(
                glowBoost = glowPulse.value,
                modifier = Modifier.size(iconSize)
            )
        },
        modifier = modifier
    )
}

@Composable
private fun SymbolicCounterCardFrame(
    title: String,
    formattedValue: String,
    isIncrease: Boolean,
    accentColor: Color,
    borderColor: Color,
    deepTint: Color,
    glowAlpha: Float,
    valueOffsetYDp: Float,
    iconScale: Float,
    cardWidth: Dp,
    cardHeight: Dp,
    cardTag: String,
    valueTag: String,
    accessibilityLabel: String,
    topIcon: @Composable (Dp) -> Unit,
    modifier: Modifier = Modifier
) {
    val compact = cardWidth < 76.dp
    val cornerRadius = if (compact) 14.dp else 18.dp
    val iconSize = (cardWidth * 0.44f).coerceIn(28.dp, 54.dp)
    val totalHeight = cardHeight + iconSize * 0.66f
    val shape = RoundedCornerShape(cornerRadius)

    val titleFontSize = when {
        cardWidth < 68.dp -> 9.5.sp
        cardWidth < 82.dp -> 10.5.sp
        cardWidth < 110.dp -> 12.5.sp
        else -> 14.5.sp
    }
    val baseValueSize = when {
        cardWidth < 68.dp -> 13f
        cardWidth < 86.dp -> 16f
        cardWidth < 110.dp -> 19f
        else -> 22f
    }
    val valueFontSize = when {
        formattedValue.length >= 11 -> (baseValueSize * 0.56f).coerceAtLeast(9.5f).sp
        formattedValue.length >= 9 -> (baseValueSize * 0.66f).coerceAtLeast(10f).sp
        formattedValue.length >= 7 -> (baseValueSize * 0.78f).coerceAtLeast(11f).sp
        formattedValue.length >= 5 -> (baseValueSize * 0.90f).coerceAtLeast(12f).sp
        else -> baseValueSize.sp
    }
    val arrowSize = when {
        cardWidth < 68.dp -> 10.dp
        cardWidth < 96.dp -> 12.dp
        else -> 15.dp
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(totalHeight)
            .testTag(cardTag)
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.BottomCenter
    ) {
        // Soft ambient glow halo behind the glass card and bottom rim light.
        Canvas(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.24f + glowAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.96f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.5f, h * 0.96f),
                radius = w * 0.85f
            )
            // Subtle bottom rim spark mimicking the reference image's luminous base.
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.55f + glowAlpha * 0.35f),
                        Color.White.copy(alpha = 0.60f + glowAlpha * 0.30f),
                        accentColor.copy(alpha = 0.55f + glowAlpha * 0.35f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(w * 0.16f, h - 1.8.dp.toPx()),
                size = Size(w * 0.68f, 2.8.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Main dark Glassmorphism card.
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NightVoid.copy(alpha = 0.62f),
                            deepTint.copy(alpha = 0.78f + glowAlpha * 0.10f)
                        )
                    )
                )
                .border(
                    width = (1.1f + glowAlpha * 0.55f).dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            borderColor.copy(alpha = 0.42f + glowAlpha * 0.30f),
                            borderColor.copy(alpha = 0.75f + glowAlpha * 0.22f)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = if (compact) 4.dp else 7.dp, vertical = if (compact) 6.dp else 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = title,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = titleFontSize,
                    lineHeight = (titleFontSize.value * 1.15f).sp,
                    color = PearlWhite.copy(alpha = 0.96f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

                // LTR inner row matches reference image: arrow directly left of the luminous figure.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, valueOffsetYDp.dp.roundToPx()) }
                    ) {
                        Icon(
                            imageVector = if (isIncrease) {
                                Icons.Rounded.ArrowUpward
                            } else {
                                Icons.Rounded.ArrowDownward
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(arrowSize)
                        )

                        Spacer(modifier = Modifier.width(if (compact) 1.5.dp else 3.dp))

                        AnimatedContent(
                            targetState = formattedValue,
                            transitionSpec = {
                                val direction = if (isIncrease) -1 else 1
                                (slideInVertically(tween(220)) { h -> direction * h / 2 } + fadeIn(tween(180)))
                                    .togetherWith(
                                        slideOutVertically(tween(180)) { h -> -direction * h / 2 } + fadeOut(tween(140))
                                    )
                            },
                            label = "symbolic_counter_value"
                        ) { valueText ->
                            Text(
                                text = valueText,
                                style = TextStyle(
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = valueFontSize,
                                    color = accentColor,
                                    shadow = Shadow(
                                        color = borderColor.copy(alpha = 0.65f + glowAlpha * 0.30f),
                                        offset = Offset.Zero,
                                        blurRadius = 10f + glowAlpha * 10f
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

        // Crowning custom icon overlapping softly over the card's top border.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
                .offset(y = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            topIcon(iconSize)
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

        // Ambient emerald bloom around the sprouting leaves.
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

        // Central curved stem.
        val stemPath = Path().apply {
            moveTo(w * 0.50f, h * 0.90f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.49f, h * 0.48f)
        }
        drawPath(
            path = stemPath,
            color = GoodDeedLeafLight,
            style = Stroke(width = (w * 0.055f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        )

        // Left glossy leaf.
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

        // Right glossy leaf.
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

        // Subtle leaf midrib sheen highlights.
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

        // Calm soft crimson aura resting over the top edge of the card.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PureRuby.copy(alpha = 0.34f + glowBoost * 0.30f),
                    SinsDropMid.copy(alpha = 0.16f + glowBoost * 0.12f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.64f),
                radius = w * 0.52f
            ),
            center = Offset(w * 0.5f, h * 0.64f),
            radius = w * 0.52f
        )

        // Sculpted deep ruby primary droplet.
        val dropPath = Path().apply {
            moveTo(w * 0.47f, h * 0.16f)
            cubicTo(w * 0.60f, h * 0.38f, w * 0.72f, h * 0.56f, w * 0.70f, h * 0.72f)
            cubicTo(w * 0.68f, h * 0.86f, w * 0.56f, h * 0.92f, w * 0.46f, h * 0.92f)
            cubicTo(w * 0.34f, h * 0.92f, w * 0.24f, h * 0.82f, w * 0.24f, h * 0.69f)
            cubicTo(w * 0.24f, h * 0.52f, w * 0.37f, h * 0.36f, w * 0.47f, h * 0.16f)
            close()
        }
        drawPath(
            path = dropPath,
            brush = Brush.radialGradient(
                colors = listOf(SinsDropLight, SinsDropMid, SinsDropDark),
                center = Offset(w * 0.39f, h * 0.54f),
                radius = w * 0.46f
            ),
            style = Fill
        )
        drawPath(
            path = dropPath,
            color = SoftDanger.copy(alpha = 0.35f + glowBoost * 0.25f),
            style = Stroke(width = (w * 0.025f).coerceAtLeast(1f))
        )

        // Subtle glass specular reflection inside the drop.
        val highlight = Path().apply {
            moveTo(w * 0.34f, h * 0.62f)
            quadraticTo(w * 0.35f, h * 0.47f, w * 0.44f, h * 0.35f)
        }
        drawPath(
            path = highlight,
            color = Color(0xFFFFBCC2).copy(alpha = 0.55f),
            style = Stroke(width = (w * 0.038f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
        )

        // Small calm companion drop echoing the reference silhouette.
        val miniDrop = Path().apply {
            moveTo(w * 0.76f, h * 0.36f)
            cubicTo(w * 0.83f, h * 0.46f, w * 0.84f, h * 0.54f, w * 0.80f, h * 0.58f)
            cubicTo(w * 0.75f, h * 0.62f, w * 0.69f, h * 0.58f, w * 0.70f, h * 0.51f)
            cubicTo(w * 0.71f, h * 0.45f, w * 0.74f, h * 0.40f, w * 0.76f, h * 0.36f)
            close()
        }
        drawPath(
            path = miniDrop,
            brush = Brush.linearGradient(
                colors = listOf(SinsDropLight, SinsDropDark),
                start = Offset(w * 0.72f, h * 0.36f),
                end = Offset(w * 0.82f, h * 0.60f)
            ),
            style = Fill
        )
    }
}
