package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberPromoStart
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.formatBilingualUrduText

/**
 * Clean modern welcome banner inspired by bright academic dashboard cards:
 * greeting header, interactive context pill, concise sub-line, and crisp Canvas emblem artwork.
 */
@Composable
fun PortalWelcomeBanner(
    greetingName: String,
    contextPillLabel: String,
    subtitle: String,
    gradientColors: List<Color> = if (com.example.ui.theme.LocalIsDarkTheme.current) {
        listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF136F6B))
    } else {
        listOf(
            com.example.ui.theme.LightEmeraldHeroStart,
            com.example.ui.theme.LightEmeraldHeroEnd,
            com.example.ui.theme.LightEmeraldHeroAccent
        )
    },
    onContextPillClick: (() -> Unit)? = null,
    contextPillTag: String? = null,
    trailingActionContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.25f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = gradientColors))
        ) {
            // Subtle decorative academy shapes on right side (lightweight, zero animation overhead)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = AmberPromoStart.copy(alpha = 0.14f),
                    radius = h * 0.78f,
                    center = Offset(w * 0.94f, h * 0.18f)
                )
                drawCircle(
                    color = GoldChampagne.copy(alpha = 0.22f),
                    radius = 18.dp.toPx(),
                    center = Offset(w * 0.74f, h * 0.26f)
                )
                drawCircle(
                    color = AmberPromoStart.copy(alpha = 0.85f),
                    radius = 8.dp.toPx(),
                    center = Offset(w * 0.79f, h * 0.78f)
                )
                // Mini stylized open Mushaf / tablet motif
                val cardTopLeft = Offset(w * 0.79f, h * 0.28f)
                val cardSize = Size(54.dp.toPx(), 38.dp.toPx())
                drawRoundRect(
                    color = Color(0xFF2DD4BF).copy(alpha = 0.85f),
                    topLeft = cardTopLeft,
                    size = cardSize,
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = cardTopLeft,
                    size = cardSize,
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                // Crescent arc inside motif
                val arcPath = Path().apply {
                    moveTo(w * 0.82f, h * 0.56f)
                    lineTo(w * 0.87f, h * 0.39f)
                    lineTo(w * 0.92f, h * 0.56f)
                    close()
                }
                drawPath(arcPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.5.dp.toPx()))
            }

            // Ultra-lightweight diagonal gold specular sheen
            PremiumShimmerSheenOverlay(
                tint = GoldChampagne,
                maxAlpha = 0.10f,
                durationMillis = 4400,
                modifier = Modifier.matchParentSize()
            )
            PremiumGoldAccentRule(
                height = 1.6.dp,
                alpha = 0.6f,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Assalamu Alaikum, $greetingName",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.78f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .then(
                                if (onContextPillClick != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onContextPillClick)
                                } else {
                                    Modifier
                                }
                            )
                            .then(if (contextPillTag != null) Modifier.testTag(contextPillTag) else Modifier)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = contextPillLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = gradientColors.first(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (onContextPillClick != null) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Switch",
                                    tint = gradientColors.first(),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (trailingActionContent != null) {
                        trailingActionContent()
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Crisp 2-Column Pastel-Halo Icon Module Card inspired by modern education portals:
 * Soft pastel outer halo ring + bright solid inner icon circle + centered title + optional badge.
 */
@Composable
fun PortalMenuGridCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    showLiveDot: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .premiumBounceClickable(
                pressedScale = 0.95f,
                haptic = true,
                rippleColor = accentColor,
                onClick = onClick
            ),
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) DeepTealCard else Color.White,
        tonalElevation = 2.dp,
        shadowElevation = if (isDark) 3.dp else 4.dp,
        border = BorderStroke(
            1.1.dp,
            if (isDark) accentColor.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.18f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 15.dp)
        ) {
            if (showLiveDot || !badgeText.isNullOrBlank()) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showLiveDot) {
                        LivePulsingDot(color = Color(0xFFDC2626), size = 6.dp)
                    }
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.15f),
                            border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                // Dual-layer glowing radial halo ring
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.28f),
                                    accentColor.copy(alpha = 0.08f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Inner Vibrant Solid Icon Circle with subtle specular highlight
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.92f),
                                        accentColor
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.65f))
                )
            }
        }
    }
}

/**
 * Compact Back Header used when inside any module sub-screen opened from the 2-column portal grid.
 */
@Composable
fun PortalSubScreenBackBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        shadowElevation = 5.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        if (com.example.ui.theme.LocalIsDarkTheme.current) {
                            listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF136F6B))
                        } else {
                            listOf(
                                com.example.ui.theme.LightEmeraldHeroStart,
                                com.example.ui.theme.LightEmeraldHeroEnd,
                                com.example.ui.theme.LightEmeraldHeroAccent
                            )
                        }
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_subscreen_back_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Portal Home",
                            tint = GoldChampagne,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatBilingualUrduText(title, urduSizeMultiplier = 1.22f),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 26.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = formatBilingualUrduText(subtitle, urduSizeMultiplier = 1.14f),
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 19.sp),
                            color = GoldChampagne.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            PremiumGoldAccentRule(
                height = 1.5.dp,
                alpha = 0.55f,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
