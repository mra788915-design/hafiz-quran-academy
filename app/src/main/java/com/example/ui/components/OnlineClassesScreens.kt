package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.*
import com.example.live.InAppLiveClassroomDialog
import com.example.ui.AcademyViewModel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.ui.theme.formatBilingualUrduText
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun OnlineClassesManagementView(
    viewModel: AcademyViewModel,
    assignedClassesOverride: List<AcademyClass>? = null,
    isTeacherMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val allClasses by viewModel.classes.collectAsState(initial = emptyList())
    val allSessions by viewModel.onlineClasses.collectAsState(initial = emptyList())

    val availableClasses = remember(allClasses, assignedClassesOverride) {
        assignedClassesOverride ?: allClasses
    }
    val allowedClassIds = remember(availableClasses) {
        availableClasses.map { it.id }.toSet()
    }
    val visibleSessions = remember(allSessions, isTeacherMode, allowedClassIds) {
        val base = if (isTeacherMode) {
            allSessions.filter { it.classId in allowedClassIds }
        } else {
            allSessions
        }
        base.sortedWith(
            compareBy<OnlineClassSession> {
                when (it.status) {
                    OnlineClassStatus.LIVE_NOW -> 0
                    OnlineClassStatus.SCHEDULED -> 1
                    OnlineClassStatus.COMPLETED -> 2
                    OnlineClassStatus.CANCELLED -> 3
                }
            }.thenByDescending { it.updatedAt }
        )
    }

    var statusFilter by remember { mutableStateOf<OnlineClassStatus?>(null) }
    val filteredSessions = remember(visibleSessions, statusFilter) {
        if (statusFilter == null) visibleSessions
        else visibleSessions.filter { it.status == statusFilter }
    }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<OnlineClassSession?>(null) }
    var deletingSession by remember { mutableStateOf<OnlineClassSession?>(null) }
    var activeClassroomSession by remember { mutableStateOf<OnlineClassSession?>(null) }

    val liveCount = remember(visibleSessions) { visibleSessions.count { it.status == OnlineClassStatus.LIVE_NOW } }
    val scheduledCount = remember(visibleSessions) { visibleSessions.count { it.status == OnlineClassStatus.SCHEDULED } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (availableClasses.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingSession = null
                        showFormDialog = true
                    },
                    icon = { Icon(Icons.Default.VideoCall, contentDescription = "Schedule Online Class") },
                    text = { Text("New Online Class") },
                    modifier = Modifier.testTag("add_online_class_fab")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            PremiumGradientHeroCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (liveCount > 0) {
                                LivePulsingDot(color = Color(0xFFEF4444), size = 7.dp)
                            } else {
                                LivePulsingDot(color = Color(0xFF34D399), size = 6.dp)
                            }
                            Text(
                                text = formatBilingualUrduText("Online Classes • آنلائن کلاسز", urduSizeMultiplier = 1.22f),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 25.sp
                                ),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$liveCount Live Now • $scheduledCount Scheduled • Built-In Video Studio, Sabaq Board & External Links",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1FAE5)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Duo,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${visibleSessions.size})") },
                    modifier = Modifier.testTag("online_filter_all")
                )
                FilterChip(
                    selected = statusFilter == OnlineClassStatus.LIVE_NOW,
                    onClick = { statusFilter = OnlineClassStatus.LIVE_NOW },
                    label = { Text("Live Now ($liveCount)") },
                    modifier = Modifier.testTag("online_filter_live")
                )
                FilterChip(
                    selected = statusFilter == OnlineClassStatus.SCHEDULED,
                    onClick = { statusFilter = OnlineClassStatus.SCHEDULED },
                    label = { Text("Scheduled ($scheduledCount)") },
                    modifier = Modifier.testTag("online_filter_scheduled")
                )
                FilterChip(
                    selected = statusFilter == OnlineClassStatus.COMPLETED,
                    onClick = { statusFilter = OnlineClassStatus.COMPLETED },
                    label = { Text("Completed") },
                    modifier = Modifier.testTag("online_filter_completed")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (availableClasses.isEmpty()) {
                EmptyPlaceholderCard(
                    title = "No Classes Available",
                    subtitle = if (isTeacherMode) {
                        "Ask Administration to assign a Halaqah before scheduling online sessions."
                    } else {
                        "Create a Halaqah / Class first to schedule online classes."
                    },
                    icon = Icons.Default.VideoCall
                )
            } else if (filteredSessions.isEmpty()) {
                EmptyPlaceholderCard(
                    title = "No Online Classes Yet",
                    subtitle = "Tap 'New Online Class' to add a Google Meet, Zoom, or WhatsApp link and notify parents.",
                    icon = Icons.Default.VideoCall
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredSessions, key = { it.id }) { session ->
                        OnlineClassSessionCard(
                            session = session,
                            canManage = true,
                            onJoinInApp = { activeClassroomSession = session },
                            onGoLive = {
                                viewModel.setOnlineClassStatus(session.id, OnlineClassStatus.LIVE_NOW)
                                if (session.platform == OnlineClassPlatform.IN_APP_LIVE) {
                                    activeClassroomSession = session.copy(status = OnlineClassStatus.LIVE_NOW)
                                }
                            },
                            onMarkCompleted = {
                                viewModel.setOnlineClassStatus(session.id, OnlineClassStatus.COMPLETED)
                            },
                            onEdit = {
                                editingSession = session
                                showFormDialog = true
                            },
                            onDelete = {
                                deletingSession = session
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFormDialog && availableClasses.isNotEmpty()) {
        CreateOrEditOnlineClassDialog(
            classes = if (isTeacherMode && editingSession != null) {
                availableClasses.filter { it.id == editingSession!!.classId }.ifEmpty { availableClasses }
            } else {
                availableClasses
            },
            existingSession = editingSession,
            onDismiss = {
                showFormDialog = false
                editingSession = null
            },
            onSave = { title, classId, platform, link, code, date, startTime, endTime, topic, status ->
                viewModel.createOrUpdateOnlineClass(
                    existingId = editingSession?.id,
                    title = title,
                    classId = classId,
                    platform = platform,
                    meetingLink = link,
                    meetingCode = code,
                    scheduledDate = date,
                    startTime = startTime,
                    endTime = endTime,
                    topicDescription = topic,
                    status = status
                ) {
                    showFormDialog = false
                    editingSession = null
                }
            }
        )
    }

    deletingSession?.let { session ->
        AlertDialog(
            onDismissRequest = { deletingSession = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Online Class?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${session.title}' for ${session.className} from all connected apps?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteOnlineClass(session.id)
                        deletingSession = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_delete_online_class_btn")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSession = null }) {
                    Text("Cancel")
                }
            }
        )
    }
    activeClassroomSession?.let { studioSession ->
        InAppLiveClassroomDialog(
            session = studioSession,
            viewModel = viewModel,
            isHost = true,
            onDismiss = { activeClassroomSession = null }
        )
    }
}

@Composable
fun ParentOnlineClassesView(
    sessions: List<OnlineClassSession>,
    childName: String,
    className: String,
    viewModel: AcademyViewModel? = null,
    linkedStudentIds: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val sorted = remember(sessions) {
        sessions.sortedWith(
            compareBy<OnlineClassSession> {
                when (it.status) {
                    OnlineClassStatus.LIVE_NOW -> 0
                    OnlineClassStatus.SCHEDULED -> 1
                    OnlineClassStatus.COMPLETED -> 2
                    OnlineClassStatus.CANCELLED -> 3
                }
            }.thenByDescending { it.updatedAt }
        )
    }
    var filter by remember { mutableStateOf<OnlineClassStatus?>(null) }
    val filtered = remember(sorted, filter) {
        if (filter == null) sorted else sorted.filter { it.status == filter }
    }
    val liveSession = remember(sorted) { sorted.firstOrNull { it.status == OnlineClassStatus.LIVE_NOW } }
    val context = LocalContext.current
    var activeParentClassroom by remember { mutableStateOf<OnlineClassSession?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        if (liveSession != null) {
            PremiumGradientHeroCard(
                cornerRadius = 20.dp,
                gradientColors = listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0D9488)),
                borderColor = Color(0xFF34D399)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LivePulsingDot(color = Color(0xFFEF4444), size = 7.dp)
                        StatusBadge(
                            text = "LIVE NOW",
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        )
                        Text(
                            text = "${liveSession.platform.displayLabel} • ${liveSession.className}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFA7F3D0)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = liveSession.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Ustad: ${liveSession.teacherName} • ${liveSession.startTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (liveSession.platform == OnlineClassPlatform.IN_APP_LIVE && viewModel != null) {
                                activeParentClassroom = liveSession
                            } else {
                                launchMeetingLink(context, liveSession.meetingLink)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFDE68A),
                            contentColor = Color(0xFF064E3B)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("parent_join_live_banner_btn")
                    ) {
                        Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (liveSession.platform == OnlineClassPlatform.IN_APP_LIVE) {
                                "Enter HQA Live Classroom Now"
                            } else {
                                "Join Live Class Now"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter == null,
                onClick = { filter = null },
                label = { Text("All (${sorted.size})") },
                modifier = Modifier.testTag("parent_online_filter_all")
            )
            FilterChip(
                selected = filter == OnlineClassStatus.LIVE_NOW,
                onClick = { filter = OnlineClassStatus.LIVE_NOW },
                label = { Text("Live Now") },
                modifier = Modifier.testTag("parent_online_filter_live")
            )
            FilterChip(
                selected = filter == OnlineClassStatus.SCHEDULED,
                onClick = { filter = OnlineClassStatus.SCHEDULED },
                label = { Text("Scheduled") },
                modifier = Modifier.testTag("parent_online_filter_scheduled")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            EmptyPlaceholderCard(
                title = "No Online Classes for $childName",
                subtitle = "Scheduled Google Meet, Zoom, or WhatsApp sessions for $className will appear here with instant mobile notifications.",
                icon = Icons.Default.VideoCall
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { session ->
                    OnlineClassSessionCard(
                        session = session,
                        canManage = false,
                        onJoinInApp = if (viewModel != null && session.platform == OnlineClassPlatform.IN_APP_LIVE) {
                            { activeParentClassroom = session }
                        } else null,
                        onGoLive = {},
                        onMarkCompleted = {},
                        onEdit = {},
                        onDelete = {}
                    )
                }
            }
        }
    }

    if (activeParentClassroom != null && viewModel != null) {
        InAppLiveClassroomDialog(
            session = activeParentClassroom!!,
            viewModel = viewModel,
            isHost = false,
            linkedStudentIdsForParticipant = linkedStudentIds,
            onDismiss = { activeParentClassroom = null }
        )
    }
}

@Composable
fun OnlineClassSessionCard(
    session: OnlineClassSession,
    canManage: Boolean,
    onJoinInApp: (() -> Unit)? = null,
    onGoLive: () -> Unit,
    onMarkCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val (statusLabel, statusBg, statusFg) = when (session.status) {
        OnlineClassStatus.LIVE_NOW -> Triple("LIVE NOW", Color(0xFFDC2626), Color.White)
        OnlineClassStatus.SCHEDULED -> Triple("SCHEDULED", adaptiveInfoBg(isDark), adaptiveInfoFg(isDark))
        OnlineClassStatus.COMPLETED -> Triple("COMPLETED", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
        OnlineClassStatus.CANCELLED -> Triple("CANCELLED", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_class_card_${session.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (session.status == OnlineClassStatus.LIVE_NOW) {
            adaptiveSuccessBg(isDark).copy(alpha = if (isDark) 0.4f else 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = 1.dp,
        shadowElevation = if (session.status == OnlineClassStatus.LIVE_NOW) 4.dp else 2.dp,
        border = if (session.status == OnlineClassStatus.LIVE_NOW) {
            BorderStroke(1.5.dp, Color(0xFF10B981))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(text = statusLabel, containerColor = statusBg, contentColor = statusFg)
                    StatusBadge(
                        text = session.platform.displayLabel,
                        containerColor = adaptivePurpleBg(isDark),
                        contentColor = adaptivePurpleFg(isDark)
                    )
                }
                Text(
                    text = session.scheduledDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = session.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "${session.className} • Ustad: ${session.teacherName}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val timeRange = if (session.endTime.isNotBlank()) {
                    "${session.startTime} – ${session.endTime}"
                } else {
                    session.startTime
                }
                Text(
                    text = timeRange,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (session.topicDescription.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = session.topicDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.meetingLink,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (session.meetingCode.isNotBlank()) {
                            Text(
                                text = "Code / Passcode: ${session.meetingCode}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val toCopy = session.meetingCode.ifBlank { session.meetingLink }
                            clipboard.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, "Copied: $toCopy", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_online_class_code_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Meeting Link or Code",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (session.platform == OnlineClassPlatform.IN_APP_LIVE && onJoinInApp != null) {
                            onJoinInApp()
                        } else {
                            launchMeetingLink(context, session.meetingLink)
                        }
                    },
                    enabled = session.status != OnlineClassStatus.CANCELLED,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (session.status == OnlineClassStatus.LIVE_NOW) Color(0xFF047857)
                        else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("join_online_class_${session.id}")
                ) {
                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            session.platform == OnlineClassPlatform.IN_APP_LIVE && canManage -> "Open Live Studio"
                            session.platform == OnlineClassPlatform.IN_APP_LIVE -> "Enter In-App Room"
                            session.status == OnlineClassStatus.LIVE_NOW -> "Join Live Now"
                            else -> "Join Class"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = { shareMeetingDetails(context, session) },
                    modifier = Modifier.testTag("share_online_class_${session.id}")
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share Class Link", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", fontSize = 12.sp)
                }
            }

            if (canManage) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (session.status == OnlineClassStatus.SCHEDULED) {
                        FilledTonalButton(
                            onClick = onGoLive,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = adaptiveSuccessBg(isDark),
                                contentColor = adaptiveSuccessFg(isDark)
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("go_live_online_class_${session.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Go Live & Notify", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (session.status == OnlineClassStatus.LIVE_NOW) {
                        FilledTonalButton(
                            onClick = onMarkCompleted,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = adaptiveWarningBg(isDark),
                                contentColor = adaptiveWarningFg(isDark)
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("end_online_class_${session.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End Class", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("edit_online_class_${session.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Online Class", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("delete_online_class_${session.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Online Class", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditOnlineClassDialog(
    classes: List<AcademyClass>,
    existingSession: OnlineClassSession?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        classId: String,
        platform: OnlineClassPlatform,
        meetingLink: String,
        meetingCode: String,
        scheduledDate: String,
        startTime: String,
        endTime: String,
        topicDescription: String,
        status: OnlineClassStatus
    ) -> Unit
) {
    val isEditing = existingSession != null
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedClass by remember(classes, existingSession) {
        mutableStateOf(
            if (existingSession != null) {
                classes.firstOrNull { it.id == existingSession.classId } ?: classes.firstOrNull()
            } else {
                classes.firstOrNull()
            }
        )
    }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf(existingSession?.title ?: "") }
    var platform by remember { mutableStateOf(existingSession?.platform ?: OnlineClassPlatform.IN_APP_LIVE) }
    var meetingLink by remember { mutableStateOf(existingSession?.meetingLink ?: "") }
    var meetingCode by remember { mutableStateOf(existingSession?.meetingCode ?: "") }
    var scheduledDate by remember { mutableStateOf(existingSession?.scheduledDate ?: today) }
    var startTime by remember { mutableStateOf(existingSession?.startTime ?: "04:00 PM") }
    var endTime by remember { mutableStateOf(existingSession?.endTime ?: "05:00 PM") }
    var topicDescription by remember { mutableStateOf(existingSession?.topicDescription ?: "") }
    var status by remember { mutableStateOf(existingSession?.status ?: OnlineClassStatus.SCHEDULED) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (isEditing) "Edit Online Class" else "Schedule Online Class",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Parents & Teachers receive an instant notification with the Join link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                ExposedDropdownMenuBox(
                    expanded = classDropdownExpanded,
                    onExpandedChange = {
                        if (!isEditing || classes.size > 1) {
                            classDropdownExpanded = !classDropdownExpanded
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = selectedClass?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Halaqah / Class *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("online_class_picker")
                    )
                    ExposedDropdownMenu(
                        expanded = classDropdownExpanded,
                        onDismissRequest = { classDropdownExpanded = false }
                    ) {
                        classes.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text("${cls.name} (${cls.assignedTeacherName})") },
                                onClick = {
                                    selectedClass = cls
                                    classDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Session Title *") },
                    placeholder = { Text("e.g. Live Hifz Sabaq & Tajweed") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_class_title_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Platform", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnlineClassPlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.displayLabel, fontSize = 12.sp) },
                            modifier = Modifier.testTag("platform_chip_${p.name.lowercase(Locale.US)}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (platform == OnlineClassPlatform.IN_APP_LIVE) {
                    val isDark = LocalIsDarkTheme.current
                    val studioFg = adaptiveSuccessFg(isDark)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = adaptiveSuccessBg(isDark),
                        border = BorderStroke(1.dp, studioFg.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, tint = studioFg)
                            Column {
                                Text(
                                    text = "Built-In HQA Live Studio Selected",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = studioFg
                                )
                                Text(
                                    text = "No Zoom or Meet needed! Video/Audio room, Sabaq Spotlight & Interactive Chalkboard are auto-generated inside the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studioFg.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                } else {
                    OutlinedTextField(
                        value = meetingLink,
                        onValueChange = { meetingLink = it },
                        label = { Text("Meeting / Call Link *") },
                        placeholder = { Text("https://meet.google.com/abc-defg-hij") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_class_link_input")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = meetingCode,
                    onValueChange = { meetingCode = it },
                    label = {
                        Text(
                            if (platform == OnlineClassPlatform.IN_APP_LIVE) "Room Passcode (Auto if blank)"
                            else "Meeting ID / Passcode (Optional)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_class_code_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = scheduledDate,
                    onValueChange = { scheduledDate = it },
                    label = { Text("Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_class_date_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_class_start_input")
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_class_end_input")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = topicDescription,
                    onValueChange = { topicDescription = it },
                    label = { Text("Lesson / Topic Notes (Optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_class_topic_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Session Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        OnlineClassStatus.SCHEDULED to "Scheduled",
                        OnlineClassStatus.LIVE_NOW to "Start Live & Notify Now",
                        OnlineClassStatus.COMPLETED to "Completed",
                        OnlineClassStatus.CANCELLED to "Cancelled"
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(lbl, fontSize = 12.sp) },
                            modifier = Modifier.testTag("status_chip_${st.name.lowercase(Locale.US)}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val cls = selectedClass ?: return@Button
                            onSave(
                                title,
                                cls.id,
                                platform,
                                meetingLink,
                                meetingCode,
                                scheduledDate,
                                startTime,
                                endTime,
                                topicDescription,
                                status
                            )
                        },
                        enabled = selectedClass != null && title.isNotBlank() &&
                            (platform == OnlineClassPlatform.IN_APP_LIVE || meetingLink.isNotBlank()),
                        modifier = Modifier.testTag("save_online_class_btn")
                    ) {
                        Text(if (isEditing) "Update & Notify" else "Save & Notify")
                    }
                }
            }
        }
    }
}

private fun launchMeetingLink(context: Context, rawUrl: String) {
    val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) ||
        rawUrl.startsWith("https://", ignoreCase = true)
    ) {
        rawUrl.trim()
    } else {
        "https://${rawUrl.trim()}"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "Unable to open meeting link directly. Copied link check required.",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun shareMeetingDetails(context: Context, session: OnlineClassSession) {
    val timeInfo = if (session.endTime.isNotBlank()) "${session.startTime} - ${session.endTime}" else session.startTime
    val codePart = if (session.meetingCode.isNotBlank()) "\nMeeting Code: ${session.meetingCode}" else ""
    val text = buildString {
        append("Hafiz Quran Academy • Online Class\n")
        append("${session.title} (${session.className})\n")
        append("Ustad: ${session.teacherName}\n")
        append("Platform: ${session.platform.displayLabel}\n")
        append("Schedule: ${session.scheduledDate} • $timeInfo")
        append(codePart)
        append("\nJoin Link: ${session.meetingLink}")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, session.title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share Online Class Link"))
    }
}
