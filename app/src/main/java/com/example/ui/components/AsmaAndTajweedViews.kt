package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.util.AsmaUlHusnaRepository
import com.example.util.rememberArabicWordReciter

/**
 * Interactive 99 Names of Allah (Asma-ul-Husna) screen with Uthmanic Arabic calligraphy,
 * Bold Jameel Noori Nastaleeq Urdu meanings, search, and Male Arabic Talaffuz recitation.
 */
@Composable
fun AsmaUlHusnaScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reciter = rememberArabicWordReciter()
    var searchQuery by remember { mutableStateOf("") }
    var showTajweedGuide by remember { mutableStateOf(false) }

    val filteredNames = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) AsmaUlHusnaRepository.ALL_99_NAMES
        else AsmaUlHusnaRepository.ALL_99_NAMES.filter { entry ->
            entry.number.toString() == q ||
                entry.transliteration.contains(q, ignoreCase = true) ||
                entry.englishMeaning.contains(q, ignoreCase = true) ||
                entry.urduMeaning.contains(q) ||
                entry.arabic.contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalSubScreenBackBar(
            title = if (showTajweedGuide) "تجوید کے اہم اصول • Tajweed Rules" else "اسماء الحسنیٰ • 99 Names of Allah",
            subtitle = if (showTajweedGuide) "Essential Makharij & Qirat Rules" else "Tap any Name to listen in Male Arabic Talaffuz",
            onBack = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode Switch: 99 Names of Allah vs Tajweed Rules Quick Guide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showTajweedGuide,
                    onClick = { showTajweedGuide = false },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = "اسماء الحسنیٰ (99)",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("asma_tab_names")
                )
                FilterChip(
                    selected = showTajweedGuide,
                    onClick = { showTajweedGuide = true },
                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = "تجوید قواعد (6)",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("asma_tab_tajweed")
                )
            }

            if (!showTajweedGuide) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, Urdu, English or #1–99...", fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asma_search_input")
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredNames, key = { it.number }) { item ->
                        val phraseId = "asma_${item.number}"
                        val isPlaying = reciter.activePhraseId == phraseId || reciter.activeWordKey == phraseId
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = if (isPlaying) 3.dp else 1.dp,
                            border = BorderStroke(
                                width = if (isPlaying) 1.8.dp else 1.dp,
                                color = if (isPlaying) GoldChampagne else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (isPlaying) reciter.stop()
                                    else reciter.reciteFullArabicText(phraseId, item.arabic)
                                }
                                .testTag("asma_card_${item.number}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${item.number}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldDeep
                                    )
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.transliteration,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.urduMeaning,
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        lineHeight = 27.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.englishMeaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.arabic,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = QuranArabicFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            fontSize = 27.sp,
                                            lineHeight = 42.sp
                                        ),
                                        color = EmeraldDeep
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isPlaying) Color(0xFFDC2626) else GoldChampagne.copy(alpha = 0.25f)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (isPlaying) "Stop" else "Listen ${item.transliteration}",
                                            tint = if (isPlaying) Color.White else EmeraldDeep,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val isDark = LocalIsDarkTheme.current
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(AsmaUlHusnaRepository.TAJWEED_QUICK_RULES, key = { it.id }) { rule ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tajweed_rule_${rule.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = adaptiveSuccessBg(isDark)
                                ) {
                                    Text(
                                        text = rule.category.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = adaptiveSuccessFg(isDark),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = rule.titleEnglish,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rule.titleUrdu,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    lineHeight = 29.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF06231A),
                                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = rule.arabicExample,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = QuranArabicFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            fontSize = 24.sp,
                                            lineHeight = 42.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        color = GoldChampagne,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    )
                                }
                                Text(
                                    text = rule.explanationUrdu,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 17.sp,
                                    lineHeight = 28.sp,
                                    textAlign = TextAlign.End,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = rule.explanationEnglish,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
