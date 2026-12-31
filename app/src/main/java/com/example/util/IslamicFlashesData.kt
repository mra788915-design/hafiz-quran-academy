package com.example.util

import androidx.annotation.DrawableRes
import com.example.R

enum class FlashThemeStyle(
    @DrawableRes val bgDrawableRes: Int,
    val isLightBackground: Boolean,
    val overlayColorHex: Long
) {
    DARK_QURAN(R.drawable.img_flash_dark_quran_1798257623581, isLightBackground = false, overlayColorHex = 0x80091620),
    CREAM_QURAN(R.drawable.img_flash_cream_quran_1798257623664, isLightBackground = true, overlayColorHex = 0x66FBF6EC),
    EMERALD_LANTERN(R.drawable.img_flash_emerald_lantern_1798257624651, isLightBackground = false, overlayColorHex = 0x66062E30)
}

enum class FlashCategory(val labelEn: String, val labelUr: String) {
    ALL("All", "سب"),
    QURAN("Quran", "قرآن"),
    HADITH("Hadith", "حدیث"),
    SABR("Sabr & Hope", "صبر و توکل"),
    AKHLAQ("Akhlaq", "اخلاق"),
    DUA("Duas", "دعائیں")
}

data class IslamicFlashCard(
    val id: String,
    val category: FlashCategory,
    val arabicText: String,
    val urduText: String,
    val englishText: String,
    val reference: String,
    val theme: FlashThemeStyle,
    val dayOfWeekTag: Int? = null, // java.util.Calendar.SUNDAY..SATURDAY
    val dayLabelEn: String? = null,
    val dayLabelUr: String? = null
)

