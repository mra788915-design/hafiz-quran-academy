package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.QuranArabicFontFamily
import com.example.util.FlashCategory
import com.example.util.IslamicFlashCard
import com.example.util.IslamicFlashesRepository
import com.example.util.rememberArabicWordReciter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

private val flashBgBitmapCache = ConcurrentHashMap<Int, androidx.compose.ui.graphics.ImageBitmap>()

@Composable
private fun rememberAsyncDrawableBitmap(@androidx.annotation.DrawableRes resId: Int): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(resId) { mutableStateOf(flashBgBitmapCache[resId]) }
    LaunchedEffect(resId) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                flashBgBitmapCache[resId] ?: runCatching {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()?.also {
                        flashBgBitmapCache[resId] = it
                    }
                }.getOrNull()
            }
            bitmap = loaded
        }
    }
    return bitmap
}

@Composable
fun IslamicFlashesScreen(
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember(context) { AppSettingsManager.getInstance(context) }
    val bookmarkedIds by settings.bookmarkedFlashIds.collectAsStateWithLifecycle()
    val reciter = rememberArabicWordReciter()

    var selectedCategory by remember { mutableStateOf(FlashCategory.ALL) }
    var showSavedOnly by remember { mutableStateOf(false) }

    val todayFeatured = remember { IslamicFlashesRepository.getTodayFeaturedFlash() }
    val dailyOrderedFlashes = remember { IslamicFlashesRepository.getDailyOrderedFlashes() }

    val filteredFlashes = remember(selectedCategory, showSavedOnly, bookmarkedIds, dailyOrderedFlashes) {
        dailyOrderedFlashes.filter { card ->
            val catOk = selectedCategory == FlashCategory.ALL || card.category == selectedCategory
            val savedOk = !showSavedOnly || card.id in bookmarkedIds
            catOk && savedOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (onBackClick != null) {
            PortalSubScreenBackBar(
                title = "Islamic Flashes • اسلامی فلیشز",
                subtitle = "Share Quranic Ayahs & Hadith Cards with Academy Logo",
                onBack = onBackClick
            )
        }

        // Today's Daily Special Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            shadowElevation = 4.dp,
            border = BorderStroke(1.1.dp, GoldChampagne.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            if (LocalIsDarkTheme.current) listOf(DeepTealHeroStart, DeepTealHeroEnd)
                            else listOf(com.example.ui.theme.LightEmeraldHeroStart, com.example.ui.theme.LightEmeraldHeroEnd)
                        )
                    )
            ) {
                PremiumShimmerSheenOverlay(
                    tint = GoldChampagne,
                    maxAlpha = 0.14f,
                    durationMillis = 4200,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = todayFeatured.dayLabelEn ?: "Daily Flash",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GoldChampagne
                        )
                        Text(
                            text = "Updates automatically every day with today's reminder",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = todayFeatured.dayLabelUr ?: "آج کا پیغام",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }
                PremiumGoldAccentRule(
                    height = 1.2.dp,
                    alpha = 0.55f,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Category Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = showSavedOnly,
                    onClick = { showSavedOnly = !showSavedOnly },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showSavedOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Saved (${bookmarkedIds.size})", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("flashes_filter_saved")
                )
            }
            items(FlashCategory.entries) { cat ->
                FilterChip(
                    selected = !showSavedOnly && selectedCategory == cat,
                    onClick = {
                        showSavedOnly = false
                        selectedCategory = cat
                    },
                    label = {
                        Text(
                            text = "${cat.labelEn} • ${cat.labelUr}",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("flashes_cat_${cat.name.lowercase()}")
                )
            }
        }

        if (filteredFlashes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyPlaceholderCard(
                    title = "No saved flashes yet",
                    subtitle = "Tap the bookmark icon on any Quran or Hadith flash card to save it here.",
                    icon = Icons.Default.BookmarkBorder
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredFlashes, key = { it.id }) { card ->
                    IslamicFlashCardView(
                        flash = card,
                        isBookmarked = card.id in bookmarkedIds,
                        onToggleBookmark = { settings.toggleFlashBookmark(card.id) },
                        onSpeakArabic = { reciter.reciteFullArabicText("flash_${card.id}", card.arabicText) },
                        onCopy = { copyFlashToClipboard(context, card) },
                        onShare = {
                            scope.launch {
                                shareIslamicFlashCardAsImage(context, card)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flash_card_${card.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun HomeIslamicFlashesStrip(
    onOpenAllFlashes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember(context) { AppSettingsManager.getInstance(context) }
    val bookmarkedIds by settings.bookmarkedFlashIds.collectAsStateWithLifecycle()
    val featured = remember { IslamicFlashesRepository.getDailyOrderedFlashes().take(6) }
    val todayFlash = featured.firstOrNull()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Islamic Flashes • روزانہ فلیشز",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = todayFlash?.let { "Today: ${it.dayLabelEn ?: "Daily Reflection"} • ${it.dayLabelUr ?: "آج کا پیغام"}" }
                        ?: "Share Ayah & Hadith cards with Hafiz Academy logo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onOpenAllFlashes,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_flashes_see_all_btn")
            ) {
                Text("See All", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(featured, key = { it.id }) { card ->
                IslamicFlashCardView(
                    flash = card,
                    isBookmarked = card.id in bookmarkedIds,
                    compact = true,
                    onToggleBookmark = { settings.toggleFlashBookmark(card.id) },
                    onSpeakArabic = null,
                    onCopy = { copyFlashToClipboard(context, card) },
                    onShare = {
                        scope.launch {
                            shareIslamicFlashCardAsImage(context, card)
                        }
                    },
                    modifier = Modifier
                        .width(292.dp)
                        .testTag("home_flash_card_${card.id}")
                )
            }
        }
    }
}

@Composable
fun IslamicFlashCardView(
    flash: IslamicFlashCard,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onSpeakArabic: (() -> Unit)?,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLight = flash.theme.isLightBackground
    val primaryInk = if (isLight) Color(0xFF1E293B) else Color.White
    val secondaryInk = if (isLight) Color(0xFF334155) else Color.White.copy(alpha = 0.92f)
    val refInk = if (isLight) Color(0xFF0F5655) else GoldChampagne

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (isLight) 0.5f else 0.14f)),
        color = Color(0xFF0B2226)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Artwork & Calligraphy Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 232.dp else 300.dp)
            ) {
                val bgBitmap = rememberAsyncDrawableBitmap(flash.theme.bgDrawableRes)
                if (bgBitmap != null) {
                    Image(
                        bitmap = bgBitmap,
                        contentDescription = flash.category.labelEn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (isLight) Color(0xFFF6EFE2) else DeepTealHeroStart
                            )
                    )
                }
                // Atmospheric readability gradient scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isLight) {
                                    listOf(
                                        Color(0xD9FCF7EE),
                                        Color(0x99FCF7EE),
                                        Color(0x18FCF7EE)
                                    )
                                } else {
                                    listOf(
                                        Color(0xD0061B1E),
                                        Color(0x96061B1E),
                                        Color(0x28061B1E)
                                    )
                                }
                            )
                        )
                )

                // Top Category Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isLight) Color(0xCC0F5655) else Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = flash.category.labelEn.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                // Centered/Upper Calligraphy Block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (compact) 42.dp else 54.dp,
                            bottom = 16.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
                ) {
                    Text(
                        text = flash.arabicText,
                        fontFamily = QuranArabicFontFamily,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontSize = if (compact) 21.sp else 26.sp,
                        lineHeight = if (compact) 36.sp else 44.sp,
                        color = primaryInk,
                        textAlign = TextAlign.Center,
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = flash.urduText,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 16.5.sp else 19.5.sp,
                        lineHeight = if (compact) 26.sp else 32.sp,
                        color = secondaryInk,
                        textAlign = TextAlign.Center,
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = flash.reference,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.sp else 14.5.sp,
                        color = refInk,
                        textAlign = TextAlign.Center
                    )
                    if (!compact) {
                        Text(
                            text = flash.englishText,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Branded Islam-360-Inspired Footer Ribbon with NEW Hafiz Quran Academy Logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = if (LocalIsDarkTheme.current) {
                                listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF0A4740))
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(AmberCounterGlow)
                        .align(Alignment.TopCenter)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0D1F35),
                            border = BorderStroke(1.2.dp, GoldChampagne),
                            modifier = Modifier.size(if (compact) 34.dp else 40.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hafiz_academy_logo),
                                contentDescription = "Hafiz Quran Academy Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hafiz Quran Academy",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 11.5.sp else 12.5.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "حفظ قرآن اکیڈمی • Quran & Islamic Education",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = GoldChampagne,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onSpeakArabic != null) {
                            IconButton(
                                onClick = onSpeakArabic,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Listen Arabic",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save Flash",
                                tint = if (isBookmarked) AmberCounterGlow else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!compact) {
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Text",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("share_flash_${flash.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Flash Image",
                                tint = GoldChampagne,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyFlashToClipboard(context: Context, flash: IslamicFlashCard) {
    val text = buildString {
        appendLine(flash.arabicText)
        appendLine()
        appendLine(flash.urduText)
        appendLine(flash.englishText)
        appendLine(flash.reference)
        appendLine()
        append("— Hafiz Quran Academy")
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Islamic Flash", text))
    Toast.makeText(context, "Flash copied to clipboard", Toast.LENGTH_SHORT).show()
}

private suspend fun shareIslamicFlashCardAsImage(context: Context, flash: IslamicFlashCard) {
    val uriResult = withContext(Dispatchers.IO) {
        runCatching {
            val size = 1080
            val footerHeight = 148
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // 1. Background photo
            val bgRaw = BitmapFactory.decodeResource(context.resources, flash.theme.bgDrawableRes)
            if (bgRaw != null) {
                val destRect = RectF(0f, 0f, size.toFloat(), (size - footerHeight).toFloat())
                val srcRatio = bgRaw.width.toFloat() / bgRaw.height.toFloat()
                val dstRatio = destRect.width() / destRect.height()
                val srcRect = if (srcRatio > dstRatio) {
                    val cropW = (bgRaw.height * dstRatio).toInt()
                    val left = (bgRaw.width - cropW) / 2
                    android.graphics.Rect(left, 0, left + cropW, bgRaw.height)
                } else {
                    val cropH = (bgRaw.width / dstRatio).toInt()
                    val top = (bgRaw.height - cropH) / 2
                    android.graphics.Rect(0, top, bgRaw.width, top + cropH)
                }
                canvas.drawBitmap(bgRaw, srcRect, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawColor(android.graphics.Color.parseColor("#073234"))
            }

            // 2. Scrim overlay for readability
            val scrimPaint = Paint().apply {
                shader = if (flash.theme.isLightBackground) {
                    LinearGradient(
                        0f, 0f, 0f, (size - footerHeight).toFloat(),
                        intArrayOf(0xE8FCF7EE.toInt(), 0xB8FCF7EE.toInt(), 0x22FCF7EE),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    LinearGradient(
                        0f, 0f, 0f, (size - footerHeight).toFloat(),
                        intArrayOf(0xE0061B1E.toInt(), 0xAA061B1E.toInt(), 0x33061B1E),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            }
            canvas.drawRect(0f, 0f, size.toFloat(), (size - footerHeight).toFloat(), scrimPaint)

            // 3. Fonts
            val arabicTf = runCatching { ResourcesCompat.getFont(context, R.font.kfgqpc_uthmanic_hafs) }.getOrNull() ?: Typeface.DEFAULT
            val urduTf = runCatching { ResourcesCompat.getFont(context, R.font.jameel_noori_nastaleeq) }.getOrNull() ?: Typeface.DEFAULT_BOLD
            val primaryColor = if (flash.theme.isLightBackground) android.graphics.Color.parseColor("#1E293B") else android.graphics.Color.WHITE
            val secondaryColor = if (flash.theme.isLightBackground) android.graphics.Color.parseColor("#334155") else 0xF0FFFFFF.toInt()
            val refColor = if (flash.theme.isLightBackground) android.graphics.Color.parseColor("#0F5655") else android.graphics.Color.parseColor("#FDE68A")

            val textWidth = size - 130
            var cursorY = 120f

            // Arabic Block
            val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                textSize = 62f
                typeface = arabicTf
            }
            val arabicLayout = StaticLayout.Builder
                .obtain(flash.arabicText, 0, flash.arabicText.length, arabicPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(14f, 1.0f)
                .build()
            canvas.save()
            canvas.translate(65f, cursorY)
            arabicLayout.draw(canvas)
            canvas.restore()
            cursorY += arabicLayout.height + 36f

            // Urdu Block
            val urduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryColor
                textSize = 48f
                typeface = Typeface.create(urduTf, Typeface.BOLD)
            }
            val urduLayout = StaticLayout.Builder
                .obtain(flash.urduText, 0, flash.urduText.length, urduPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(10f, 1.0f)
                .build()
            canvas.save()
            canvas.translate(65f, cursorY)
            urduLayout.draw(canvas)
            canvas.restore()
            cursorY += urduLayout.height + 24f

            // Reference
            val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = refColor
                textSize = 36f
                typeface = Typeface.create(urduTf, Typeface.BOLD)
            }
            val refLayout = StaticLayout.Builder
                .obtain(flash.reference, 0, flash.reference.length, refPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            canvas.save()
            canvas.translate(65f, cursorY)
            refLayout.draw(canvas)
            canvas.restore()

            // 4. Branded Footer Strip with Golden Bar & NEW Hafiz Academy Logo
            val footerTop = (size - footerHeight).toFloat()
            val footerPaint = Paint().apply {
                shader = LinearGradient(
                    0f, footerTop, size.toFloat(), size.toFloat(),
                    intArrayOf(
                        android.graphics.Color.parseColor("#073234"),
                        android.graphics.Color.parseColor("#0F5655"),
                        android.graphics.Color.parseColor("#0A4740")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, footerTop, size.toFloat(), size.toFloat(), footerPaint)

            val goldBarPaint = Paint().apply { color = android.graphics.Color.parseColor("#FFB300") }
            canvas.drawRect(0f, footerTop, size.toFloat(), footerTop + 9f, goldBarPaint)

            // Circular Logo Stamp
            val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.hafiz_academy_logo)
            val logoCx = 112f
            val logoCy = footerTop + footerHeight / 2f + 2f
            val logoRadius = 50f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#FDE68A")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            if (logoBmp != null) {
                val clipPath = android.graphics.Path().apply {
                    addCircle(logoCx, logoCy, logoRadius - 2f, android.graphics.Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(
                    logoBmp,
                    null,
                    RectF(logoCx - logoRadius, logoCy - logoRadius, logoCx + logoRadius, logoCy + logoRadius),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                canvas.restore()
            }
            canvas.drawCircle(logoCx, logoCy, logoRadius, ringPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 38f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Hafiz Quran Academy", 184f, footerTop + 68f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#FDE68A")
                textSize = 26f
                typeface = Typeface.DEFAULT
            }
            canvas.drawText("Quran, Prayer Times, Masail & Academy Learning", 184f, footerTop + 108f, subPaint)

            val outFile = File(context.cacheDir, "hafiz_flash_${flash.id}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bmp.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    val uri = uriResult.getOrNull()
    if (uri != null) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${flash.arabicText}\n\n${flash.urduText}\n${flash.englishText}\n${flash.reference}\n\nShared via Hafiz Quran Academy"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Islamic Flash"))
    } else {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "${flash.arabicText}\n\n${flash.urduText}\n${flash.englishText}\n${flash.reference}\n\nShared via Hafiz Quran Academy"
            )
        }
        context.startActivity(Intent.createChooser(fallback, "Share Islamic Flash"))
    }
}
