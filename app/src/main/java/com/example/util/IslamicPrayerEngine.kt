package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerCalculationMethod(
    val displayName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutes: Int = 0
) {
    KARACHI("Karachi (Univ. of Islamic Sciences)", 18.0, 18.0, 0),
    MWL("Muslim World League (MWL)", 18.0, 17.0, 0),
    ISNA("ISNA (North America)", 15.0, 15.0, 0),
    UMM_AL_QURA("Umm al-Qura (Makkah)", 18.5, 0.0, 90),
    EGYPT("Egyptian General Authority", 19.5, 17.5, 0)
}

enum class AsrJuristic(
    val displayName: String,
    val shadowFactor: Int
) {
    HANAFI("Hanafi (2x Shadow)", 2),
    SHAFI("Shafi / Standard (1x Shadow)", 1)
}

data class CityLocationPreset(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneOffsetHours: Double
) {
    val label: String get() = "$name, $country"
}

data class PrayerSlotTime(
    val key: String, // FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA
    val displayName: String,
    val urduName: String,
    val arabicName: String,
    val timeMillis: Long,
    val formattedTime: String,
    val isAzanEligible: Boolean
)

data class PrayerTimesResult(
    val cityName: String,
    val gregorianDate: String,
    val hijriDate: String,
    val method: PrayerCalculationMethod,
    val asrJuristic: AsrJuristic,
    val slots: List<PrayerSlotTime>,
    val fajrMillis: Long,
    val sunriseMillis: Long,
    val dhuhrMillis: Long,
    val asrMillis: Long,
    val maghribMillis: Long,
    val ishaMillis: Long
) {
    fun slotByKey(key: String): PrayerSlotTime? = slots.firstOrNull { it.key == key }
}

data class NextPrayerCountdown(
    val slot: PrayerSlotTime,
    val remainingMillis: Long,
    val formattedRemaining: String
)

data class DhikrPreset(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val urduMeaning: String,
    val recommendedTarget: Int
)

data class MustahabTimings(
    val sahriEndsFormatted: String,
    val ishraqFormatted: String,
    val duhaFormatted: String,
    val zawalRangeFormatted: String,
    val iftarFormatted: String,
    val tahajjudStartFormatted: String
)

data class DailyReflectionQuote(
    val arabic: String,
    val englishTranslation: String,
    val urduTranslation: String,
    val reference: String
)

