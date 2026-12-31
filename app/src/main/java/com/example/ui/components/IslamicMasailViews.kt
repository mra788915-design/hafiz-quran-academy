package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.util.IslamicMasailRepository
import com.example.util.MasailCategory
import com.example.util.MasailEntry

@Composable
fun IslamicMasailScreen(
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    var selectedCategory by remember { mutableStateOf<MasailCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    val filteredCategories = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) IslamicMasailRepository.CATEGORIES
        else IslamicMasailRepository.CATEGORIES.filter { cat ->
            cat.titleEn.lowercase().contains(q) ||
                cat.titleUr.contains(q) ||
                cat.subtitleEn.lowercase().contains(q) ||
                cat.items.any {
                    it.titleEn.lowercase().contains(q) ||
                        it.titleUr.contains(q) ||
                        it.summaryUr.contains(q) ||
                        it.summaryEn.lowercase().contains(q)
                }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (selectedCategory != null) {
            PortalSubScreenBackBar(
                title = "${selectedCategory!!.titleEn} • ${selectedCategory!!.titleUr}",
                subtitle = selectedCategory!!.subtitleEn,
                onBack = { selectedCategory = null }
            )
        } else if (onBackClick != null) {
            PortalSubScreenBackBar(
                title = "Islamic Masail ka Hal • اسلامی مسائل",
                subtitle = "Authentic Daily Fiqh Guide in Urdu & English",
                onBack = onBackClick
            )
        }

        AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
            label = "masail_nav"
        ) { activeCat ->
            if (activeCat == null) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search Masail (e.g. Wuzu, Ghusl, Namaz, Zakat)...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("masail_search_input")
                        )
                    }

                    // Bold Banner Cards Inspired by the User's Attached Masail Screenshot
                    items(filteredCategories, key = { it.id }) { cat ->
                        MasailCategoryBannerCard(
                            category = cat,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("masail_cat_${cat.id}")
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = adaptiveInfoBg(isDark),
                            border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = adaptiveInfoFg(isDark),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Educational guide covering core Islamic rulings. For complex or personal fatwa situations, always consult a qualified local Mufti or Islamic scholar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = adaptiveInfoFg(isDark)
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(activeCat.accentHex), Color(activeCat.accentEndHex))
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = masailIconFor(activeCat.iconKey),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeCat.titleUr,
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 24.sp,
                                            lineHeight = 36.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${activeCat.titleEn} • ${activeCat.items.size} Rulings",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = GoldChampagne
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(activeCat.items, key = { it.id }) { item ->
                        MasailRulingDetailCard(
                            entry = item,
                            onShare = {
                                val text = buildString {
                                    appendLine(item.titleEn)
                                    appendLine(item.titleUr)
                                    appendLine()
                                    if (item.arabicRef.isNotBlank()) {
                                        appendLine(item.arabicRef)
                                        appendLine()
                                    }
                                    appendLine(item.summaryUr)
                                    appendLine(item.summaryEn)
                                    if (item.sourceRef.isNotBlank()) {
                                        appendLine("Reference: ${item.sourceRef}")
                                    }
                                    append("\n— Shared via Hafiz Quran Academy")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Islamic Masala"))
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MasailCategoryBannerCard(
    category: MasailCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .premiumBounceClickable(
                pressedScale = 0.96f,
                haptic = true,
                rippleColor = GoldChampagne,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.28f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(category.accentHex), Color(category.accentEndHex))
                    )
                )
        ) {
            PremiumShimmerSheenOverlay(
                tint = Color.White,
                maxAlpha = 0.09f,
                durationMillis = 4800,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = masailIconFor(category.iconKey),
                            contentDescription = category.titleEn,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = category.titleEn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = category.titleUr,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 30.sp,
                        color = GoldChampagne
                    )
                    Text(
                        text = "${category.subtitleEn} • ${category.items.size} items",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            }
        }
    }
}

@Composable
private fun MasailRulingDetailCard(
    entry: MasailEntry,
    onShare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.titleEn,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.titleUr,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 30.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Masala",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (entry.arabicRef.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.arabicRef,
                        fontFamily = QuranArabicFontFamily,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontSize = 22.sp,
                        lineHeight = 40.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Text(
                text = entry.summaryUr,
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.5.sp,
                lineHeight = 29.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = entry.summaryEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (entry.sourceRef.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Reference: ${entry.sourceRef}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun masailIconFor(key: String): ImageVector = when (key) {
    "allah" -> Icons.Default.AutoAwesome
    "water" -> Icons.Default.WaterDrop
    "shower" -> Icons.Default.CleanHands
    "sparkles" -> Icons.Default.Landscape
    "mosque" -> Icons.Default.Mosque
    "moon" -> Icons.Default.NightsStay
    "heart" -> Icons.Default.VolunteerActivism
    "kaaba" -> Icons.Default.Explore
    "family" -> Icons.Default.FamilyRestroom
    "star" -> Icons.Default.MenuBook
    "qa" -> Icons.Default.QuestionAnswer
    "check" -> Icons.Default.Verified
    else -> Icons.Default.MenuBook
}
