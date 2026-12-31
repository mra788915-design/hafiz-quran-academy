package com.example.ui.student

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AiQuizDifficulty
import com.example.data.models.AiQuizTopic
import com.example.data.models.Student
import com.example.ui.AcademyViewModel
import com.example.ui.components.AppSettingsManager
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.AmberPromoEnd
import com.example.ui.theme.AmberPromoMid
import com.example.ui.theme.AmberPromoStart
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LightEmeraldHeroAccent
import com.example.ui.theme.LightEmeraldHeroEnd
import com.example.ui.theme.LightEmeraldHeroStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.formatBilingualUrduText
import com.example.util.DailyQuizQuestion
import com.example.util.DailyQuranicQuizRepository
import com.example.util.QuizCategory
import com.example.util.rememberArabicWordReciter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DailyQuizPhase { HUB, ACTIVE, RESULT }

@Composable
fun DailyQuranicQuizScreen(
    viewModel: AcademyViewModel,
    student: Student?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val settingsManager = remember(context) { AppSettingsManager.getInstance(context) }
    val streak by settingsManager.dailyQuizStreak.collectAsStateWithLifecycle()
    val totalXp by settingsManager.dailyQuizTotalXp.collectAsStateWithLifecycle()
    val bestScorePct by settingsManager.dailyQuizBestScorePct.collectAsStateWithLifecycle()
    val lastCompletedDate by settingsManager.dailyQuizLastCompletedDate.collectAsStateWithLifecycle()
    val totalCompleted by settingsManager.dailyQuizTotalCompleted.collectAsStateWithLifecycle()

    val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val isDailyDoneToday = lastCompletedDate == todayDateStr

    val arabicReciter = rememberArabicWordReciter()

    var phase by remember { mutableStateOf(DailyQuizPhase.HUB) }
    var activeCategory by remember { mutableStateOf(QuizCategory.DAILY_MIX) }
    var isCurrentRunDaily by remember { mutableStateOf(true) }
    var questions by remember { mutableStateOf<List<DailyQuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var lastXpEarned by remember { mutableIntStateOf(0) }
    var scoreSavedToRecord by remember { mutableStateOf(false) }
    var isSavingRecord by remember { mutableStateOf(false) }
    val missedQuestions = remember { mutableStateListOf<Pair<DailyQuizQuestion, Int>>() }

    fun startQuiz(category: QuizCategory, asDailyChallenge: Boolean) {
        activeCategory = category
        isCurrentRunDaily = asDailyChallenge
        questions = if (asDailyChallenge) {
            DailyQuranicQuizRepository.getDailyChallenge(todayDateStr, count = 6)
        } else {
            DailyQuranicQuizRepository.getPracticeQuiz(category, count = 6)
        }
        currentIndex = 0
        selectedOption = null
        score = 0
        lastXpEarned = 0
        scoreSavedToRecord = false
        isSavingRecord = false
        missedQuestions.clear()
        phase = DailyQuizPhase.ACTIVE
    }

    fun finishQuiz() {
        val baseXp = score * 20
        val perfectBonus = if (score == questions.size && questions.isNotEmpty()) 30 else 0
        val dailyBonus = if (isCurrentRunDaily) 25 else 0
        val earned = baseXp + perfectBonus + dailyBonus
        lastXpEarned = earned
        settingsManager.recordDailyQuizCompletion(
            dateStr = todayDateStr,
            score = score,
            total = questions.size,
            xpEarned = earned,
            isDailyChallenge = isCurrentRunDaily
        )
        phase = DailyQuizPhase.RESULT
    }

    AnimatedContent(
        targetState = phase,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 })
                .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 12 })
        },
        modifier = modifier.fillMaxSize(),
        label = "daily_quiz_phase"
    ) { currentPhase ->
        when (currentPhase) {
            DailyQuizPhase.HUB -> {
                DailyQuizHubContent(
                    isDark = isDark,
                    isDailyDoneToday = isDailyDoneToday,
                    streak = streak,
                    totalXp = totalXp,
                    bestScorePct = bestScorePct,
                    totalCompleted = totalCompleted,
                    onStartDaily = { startQuiz(QuizCategory.DAILY_MIX, asDailyChallenge = true) },
                    onStartPractice = { category -> startQuiz(category, asDailyChallenge = false) }
                )
            }

            DailyQuizPhase.ACTIVE -> {
                val q = questions.getOrNull(currentIndex)
                if (q != null) {
                    val audioKey = "daily_quiz_${q.id}"
                    val isAudioPlaying = arabicReciter.activeAyahKey == audioKey
                    DailyQuizQuestionContent(
                        question = q,
                        questionIndex = currentIndex,
                        totalQuestions = questions.size,
                        currentScore = score,
                        selectedOption = selectedOption,
                        isAudioPlaying = isAudioPlaying,
                        isDark = isDark,
                        onPlayAudio = {
                            if (isAudioPlaying) {
                                arabicReciter.stop()
                            } else {
                                arabicReciter.reciteFullArabicText(audioKey, q.arabicSnippet)
                            }
                        },
                        onSelectOption = { idx ->
                            if (selectedOption == null) {
                                selectedOption = idx
                                if (idx == q.correctIndex) {
                                    score += 1
                                } else {
                                    missedQuestions.add(q to idx)
                                }
                            }
                        },
                        onNext = {
                            arabicReciter.stop()
                            if (currentIndex + 1 < questions.size) {
                                currentIndex += 1
                                selectedOption = null
                            } else {
                                finishQuiz()
                            }
                        },
                        onExitToHub = {
                            arabicReciter.stop()
                            phase = DailyQuizPhase.HUB
                        }
                    )
                }
            }

            DailyQuizPhase.RESULT -> {
                DailyQuizResultContent(
                    isDark = isDark,
                    score = score,
                    totalQuestions = questions.size.coerceAtLeast(1),
                    xpEarned = lastXpEarned,
                    streak = streak,
                    activeCategory = activeCategory,
                    isDailyChallenge = isCurrentRunDaily,
                    missedQuestions = missedQuestions.toList(),
                    canSaveRecord = student != null,
                    isSavingRecord = isSavingRecord,
                    scoreSaved = scoreSavedToRecord,
                    onSaveToRecord = {
                        if (student != null && !isSavingRecord && !scoreSavedToRecord) {
                            isSavingRecord = true
                            val topic = when (activeCategory) {
                                QuizCategory.TAJWEED -> AiQuizTopic.MADNI_QAIDA
                                QuizCategory.HIFAZ, QuizCategory.SURAH_MEANINGS, QuizCategory.DAILY_MIX -> AiQuizTopic.QURAN
                            }
                            val title = if (isCurrentRunDaily) {
                                "Daily Quranic & Tajweed Challenge ($todayDateStr)"
                            } else {
                                "Quranic Practice: ${activeCategory.labelEn}"
                            }
                            viewModel.submitAiQuizResult(
                                studentId = student.id,
                                topic = topic,
                                difficulty = AiQuizDifficulty.MEDIUM,
                                quizTitle = title,
                                totalQuestions = questions.size,
                                correctAnswers = score,
                                isGeneratedByAi = false
                            ) {
                                isSavingRecord = false
                                scoreSavedToRecord = true
                            }
                        }
                    },
                    onPlayAgain = { startQuiz(activeCategory, asDailyChallenge = isCurrentRunDaily) },
                    onBackToModes = { phase = DailyQuizPhase.HUB }
                )
            }
        }
    }
}

