package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.*
import com.example.ui.UserSession
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveNeutralChipBg
import com.example.ui.theme.adaptiveNeutralChipFg
import com.example.ui.theme.adaptiveOrangeBg
import com.example.ui.theme.adaptiveOrangeFg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.ui.theme.formatBilingualUrduText
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.AmberPromoStart
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.GoldChampagne
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyTopAppBar(
    title: String,
    currentRole: UserRole,
    userName: String,
    isCloudSyncActive: Boolean = true,
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    isSyncingQueue: Boolean = false,
    unreadNotificationsCount: Int = 0,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onProfileClick: (() -> Unit)? = null,
    onSyncClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bellPulse = rememberInfiniteTransition(label = "bell_pulse")
    val bellScale by if (unreadNotificationsCount > 0) {
        bellPulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.13f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bell_scale"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    val statusDotColor = when {
        isSyncingQueue -> Color(0xFF2563EB)
        !isOnline || !isCloudSyncActive -> Color(0xFFD97706)
        pendingSyncCount > 0 -> Color(0xFF2563EB)
        else -> Color(0xFF10B981)
    }
    val statusSubtitle = when {
        isSyncingQueue -> "Syncing $pendingSyncCount... • $userName"
        !isOnline -> "Reconnecting Cloud... • $userName"
        pendingSyncCount > 0 -> "Pending Sync ($pendingSyncCount) • $userName"
        isCloudSyncActive -> "Live Sync • $userName"
        else -> "Cloud Connecting • $userName"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = if (com.example.ui.theme.LocalIsDarkTheme.current) {
                            listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF136F6B))
                        } else {
                            listOf(
                                com.example.ui.theme.LightEmeraldHeroStart,
                                com.example.ui.theme.LightEmeraldHeroEnd,
                                com.example.ui.theme.LightEmeraldHeroAccent
                            )
                        }
                    )
                )
        ) {
            PremiumShimmerSheenOverlay(
                tint = GoldChampagne,
                maxAlpha = 0.08f,
                durationMillis = 4800,
                modifier = Modifier.matchParentSize()
            )
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.6.dp, GoldChampagne.copy(alpha = 0.9f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hafiz_academy_logo),
                                contentDescription = "Hafiz Quran Academy Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Column {
                            Text(
                                text = formatBilingualUrduText(title, urduSizeMultiplier = 1.2f),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 24.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isOnline && isCloudSyncActive) {
                                    LivePulsingDot(
                                        color = statusDotColor,
                                        size = 6.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor)
                                    )
                                }
                                Text(
                                    text = statusSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    val pillBg = when {
                        isSyncingQueue || (isOnline && pendingSyncCount > 0) -> Color(0xFF0EA5E9).copy(alpha = 0.25f)
                        !isOnline || !isCloudSyncActive -> AmberPromoStart.copy(alpha = 0.28f)
                        else -> Color.White.copy(alpha = 0.14f)
                    }
                    val pillFg = when {
                        isSyncingQueue || (isOnline && pendingSyncCount > 0) -> Color(0xFFBAE6FD)
                        !isOnline || !isCloudSyncActive -> GoldChampagne
                        else -> GoldChampagne
                    }
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, pillFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onSyncClick)
                            .testTag("top_bar_sync_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isSyncingQueue -> Icons.Default.Sync
                                    !isOnline -> Icons.Default.CloudOff
                                    pendingSyncCount > 0 -> Icons.Default.CloudUpload
                                    else -> Icons.Default.CloudDone
                                },
                                contentDescription = "Sync Status",
                                tint = pillFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = when {
                                    isSyncingQueue -> "SYNC"
                                    pendingSyncCount > 0 -> "${currentRole.name.take(3)} ($pendingSyncCount)"
                                    !isOnline -> "OFFLINE"
                                    else -> currentRole.name
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = pillFg
                            )
                        }
                    }
                    if (onProfileClick != null) {
                        IconButton(
                            onClick = onProfileClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_bar_profile_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ManageAccounts,
                                    contentDescription = "Account Profile & Password",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_bar_settings_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "App Settings & Theme",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_bell_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                        )
                                    }
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unreadNotificationsCount > 0) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.Notifications
                                    },
                                    contentDescription = "Open Notifications ($unreadNotificationsCount unread)",
                                    tint = if (unreadNotificationsCount > 0) GoldChampagne else Color.White,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            scaleX = bellScale
                                            scaleY = bellScale
                                        }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onLogoutClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 2.dp)
                            .testTag("portal_logout_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout from App",
                                tint = Color(0xFFFECACA),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
            PremiumGoldAccentRule(
                height = 1.6.dp,
                alpha = 0.65f,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "metric_card_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = contentColor),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            containerColor,
                            containerColor.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(15.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(contentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, contentColor.copy(alpha = 0.16f))
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AttendanceStatusChip(status: AttendanceStatus) {
    val isDark = LocalIsDarkTheme.current
    when (status) {
        AttendanceStatus.PRESENT -> StatusBadge(
            text = "PRESENT",
            containerColor = adaptiveSuccessBg(isDark),
            contentColor = adaptiveSuccessFg(isDark)
        )
        AttendanceStatus.ABSENT -> StatusBadge(
            text = "ABSENT",
            containerColor = adaptiveErrorBg(isDark),
            contentColor = adaptiveErrorFg(isDark)
        )
        AttendanceStatus.LATE -> StatusBadge(
            text = "LATE",
            containerColor = adaptiveWarningBg(isDark),
            contentColor = adaptiveWarningFg(isDark)
        )
        AttendanceStatus.LEAVE -> StatusBadge(
            text = "LEAVE",
            containerColor = adaptiveInfoBg(isDark),
            contentColor = adaptiveInfoFg(isDark)
        )
    }
}

@Composable
fun ChallanStatusBadge(status: ChallanStatus) {
    val isDark = LocalIsDarkTheme.current
    when (status) {
        ChallanStatus.PAID -> StatusBadge("PAID", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
        ChallanStatus.PARTIALLY_PAID -> StatusBadge("PARTIAL", adaptivePurpleBg(isDark), adaptivePurpleFg(isDark))
        ChallanStatus.UNPAID -> StatusBadge("UNPAID", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
        ChallanStatus.OVERDUE -> StatusBadge("OVERDUE", adaptiveOrangeBg(isDark), adaptiveOrangeFg(isDark))
        ChallanStatus.CANCELLED -> StatusBadge("CANCELLED", adaptiveNeutralChipBg(isDark), adaptiveNeutralChipFg(isDark))
    }
}

@Composable
fun EmptyPlaceholderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionButton: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionButton != null) {
                Spacer(modifier = Modifier.height(16.dp))
                actionButton()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsCenterSheet(
    notifications: List<AcademyNotification>,
    unreadCount: Int,
    hasSystemNotificationPermission: Boolean,
    onRequestSystemNotificationPermission: () -> Unit,
    onMarkAsRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit,
    onTestNotificationClick: (() -> Unit)? = null
) {
    var selectedFilter by remember { mutableStateOf("All") }
    val filterOptions = listOf("All", "Unread", "Online", "Leaves", "Logs & Att.", "Exams", "Fees & Notices")

    val filteredList = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            "Unread" -> notifications.filter { !it.isRead }
            "Online" -> notifications.filter { it.category == NotificationCategory.ONLINE_CLASS }
            "Leaves" -> notifications.filter { it.category == NotificationCategory.LEAVE_REQUEST }
            "Logs & Att." -> notifications.filter {
                it.category in listOf(
                    NotificationCategory.ATTENDANCE,
                    NotificationCategory.QURAN_LOG,
                    NotificationCategory.NAMAZ_LOG,
                    NotificationCategory.QAIDA_LOG
                )
            }
            "Exams" -> notifications.filter {
                it.category in listOf(NotificationCategory.EXAM, NotificationCategory.EXAM_MARKS)
            }
            "Fees & Notices" -> notifications.filter {
                it.category in listOf(
                    NotificationCategory.FEE_CHALLAN,
                    NotificationCategory.FEE_PAYMENT,
                    NotificationCategory.CERTIFICATE,
                    NotificationCategory.ANNOUNCEMENT,
                    NotificationCategory.GENERAL
                )
            }
            else -> notifications
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Live Alerts & Notices",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        if (unreadCount > 0) {
                            Text(
                                text = "$unreadCount unread mobile notifications",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onTestNotificationClick != null) {
                        OutlinedButton(
                            onClick = onTestNotificationClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("alert_check_mobile_notification_btn")
                        ) {
                            Icon(Icons.Default.NotificationAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alert Check", fontSize = 11.sp)
                        }
                    }
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("mark_all_notifications_read_btn")
                        ) {
                            Text("Mark All Read")
                        }
                    }
                }
            }

            if (!hasSystemNotificationPermission) {
                val isDark = LocalIsDarkTheme.current
                val warnBg = adaptiveWarningBg(isDark)
                val warnFg = adaptiveWarningFg(isDark)
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = warnBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, warnFg.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = warnFg
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone Alert Tray Disabled",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = warnFg
                            )
                            Text(
                                text = "Enable alerts so Online Classes, Notices, Attendance & Exam Marks pop up on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = warnFg
                            )
                        }
                        FilledTonalButton(
                            onClick = onRequestSystemNotificationPermission,
                            modifier = Modifier.testTag("enable_system_notifications_btn")
                        ) {
                            Text("Enable")
                        }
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
                filterOptions.forEach { option ->
                    FilterChip(
                        selected = selectedFilter == option,
                        onClick = { selectedFilter = option },
                        label = { Text(option) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("notif_filter_${option.lowercase(Locale.US).replace(" ", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (filteredList.isEmpty()) {
                EmptyPlaceholderCard(
                    title = "No Notifications Yet",
                    subtitle = "Attendance, Daily Logs, Online Classes, Leave Requests, Exam Marks & Notices will appear here live.",
                    icon = Icons.Default.NotificationsNone
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList, key = { it.id }) { notif ->
                        NotificationItemCard(
                            notification = notif,
                            onClick = { if (!notif.isRead) onMarkAsRead(notif.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: AcademyNotification,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val (catIcon, catBg, catFg) = when (notification.category) {
        NotificationCategory.LEAVE_REQUEST -> Triple(Icons.Default.EventBusy, adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
        NotificationCategory.ATTENDANCE -> Triple(Icons.Default.FactCheck, adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
        NotificationCategory.QURAN_LOG -> Triple(Icons.AutoMirrored.Filled.MenuBook, adaptiveInfoBg(isDark), adaptiveInfoFg(isDark))
        NotificationCategory.NAMAZ_LOG -> Triple(Icons.Default.Mosque, adaptivePurpleBg(isDark), adaptivePurpleFg(isDark))
        NotificationCategory.QAIDA_LOG -> Triple(Icons.Default.AutoStories, adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
        NotificationCategory.EXAM, NotificationCategory.EXAM_MARKS -> Triple(Icons.Default.Quiz, adaptivePurpleBg(isDark), adaptivePurpleFg(isDark))
        NotificationCategory.FEE_CHALLAN, NotificationCategory.FEE_PAYMENT -> Triple(Icons.Default.Payments, adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
        NotificationCategory.CERTIFICATE -> Triple(Icons.Default.WorkspacePremium, adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
        NotificationCategory.ONLINE_CLASS -> Triple(Icons.Default.VideoCall, adaptiveInfoBg(isDark), adaptiveInfoFg(isDark))
        NotificationCategory.ANNOUNCEMENT -> Triple(Icons.Default.Campaign, adaptiveOrangeBg(isDark), adaptiveOrangeFg(isDark))
        NotificationCategory.GENERAL -> Triple(Icons.Default.Notifications, adaptiveNeutralChipBg(isDark), adaptiveNeutralChipFg(isDark))
    }

    val containerColor = if (!notification.isRead) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("notification_item_${notification.id}"),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (!notification.isRead) 1.2.dp else 1.dp,
            color = if (!notification.isRead) catFg.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catIcon,
                    contentDescription = notification.category.displayLabel,
                    tint = catFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = notification.category.displayLabel,
                        containerColor = catBg,
                        contentColor = catFg
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatNotificationTime(notification.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!notification.isRead) {
                            LivePulsingDot(color = catFg, size = 6.dp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatBilingualUrduText(notification.title, urduSizeMultiplier = 1.2f),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        lineHeight = 23.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatBilingualUrduText(notification.message, urduSizeMultiplier = 1.2f),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (notification.actorName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "By ${notification.actorName} (${notification.actorRole})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun formatNotificationTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Just now"
    val diff = System.currentTimeMillis() - epochMillis
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${(diff / 60_000L).coerceAtLeast(1)}m ago"
        diff < 86_400_000L -> SimpleDateFormat("hh:mm a", Locale.US).format(Date(epochMillis))
        else -> SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(epochMillis))
    }
}

@Composable
fun BilingualSectionHeader(
    englishTitle: String,
    urduTitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = englishTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = urduTitle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun StatusBadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    StatusBadge(
        text = text,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier
    )
}

@Composable
fun AcademyEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionButton: (@Composable () -> Unit)? = null
) {
    EmptyPlaceholderCard(
        title = title,
        subtitle = subtitle,
        icon = icon,
        modifier = modifier,
        actionButton = actionButton
    )
}

@Composable
fun AccountProfileAndPasswordDialog(
    currentUser: UserSession,
    googleEmail: String?,
    activeAcademyId: String,
    onChangeOwnPassword: (currentPassword: String, newPassword: String, onResult: (Boolean, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }

    val permissionsList = remember(currentUser.role) {
        when (currentUser.role) {
            UserRole.ADMIN -> listOf(
                "Full Academy Control: Admissions, Teachers, Branches & Courses",
                "Fee Management, Challans, Payments & Financial Reports",
                "User Role & Credential Vault + JSON Backup / Restore",
                "Exam Creation, Result Approval & Official Sanad Certificates"
            )
            UserRole.TEACHER -> listOf(
                "Mark Daily Class Attendance & Record Quran / Hifaz / Qaida Progress",
                "Upload & Manage Class Exam Marks, Quizzes & Homework Review",
                "Conduct Online Classes & View Own Teacher Attendance / Timetable"
            )
            UserRole.PARENT -> listOf(
                "View Linked Children Attendance, Daily Lessons & 30-Para Hifaz Tracker",
                "Download Challans, Fee Receipts & Approved Board Result Cards",
                "Submit Child Leave Requests, Homework & Tilawat Audio Recitations"
            )
            UserRole.STUDENT -> listOf(
                "View Own Daily Quran Sabaq, 30-Para Hifaz Progress, Timetable & Attendance",
                "Mark Once-Per-Day 5-Time Namaz Check-In & Practice Quizzes / Games",
                "Submit Homework & Tilawat Audio Recitations and Read Flashes & Masail"
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("account_profile_password_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ManageAccounts,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = currentUser.name.ifBlank { currentUser.username },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "@${currentUser.username} • ${currentUser.role.name} Portal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Profile")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Connected Cloud & Role Permissions",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!googleEmail.isNullOrBlank()) {
                            Text(
                                text = "Google Workspace: $googleEmail",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (activeAcademyId.isNotBlank()) {
                            Text(
                                text = "Academy ID: $activeAcademyId",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        permissionsList.forEach { perm ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                )
                                Text(
                                    text = perm,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Change Password",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = { showPasswords = !showPasswords }) {
                        Text(if (showPasswords) "Hide" else "Show")
                    }
                }

                val visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; feedbackMsg = null },
                    label = { Text("Current Password") },
                    visualTransformation = visualTransformation,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pw_current_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; feedbackMsg = null },
                    label = { Text("New Password (min 4 chars)") },
                    visualTransformation = visualTransformation,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pw_new_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; feedbackMsg = null },
                    label = { Text("Confirm New Password") },
                    visualTransformation = visualTransformation,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pw_confirm_input")
                )

                if (feedbackMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFeedbackError) adaptiveErrorBg(isDark) else adaptiveSuccessBg(isDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedbackMsg!!,
                            color = if (isFeedbackError) adaptiveErrorFg(isDark) else adaptiveSuccessFg(isDark),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            when {
                                currentPassword.isBlank() || newPassword.isBlank() -> {
                                    isFeedbackError = true
                                    feedbackMsg = "Please enter both current and new password."
                                }
                                newPassword.length < 4 -> {
                                    isFeedbackError = true
                                    feedbackMsg = "New password must be at least 4 characters."
                                }
                                newPassword != confirmPassword -> {
                                    isFeedbackError = true
                                    feedbackMsg = "New password and confirmation do not match."
                                }
                                else -> {
                                    isSaving = true
                                    onChangeOwnPassword(currentPassword, newPassword) { success, err ->
                                        isSaving = false
                                        if (success) {
                                            isFeedbackError = false
                                            feedbackMsg = "Password updated & synced to Cloud."
                                            currentPassword = ""
                                            newPassword = ""
                                            confirmPassword = ""
                                        } else {
                                            isFeedbackError = true
                                            feedbackMsg = err ?: "Could not update password."
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("change_pw_submit_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text("Update Password")
                        }
                    }
                }
            }
        }
    }
}