object IslamicFlashesRepository {
    val ALL_FLASHES: List<IslamicFlashCard> = listOf(
        IslamicFlashCard(
            id = "fl_01",
            category = FlashCategory.QURAN,
            arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            urduText = "پس بے شک ہر مشکل کے ساتھ آسانی ہے، یقیناً ہر مشکل کے ساتھ آسانی ہے۔",
            englishText = "For indeed, with hardship comes ease. Indeed, with hardship comes ease.",
            reference = "[القرآن 94:5-6]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_02",
            category = FlashCategory.QURAN,
            arabicText = "وَلَا تُطِيعُوا أَمْرَ الْمُسْرِفِينَ",
            urduText = "اور ان حد سے گزرے ہوئے لوگوں کا کہنا مت مانو۔",
            englishText = "And do not obey the order of the transgressors.",
            reference = "[القرآن 26:151]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_03",
            category = FlashCategory.QURAN,
            arabicText = "وَاللَّهُ يَقُولُ الْحَقَّ وَهُوَ يَهْدِي السَّبِيلَ",
            urduText = "اور اللہ وہی بات کہتا ہے جو حق ہو اور وہی صحیح راستہ بتلاتا ہے۔",
            englishText = "And Allah says the truth, and He guides to the right way.",
            reference = "[القرآن 33:4]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_04",
            category = FlashCategory.QURAN,
            arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            urduText = "خبردار! اللہ کی یاد ہی سے دلوں کو اطمینان نصیب ہوتا ہے۔",
            englishText = "Verily, in the remembrance of Allah do hearts find rest.",
            reference = "[القرآن 13:28]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_05",
            category = FlashCategory.QURAN,
            arabicText = "وَلَقَدْ ضَرَبْنَا لِلنَّاسِ فِي هَٰذَا الْقُرْآنِ مِن كُلِّ مَثَلٍ لَّعَلَّهُمْ يَتَذَكَّرُونَ",
            urduText = "حقیقت یہ ہے کہ ہم نے اس قرآن میں لوگوں کی خاطر ہر قسم کی مثالیں بیان کی ہیں، تاکہ لوگ سبق حاصل کریں۔",
            englishText = "We have certainly presented for the people in this Quran from every kind of example that they might remember.",
            reference = "[القرآن 39:27]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_06",
            category = FlashCategory.SABR,
            arabicText = "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
            urduText = "بے شک اللہ صبر کرنے والوں کے ساتھ ہے۔",
            englishText = "Indeed, Allah is with the patient.",
            reference = "[القرآن 2:153]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_07",
            category = FlashCategory.SABR,
            arabicText = "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
            urduText = "اور جو کوئی اللہ پر بھروسہ کرے گا تو اللہ اس کے لیے کافی ہو جائے گا۔",
            englishText = "And whoever relies upon Allah — then He is sufficient for him.",
            reference = "[القرآن 65:3]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_08",
            category = FlashCategory.QURAN,
            arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
            urduText = "پس تم مجھے یاد کرو میں تمہیں یاد رکھوں گا اور میرا شکر ادا کرو، ناشکری نہ کرو۔",
            englishText = "So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
            reference = "[القرآن 2:152]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_09",
            category = FlashCategory.HADITH,
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            urduText = "تم میں سب سے بہترین وہ شخص ہے جو قرآن سیکھے اور اسے دوسروں کو سکھائے۔",
            englishText = "The best among you are those who learn the Quran and teach it.",
            reference = "[صحیح البخاری 5027]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_10",
            category = FlashCategory.HADITH,
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
            urduText = "اعمال کا دارومدار نیتوں پر ہے۔",
            englishText = "Actions are judged only by intentions.",
            reference = "[صحیح البخاری 1]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_11",
            category = FlashCategory.AKHLAQ,
            arabicText = "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ",
            urduText = "اپنے بھائی کے سامنے تمہارا مسکرانا تمہارے لیے صدقہ ہے۔",
            englishText = "Your smiling in the face of your brother is charity for you.",
            reference = "[جامع الترمذی 1956]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_12",
            category = FlashCategory.AKHLAQ,
            arabicText = "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ",
            urduText = "جو اللہ اور آخرت کے دن پر ایمان رکھتا ہے، اسے چاہیے کہ اچھی بات کہے ورنہ خاموش رہے۔",
            englishText = "Whoever believes in Allah and the Last Day should speak good or remain silent.",
            reference = "[صحیح البخاری 6018]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_13",
            category = FlashCategory.DUA,
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            urduText = "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی عطا فرما اور آخرت میں بھی بھلائی، اور ہمیں آگ کے عذاب سے بچا۔",
            englishText = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the torment of the Fire.",
            reference = "[القرآن 2:201]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_14",
            category = FlashCategory.DUA,
            arabicText = "رَبِّ زِدْنِي عِلْمًا",
            urduText = "اے میرے رب! میرے علم میں اضافہ فرما۔",
            englishText = "My Lord, increase me in knowledge.",
            reference = "[القرآن 20:114]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_15",
            category = FlashCategory.SABR,
            arabicText = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
            urduText = "اللہ کسی جان پر اس کی طاقت سے زیادہ بوجھ نہیں ڈالتا۔",
            englishText = "Allah does not burden a soul beyond that it can bear.",
            reference = "[القرآن 2:286]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        IslamicFlashCard(
            id = "fl_16",
            category = FlashCategory.QURAN,
            arabicText = "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
            urduText = "اگر تم شکر ادا کرو گے تو میں تمہیں ضرور اور زیادہ عطا کروں گا۔",
            englishText = "If you are grateful, I will surely increase you in favor.",
            reference = "[القرآن 14:7]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_17",
            category = FlashCategory.HADITH,
            arabicText = "الطُّهُورُ شَطْرُ الإِيمَانِ",
            urduText = "پاکیزگی نصف ایمان ہے۔",
            englishText = "Cleanliness is half of faith.",
            reference = "[صحیح مسلم 223]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_18",
            category = FlashCategory.AKHLAQ,
            arabicText = "وَقُولُوا لِلنَّاسِ حُسْنًا",
            urduText = "اور لوگوں سے اچھی اور میٹھی بات کہو۔",
            englishText = "And speak to people with kindness and goodness.",
            reference = "[القرآن 2:83]",
            theme = FlashThemeStyle.CREAM_QURAN
        ),
        IslamicFlashCard(
            id = "fl_19",
            category = FlashCategory.DUA,
            arabicText = "رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي",
            urduText = "اے میرے رب! میرا سینہ کھول دے اور میرا کام آسان فرما دے۔",
            englishText = "My Lord, expand for me my breast, and ease for me my task.",
            reference = "[القرآن 20:25-26]",
            theme = FlashThemeStyle.EMERALD_LANTERN
        ),
        IslamicFlashCard(
            id = "fl_20",
            category = FlashCategory.QURAN,
            arabicText = "وَرَحْمَتِي وَسِعَتْ كُلَّ شَيْءٍ",
            urduText = "اور میری رحمت ہر چیز پر چھائی ہوئی ہے۔",
            englishText = "And My mercy encompasses all things.",
            reference = "[القرآن 7:156]",
            theme = FlashThemeStyle.DARK_QURAN
        ),
        // Day-specific rotating flashes (Sun..Sat)
        IslamicFlashCard(
            id = "fl_day_fri",
            category = FlashCategory.HADITH,
            arabicText = "إِنَّ مِنْ أَفْضَلِ أَيَّامِكُمْ يَوْمَ الْجُمُعَةِ فَأَكْثِرُوا عَلَيَّ مِنَ الصَّلَاةِ فِيهِ",
            urduText = "بے شک تمہارے بہترین دنوں میں سے جمعہ کا دن ہے، پس اس دن مجھ پر کثرت سے درود بھیجو۔",
            englishText = "Indeed, Friday is among the best of your days, so send abundant blessings (Durood) upon me on it.",
            reference = "[سنن ابی داؤد 1047 • جمعۃ المبارک]",
            theme = FlashThemeStyle.EMERALD_LANTERN,
            dayOfWeekTag = java.util.Calendar.FRIDAY,
            dayLabelEn = "Jumu'ah Mubarak",
            dayLabelUr = "جمعۃ المبارک"
        ),
        IslamicFlashCard(
            id = "fl_day_mon",
            category = FlashCategory.HADITH,
            arabicText = "ذَاكَ يَوْمٌ وُلِدْتُ فِيهِ وَيَوْمٌ بُعِثْتُ أَوْ أُنْزِلَ عَلَيَّ فِيهِ",
            urduText = "پیر کے دن کی برکت: اسی دن میری ولادت ہوئی اور اسی دن مجھ پر وحی نازل ہوئی۔",
            englishText = "Monday's blessing: It is the day I was born and the day revelation began descending upon me.",
            reference = "[صحیح مسلم 1162 • پیر]",
            theme = FlashThemeStyle.CREAM_QURAN,
            dayOfWeekTag = java.util.Calendar.MONDAY,
            dayLabelEn = "Monday Sunnah",
            dayLabelUr = "پیر کی سنت"
        ),
        IslamicFlashCard(
            id = "fl_day_thu",
            category = FlashCategory.HADITH,
            arabicText = "تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ",
            urduText = "پیر اور جمعرات کو بندوں کے اعمال اللہ تعالیٰ کے حضور پیش کیے جاتے ہیں۔",
            englishText = "Deeds are presented before Allah on Mondays and Thursdays.",
            reference = "[جامع الترمذی 747 • جمعرات]",
            theme = FlashThemeStyle.DARK_QURAN,
            dayOfWeekTag = java.util.Calendar.THURSDAY,
            dayLabelEn = "Thursday Reflection",
            dayLabelUr = "جمعرات کا پیغام"
        ),
        IslamicFlashCard(
            id = "fl_day_sun",
            category = FlashCategory.QURAN,
            arabicText = "وَقُل رَّبِّ زِدْنِي عِلْمًا",
            urduText = "نئے ہفتے کا آغاز علم اور ہدایت کی دعا کے ساتھ کریں: اے رب میرے علم میں اضافہ فرما۔",
            englishText = "Begin the new week seeking knowledge: My Lord, increase me in knowledge.",
            reference = "[القرآن 20:114 • اتوار]",
            theme = FlashThemeStyle.CREAM_QURAN,
            dayOfWeekTag = java.util.Calendar.SUNDAY,
            dayLabelEn = "Sunday Start",
            dayLabelUr = "اتوار کا پیغام"
        ),
        IslamicFlashCard(
            id = "fl_day_tue",
            category = FlashCategory.AKHLAQ,
            arabicText = "وَأَحْسِنُوا ۛ إِنَّ اللَّهَ يُحِبُّ الْمُحْسِنِينَ",
            urduText = "اور احسان اور بھلائی کرو، بے شک اللہ احسان کرنے والوں کو پسند فرماتا ہے۔",
            englishText = "And do good; indeed, Allah loves the doers of good.",
            reference = "[القرآن 2:195 • منگل]",
            theme = FlashThemeStyle.EMERALD_LANTERN,
            dayOfWeekTag = java.util.Calendar.TUESDAY,
            dayLabelEn = "Tuesday Kindness",
            dayLabelUr = "منگل کی نصیحت"
        ),
        IslamicFlashCard(
            id = "fl_day_wed",
            category = FlashCategory.SABR,
            arabicText = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
            urduText = "بدھ کی یاددہانی: ہمیں اللہ کافی ہے اور وہ بہترین کارساز ہے۔",
            englishText = "Midweek reminder: Sufficient for us is Allah, and He is the best Disposer of affairs.",
            reference = "[القرآن 3:173 • بدھ]",
            theme = FlashThemeStyle.DARK_QURAN,
            dayOfWeekTag = java.util.Calendar.WEDNESDAY,
            dayLabelEn = "Wednesday Tawakkul",
            dayLabelUr = "بدھ کا توکل"
        ),
        IslamicFlashCard(
            id = "fl_day_sat",
            category = FlashCategory.DUA,
            arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
            urduText = "اے اللہ! میں تجھ سے نفع بخش علم، پاکیزہ رزق اور مقبول عمل کا سوال کرتا ہوں۔",
            englishText = "O Allah, I ask You for beneficial knowledge, pure provision, and accepted deeds.",
            reference = "[سنن ابن ماجہ 925 • ہفتہ]",
            theme = FlashThemeStyle.EMERALD_LANTERN,
            dayOfWeekTag = java.util.Calendar.SATURDAY,
            dayLabelEn = "Saturday Dua",
            dayLabelUr = "ہفتے کی دعا"
        )
    )

    /**
     * Returns today's featured flash card, prioritizing day-of-week specials (e.g. Jumu'ah on Friday)
     * and rotating deterministically every single calendar day.
     */
    fun getTodayFeaturedFlash(nowMillis: Long = System.currentTimeMillis()): IslamicFlashCard {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK)
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val daySpecial = ALL_FLASHES.firstOrNull { it.dayOfWeekTag == dayOfWeek }
        if (daySpecial != null) return daySpecial
        val pool = ALL_FLASHES.filter { it.dayOfWeekTag == null }
        return pool[dayOfYear % pool.size]
    }

    /**
     * Orders all flashes so today's day-related flash appears FIRST, followed by a daily-rotated order.
     */
    fun getDailyOrderedFlashes(nowMillis: Long = System.currentTimeMillis()): List<IslamicFlashCard> {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val featured = getTodayFeaturedFlash(nowMillis)
        val rest = ALL_FLASHES.filterNot { it.id == featured.id }
        val offset = if (rest.isEmpty()) 0 else dayOfYear % rest.size
        val rotated = rest.drop(offset) + rest.take(offset)
        return listOf(featured) + rotated
    }
}
