package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AiQuizAttempt
import com.example.data.models.AiQuizDifficulty
import com.example.data.models.AiQuizTopic
import com.example.data.models.Student
import com.example.data.remote.AiQuizUiState
import com.example.ui.AcademyViewModel
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.ui.theme.formatBilingualUrduText

@Composable
fun AiIslamicQuizScreen(
    viewModel: AcademyViewModel,
    isAdminOrTeacher: Boolean = false,
    preselectedStudentId: String? = null,
    allowedStudentsOverride: List<Student>? = null,
    onOpenExamPortal: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeStudents by viewModel.activeStudents.collectAsState(initial = emptyList())
    val attempts by viewModel.aiQuizAttempts.collectAsState(initial = emptyList())
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val quizUiState by viewModel.aiQuizUiState.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastSubmittedAiResult.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    val selectableStudents = remember(allowedStudentsOverride, activeStudents) {
        allowedStudentsOverride ?: activeStudents
    }

    var selectedTopic by remember { mutableStateOf(AiQuizTopic.QURAN) }
    var selectedDifficulty by remember { mutableStateOf(AiQuizDifficulty.MEDIUM) }
    var selectedQuestionCount by remember { mutableIntStateOf(5) }
    var selectedStudentId by remember(preselectedStudentId, selectableStudents) {
        mutableStateOf(
            preselectedStudentId?.takeIf { id -> selectableStudents.any { it.id == id } }
                ?: selectableStudents.firstOrNull()?.id
        )
    }

    var currentQuestionIdx by remember { mutableIntStateOf(0) }
    var selectedOptionIdx by remember { mutableStateOf<Int?>(null) }
    var correctCountSoFar by remember { mutableIntStateOf(0) }

    LaunchedEffect(quizUiState) {
        if (quizUiState is AiQuizUiState.Ready) {
            currentQuestionIdx = 0
            selectedOptionIdx = null
            correctCountSoFar = 0
        }
    }

    val visibleAttempts = remember(attempts, selectableStudents, isAdminOrTeacher) {
        if (isAdminOrTeacher && allowedStudentsOverride == null) {
            attempts
        } else {
            val allowedIds = selectableStudents.map { it.id }.toSet()
            attempts.filter { it.studentId in allowedIds || it.studentId == "practice" }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (onBackClick != null) {
            PortalSubScreenBackBar(
                title = "اے آئی اسلامی کوئز اسٹوڈیو",
                subtitle = if (isOnline) "جیمنی اے آئی کوئز • خودکار امتحانی نمبر" else "آف لائن محفوظ کوئز بینک",
                onBack = onBackClick
            )
        }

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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = GoldChampagne,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "اے آئی اسلامی کوئز اسٹوڈیو",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 21.sp,
                                                lineHeight = 30.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        Text(
                                            text = "قرآن، مدنی قاعدہ، نماز، مسنون دعائیں اور سیرتِ نبوی ﷺ",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 22.sp
                                            ),
                                            color = GoldChampagne
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isOnline) Color(0xFF10B981).copy(alpha = 0.25f) else Color(0xFFF59E0B).copy(alpha = 0.25f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isOnline) Color(0xFF6EE7B7) else Color(0xFFFCD34D)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isOnline) "آن لائن اے آئی" else "آف لائن",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "کسی بھی طالب علم کے لیے اردو کوئز مکمل کریں — نمبر خودکار طریقے سے والدین، اساتذہ اور ایڈمن کے امتحانی پورٹل میں اپ لوڈ ہو جائیں گے۔",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 23.sp
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            val submittedAttempt = lastResult
            if (submittedAttempt != null) {
                item {
                    AiQuizSubmittedSummaryCard(
                        attempt = submittedAttempt,
                        onOpenExamPortal = onOpenExamPortal,
                        onStartAnother = { viewModel.resetAiQuizState() }
                    )
                }
            } else {
                when (val state = quizUiState) {
                    is AiQuizUiState.Loading -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (isOnline) {
                                            "${selectedTopic.displayLabel} کا کوئز تیار ہو رہا ہے..."
                                        } else {
                                            "آف لائن اردو کوئز بینک لوڈ ہو رہا ہے..."
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 19.sp,
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "عربی آیات (عربی رسم الخط) اور مستند اردو وضاحتوں کے ساتھ سوالات مرتب کیے جا رہے ہیں۔",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 22.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    is AiQuizUiState.Ready -> {
                        val quiz = state.quiz
                        val questions = quiz.questions
                        val safeIdx = currentQuestionIdx.coerceIn(0, questions.lastIndex)
                        val q = questions[safeIdx]

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سوال ${safeIdx + 1} از ${questions.size}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (quiz.isFromOfflineCache) {
                                                adaptiveWarningBg(isDark)
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = if (quiz.isFromOfflineCache) "محفوظ / آف لائن بینک" else "جیمنی اے آئی",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (quiz.isFromOfflineCache) adaptiveWarningFg(isDark) else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { (safeIdx + 1).toFloat() / questions.size.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )

                                    if (q.arabicText.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = q.arabicText,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = QuranArabicFontFamily,
                                                        fontSize = 24.sp,
                                                        lineHeight = 42.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                                )
                                            }
                                        }
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = formatBilingualUrduText(q.questionText, urduSizeMultiplier = 1.15f),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 30.sp
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    val chosen = selectedOptionIdx
                                    val letters = listOf("ا", "ب", "ج", "د")
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        q.options.forEachIndexed { optIdx, optionText ->
                                            val isAnswered = chosen != null
                                            val isChosen = chosen == optIdx
                                            val isCorrectOption = optIdx == q.correctIndex

                                            val containerColor = when {
                                                !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                isCorrectOption -> adaptiveSuccessBg(isDark)
                                                isChosen -> adaptiveErrorBg(isDark)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                                            }
                                            val borderColor = when {
                                                !isAnswered -> MaterialTheme.colorScheme.outlineVariant
                                                isCorrectOption -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                                                isChosen -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            }
                                            val contentTextColor = when {
                                                !isAnswered -> MaterialTheme.colorScheme.onSurface
                                                isCorrectOption -> adaptiveSuccessFg(isDark)
                                                isChosen -> adaptiveErrorFg(isDark)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = containerColor,
                                                border = BorderStroke(1.2.dp, borderColor),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 54.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(enabled = !isAnswered) {
                                                        selectedOptionIdx = optIdx
                                                        if (optIdx == q.correctIndex) {
                                                            correctCountSoFar += 1
                                                        }
                                                    }
                                                    .testTag("quiz_option_$optIdx")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = borderColor.copy(alpha = 0.2f),
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = letters.getOrElse(optIdx) { "${optIdx + 1}" },
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                                    fontSize = 15.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = contentTextColor
                                                                )
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = formatBilingualUrduText(optionText, urduSizeMultiplier = 1.15f),
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            lineHeight = 25.sp,
                                                            fontWeight = if (isCorrectOption && isAnswered) FontWeight.Bold else FontWeight.Medium,
                                                            color = contentTextColor
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isAnswered && isCorrectOption) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = "درست جواب",
                                                            tint = borderColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = chosen != null,
                                        enter = fadeIn() + slideInVertically { it / 4 }
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MenuBook,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = formatBilingualUrduText(q.explanation, urduSizeMultiplier = 1.15f),
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 23.sp),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.resetAiQuizState() },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "بند کریں",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 15.sp
                                                )
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (safeIdx < questions.lastIndex) {
                                                    currentQuestionIdx = safeIdx + 1
                                                    selectedOptionIdx = null
                                                } else {
                                                    viewModel.submitAiQuizResult(
                                                        studentId = selectedStudentId,
                                                        topic = quiz.topic,
                                                        difficulty = quiz.difficulty,
                                                        quizTitle = quiz.title,
                                                        totalQuestions = questions.size,
                                                        correctAnswers = correctCountSoFar,
                                                        isGeneratedByAi = !quiz.isFromOfflineCache
                                                    )
                                                }
                                            },
                                            enabled = chosen != null,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("quiz_next_or_submit_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (safeIdx < questions.lastIndex) {
                                                    "اگلا سوال"
                                                } else if (selectedStudentId != null) {
                                                    "جمع کریں اور نمبر اپ لوڈ کریں"
                                                } else {
                                                    "پریکٹس مکمل کریں"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (state is AiQuizUiState.Error) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "کوئز لوڈ کرنے میں رکاوٹ",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.generateAiQuiz(
                                                    topic = selectedTopic,
                                                    difficulty = selectedDifficulty,
                                                    questionCount = selectedQuestionCount
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("دوبارہ کوشش")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "1. اسلامی موضوع منتخب کریں",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 17.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(AiQuizTopic.values()) { topic ->
                                            FilterChip(
                                                selected = selectedTopic == topic,
                                                onClick = { selectedTopic = topic },
                                                label = {
                                                    Text(
                                                        text = topic.displayLabel,
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 14.5.sp
                                                    )
                                                },
                                                modifier = Modifier.testTag("quiz_topic_${topic.name}")
                                            )
                                        }
                                    }

                                    Text(
                                        text = "2. معیار اور سوالات کی تعداد",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 17.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(AiQuizDifficulty.values()) { diff ->
                                            FilterChip(
                                                selected = selectedDifficulty == diff,
                                                onClick = { selectedDifficulty = diff },
                                                label = {
                                                    Text(
                                                        text = diff.displayLabel,
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 14.5.sp
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(5, 8).forEach { count ->
                                            FilterChip(
                                                selected = selectedQuestionCount == count,
                                                onClick = { selectedQuestionCount = count },
                                                label = {
                                                    Text(
                                                        text = "$count سوالات (${count * 10} نمبر)",
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = "3. خودکار نمبروں کے لیے طالب علم منتخب کریں",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 17.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(selectableStudents, key = { it.id }) { stud ->
                                            FilterChip(
                                                selected = selectedStudentId == stud.id,
                                                onClick = { selectedStudentId = stud.id },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.School,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = { Text("${stud.fullName} (${stud.className})") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = selectedStudentId == null,
                                                onClick = { selectedStudentId = null },
                                                label = {
                                                    Text(
                                                        text = "صرف پریکٹس (بغیر نمبر)",
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.generateAiQuiz(
                                                topic = selectedTopic,
                                                difficulty = selectedDifficulty,
                                                questionCount = selectedQuestionCount
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("generate_ai_quiz_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isOnline) Icons.Default.Psychology else Icons.Default.MenuBook,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isOnline) {
                                                "اردو اے آئی کوئز شروع کریں"
                                            } else {
                                                "آف لائن محفوظ کوئز شروع کریں"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "حالیہ کوئز نتائج (${visibleAttempts.size})",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (visibleAttempts.isEmpty()) {
                item {
                    EmptyPlaceholderCard(
                        title = "ابھی تک کوئی کوئز حل نہیں کیا گیا",
                        subtitle = "اوپر سے نیا اردو اسلامی کوئز شروع کریں۔ طالب علم کے نمبر خودکار طور پر ایڈمن، ٹیچر اور والدین کے رزلٹ کارڈ میں شامل ہو جائیں گے۔",
                        icon = Icons.Default.EmojiEvents
                    )
                }
            } else {
                items(visibleAttempts.take(20), key = { it.id }) { attempt ->
                    AiQuizAttemptRowCard(attempt = attempt)
                }
            }
        }
    }
}

@Composable
private fun AiQuizSubmittedSummaryCard(
    attempt: AiQuizAttempt,
    onOpenExamPortal: () -> Unit,
    onStartAnother: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val successBg = adaptiveSuccessBg(isDark)
    val successFg = adaptiveSuccessFg(isDark)
    val accentBorder = if (isDark) Color(0xFF34D399) else Color(0xFF10B981)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = successBg,
        border = BorderStroke(1.5.dp, accentBorder),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = successFg,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "ماشاءاللہ! کوئز مکمل ہو گیا",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = successFg
                )
            )
            Text(
                text = formatBilingualUrduText("${attempt.studentName} • ${attempt.quizTitle}", urduSizeMultiplier = 1.15f),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = successFg,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ScoreStatPill(
                    label = "درست جواب",
                    value = "${attempt.correctAnswers}/${attempt.totalQuestions}"
                )
                ScoreStatPill(
                    label = "حاصل نمبر",
                    value = "${attempt.obtainedMarks.toInt()}/${attempt.totalMarks.toInt()}"
                )
                ScoreStatPill(
                    label = "گریڈ",
                    value = attempt.grade
                )
            }

            if (attempt.examId != "none") {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "امتحانی پورٹل میں نمبر اپ لوڈ ہو گئے",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (attempt.examId != "none") {
                    OutlinedButton(
                        onClick = onOpenExamPortal,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quiz_view_exam_portal_btn")
                    ) {
                        Text(
                            text = "رزلٹ کارڈ دیکھیں",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Button(
                    onClick = onStartAnother,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quiz_new_quiz_btn")
                ) {
                    Text(
                        text = "نیا کوئز حل کریں",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreStatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 13.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AiQuizAttemptRowCard(attempt: AiQuizAttempt) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (attempt.isGeneratedByAi) adaptivePurpleBg(isDark) else adaptiveWarningBg(isDark)
                    ) {
                        Text(
                            text = if (attempt.isGeneratedByAi) "اے آئی کوئز" else "آف لائن",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (attempt.isGeneratedByAi) adaptivePurpleFg(isDark) else adaptiveWarningFg(isDark),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (attempt.examId != "none") {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = adaptiveSuccessBg(isDark)
                        ) {
                            Text(
                                text = "پورٹل میں محفوظ",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = adaptiveSuccessFg(isDark),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatBilingualUrduText(attempt.quizTitle, urduSizeMultiplier = 1.15f),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${attempt.studentName} • ${attempt.className} • ${attempt.attemptedDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${attempt.obtainedMarks.toInt()}/${attempt.totalMarks.toInt()}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = "گریڈ ${attempt.grade} (${attempt.correctAnswers}/${attempt.totalQuestions})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
