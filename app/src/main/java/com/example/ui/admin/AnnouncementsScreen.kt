package com.example.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.Announcement
import com.example.ui.AcademyViewModel
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.LivePulsingDot
import com.example.ui.components.PremiumGradientHeroCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.ui.theme.formatBilingualUrduText
import java.util.Locale

@Composable
fun AnnouncementsScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val announcements by viewModel.announcements.collectAsState(initial = emptyList())
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var deletingAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Campaign, contentDescription = null) },
                text = { Text("Post Notice") },
                modifier = Modifier.testTag("post_notice_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            PremiumGradientHeroCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Announcements & Alerts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Broadcast live notices to mobile notification bars",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1FAE5)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LivePulsingDot(color = Color(0xFF34D399), size = 6.dp)
                                Text(
                                    text = "Live Mobile & In-App Push Alert Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (announcements.isEmpty()) {
                EmptyPlaceholderCard(
                    title = "No announcements posted",
                    subtitle = "Tap 'Post Notice' to broadcast notices to parents and teachers.",
                    icon = Icons.Default.Campaign
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(announcements, key = { it.id }) { ann ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatBilingualUrduText(ann.title, urduSizeMultiplier = 1.2f),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 25.sp
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    val isDark = LocalIsDarkTheme.current
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(
                                            ann.targetRole.uppercase(Locale.US),
                                            adaptivePurpleBg(isDark),
                                            adaptivePurpleFg(isDark)
                                        )
                                        when (ann.priority.lowercase(Locale.US)) {
                                            "urgent" -> StatusBadge("URGENT", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
                                            "high" -> StatusBadge("HIGH", adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
                                            else -> StatusBadge("NORMAL", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${ann.date} • ${ann.authorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = formatBilingualUrduText(ann.content, urduSizeMultiplier = 1.2f),
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp)
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                                ) {
                                    OutlinedButton(
                                        onClick = { editingAnnouncement = ann },
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("edit_announcement_${ann.id}"),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Notice", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { deletingAnnouncement = ann },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("delete_announcement_${ann.id}"),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Notice", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Remove", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AnnouncementFormDialog(
            existingAnnouncement = null,
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, content, role, priority ->
                viewModel.postAnnouncement(title, content, role, priority) {
                    showCreateDialog = false
                }
            }
        )
    }

    editingAnnouncement?.let { ann ->
        AnnouncementFormDialog(
            existingAnnouncement = ann,
            onDismiss = { editingAnnouncement = null },
            onSubmit = { title, content, role, priority ->
                viewModel.updateAnnouncement(
                    ann.copy(
                        title = title,
                        content = content,
                        targetRole = role,
                        priority = priority
                    )
                ) {
                    editingAnnouncement = null
                }
            }
        )
    }

    deletingAnnouncement?.let { ann ->
        AlertDialog(
            onDismissRequest = { deletingAnnouncement = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Announcement?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${ann.title}' from all connected Teacher and Parent apps?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAnnouncement(ann.id)
                        deletingAnnouncement = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_delete_announcement_btn")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAnnouncement = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AnnouncementFormDialog(
    existingAnnouncement: Announcement?,
    onDismiss: () -> Unit,
    onSubmit: (title: String, content: String, role: String, priority: String) -> Unit
) {
    val isEditing = existingAnnouncement != null
    var title by remember { mutableStateOf(existingAnnouncement?.title ?: "") }
    var content by remember { mutableStateOf(existingAnnouncement?.content ?: "") }
    var targetRole by remember { mutableStateOf(existingAnnouncement?.targetRole ?: "All") }
    var priority by remember { mutableStateOf(existingAnnouncement?.priority ?: "Normal") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    if (isEditing) "Edit Announcement" else "Publish Announcement",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Message Content *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Target Audience:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Teachers", "Parents").forEach { r ->
                        FilterChip(
                            selected = targetRole == r,
                            onClick = { targetRole = r },
                            label = { Text(r) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Priority:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Normal", "High", "Urgent").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmit(title, content, targetRole, priority) },
                        enabled = title.isNotBlank() && content.isNotBlank()
                    ) {
                        Text(if (isEditing) "Save Changes" else "Publish")
                    }
                }
            }
        }
    }
}
