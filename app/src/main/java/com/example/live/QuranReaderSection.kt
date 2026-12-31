package com.example.live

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
import androidx.compose.material.icons.filled.Cast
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
import com.example.data.models.ClassroomRecitationMode
import com.example.ui.components.QuranQariSelectorStrip
import com.example.ui.components.TappableArabicWordBlock
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.formatQuranAyahWithNumber
import com.example.util.ArabicWordReciter
import com.example.util.rememberArabicWordReciter
import kotlinx.coroutines.launch

private val ReaderCardBg = Color(0xFF0E2C22)
private val ReaderBorder = Color(0xFF1B4D3E)
private val ReaderSubtleText = Color(0xFFA7F3D0)

@Composable
fun QuranReaderSection(
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    isHost: Boolean,
    onSyncSabaq: (mode: ClassroomRecitationMode, title: String, focusText: String) -> Unit,
    modifier: Modifier = Modifier,
    reciter: ArabicWordReciter = rememberArabicWordReciter()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { QuranRepository(context.applicationContext) }

    var browseByPara by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSurah by remember { mutableStateOf<QuranSurahInfo?>(null) }
    var selectedPara by remember { mutableStateOf<QuranParaInfo?>(null) }

    var ayahs by remember { mutableStateOf<List<QuranAyahItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun openSurah(surah: QuranSurahInfo) {
        reciter.stop()
        selectedPara = null
        selectedSurah = surah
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
        val playAllId = activeSurah?.let { "live_surah_play_${it.number}" }
            ?: activePara?.let { "live_para_play_${it.number}" }
            ?: "live_quran_play"
        val isPlayingAll = reciter.activeSurahPlayId == playAllId

        Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ReaderCardBg,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            reciter.stop()
                            selectedSurah = null
                            selectedPara = null
                            ayahs = emptyList()
                            loadError = null
                        },
                        modifier = Modifier.testTag("quran_back_to_index_btn")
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
                            color = ReaderSubtleText,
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
                                        keyPrefix = "live_ayah"
                                    )
                                }
                                .testTag("live_play_all_qirat_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAll) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingAll) "Stop Qirat" else "Play Qirat",
                                    tint = if (isPlayingAll) Color.White else EmeraldDeep,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isPlayingAll) "Stop" else "Qirat",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPlayingAll) Color.White else EmeraldDeep
                                )
                            }
                        }
                    }
                    if (isHost && ayahs.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                val first = ayahs.first()
                                onSyncSabaq(
                                    ClassroomRecitationMode.SABAQ,
                                    headerTitle,
                                    "${first.arabicText}\n${first.urduTranslation}"
                                )
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("sync_quran_surah_btn")
                        ) {
                            Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            QuranQariSelectorStrip(
                reciter = reciter,
                darkSurface = true
            )

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = GoldChampagne)
                            Text(
                                text = "Loading Uthmani Quran, Urdu & English Translation...",
                                style = MaterialTheme.typography.bodySmall,
                                color = ReaderSubtleText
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
                                color = Color(0xFFFCA5A5),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    activeSurah?.let { openSurah(it) } ?: activePara?.let { openPara(it) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Download")
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (activeSurah != null && activeSurah.number != 9 && activeSurah.number != 1) {
                            item(key = "bismillah") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF0A241B),
                                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.4f)),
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

                        items(
                            items = ayahs,
                            key = { "${it.surahNumber}_${it.numberInSurah}" }
                        ) { ayah ->
                            QuranAyahCard(
                                ayah = ayah,
                                translationMode = translationMode,
                                arabicFontSizeSp = arabicFontSizeSp,
                                showSurahBadge = activePara != null,
                                isHost = isHost,
                                reciter = reciter,
                                onSyncAyah = {
                                    val label = "${ayah.surahName.ifBlank { "Surah ${ayah.surahNumber}" }} • Ayah ${ayah.numberInSurah}"
                                    val body = buildString {
                                        append(ayah.arabicText)
                                        if (ayah.urduTranslation.isNotBlank()) {
                                            append("\n")
                                            append(ayah.urduTranslation)
                                        }
                                    }
                                    onSyncSabaq(ClassroomRecitationMode.SABAQ, label, body)
                                }
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // Index Screen: 114 Surahs or 30 Paras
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !browseByPara,
                onClick = { browseByPara = false },
                label = { Text("114 Surahs", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("quran_mode_surahs_chip")
            )
            FilterChip(
                selected = browseByPara,
                onClick = { browseByPara = true },
                label = { Text("30 Paras (Juz)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("quran_mode_paras_chip")
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = if (browseByPara) "Search Para 1–30 (e.g. Amma, 30)..." else "Search Surah 1–114 (e.g. Yasin, 36, Kahf)...",
                    color = ReaderSubtleText,
                    fontSize = 12.sp
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldChampagne) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = GoldChampagne,
                unfocusedBorderColor = ReaderBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quran_search_input")
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!browseByPara) {
                items(filteredSurahs, key = { it.number }) { surah ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ReaderCardBg,
                        border = BorderStroke(1.dp, ReaderBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { openSurah(surah) }
                            .testTag("surah_item_${surah.number}")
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.75f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${surah.number}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldChampagne
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = surah.englishName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "${surah.meaning} • ${surah.ayahCount} Ayahs • ${surah.paraHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ReaderSubtleText,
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
                                color = GoldChampagne
                            )
                        }
                    }
                }
            } else {
                items(filteredParas, key = { it.number }) { para ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ReaderCardBg,
                        border = BorderStroke(1.dp, ReaderBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { openPara(para) }
                            .testTag("para_item_${para.number}")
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GoldChampagne.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${para.number}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldChampagne
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Para ${para.number}: ${para.transliteration}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = para.startRef,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ReaderSubtleText,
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
                                color = GoldChampagne
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranAyahCard(
    ayah: QuranAyahItem,
    translationMode: TranslationMode,
    arabicFontSizeSp: Int,
    showSurahBadge: Boolean,
    isHost: Boolean,
    reciter: ArabicWordReciter,
    onSyncAyah: () -> Unit
) {
    val ayahKey = "live_ayah_${ayah.surahNumber}_${ayah.numberInSurah}"
    val isAyahPlaying = reciter.activeAyahKey == ayahKey

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ReaderCardBg,
        border = BorderStroke(
            width = if (isAyahPlaying) 2.dp else 1.dp,
            color = if (isAyahPlaying) GoldChampagne else ReaderBorder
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
                    color = GoldChampagne.copy(alpha = if (isAyahPlaying) 0.30f else 0.16f),
                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = GoldChampagne, modifier = Modifier.size(12.dp))
                        Text(
                            text = if (showSurahBadge && ayah.surahName.isNotBlank()) {
                                "${ayah.surahName} • Ayah ${ayah.numberInSurah}"
                            } else {
                                "Ayah ${ayah.numberInSurah}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldChampagne
                        )
                    }
                }

                if (isHost) {
                    TextButton(
                        onClick = onSyncAyah,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.Cast, contentDescription = "Sync Ayah", tint = ReaderSubtleText, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync to Class", fontSize = 11.sp, color = ReaderSubtleText)
                    }
                }
            }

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

            if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_URDU) {
                if (ayah.urduTranslation.isNotBlank()) {
                    HorizontalDivider(color = ReaderBorder)
                    Text(
                        text = ayah.urduTranslation,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 32.sp,
                            textAlign = TextAlign.End
                        ),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (translationMode == TranslationMode.ARABIC_URDU_ENGLISH || translationMode == TranslationMode.ARABIC_ENGLISH) {
                if (ayah.englishTranslation.isNotBlank()) {
                    Text(
                        text = ayah.englishTranslation,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = ReaderSubtleText,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
