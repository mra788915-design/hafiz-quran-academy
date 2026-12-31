package com.example.ui.admin

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BannerActionType
import com.example.data.local.BannerThemePreset
import com.example.data.local.HomeBannerItem
import com.example.data.local.HomeBannerStore
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.PremiumShimmerSheenOverlay
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared high-polish visual renderer for Home Page banners — used identically in both
 * the Home Page auto-running carousel and the Admin Banner Manager live previews.
 */
@Composable
fun HomeBannerVisualCard(
    banner: HomeBannerItem,
    modifier: Modifier = Modifier,
    showShimmer: Boolean = true
) {
    val startColor = Color(banner.themePreset.startHex)
    val midColor = Color(banner.themePreset.midHex)
    val endColor = Color(banner.themePreset.endHex)
    val baseTextColor = Color(banner.themePreset.textHex)
    val ctaBg = Color(banner.themePreset.ctaBgHex)
    val ctaText = Color(banner.themePreset.ctaTextHex)

    var bannerBitmap by remember(banner.imagePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(banner.imagePath) {
        bannerBitmap = if (banner.imagePath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(banner.imagePath)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else null
                }.getOrNull()
            }
        } else null
    }

    val hasPhoto = bannerBitmap != null
    val effectiveTextColor = if (hasPhoto) Color.White else baseTextColor
    val effectiveCtaBg = if (hasPhoto) GoldChampagne else ctaBg
    val effectiveCtaText = if (hasPhoto) Color(0xFF073234) else ctaText

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 132.dp)
            .background(
                Brush.linearGradient(colors = listOf(startColor, midColor, endColor))
            )
    ) {
        if (bannerBitmap != null) {
            Image(
                bitmap = bannerBitmap!!,
                contentDescription = banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Soft readability scrim over custom uploaded photos
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF071E1F).copy(alpha = 0.84f),
                                Color(0xFF071E1F).copy(alpha = 0.54f),
                                Color(0xFF071E1F).copy(alpha = 0.25f)
                            )
                        )
                    )
            )
        } else {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = 74.dp.toPx(),
                    center = Offset(size.width * 0.88f, size.height * 0.55f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = 104.dp.toPx(),
                    center = Offset(size.width * 0.92f, size.height * 0.45f)
                )
            }
        }

        if (showShimmer) {
            PremiumShimmerSheenOverlay(
                tint = Color.White,
                maxAlpha = 0.18f,
                durationMillis = 3600,
                modifier = Modifier.matchParentSize()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (banner.eyebrow.isNotBlank()) {
                    Text(
                        text = banner.eyebrow,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = effectiveTextColor.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 28.sp
                    ),
                    color = effectiveTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (banner.subtitleUr.isNotBlank()) {
                    Text(
                        text = banner.subtitleUr,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = effectiveTextColor.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (banner.ctaLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = effectiveCtaBg,
                    shadowElevation = 3.dp,
                    border = BorderStroke(0.9.dp, GoldChampagne.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = banner.ctaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = effectiveCtaText,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeBannerAdminScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val store = remember(context) { HomeBannerStore.getInstance(context) }
    val banners by store.banners.collectAsStateWithLifecycle()
    val autoScrollEnabled by store.autoScrollEnabled.collectAsStateWithLifecycle()
    val autoScrollSeconds by store.autoScrollSeconds.collectAsStateWithLifecycle()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<HomeBannerItem?>(null) }
    var pendingDeleteBanner by remember { mutableStateOf<HomeBannerItem?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val activeCount = remember(banners) { banners.count { it.isEnabled } }
    val intervalOptions = remember { listOf(3, 4, 5, 7, 10) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            PremiumSectionHeader(
                titleEn = "Home Banners Manager ($activeCount Live)",
                titleUr = "ہوم بینر اور پروموشن کنٹرول"
            )
        }

        // Auto-Run Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_admin_auto_scroll_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Run Home Banners",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (autoScrollEnabled) {
                                    "Active • Slides change every ${autoScrollSeconds}s • $activeCount/${banners.size} visible"
                                } else {
                                    "Paused • Users swipe manually • $activeCount/${banners.size} visible"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoScrollEnabled,
                            onCheckedChange = { store.setAutoScrollEnabled(it) },
                            modifier = Modifier.testTag("banner_admin_auto_scroll_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Speed:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(intervalOptions) { sec ->
                                FilterChip(
                                    selected = autoScrollSeconds == sec,
                                    onClick = { store.setAutoScrollSeconds(sec) },
                                    label = { Text("${sec}s", fontWeight = FontWeight.Bold) },
                                    enabled = autoScrollEnabled,
                                    modifier = Modifier.testTag("banner_interval_${sec}s_chip")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Add + Reset Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        editingBanner = null
                        showEditorDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("banner_admin_add_btn")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add New Banner", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("banner_admin_reset_btn")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (banners.isEmpty()) {
            item {
                EmptyPlaceholderCard(
                    title = "No banners configured",
                    subtitle = "Tap Add New Banner to create your own promotional slide, event notice, or admission campaign.",
                    icon = Icons.Default.ViewCarousel
                )
            }
        } else {
            itemsIndexed(banners, key = { _, item -> item.id }) { index, item ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (item.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_admin_card_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Top metadata badges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (item.isEnabled) adaptiveSuccessBg(isDark) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "#${index + 1} • ${if (item.isEnabled) "LIVE" else "HIDDEN"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (item.isEnabled) adaptiveSuccessFg(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = if (item.isBuiltIn) "Built-in" else "Custom",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.actionType.label.removePrefix("Open "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Live Banner Preview
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (item.isEnabled) 1f else 0.52f)
                        ) {
                            HomeBannerVisualCard(banner = item, showShimmer = false)
                        }

                        // Full A-to-Z Action Bar (all >= 48.dp touch targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = item.isEnabled,
                                    onCheckedChange = { enabled ->
                                        store.toggleBannerEnabled(item.id, enabled)
                                    },
                                    modifier = Modifier.testTag("banner_toggle_${item.id}")
                                )
                                Text(
                                    text = if (item.isEnabled) "On" else "Off",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { store.moveBannerUp(item.id) },
                                    enabled = index > 0,
                                    modifier = Modifier.testTag("banner_up_${item.id}")
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move banner up")
                                }
                                IconButton(
                                    onClick = { store.moveBannerDown(item.id) },
                                    enabled = index < banners.lastIndex,
                                    modifier = Modifier.testTag("banner_down_${item.id}")
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move banner down")
                                }
                                IconButton(
                                    onClick = {
                                        editingBanner = item
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.testTag("banner_edit_${item.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit banner", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { pendingDeleteBanner = item },
                                    modifier = Modifier.testTag("banner_delete_${item.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete banner", tint = adaptiveErrorFg(isDark))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        HomeBannerEditorDialog(
            initial = editingBanner,
            onSave = { draft, insertAtTop ->
                if (editingBanner == null) {
                    store.addBanner(
                        eyebrow = draft.eyebrow,
                        title = draft.title,
                        subtitleUr = draft.subtitleUr,
                        ctaLabel = draft.ctaLabel,
                        actionType = draft.actionType,
                        actionTarget = draft.actionTarget,
                        themePreset = draft.themePreset,
                        imagePath = draft.imagePath,
                        isEnabled = draft.isEnabled,
                        insertAtTop = insertAtTop
                    )
                    Toast.makeText(context, "New banner added to Home Page!", Toast.LENGTH_SHORT).show()
                } else {
                    store.updateBanner(draft)
                    Toast.makeText(context, "Banner updated!", Toast.LENGTH_SHORT).show()
                }
                showEditorDialog = false
                editingBanner = null
            },
            onDismiss = {
                showEditorDialog = false
                editingBanner = null
            }
        )
    }

    if (pendingDeleteBanner != null) {
        val target = pendingDeleteBanner!!
        AlertDialog(
            onDismissRequest = { pendingDeleteBanner = null },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = adaptiveErrorFg(isDark)) },
            title = { Text("Delete Banner?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${target.title.replace("\n", " ")}\" from the Home Page carousel?") },
            confirmButton = {
                Button(
                    onClick = {
                        store.deleteBanner(target.id)
                        Toast.makeText(context, "Banner deleted.", Toast.LENGTH_SHORT).show()
                        pendingDeleteBanner = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBanner = null }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = { Icon(Icons.Default.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Reset Default Banners?", fontWeight = FontWeight.Bold) },
            text = { Text("This restores the 6 default Hafiz Quran Academy banners and removes custom added banners.") },
            confirmButton = {
                Button(
                    onClick = {
                        store.resetToDefaults()
                        Toast.makeText(context, "Default banners restored.", Toast.LENGTH_SHORT).show()
                        showResetConfirm = false
                    }
                ) { Text("Reset Now", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBannerEditorDialog(
    initial: HomeBannerItem?,
    onSave: (HomeBannerItem, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var eyebrow by remember(initial) { mutableStateOf(initial?.eyebrow ?: "SPECIAL PROMOTION") }
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var subtitleUr by remember(initial) { mutableStateOf(initial?.subtitleUr ?: "") }
    var ctaLabel by remember(initial) { mutableStateOf(initial?.ctaLabel ?: "Enroll Now") }
    var actionType by remember(initial) { mutableStateOf(initial?.actionType ?: BannerActionType.ADMISSION) }
    var actionTarget by remember(initial) { mutableStateOf(initial?.actionTarget ?: "") }
    var themePreset by remember(initial) { mutableStateOf(initial?.themePreset ?: BannerThemePreset.EMERALD_GOLD) }
    var imagePath by remember(initial) { mutableStateOf(initial?.imagePath ?: "") }
    var isEnabled by remember(initial) { mutableStateOf(initial?.isEnabled ?: true) }
    var insertAtTop by remember { mutableStateOf(true) }
    var actionExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = HomeBannerStore.saveBannerImageFromUri(context, uri)
            if (savedPath != null) {
                imagePath = savedPath
            } else {
                Toast.makeText(context, "Could not load selected photo.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val previewItem = HomeBannerItem(
        id = initial?.id ?: "preview",
        eyebrow = eyebrow.ifBlank { "PROMOTION" },
        title = title.ifBlank { "Your Banner Title" },
        subtitleUr = subtitleUr,
        ctaLabel = ctaLabel,
        actionType = actionType,
        actionTarget = actionTarget,
        themePreset = themePreset,
        imagePath = imagePath,
        isEnabled = isEnabled
    )

    val eyebrowPresets = listOf("PROMOTION", "ADMISSION OPEN", "SPECIAL OFFER", "EVENT", "RAMZAN", "ANNOUNCEMENT")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add New Home Banner" else "Edit Home Banner",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HomeBannerVisualCard(banner = previewItem, showShimmer = false)
                }

                // Upload / Remove Custom Image (Zero-permission Photo Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("banner_editor_upload_photo_btn")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imagePath.isBlank()) "Upload Photo" else "Change Photo", fontWeight = FontWeight.Bold)
                    }
                    if (imagePath.isNotBlank()) {
                        OutlinedButton(
                            onClick = { imagePath = "" },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("banner_editor_remove_photo_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Category Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(eyebrowPresets) { preset ->
                        FilterChip(
                            selected = eyebrow.equals(preset, ignoreCase = true),
                            onClick = { eyebrow = preset },
                            label = { Text(preset, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                OutlinedTextField(
                    value = eyebrow,
                    onValueChange = { eyebrow = it },
                    label = { Text("Badge / Category Line") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("banner_editor_eyebrow_input")
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Banner Title *") },
                    placeholder = { Text("e.g. Ramzan Discount 20% Off") },
                    maxLines = 2,
                    isError = validationError != null,
                    modifier = Modifier.fillMaxWidth().testTag("banner_editor_title_input")
                )
                if (validationError != null) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                OutlinedTextField(
                    value = subtitleUr,
                    onValueChange = { subtitleUr = it },
                    label = { Text("Urdu Heading / Subtitle (Optional)") },
                    placeholder = { Text("نئے داخلہ پر خصوصی رعایت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("banner_editor_urdu_input")
                )

                OutlinedTextField(
                    value = ctaLabel,
                    onValueChange = { ctaLabel = it },
                    label = { Text("Button Text (CTA)") },
                    placeholder = { Text("Enroll Now / Learn More") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("banner_editor_cta_input")
                )

                // Click Action Selector
                ExposedDropdownMenuBox(
                    expanded = actionExpanded,
                    onExpandedChange = { actionExpanded = !actionExpanded }
                ) {
                    OutlinedTextField(
                        value = actionType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("On-Tap Action") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("banner_editor_action_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = actionExpanded,
                        onDismissRequest = { actionExpanded = false }
                    ) {
                        BannerActionType.entries.forEach { act ->
                            DropdownMenuItem(
                                text = { Text(act.label) },
                                onClick = {
                                    actionType = act
                                    actionExpanded = false
                                }
                            )
                        }
                    }
                }

                if (actionType == BannerActionType.URL || actionType == BannerActionType.WHATSAPP) {
                    OutlinedTextField(
                        value = actionTarget,
                        onValueChange = { actionTarget = it },
                        label = {
                            Text(
                                if (actionType == BannerActionType.URL) "Website URL (https://...)"
                                else "WhatsApp Number (e.g. 923707304820)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("banner_editor_target_input")
                    )
                }

                // Gradient Theme Swatches
                Text(
                    text = "Color Theme",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BannerThemePreset.entries) { preset ->
                        val selected = themePreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { themePreset = preset }
                                .testTag("banner_theme_${preset.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.startHex), Color(preset.endHex))
                                        )
                                    )
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected ${preset.label}",
                                        tint = Color(preset.textHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Visible on Home Page", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }

                if (initial == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Place as First Slide (#1)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        Switch(checked = insertAtTop, onCheckedChange = { insertAtTop = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        validationError = "Please enter a banner title."
                        return@Button
                    }
                    onSave(
                        HomeBannerItem(
                            id = initial?.id ?: "",
                            eyebrow = eyebrow,
                            title = title,
                            subtitleUr = subtitleUr,
                            ctaLabel = ctaLabel,
                            actionType = actionType,
                            actionTarget = actionTarget,
                            themePreset = themePreset,
                            imagePath = imagePath,
                            isEnabled = isEnabled,
                            sortOrder = initial?.sortOrder ?: 0,
                            isBuiltIn = initial?.isBuiltIn ?: false
                        ),
                        insertAtTop
                    )
                },
                modifier = Modifier.testTag("banner_editor_save_btn")
            ) {
                Text(if (initial == null) "Add Banner" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
