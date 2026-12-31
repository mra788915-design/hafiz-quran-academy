package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AcademyAdmissionCourse
import com.example.data.local.AdmissionApplicationStatus
import com.example.data.local.DiscountApprovalStatus
import com.example.data.local.OnlineAdmissionApplication
import com.example.data.local.OnlineAdmissionStore
import com.example.data.models.AcademySettings
import com.example.data.models.FeeChallan
import com.example.ui.AcademyViewModel
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LightEmeraldHeroAccent
import com.example.ui.theme.LightEmeraldHeroEnd
import com.example.ui.theme.LightEmeraldHeroStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.ChallanPdfGenerator
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ADMISSION_GENDERS = listOf("Male", "Female")
private val ADMISSION_LANGUAGES = listOf("Urdu", "English")
private val ADMISSION_TYPES = listOf("3 Days Free Trial", "Direct Regular Admission")
private val TEACHER_PREFERENCES = listOf("Male Qari", "Female Qaria", "Any (Suggested)")
private val ADMISSION_TIMINGS = listOf(
    "Morning" to "Morning (8:00 AM - 12:00 PM)",
    "Afternoon" to "Afternoon (1:00 PM - 4:30 PM)",
    "Evening" to "Evening (5:00 PM - 8:00 PM)",
    "Weekend Only" to "Weekend Only (Sat & Sun)"
)
private val PRIOR_KNOWLEDGE_OPTIONS = listOf(
    "Complete Beginner",
    "Basic Arabic Letters",
    "Completed Qaida",
    "Nazra Completed (Basic Tajweed)",
    "Memorized Some Surahs / Juz"
)
private val COUNTRY_SUGGESTIONS = listOf("Pakistan", "UAE", "Saudi Arabia", "UK", "USA", "Canada")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineAdmissionFlowScreen(
    officialWhatsappNumber: String = OnlineAdmissionStore.DEFAULT_ACADEMY_WHATSAPP,
    academySettings: AcademySettings = AcademySettings(),
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val store = remember(context) { OnlineAdmissionStore.getInstance(context) }
    val numFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    // 0=Student, 1=Course, 2=Parent, 3=Review, 4=Success
    var step by remember { mutableIntStateOf(0) }
    var submittedApp by remember { mutableStateOf<OnlineAdmissionApplication?>(null) }
    var showStatusDialog by remember { mutableStateOf(false) }

    // Step 1: Student Info
    var photoUri by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var ageOrDob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var country by remember { mutableStateOf("Pakistan") }
    var city by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Urdu") }

    // Step 2: Course & Class Details
    val courseCatalog by store.courseCatalog.collectAsStateWithLifecycle()
    var admissionType by remember { mutableStateOf("3 Days Free Trial") }
    var selectedCourseName by remember { mutableStateOf("Hifz-ul-Quran") }
    val selectedCourse = remember(courseCatalog, selectedCourseName) {
        courseCatalog.find { it.name == selectedCourseName } ?: courseCatalog.getOrElse(2) { courseCatalog.first() }
    }
    var courseExpanded by remember { mutableStateOf(false) }
    var previousKnowledge by remember { mutableStateOf("Complete Beginner") }
    var knowledgeExpanded by remember { mutableStateOf(false) }
    var teacherPreference by remember { mutableStateOf("Male Qari") }
    var preferredTiming by remember { mutableStateOf("Evening") }
    var requiresFemaleTeacher by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf("0") }
    var discountReason by remember { mutableStateOf("") }

    // Step 3: Parent Info
    var parentName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+92") }
    var parentWhatsapp by remember { mutableStateOf("") }
    var guardianEmail by remember { mutableStateOf("") }
    var specialNotes by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    // Student can ONLY request a discount; initial challan is ALWAYS generated at FULL fee until Admin approves.
    val requestedDiscount = (discountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, selectedCourse.monthlyFee)
    val initialChallanPayable = selectedCourse.monthlyFee
    val previewSingleQrOnly = remember(initialChallanPayable) {
        val rounded = kotlin.math.round(initialChallanPayable).toInt()
        !(initialChallanPayable in 100.0..2000.0 &&
            kotlin.math.abs(initialChallanPayable - rounded) < 0.01 &&
            rounded % 100 == 0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Curved Deep-Emerald Top Header with 4-Step Progress Bar (matches Page 3 reference)
        Surface(
            color = Color.Transparent,
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            if (isDark) listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF126E69))
                            else listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd, LightEmeraldHeroAccent)
                        )
                    )
            ) {
                PremiumShimmerSheenOverlay(
                    tint = GoldChampagne,
                    maxAlpha = 0.09f,
                    durationMillis = 4800,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    if (step in 1..3) {
                                        step -= 1
                                        formError = null
                                    } else {
                                        onBackClick()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admission_header_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = GoldChampagne)
                            }
                            Column {
                                Text(
                                    text = "Online Admission Form",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (step < 4) "Step ${step + 1} of 4 • ${
                                        when (step) {
                                            0 -> "Student Info"
                                            1 -> "Course & Class Details"
                                            2 -> "Parent Info"
                                            else -> "Review & Confirm"
                                        }
                                    }" else "Application Submitted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldChampagne
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.9.dp, GoldChampagne.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .premiumBounceClickable(onClick = { showStatusDialog = true })
                                .testTag("admission_check_status_shortcut_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = GoldChampagne, modifier = Modifier.size(14.dp))
                                Text("Status", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                    }

                    // 4-Step Emerald & Gold Checkmark Stepper
                    if (step < 4) {
                        val labels = listOf("Student", "Course", "Parent", "Confirm")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            labels.forEachIndexed { idx, label ->
                                val completed = idx < step
                                val active = idx == step
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    completed -> Color(0xFFFBBF24)
                                                    active -> AmberCounterGlow
                                                    else -> Color.White.copy(alpha = 0.2f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (completed) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = DeepTealHeroStart, modifier = Modifier.size(16.dp))
                                        } else {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (active) DeepTealHeroStart else Color.White
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${idx + 1}. $label",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 10.sp
                                        ),
                                        color = if (active || completed) GoldChampagne else Color.White.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                }
                                if (idx < labels.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.5f)
                                            .height(2.dp)
                                            .padding(bottom = 14.dp)
                                            .background(
                                                if (idx < step) AmberCounterGlow else Color.White.copy(alpha = 0.28f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
                PremiumGoldAccentRule(
                    height = 1.6.dp,
                    alpha = 0.65f,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState >= initialState
                (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { if (forward) it / 6 else -it / 6 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { if (forward) -it / 8 else it / 8 })
            },
            label = "admission_4step_anim",
            modifier = Modifier.weight(1f)
        ) { currentStep ->
            if (currentStep == 4 && submittedApp != null) {
                AdmissionConfirmationContent(
                    application = submittedApp!!,
                    officialWhatsappNumber = officialWhatsappNumber,
                    academySettings = academySettings,
                    onCheckStatus = { showStatusDialog = true },
                    onSubmitAnother = {
                        photoUri = ""
                        fullName = ""
                        ageOrDob = ""
                        city = ""
                        parentName = ""
                        parentWhatsapp = ""
                        guardianEmail = ""
                        specialNotes = ""
                        discountInput = "0"
                        submittedApp = null
                        step = 0
                        formError = null
                    },
                    onDone = onBackClick
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = if (isDark) 3.dp else 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentStep) {
                                // STEP 1: STUDENT INFO
                                0 -> {
                                    PremiumSectionHeader(
                                        titleEn = "Student Information",
                                        titleUr = "طالب علم کی معلومات"
                                    )
                                    // Zero-permission Photo Picker
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .clickable {
                                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                                .testTag("admission_upload_photo_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (photoUri.isNotBlank()) {
                                                UriAvatarThumbnail(
                                                    uriString = photoUri,
                                                    contentDescription = "Student Photo",
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.AddAPhoto,
                                                    contentDescription = "Upload Photo",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Student Photo (Optional)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Tap circle to pick from Gallery via Android Photo Picker",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it; formError = null },
                                        label = { Text("Student Full Name *") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admission_full_name_input")
                                    )

                                    OutlinedTextField(
                                        value = ageOrDob,
                                        onValueChange = { ageOrDob = it; formError = null },
                                        label = { Text("Age or Date of Birth *") },
                                        placeholder = { Text("e.g. 9 or 2017-05-14") },
                                        leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admission_age_input")
                                    )

                                    Text("Gender • جنس", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        ADMISSION_GENDERS.forEach { g ->
                                            val selected = gender == g
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .premiumBounceClickable(onClick = {
                                                        gender = g
                                                        if (g == "Female") {
                                                            teacherPreference = "Female Qaria"
                                                            requiresFemaleTeacher = true
                                                        }
                                                    })
                                                    .testTag("admission_gender_${g.lowercase()}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = g,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = country,
                                            onValueChange = { country = it; formError = null },
                                            label = { Text("Country *") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("admission_country_input")
                                        )
                                        OutlinedTextField(
                                            value = city,
                                            onValueChange = { city = it; formError = null },
                                            label = { Text("City *") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("admission_city_input")
                                        )
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(COUNTRY_SUGGESTIONS) { c ->
                                            FilterChip(
                                                selected = country.equals(c, ignoreCase = true),
                                                onClick = {
                                                    country = c
                                                    countryCode = when (c) {
                                                        "UAE" -> "+971"
                                                        "Saudi Arabia" -> "+966"
                                                        "UK" -> "+44"
                                                        "USA", "Canada" -> "+1"
                                                        else -> "+92"
                                                    }
                                                },
                                                label = { Text(c, fontSize = 11.5.sp) }
                                            )
                                        }
                                    }

                                    Text("Preferred Language • زبان", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        ADMISSION_LANGUAGES.forEach { lang ->
                                            FilterChip(
                                                selected = language == lang,
                                                onClick = { language = lang },
                                                label = { Text(lang, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admission_lang_${lang.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                // STEP 2: COURSE & CLASS DETAILS (Matches Page 3 Reference Screenshot!)
                                1 -> {
                                    PremiumSectionHeader(
                                        titleEn = "Course Preferences & Timing",
                                        titleUr = "کورس اور اوقات منتخب کریں"
                                    )

                                    Text("Admission Type • داخلے کی قسم", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        ADMISSION_TYPES.forEach { type ->
                                            val selected = admissionType == type
                                            val isTrial = type.contains("Trial")
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                border = BorderStroke(
                                                    width = if (selected) 1.6.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .premiumBounceClickable(onClick = { admissionType = type })
                                                    .testTag(if (isTrial) "admission_type_trial" else "admission_type_regular")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = type,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (selected) {
                                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    if (isTrial) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.secondary
                                                        ) {
                                                            Text(
                                                                text = "Recommended",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.onSecondary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Auto challan ready",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Course Dropdown with Exact Fees & Coming Soon badge
                                    ExposedDropdownMenuBox(
                                        expanded = courseExpanded,
                                        onExpandedChange = { courseExpanded = !courseExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = selectedCourse.displayLabel,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Select Course • کورس منتخب کریں") },
                                            leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExpanded) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .testTag("admission_course_dropdown")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = courseExpanded,
                                            onDismissRequest = { courseExpanded = false }
                                        ) {
                                            courseCatalog.forEach { courseItem ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(courseItem.name, fontWeight = FontWeight.Bold)
                                                                Text(
                                                                    "Rs. ${numFmt.format(courseItem.monthlyFee.toInt())} / month",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                            if (courseItem.isComingSoon) {
                                                                Surface(shape = RoundedCornerShape(6.dp), color = adaptiveWarningBg(isDark)) {
                                                                    Text(
                                                                        "Coming Soon",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                                        color = adaptiveWarningFg(isDark),
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedCourseName = courseItem.name
                                                        courseExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (selectedCourse.isComingSoon) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = adaptiveWarningBg(isDark),
                                            border = BorderStroke(1.dp, adaptiveWarningFg(isDark).copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Note: ${selectedCourse.name} batch (Rs. ${numFmt.format(selectedCourse.monthlyFee.toInt())}/mo) is Coming Soon — your application will be placed on the priority waitlist.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = adaptiveWarningFg(isDark),
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    // Live Auto-Challan Fee & QR Policy Preview
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Initial Challan (Full Fee):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text("Rs. ${numFmt.format(initialChallanPayable.toInt())}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                            }
                                            if (requestedDiscount > 0.0) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = adaptiveWarningBg(isDark),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                        Text(
                                                            "Discount Requested: Rs. ${numFmt.format(requestedDiscount.toInt())} (Pending Admin Approval)",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = adaptiveWarningFg(isDark)
                                                        )
                                                        Text(
                                                            "Not deducted yet. Challan updates only after Admin approves your request.",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = adaptiveWarningFg(isDark)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (previewSingleQrOnly) {
                                                    "QR Policy: ONLY Account-Number QR #1 (no amount) will print on challan."
                                                } else {
                                                    "QR Policy: Official Rs. ${numFmt.format(initialChallanPayable.toInt())} EasyPaisa QR ready."
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (previewSingleQrOnly) adaptiveWarningFg(isDark) else adaptiveSuccessFg(isDark)
                                            )
                                        }
                                    }

                                    // Previous Quran Knowledge Dropdown
                                    ExposedDropdownMenuBox(
                                        expanded = knowledgeExpanded,
                                        onExpandedChange = { knowledgeExpanded = !knowledgeExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = previousKnowledge,
                                            onValueChange = { previousKnowledge = it },
                                            label = { Text("Previous Quran Knowledge • سابقہ تعلیمی پس منظر") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = knowledgeExpanded) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                                .testTag("admission_knowledge_input")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = knowledgeExpanded,
                                            onDismissRequest = { knowledgeExpanded = false }
                                        ) {
                                            PRIOR_KNOWLEDGE_OPTIONS.forEach { preset ->
                                                DropdownMenuItem(
                                                    text = { Text(preset) },
                                                    onClick = {
                                                        previousKnowledge = preset
                                                        knowledgeExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Text("Teacher Preference • استاد کا انتخاب", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(TEACHER_PREFERENCES) { pref ->
                                            FilterChip(
                                                selected = teacherPreference == pref,
                                                onClick = {
                                                    teacherPreference = pref
                                                    if (pref == "Female Qaria") requiresFemaleTeacher = true
                                                },
                                                label = { Text(pref, fontWeight = FontWeight.SemiBold) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    Text("Preferred Class Timing • کلاس کا وقت", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ADMISSION_TIMINGS) { (timing, _) ->
                                            FilterChip(
                                                selected = preferredTiming == timing,
                                                onClick = { preferredTiming = timing },
                                                label = { Text(timing, fontWeight = FontWeight.SemiBold) },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("admission_timing_${timing.lowercase()}")
                                            )
                                        }
                                    }
                                    val timingWindow = ADMISSION_TIMINGS.firstOrNull { it.first == preferredTiming }?.second ?: preferredTiming
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Text(timingWindow, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                requiresFemaleTeacher = !requiresFemaleTeacher
                                                if (requiresFemaleTeacher) teacherPreference = "Female Qaria"
                                            }
                                    ) {
                                        Checkbox(
                                            checked = requiresFemaleTeacher,
                                            onCheckedChange = {
                                                requiresFemaleTeacher = it
                                                if (it) teacherPreference = "Female Qaria"
                                            }
                                        )
                                        Text(
                                            text = "Requires Female Teacher (Qaria) for Sister / Girl Student",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = discountInput,
                                        onValueChange = { discountInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Request Discount / Scholarship (PKR, Optional)") },
                                        supportingText = {
                                            Text("Admin approval required. Today's challan is generated at full fee.")
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admission_discount_input")
                                    )
                                    if (requestedDiscount > 0.0) {
                                        OutlinedTextField(
                                            value = discountReason,
                                            onValueChange = { discountReason = it },
                                            label = { Text("Reason for Discount Request (Optional)") },
                                            placeholder = { Text("e.g. Sibling studying, orphan / financial aid") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("admission_discount_reason_input")
                                        )
                                    }
                                }

                                // STEP 3: PARENT INFO
                                2 -> {
                                    PremiumSectionHeader(
                                        titleEn = "Parent / Guardian Info",
                                        titleUr = "والدین / سرپرست کی تفصیل"
                                    )

                                    OutlinedTextField(
                                        value = parentName,
                                        onValueChange = { parentName = it; formError = null },
                                        label = { Text("Guardian Full Name *") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admission_parent_name_input")
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = countryCode,
                                            onValueChange = { countryCode = it },
                                            label = { Text("Code") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.width(86.dp)
                                        )
                                        OutlinedTextField(
                                            value = parentWhatsapp,
                                            onValueChange = { parentWhatsapp = it; formError = null },
                                            label = { Text("WhatsApp Number *") },
                                            placeholder = { Text("3XX-XXXXXXX") },
                                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("admission_parent_whatsapp_input")
                                        )
                                    }

                                    OutlinedTextField(
                                        value = guardianEmail,
                                        onValueChange = { guardianEmail = it },
                                        label = { Text("Email Address (Optional)") },
                                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = specialNotes,
                                        onValueChange = { specialNotes = it },
                                        label = { Text("Special Notes / Requests (Optional)") },
                                        placeholder = { Text("e.g. Prefer Nazra revision first, sibling discount...") },
                                        minLines = 3,
                                        maxLines = 5,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // STEP 4: REVIEW & CONFIRM
                                else -> {
                                    PremiumSectionHeader(
                                        titleEn = "Review & Confirm",
                                        titleUr = "تصدیق اور جمع کروائیں"
                                    )

                                    ReviewSummaryBlock("Student", "$fullName ($ageOrDob • $gender)\n$city, $country • Language: $language")
                                    ReviewSummaryBlock(
                                        "Course & Class",
                                        "${selectedCourse.name}${if (selectedCourse.isComingSoon) " (Coming Soon Waitlist)" else ""}\n" +
                                            "Type: $admissionType\nTeacher: $teacherPreference • Timing: $preferredTiming\n" +
                                            "Previous: ${previousKnowledge.ifBlank { "None" }}"
                                    )
                                    ReviewSummaryBlock(
                                        "Parent / Guardian",
                                        "$parentName\nWhatsApp: $countryCode $parentWhatsapp" +
                                            (if (guardianEmail.isNotBlank()) "\nEmail: $guardianEmail" else "") +
                                            (if (specialNotes.isNotBlank()) "\nNotes: $specialNotes" else "")
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = adaptiveInfoBg(isDark),
                                        border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("Auto-Generated Challan Summary", fontWeight = FontWeight.Bold, color = adaptiveInfoFg(isDark))
                                            Text("Monthly Tuition: Rs. ${numFmt.format(selectedCourse.monthlyFee.toInt())}", style = MaterialTheme.typography.bodySmall)
                                            if (requestedDiscount > 0.0) {
                                                Text(
                                                    "Discount Request: Rs. ${numFmt.format(requestedDiscount.toInt())} (Pending Admin Approval)" +
                                                        (if (discountReason.isNotBlank()) " — $discountReason" else ""),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = adaptiveWarningFg(isDark)
                                                )
                                            }
                                            Text(
                                                "Initial Challan Payable: Rs. ${numFmt.format(initialChallanPayable.toInt())} • " +
                                                    if (previewSingleQrOnly) "Single Account-Only QR #1" else "Exact Fixed-Amount QR",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (formError != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = adaptiveErrorBg(isDark),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formError!!,
                                        color = adaptiveErrorFg(isDark),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Navigation Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentStep > 0) {
                            OutlinedButton(
                                onClick = { step -= 1; formError = null },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("admission_prev_step_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Back", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                when (currentStep) {
                                    0 -> {
                                        when {
                                            fullName.trim().length < 2 -> formError = "Please enter the student's full name."
                                            ageOrDob.trim().isBlank() -> formError = "Please enter student age or date of birth."
                                            country.trim().isBlank() || city.trim().isBlank() -> formError = "Please enter both country and city."
                                            else -> { step = 1; formError = null }
                                        }
                                    }
                                    1 -> { step = 2; formError = null }
                                    2 -> {
                                        val digits = (countryCode + parentWhatsapp).filter { it.isDigit() }
                                        when {
                                            parentName.trim().length < 2 -> formError = "Please enter guardian name."
                                            digits.length < 10 -> formError = "Please enter a valid WhatsApp phone number."
                                            else -> { step = 3; formError = null }
                                        }
                                    }
                                    else -> {
                                        val fullWa = "${countryCode.trim()} ${parentWhatsapp.trim()}".trim()
                                        val saved = store.submitApplication(
                                            photoUri = photoUri,
                                            fullName = fullName,
                                            age = ageOrDob,
                                            gender = gender,
                                            course = selectedCourse.name,
                                            preferredTiming = preferredTiming,
                                            parentName = parentName,
                                            parentWhatsapp = fullWa,
                                            previousKnowledge = previousKnowledge,
                                            country = country,
                                            city = city,
                                            language = language,
                                            admissionType = admissionType,
                                            teacherPreference = teacherPreference,
                                            requiresFemaleTeacher = requiresFemaleTeacher,
                                            guardianEmail = guardianEmail,
                                            specialNotes = specialNotes,
                                            requestedDiscountAmount = requestedDiscount,
                                            discountRequestNote = discountReason
                                        )
                                        submittedApp = saved
                                        step = 4
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) {
                                    if (currentStep == 3) DeepTealHeroEnd else DeepTealHeroStart
                                } else {
                                    if (currentStep == 3) LightEmeraldHeroEnd else LightEmeraldHeroStart
                                },
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .heightIn(min = 52.dp)
                                .testTag("admission_next_submit_btn")
                        ) {
                            Text(
                                text = when (currentStep) {
                                    0 -> "Next: Course Details"
                                    1 -> "Next: Parent Info"
                                    2 -> "Next: Review & Confirm"
                                    else -> "Submit & Generate Challan"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (currentStep == 3) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    if (showStatusDialog) {
        AdmissionStatusLookupDialog(
            store = store,
            prefillQuery = submittedApp?.id ?: "",
            onDismiss = { showStatusDialog = false }
        )
    }
}

@Composable
private fun ReviewSummaryBlock(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun AdmissionConfirmationContent(
    application: OnlineAdmissionApplication,
    officialWhatsappNumber: String,
    academySettings: AcademySettings,
    onCheckStatus: () -> Unit,
    onSubmitAnother: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val numFmt = remember { NumberFormat.getNumberInstance(Locale.US) }
    val autoChallan = remember(application) { OnlineAdmissionStore.buildAutoChallan(application) }
    val matchedEasyPaisaAmt = remember(autoChallan, academySettings) {
        QrCodeGenerator.matchedOfficialEasyPaisaAmount(autoChallan, academySettings)
    }
    val singleQrOnly = remember(autoChallan, academySettings) {
        QrCodeGenerator.shouldUseSingleAccountOnlyQr(autoChallan, academySettings)
    }
    val qrBitmap = remember(autoChallan, academySettings) {
        runCatching {
            QrCodeGenerator.loadChallanQrBitmap(
                context = context,
                challan = autoChallan,
                settings = academySettings,
                sizePx = 280
            )
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, GoldChampagne),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        ) {
            val confirmDark = LocalIsDarkTheme.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            if (confirmDark) listOf(DeepTealHeroStart, DeepTealHeroEnd)
                            else listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd)
                        )
                    )
            ) {
                PremiumShimmerSheenOverlay(
                    tint = GoldChampagne,
                    maxAlpha = 0.16f,
                    durationMillis = 3800,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Submitted", tint = AmberCounterGlow, modifier = Modifier.size(52.dp))
                    Text(
                        text = "ماشاءاللہ! درخواست جمع ہو گئی",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = GoldChampagne
                    )
                    Text("Application Submitted!", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepTealCard,
                        border = BorderStroke(1.dp, AmberCounterGlow)
                    ) {
                        Text(
                            text = application.id,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AmberCounterGlow,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("admission_confirmation_id")
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFFEF3C7)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.HourglassTop, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(14.dp))
                            Text(
                                text = "Status: ${application.status.labelEn}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                }
            }
        }

        // AUTO-GENERATED FEE CHALLAN PREVIEW CARD (Respects Single Account-Only QR Rule!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth().testTag("admission_auto_challan_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Auto-Generated Fee Challan", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                        Text("#${autoChallan.challanNumber} • ${application.course}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Rs. ${numFmt.format(autoChallan.totalPayable.toInt())}", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }

                HorizontalDivider()

                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Payment QR Code",
                        modifier = Modifier.size(152.dp).background(Color.White, RoundedCornerShape(10.dp)).padding(8.dp)
                    )
                }
                if (application.hasPendingDiscountRequest) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = adaptiveWarningBg(LocalIsDarkTheme.current),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Discount Request: Rs. ${numFmt.format(application.requestedDiscountAmount.toInt())} (Pending Admin Approval). Initial challan is issued at full fee Rs. ${numFmt.format(autoChallan.totalPayable.toInt())}.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = adaptiveWarningFg(LocalIsDarkTheme.current),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = when {
                        matchedEasyPaisaAmt != null && application.discountAmount > 0.0 ->
                            "Official EasyPaisa Fixed-Amount QR (Rs. ${numFmt.format(matchedEasyPaisaAmt)} After Discount)"
                        matchedEasyPaisaAmt != null ->
                            "Official EasyPaisa Fixed-Amount QR (Rs. ${numFmt.format(matchedEasyPaisaAmt)})"
                        singleQrOnly ->
                            "Single Account-Only QR (No Amount Embedded) • Enter Rs. ${numFmt.format(autoChallan.totalPayable.toInt())}"
                        else ->
                            "Official EasyPaisa Account QR • Pay Rs. ${numFmt.format(autoChallan.totalPayable.toInt())}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.secondary
                )

                OutlinedButton(
                    onClick = {
                        runCatching {
                            val file = ChallanPdfGenerator.generateThreeCopyChallanPdf(context, autoChallan, academySettings)
                            ChallanPdfGenerator.printOrOpenPdf(context, file)
                        }.onFailure {
                            Toast.makeText(context, "Could not open challan PDF: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admission_print_challan_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Print / Download Auto Challan PDF", fontWeight = FontWeight.Bold)
                }
            }
        }

        // One-Tap WhatsApp Confirmation Button
        Button(
            onClick = { sendApplicationOnWhatsapp(context, application, officialWhatsappNumber) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("admission_send_whatsapp_btn")
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Send Application on WhatsApp", fontWeight = FontWeight.Bold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCheckStatus,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Check Status", fontWeight = FontWeight.Bold) }
            FilledTonalButton(
                onClick = onDone,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Back to Home", fontWeight = FontWeight.Bold) }
        }
        TextButton(onClick = onSubmitAnother) { Text("Submit another application") }
    }
}

private fun sendApplicationOnWhatsapp(
    context: Context,
    app: OnlineAdmissionApplication,
    officialWhatsappNumber: String
) {
    val cleanNumber = OnlineAdmissionStore.formatWhatsappDigits(officialWhatsappNumber)
    val message = buildString {
        appendLine("Assalamu Alaikum Hafiz Quran Academy,")
        appendLine("I have submitted an Online Admission application.")
        appendLine()
        appendLine("Application ID: ${app.id}")
        appendLine("Challan ID: ${app.generatedChallanId}")
        appendLine("Type: ${app.admissionType}")
        appendLine("Student Name: ${app.fullName}")
        appendLine("Age / Gender: ${app.age} • ${app.gender}")
        appendLine("Location: ${app.city}, ${app.country} (${app.language})")
        appendLine("Course: ${app.course} (Challan Fee: Rs. ${app.netPayable.toInt()}/mo)")
        if (app.hasPendingDiscountRequest) {
            appendLine("Discount Requested: Rs. ${app.requestedDiscountAmount.toInt()} (Pending Admin Approval)")
            if (app.discountRequestNote.isNotBlank()) appendLine("Discount Reason: ${app.discountRequestNote}")
        }
        appendLine("Teacher Pref: ${app.teacherPreference}")
        appendLine("Timing: ${app.preferredTiming}")
        if (app.previousKnowledge.isNotBlank()) appendLine("Previous Knowledge: ${app.previousKnowledge}")
        appendLine("Parent: ${app.parentName} (${app.parentWhatsapp})")
        if (app.specialNotes.isNotBlank()) appendLine("Notes: ${app.specialNotes}")
    }
    val encoded = URLEncoder.encode(message, "UTF-8")
    val url = "https://wa.me/$cleanNumber?text=$encoded"
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "WhatsApp is not installed on this device.", Toast.LENGTH_SHORT).show() }
}

@Composable
fun AdmissionStatusLookupDialog(
    store: OnlineAdmissionStore,
    prefillQuery: String = "",
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var query by remember { mutableStateOf(prefillQuery) }
    val results = remember(query) { store.findByIdOrPhone(query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Check Admission Status", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Application ID, Challan ID, or Phone") },
                    placeholder = { Text("ADM-2026-001 or 03XX...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admission_status_query_input")
                )
                if (query.isNotBlank() && results.isEmpty()) {
                    Text(
                        text = "No application found matching \"$query\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                results.take(4).forEach { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.id, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = app.status.labelEn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when (app.status) {
                                        AdmissionApplicationStatus.APPROVED -> adaptiveSuccessFg(isDark)
                                        AdmissionApplicationStatus.REJECTED -> adaptiveErrorFg(isDark)
                                        AdmissionApplicationStatus.TRIAL -> adaptiveInfoFg(isDark)
                                        AdmissionApplicationStatus.PENDING -> adaptiveWarningFg(isDark)
                                    }
                                )
                            }
                            Text("${app.fullName} • ${app.course} (${app.preferredTiming})", style = MaterialTheme.typography.bodySmall)
                            Text(
                                buildString {
                                    append("Fee: Rs. ${app.netPayable.toInt()} • ${if (app.feePaid) "Fee Paid" else "Fee Pending"}")
                                    when (app.discountApprovalStatus) {
                                        DiscountApprovalStatus.PENDING -> append(" • Discount Req Rs. ${app.requestedDiscountAmount.toInt()} (Pending)")
                                        DiscountApprovalStatus.APPROVED -> append(" • Approved Disc: Rs. ${app.discountAmount.toInt()}")
                                        DiscountApprovalStatus.REJECTED -> append(" • Discount Rejected")
                                        DiscountApprovalStatus.NONE -> Unit
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (app.status == AdmissionApplicationStatus.APPROVED && app.generatedStudentId.isNotBlank()) {
                                Text(
                                    text = "Student ID: ${app.generatedStudentId}\nTemp Password: ${app.generatedTempPassword}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun OnlineAdmissionsAdminScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val store = remember(context) { OnlineAdmissionStore.getInstance(context) }
    val applications by store.applications.collectAsStateWithLifecycle()
    val courseCatalog by store.courseCatalog.collectAsStateWithLifecycle()
    val settings by viewModel.academySettings.collectAsStateWithLifecycle()
    var filterStatus by remember { mutableStateOf(AdmissionApplicationStatus.PENDING) }
    var approvedDialogApp by remember { mutableStateOf<OnlineAdmissionApplication?>(null) }
    var discountDialogApp by remember { mutableStateOf<OnlineAdmissionApplication?>(null) }
    var adminDiscountInput by remember { mutableStateOf("") }
    var showEditFeesDialog by remember { mutableStateOf(false) }

    val filtered = remember(applications, filterStatus) {
        applications.filter { it.status == filterStatus }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumSectionHeader(
            titleEn = "Online Admissions (${applications.size})",
            titleUr = "آن لائن داخلہ درخواستیں"
        )

        FilledTonalButton(
            onClick = { showEditFeesDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("admin_edit_course_fees_btn")
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Edit Admission Course Fees", fontWeight = FontWeight.Bold)
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdmissionApplicationStatus.entries) { st ->
                val count = applications.count { it.status == st }
                FilterChip(
                    selected = filterStatus == st,
                    onClick = { filterStatus = st },
                    label = { Text("${st.labelEn.substringBefore(" ")} ($count)", fontWeight = FontWeight.SemiBold, maxLines = 1) },
                    modifier = Modifier.testTag("admin_adm_filter_${st.name.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyPlaceholderCard(
                    title = "No ${filterStatus.labelEn.lowercase()} applications",
                    subtitle = "Applications submitted from the public 4-step Online Admission form appear here.",
                    icon = Icons.Default.School
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { app ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("admin_adm_card_${app.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (app.photoUri.isNotBlank()) {
                                    UriAvatarThumbnail(uriString = app.photoUri, contentDescription = app.fullName, modifier = Modifier.size(48.dp).clip(CircleShape))
                                } else {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text("${app.id} • ${dateFmt.format(Date(app.submittedAtMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when (app.status) {
                                        AdmissionApplicationStatus.APPROVED -> adaptiveSuccessBg(isDark)
                                        AdmissionApplicationStatus.REJECTED -> adaptiveErrorBg(isDark)
                                        AdmissionApplicationStatus.TRIAL -> adaptiveInfoBg(isDark)
                                        AdmissionApplicationStatus.PENDING -> adaptiveWarningBg(isDark)
                                    }
                                ) {
                                    Text(
                                        text = app.status.labelEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = when (app.status) {
                                            AdmissionApplicationStatus.APPROVED -> adaptiveSuccessFg(isDark)
                                            AdmissionApplicationStatus.REJECTED -> adaptiveErrorFg(isDark)
                                            AdmissionApplicationStatus.TRIAL -> adaptiveInfoFg(isDark)
                                            AdmissionApplicationStatus.PENDING -> adaptiveWarningFg(isDark)
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text("${app.admissionType} • ${app.course} • ${app.preferredTiming}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("Age ${app.age} (${app.gender}) • ${app.city}, ${app.country} • ${app.language}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Parent: ${app.parentName} • WA: ${app.parentWhatsapp}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                buildString {
                                    append("Challan: ${app.generatedChallanId} • Payable Rs. ${app.netPayable.toInt()}")
                                    if (app.discountAmount > 0.0) append(" (Full Rs. ${app.monthlyFee.toInt()} - Disc Rs. ${app.discountAmount.toInt()})")
                                    append(" • ${if (app.feePaid) "Fee Paid" else "Fee Pending"}")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (app.feePaid) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)
                            )

                            // Admin-Only Discount Approval Panel
                            if (app.requestedDiscountAmount > 0.0 || app.discountAmount > 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when (app.discountApprovalStatus) {
                                        DiscountApprovalStatus.APPROVED -> adaptiveSuccessBg(isDark)
                                        DiscountApprovalStatus.REJECTED -> adaptiveErrorBg(isDark)
                                        else -> adaptiveWarningBg(isDark)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when (app.discountApprovalStatus) {
                                            DiscountApprovalStatus.APPROVED -> adaptiveSuccessFg(isDark)
                                            DiscountApprovalStatus.REJECTED -> adaptiveErrorFg(isDark)
                                            else -> adaptiveWarningFg(isDark)
                                        }.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_discount_panel_${app.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val fgColor = when (app.discountApprovalStatus) {
                                                DiscountApprovalStatus.APPROVED -> adaptiveSuccessFg(isDark)
                                                DiscountApprovalStatus.REJECTED -> adaptiveErrorFg(isDark)
                                                else -> adaptiveWarningFg(isDark)
                                            }
                                            Text(
                                                text = when (app.discountApprovalStatus) {
                                                    DiscountApprovalStatus.APPROVED -> "Discount Approved: Rs. ${app.discountAmount.toInt()}"
                                                    DiscountApprovalStatus.REJECTED -> "Discount Request Rejected (Rs. ${app.requestedDiscountAmount.toInt()})"
                                                    else -> "Discount Request: Rs. ${app.requestedDiscountAmount.toInt()}"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = fgColor
                                            )
                                            Text(
                                                text = app.discountApprovalStatus.labelEn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = fgColor
                                            )
                                        }
                                        if (app.discountRequestNote.isNotBlank()) {
                                            Text(
                                                text = "Reason: ${app.discountRequestNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (app.hasPendingDiscountRequest) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        store.rejectDiscount(app.id)
                                                        Toast.makeText(context, "Discount rejected — full fee challan kept.", Toast.LENGTH_SHORT).show()
                                                    },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = adaptiveErrorFg(isDark)),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_discount_reject_${app.id}")
                                                ) {
                                                    Text("Reject Disc.", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Button(
                                                    onClick = {
                                                        adminDiscountInput = app.requestedDiscountAmount.toInt().toString()
                                                        discountDialogApp = app
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_discount_approve_${app.id}")
                                                ) {
                                                    Text("Approve Disc.", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val ch = OnlineAdmissionStore.buildAutoChallan(app)
                                        val f = ChallanPdfGenerator.generateThreeCopyChallanPdf(context, ch, settings)
                                        ChallanPdfGenerator.printOrOpenPdf(context, f)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Challan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        store.markFeePaid(app.id, !app.feePaid, if (!app.feePaid) "Verified by Admin" else "")
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(
                                        if (app.feePaid) Icons.Default.CheckCircle else Icons.Default.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (app.feePaid) "Paid" else "Mark Paid", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (app.status == AdmissionApplicationStatus.PENDING || app.status == AdmissionApplicationStatus.TRIAL) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            store.rejectApplication(app.id)
                                            Toast.makeText(context, "${app.id} rejected", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = adaptiveErrorFg(isDark)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_adm_reject_${app.id}")
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reject", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            val (studentId, tempPass) = OnlineAdmissionStore.generateStudentCredentials(app)
                                            val approved = store.approveApplication(app.id, studentId, tempPass)
                                            viewModel.admitStudent(
                                                fullName = app.fullName,
                                                guardianName = app.parentName,
                                                dateOfBirth = app.age,
                                                admissionDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                                gender = app.gender,
                                                contactNumber = app.parentWhatsapp,
                                                alternateContact = "",
                                                address = "${app.city}, ${app.country}".trim(' ', ','),
                                                classId = "online_class",
                                                className = app.preferredTiming,
                                                teacherId = "",
                                                teacherName = app.teacherPreference,
                                                quranLevel = app.course,
                                                monthlyFee = app.netPayable,
                                                feeCategory = if (app.discountAmount > 0) "Scholarship" else "Regular",
                                                isFsEligible = false,
                                                notes = "Online Admission ${app.id} • ${app.admissionType}",
                                                parentUsername = studentId,
                                                parentPassword = tempPass,
                                                photoUri = app.photoUri,
                                                admissionFee = 0.0,
                                                collectAdmissionFeeNow = false,
                                                onSuccess = {}
                                            )
                                            approvedDialogApp = approved
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_adm_approve_${app.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve", fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (app.status == AdmissionApplicationStatus.APPROVED && app.generatedStudentId.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = adaptiveSuccessBg(isDark),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Student ID: ${app.generatedStudentId}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = adaptiveSuccessFg(isDark))
                                            Text("Temp Password: ${app.generatedTempPassword}", style = MaterialTheme.typography.labelSmall, color = adaptiveSuccessFg(isDark))
                                        }
                                        IconButton(onClick = {
                                            val shareText = "Assalamu Alaikum ${app.parentName},\nYour admission (${app.id}) at Hafiz Quran Academy is APPROVED!\nStudent: ${app.fullName}\nStudent ID: ${app.generatedStudentId}\nTemp Password: ${app.generatedTempPassword}\nChallan: ${app.generatedChallanId} (Rs. ${app.netPayable.toInt()})"
                                            val waUrl = "https://wa.me/${OnlineAdmissionStore.formatWhatsappDigits(app.parentWhatsapp)}?text=${URLEncoder.encode(shareText, "UTF-8")}"
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))) }
                                                .onFailure { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText) }, "Share Credentials")) }
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share Credentials", tint = adaptiveSuccessFg(isDark))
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

    if (approvedDialogApp != null) {
        val approved = approvedDialogApp!!
        AlertDialog(
            onDismissRequest = { approvedDialogApp = null },
            icon = { Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Admission Approved!", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Student ${approved.fullName} (${approved.id}) has been approved and enrolled.")
                    Surface(shape = RoundedCornerShape(12.dp), color = adaptiveSuccessBg(isDark), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Student ID: ${approved.generatedStudentId}", fontWeight = FontWeight.Bold, color = adaptiveSuccessFg(isDark))
                            Text("Temp Password: ${approved.generatedTempPassword}", fontWeight = FontWeight.Bold, color = adaptiveSuccessFg(isDark))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val shareText = "Assalamu Alaikum ${approved.parentName},\nYour admission (${approved.id}) at Hafiz Quran Academy is APPROVED!\nStudent ID: ${approved.generatedStudentId}\nTemp Password: ${approved.generatedTempPassword}"
                        val waUrl = "https://wa.me/${OnlineAdmissionStore.formatWhatsappDigits(approved.parentWhatsapp)}?text=${URLEncoder.encode(shareText, "UTF-8")}"
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))) }
                        approvedDialogApp = null
                    }
                ) { Text("Send via WhatsApp") }
            },
            dismissButton = { TextButton(onClick = { approvedDialogApp = null }) { Text("Done") } }
        )
    }

    if (discountDialogApp != null) {
        val target = discountDialogApp!!
        val parsed = (adminDiscountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, target.monthlyFee)
        val updatedPayable = (target.monthlyFee - parsed).coerceAtLeast(0.0)
        val previewChallan = OnlineAdmissionStore.buildAutoChallan(
            target.copy(
                discountAmount = parsed,
                discountApprovalStatus = if (parsed > 0.0) DiscountApprovalStatus.APPROVED else DiscountApprovalStatus.NONE
            )
        )
        val previewMatchedAmount = QrCodeGenerator.matchedOfficialEasyPaisaAmount(previewChallan, settings)
        AlertDialog(
            onDismissRequest = { discountDialogApp = null },
            icon = { Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Approve Discount Request", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${target.fullName} (${target.id}) • Course Fee: Rs. ${target.monthlyFee.toInt()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Requested Discount: Rs. ${target.requestedDiscountAmount.toInt()}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = adaptiveWarningFg(isDark)
                    )
                    OutlinedTextField(
                        value = adminDiscountInput,
                        onValueChange = { adminDiscountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Admin-Approved Discount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_approve_discount_input")
                    )
                    Text(
                        text = buildString {
                            append("Updated Challan Payable: Rs. ${updatedPayable.toInt()}")
                            if (previewMatchedAmount != null) {
                                append("\n(Exact EasyPaisa QR for Rs. $previewMatchedAmount will print on PDF)")
                            } else {
                                append("\n(Single Account-Only QR #1 will print on PDF)")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.approveDiscount(target.id, parsed)
                        Toast.makeText(
                            context,
                            "Discount of Rs. ${parsed.toInt()} approved. Challan updated to Rs. ${updatedPayable.toInt()}.",
                            Toast.LENGTH_LONG
                        ).show()
                        discountDialogApp = null
                    },
                    modifier = Modifier.testTag("admin_confirm_approve_discount_btn")
                ) { Text("Confirm Approval") }
            },
            dismissButton = {
                TextButton(onClick = { discountDialogApp = null }) { Text("Cancel") }
            }
        )
    }

    if (showEditFeesDialog) {
        EditCourseFeesDialog(
            courses = courseCatalog,
            onSave = { updatedFees ->
                store.updateCourseFees(updatedFees)
                Toast.makeText(context, "Admission course fees updated!", Toast.LENGTH_SHORT).show()
                showEditFeesDialog = false
            },
            onResetDefaults = {
                store.resetDefaultCourseFees()
                Toast.makeText(context, "Course fees reset to defaults.", Toast.LENGTH_SHORT).show()
                showEditFeesDialog = false
            },
            onDismiss = { showEditFeesDialog = false }
        )
    }
}

@Composable
private fun EditCourseFeesDialog(
    courses: List<AcademyAdmissionCourse>,
    onSave: (Map<String, Double>) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val feeInputs = remember(courses) {
        mutableStateMapOf<String, String>().apply {
            courses.forEach { put(it.name, it.monthlyFee.toInt().toString()) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Edit Admission Course Fees", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Increase or decrease monthly fees (PKR). Changes update both the public Online Admission Form and Admin admission dropdown immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                courses.forEach { course ->
                    val raw = feeInputs[course.name] ?: course.monthlyFee.toInt().toString()
                    val currentVal = raw.toIntOrNull() ?: course.monthlyFee.toInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (course.isComingSoon) "${course.name} (Coming Soon)" else course.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (currentVal - 100).coerceAtLeast(0)
                                        feeInputs[course.name] = next.toString()
                                    },
                                    modifier = Modifier.testTag("fee_dec_${course.name.replace(" ", "_").lowercase(Locale.US)}")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease ${course.name} fee by 100")
                                }
                                OutlinedTextField(
                                    value = raw,
                                    onValueChange = { input ->
                                        feeInputs[course.name] = input.filter { it.isDigit() }
                                    },
                                    label = { Text("PKR / mo") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fee_input_${course.name.replace(" ", "_").lowercase(Locale.US)}")
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (currentVal + 100).coerceAtMost(1_000_000)
                                        feeInputs[course.name] = next.toString()
                                    },
                                    modifier = Modifier.testTag("fee_inc_${course.name.replace(" ", "_").lowercase(Locale.US)}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase ${course.name} fee by 100")
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reset Defaults", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = courses.associate { course ->
                        val parsed = (feeInputs[course.name]?.toDoubleOrNull() ?: course.monthlyFee)
                            .coerceIn(0.0, 1_000_000.0)
                        course.name to parsed
                    }
                    onSave(result)
                },
                modifier = Modifier.testTag("admin_save_course_fees_btn")
            ) {
                Text("Save Fees", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun UriAvatarThumbnail(
    uriString: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = contentDescription, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
