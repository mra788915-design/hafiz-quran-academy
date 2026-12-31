package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class BannerActionType(val label: String, val key: String) {
    ADMISSION("Open Online Admission", "admission"),
    TASBIH("Open Tasbih Counter", "tasbih"),
    FLASHES("Open Islamic Flashes", "flashes"),
    RAMZAN("Open Ramzan Timetable", "ramzan"),
    MASAIL("Open Islamic Masail", "masail"),
    QURAN("Open Al-Quran & Dua", "quran"),
    ASMA("Open Asma-ul-Husna", "asma"),
    QIBLA("Open Qibla Compass", "qibla"),
    QUIZ("Open Daily Quiz", "quiz"),
    PORTALS("Open Academy Portals", "portals"),
    WHATSAPP("Open WhatsApp Chat", "whatsapp"),
    URL("Open Website Link", "url"),
    NONE("Display Only (No Action)", "none");

    companion object {
        fun fromKey(key: String?): BannerActionType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
                ?: ADMISSION
    }
}

enum class BannerThemePreset(
    val label: String,
    val startHex: Long,
    val midHex: Long,
    val endHex: Long,
    val textHex: Long,
    val ctaBgHex: Long,
    val ctaTextHex: Long
) {
    AMBER_GOLD(
        label = "Amber Gold",
        startHex = 0xFFFFC145,
        midHex = 0xFFFFAE2B,
        endHex = 0xFFF59316,
        textHex = 0xFF073234,
        ctaBgHex = 0xFF073234,
        ctaTextHex = 0xFFF5D88C
    ),
    EMERALD_GOLD(
        label = "Emerald",
        startHex = 0xFF065F46,
        midHex = 0xFF047857,
        endHex = 0xFF0D9488,
        textHex = 0xFFFFFFFF,
        ctaBgHex = 0xFFFFC145,
        ctaTextHex = 0xFF073234
    ),
    ROYAL_NAVY(
        label = "Royal Navy",
        startHex = 0xFF0F172A,
        midHex = 0xFF1E3A5F,
        endHex = 0xFF0C4A6E,
        textHex = 0xFFFFFFFF,
        ctaBgHex = 0xFFF5D88C,
        ctaTextHex = 0xFF0F172A
    ),
    DEEP_TEAL(
        label = "Academy Teal",
        startHex = 0xFF073234,
        midHex = 0xFF0F5655,
        endHex = 0xFF147D79,
        textHex = 0xFFFFFFFF,
        ctaBgHex = 0xFFFFB733,
        ctaTextHex = 0xFF073234
    ),
    SUNSET_CORAL(
        label = "Promo Coral",
        startHex = 0xFF9F1239,
        midHex = 0xFFBE123C,
        endHex = 0xFFE11D48,
        textHex = 0xFFFFFFFF,
        ctaBgHex = 0xFFFFE4E6,
        ctaTextHex = 0xFF881337
    ),
    PLUM_ROYAL(
        label = "Ramzan Plum",
        startHex = 0xFF4C1D95,
        midHex = 0xFF6D28D9,
        endHex = 0xFF7C3AED,
        textHex = 0xFFFFFFFF,
        ctaBgHex = 0xFFFDE68A,
        ctaTextHex = 0xFF3B0764
    );

    companion object {
        fun fromName(name: String?): BannerThemePreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AMBER_GOLD
    }
}

data class HomeBannerItem(
    val id: String,
    val eyebrow: String,
    val title: String,
    val subtitleUr: String = "",
    val ctaLabel: String = "View Details",
    val actionType: BannerActionType = BannerActionType.ADMISSION,
    val actionTarget: String = "",
    val themePreset: BannerThemePreset = BannerThemePreset.AMBER_GOLD,
    val imagePath: String = "",
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val isBuiltIn: Boolean = false
)

class HomeBannerStore private constructor(private val prefs: SharedPreferences) {
    private val _banners = MutableStateFlow(loadBanners())
    val banners: StateFlow<List<HomeBannerItem>> = _banners.asStateFlow()

