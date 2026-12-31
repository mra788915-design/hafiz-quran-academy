package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.models.AcademySettings
import com.example.data.models.BoardResultSummary
import com.example.data.models.ExamMarkRecord
import com.example.data.models.ExamType
import com.example.data.models.Student
import com.example.ui.AcademyViewModel
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranGold
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.ExamReportPdfGenerator
import java.util.Locale

@Composable
fun BoardResultSearchScreen(
    viewModel: AcademyViewModel,
    onBackClick: () -> Unit,
    suggestedStudents: List<Student> = emptyList(),
    initialRollNumber: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lookupState by viewModel.boardResultLookupState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val academySettings by viewModel.academySettings.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    var rollInput by remember(initialRollNumber) { mutableStateOf(initialRollNumber) }

    fun triggerSearch(roll: String = rollInput) {
        keyboardController?.hide()
        viewModel.lookupBoardResult(roll)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("board_result_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "آن لائن بورڈ رزلٹ کارڈ • BISE DMC Portal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Search Official Roll No. Gazette & Print Provisional DMC",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // BISE Gazette Emerald Hero Banner + Roll No. Search Box
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0E6478))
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
                                    color = GoldChampagne.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "OFFICIAL BISE GAZETTE • 2026–2027",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldChampagne,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = GoldChampagne,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = "امتحانی رول نمبر کے ذریعے رزلٹ کارڈ تلاش کریں",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = "Enter your Academy Roll Number / Admission Number (e.g. HQA-26-0101) to view your verified Matric/Inter Board style DMC.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = rollInput,
                            onValueChange = { rollInput = it },
                            label = { Text("Roll Number / رول نمبر (e.g. HQA-26-0101)") },
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                            trailingIcon = {
                                if (rollInput.isNotEmpty()) {
                                    IconButton(onClick = {
                                        rollInput = ""
                                        viewModel.resetBoardResultLookup()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("board_roll_input")
                        )

                        Button(
                            onClick = { triggerSearch() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("board_search_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Search Board Result • رزلٹ تلاش کریں",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (suggestedStudents.isNotEmpty()) {
                            Text(
                                text = "Quick Pick Student Roll No:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestedStudents.take(8).forEach { stud ->
                                    FilterChip(
                                        selected = rollInput.equals(stud.admissionNumber, ignoreCase = true),
                                        onClick = {
                                            rollInput = stud.admissionNumber
                                            triggerSearch(stud.admissionNumber)
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text("${stud.admissionNumber} (${stud.fullName.substringBefore(" ")})") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Result Card Area
            item {
                AnimatedContent(
                    targetState = lookupState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "board_lookup_state"
                ) { state ->
                    when (state) {
                        is AcademyViewModel.BoardResultLookupState.Idle -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "اپنا رول نمبر اوپر درج کریں",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Official subject-wise marks, overall percentage, BISE grade, pass/fail status & printable DMC PDF will appear here instantly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        is AcademyViewModel.BoardResultLookupState.Loading -> {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Fetching Official Result Gazette...",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        is AcademyViewModel.BoardResultLookupState.NotFound -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = adaptiveWarningBg(isDark),
                                border = BorderStroke(1.dp, adaptiveWarningFg(isDark).copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        tint = adaptiveWarningFg(isDark),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "No Record Found for '${state.rollNumber}'",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = adaptiveWarningFg(isDark)
                                        )
                                        Text(
                                            text = "اس رول نمبر کا رزلٹ ابھی ایڈمن یا استاد نے اپلوڈ نہیں کیا، یا رول نمبر درست نہیں ہے۔ رزلٹ اپلوڈ ہونے کے بعد یہاں رول نمبر سرچ کرنے پر شو ہو گا۔",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.5.sp,
                                            color = adaptiveWarningFg(isDark)
                                        )
                                    }
                                }
                            }
                        }

                        is AcademyViewModel.BoardResultLookupState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = adaptiveErrorBg(isDark),
                                border = BorderStroke(1.dp, adaptiveErrorFg(isDark).copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = adaptiveErrorFg(isDark)
                                    )
                                    Text(
                                        text = state.message,
                                        color = adaptiveErrorFg(isDark),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                }
                            }
                        }

                        is AcademyViewModel.BoardResultLookupState.Found -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (currentUser.isAuthenticated && (currentUser.role == com.example.data.models.UserRole.PARENT || currentUser.role == com.example.data.models.UserRole.STUDENT)) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = adaptiveSuccessBg(isDark),
                                        border = BorderStroke(1.dp, adaptiveSuccessFg(isDark).copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("parent_result_claimed_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = adaptiveSuccessFg(isDark),
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "رزلٹ آپ کے پیرنٹس پورٹل میں شامل ہو گیا ہے ✓",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 16.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = adaptiveSuccessFg(isDark)
                                                )
                                                Text(
                                                    text = "Roll No. ${state.summary.rollNumber} has been unlocked inside your Parent Portal Results tab.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = adaptiveSuccessFg(isDark)
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = onBackClick,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Portal", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                OfficialBiseDmcCard(
                                    summary = state.summary,
                                    onPrintPdf = {
                                        val (student, marks, settings) = summaryToPdfModel(state.summary, academySettings)
                                        ExamReportPdfGenerator.printStudentResultCard(
                                            context = context,
                                            student = student,
                                            marks = marks,
                                            filterTitle = "Official BISE DMC • Term ${state.summary.academicTerm}",
                                            settings = settings
                                        )
                                    },
                                    onSharePdf = {
                                        val (student, marks, settings) = summaryToPdfModel(state.summary, academySettings)
                                        ExamReportPdfGenerator.shareStudentResultCardPdf(
                                            context = context,
                                            student = student,
                                            marks = marks,
                                            filterTitle = "Official BISE DMC • Term ${state.summary.academicTerm}",
                                            settings = settings
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialBiseDmcCard(
    summary: BoardResultSummary,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isPass = summary.resultStatus.equals("PASS", ignoreCase = true)
    val stampColor = if (isPass) adaptiveSuccessFg(isDark) else adaptiveErrorFg(isDark)
    val stampBg = if (isPass) adaptiveSuccessBg(isDark) else adaptiveErrorBg(isDark)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(2.dp, QuranGold.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("board_dmc_result_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Board DMC Header Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(EmeraldDeep, EmeraldPrimary)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "کشف الدرجات • تفصیلی امتحانی رزلٹ کارڈ",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 18.sp,
                        color = GoldChampagne,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = summary.academyName.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "PROVISIONAL DETAILED MARKS CERTIFICATE (DMC) • ${summary.academicTerm}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldChampagne,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Roll No. & Candidate Profile Grid
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = adaptiveInfoBg(isDark),
                        border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = null,
                                tint = adaptiveInfoFg(isDark),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ROLL NO: ${summary.rollNumber}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = adaptiveInfoFg(isDark)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = stampBg,
                        border = BorderStroke(1.2.dp, stampColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPass) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = stampColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = summary.resultStatus.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = stampColor
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DmcFieldCell("CANDIDATE NAME", summary.studentName, Modifier.weight(1f))
                            DmcFieldCell("FATHER / GUARDIAN", summary.guardianName.ifBlank { "—" }, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DmcFieldCell("CLASS / HALAQAH", summary.className.ifBlank { "—" }, Modifier.weight(1f))
                            DmcFieldCell("QURAN LEVEL", summary.quranLevel.ifBlank { "Nazra / Hifz" }, Modifier.weight(1f))
                        }
                    }
                }

                // Subject-wise BISE Marks Table
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(QuranGold.copy(alpha = if (isDark) 0.25f else 0.16f))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SUBJECT / EXAM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.weight(2.2f)
                            )
                            Text(
                                text = "MAX",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.75f)
                            )
                            Text(
                                text = "OBT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.75f)
                            )
                            Text(
                                text = "GRADE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f)
                            )
                        }

                        if (summary.subjects.isEmpty()) {
                            Text(
                                text = "Subjects & marks are currently pending upload for this Roll Number.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            summary.subjects.forEachIndexed { idx, subj ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                                val subjPass = !subj.isAbsent && subj.obtainedMarks >= subj.passingMarks
                                val gradeColor = when {
                                    subj.isAbsent -> adaptiveWarningFg(isDark)
                                    subjPass -> adaptiveSuccessFg(isDark)
                                    else -> adaptiveErrorFg(isDark)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(2.2f)) {
                                        Text(
                                            text = subj.subjectName.ifBlank { subj.examTitle },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${subj.examTitle} • ${subj.examDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatBoardScore(subj.totalMarks),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Text(
                                        text = if (subj.isAbsent) "AB" else formatBoardScore(subj.obtainedMarks),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = gradeColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Text(
                                        text = subj.grade.substringBefore(" ").ifBlank { if (subjPass) "PASS" else "FAIL" },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = gradeColor,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Aggregate Percentage, Grade & Official Stamp Footer
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "GRAND TOTAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${formatBoardScore(summary.totalObtained)} / ${formatBoardScore(summary.totalMax)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "PERCENTAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", summary.percentage),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "GRADE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = summary.overallGrade.ifBlank { "—" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Official Seal Row & Grading Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grading Key: A+ (90%+) ممتاز • A (80%+) • B (70%+) • C (60%+) • D (40%+)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Verified Digital Gazette • ${summary.academyName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.academy_official_stamp),
                        contentDescription = "Academy Official Stamp",
                        modifier = Modifier
                            .size(56.dp)
                            .alpha(0.88f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrintPdf,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("board_print_pdf_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print DMC", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onSharePdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("board_share_pdf_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DmcFieldCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(end = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatBoardScore(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
}

private fun summaryToPdfModel(
    summary: BoardResultSummary,
    activeSettings: AcademySettings = AcademySettings()
): Triple<Student, List<ExamMarkRecord>, AcademySettings> {
    val student = Student(
        id = summary.studentId.ifBlank { summary.resultId },
        admissionNumber = summary.rollNumber,
        fullName = summary.studentName,
        guardianName = summary.guardianName,
        admissionDate = summary.academicTerm,
        contactNumber = "",
        address = "",
        classId = summary.classId,
        className = summary.className,
        quranLevel = summary.quranLevel,
        monthlyFee = 0.0,
        finalGrade = summary.overallGrade
    )
    val marks = summary.subjects.mapIndexed { idx, subj ->
        ExamMarkRecord(
            id = "dmc_${summary.studentId}_$idx",
            examId = subj.examId.ifBlank { "ex_$idx" },
            examTitle = subj.examTitle.ifBlank { subj.subjectName },
            examType = runCatching { ExamType.valueOf(subj.examType) }.getOrDefault(ExamType.TEST),
            subjectName = subj.subjectName.ifBlank { subj.examTitle },
            classId = summary.classId,
            className = summary.className,
            studentId = student.id,
            studentName = summary.studentName,
            admissionNumber = summary.rollNumber,
            obtainedMarks = subj.obtainedMarks,
            totalMarks = subj.totalMarks,
            passingMarks = subj.passingMarks,
            grade = subj.grade,
            isAbsent = subj.isAbsent,
            examDate = subj.examDate
        )
    }
    val settings = activeSettings.copy(
        academyName = summary.academyName.ifBlank { activeSettings.academyName }
    )
    return Triple(student, marks, settings)
}
