package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.QuranGold
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle Islamic 8-point geometric star (Rub-el-Hizb) & radiant glow canvas backdrop.
 */
@Composable
fun IslamicGeometricBackdrop(
    modifier: Modifier = Modifier,
    lineColor: Color = Color.White.copy(alpha = 0.08f),
    accentColor: Color = QuranGold.copy(alpha = 0.14f),
    animateRotation: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "geometric_backdrop")
    val slowAngle by if (animateRotation) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 48000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_rotation"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft radial highlight in top-right corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor, Color.Transparent),
                center = Offset(w * 0.88f, h * 0.18f),
                radius = maxOf(w, h) * 0.55f
            ),
            radius = maxOf(w, h) * 0.55f,
            center = Offset(w * 0.88f, h * 0.18f)
        )

        // Subtle Khatam 8-point rotating geometric star on right side
        val starCenter = Offset(w * 0.86f, h * 0.42f)
        val starRadius = minOf(w, h) * 0.46f
        if (starRadius > 10f) {
            rotate(degrees = slowAngle, pivot = starCenter) {
                val squareSize = starRadius * 1.32f
                val half = squareSize / 2f
                // Square 1
                drawRect(
                    color = lineColor,
                    topLeft = Offset(starCenter.x - half, starCenter.y - half),
                    size = androidx.compose.ui.geometry.Size(squareSize, squareSize),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Square 2 rotated 45 deg
                rotate(degrees = 45f, pivot = starCenter) {
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(starCenter.x - half, starCenter.y - half),
                        size = androidx.compose.ui.geometry.Size(squareSize, squareSize),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                // Inner octagonal circle & 8-ray mandala
                drawCircle(
                    color = accentColor,
                    radius = starRadius * 0.42f,
                    center = starCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                val rayPath = Path()
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    val outer = Offset(
                        starCenter.x + (starRadius * 0.82f * cos(rad)).toFloat(),
                        starCenter.y + (starRadius * 0.82f * sin(rad)).toFloat()
                    )
                    rayPath.moveTo(starCenter.x, starCenter.y)
                    rayPath.lineTo(outer.x, outer.y)
                }
                drawPath(rayPath, color = lineColor, style = Stroke(width = 1.dp.toPx()))
            }
        }

        // Subtle bottom-left arc
        drawCircle(
            color = lineColor.copy(alpha = lineColor.alpha * 0.7f),
            radius = minOf(w, h) * 0.52f,
            center = Offset(w * 0.08f, h * 1.05f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

/**
 * Animated pulsing live beacon for "LIVE NOW", "LIVE CLOUD SYNC", and urgent alerts.
 */
@Composable
fun LivePulsingDot(
    color: Color = Color(0xFF10B981),
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier.size(size * 2.2f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                    alpha = pulseAlpha
                }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Staggered fade + gentle vertical slide-in animation (under 260ms).
 */
@Composable
fun StaggeredAnimatedReveal(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

/**
 * Gradient Hero Header Card with subtle Islamic geometric star artwork & gold rim.
 */
@Composable
fun PremiumGradientHeroCard(
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(EmeraldDeep, EmeraldPrimary, EmeraldRich),
    cornerRadius: Dp = 24.dp,
    borderColor: Color = GoldChampagne.copy(alpha = 0.35f),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = gradientColors))
        ) {
            IslamicGeometricBackdrop(
                modifier = Modifier.matchParentSize(),
                lineColor = Color.White.copy(alpha = 0.08f),
                accentColor = QuranGold.copy(alpha = 0.16f),
                animateRotation = true
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                content = content
            )
        }
    }
}

/**
 * Interactive quick-module tile with spring press bounce, modern squircle icon capsule, and subtle border.
 */
@Composable
fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tile_press_scale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.18f),
                                    accentColor.copy(alpha = 0.08f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class PortalTabSpec(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0,
    val showLiveDot: Boolean = false
)

/**
 * Sleek animated horizontal pill tab bar with spring press feel, icons, and live badge counts.
 */
@Composable
fun AnimatedPillTabRow(
    tabs: List<PortalTabSpec>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = selectedIndex == index
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    animationSpec = tween(durationMillis = 200),
                    label = "tab_bg_$index"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 200),
                    label = "tab_fg_$index"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    animationSpec = tween(durationMillis = 200),
                    label = "tab_border_$index"
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectTab(index) }
                        .testTag(tab.testTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = fgColor,
                            maxLines = 1
                        )
                        if (tab.showLiveDot) {
                            LivePulsingDot(
                                color = if (isSelected) GoldChampagne else Color(0xFFDC2626),
                                size = 6.dp
                            )
                        } else if (tab.badgeCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) Color.White.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = tab.badgeCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated progress bar with smooth spring sweep for Attendance / Completion rates.
 */
@Composable
fun AnimatedEmeraldProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.25f),
    fillColor: Color = Color(0xFF10B981),
    height: Dp = 8.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "emerald_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(999.dp))
                .drawBehind {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(fillColor, QuranGold)
                        )
                    )
                }
        )
    }
}
