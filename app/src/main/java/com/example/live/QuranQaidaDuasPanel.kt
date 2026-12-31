package com.example.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.ClassroomParticipant
import com.example.data.models.ClassroomRecitationMode
import com.example.data.models.ClassroomRoomState
import com.example.data.models.OnlineClassSession
import com.example.ui.components.TappableArabicWordBlock
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.QuranArabicFontFamily
import com.example.util.ArabicWordReciter
import com.example.util.rememberArabicWordReciter

private val PanelCardBg = Color(0xFF0E2C22)
private val PanelBorder = Color(0xFF1B4D3E)
private val PanelSubtle = Color(0xFFA7F3D0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranQaidaDuasPanel(
    session: OnlineClassSession,
    roomState: ClassroomRoomState?,
    participants: List<ClassroomParticipant>,
    isHost: Boolean,
    reciter: ArabicWordReciter = rememberArabicWordReciter(),
    onSyncSabaq: (mode: ClassroomRecitationMode, title: String, focusText: String) -> Unit,
    onOpenCustomEditor: () -> Unit,
    onSelectActiveSpeaker: (ClassroomParticipant) -> Unit
) {
    var activeSection by remember { mutableStateOf(CurriculumSection.QURAN) }
    var translationMode by remember { mutableStateOf(TranslationMode.ARABIC_URDU_ENGLISH) }
    var arabicFontSizeSp by remember { mutableIntStateOf(24) }
    var showSyncedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Collapsible Live Class Synced Sabaq Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PanelCardBg,
            border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSyncedBanner = !showSyncedBanner },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE CLASS SABAQ • ${(roomState?.recitationMode ?: ClassroomRecitationMode.SABAQ).displayLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = GoldChampagne,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = roomState?.sabaqTitle?.ifBlank { session.title } ?: session.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isHost) {
                            IconButton(
                                onClick = onOpenCustomEditor,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("edit_sabaq_spotlight_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Live Sabaq", tint = GoldChampagne, modifier = Modifier.size(18.dp))
                            }
                        }
                        Icon(
                            imageVector = if (showSyncedBanner) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Live Sabaq Details",
                            tint = PanelSubtle
                        )
                    }
                }

                AnimatedVisibility(visible = showSyncedBanner) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, PanelBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(10.dp)) {
                                TappableArabicWordBlock(
                                    arabicText = roomState?.sabaqFocusText?.ifBlank {
                                        "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                                    } ?: "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                    sequenceId = "live_sabaq_banner",
                                    reciter = reciter,
                                    arabicFontSizeSp = 21,
                                    darkSurface = true
                                )
                            }
                        }
                        if (!roomState?.activeSpeakerName.isNullOrBlank()) {
                            Text(
                                text = "Currently Reciting: ${roomState?.activeSpeakerName}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF34D399)
                            )
                        }
                        if (isHost && participants.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                participants.forEach { p ->
                                    FilterChip(
                                        selected = roomState?.activeSpeakerUid == p.uid,
                                        onClick = { onSelectActiveSpeaker(p) },
                                        label = { Text("Reciter: ${p.displayName}", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Primary Curriculum Switcher: Complete Quran | Madni Qaida | Namaz & Duas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CurriculumSection.entries.forEach { sec ->
                val selected = activeSection == sec
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) EmeraldPrimary else PanelCardBg,
                    border = BorderStroke(1.dp, if (selected) GoldChampagne else PanelBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            reciter.stop()
                            activeSection = sec
                        }
                        .testTag("curriculum_section_${sec.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when (sec) {
                                CurriculumSection.QURAN -> Icons.Default.MenuBook
                                CurriculumSection.MADNI_QAIDA -> Icons.Default.Abc
                                CurriculumSection.NAMAZ_DUAS -> Icons.Default.Mosque
                            },
                            contentDescription = null,
                            tint = if (selected) GoldChampagne else PanelSubtle,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sec.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Translation & Font Size Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TranslationMode.entries.forEach { mode ->
                    val selected = translationMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { translationMode = mode },
                        label = { Text(mode.label, fontSize = 10.sp) },
                        modifier = Modifier.height(30.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { if (arabicFontSizeSp > 18) arabicFontSizeSp -= 2 },
                    modifier = Modifier.size(30.dp)
                ) {
                    Text("A-", color = GoldChampagne, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                IconButton(
                    onClick = { if (arabicFontSizeSp < 38) arabicFontSizeSp += 2 },
                    modifier = Modifier.size(30.dp)
                ) {
                    Text("A+", color = GoldChampagne, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Active Curriculum Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeSection) {
                CurriculumSection.QURAN -> QuranReaderSection(
                    translationMode = translationMode,
                    arabicFontSizeSp = arabicFontSizeSp,
                    isHost = isHost,
                    onSyncSabaq = onSyncSabaq,
                    reciter = reciter
                )

                CurriculumSection.MADNI_QAIDA -> MadniQaidaSection(
                    translationMode = translationMode,
                    arabicFontSizeSp = arabicFontSizeSp,
                    isHost = isHost,
                    reciter = reciter,
                    onSyncSabaq = onSyncSabaq
                )

                CurriculumSection.NAMAZ_DUAS -> NamazAndDuasSection(
                    translationMode = translationMode,
                    arabicFontSizeSp = arabicFontSizeSp,
                    isHost = isHost,
                    reciter = reciter,
                    onSyncSabaq = onSyncSabaq
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MadniQaidaSection(
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    isHost: Boolean,
    reciter: ArabicWordReciter,
    onSyncSabaq: (mode: ClassroomRecitationMode, title: String, focusText: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLesson by remember { mutableStateOf(COMPLETE_MADNI_QAIDA_LESSONS.first()) }
    var highlightedDrill by remember { mutableStateOf<String?>(null) }

    val filteredLessons = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) COMPLETE_MADNI_QAIDA_LESSONS
        else COMPLETE_MADNI_QAIDA_LESSONS.filter {
            it.lessonNumber.toString() == q ||
                it.titleEnglish.contains(q, ignoreCase = true) ||
                it.titleUrdu.contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Madni Qaida Lesson 1–22 (e.g. Qalqalah, Madd, Waqf)...", color = PanelSubtle, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldChampagne) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = GoldChampagne,
                unfocusedBorderColor = PanelBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qaida_search_input")
        )

        // Horizontal Lesson Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filteredLessons.forEach { lesson ->
                val isSelected = selectedLesson.lessonNumber == lesson.lessonNumber
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedLesson = lesson
                        highlightedDrill = null
                    },
                    label = { Text("L${lesson.lessonNumber}: ${lesson.titleEnglish.substringBefore(" (")}", fontSize = 11.sp) }
                )
            }
        }

        // Active Lesson Card + Drills
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            item(key = "qaida_lesson_${selectedLesson.lessonNumber}") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PanelCardBg,
                    border = BorderStroke(1.5.dp, GoldChampagne.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedLesson.titleEnglish,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = selectedLesson.titleUrdu,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        lineHeight = 30.sp
                                    ),
                                    color = GoldChampagne
                                )
                            }
                            if (isHost) {
                                FilledTonalButton(
                                    onClick = {
                                        val focus = highlightedDrill?.let {
                                            "$it\n${selectedLesson.tajweedSummaryUrdu}"
                                        } ?: "${selectedLesson.drills.take(8).joinToString("  •  ")}\n${selectedLesson.tajweedSummaryUrdu}"
                                        onSyncSabaq(
                                            ClassroomRecitationMode.QAIDA,
                                            "Madni Qaida • ${selectedLesson.titleEnglish}",
                                            focus
                                        )
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync Lesson", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (translationMode != TranslationMode.ARABIC_ONLY) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, PanelBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_URDU) {
                                        Text(
                                            text = selectedLesson.tajweedSummaryUrdu,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 18.sp,
                                                lineHeight = 30.sp,
                                                textAlign = TextAlign.End
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_ENGLISH) {
                                        Text(
                                            text = selectedLesson.tajweedSummaryEnglish,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PanelSubtle
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHost) "Tap any Arabic tile for Talaffuz & live sync:" else "Tap any tile to hear Arabic pronunciation:",
                                style = MaterialTheme.typography.labelSmall,
                                color = PanelSubtle,
                                modifier = Modifier.weight(1f)
                            )
                            val lessonSeqId = "live_qaida_${selectedLesson.lessonNumber}"
                            val isRecitingLesson = reciter.activeSequenceId == lessonSeqId
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isRecitingLesson) Color(0xFFDC2626) else EmeraldPrimary,
                                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        reciter.reciteWordsSequentially(
                                            sequenceId = lessonSeqId,
                                            words = selectedLesson.drills,
                                            keyPrefix = lessonSeqId
                                        )
                                    }
                                    .testTag("live_qaida_recite_all_${selectedLesson.lessonNumber}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecitingLesson) Icons.Default.Stop else Icons.Default.GraphicEq,
                                        contentDescription = "Recite Lesson",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isRecitingLesson) "Stop" else "Recite All",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedLesson.drills.forEachIndexed { idx, drill ->
                                val tileKey = "live_qaida_${selectedLesson.lessonNumber}_w_$idx"
                                val isHighlighted = highlightedDrill == drill || reciter.activeWordKey == tileKey
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isHighlighted) EmeraldPrimary else Color(0xFF071E16),
                                    border = BorderStroke(
                                        width = if (isHighlighted) 2.dp else 1.dp,
                                        color = if (isHighlighted) GoldChampagne else PanelBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            highlightedDrill = drill
                                            reciter.speakQaidaTile(drill, tileKey)
                                            if (isHost) {
                                                onSyncSabaq(
                                                    ClassroomRecitationMode.QAIDA,
                                                    "Madni Qaida Lesson ${selectedLesson.lessonNumber}",
                                                    "$drill\n${selectedLesson.tajweedSummaryUrdu}"
                                                )
                                            }
                                        }
                                ) {
                                    Text(
                                        text = drill,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = QuranArabicFontFamily,
                                            fontSize = arabicFontSizeSp.sp,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp
                                        ),
                                        color = if (isHighlighted) Color.White else Color(0xFFFDE68A),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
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

@Composable
private fun NamazAndDuasSection(
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    isHost: Boolean,
    reciter: ArabicWordReciter,
    onSyncSabaq: (mode: ClassroomRecitationMode, title: String, focusText: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<NamazDuaCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredItems = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        COMPLETE_NAMAZ_AND_DUAS_DATA.filter { item ->
            val catMatch = selectedCategory == null || item.category == selectedCategory
            val qMatch = q.isEmpty() ||
                item.titleEnglish.contains(q, ignoreCase = true) ||
                item.titleUrdu.contains(q) ||
                item.englishTranslation.contains(q, ignoreCase = true) ||
                item.urduTranslation.contains(q)
            catMatch && qMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All (${COMPLETE_NAMAZ_AND_DUAS_DATA.size})", fontSize = 11.sp) }
            )
            NamazDuaCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label, fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Namaz, Kalima, or Masnoon Dua (e.g. Sleeping, Durood, Wudu)...", color = PanelSubtle, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldChampagne) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = GoldChampagne,
                unfocusedBorderColor = PanelBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("namaz_duas_search_input")
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(filteredItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PanelCardBg,
                    border = BorderStroke(1.dp, PanelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.category.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoldChampagne
                                )
                                Text(
                                    text = item.titleEnglish,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = item.titleUrdu,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        lineHeight = 29.sp
                                    ),
                                    color = PanelSubtle
                                )
                            }
                            if (isHost) {
                                TextButton(
                                    onClick = {
                                        onSyncSabaq(
                                            ClassroomRecitationMode.NAMAZ_DUA,
                                            item.titleEnglish,
                                            "${item.arabicText}\n${item.urduTranslation}"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Default.Cast, contentDescription = null, tint = GoldChampagne, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync", fontSize = 11.sp, color = GoldChampagne)
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, PanelBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(12.dp)) {
                                TappableArabicWordBlock(
                                    arabicText = item.arabicText,
                                    sequenceId = "live_dua_${item.id}",
                                    reciter = reciter,
                                    arabicFontSizeSp = arabicFontSizeSp,
                                    darkSurface = true
                                )
                            }
                        }

                        if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_URDU) {
                            Text(
                                text = item.urduTranslation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 18.sp,
                                    lineHeight = 31.sp,
                                    textAlign = TextAlign.End
                                ),
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_ENGLISH) {
                            Text(
                                text = item.englishTranslation,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = PanelSubtle
                            )
                        }

                        if (item.referenceNote.isNotBlank()) {
                            Text(
                                text = "Note: ${item.referenceNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD)
                            )
                        }
                    }
                }
            }
        }
    }
}
