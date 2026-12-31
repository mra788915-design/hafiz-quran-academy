package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import kotlinx.coroutines.delay

/**
 * Tactile spring bounce press modifier with optional subtle haptic click feedback.
 * Safe for every card, pill, and banner to make taps feel crisp and responsive.
 */
fun Modifier.premiumBounceClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    rippleColor: Color = GoldChampagne,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hapticFeedback = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "premium_bounce_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(color = rippleColor),
            onClick = {
                if (haptic) {
                    runCatching { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                onClick()
            }
        )
}

/**
 * Smooth entrance animation combining fade + slight vertical glide.
 * Staggered via [delayMillis] with zero ongoing frame overhead once settled.
 */
@Composable
fun PremiumEntranceContainer(
    delayMillis: Int = 0,
    offsetYPx: Float = 26f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "entrance_alpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else offsetYPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "entrance_ty"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        }
    ) {
        content()
    }
}

/**
 * Thin horizontal champagne-gold hairline gradient rule used under headers and cards.
 */
@Composable
fun PremiumGoldAccentRule(
    height: Dp = 1.5.dp,
    alpha: Float = 0.65f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        GoldChampagne.copy(alpha = alpha),
                        AmberCounterGlow.copy(alpha = (alpha + 0.15f).coerceAtMost(1f)),
                        GoldChampagne.copy(alpha = alpha),
                        Color.Transparent
                    )
                )
            )
    )
}

/**
 * Ultra-lightweight diagonal gold specular sheen overlay for hero banners.
 * Pure Canvas draw pass (no layout thrash, GPU-friendly).
 */
@Composable
fun PremiumShimmerSheenOverlay(
    tint: Color = Color.White,
    maxAlpha: Float = 0.14f,
    durationMillis: Int = 3400,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sheen_overlay")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_progress"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bandW = w * 0.28f
        val startX = progress * w
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    tint.copy(alpha = maxAlpha),
                    Color.Transparent
                ),
                start = Offset(startX - bandW, 0f),
                end = Offset(startX + bandW, h)
            ),
            size = size
        )
    }
}

/**
 * Frosted glass badge chip for featured hero headers and stats.
 */
@Composable
fun PremiumGlassBadge(
    text: String,
    accentColor: Color = GoldChampagne,
    shape: Shape = RoundedCornerShape(999.dp),
    modifier: Modifier = Modifier
) {
    Surface(
        shape = shape,
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            ),
            color = accentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Editorial bilingual section heading pairing English title with Bold Jameel Noori Nastaleeq Urdu subtitle.
 */
@Composable
fun PremiumSectionHeader(
    titleEn: String,
    titleUr: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(listOf(AmberCounterGlow, accentColor))
                    )
            )
            Column {
                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = titleUr,
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = accentColor
                )
            }
        }
        trailing?.invoke()
    }
}
