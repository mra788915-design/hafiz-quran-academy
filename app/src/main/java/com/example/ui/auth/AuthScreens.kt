package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.UserRole
import com.example.ui.AcademyViewModel
import com.example.ui.AppPortalState
import com.example.ui.components.ChangeOrResetAdminCredentialsDialog
import com.example.ui.components.IslamicGeometricBackdrop
import com.example.ui.components.LivePulsingDot
import com.example.ui.components.PremiumGradientHeroCard
import com.example.ui.components.StaggeredAnimatedReveal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveAccentInk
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

@Composable
fun PortalSelectionHubScreen(
    viewModel: AcademyViewModel,
    onSelectPortal: (AppPortalState, Boolean) -> Unit,
    onSwitchGoogleAccount: () -> Unit,
    onOpenOfflineQuran: () -> Unit = {},
    onOpenBoardResultSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Luxury Royal Emerald Gradient Hero
        PremiumGradientHeroCard(
            modifier = Modifier.widthIn(max = 560.dp),
            cornerRadius = 26.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("hub_settings_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "App Settings & Theme",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, GoldChampagne.copy(alpha = 0.65f)),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Hafiz Quran Academy",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "حفظ قرآن اکیڈمی",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 31.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Hafiz Quran Academy • Select Your Portal",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = GoldChampagne
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Admin, Teacher aur Parent portals apni alag mehfooz Academy Cloud mein live synced hain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LivePulsingDot(
                                color = Color(0xFF34D399),
                                size = 7.dp
                            )
                            Text(
                                text = "Isolated Cloud: ${viewModel.firebaseEmail ?: "Google Connected"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Public Access Row: Offline Quran Tilawat & Online Board Result Lookup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenOfflineQuran)
                    .testTag("quran_public_reader_btn"),
                shape = RoundedCornerShape(18.dp),
                color = adaptiveSuccessBg(isDark).copy(alpha = if (isDark) 0.55f else 0.72f),
                border = BorderStroke(1.dp, adaptiveSuccessFg(isDark).copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = adaptiveSuccessFg(isDark),
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "قرآنِ پاک تلاوت",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 17.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = adaptiveSuccessFg(isDark)
                        )
                        Text(
                            text = "Offline / No Login",
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptiveSuccessFg(isDark).copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenBoardResultSearch)
                    .testTag("hub_board_result_btn"),
                shape = RoundedCornerShape(18.dp),
                color = adaptiveInfoBg(isDark).copy(alpha = if (isDark) 0.55f else 0.72f),
                border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = adaptiveInfoFg(isDark),
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "آن لائن رزلٹ کارڈ",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 17.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = adaptiveInfoFg(isDark)
                        )
                        Text(
                            text = "Roll No. Board Search",
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptiveInfoFg(isDark).copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        StaggeredAnimatedReveal(index = 0) {
            PortalChoiceCard(
                title = "Admin Portal",
                urduTitle = "نظامِ اکیڈمی • ایڈمن پورٹل",
                description = "Admissions, teachers, classes, online sessions, exams & result cards, fee challans, Sanad certificates & logins.",
                icon = Icons.Default.AdminPanelSettings,
                badge = "ADMIN",
                accentColor = adaptiveAccentInk(isDark, Color(0xFF0A5C3E), Color(0xFF6EE7B7)),
                badgeColor = adaptiveSuccessBg(isDark),
                badgeTextColor = adaptiveSuccessFg(isDark),
                onClick = { onSelectPortal(AppPortalState.ADMIN_LOGIN, false) },
                testTag = "hub_card_admin"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        StaggeredAnimatedReveal(index = 1) {
            PortalChoiceCard(
                title = "Teacher Portal",
                urduTitle = "اساتذہ کرام • ٹیچر پورٹل",
                description = "Class hazri (attendance), Quran/Namaz/Qaida logs, online classes, leave review & Exam Marks upload.",
                icon = Icons.Default.School,
                badge = "TEACHER",
                accentColor = adaptiveAccentInk(isDark, Color(0xFF6D28D9), Color(0xFFC4B5FD)),
                badgeColor = adaptivePurpleBg(isDark),
                badgeTextColor = adaptivePurpleFg(isDark),
                onClick = { onSelectPortal(AppPortalState.TEACHER_LOGIN, false) },
                testTag = "hub_card_teacher"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        StaggeredAnimatedReveal(index = 2) {
            PortalChoiceCard(
                title = "Parent Portal",
                urduTitle = "والدین و سرپرست • پیرنٹ پورٹل",
                description = "Bachon ke Quran/Namaz/Qaida logs, live online classes, AI Quiz, Islamic Games & Result Card PDF.",
                icon = Icons.Default.FamilyRestroom,
                badge = "PARENT",
                accentColor = adaptiveAccentInk(isDark, Color(0xFFB45309), Color(0xFFFCD34D)),
                badgeColor = adaptiveWarningBg(isDark),
                badgeTextColor = adaptiveWarningFg(isDark),
                onClick = { onSelectPortal(AppPortalState.PARENT_LOGIN, false) },
                testTag = "hub_card_parent"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onSwitchGoogleAccount,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hub_switch_google_btn")
            ) {
                Icon(Icons.Default.SwitchAccount, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Switch Google",
                    fontWeight = FontWeight.SemiBold
                )
            }
            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hub_settings_footer_btn")
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Theme & Settings",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
fun PortalChoiceCard(
    title: String,
    urduTitle: String,
    description: String,
    icon: ImageVector,
    badge: String,
    badgeColor: Color,
    badgeTextColor: Color,
    accentColor: Color = badgeTextColor,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "portal_card_scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                onClick = onClick
            )
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Subtle accent left stripe
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.45f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(badgeColor, badgeColor.copy(alpha = 0.65f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = urduTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor
                            )
                        }
                    }
                    Surface(
                        color = badgeColor,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badge,
                            color = badgeTextColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open $title",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLoginScreen(
    viewModel: AcademyViewModel,
    allowPortalModeSwitch: Boolean = true,
    onChangePortalModeWhenUnlocked: () -> Unit,
    onSwitchGoogleAccount: () -> Unit = {},
    onOpenBoardResultSearch: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    IsolatedPortalLoginTemplate(
        title = "HQA Admin App",
        urduSubtitle = "لاگ ان نظامت اکیڈمی • Dedicated Admin Phone",
        usernameLabel = "Admin Username",
        icon = Icons.Default.AdminPanelSettings,
        iconBgColor = adaptiveSuccessBg(isDark),
        iconTintColor = adaptiveSuccessFg(isDark),
        heroGradient = listOf(EmeraldDeep, EmeraldPrimary, EmeraldRich),
        securityNotice = "Har naye Google Admin account ko apni alag mehfooz Academy Cloud workspace milti hai (first-time default: admin / Admin@123).",
        usernameTag = "admin_email_input",
        passwordTag = "admin_password_input",
        submitTag = "admin_login_submit_btn",
        requiredRole = UserRole.ADMIN,
        allowPortalModeSwitch = allowPortalModeSwitch,
        viewModel = viewModel,
        onChangePortalMode = onChangePortalModeWhenUnlocked,
        onSwitchGoogleAccount = onSwitchGoogleAccount,
        onOpenBoardResultSearch = onOpenBoardResultSearch,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
fun TeacherLoginScreen(
    viewModel: AcademyViewModel,
    allowPortalModeSwitch: Boolean = true,
    onChangePortalModeWhenUnlocked: () -> Unit,
    onSwitchGoogleAccount: () -> Unit = {},
    onOpenBoardResultSearch: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    IsolatedPortalLoginTemplate(
        title = "HQA Teacher App",
        urduSubtitle = "لاگ ان اساتذہ کرام • Dedicated Teacher Phone",
        usernameLabel = "Teacher Username (Issued by Admin)",
        icon = Icons.Default.School,
        iconBgColor = adaptivePurpleBg(isDark),
        iconTintColor = adaptivePurpleFg(isDark),
        heroGradient = listOf(Color(0xFF2E1065), Color(0xFF4C1D95), Color(0xFF6D28D9)),
        securityNotice = "Username aur Password Academy Admin ki taraf se milta hai aur apki Academy ke live Cloud ke sath connected hai.",
        usernameTag = "teacher_username_input",
        passwordTag = "teacher_password_input",
        submitTag = "teacher_login_submit_btn",
        requiredRole = UserRole.TEACHER,
        allowPortalModeSwitch = allowPortalModeSwitch,
        viewModel = viewModel,
        onChangePortalMode = onChangePortalModeWhenUnlocked,
        onSwitchGoogleAccount = onSwitchGoogleAccount,
        onOpenBoardResultSearch = onOpenBoardResultSearch,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
fun ParentLoginScreen(
    viewModel: AcademyViewModel,
    allowPortalModeSwitch: Boolean = true,
    onChangePortalModeWhenUnlocked: () -> Unit,
    onSwitchGoogleAccount: () -> Unit = {},
    onOpenBoardResultSearch: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    IsolatedPortalLoginTemplate(
        title = "HQA Parent App",
        urduSubtitle = "لاگ ان والدین • Dedicated Parent Phone",
        usernameLabel = "Parent Username (Issued by Admin)",
        icon = Icons.Default.FamilyRestroom,
        iconBgColor = adaptiveWarningBg(isDark),
        iconTintColor = adaptiveWarningFg(isDark),
        heroGradient = listOf(Color(0xFF0A4733), Color(0xFF0F6848), Color(0xFF916B00)),
        securityNotice = "Username aur Password Academy Admin ki taraf se milta hai aur apke bachon ka live record dikhata hai.",
        usernameTag = "parent_username_input",
        passwordTag = "parent_password_input",
        submitTag = "parent_login_submit_btn",
        requiredRole = UserRole.PARENT,
        allowPortalModeSwitch = allowPortalModeSwitch,
        viewModel = viewModel,
        onChangePortalMode = onChangePortalModeWhenUnlocked,
        onSwitchGoogleAccount = onSwitchGoogleAccount,
        onOpenBoardResultSearch = onOpenBoardResultSearch,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
private fun IsolatedPortalLoginTemplate(
    title: String,
    urduSubtitle: String,
    usernameLabel: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTintColor: Color,
    heroGradient: List<Color>,
    securityNotice: String,
    usernameTag: String,
    passwordTag: String,
    submitTag: String,
    requiredRole: UserRole,
    allowPortalModeSwitch: Boolean,
    viewModel: AcademyViewModel,
    onChangePortalMode: () -> Unit,
    onSwitchGoogleAccount: () -> Unit,
    onOpenBoardResultSearch: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showAdminRecoveryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Gradient Portal Header Banner
        PremiumGradientHeroCard(
            modifier = Modifier.widthIn(max = 540.dp),
            gradientColors = heroGradient,
            cornerRadius = 24.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (onOpenSettings != null) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .testTag("login_settings_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = GoldChampagne,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "HAFIZ QURAN ACADEMY • LIVE CLOUD",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = formatBilingualUrduText(urduSubtitle, urduSizeMultiplier = 1.25f),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 24.sp),
                    color = GoldChampagne
                )
                    if (!viewModel.firebaseEmail.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Cloud Sync: ${viewModel.firebaseEmail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Elevated Login Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMessage = null },
                    label = { Text(usernameLabel) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(usernameTag)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide Password" else "Show Password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(passwordTag)
                )

                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn() + slideInVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = adaptiveErrorBg(isDark),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, adaptiveErrorFg(isDark).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = adaptiveErrorFg(isDark),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (username.isBlank() || password.isBlank()) {
                            errorMessage = "Please enter your assigned username and password."
                            return@Button
                        }
                        isLoading = true
                        viewModel.authenticateForPortal(
                            usernameInput = username,
                            passwordInput = password,
                            requiredRole = requiredRole,
                            lockDeviceToRole = false
                        ) { success, err ->
                            isLoading = false
                            if (!success) {
                                errorMessage = err ?: "Invalid credentials."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag(submitTag)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting Live Cloud...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign In (${requiredRole.name})", fontWeight = FontWeight.Bold)
                    }
                }

                if (requiredRole == UserRole.ADMIN) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showAdminRecoveryDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_admin_credentials_btn")
                    ) {
                        Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset / Change Admin Username & Password")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = securityNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (allowPortalModeSwitch && AppEditionConfig.ACTIVE_EDITION == AppEditionMode.AUTO_SINGLE_APP) {
                TextButton(
                    onClick = onChangePortalMode,
                    modifier = Modifier.testTag("switch_portal_setup_btn")
                ) {
                    Icon(Icons.Default.AppSettingsAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back to 3 Portals")
                }
            }

            if (onOpenBoardResultSearch != null) {
                TextButton(
                    onClick = onOpenBoardResultSearch,
                    modifier = Modifier.testTag("login_board_result_btn")
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Roll No. Result")
                }
            }

            TextButton(
                onClick = onSwitchGoogleAccount,
                modifier = Modifier.testTag("login_switch_google_btn")
            ) {
                Icon(Icons.Default.SwitchAccount, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Switch Google")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showAdminRecoveryDialog && requiredRole == UserRole.ADMIN) {
        ChangeOrResetAdminCredentialsDialog(
            currentUsername = username,
            isRecoveryMode = true,
            googleEmail = viewModel.firebaseEmail,
            onDismiss = { showAdminRecoveryDialog = false },
            onSubmit = { newU, newP, onDone ->
                viewModel.recoverOrResetAdminCredentials(newU, newP, onDone)
            }
        )
    }
}