    private val _autoScrollEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SCROLL_ENABLED, true))
    val autoScrollEnabled: StateFlow<Boolean> = _autoScrollEnabled.asStateFlow()

    private val _autoScrollSeconds = MutableStateFlow(
        prefs.getInt(KEY_AUTO_SCROLL_SECONDS, DEFAULT_AUTO_SCROLL_SECONDS).coerceIn(MIN_SCROLL_SECONDS, MAX_SCROLL_SECONDS)
    )
    val autoScrollSeconds: StateFlow<Int> = _autoScrollSeconds.asStateFlow()

    fun getActiveBanners(): List<HomeBannerItem> =
        _banners.value.filter { it.isEnabled }.sortedBy { it.sortOrder }

    fun addBanner(
        eyebrow: String,
        title: String,
        subtitleUr: String = "",
        ctaLabel: String = "View Details",
        actionType: BannerActionType = BannerActionType.NONE,
        actionTarget: String = "",
        themePreset: BannerThemePreset = BannerThemePreset.EMERALD_GOLD,
        imagePath: String = "",
        isEnabled: Boolean = true,
        insertAtTop: Boolean = true
    ): HomeBannerItem {
        val current = _banners.value.sortedBy { it.sortOrder }.toMutableList()
        val newItem = HomeBannerItem(
            id = "banner_${UUID.randomUUID().toString().take(8)}",
            eyebrow = eyebrow.trim().ifBlank { "PROMOTION" },
            title = title.trim(),
            subtitleUr = subtitleUr.trim(),
            ctaLabel = ctaLabel.trim().ifBlank { "Explore" },
            actionType = actionType,
            actionTarget = actionTarget.trim(),
            themePreset = themePreset,
            imagePath = imagePath.trim(),
            isEnabled = isEnabled,
            sortOrder = 0,
            isBuiltIn = false
        )
        if (insertAtTop) {
            current.add(0, newItem)
        } else {
            current.add(newItem)
        }
        val normalized = normalizeOrder(current)
        saveBanners(normalized)
        return normalized.first { it.id == newItem.id }
    }

    fun updateBanner(updated: HomeBannerItem): Boolean {
        val current = _banners.value
        val exists = current.any { it.id == updated.id }
        if (!exists) return false
        val previous = current.first { it.id == updated.id }
        if (previous.imagePath.isNotBlank() && previous.imagePath != updated.imagePath) {
            deleteInternalImageIfOwned(previous.imagePath)
        }
        val next = current.map { if (it.id == updated.id) updated.copy(sortOrder = it.sortOrder) else it }
        saveBanners(normalizeOrder(next))
        return true
    }

    fun toggleBannerEnabled(id: String, enabled: Boolean): Boolean {
        val current = _banners.value
        if (current.none { it.id == id }) return false
        val next = current.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        saveBanners(normalizeOrder(next))
        return true
    }

    fun deleteBanner(id: String): Boolean {
        val current = _banners.value
        val target = current.firstOrNull { it.id == id } ?: return false
        if (target.imagePath.isNotBlank()) {
            deleteInternalImageIfOwned(target.imagePath)
        }
        val next = current.filterNot { it.id == id }
        saveBanners(normalizeOrder(next))
        return true
    }

    fun moveBannerUp(id: String): Boolean {
        val list = _banners.value.sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx <= 0) return false
        val tmp = list[idx - 1]
        list[idx - 1] = list[idx]
        list[idx] = tmp
        saveBanners(normalizeOrder(list))
        return true
    }

    fun moveBannerDown(id: String): Boolean {
        val list = _banners.value.sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0 || idx >= list.lastIndex) return false
        val tmp = list[idx + 1]
        list[idx + 1] = list[idx]
        list[idx] = tmp
        saveBanners(normalizeOrder(list))
        return true
    }

    fun setAutoScrollEnabled(enabled: Boolean) {
        _autoScrollEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SCROLL_ENABLED, enabled).apply()
    }

    fun setAutoScrollSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(MIN_SCROLL_SECONDS, MAX_SCROLL_SECONDS)
        _autoScrollSeconds.value = clamped
        prefs.edit().putInt(KEY_AUTO_SCROLL_SECONDS, clamped).apply()
    }

    fun resetToDefaults() {
        _banners.value.forEach { if (it.imagePath.isNotBlank()) deleteInternalImageIfOwned(it.imagePath) }
        val defaults = normalizeOrder(defaultBuiltInBanners())
        saveBanners(defaults)
        setAutoScrollEnabled(true)
        setAutoScrollSeconds(DEFAULT_AUTO_SCROLL_SECONDS)
    }

    private fun normalizeOrder(list: List<HomeBannerItem>): List<HomeBannerItem> =
        list.mapIndexed { index, item -> item.copy(sortOrder = index) }

    private fun saveBanners(list: List<HomeBannerItem>) {
        _banners.value = list
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("eyebrow", item.eyebrow)
                put("title", item.title)
                put("subtitleUr", item.subtitleUr)
                put("ctaLabel", item.ctaLabel)
                put("actionType", item.actionType.key)
                put("actionTarget", item.actionTarget)
                put("themePreset", item.themePreset.name)
                put("imagePath", item.imagePath)
                put("isEnabled", item.isEnabled)
                put("sortOrder", item.sortOrder)
                put("isBuiltIn", item.isBuiltIn)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_BANNERS_JSON, arr.toString()).apply()
    }

    private fun loadBanners(): List<HomeBannerItem> {
        val raw = prefs.getString(KEY_BANNERS_JSON, null)
            ?: return normalizeOrder(defaultBuiltInBanners())
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    add(
                        HomeBannerItem(
                            id = id,
                            eyebrow = obj.optString("eyebrow", "PROMOTION"),
                            title = obj.optString("title", ""),
                            subtitleUr = obj.optString("subtitleUr", ""),
                            ctaLabel = obj.optString("ctaLabel", "Explore"),
                            actionType = BannerActionType.fromKey(obj.optString("actionType")),
                            actionTarget = obj.optString("actionTarget", ""),
                            themePreset = BannerThemePreset.fromName(obj.optString("themePreset")),
                            imagePath = obj.optString("imagePath", ""),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            sortOrder = obj.optInt("sortOrder", i),
                            isBuiltIn = obj.optBoolean("isBuiltIn", false)
                        )
                    )
                }
            }
            normalizeOrder(parsed.sortedBy { it.sortOrder })
        }.getOrElse {
            normalizeOrder(defaultBuiltInBanners())
        }
    }

    private fun deleteInternalImageIfOwned(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == IMAGE_DIR_NAME) {
                file.delete()
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "hqa_home_banners_v1"
        private const val KEY_BANNERS_JSON = "home_banners_json"
        private const val KEY_AUTO_SCROLL_ENABLED = "auto_scroll_enabled"
        private const val KEY_AUTO_SCROLL_SECONDS = "auto_scroll_seconds"
        private const val IMAGE_DIR_NAME = "home_banners"
        const val DEFAULT_AUTO_SCROLL_SECONDS = 5
        const val MIN_SCROLL_SECONDS = 2
        const val MAX_SCROLL_SECONDS = 15

        fun defaultBuiltInBanners(): List<HomeBannerItem> = listOf(
            HomeBannerItem(
                id = "builtin_admission",
                eyebrow = "Admissions Open • داخلہ جاری ہے",
                title = "Enroll Now!\nOnline Admission",
                subtitleUr = "قاعدہ، ناظرہ، حفظ و تجوید میں نیا داخلہ لیں",
                ctaLabel = "Apply Now",
                actionType = BannerActionType.ADMISSION,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 0,
                isBuiltIn = true
            ),
            HomeBannerItem(
                id = "builtin_tasbih",
                eyebrow = "Remember Allah",
                title = "Start Tasbih\nCounter",
                subtitleUr = "ذکر و اذکار اور تسبیح کا خوبصورت شمارندہ",
                ctaLabel = "Get Started",
                actionType = BannerActionType.TASBIH,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 1,
                isBuiltIn = true
            ),
            HomeBannerItem(
                id = "builtin_flashes",
                eyebrow = "Daily Inspiration",
                title = "Islamic\nFlashes",
                subtitleUr = "قرآنی آیات و احادیث اکیڈمی لوگو کے ساتھ شیئر کریں",
                ctaLabel = "Explore Flashes",
                actionType = BannerActionType.FLASHES,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 2,
                isBuiltIn = true
            ),
            HomeBannerItem(
                id = "builtin_ramzan",
                eyebrow = "Ramzan Special",
                title = "Sehri & Iftar\nTimetable",
                subtitleUr = "روزانہ سحری و افطار الرٹ اور 30 روزہ نقشہ",
                ctaLabel = "Open Times",
                actionType = BannerActionType.RAMZAN,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 3,
                isBuiltIn = true
            ),
            HomeBannerItem(
                id = "builtin_masail",
                eyebrow = "Authentic Fiqh",
                title = "Islamic\nMasail ka Hal",
                subtitleUr = "ایمان، وضو، غسل، نماز اور روزے کے مسائل",
                ctaLabel = "Read Masail",
                actionType = BannerActionType.MASAIL,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 4,
                isBuiltIn = true
            ),
            HomeBannerItem(
                id = "builtin_portals",
                eyebrow = "Academy Access",
                title = "Student &\nParent Portals",
                subtitleUr = "طالب علم اور والدین کا لائیو رزلٹ و نماز پورٹل",
                ctaLabel = "Open Portals",
                actionType = BannerActionType.PORTALS,
                themePreset = BannerThemePreset.AMBER_GOLD,
                isEnabled = true,
                sortOrder = 5,
                isBuiltIn = true
            )
        )

        /**
         * Copies a Photo Picker image safely into app-internal storage (zero storage permissions needed),
         * scaled to max 1080px wide so banners remain sharp and fast in memory.
         */
        fun saveBannerImageFromUri(context: Context, uri: Uri): String? = runCatching {
            val dir = File(context.applicationContext.filesDir, IMAGE_DIR_NAME).apply { mkdirs() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1080 || bounds.outHeight / sampleSize > 720) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null
            val outFile = File(dir, "banner_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            decoded.recycle()
            outFile.absolutePath
        }.getOrNull()

        @Volatile
        private var INSTANCE: HomeBannerStore? = null

        fun getInstance(context: Context): HomeBannerStore =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: HomeBannerStore(
                    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ).also { INSTANCE = it }
            }
    }
}
