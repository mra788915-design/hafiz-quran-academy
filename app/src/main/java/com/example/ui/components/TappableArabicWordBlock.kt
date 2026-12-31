package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.QuranArabicFontFamily
import com.example.util.ArabicWordReciter
import com.example.util.QuranQari
import com.example.util.tokenizeArabicForRecitation

/**
 * Compact Male Qari selector bar shared across Quran readers (Portal & Live Classroom).
 */
@Composable
fun QuranQariSelectorStrip(
    reciter: ArabicWordReciter,
    darkSurface: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.RecordVoiceOver,
            contentDescription = "Select Male Qari",
            tint = if (darkSurface) GoldChampagne else EmeraldPrimary,
            modifier = Modifier.size(16.dp)
        )
        QuranQari.entries.forEach { qari ->
            val selected = reciter.selectedQari == qari
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    selected && darkSurface -> GoldChampagne
                    selected -> EmeraldPrimary
                    darkSurface -> Color(0xFF0E2C22)
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        selected -> GoldChampagne
                        darkSurface -> Color(0xFF1B4D3E)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { reciter.selectQari(qari) }
                    .testTag("qari_chip_${qari.id}")
            ) {
                Text(
                    text = "${qari.shortLabel} • ${qari.styleBadge}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        selected && darkSurface -> EmeraldDeep
                        selected -> Color.White
                        darkSurface -> Color(0xFFD1FAE5)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * Renders authentic KFGQPC Uthmanic HAFS Arabic text as individually clickable words (`Talaffuz by Talaffuz`)
 * arranged strictly Right-to-Left inside [FlowRow], plus Male Qari Word-by-Word and Full Ayah Qirat controls.
 * Note: Glyphs intentionally use FontWeight.Normal so Uthmanic Hafs tashkeel/harakat remain razor-sharp.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TappableArabicWordBlock(
    arabicText: String,
    sequenceId: String,
    reciter: ArabicWordReciter,
    arabicFontSizeSp: Int,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = true,
    textColor: Color = Color(0xFFFDE68A),
    ornamentColor: Color = GoldChampagne,
    showControlsRow: Boolean = true,
    surahNumber: Int = 0,
    ayahNumber: Int = 0,
    wordAudioUrls: List<String> = emptyList(),
    onPlayFullAyahQirat: (() -> Unit)? = null,
    isFullAyahPlaying: Boolean = false
) {
    val tokens = remember(arabicText) { tokenizeArabicForRecitation(arabicText) }
    val recitableWords = remember(tokens) {
        tokens.filter { it.isRecitableWord }.map { it.displayText }
    }
    val isPlayingSequence = reciter.activeSequenceId == sequenceId
    val isPlayingPhrase = reciter.activePhraseId == sequenceId
    val isQuranAyah = surahNumber > 0 && ayahNumber > 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showControlsRow && recitableWords.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (darkSurface) Color(0xFFA7F3D0) else EmeraldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isQuranAyah) {
                            "Tap word for Male Qari Tajweed"
                        } else {
                            "Tap word for Male Talaffuz"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (darkSurface) Color(0xFFA7F3D0).copy(alpha = 0.85f) else Color(0xFF065F46)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onPlayFullAyahQirat != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isFullAyahPlaying) Color(0xFFDC2626) else GoldChampagne,
                            border = BorderStroke(1.dp, GoldChampagne),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onPlayFullAyahQirat() }
                                .testTag("ayah_qirat_play_$sequenceId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullAyahPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isFullAyahPlaying) "Stop Qirat" else "Play Qirat",
                                    tint = if (isFullAyahPlaying) Color.White else EmeraldDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isFullAyahPlaying) "Stop" else "Qirat",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isFullAyahPlaying) Color.White else EmeraldDeep
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPlayingPhrase) Color(0xFFDC2626) else GoldChampagne,
                            border = BorderStroke(1.dp, GoldChampagne),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { reciter.reciteFullArabicText(sequenceId, arabicText) }
                                .testTag("phrase_recite_play_$sequenceId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingPhrase) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingPhrase) "Stop Recite" else "Recite Dua",
                                    tint = if (isPlayingPhrase) Color.White else EmeraldDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isPlayingPhrase) "Stop" else "Recite",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPlayingPhrase) Color.White else EmeraldDeep
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPlayingSequence) Color(0xFFDC2626) else EmeraldPrimary,
                        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (isQuranAyah) {
                                    reciter.reciteQuranAyahWordByWord(
                                        sequenceId = sequenceId,
                                        words = recitableWords,
                                        surahNumber = surahNumber,
                                        ayahNumber = ayahNumber,
                                        wordAudioUrls = wordAudioUrls,
                                        keyPrefix = sequenceId
                                    )
                                } else {
                                    reciter.reciteWordsSequentially(
                                        sequenceId = sequenceId,
                                        words = recitableWords,
                                        keyPrefix = sequenceId
                                    )
                                }
                            }
                            .testTag("word_by_word_play_$sequenceId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingSequence) Icons.Default.Stop else Icons.Default.GraphicEq,
                                contentDescription = if (isPlayingSequence) "Stop Word Recitation" else "Recite Word by Word",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isPlayingSequence) "Stop" else "Word-by-Word",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var recitableIdx = 0
                tokens.forEachIndexed { tokenIdx, token ->
                    if (token.isRecitableWord) {
                        val currentWordIdx = recitableIdx
                        val wordKey = "${sequenceId}_w_$currentWordIdx"
                        recitableIdx++
                        val isActive = reciter.activeWordKey == wordKey
                        val activeBg = if (darkSurface) {
                            GoldChampagne.copy(alpha = 0.28f)
                        } else {
                            EmeraldPrimary.copy(alpha = 0.16f)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(activeBg)
                                            .border(1.dp, GoldChampagne, RoundedCornerShape(8.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (isQuranAyah) {
                                        reciter.speakQuranWord(
                                            rawArabicToken = token.displayText,
                                            wordKey = wordKey,
                                            surahNumber = surahNumber,
                                            ayahNumber = ayahNumber,
                                            wordIndex1Based = currentWordIdx + 1,
                                            explicitAudioUrl = wordAudioUrls.getOrNull(currentWordIdx)
                                        )
                                    } else {
                                        reciter.speakWord(token.displayText, wordKey)
                                    }
                                }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("arabic_word_${sequenceId}_$tokenIdx")
                        ) {
                            Text(
                                text = token.displayText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = QuranArabicFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = arabicFontSizeSp.sp,
                                    lineHeight = (arabicFontSizeSp * 1.88f).sp,
                                    letterSpacing = 0.sp
                                ),
                                color = if (isActive) Color.White else textColor
                            )
                        }
                    } else {
                        Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)) {
                            Text(
                                text = token.displayText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = QuranArabicFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = arabicFontSizeSp.sp,
                                    lineHeight = (arabicFontSizeSp * 1.88f).sp,
                                    letterSpacing = 0.sp
                                ),
                                color = ornamentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
