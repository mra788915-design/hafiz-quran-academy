package com.example.ui.parent

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AiQuizDifficulty
import com.example.data.models.AiQuizTopic
import com.example.data.models.Student
import com.example.ui.AcademyViewModel
import com.example.ui.components.AppSettingsManager
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.adaptiveAccentInk
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.ui.theme.formatBilingualUrduText
import kotlinx.coroutines.delay

enum class IslamicGameType(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val linkedTopic: AiQuizTopic
) {
    HUROOF_MATCH(
        title = "حروفِ تہجی میموری میچ",
        subtitle = "مدنی قاعدہ کے عربی حروف کو ان کے درست ناموں سے ملائیں",
        badge = "قاعدہ",
        icon = Icons.Default.Extension,
        accent = Color(0xFF059669),
        linkedTopic = AiQuizTopic.MADNI_QAIDA
    ),
    WUDU_NAMAZ_ORDER(
        title = "وضو اور نماز کے مراحل",
        subtitle = "وضو کے 7 مسنون مراحل اور پانچوں نمازوں کی درست ترتیب لگائیں",
        badge = "نماز",
        icon = Icons.Default.Mosque,
        accent = Color(0xFF0284C7),
        linkedTopic = AiQuizTopic.NAMAZ
    ),
    AYAH_BUILDER(
        title = "قرآنی آیت اور کلمہ سازی",
        subtitle = "عربی الفاظ کو درست ترتیب دے کر آیات اور کلمہ مکمل کریں",
        badge = "قرآن",
        icon = Icons.Default.MenuBook,
        accent = Color(0xFF7C3AED),
        linkedTopic = AiQuizTopic.QURAN
    ),
    SUNNAH_CATCHER(
        title = "سنتِ نبوی ﷺ اور نیکیوں کا مقابلہ",
        subtitle = "30 سیکنڈ میں حلال اور مسنون عادات چنیں اور بُری عادتوں سے بچیں",
        badge = "اخلاق",
        icon = Icons.Default.AutoAwesome,
        accent = Color(0xFFD97706),
        linkedTopic = AiQuizTopic.SEERAH
    )
}

private class IslamicGameSoundPlayer {
    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }.getOrNull()

    fun playTone(isSuccess: Boolean, isMuted: Boolean) {
        if (isMuted) return
        runCatching {
            val tone = if (isSuccess) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
            toneGenerator?.startTone(tone, if (isSuccess) 130 else 160)
        }
    }

    fun playVictory(isMuted: Boolean) {
        if (isMuted) return
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}

