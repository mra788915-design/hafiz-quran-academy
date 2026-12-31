package com.example.ui.admin

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.OnlineAdmissionStore
import com.example.ui.AcademyViewModel
import com.example.ui.components.PremiumGoldAccentRule
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.premiumBounceClickable
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.ChallanPdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val REPORT_COURSE_FILTERS = listOf(
    "All Courses",
    "Noorani Qaida",
    "Nazra with Tajweed",
    "Hifz-ul-Quran",
    "Tarjuma & Tafseer"
)
private val REPORT_PERIOD_FILTERS = listOf("This Month", "Today", "Last 30 Days", "All Time")

/**
 * Admin-Only Reports Center implementing the 5 Categories & 26 Reports specified in HQA PDF.
 * Matches the 3x2 category grid, filter chips, report rows with Preview/Print/PDF/Excel actions,
 * and sticky bottom Print/PDF/Excel toolbar.
 */
@Composable
fun ReportsAndAnalyticsScreen(viewModel: AcademyViewModel) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val admissionStore = remember(context) { OnlineAdmissionStore.getInstance(context) }

    val admissionApps by admissionStore.applications.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle(initialValue = emptyList())
    val teachers by viewModel.teachers.collectAsStateWithLifecycle(initialValue = emptyList())
    val attendance by viewModel.allAttendance.collectAsStateWithLifecycle(initialValue = emptyList())
    val teacherAtt by viewModel.teacherAttendance.collectAsStateWithLifecycle(initialValue = emptyList())
    val quranLogs by viewModel.quranProgressList.collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.payments.collectAsStateWithLifecycle(initialValue = emptyList())
    val challans by viewModel.challans.collectAsStateWithLifecycle(initialValue = emptyList())
    val examMarks by viewModel.examMarks.collectAsStateWithLifecycle(initialValue = emptyList())
    val userAccounts by viewModel.allUserAccounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by viewModel.academySettings.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(ReportCategory.ADMISSION) }
    var courseFilter by remember { mutableStateOf("All Courses") }
    var periodFilter by remember { mutableStateOf("This Month") }
    var teacherFilter by remember { mutableStateOf("All Teachers") }
    var previewReport by remember { mutableStateOf<AdminReportItem?>(null) }
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }

    val teacherOptions = remember(teachers) { listOf("All Teachers") + teachers.map { it.fullName }.distinct() }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val csvSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingCsvContent
        if (uri != null && csv != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                Toast.makeText(context, "Excel/CSV report saved!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Save failed: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
        pendingCsvContent = null
    }

    val bundle = remember(
        admissionApps, students, teachers, attendance, teacherAtt, quranLogs,
        challans, payments, examMarks, userAccounts, courseFilter, periodFilter, teacherFilter
    ) {
        AdminReportDataBundle(
            admissionApps = admissionApps,
            students = students,
            teachers = teachers,
            attendance = attendance,
            teacherAttendance = teacherAtt,
            quranLogs = quranLogs,
            challans = challans,
            payments = payments,
            examMarks = examMarks,
            userAccounts = userAccounts,
            courseFilter = courseFilter,
            periodFilter = periodFilter,
            teacherFilter = teacherFilter
        )
    }

    val categoryReports = remember(selectedCategory, bundle) {
        AdminReportsEngine.buildReportsForCategory(selectedCategory, bundle)
    }

    fun exportPdf(report: AdminReportItem) {
        val file = ChallanPdfGenerator.generateGeneralReportPdf(
            context = context,
            title = report.title,
            subtitle = "${report.summary} • Filter: $courseFilter / $periodFilter",
            headers = report.headers,
            rows = report.rows,
            settings = settings
        )
        ChallanPdfGenerator.printOrOpenPdf(context, file)
    }

    fun exportExcelCsv(report: AdminReportItem) {
        pendingCsvContent = AdminReportsEngine.toExcelCsv(report)
        csvSaver.launch("HQA_${report.key}_${today}.csv")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PremiumSectionHeader(
                    titleEn = "Select Report Category",
                    titleUr = "رپورٹ کی قسم منتخب کریں (صرف ایڈمن)"
                )
            }

            // 3x2 Category Grid matching Page 2 reference screenshot
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportCategoryCard(
                            category = ReportCategory.ADMISSION,
                            icon = Icons.Default.GroupAdd,
                            selected = selectedCategory == ReportCategory.ADMISSION,
                            onClick = { selectedCategory = ReportCategory.ADMISSION },
                            modifier = Modifier.weight(1f)
                        )
                        ReportCategoryCard(
                            category = ReportCategory.ENROLLMENTS,
                            icon = Icons.Default.Badge,
                            selected = selectedCategory == ReportCategory.ENROLLMENTS,
                            onClick = { selectedCategory = ReportCategory.ENROLLMENTS },
                            modifier = Modifier.weight(1f)
                        )
                        ReportCategoryCard(
                            category = ReportCategory.FEE,
                            icon = Icons.Default.Payments,
                            selected = selectedCategory == ReportCategory.FEE,
                            onClick = { selectedCategory = ReportCategory.FEE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportCategoryCard(
                            category = ReportCategory.ATTENDANCE,
                            icon = Icons.Default.EventAvailable,
                            selected = selectedCategory == ReportCategory.ATTENDANCE,
                            onClick = { selectedCategory = ReportCategory.ATTENDANCE },
                            modifier = Modifier.weight(1f)
                        )
                        ReportCategoryCard(
                            category = ReportCategory.EXAMS,
                            icon = Icons.Default.Assessment,
                            selected = selectedCategory == ReportCategory.EXAMS,
                            onClick = { selectedCategory = ReportCategory.EXAMS },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Filter Dropdown Row (Course / Period / Teacher)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactDropdownFilter(
                        label = courseFilter,
                        options = REPORT_COURSE_FILTERS,
                        onSelect = { courseFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                    CompactDropdownFilter(
                        label = periodFilter,
                        options = REPORT_PERIOD_FILTERS,
                        onSelect = { periodFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                    CompactDropdownFilter(
                        label = teacherFilter,
                        options = teacherOptions,
                        onSelect = { teacherFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                PremiumGoldAccentRule(height = 1.dp, alpha = 0.55f)
            }

            // Report Cards List
            items(categoryReports, key = { it.key }) { report ->
                AnimatedContent(
                    targetState = report,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                    label = "report_row_${report.key}"
                ) { r ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (r.isAlert) adaptiveWarningFg(isDark).copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (isDark) 2.dp else 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .premiumBounceClickable(onClick = { previewReport = r })
                            .testTag("report_row_${r.key}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = r.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (r.isAlert) {
                                        Icon(
                                            Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = adaptiveWarningFg(isDark),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = r.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (r.isAlert) adaptiveWarningFg(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { previewReport = r },
                                modifier = Modifier.testTag("report_preview_${r.key}")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = "Preview", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { exportPdf(r) },
                                modifier = Modifier.testTag("report_print_${r.key}")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { exportPdf(r) },
                                modifier = Modifier.testTag("report_pdf_${r.key}")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { exportExcelCsv(r) },
                                modifier = Modifier.testTag("report_excel_${r.key}")
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = "Excel CSV", tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Action Bar (matches Page 2 screenshot)
        val primaryReport = categoryReports.firstOrNull()
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { primaryReport?.let(::exportPdf) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("reports_bottom_print_btn"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { primaryReport?.let(::exportPdf) },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealHeroEnd, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("export_report_pdf_btn"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { primaryReport?.let(::exportExcelCsv) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("export_report_csv_btn"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excel", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (previewReport != null) {
        val r = previewReport!!
        Dialog(
            onDismissRequest = { previewReport = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeepTealHeroStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text(r.urduTitle, fontFamily = JameelNooriNastaleeqFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GoldChampagne)
                                Text("${r.summary} • ${r.rows.size} row(s)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            }
                            IconButton(onClick = { previewReport = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp)) {
                                    r.headers.forEach { h ->
                                        Text(h, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (r.rows.isEmpty()) {
                            item {
                                Text(
                                    "No records match the current filters yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        } else {
                            items(r.rows) { row ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp)) {
                                        row.forEach { cell ->
                                            Text(cell, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = "${r.title}\n${r.summary}\n\n" + r.rows.joinToString("\n") { it.joinToString(" | ") }
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }, "Share Report"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Share") }
                        Button(
                            onClick = { exportPdf(r) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepTealHeroEnd, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) { Text("PDF / Print") }
                        OutlinedButton(
                            onClick = { exportExcelCsv(r) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Excel") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportCategoryCard(
    category: ReportCategory,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .premiumBounceClickable(onClick = onClick)
            .testTag("report_cat_${category.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = category.title,
                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = category.title.replace(" Reports", ""),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${category.reportCount} Reports",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactDropdownFilter(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(10.dp))
                .premiumBounceClickable(onClick = { expanded = true })
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, maxLines = 1) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