object IslamicPrayerEngine {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    val CITY_PRESETS = listOf(
        // Pakistan
        CityLocationPreset("Karachi", "Pakistan", 24.8607, 67.0011, 5.0),
        CityLocationPreset("Lahore", "Pakistan", 31.5204, 74.3587, 5.0),
        CityLocationPreset("Islamabad", "Pakistan", 33.6844, 73.0479, 5.0),
        CityLocationPreset("Rawalpindi", "Pakistan", 33.5651, 73.0169, 5.0),
        CityLocationPreset("Peshawar", "Pakistan", 34.0151, 71.5249, 5.0),
        CityLocationPreset("Quetta", "Pakistan", 30.1798, 66.9750, 5.0),
        CityLocationPreset("Multan", "Pakistan", 30.1575, 71.5249, 5.0),
        CityLocationPreset("Faisalabad", "Pakistan", 31.4504, 73.1350, 5.0),
        CityLocationPreset("Sialkot", "Pakistan", 32.4945, 74.5229, 5.0),
        CityLocationPreset("Gujranwala", "Pakistan", 32.1877, 74.1945, 5.0),
        CityLocationPreset("Hyderabad", "Pakistan", 25.3960, 68.3578, 5.0),
        CityLocationPreset("Bahawalpur", "Pakistan", 29.3544, 71.6911, 5.0),
        CityLocationPreset("Muzaffarabad", "Pakistan", 34.3700, 73.4711, 5.0),
        // Saudi Arabia
        CityLocationPreset("Makkah", "Saudi Arabia", 21.4225, 39.8262, 3.0),
        CityLocationPreset("Madinah", "Saudi Arabia", 24.4672, 39.6111, 3.0),
        CityLocationPreset("Riyadh", "Saudi Arabia", 24.7136, 46.6753, 3.0),
        CityLocationPreset("Jeddah", "Saudi Arabia", 21.4858, 39.1925, 3.0),
        CityLocationPreset("Dammam", "Saudi Arabia", 26.4207, 50.0888, 3.0),
        // UAE & Gulf
        CityLocationPreset("Dubai", "UAE", 25.2048, 55.2708, 4.0),
        CityLocationPreset("Abu Dhabi", "UAE", 24.4539, 54.3773, 4.0),
        CityLocationPreset("Sharjah", "UAE", 25.3463, 55.4209, 4.0),
        CityLocationPreset("Doha", "Qatar", 25.2854, 51.5310, 3.0),
        CityLocationPreset("Kuwait City", "Kuwait", 29.3759, 47.9774, 3.0),
        CityLocationPreset("Manama", "Bahrain", 26.2285, 50.5860, 3.0),
        CityLocationPreset("Muscat", "Oman", 23.5880, 58.3829, 4.0),
        // South Asia
        CityLocationPreset("New Delhi", "India", 28.6139, 77.2090, 5.5),
        CityLocationPreset("Mumbai", "India", 19.0760, 72.8777, 5.5),
        CityLocationPreset("Hyderabad Deccan", "India", 17.3850, 78.4867, 5.5),
        CityLocationPreset("Lucknow", "India", 26.8467, 80.9462, 5.5),
        CityLocationPreset("Dhaka", "Bangladesh", 23.8103, 90.4125, 6.0),
        CityLocationPreset("Chittagong", "Bangladesh", 22.3569, 91.7832, 6.0),
        // Southeast Asia
        CityLocationPreset("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, 8.0),
        CityLocationPreset("Penang", "Malaysia", 5.4164, 100.3327, 8.0),
        CityLocationPreset("Singapore", "Singapore", 1.3521, 103.8198, 8.0),
        CityLocationPreset("Jakarta", "Indonesia", -6.2088, 106.8456, 7.0),
        CityLocationPreset("Surabaya", "Indonesia", -7.2575, 112.7521, 7.0),
        // Middle East & Africa
        CityLocationPreset("Istanbul", "Turkey", 41.0082, 28.9784, 3.0),
        CityLocationPreset("Ankara", "Turkey", 39.9334, 32.8597, 3.0),
        CityLocationPreset("Konya", "Turkey", 37.8746, 32.4932, 3.0),
        CityLocationPreset("Cairo", "Egypt", 30.0444, 31.2357, 2.0),
        CityLocationPreset("Alexandria", "Egypt", 31.2001, 29.9187, 2.0),
        CityLocationPreset("Casablanca", "Morocco", 33.5731, -7.5898, 1.0),
        CityLocationPreset("Johannesburg", "South Africa", -26.2041, 28.0473, 2.0),
        CityLocationPreset("Cape Town", "South Africa", -33.9249, 18.4241, 2.0),
        CityLocationPreset("Abuja", "Nigeria", 9.0765, 7.3986, 1.0),
        // Europe
        CityLocationPreset("London", "UK", 51.5072, -0.1276, 0.0),
        CityLocationPreset("Birmingham", "UK", 52.4862, -1.8904, 0.0),
        CityLocationPreset("Manchester", "UK", 53.4808, -2.2426, 0.0),
        CityLocationPreset("Bradford", "UK", 53.7960, -1.7594, 0.0),
        CityLocationPreset("Paris", "France", 48.8566, 2.3522, 1.0),
        CityLocationPreset("Berlin", "Germany", 52.5200, 13.4050, 1.0),
        CityLocationPreset("Frankfurt", "Germany", 50.1109, 8.6821, 1.0),
        CityLocationPreset("Amsterdam", "Netherlands", 52.3676, 4.9041, 1.0),
        // Americas & Oceania
        CityLocationPreset("New York", "USA", 40.7128, -74.0060, -5.0),
        CityLocationPreset("Chicago", "USA", 41.8781, -87.6298, -6.0),
        CityLocationPreset("Houston", "USA", 29.7604, -95.3698, -6.0),
        CityLocationPreset("Los Angeles", "USA", 34.0522, -118.2437, -8.0),
        CityLocationPreset("Toronto", "Canada", 43.6532, -79.3832, -5.0),
        CityLocationPreset("Montreal", "Canada", 45.5017, -73.5673, -5.0),
        CityLocationPreset("Vancouver", "Canada", 49.2827, -123.1207, -8.0),
        CityLocationPreset("Sydney", "Australia", -33.8688, 151.2093, 10.0),
        CityLocationPreset("Melbourne", "Australia", -37.8136, 144.9631, 10.0),
        // East Asia
        CityLocationPreset("Tokyo", "Japan", 35.6762, 139.6503, 9.0)
    )

    fun countries(): List<String> = CITY_PRESETS.map { it.country }.distinct()

    fun citiesForCountry(country: String): List<CityLocationPreset> =
        if (country.equals("All", ignoreCase = true)) CITY_PRESETS
        else CITY_PRESETS.filter { it.country.equals(country, ignoreCase = true) }

    fun searchCities(query: String, countryFilter: String = "All"): List<CityLocationPreset> {
        val base = citiesForCountry(countryFilter)
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) return base
        return base.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.country.lowercase(Locale.US).contains(q)
        }
    }

    fun inferBestMethodForCountry(country: String): PrayerCalculationMethod = when (country.lowercase(Locale.US)) {
        "pakistan", "india", "bangladesh" -> PrayerCalculationMethod.KARACHI
        "saudi arabia", "uae", "qatar", "kuwait", "bahrain", "oman" -> PrayerCalculationMethod.UMM_AL_QURA
        "usa", "canada" -> PrayerCalculationMethod.ISNA
        "egypt", "nigeria", "south africa" -> PrayerCalculationMethod.EGYPT
        else -> PrayerCalculationMethod.MWL
    }

    val DHIKR_PRESETS = listOf(
        DhikrPreset("subhanallah", "سُبْحَانَ اللّٰهِ", "SubhanAllah", "اللہ پاک ہے", 33),
        DhikrPreset("alhamdulillah", "اَلْحَمْدُ لِلّٰهِ", "Alhamdulillah", "تمام تعریفیں اللہ کے لیے ہیں", 33),
        DhikrPreset("allahuakbar", "اَللّٰهُ أَكْبَرُ", "Allahu Akbar", "اللہ سب سے بڑا ہے", 34),
        DhikrPreset("astaghfirullah", "أَسْتَغْفِرُ اللّٰهَ", "Astaghfirullah", "میں اللہ سے مغفرت طلب کرتا ہوں", 100),
        DhikrPreset("kalima", "لَا إِلٰهَ إِلَّا اللّٰهُ", "La ilaha illallah", "اللہ کے سوا کوئی معبود نہیں", 100),
        DhikrPreset("durood", "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ", "Durood Sharif", "اے اللہ محمد ﷺ پر درود بھیج", 100)
    )

    fun calculatePrayerTimes(
        year: Int,
        month: Int, // 1..12
        day: Int,   // 1..31
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double,
        cityName: String = "Karachi, Pakistan",
        method: PrayerCalculationMethod = PrayerCalculationMethod.KARACHI,
        asrJuristic: AsrJuristic = AsrJuristic.HANAFI
    ): PrayerTimesResult {
        val julianDay = computeJulianDay(year, month, day) - longitude / (15.0 * 24.0)

        var fajrHours = computePrayerTimeHours(julianDay, 5.0 / 24.0, latitude, method.fajrAngle, ccw = true)
        var sunriseHours = computeSunAngleHours(julianDay, 6.0 / 24.0, latitude, 0.833, ccw = true)
        val dhuhrHours = computeMidDayHours(julianDay, 12.0 / 24.0)
        val asrHours = computeAsrHours(julianDay, 13.0 / 24.0, latitude, asrJuristic.shadowFactor.toDouble())
        val sunsetHours = computeSunAngleHours(julianDay, 18.0 / 24.0, latitude, 0.833, ccw = false)
        var ishaHours = if (method.ishaFixedMinutes > 0) {
            sunsetHours + method.ishaFixedMinutes / 60.0
        } else {
            computePrayerTimeHours(julianDay, 18.0 / 24.0, latitude, method.ishaAngle, ccw = false)
        }

        // Adjust to local solar + timezone hours
        val shift = timezoneOffsetHours - longitude / 15.0
        fajrHours = normalizeHour(fajrHours + shift)
        sunriseHours = normalizeHour(sunriseHours + shift)
        val dhuhrLocal = normalizeHour(dhuhrHours + shift + 2.0 / 60.0) // 2 min ihtiyat post-zawal
        val asrLocal = normalizeHour(asrHours + shift)
        val maghribLocal = normalizeHour(sunsetHours + shift + 1.0 / 60.0) // 1 min ihtiyat post-sunset
        ishaHours = normalizeHour(ishaHours + shift)

        val dayBaseCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun toMillis(hours: Double): Long {
            val totalMinutes = (hours * 60.0).roundToInt().coerceIn(0, 23 * 60 + 59)
            return (dayBaseCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, totalMinutes / 60)
                set(Calendar.MINUTE, totalMinutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val fajrMs = toMillis(fajrHours)
        val sunriseMs = toMillis(sunriseHours)
        val dhuhrMs = toMillis(dhuhrLocal)
        val asrMs = toMillis(asrLocal)
        val maghribMs = toMillis(maghribLocal)
        val ishaMs = toMillis(ishaHours)

        val fmt = SimpleDateFormat("hh:mm a", Locale.US)
        val gregDate = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(dayBaseCal.time)
        val hijriDate = formatHijriDate(year, month, day)

        val slots = listOf(
            PrayerSlotTime("FAJR", "Fajr", "فجر", "الفجر", fajrMs, fmt.format(Date(fajrMs)), true),
            PrayerSlotTime("SUNRISE", "Sunrise", "طلوعِ آفتاب", "الشروق", sunriseMs, fmt.format(Date(sunriseMs)), false),
            PrayerSlotTime("DHUHR", "Dhuhr", "ظہر", "الظهر", dhuhrMs, fmt.format(Date(dhuhrMs)), true),
            PrayerSlotTime("ASR", "Asr", "عصر", "العصر", asrMs, fmt.format(Date(asrMs)), true),
            PrayerSlotTime("MAGHRIB", "Maghrib", "مغرب", "المغرب", maghribMs, fmt.format(Date(maghribMs)), true),
            PrayerSlotTime("ISHA", "Isha", "عشاء", "العشاء", ishaMs, fmt.format(Date(ishaMs)), true)
        )

        return PrayerTimesResult(
            cityName = cityName,
            gregorianDate = gregDate,
            hijriDate = hijriDate,
            method = method,
            asrJuristic = asrJuristic,
            slots = slots,
            fajrMillis = fajrMs,
            sunriseMillis = sunriseMs,
            dhuhrMillis = dhuhrMs,
            asrMillis = asrMs,
            maghribMillis = maghribMs,
            ishaMillis = ishaMs
        )
    }

    fun calculateForDate(
        nowMillis: Long = System.currentTimeMillis(),
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double? = null,
        cityName: String = "Karachi, Pakistan",
        method: PrayerCalculationMethod = PrayerCalculationMethod.KARACHI,
        asrJuristic: AsrJuristic = AsrJuristic.HANAFI
    ): PrayerTimesResult {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val tzHours = timezoneOffsetHours
            ?: (TimeZone.getDefault().getOffset(nowMillis) / 3_600_000.0)
        return calculatePrayerTimes(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            latitude = latitude,
            longitude = longitude,
            timezoneOffsetHours = tzHours,
            cityName = cityName,
            method = method,
            asrJuristic = asrJuristic
        )
    }

    fun getNextPrayer(
        nowMillis: Long,
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double? = null,
        cityName: String = "Karachi, Pakistan",
        method: PrayerCalculationMethod = PrayerCalculationMethod.KARACHI,
        asrJuristic: AsrJuristic = AsrJuristic.HANAFI
    ): NextPrayerCountdown {
        val today = calculateForDate(nowMillis, latitude, longitude, timezoneOffsetHours, cityName, method, asrJuristic)
        val nextToday = today.slots.firstOrNull { it.isAzanEligible && it.timeMillis > nowMillis }
        val targetSlot = if (nextToday != null) {
            nextToday
        } else {
            val tomorrow = calculateForDate(
                nowMillis = nowMillis + 24L * 3600_000L,
                latitude = latitude,
                longitude = longitude,
                timezoneOffsetHours = timezoneOffsetHours,
                cityName = cityName,
                method = method,
                asrJuristic = asrJuristic
            )
            tomorrow.slots.first { it.key == "FAJR" }
        }
        val diff = (targetSlot.timeMillis - nowMillis).coerceAtLeast(0L)
        return NextPrayerCountdown(
            slot = targetSlot,
            remainingMillis = diff,
            formattedRemaining = formatDurationHms(diff)
        )
    }

    fun computeMustahabTimings(prayerResult: PrayerTimesResult): MustahabTimings {
        val fmt = SimpleDateFormat("hh:mm a", Locale.US)
        val sahriEndMs = prayerResult.fajrMillis - 10L * 60_000L
        val ishraqMs = prayerResult.sunriseMillis + 20L * 60_000L
        val duhaMs = (prayerResult.sunriseMillis + prayerResult.dhuhrMillis) / 2L - 30L * 60_000L
        val zawalStartMs = prayerResult.dhuhrMillis - 12L * 60_000L
        val zawalEndMs = prayerResult.dhuhrMillis - 2L * 60_000L
        val iftarMs = prayerResult.maghribMillis
        val nextFajrMs = prayerResult.fajrMillis + 24L * 3_600_000L
        val nightDurationMs = (nextFajrMs - prayerResult.maghribMillis).coerceAtLeast(6L * 3_600_000L)
        val tahajjudStartMs = nextFajrMs - (nightDurationMs / 3L)
        return MustahabTimings(
            sahriEndsFormatted = fmt.format(Date(sahriEndMs)),
            ishraqFormatted = fmt.format(Date(ishraqMs)),
            duhaFormatted = fmt.format(Date(duhaMs.coerceAtLeast(ishraqMs + 15L * 60_000L))),
            zawalRangeFormatted = "${fmt.format(Date(zawalStartMs))} – ${fmt.format(Date(zawalEndMs))}",
            iftarFormatted = fmt.format(Date(iftarMs)),
            tahajjudStartFormatted = fmt.format(Date(tahajjudStartMs))
        )
    }

    private val DAILY_REFLECTIONS = listOf(
        DailyReflectionQuote(
            arabic = "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا",
            englishTranslation = "Indeed, prayer has been decreed upon the believers a decree of specified times.",
            urduTranslation = "بے شک نماز مومنوں پر مقررہ وقت پر فرض ہے۔",
            reference = "Surah An-Nisa 4:103"
        ),
        DailyReflectionQuote(
            arabic = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            englishTranslation = "The best among you are those who learn the Quran and teach it.",
            urduTranslation = "تم میں سب سے بہتر وہ ہے جو قرآن سیکھے اور سکھائے۔",
            reference = "Sahih al-Bukhari 5027"
        ),
        DailyReflectionQuote(
            arabic = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            englishTranslation = "Unquestionably, by the remembrance of Allah hearts are assured.",
            urduTranslation = "خبردار! اللہ کے ذکر ہی سے دلوں کو اطمینان نصیب ہوتا ہے۔",
            reference = "Surah Ar-Ra'd 13:28"
        ),
        DailyReflectionQuote(
            arabic = "رَبِّ زِدْنِي عِلْمًا",
            englishTranslation = "My Lord, increase me in knowledge.",
            urduTranslation = "اے میرے رب! میرے علم میں اضافہ فرما۔",
            reference = "Surah Taha 20:114"
        ),
        DailyReflectionQuote(
            arabic = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
            englishTranslation = "So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
            urduTranslation = "پس تم مجھے یاد کرو میں تمہیں یاد کروں گا اور میرا شکر ادا کرو۔",
            reference = "Surah Al-Baqarah 2:152"
        ),
        DailyReflectionQuote(
            arabic = "وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ",
            englishTranslation = "And seek help through patience and prayer.",
            urduTranslation = "اور صبر اور نماز کے ذریعے مدد طلب کرو۔",
            reference = "Surah Al-Baqarah 2:45"
        ),
        DailyReflectionQuote(
            arabic = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ طَرِيقًا إِلَى الْجَنَّةِ",
            englishTranslation = "Whoever treads a path in search of knowledge, Allah makes easy for him a path to Paradise.",
            urduTranslation = "جو شخص علم کی تلاش میں راستے پر چلے اللہ اس کے لیے جنت کا راستہ آسان فرما دیتا ہے۔",
            reference = "Sahih Muslim 2699"
        )
    )

    fun getDailyReflection(dateMillis: Long = System.currentTimeMillis()): DailyReflectionQuote {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
        return DAILY_REFLECTIONS[(dayOfYear - 1) % DAILY_REFLECTIONS.size]
    }

    fun formatDurationHms(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    }

    fun computeQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val rawDeg = Math.toDegrees(atan2(y, x))
        return ((rawDeg % 360.0) + 360.0) % 360.0
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val r = 6371.0
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return r * c
    }

    fun compassDirectionLabel(bearing: Double): String {
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val idx = (((bearing + 11.25) / 22.5).toInt()) % 16
        return dirs[idx]
    }

    fun formatHijriDate(year: Int, month: Int, day: Int): String {
        val jd = computeJulianDay(year, month, day).toLong()
        var l = jd - 1948440L + 10632L
        val n = floor((l - 1L) / 10631.0).toLong()
        l = l - 10631L * n + 354L
        val j = (floor((10985L - l) / 5316.0).toLong()) * (floor((50L * l) / 17719.0).toLong()) +
            (floor(l / 5670.0).toLong()) * (floor((43L * l) / 15238.0).toLong())
        l = l - (floor((30L - j) / 15.0).toLong()) * (floor((17719L * j) / 50.0).toLong()) -
            (floor(j / 16.0).toLong()) * (floor((15238L * j) / 43.0).toLong()) + 29L
        val hMonth = floor((24L * l) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (l - floor((709L * hMonth) / 24.0).toLong()).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        val monthNames = listOf(
            "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
            "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhul Qa'dah", "Dhul Hijjah"
        )
        return "$hDay ${monthNames[hMonth - 1]} $hYear AH"
    }

    // --- Jean Meeus Solar Equations ---

    private fun computeJulianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun computeMidDayHours(jd: Double, t: Double): Double {
        val (_, eqt) = sunPosition(jd + t)
        return fixHour(12.0 - eqt)
    }

    private fun computeSunAngleHours(jd: Double, t: Double, lat: Double, angle: Double, ccw: Boolean): Double {
        val (decl, eqt) = sunPosition(jd + t)
        val noon = fixHour(12.0 - eqt)
        val cosH = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
        val clamped = cosH.coerceIn(-0.9999, 0.9999)
        val v = darccos(clamped) / 15.0
        return noon + if (ccw) -v else v
    }

    private fun computePrayerTimeHours(jd: Double, t: Double, lat: Double, angle: Double, ccw: Boolean): Double =
        computeSunAngleHours(jd, t, lat, angle, ccw)

    private fun computeAsrHours(jd: Double, t: Double, lat: Double, factor: Double): Double {
        val (decl, eqt) = sunPosition(jd + t)
        val noon = fixHour(12.0 - eqt)
        val targetAngle = -Math.toDegrees(atan2(1.0, factor + dtan(abs(lat - decl))))
        val cosH = (-dsin(targetAngle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
        val clamped = cosH.coerceIn(-0.9999, 0.9999)
        return noon + darccos(clamped) / 15.0
    }

    private fun normalizeHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0.0) r += 24.0
        return r
    }

    private fun fixAngle(a: Double): Double {
        val r = a - 360.0 * floor(a / 360.0)
        return if (r < 0) r + 360.0 else r
    }

    private fun fixHour(a: Double): Double {
        val r = a - 24.0 * floor(a / 24.0)
        return if (r < 0) r + 24.0 else r
    }

    private fun dsin(d: Double): Double = sin(Math.toRadians(d))
    private fun dcos(d: Double): Double = cos(Math.toRadians(d))
    private fun dtan(d: Double): Double = tan(Math.toRadians(d))
    private fun darcsin(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun darccos(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun darctan2(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
}
