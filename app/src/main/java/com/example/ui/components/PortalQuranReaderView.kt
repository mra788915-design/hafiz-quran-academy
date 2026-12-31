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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.live.ALL_QURAN_PARAS
import com.example.live.ALL_QURAN_SURAHS
import com.example.live.QuranAyahItem
import com.example.live.QuranParaInfo
import com.example.live.QuranRepository
import com.example.live.QuranSurahInfo
import com.example.live.TranslationMode
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.formatBilingualUrduText
import com.example.ui.theme.formatQuranAyahWithNumber
import com.example.util.ArabicWordReciter
import com.example.util.rememberArabicWordReciter
import kotlinx.coroutines.launch

@Composable
fun PortalQuranReaderView(
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    modifier: Modifier = Modifier,
    reciter: ArabicWordReciter = rememberArabicWordReciter()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { QuranRepository(context.applicationContext) }
    val settings = remember(context) { AppSettingsManager.getInstance(context) }
    val lastReadSurahNum by settings.lastReadSurahNumber.collectAsStateWithLifecycle()
    val lastReadSurahName by settings.lastReadSurahName.collectAsStateWithLifecycle()
    val lastReadAyahNum by settings.lastReadAyahNumber.collectAsStateWithLifecycle()
    val bookmarkedKeys by settings.bookmarkedAyahKeys.collectAsStateWithLifecycle()

    var browseByPara by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSurah by remember { mutableStateOf<QuranSurahInfo?>(null) }
    var selectedPara by remember { mutableStateOf<QuranParaInfo?>(null) }
    var showBookmarkedOnly by remember { mutableStateOf(false) }

    var ayahs by remember { mutableStateOf<List<QuranAyahItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun openSurah(surah: QuranSurahInfo) {
        reciter.stop()
        selectedPara = null
        selectedSurah = surah
        showBookmarkedOnly = false
        settings.saveLastReadQuranPosition(surah.number, surah.englishName, 1)
        isLoading = true
        loadError = null
        scope.launch {
            repo.loadSurah(surah.number)
                .onSuccess {
                    ayahs = it
                    isLoading = false
                }
                .onFailure {
                    ayahs = emptyList()
                    loadError = it.localizedMessage ?: "Unable to load Surah"
                    isLoading = false
                }
        }
    }

    fun openPara(para: QuranParaInfo) {
        reciter.stop()
        selectedSurah = null
        selectedPara = para
        isLoading = true
        loadError = null
        scope.launch {
            repo.loadPara(para.number)
                .onSuccess {
                    ayahs = it
                    isLoading = false
                }
                .onFailure {
                    ayahs = emptyList()
                    loadError = it.localizedMessage ?: "Unable to load Para"
                    isLoading = false
                }
        }
    }

    if (selectedSurah != null || selectedPara != null) {
        val activeSurah = selectedSurah
        val activePara = selectedPara
        val headerTitle = activeSurah?.let { "${it.number}. ${it.englishName} (${it.arabicName})" }
            ?: activePara?.let { "Para ${it.number}: ${it.transliteration} (${it.arabicName})" }
            ?: "Quran Reader"
        val headerSub = activeSurah?.let { "${it.meaning} • ${it.ayahCount} Ayahs • ${it.paraHint}" }
            ?: activePara?.startRef.orEmpty()
        val playAllId = activeSurah?.let { "portal_surah_play_${it.number}" }
            ?: activePara?.let { "portal_para_play_${it.number}" }
            ?: "portal_quran_play"
        val isPlayingAll = reciter.activeSurahPlayId == playAllId

        Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldDeep,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            reciter.stop()
                            selectedSurah = null
                            selectedPara = null
                            ayahs = emptyList()
                            loadError = null
                        },
                        modifier = Modifier.testTag("portal_quran_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Quran Index",
                            tint = GoldChampagne
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = headerSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1FAE5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (ayahs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPlayingAll) Color(0xFFDC2626) else GoldChampagne,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    reciter.playSurahQirat(
                                        surahPlayId = playAllId,
                                        ayahs = ayahs,
                                        keyPrefix = "portal_ayah"
                                    )
                                }
                                .testTag("portal_play_all_qirat_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAll) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingAll) "Stop Qirat" else "Play All Qirat",
                                    tint = if (isPlayingAll) Color.White else EmeraldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isPlayingAll) "Stop" else "Play Qirat",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPlayingAll) Color.White else EmeraldDeep
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranQariSelectorStrip(
                    reciter = reciter,
                    darkSurface = false,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showBookmarkedOnly,
                    onClick = { showBookmarkedOnly = !showBookmarkedOnly },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showBookmarkedOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Filter Bookmarks",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Saved", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("portal_quran_bookmarks_filter")
                )
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Loading Uthmani Quran, Urdu & English Translation...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                loadError != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = loadError ?: "Unable to load.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = {
                                activeSurah?.let { openSurah(it) } ?: activePara?.let { openPara(it) }
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Download")
                            }
                        }
                    }
                }

                else -> {
                    val displayedAyahs = remember(ayahs, showBookmarkedOnly, bookmarkedKeys) {
                        if (!showBookmarkedOnly) ayahs
                        else ayahs.filter { "${it.surahNumber}_${it.numberInSurah}" in bookmarkedKeys }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (!showBookmarkedOnly && activeSurah != null && activeSurah.number != 9 && activeSurah.number != 1) {
                            item(key = "bismillah") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = EmeraldDeep,
                                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = QuranArabicFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            fontSize = (arabicFontSizeSp + 2).sp,
                                            lineHeight = ((arabicFontSizeSp + 2) * 1.88f).sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        color = GoldChampagne,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 14.dp)
                                    )
                                }
                            }
                        }

                        if (showBookmarkedOnly && displayedAyahs.isEmpty()) {
                            item(key = "empty_bookmarks") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No bookmarked Ayahs in this view yet. Tap the bookmark icon on any Ayah to save it.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        items(
                            items = displayedAyahs,
                            key = { "${it.surahNumber}_${it.numberInSurah}" }
                        ) { ayah ->
                            val bmKey = "${ayah.surahNumber}_${ayah.numberInSurah}"
                            PortalQuranAyahCard(
                                ayah = ayah,
                                translationMode = translationMode,
                                arabicFontSizeSp = arabicFontSizeSp,
                                showSurahBadge = activePara != null,
                                isBookmarked = bmKey in bookmarkedKeys,
                                onToggleBookmark = {
                                    settings.toggleAyahBookmark(ayah.surahNumber, ayah.numberInSurah)
                                    settings.saveLastReadQuranPosition(
                                        ayah.surahNumber,
                                        ayah.surahName.ifBlank { activeSurah?.englishName ?: "Surah ${ayah.surahNumber}" },
                                        ayah.numberInSurah
                                    )
                                },
                                reciter = reciter
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val cleanQuery = searchQuery.trim()
    val filteredSurahs = remember(cleanQuery) {
        if (cleanQuery.isEmpty()) ALL_QURAN_SURAHS
        else ALL_QURAN_SURAHS.filter {
            it.number.toString() == cleanQuery ||
                it.englishName.contains(cleanQuery, ignoreCase = true) ||
                it.meaning.contains(cleanQuery, ignoreCase = true) ||
                it.arabicName.contains(cleanQuery) ||
                it.paraHint.contains(cleanQuery, ignoreCase = true)
        }
    }
    val filteredParas = remember(cleanQuery) {
        if (cleanQuery.isEmpty()) ALL_QURAN_PARAS
        else ALL_QURAN_PARAS.filter {
            it.number.toString() == cleanQuery ||
                it.transliteration.contains(cleanQuery, ignoreCase = true) ||
                it.arabicName.contains(cleanQuery) ||
                it.startRef.contains(cleanQuery, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val resumeSurah = remember(lastReadSurahNum) {
            ALL_QURAN_SURAHS.firstOrNull { it.number == lastReadSurahNum }
        }
        if (resumeSurah != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldDeep,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { openSurah(resumeSurah) }
                    .testTag("portal_quran_resume_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Resume Reading",
                            tint = GoldChampagne,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = formatBilingualUrduText("آخری تلاوت جاری رکھیں • Resume Reading", urduSizeMultiplier = 1.2f),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 22.sp
                                ),
                                color = GoldChampagne
                            )
                            Text(
                                text = "${lastReadSurahName.ifBlank { resumeSurah.englishName }} • Ayah $lastReadAyahNum",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GoldChampagne
                    ) {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !browseByPara,
                onClick = { browseByPara = false },
                label = { Text("114 Surahs", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("portal_quran_surahs_chip")
            )
            FilterChip(
                selected = browseByPara,
                onClick = { browseByPara = true },
                label = { Text("30 Paras (Juz)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("portal_quran_paras_chip")
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = if (browseByPara) "Search Para 1–30 (e.g. Amma, 30)..." else "Search Surah 1–114 (e.g. Yasin, 36, Kahf)...",
                    fontSize = 12.sp
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("portal_quran_search_input")
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!browseByPara) {
                items(filteredSurahs, key = { it.number }) { surah ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { openSurah(surah) }
                            .testTag("portal_surah_item_${surah.number}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${surah.number}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = surah.englishName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${surah.meaning} • ${surah.ayahCount} Ayahs • ${surah.paraHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = surah.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = QuranArabicFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp
                                ),
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            } else {
                items(filteredParas, key = { it.number }) { para ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { openPara(para) }
                            .testTag("portal_para_item_${para.number}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(GoldChampagne.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${para.number}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Para ${para.number}: ${para.transliteration}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = para.startRef,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = para.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = QuranArabicFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp
                                ),
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalQuranAyahCard(
    ayah: QuranAyahItem,
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    showSurahBadge: Boolean,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    reciter: ArabicWordReciter
) {
    val ayahKey = "portal_ayah_${ayah.surahNumber}_${ayah.numberInSurah}"
    val isAyahPlaying = reciter.activeAyahKey == ayahKey

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isAyahPlaying) 3.dp else 1.dp,
        border = BorderStroke(
            width = if (isAyahPlaying) 2.dp else 1.dp,
            color = if (isAyahPlaying) GoldChampagne else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isAyahPlaying) GoldChampagne.copy(alpha = 0.25f) else EmeraldPrimary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (showSurahBadge && ayah.surahName.isNotBlank()) {
                                "${ayah.surahName} • Ayah ${ayah.numberInSurah}"
                            } else {
                                "Ayah ${ayah.numberInSurah}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldDeep
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bookmark_ayah_${ayah.surahNumber}_${ayah.numberInSurah}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove Ayah Bookmark" else "Bookmark Ayah",
                        tint = if (isBookmarked) GoldChampagne else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF06231A),
                border = BorderStroke(
                    width = if (isAyahPlaying) 1.5.dp else 1.dp,
                    color = GoldChampagne.copy(alpha = if (isAyahPlaying) 0.9f else 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    TappableArabicWordBlock(
                        arabicText = formatQuranAyahWithNumber(ayah.arabicText, ayah.numberInSurah),
                        sequenceId = ayahKey,
                        reciter = reciter,
                        arabicFontSizeSp = arabicFontSizeSp,
                        darkSurface = true,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.numberInSurah,
                        wordAudioUrls = ayah.wordAudioUrls,
                        onPlayFullAyahQirat = {
                            reciter.playAyahQirat(
                                surahNumber = ayah.surahNumber,
                                ayahNumber = ayah.numberInSurah,
                                ayahKey = ayahKey,
                                fallbackArabicText = ayah.arabicText
                            )
                        },
                        isFullAyahPlaying = isAyahPlaying
                    )
                }
            }

            if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_URDU) {
                if (ayah.urduTranslation.isNotBlank()) {
                    Text(
                        text = ayah.urduTranslation,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 32.sp,
                            textAlign = TextAlign.End
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_ENGLISH) {
                if (ayah.englishTranslation.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = ayah.englishTranslation,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