@Composable
private fun DailyQuizHubContent(
    isDark: Boolean,
    isDailyDoneToday: Boolean,
    streak: Int,
    totalXp: Int,
    bestScorePct: Int,
    totalCompleted: Int,
    onStartDaily: () -> Unit,
    onStartPractice: (QuizCategory) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_quiz_hub")
    ) {
        // Curved Deep-Teal Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF136F6B))
                                else listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd, LightEmeraldHeroAccent)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = AmberPromoStart.copy(alpha = 0.14f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.94f, size.height * 0.12f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.height * 0.48f,
                            center = Offset(size.width * 0.10f, size.height * 0.95f)
                        )
                    }
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDailyDoneToday) Color(0xFF10B981).copy(alpha = 0.24f)
                                else AmberPromoStart.copy(alpha = 0.26f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDailyDoneToday) Color(0xFF6EE7B7).copy(alpha = 0.55f)
                                    else GoldChampagne.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDailyDoneToday) Icons.Default.Verified else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isDailyDoneToday) Color(0xFF6EE7B7) else GoldChampagne,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isDailyDoneToday) "Completed Today" else "Today's Challenge Ready",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            Text(
                                text = "$totalCompleted Done",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GoldChampagne
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "روزانہ قرآنی اور تجوید کوئز",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                lineHeight = 34.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Master Tajweed rules, Hifaz sequences & Surah meanings with audio recitation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuizHeroStatPill(
                                label = "Streak",
                                value = "${streak}d",
                                icon = Icons.Default.LocalFireDepartment,
                                tint = AmberPromoStart,
                                modifier = Modifier.weight(1f)
                            )
                            QuizHeroStatPill(
                                label = "Total XP",
                                value = "$totalXp",
                                icon = Icons.Default.Star,
                                tint = GoldChampagne,
                                modifier = Modifier.weight(1f)
                            )
                            QuizHeroStatPill(
                                label = "Best",
                                value = "$bestScorePct%",
                                icon = Icons.Default.EmojiEvents,
                                tint = Color(0xFF5EEAD4),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Glowing Animated Streak & Milestone Badges Strip
        item {
            GlowingQuizBadgesSection(
                isDark = isDark,
                streak = streak,
                totalXp = totalXp,
                bestScorePct = bestScorePct,
                totalCompleted = totalCompleted
            )
        }

        // Golden Amber Primary Daily Challenge Promo Card (Matches Home Banner)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onStartDaily)
                    .testTag("start_daily_quiz_btn")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(AmberPromoStart, AmberPromoMid, AmberPromoEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(DeepTealHeroStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                tint = DeepTealHeroStart,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Daily 6-Question Challenge",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeepTealHeroStart
                            )
                            Text(
                                text = "Tajweed + Hifaz + Surah Meanings • +25 Bonus XP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepTealHeroStart.copy(alpha = 0.8f)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = DeepTealHeroStart,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Start Daily Challenge",
                                    tint = GoldChampagne,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Heading
        item {
            Text(
                text = formatBilingualUrduText("Practice Modes • مشقی کوئز"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Focused Practice Mode Cards
        val practiceModes = listOf(
            Triple(
                QuizCategory.TAJWEED,
                "Iqlab, Idgham, Ikhfa, Qalqalah, Madd & Ghunnah drills",
                Color(0xFF0F766E)
            ),
            Triple(
                QuizCategory.HIFAZ,
                "Complete ayahs, Surah openings & memorization order",
                Color(0xFF0E6478)
            ),
            Triple(
                QuizCategory.SURAH_MEANINGS,
                "Learn the core themes & meanings of famous Surahs",
                Color(0xFFD97706)
            ),
            Triple(
                QuizCategory.DAILY_MIX,
                "Fresh random mix from all 30 curated Quranic questions",
                Color(0xFF073234)
            )
        )

        items(practiceModes) { (category, desc, accent) ->
            PracticeModeCard(
                category = category,
                description = desc,
                accentColor = accent,
                isDark = isDark,
                questionCount = if (category == QuizCategory.DAILY_MIX) {
                    DailyQuranicQuizRepository.allQuestions.size
                } else {
                    DailyQuranicQuizRepository.allQuestions.count { it.category == category }
                },
                onClick = { onStartPractice(category) }
            )
        }
    }
}

@Composable
private fun QuizHeroStatPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PracticeModeCard(
    category: QuizCategory,
    description: String,
    accentColor: Color,
    isDark: Boolean,
    questionCount: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "mode_card_scale"
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) DeepTealCard else Color.White,
        shadowElevation = if (isDark) 2.dp else 3.dp,
        border = BorderStroke(1.dp, if (isDark) DeepTealMuted else accentColor.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("quiz_mode_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = if (isDark) 0.28f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = category.shortBadge.take(2),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isDark) GoldChampagne else accentColor
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = category.labelEn,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberPromoStart.copy(alpha = if (isDark) 0.22f else 0.18f)
                    ) {
                        Text(
                            text = "$questionCount Qs",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (isDark) GoldChampagne else Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = category.labelUr,
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = if (isDark) Color(0xFF5EEAD4) else DeepTealHeroEnd
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Start ${category.labelEn}",
                tint = if (isDark) AmberPromoStart else DeepTealHeroEnd,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DailyQuizQuestionContent(
    question: DailyQuizQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    currentScore: Int,
    selectedOption: Int?,
    isAudioPlaying: Boolean,
    isDark: Boolean,
    onPlayAudio: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onNext: () -> Unit,
    onExitToHub: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = (questionIndex + if (selectedOption != null) 1 else 0).toFloat() / totalQuestions.coerceAtLeast(1),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "quiz_progress"
    )
    val isAnswered = selectedOption != null
    val isCorrect = selectedOption == question.correctIndex

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_quiz_active")
    ) {
        // Progress + Score Header
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) DeepTealCard else Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DeepTealHeroEnd
                            ) {
                                Text(
                                    text = "Q${questionIndex + 1}/$totalQuestions",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AmberPromoStart.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "${question.category.shortBadge} • ${question.difficultyLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) GoldChampagne else Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = AmberCounterGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$currentScore/${questionIndex + if (isAnswered) 1 else 0}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Smooth Animated Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(9.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(DeepTealHeroEnd, AmberPromoMid, AmberCounterGlow)
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Arabic Quran / Tajweed Example Card with 1-Tap Audio Recitation
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 5.dp,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(DeepTealHeroStart, DeepTealHeroEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // KFGQPC Uthmanic Script Hafs (Normal weight, 0.sp letter spacing per spec)
                        Text(
                            text = question.arabicSnippet,
                            fontFamily = QuranArabicFontFamily,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            fontSize = 30.sp,
                            lineHeight = 52.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAudioPlaying) AmberPromoMid else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, if (isAudioPlaying) AmberCounterGlow else GoldChampagne.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onPlayAudio)
                                .testTag("daily_quiz_listen_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isAudioPlaying) "Stop Recitation" else "Listen Arabic",
                                    tint = if (isAudioPlaying) DeepTealHeroStart else GoldChampagne,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isAudioPlaying) "Stop Audio" else "Listen Recitation",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAudioPlaying) DeepTealHeroStart else Color.White
                                )
                            }
                        }

                        // Inline Tajweed Recitation Recorder & Playback Widget
                        TajweedRecorderWidget(
                            questionId = question.id
                        )
                    }
                }
            }
        }

        // Bilingual Question Prompt Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = question.promptUr,
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 31.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = question.promptEn,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4 Interactive Option Cards with animated feedback
        items(question.options.size) { idx ->
            val optionText = question.options[idx]
            val isThisSelected = selectedOption == idx
            val isThisCorrect = idx == question.correctIndex

            val targetBg by animateColorAsState(
                targetValue = when {
                    !isAnswered -> if (isDark) DeepTealCard else Color.White
                    isThisCorrect -> adaptiveSuccessBg(isDark)
                    isThisSelected && !isThisCorrect -> adaptiveErrorBg(isDark)
                    else -> if (isDark) DeepTealCard.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.6f)
                },
                animationSpec = tween(220),
                label = "opt_bg_$idx"
            )
            val targetBorder by animateColorAsState(
                targetValue = when {
                    !isAnswered -> if (isDark) DeepTealMuted else Color(0xFFD5E1DF)
                    isThisCorrect -> adaptiveSuccessFg(isDark)
                    isThisSelected && !isThisCorrect -> adaptiveErrorFg(isDark)
                    else -> Color.Transparent
                },
                animationSpec = tween(220),
                label = "opt_border_$idx"
            )

            val letterLabel = listOf("A", "B", "C", "D").getOrElse(idx) { "${idx + 1}" }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = targetBg,
                border = BorderStroke(if (isAnswered && (isThisCorrect || isThisSelected)) 1.8.dp else 1.dp, targetBorder),
                shadowElevation = if (!isAnswered) 2.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isAnswered) { onSelectOption(idx) }
                    .testTag("daily_quiz_option_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isAnswered && isThisCorrect -> adaptiveSuccessFg(isDark)
                                    isAnswered && isThisSelected -> adaptiveErrorFg(isDark)
                                    else -> DeepTealHeroEnd.copy(alpha = if (isDark) 0.55f else 0.12f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAnswered && (isThisCorrect || isThisSelected)) {
                            Icon(
                                imageVector = if (isThisCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = letterLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isDark) GoldChampagne else DeepTealHeroStart
                            )
                        }
                    }
                    Text(
                        text = formatBilingualUrduText(optionText, urduSizeMultiplier = 1.15f),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Instant Rule / Ayah Explanation Card
        item {
            AnimatedVisibility(
                visible = isAnswered,
                enter = fadeIn(tween(240)) + expandVertically(tween(260)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isCorrect) adaptiveSuccessBg(isDark) else adaptiveErrorBg(isDark),
                        border = BorderStroke(
                            1.2.dp,
                            (if (isCorrect) adaptiveSuccessFg(isDark) else adaptiveErrorFg(isDark)).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = if (isCorrect) adaptiveSuccessFg(isDark) else adaptiveErrorFg(isDark),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = formatBilingualUrduText(
                                        if (isCorrect) "ما شاء اللہ! درست جواب • ${question.ruleOrRefTitle}"
                                        else "کوئی بات نہیں، یاد رکھیں • ${question.ruleOrRefTitle}",
                                        urduSizeMultiplier = 1.15f
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCorrect) adaptiveSuccessFg(isDark) else adaptiveErrorFg(isDark)
                                )
                            }
                            Text(
                                text = question.explanationUr,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 25.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = question.explanationEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepTealHeroEnd,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("daily_quiz_next_btn")
                    ) {
                        Text(
                            text = if (questionIndex + 1 < totalQuestions) "Next Question" else "View My Score & Badges",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Subtle exit link
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(
                    onClick = onExitToHub,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Change Mode / Exit Quiz", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun DailyQuizResultContent(
    isDark: Boolean,
    score: Int,
    totalQuestions: Int,
    xpEarned: Int,
    streak: Int,
    activeCategory: QuizCategory,
    isDailyChallenge: Boolean,
    missedQuestions: List<Pair<DailyQuizQuestion, Int>>,
    canSaveRecord: Boolean,
    isSavingRecord: Boolean,
    scoreSaved: Boolean,
    onSaveToRecord: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackToModes: () -> Unit
) {
    val pct = ((score * 100f) / totalQuestions.coerceAtLeast(1)).toInt()
    val animatedSweep by animateFloatAsState(
        targetValue = (score.toFloat() / totalQuestions.coerceAtLeast(1)) * 360f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "result_ring_sweep"
    )
    val badgeTitle = when {
        pct >= 90 -> "Tajweed & Hifaz Star"
        pct >= 75 -> "Quran Champion"
        pct >= 50 -> "Steady Learner"
        else -> "Keep Practicing"
    }
    val badgeUrdu = when {
        pct >= 90 -> "ما شاء اللہ! شاندار کارکردگی"
        pct >= 75 -> "بہت خوب! بہترین کوشش"
        pct >= 50 -> "اچھی پیشرفت، مزید مشق کریں"
        else -> "حوصلہ رکھیں، دوبارہ کوشش کریں"
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_quiz_result")
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF136F6B))
                                else listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd, LightEmeraldHeroAccent)
                            )
                        )
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Animated Circular Accuracy Ring
                    Box(
                        modifier = Modifier.size(138.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 13.dp.toPx()
                            val inset = stroke / 2f
                            drawArc(
                                color = Color.White.copy(alpha = 0.14f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(AmberPromoStart, GoldChampagne, Color(0xFF5EEAD4), AmberPromoEnd)
                                ),
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "$score / $totalQuestions",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = GoldChampagne
                            )
                        }
                    }

                    Text(
                        text = badgeUrdu,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        lineHeight = 32.sp,
                        color = GoldChampagne,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = badgeTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuizHeroStatPill(
                            label = "XP Earned",
                            value = "+$xpEarned",
                            icon = Icons.Default.Star,
                            tint = GoldChampagne,
                            modifier = Modifier.weight(1f)
                        )
                        QuizHeroStatPill(
                            label = "Streak",
                            value = "${streak}d",
                            icon = Icons.Default.LocalFireDepartment,
                            tint = AmberPromoStart,
                            modifier = Modifier.weight(1f)
                        )
                        QuizHeroStatPill(
                            label = "Mode",
                            value = if (isDailyChallenge) "DAILY" else activeCategory.shortBadge,
                            icon = Icons.Default.EmojiEvents,
                            tint = Color(0xFF5EEAD4),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canSaveRecord) {
                    Button(
                        onClick = onSaveToRecord,
                        enabled = !isSavingRecord && !scoreSaved,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (scoreSaved) adaptiveSuccessFg(isDark) else AmberPromoEnd,
                            contentColor = if (scoreSaved) Color.White else DeepTealHeroStart
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("daily_quiz_save_record_btn")
                    ) {
                        Icon(
                            imageVector = if (scoreSaved) Icons.Default.Verified else Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                scoreSaved -> "Saved to Student Practice Record"
                                isSavingRecord -> "Saving..."
                                else -> "Save Score to Practice Record"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealHeroEnd),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play Again", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onBackToModes,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("All Modes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Missed Questions Review
        if (missedQuestions.isNotEmpty()) {
            item {
                Text(
                    text = formatBilingualUrduText("Review Missed Questions • دہرائی کریں"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(missedQuestions) { (q, pickedIdx) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) DeepTealCard else Color.White,
                    border = BorderStroke(1.dp, adaptiveErrorFg(isDark).copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = q.arabicSnippet,
                            fontFamily = QuranArabicFontFamily,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            fontSize = 22.sp,
                            lineHeight = 36.sp,
                            color = if (isDark) GoldChampagne else DeepTealHeroStart,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = q.promptEn,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Your Answer: ${q.options.getOrNull(pickedIdx).orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptiveErrorFg(isDark)
                        )
                        Text(
                            text = "Correct: ${q.options.getOrNull(q.correctIndex).orEmpty()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = adaptiveSuccessFg(isDark)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Text(
                            text = q.explanationUr,
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private data class QuizMilestoneBadge(
    val id: String,
    val title: String,
    val urduTitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val unlocked: Boolean,
    val accent: Color
)

@Composable
private fun GlowingQuizBadgesSection(
    isDark: Boolean,
    streak: Int,
    totalXp: Int,
    bestScorePct: Int,
    totalCompleted: Int
) {
    val level = (totalXp / 150) + 1
    val xpInLevel = totalXp % 150
    val levelProgress = (xpInLevel / 150f).coerceIn(0f, 1f)

    val glowTransition = rememberInfiniteTransition(label = "quiz_badge_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val flameScale by glowTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale"
    )

    val badges = remember(streak, totalXp, bestScorePct, totalCompleted) {
        listOf(
            QuizMilestoneBadge("first", "First Step", "پہلا قدم", Icons.Default.AutoAwesome, totalCompleted >= 1, Color(0xFF10B981)),
            QuizMilestoneBadge("s3", "3-Day Flame", "۳ دن تسلسل", Icons.Default.LocalFireDepartment, streak >= 3, Color(0xFFF59E0B)),
            QuizMilestoneBadge("s7", "7-Day Hafiz", "۷ دن شعلہ", Icons.Default.EmojiEvents, streak >= 7, Color(0xFFD97706)),
            QuizMilestoneBadge("star", "Tajweed Star", "ماہرِ تجوید", Icons.Default.Verified, bestScorePct >= 85, Color(0xFF0EA5E9)),
            QuizMilestoneBadge("xp300", "300+ XP", "۳۰۰ پوائنٹس", Icons.Default.Star, totalXp >= 300, Color(0xFFEAB308)),
            QuizMilestoneBadge("xp1000", "1000+ XP", "شاندار حافظ", Icons.Default.EmojiEvents, totalXp >= 1000, Color(0xFF9333EA))
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) DeepTealCard else Color.White,
        shadowElevation = if (isDark) 3.dp else 4.dp,
        border = BorderStroke(1.2.dp, AmberPromoStart.copy(alpha = glowAlpha * 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_glowing_badges_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pulsing Glowing Streak Flame Ring
                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AmberCounterGlow.copy(alpha = if (streak > 0) glowAlpha * 0.55f else 0.14f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension / 2f
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (streak > 0) AmberPromoEnd else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.5.dp, GoldChampagne.copy(alpha = if (streak > 0) 0.9f else 0.25f)),
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                if (streak > 0) {
                                    scaleX = flameScale
                                    scaleY = flameScale
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Daily Streak",
                                tint = if (streak > 0) DeepTealHeroStart else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Level $level • $streak-Day Streak",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$xpInLevel / 150 XP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) GoldChampagne else Color(0xFFB45309)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(levelProgress.coerceAtLeast(0.05f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(DeepTealHeroEnd, AmberPromoMid, AmberCounterGlow)
                                    )
                                )
                        )
                    }
                    Text(
                        text = "${badges.count { it.unlocked }}/${badges.size} Achievements Unlocked • اعزازی بیجز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(badges, key = { it.id }) { badge ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (badge.unlocked) {
                            badge.accent.copy(alpha = if (isDark) 0.24f else 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (badge.unlocked) 1.5.dp else 1.dp,
                            color = if (badge.unlocked) {
                                badge.accent.copy(alpha = glowAlpha)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .width(92.dp)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (badge.unlocked) badge.accent
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = badge.icon,
                                    contentDescription = badge.title,
                                    tint = if (badge.unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = badge.urduTitle,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = if (badge.unlocked) badge.accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