@Composable
fun IslamicGamesScreen(
    selectedChild: Student? = null,
    viewModel: AcademyViewModel? = null,
    onOpenExamPortal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsManager = remember(context) { AppSettingsManager.getInstance(context) }
    val globalSoundEnabled by settingsManager.soundEnabled.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    val prefs = remember(context) {
        context.getSharedPreferences("hqa_islamic_games_prefs", Context.MODE_PRIVATE)
    }
    val studentKey = selectedChild?.id ?: "family_guest"

    var totalStars by remember(studentKey) {
        mutableIntStateOf(prefs.getInt("stars_$studentKey", 0))
    }
    var gamesCompleted by remember(studentKey) {
        mutableIntStateOf(prefs.getInt("completed_$studentKey", 0))
    }
    var activeGame by remember { mutableStateOf<IslamicGameType?>(null) }
    var isMuted by remember(globalSoundEnabled) { mutableStateOf(!globalSoundEnabled) }
    var uploadedScoreMsg by remember { mutableStateOf<String?>(null) }

    val soundPlayer = remember { IslamicGameSoundPlayer() }
    DisposableEffect(Unit) {
        onDispose { soundPlayer.release() }
    }

    BackHandler(enabled = activeGame != null) {
        activeGame = null
        uploadedScoreMsg = null
    }

    fun recordGameCompletion(game: IslamicGameType, scoreOutOf100: Int, starsEarned: Int) {
        val prevBest = prefs.getInt("best_${studentKey}_${game.name}", 0)
        val newTotalStars = totalStars + starsEarned
        val newCompleted = gamesCompleted + 1
        prefs.edit()
            .putInt("stars_$studentKey", newTotalStars)
            .putInt("completed_$studentKey", newCompleted)
            .putInt("best_${studentKey}_${game.name}", maxOf(prevBest, scoreOutOf100))
            .apply()
        totalStars = newTotalStars
        gamesCompleted = newCompleted
        soundPlayer.playVictory(isMuted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = activeGame,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "islamic_games_nav"
        ) { currentGame ->
            if (currentGame == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                            shadowElevation = 6.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0F766E))
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = GoldChampagne.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = if (selectedChild != null) {
                                                    "صرف والدین پورٹل • اسلامی تعلیمی کھیل"
                                                } else {
                                                    "قرآن اکیڈمی • اسلامی تعلیمی کھیل"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color(0xFFFEF08A),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { isMuted = !isMuted },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("islamic_games_mute_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = if (isMuted) "آواز چالو کریں" else "آواز بند کریں",
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Text(
                                        text = "بچوں کے اسلامی تعلیمی کھیل",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 27.sp,
                                            lineHeight = 38.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = selectedChild?.let {
                                            "${it.fullName} کے لیے • قرآن، مدنی قاعدہ، وضو اور سنتِ نبوی ﷺ دلچسپ انداز میں سیکھیں"
                                        } ?: "گھر بیٹھے قرآنِ پاک، عربی حروف، وضو، نماز اور سنتیں سیکھنے کے دلچسپ اسلامی کھیل",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 22.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.9f)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(alpha = 0.16f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFDE047))
                                                Column {
                                                    Text("$totalStars ستارے", color = Color.White, fontFamily = JameelNooriNastaleeqFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                    Text("حاصل کردہ حسنات", color = Color.White.copy(alpha = 0.85f), fontFamily = JameelNooriNastaleeqFontFamily, fontSize = 12.5.sp)
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(alpha = 0.16f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFBBF7D0))
                                                Column {
                                                    Text("$gamesCompleted مکمل", color = Color.White, fontFamily = JameelNooriNastaleeqFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                    Text("مستقل محفوظ ریکارڈ", color = Color.White.copy(alpha = 0.85f), fontFamily = JameelNooriNastaleeqFontFamily, fontSize = 12.5.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    IslamicGameType.entries.forEach { game ->
                        item(key = game.name) {
                            val best = prefs.getInt("best_${studentKey}_${game.name}", 0)
                            val readableAccent = adaptiveAccentInk(
                                isDark = isDark,
                                lightColor = game.accent,
                                darkColor = when (game) {
                                    IslamicGameType.HUROOF_MATCH -> Color(0xFF6EE7B7)
                                    IslamicGameType.WUDU_NAMAZ_ORDER -> Color(0xFF7DD3FC)
                                    IslamicGameType.AYAH_BUILDER -> Color(0xFFC4B5FD)
                                    IslamicGameType.SUNNAH_CATCHER -> Color(0xFFFCD34D)
                                }
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                border = BorderStroke(1.dp, readableAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        uploadedScoreMsg = null
                                        activeGame = game
                                    }
                                    .testTag("islamic_game_card_${game.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(readableAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = game.icon,
                                            contentDescription = game.title,
                                            tint = readableAccent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = game.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 18.5.sp,
                                                    lineHeight = 27.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = readableAccent.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = game.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = readableAccent,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = game.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 22.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (best > 0) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "بہترین اسکور: $best / 100",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(game.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "${game.title} کھیلیں",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = currentGame.accent.copy(alpha = if (isDark) 0.18f else 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { activeGame = null },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("islamic_game_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "کھیلوں پر واپس جائیں")
                                }
                                Column {
                                    Text(
                                        text = currentGame.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = selectedChild?.fullName ?: "اسلامی تعلیمی سرگرمی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "آواز آن / آف"
                                )
                            }
                        }
                    }

                    val uploadScoreHandler: (Int, Int) -> Unit = { correct, total ->
                        val child = selectedChild
                        if (child != null && viewModel != null) {
                            viewModel.submitAiQuizResult(
                                studentId = child.id,
                                topic = currentGame.linkedTopic,
                                difficulty = AiQuizDifficulty.MEDIUM,
                                quizTitle = "${currentGame.title} چیلنج",
                                totalQuestions = total,
                                correctAnswers = correct,
                                isGeneratedByAi = false
                            ) {
                                uploadedScoreMsg = "${child.fullName} کے امتحانی پورٹل میں محفوظ ہو گیا!"
                            }
                        }
                    }

                    when (currentGame) {
                        IslamicGameType.HUROOF_MATCH -> HuroofMemoryGame(
                            soundPlayer = soundPlayer,
                            isMuted = isMuted,
                            selectedChild = selectedChild,
                            uploadedScoreMsg = uploadedScoreMsg,
                            onCompleted = { score, stars -> recordGameCompletion(currentGame, score, stars) },
                            onUploadToPortal = { stars -> uploadScoreHandler(stars * 3 + 1, 10) },
                            onOpenExamPortal = onOpenExamPortal
                        )

                        IslamicGameType.WUDU_NAMAZ_ORDER -> WuduNamazSequenceGame(
                            soundPlayer = soundPlayer,
                            isMuted = isMuted,
                            selectedChild = selectedChild,
                            uploadedScoreMsg = uploadedScoreMsg,
                            onCompleted = { score, stars -> recordGameCompletion(currentGame, score, stars) },
                            onUploadToPortal = { correct, total -> uploadScoreHandler(correct, total) },
                            onOpenExamPortal = onOpenExamPortal
                        )

                        IslamicGameType.AYAH_BUILDER -> AyahKalimaBuilderGame(
                            soundPlayer = soundPlayer,
                            isMuted = isMuted,
                            selectedChild = selectedChild,
                            uploadedScoreMsg = uploadedScoreMsg,
                            onCompleted = { score, stars -> recordGameCompletion(currentGame, score, stars) },
                            onUploadToPortal = { correct, total -> uploadScoreHandler(correct, total) },
                            onOpenExamPortal = onOpenExamPortal
                        )

                        IslamicGameType.SUNNAH_CATCHER -> SunnahStarCatcherGame(
                            soundPlayer = soundPlayer,
                            isMuted = isMuted,
                            selectedChild = selectedChild,
                            uploadedScoreMsg = uploadedScoreMsg,
                            onCompleted = { score, stars -> recordGameCompletion(currentGame, score, stars) },
                            onUploadToPortal = { correct, total -> uploadScoreHandler(correct, total) },
                            onOpenExamPortal = onOpenExamPortal
                        )
                    }
                }
            }
        }
    }
}

private data class HuroofPair(val arabic: String, val name: String)
private data class HuroofCardState(
    val id: Int,
    val pairId: Int,
    val label: String,
    val isArabic: Boolean,
    val isRevealed: Boolean = false,
    val isMatched: Boolean = false
)

private val FULL_HUROOF_POOL = listOf(
    HuroofPair("ا", "الف"),
    HuroofPair("ب", "با"),
    HuroofPair("ت", "تا"),
    HuroofPair("ث", "ثا"),
    HuroofPair("ج", "جیم"),
    HuroofPair("ح", "حا"),
    HuroofPair("خ", "خا"),
    HuroofPair("د", "دال"),
    HuroofPair("ر", "را"),
    HuroofPair("س", "سین"),
    HuroofPair("ش", "شین"),
    HuroofPair("ع", "عین"),
    HuroofPair("ق", "قاف"),
    HuroofPair("م", "میم")
)

@Composable
private fun HuroofMemoryGame(
    soundPlayer: IslamicGameSoundPlayer,
    isMuted: Boolean,
    selectedChild: Student?,
    uploadedScoreMsg: String?,
    onCompleted: (score: Int, stars: Int) -> Unit,
    onUploadToPortal: (stars: Int) -> Unit,
    onOpenExamPortal: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    fun buildDeck(): List<HuroofCardState> {
        val chosen = FULL_HUROOF_POOL.shuffled().take(6)
        val raw = mutableListOf<HuroofCardState>()
        chosen.forEachIndexed { idx, pair ->
            raw.add(HuroofCardState(idx * 2, idx, pair.arabic, isArabic = true))
            raw.add(HuroofCardState(idx * 2 + 1, idx, pair.name, isArabic = false))
        }
        return raw.shuffled()
    }

    var cards by remember { mutableStateOf(buildDeck()) }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var secondIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var isLocked by remember { mutableStateOf(false) }
    var wonReported by remember { mutableStateOf(false) }

    val matchedCount = cards.count { it.isMatched } / 2
    val isWon = matchedCount == 6

    LaunchedEffect(firstIdx, secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            isLocked = true
            moves++
            val cardA = cards[a]
            val cardB = cards[b]
            if (cardA.pairId == cardB.pairId) {
                soundPlayer.playTone(isSuccess = true, isMuted = isMuted)
                cards = cards.mapIndexed { i, c ->
                    if (i == a || i == b) c.copy(isMatched = true, isRevealed = true) else c
                }
                firstIdx = null
                secondIdx = null
                isLocked = false
            } else {
                soundPlayer.playTone(isSuccess = false, isMuted = isMuted)
                delay(650)
                cards = cards.mapIndexed { i, c ->
                    if (i == a || i == b) c.copy(isRevealed = false) else c
                }
                firstIdx = null
                secondIdx = null
                isLocked = false
            }
        }
    }

    val stars = when {
        moves <= 9 -> 3
        moves <= 13 -> 2
        else -> 1
    }
    val score = (100 - ((moves - 6).coerceAtLeast(0) * 5)).coerceIn(45, 100)

    LaunchedEffect(isWon) {
        if (isWon && !wonReported) {
            wonReported = true
            onCompleted(score, stars)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ملنے والے جوڑے: $matchedCount / 6",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "چالیں: $moves",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (isWon) {
            item {
                GameVictoryBanner(
                    title = "ماشاءاللہ! تمام حروفِ تہجی مل گئے",
                    subtitle = "$moves چالوں میں مکمل ہوا • اسکور: $score/100",
                    stars = stars,
                    selectedChild = selectedChild,
                    uploadedScoreMsg = uploadedScoreMsg,
                    onUploadToPortal = { onUploadToPortal(stars) },
                    onOpenExamPortal = onOpenExamPortal,
                    onPlayAgain = {
                        cards = buildDeck()
                        firstIdx = null
                        secondIdx = null
                        moves = 0
                        wonReported = false
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.chunked(3).forEachIndexed { rowIdx, rowCards ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCards.forEachIndexed { colIdx, card ->
                            val index = rowIdx * 3 + colIdx
                            val isFaceUp = card.isRevealed || card.isMatched
                            val scale by animateFloatAsState(
                                targetValue = if (isFaceUp) 1f else 0.96f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "card_scale"
                            )
                            val bgColor by animateColorAsState(
                                targetValue = when {
                                    card.isMatched -> adaptiveSuccessBg(isDark)
                                    card.isRevealed -> adaptiveWarningBg(isDark)
                                    else -> EmeraldDeep
                                },
                                label = "card_bg"
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bgColor,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (card.isMatched) MaterialTheme.colorScheme.primary else GoldChampagne.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.05f)
                                    .scale(scale)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isLocked && !isFaceUp && !isWon) {
                                        cards = cards.mapIndexed { i, c ->
                                            if (i == index) c.copy(isRevealed = true) else c
                                        }
                                        if (firstIdx == null) firstIdx = index else secondIdx = index
                                    }
                                    .testTag("huroof_card_$index")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    if (isFaceUp) {
                                        Text(
                                            text = card.label,
                                            fontFamily = if (card.isArabic) QuranArabicFontFamily else JameelNooriNastaleeqFontFamily,
                                            fontSize = if (card.isArabic) 34.sp else 20.sp,
                                            fontWeight = if (card.isArabic) FontWeight.Normal else FontWeight.Bold,
                                            letterSpacing = if (card.isArabic) 0.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                                            color = if (card.isMatched) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark),
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "پوشیدہ عربی کارڈ",
                                            tint = GoldChampagne,
                                            modifier = Modifier.size(26.dp)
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
}

private enum class SequenceMode(val label: String, val steps: List<String>) {
    WUDU(
        label = "وضو کے 7 مسنون مراحل",
        steps = listOf(
            "1. نیت کرنا اور بسم اللہ پڑھنا",
            "2. دونوں ہاتھ گٹوں تک 3 مرتبہ دھونا",
            "3. 3 مرتبہ کلی کرنا اور ناک میں پانی ڈالنا",
            "4. پورا چہرہ 3 مرتبہ دھونا",
            "5. دونوں بازو کہنیوں سمیت 3 مرتبہ دھونا",
            "6. سر اور کانوں کا مسح کرنا",
            "7. دونوں پاؤں ٹخنوں سمیت 3 مرتبہ دھونا"
        )
    ),
    FIVE_PRAYERS(
        label = "پانچ فرض نمازوں کی ترتیب",
        steps = listOf(
            "1. فجر (صبح صادق • 2 فرض رکعت)",
            "2. ظہر (دوپہر • 4 فرض رکعت)",
            "3. عصر (سہ پہر • 4 فرض رکعت)",
            "4. مغرب (غروبِ آفتاب • 3 فرض رکعت)",
            "5. عشاء (رات • 4 فرض رکعت)"
        )
    )
}

@Composable
private fun WuduNamazSequenceGame(
    soundPlayer: IslamicGameSoundPlayer,
    isMuted: Boolean,
    selectedChild: Student?,
    uploadedScoreMsg: String?,
    onCompleted: (score: Int, stars: Int) -> Unit,
    onUploadToPortal: (correct: Int, total: Int) -> Unit,
    onOpenExamPortal: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var mode by remember { mutableStateOf(SequenceMode.WUDU) }
    var shuffledChoices by remember(mode) { mutableStateOf(mode.steps.shuffled()) }
    var nextStepIdx by remember(mode) { mutableIntStateOf(0) }
    var mistakes by remember(mode) { mutableIntStateOf(0) }
    var feedbackMsg by remember(mode) { mutableStateOf("درست اسلامی ترتیب سے مرحلہ نمبر 1 منتخب کریں۔") }
    var wonReported by remember(mode) { mutableStateOf(false) }

    val totalSteps = mode.steps.size
    val isWon = nextStepIdx >= totalSteps
    val score = (100 - mistakes * 10).coerceIn(40, 100)
    val stars = when {
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    LaunchedEffect(isWon) {
        if (isWon && !wonReported) {
            wonReported = true
            onCompleted(score, stars)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SequenceMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = {
                            Text(
                                text = m.label,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.5.sp
                            )
                        }
                    )
                }
            }
        }

        item {
            LinearProgressIndicator(
                progress = { nextStepIdx.toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = feedbackMsg,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (isWon) {
            item {
                GameVictoryBanner(
                    title = "الحمد للہ! ${mode.label} مکمل",
                    subtitle = "غلطیاں: $mistakes • اسکور: $score/100",
                    stars = stars,
                    selectedChild = selectedChild,
                    uploadedScoreMsg = uploadedScoreMsg,
                    onUploadToPortal = { onUploadToPortal((totalSteps - mistakes).coerceAtLeast(1), totalSteps) },
                    onOpenExamPortal = onOpenExamPortal,
                    onPlayAgain = {
                        shuffledChoices = mode.steps.shuffled()
                        nextStepIdx = 0
                        mistakes = 0
                        wonReported = false
                        feedbackMsg = "درست اسلامی ترتیب سے مرحلہ نمبر 1 منتخب کریں۔"
                    }
                )
            }
        }

        items(shuffledChoices.size) { i ->
            val stepText = shuffledChoices[i]
            val stepOrder = mode.steps.indexOf(stepText)
            val isCompleted = stepOrder < nextStepIdx
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCompleted) adaptiveSuccessBg(isDark) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isCompleted && !isWon) {
                        if (stepOrder == nextStepIdx) {
                            soundPlayer.playTone(isSuccess = true, isMuted = isMuted)
                            nextStepIdx++
                            feedbackMsg = if (nextStepIdx < totalSteps) {
                                "ماشاءاللہ! اب مرحلہ نمبر ${nextStepIdx + 1} منتخب کریں۔"
                            } else {
                                "مکمل! بہترین مسنون ترتیب۔"
                            }
                        } else {
                            soundPlayer.playTone(isSuccess = false, isMuted = isMuted)
                            mistakes++
                            feedbackMsg = "دوبارہ کوشش کریں — مرحلہ نمبر ${nextStepIdx + 1} تلاش کریں۔"
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isCompleted) stepText else stepText.substringAfter(". "),
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 16.sp,
                        fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCompleted) adaptiveSuccessFg(isDark) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isCompleted) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "مکمل",
                            tint = adaptiveSuccessFg(isDark)
                        )
                    }
                }
            }
        }
    }
}

private data class AyahPuzzleRound(
    val title: String,
    val arabicWords: List<String>,
    val meaning: String
)

private val AYAH_ROUNDS = listOf(
    AyahPuzzleRound(
        title = "تسمیہ (ہر نیک کام کے آغاز میں)",
        arabicWords = listOf("بِسْمِ", "اللَّهِ", "الرَّحْمَٰنِ", "الرَّحِيمِ"),
        meaning = "شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے۔"
    ),
    AyahPuzzleRound(
        title = "علم میں اضافے کی دعا",
        arabicWords = listOf("رَبِّ", "زِدْنِي", "عِلْمًا"),
        meaning = "اے میرے رب! میرے علم میں اضافہ فرما۔ (سورۃ طٰہٰ 20:114)"
    ),
    AyahPuzzleRound(
        title = "سورۃ الفاتحہ (پہلی آیت)",
        arabicWords = listOf("الْحَمْدُ", "لِلَّهِ", "رَبِّ", "الْعَالَمِينَ"),
        meaning = "تمام تعریفیں اللہ کے لیے ہیں جو تمام جہانوں کا رب ہے۔"
    ),
    AyahPuzzleRound(
        title = "پہلا کلمہ طیبہ",
        arabicWords = listOf("لَا إِلَٰهَ", "إِلَّا اللَّهُ", "مُحَمَّدٌ", "رَسُولُ اللَّهِ"),
        meaning = "اللہ کے سوا کوئی معبود نہیں، حضرت محمد ﷺ اللہ کے رسول ہیں۔"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahKalimaBuilderGame(
    soundPlayer: IslamicGameSoundPlayer,
    isMuted: Boolean,
    selectedChild: Student?,
    uploadedScoreMsg: String?,
    onCompleted: (score: Int, stars: Int) -> Unit,
    onUploadToPortal: (correct: Int, total: Int) -> Unit,
    onOpenExamPortal: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var roundIdx by remember { mutableIntStateOf(0) }
    val currentRound = AYAH_ROUNDS[roundIdx]
    var shuffledTokens by remember(roundIdx) { mutableStateOf(currentRound.arabicWords.shuffled()) }
    var placedCount by remember(roundIdx) { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var allDone by remember { mutableStateOf(false) }

    val roundComplete = placedCount >= currentRound.arabicWords.size

    LaunchedEffect(allDone) {
        if (allDone) {
            val score = (100 - mistakes * 8).coerceIn(50, 100)
            val stars = if (mistakes <= 1) 3 else if (mistakes <= 3) 2 else 1
            onCompleted(score, stars)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مرحلہ ${roundIdx + 1} / ${AYAH_ROUNDS.size}",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "غلطیاں: $mistakes",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (allDone) {
            val score = (100 - mistakes * 8).coerceIn(50, 100)
            val stars = if (mistakes <= 1) 3 else if (mistakes <= 3) 2 else 1
            item {
                GameVictoryBanner(
                    title = "سبحان اللہ! تمام آیات اور کلمہ مکمل ہو گئے",
                    subtitle = "اسکور: $score/100 • غلطیاں: $mistakes",
                    stars = stars,
                    selectedChild = selectedChild,
                    uploadedScoreMsg = uploadedScoreMsg,
                    onUploadToPortal = {
                        onUploadToPortal((AYAH_ROUNDS.size - mistakes.coerceAtMost(2)).coerceAtLeast(1), AYAH_ROUNDS.size)
                    },
                    onOpenExamPortal = onOpenExamPortal,
                    onPlayAgain = {
                        roundIdx = 0
                        mistakes = 0
                        allDone = false
                        shuffledTokens = AYAH_ROUNDS[0].arabicWords.shuffled()
                        placedCount = 0
                    }
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = adaptivePurpleBg(isDark).copy(alpha = 0.72f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = currentRound.title,
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = adaptivePurpleFg(isDark)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, adaptivePurpleFg(isDark).copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 78.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (placedCount == 0) {
                                        Text(
                                            text = "نیچے دیے گئے عربی الفاظ پر ترتیب سے کلک کریں...",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 15.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = currentRound.arabicWords.take(placedCount).joinToString("  "),
                                            fontFamily = QuranArabicFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.sp,
                                            fontSize = 28.sp,
                                            lineHeight = 46.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "ترجمہ: ${currentRound.meaning}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 23.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        shuffledTokens.forEach { word ->
                            val isUsed = currentRound.arabicWords.indexOf(word) < placedCount
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isUsed) adaptiveSuccessBg(isDark) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isUsed) MaterialTheme.colorScheme.primary else adaptivePurpleFg(isDark)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isUsed && !roundComplete) {
                                        val expected = currentRound.arabicWords[placedCount]
                                        if (word == expected) {
                                            soundPlayer.playTone(isSuccess = true, isMuted = isMuted)
                                            placedCount++
                                        } else {
                                            soundPlayer.playTone(isSuccess = false, isMuted = isMuted)
                                            mistakes++
                                        }
                                    }
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = QuranArabicFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    fontSize = 26.sp,
                                    color = if (isUsed) adaptiveSuccessFg(isDark) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (roundComplete) {
                item {
                    Button(
                        onClick = {
                            if (roundIdx + 1 < AYAH_ROUNDS.size) {
                                roundIdx++
                            } else {
                                allDone = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (roundIdx + 1 < AYAH_ROUNDS.size) "اگلی آیت / کلمہ" else "مکمل کریں اور ستارے حاصل کریں",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class SunnahBubbleItem(val text: String, val isGoodDeed: Boolean)

private val GOOD_DEEDS = listOf(
    "بسم اللہ پڑھنا", "فجر کی نماز پڑھنا", "قرآنِ پاک پڑھنا", "والدین کا ادب کرنا",
    "سچ بولنا", "صدقہ دینا", "الحمد للہ کہنا", "باوضو رہنا",
    "پڑوسیوں کی مدد کرنا", "السلام علیکم کہنا"
)
private val AVOID_DEEDS = listOf(
    "جھوٹ بولنا", "کھانا ضائع کرنا", "نماز چھوڑنا", "بدتمیزی کرنا", "غصے سے چیخنا"
)

@Composable
private fun SunnahStarCatcherGame(
    soundPlayer: IslamicGameSoundPlayer,
    isMuted: Boolean,
    selectedChild: Student?,
    uploadedScoreMsg: String?,
    onCompleted: (score: Int, stars: Int) -> Unit,
    onUploadToPortal: (correct: Int, total: Int) -> Unit,
    onOpenExamPortal: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    fun nextBoard(): List<SunnahBubbleItem> {
        val goods = GOOD_DEEDS.shuffled().take(4).map { SunnahBubbleItem(it, true) }
        val bads = AVOID_DEEDS.shuffled().take(2).map { SunnahBubbleItem(it, false) }
        return (goods + bads).shuffled()
    }

    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var points by remember { mutableIntStateOf(0) }
    var goodTapped by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var board by remember { mutableStateOf(nextBoard()) }
    val tappedIndices = remember { mutableStateListOf<Int>() }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            while (timeLeft > 0) {
                delay(1000)
                timeLeft--
            }
            isRunning = false
            isFinished = true
            val normalized = points.coerceIn(0, 100)
            val stars = when {
                normalized >= 80 -> 3
                normalized >= 45 -> 2
                else -> 1
            }
            onCompleted(normalized, stars)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = adaptiveWarningBg(isDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = adaptiveWarningFg(isDark))
                        Text("${timeLeft}s", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = adaptiveWarningFg(isDark))
                    }
                    Text(
                        text = "اسکور: $points",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "تسلسل: ${streak}x",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = adaptiveWarningFg(isDark),
                        fontSize = 15.5.sp
                    )
                }
            }
        }

        if (!isRunning && !isFinished) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Text(
                            text = "صرف اچھی اور مسنون عادات پر کلک کریں!",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "30 سیکنڈ میں حلال اور مسنون عادات چنیں (+10 نمبر) اور بُری عادتوں (-5 نمبر) سے بچیں۔",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp
                            ),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                timeLeft = 30
                                points = 0
                                goodTapped = 0
                                streak = 0
                                tappedIndices.clear()
                                board = nextBoard()
                                isFinished = false
                                isRunning = true
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = "30 سیکنڈ کا اسلامی چیلنج شروع کریں",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else if (isFinished) {
            val normalized = points.coerceIn(0, 100)
            val stars = when {
                normalized >= 80 -> 3
                normalized >= 45 -> 2
                else -> 1
            }
            item {
                GameVictoryBanner(
                    title = "ماشاءاللہ! سنتِ نبوی ﷺ چیلنج مکمل",
                    subtitle = "حسنات اسکور: $points • منتخب نیکیاں: $goodTapped",
                    stars = stars,
                    selectedChild = selectedChild,
                    uploadedScoreMsg = uploadedScoreMsg,
                    onUploadToPortal = { onUploadToPortal((normalized / 10).coerceIn(1, 10), 10) },
                    onOpenExamPortal = onOpenExamPortal,
                    onPlayAgain = {
                        timeLeft = 30
                        points = 0
                        goodTapped = 0
                        streak = 0
                        tappedIndices.clear()
                        board = nextBoard()
                        isFinished = false
                        isRunning = true
                    }
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    board.chunked(2).forEachIndexed { rIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { cIdx, item ->
                                val idx = rIdx * 2 + cIdx
                                val alreadyTapped = idx in tappedIndices
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        alreadyTapped && item.isGoodDeed -> adaptiveSuccessBg(isDark)
                                        alreadyTapped && !item.isGoodDeed -> adaptiveErrorBg(isDark)
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 84.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !alreadyTapped) {
                                            tappedIndices.add(idx)
                                            if (item.isGoodDeed) {
                                                soundPlayer.playTone(isSuccess = true, isMuted = isMuted)
                                                streak++
                                                goodTapped++
                                                points += 10
                                            } else {
                                                soundPlayer.playTone(isSuccess = false, isMuted = isMuted)
                                                streak = 0
                                                points = (points - 5).coerceAtLeast(0)
                                            }
                                            if (tappedIndices.count { board[it].isGoodDeed } >= 4) {
                                                tappedIndices.clear()
                                                board = nextBoard()
                                            }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.text,
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 17.sp,
                                            lineHeight = 25.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun GameVictoryBanner(
    title: String,
    subtitle: String,
    stars: Int,
    selectedChild: Student?,
    uploadedScoreMsg: String?,
    onUploadToPortal: () -> Unit,
    onOpenExamPortal: () -> Unit,
    onPlayAgain: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val successBg = adaptiveSuccessBg(isDark)
    val successFg = adaptiveSuccessFg(isDark)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = successBg),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (i < stars) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = successFg,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 14.5.sp
                ),
                color = successFg,
                textAlign = TextAlign.Center
            )

            if (selectedChild != null) {
                if (uploadedScoreMsg != null) {
                    Text(
                        text = uploadedScoreMsg,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    OutlinedButton(onClick = onOpenExamPortal, modifier = Modifier.fillMaxWidth()) {
                        Text("امتحانی رزلٹ کارڈ کھولیں", fontFamily = JameelNooriNastaleeqFontFamily, fontSize = 15.sp)
                    }
                } else {
                    Button(
                        onClick = onUploadToPortal,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "اسکور امتحانی پورٹل میں محفوظ کریں",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            OutlinedButton(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("دوبارہ کھیلیں", fontFamily = JameelNooriNastaleeqFontFamily, fontSize = 15.sp)
            }
        }
    }
}
