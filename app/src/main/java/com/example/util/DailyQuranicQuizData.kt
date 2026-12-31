package com.example.util

import kotlin.random.Random

enum class QuizCategory(
    val labelEn: String,
    val labelUr: String,
    val shortBadge: String
) {
    DAILY_MIX("Daily Mix", "روزانہ مکس", "DAILY"),
    TAJWEED("Tajweed Rules", "قواعدِ تجوید", "TAJWEED"),
    HIFAZ("Hifaz & Ayahs", "حفظِ قرآن", "HIFAZ"),
    SURAH_MEANINGS("Surah Meanings", "سورتوں کے معانی", "SURAH")
}

data class DailyQuizQuestion(
    val id: String,
    val category: QuizCategory,
    val promptEn: String,
    val promptUr: String,
    val arabicSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val ruleOrRefTitle: String,
    val explanationUr: String,
    val explanationEn: String,
    val difficultyLabel: String
)

object DailyQuranicQuizRepository {

    val allQuestions: List<DailyQuizQuestion> = listOf(
        // ==================== TAJWEED RULES (12 questions) ====================
        DailyQuizQuestion(
            id = "tj_01",
            category = QuizCategory.TAJWEED,
            promptEn = "Which Tajweed rule applies to the Noon Sakinah (نْ) followed by ب?",
            promptUr = "نونِ ساکنہ کے بعد حرف (ب) آئے تو تجوید کا کون سا قاعدہ لاگو ہوتا ہے؟",
            arabicSnippet = "مِنۢ بَعْدِ",
            options = listOf("Izhar (اظہار)", "Iqlab (اقلاب)", "Ikhfa (اخفاء)", "Idgham (ادغام)"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Iqlab • قاعدہ: اقلاب",
            explanationUr = "جب نونِ ساکنہ یا تنوین کے بعد حرف (ب) آئے تو نون کو میم سے بدل کر غنّہ کے ساتھ پڑھا جاتا ہے۔",
            explanationEn = "When Noon Sakinah or Tanween is followed by Ba (ب), it changes into a light Meem sound held with Ghunnah for 2 counts.",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "tj_02",
            category = QuizCategory.TAJWEED,
            promptEn = "Which Tajweed rule is applied in this phrase where نْ meets ي?",
            promptUr = "اس قرآنی لفظ میں نونِ ساکنہ کے بعد (ی) آنے سے کون سا قاعدہ ہوگا؟",
            arabicSnippet = "مَن يَقُولُ",
            options = listOf("Idgham with Ghunnah", "Idgham without Ghunnah", "Izhar Halqi", "Qalqalah Sughra"),
            correctIndex = 0,
            ruleOrRefTitle = "Rule: Idgham bi-Ghunnah • ادغام مع الغنہ",
            explanationUr = "یرملون میں سے (ی، ن، م، و) یعنی (ینمو) آنے پر غنّہ کے ساتھ ادغام ہوتا ہے۔",
            explanationEn = "When Noon Sakinah meets any letter of يَنْمُو (ي ن م و), merge the sound smoothly with nasal Ghunnah.",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "tj_03",
            category = QuizCategory.TAJWEED,
            promptEn = "How many letters belong to Qalqalah (echoing sound)?",
            promptUr = "حروفِ قلقلہ کی کل تعداد کتنی ہے اور وہ کون سے حروف ہیں؟",
            arabicSnippet = "قُلْ هُوَ اللَّهُ أَحَدٌ",
            options = listOf("4 letters (ی ن م و)", "5 letters (ق ط ب ج د)", "6 letters (ء ہ ع ح غ خ)", "3 letters (ا و ی)"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Qalqalah • حروفِ قلقلہ (قطب جد)",
            explanationUr = "قلقلہ کے ۵ حروف ہیں جن کا مجموعہ (قُطْبُ جَدّ) ہے۔ ان پر سکون ہو تو آواز میں گونج پیدا ہوتی ہے۔",
            explanationEn = "The 5 Qalqalah letters are grouped as قُطْبُ جَدّ (ق ط ب ج د). When carrying Sukoon or stopping on them, give a clear bounce.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "tj_04",
            category = QuizCategory.TAJWEED,
            promptEn = "Which rule applies when نْ is followed by ح (a throat letter)?",
            promptUr = "نونِ ساکنہ کے بعد حلق کا حرف (ح) آئے تو کون سا قاعدہ پڑھا جائے گا؟",
            arabicSnippet = "مِنْ حَكِيمٍ",
            options = listOf("Ikhfa (اخفاء)", "Iqlab (اقلاب)", "Izhar Halqi (اظہارِ حلقی)", "Madd Lazim (مد لازم)"),
            correctIndex = 2,
            ruleOrRefTitle = "Rule: Izhar Halqi • اظہارِ حلقی",
            explanationUr = "حروفِ حلقی چھ ہیں: (ء، ہ، ع، ح، غ، خ)۔ ان سے پہلے نونِ ساکنہ یا تنوین کو واضح اور بغیر غنّہ کے پڑھا جاتا ہے۔",
            explanationEn = "When Noon Sakinah or Tanween precedes any of the 6 throat letters (ء ه ع ح غ خ), pronounce the 'n' clearly without Ghunnah.",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "tj_05",
            category = QuizCategory.TAJWEED,
            promptEn = "What type of Idgham occurs when Tanween is followed by ل or ر?",
            promptUr = "تنوین یا نونِ ساکنہ کے بعد (ل) یا (ر) آئے تو کون سا ادغام ہوتا ہے؟",
            arabicSnippet = "مِن رَّبِّهِمْ",
            options = listOf("Idgham without Ghunnah", "Iqlab", "Ikhfa Shafawi", "Izhar Mutlaq"),
            correctIndex = 0,
            ruleOrRefTitle = "Rule: Idgham bila-Ghunnah • ادغام بلا غنہ",
            explanationUr = "(ل) اور (ر) آنے پر نونِ ساکنہ یا تنوین کو بغیر غنّہ کے مکمل ملا کر پڑھا جاتا ہے۔",
            explanationEn = "When Noon Sakinah or Tanween is followed by Lam (ل) or Ra (ر), merge completely without any nasal Ghunnah.",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "tj_06",
            category = QuizCategory.TAJWEED,
            promptEn = "In this famous word, which Tajweed rule applies to the نّ (Noon Mushaddad)?",
            promptUr = "مشدّد نون (نّ) پر تجوید کا کون سا ضروری قاعدہ لاگو ہوتا ہے؟",
            arabicSnippet = "إِنَّا أَعْطَيْنَاكَ",
            options = listOf("Ghunnah (2 counts)", "Qalqalah Kubra", "Tarqeeq", "Izhar Shafawi"),
            correctIndex = 0,
            ruleOrRefTitle = "Rule: Noon Mushaddad Ghunnah • غنّہ مشدّد",
            explanationUr = "جب نون یا میم پر تشدید ہو تو ناک سے دو حرکات کے برابر واضح غنّہ کرنا واجب ہے۔",
            explanationEn = "Whenever Noon (نّ) or Meem (مّ) carries a Shaddah, hold a clear nasal Ghunnah for 2 counts.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "tj_07",
            category = QuizCategory.TAJWEED,
            promptEn = "Which Tajweed rule applies when نْ is followed by ص?",
            promptUr = "نونِ ساکنہ کے بعد حرف (ص) آئے تو کون سا قاعدہ ہوگا؟",
            arabicSnippet = "مِن صَلْصَالٍ",
            options = listOf("Ikhfa Haqiqi (اخفائے حقیقی)", "Iqlab (اقلاب)", "Izhar Halqi (اظہار)", "Idgham (ادغام)"),
            correctIndex = 0,
            ruleOrRefTitle = "Rule: Ikhfa Haqiqi • اخفائے حقیقی",
            explanationUr = "ص حروفِ اخفاء میں سے ہے، اس لیے نون کی آواز کو چھپا کر اور غنّہ کے ساتھ ادا کیا جاتا ہے۔",
            explanationEn = "Since ص is one of the 15 Ikhfa letters, conceal the Noon sound partially with a heavy Ghunnah for 2 counts.",
            difficultyLabel = "Medium"
        ),
        DailyQuizQuestion(
            id = "tj_08",
            category = QuizCategory.TAJWEED,
            promptEn = "What is the stretching rule when a Madd letter and Hamza occur inside the SAME word?",
            promptUr = "جب حرفِ مدّہ کے بعد ہمزہ اُسی کلمہ میں ہو تو کون سی مد ہوتی ہے؟",
            arabicSnippet = "جَاءَ نَصْرُ اللَّهِ",
            options = listOf("Madd Asli (2 counts)", "Madd Muttasil (4–5 counts)", "Madd Munfasil", "Madd Lin"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Madd Wajib Muttasil • مدّ متصل",
            explanationUr = "حرفِ مدّہ اور ہمزہ ایک ہی کلمے میں اکٹھے ہوں تو اسے مدّ متصل کہتے ہیں اور اسے ۴ سے ۵ حرکات تک کھینچتے ہیں۔",
            explanationEn = "When the Madd letter and Hamza appear in the same word, it is Madd Wajib Muttasil and is elongated 4 to 5 counts.",
            difficultyLabel = "Medium"
        ),
        DailyQuizQuestion(
            id = "tj_09",
            category = QuizCategory.TAJWEED,
            promptEn = "When Meem Sakinah (مْ) is followed by ب, what rule is applied?",
            promptUr = "میمِ ساکنہ کے بعد حرف (ب) آئے تو کون سا قاعدہ ہوتا ہے؟",
            arabicSnippet = "تَرْمِيهِم بِحِجَارَةٍ",
            options = listOf("Idgham Shafawi", "Izhar Shafawi", "Ikhfa Shafawi", "Iqlab"),
            correctIndex = 2,
            ruleOrRefTitle = "Rule: Ikhfa Shafawi • اخفائے شفوی",
            explanationUr = "میمِ ساکنہ کے بعد (ب) آئے تو ہونٹوں سے میم کو ہلکا چھپا کر غنّہ کے ساتھ پڑھا جاتا ہے۔",
            explanationEn = "Meem Sakinah followed by Ba (ب) is called Ikhfa Shafawi — softly hide the Meem with Ghunnah at the lips.",
            difficultyLabel = "Medium"
        ),
        DailyQuizQuestion(
            id = "tj_10",
            category = QuizCategory.TAJWEED,
            promptEn = "How is the Laam in the word اللَّه pronounced when preceded by a Kasrah (ـِ)?",
            promptUr = "لفظِ جلالہ (اللَّه) سے پہلے زیر ہو تو لام کی ادائیگی کیسی ہوگی؟",
            arabicSnippet = "بِسْمِ اللَّهِ الرَّحْمَٰنِ",
            options = listOf("Heavy / Full-mouth (Tafkheem)", "Light / Thin (Tarqeeq)", "With Qalqalah", "With 4-count Madd"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Laam of Allah • لامِ جلالہ باریک",
            explanationUr = "لفظِ (اللَّه) سے پہلے زیر ہو تو لام کو باریک (ترقیق) پڑھا جاتا ہے، اور زبر یا پیش ہو تو پُر (تفخیم) پڑھا جاتا ہے۔",
            explanationEn = "When preceded by a Kasrah (بِسْمِ), the Laam in اللَّه is pronounced light (Tarqeeq); after Fathah/Dammah it is heavy.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "tj_11",
            category = QuizCategory.TAJWEED,
            promptEn = "Stopping on the final letter دْ in this ayah creates which level of Qalqalah?",
            promptUr = "آیت کے آخر میں حرف (د) پر وقف کرنے سے کون سا قلقلہ ہوگا؟",
            arabicSnippet = "وَلَمْ يُولَدْ",
            options = listOf("Qalqalah Sughra (minor)", "Qalqalah Kubra (major)", "Ghunnah", "Idgham"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Qalqalah Kubra • قلقلہ کبریٰ",
            explanationUr = "کلمہ کے آخر میں وقف کی حالت میں حروفِ قلقلہ آئیں تو اسے قلقلہ کبریٰ کہتے ہیں اور گونج زیادہ واضح ہوتی ہے۔",
            explanationEn = "When a Qalqalah letter appears at the end of a word where you stop, it produces a stronger bounce called Qalqalah Kubra.",
            difficultyLabel = "Medium"
        ),
        DailyQuizQuestion(
            id = "tj_12",
            category = QuizCategory.TAJWEED,
            promptEn = "What is the standard length of Madd Tabi'i (Natural Madd)?",
            promptUr = "مدّ طبعی (اصلی) کو کتنی حرکات کے برابر کھینچا جاتا ہے؟",
            arabicSnippet = "قَالَ رَبِّي",
            options = listOf("1 count", "2 counts", "4 counts", "6 counts"),
            correctIndex = 1,
            ruleOrRefTitle = "Rule: Madd Tabi'i • مدّ طبعی (۲ حرکات)",
            explanationUr = "مدّ طبعی کو ہمیشہ صرف دو حرکات (ایک الف) کے برابر لمبا کیا جاتا ہے، اس سے کم یا زیادہ نہیں۔",
            explanationEn = "Natural Madd (Tabi'i) is elongated consistently for exactly 2 counts (one Alif duration).",
            difficultyLabel = "Easy"
        ),

        // ==================== HIFAZ & MEMORIZATION (10 questions) ====================
        DailyQuizQuestion(
            id = "hf_01",
            category = QuizCategory.HIFAZ,
            promptEn = "Complete the next ayah immediately following this verse of Surah Al-Fatihah:",
            promptUr = "سورۃ الفاتحہ کی اس آیت کے بعد اگلی صحیح آیت کون سی ہے؟",
            arabicSnippet = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            options = listOf("مَالِكِ يَوْمِ الدِّينِ", "الرَّحْمَٰنِ الرَّحِيمِ", "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Fatihah • آیت ۲ و ۳",
            explanationUr = "آیت نمبر ۲ کے فوراً بعد آیت نمبر ۳ ہے: الرَّحْمَٰنِ الرَّحِيمِ۔",
            explanationEn = "Verse 3 directly follows Verse 2 in Surah Al-Fatihah: الرَّحْمَٰنِ الرَّحِيمِ.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_02",
            category = QuizCategory.HIFAZ,
            promptEn = "Which ayah comes immediately after this verse of Surah Al-Ikhlas?",
            promptUr = "سورۃ الاخلاص کی اس آیت کے فوراً بعد کون سی آیت آتی ہے؟",
            arabicSnippet = "اللَّهُ الصَّمَدُ",
            options = listOf("قُلْ هُوَ اللَّهُ أَحَدٌ", "لَمْ يَلِدْ وَلَمْ يُولَدْ", "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "فَسَبِّحْ بِحَمْدِ رَبِّكَ"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Ikhlas • آیت ۲ و ۳",
            explanationUr = "سورۃ الاخلاص کی ترتیب: قُلْ هُوَ اللَّهُ أَحَدٌ ← اللَّهُ الصَّمَدُ ← لَمْ يَلِدْ وَلَمْ يُولَدْ۔",
            explanationEn = "Verse 3 of Surah Al-Ikhlas is لَمْ يَلِدْ وَلَمْ يُولَدْ (He neither begets nor is born).",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_03",
            category = QuizCategory.HIFAZ,
            promptEn = "Which Surah opens with these magnificent words of Ayah 1?",
            promptUr = "یہ آیتِ مبارکہ قرآن مجید کی کس سورت کی پہلی آیت ہے؟",
            arabicSnippet = "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ",
            options = listOf("Surah Ad-Duha", "Surah Al-Qadr", "Surah Al-Alaq", "Surah Al-Falaq"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Qadr (97:1) • سورۃ القدر",
            explanationUr = "یہ سورۃ القدر کی پہلی آیت ہے جو ۳۰ویں پارے میں نازل شدہ عظیم سورت ہے۔",
            explanationEn = "This is the opening verse of Surah Al-Qadr (Chapter 97), located in Juz 30.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_04",
            category = QuizCategory.HIFAZ,
            promptEn = "Complete the ending of this famous verse from Surah Al-Inshirah:",
            promptUr = "سورۃ الم نشرح کی اس مشہور آیت کا درست تکملہ منتخب کریں:",
            arabicSnippet = "فَإِنَّ مَعَ الْعُسْرِ ...",
            options = listOf("أَجْرًا", "يُسْرًا", "نَصْرًا", "صَبْرًا"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Ash-Sharh (94:5) • مع العسر یسرا",
            explanationUr = "بے شک ہر مشکل کے ساتھ آسانی ہے: فَإِنَّ مَعَ الْعُسْرِ يُسْرًا۔",
            explanationEn = "The verse concludes with يُسْرًا — 'Verily, with every hardship comes ease.'",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_05",
            category = QuizCategory.HIFAZ,
            promptEn = "Which Surah is known as the 'Heart of the Quran'?",
            promptUr = "قرآن مجید کی کون سی سورت کو 'قرآن کا دل' کہا جاتا ہے؟",
            arabicSnippet = "يسٓ وَالْقُرْآنِ الْحَكِيمِ",
            options = listOf("Surah Al-Mulk", "Surah Ya-Sin", "Surah Ar-Rahman", "Surah Al-Kahf"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Ya-Sin (36) • قلبُ القرآن",
            explanationUr = "احادیثِ مبارکہ میں سورۃ یٰس کو قرآن کا دل فرمایا گیا ہے۔ یہ ۳۶ویں سورت ہے۔",
            explanationEn = "Surah Ya-Sin (Chapter 36) is celebrated in tradition as the Heart of the Quran.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_06",
            category = QuizCategory.HIFAZ,
            promptEn = "Complete the following verse from Ayat al-Kursi (2:255):",
            promptUr = "آیت الکرسی کی اس عبارت کو مکمل کریں:",
            arabicSnippet = "لَا تَأْخُذُهُ سِنَةٌ وَلَا ...",
            options = listOf("خَوْفٌ", "نَوْمٌ", "حُزْنٌ", "ضَعْفٌ"),
            correctIndex = 1,
            ruleOrRefTitle = "Ayat al-Kursi (2:255) • آیت الکرسی",
            explanationUr = "نہ اُسے اونگھ آتی ہے اور نہ نیند: لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ۔",
            explanationEn = "It continues with نَوْمٌ — 'Neither drowsiness overtakes Him nor sleep.'",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "hf_07",
            category = QuizCategory.HIFAZ,
            promptEn = "How many total Ayahs are in Surah Al-Kawthar (the shortest Surah)?",
            promptUr = "قرآن کی سب سے چھوٹی سورت 'سورۃ الکوثر' کی کل کتنی آیات ہیں؟",
            arabicSnippet = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ",
            options = listOf("3 Ayahs", "4 Ayahs", "5 Ayahs", "6 Ayahs"),
            correctIndex = 0,
            ruleOrRefTitle = "Surah Al-Kawthar (108) • ۳ آیات",
            explanationUr = "سورۃ الکوثر صرف ۳ آیات پر مشتمل قرآن کریم کی سب سے مختصر سورت ہے۔",
            explanationEn = "Surah Al-Kawthar (Chapter 108) consists of 3 short, powerful ayahs.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "hf_08",
            category = QuizCategory.HIFAZ,
            promptEn = "Which ayah immediately follows this verse in Surah Al-Asr?",
            promptUr = "سورۃ العصر میں اس آیت کے بعد اگلی آیت کون سی ہے؟",
            arabicSnippet = "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ",
            options = listOf("وَالْعَصْرِ", "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ", "تَبَّتْ يَدَا أَبِي لَهَبٍ", "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Asr (103:2–3) • سورۃ العصر",
            explanationUr = "آیت ۲ کے فوراً بعد استثنیٰ کی آیت آتی ہے: إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ۔",
            explanationEn = "Verse 3 directly follows: 'Except for those who have believed and done righteous deeds...'",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "hf_09",
            category = QuizCategory.HIFAZ,
            promptEn = "Which Surah contains the famous command repeated 31 times?",
            promptUr = "یہ آیتِ کریمہ کس سورت میں ۳۱ مرتبہ دہرائی گئی ہے؟",
            arabicSnippet = "فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ",
            options = listOf("Surah Al-Waqiah", "Surah Ar-Rahman", "Surah Al-Mulk", "Surah Al-Insan"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Ar-Rahman (55) • سورۃ الرحمٰن",
            explanationUr = "سورۃ الرحمٰن میں اللہ کی نعمتوں کا ذکر کرتے ہوئے یہ آیت ۳۱ بار آئی ہے۔",
            explanationEn = "Surah Ar-Rahman (Chapter 55) repeats this moving refrain 31 times.",
            difficultyLabel = "Core"
        ),
        DailyQuizQuestion(
            id = "hf_10",
            category = QuizCategory.HIFAZ,
            promptEn = "Which Surah does NOT start with Bismillah at the beginning?",
            promptUr = "قرآن مجید کی کون سی سورت کے آغاز میں بسم اللہ نہیں ہے؟",
            arabicSnippet = "بَرَاءَةٌ مِّنَ اللَّهِ وَرَسُولِهِ",
            options = listOf("Surah Al-Anfal", "Surah At-Tawbah", "Surah Yunus", "Surah Hud"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah At-Tawbah (9) • سورۃ التوبہ",
            explanationUr = "قرآن کی ۱۱۴ سورتوں میں سے صرف سورۃ التوبہ (۹) بغیر بسم اللہ کے شروع ہوتی ہے۔",
            explanationEn = "Surah At-Tawbah (Chapter 9) is the only Surah in the Quran that begins without Bismillah.",
            difficultyLabel = "Medium"
        ),

        // ==================== SURAH MEANINGS (8 questions) ====================
        DailyQuizQuestion(
            id = "sm_01",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What is the meaning of the name of Surah Al-Falaq?",
            promptUr = "سورۃ الفلق کے نام کا صحیح مطلب کیا ہے؟",
            arabicSnippet = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ",
            options = listOf("The Night", "The Daybreak / Dawn", "The Mankind", "The Abundance"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Falaq (113) • صبح کا نور",
            explanationUr = "الفلق کا معنیٰ 'صبح کی روشنی یا پھوٹنے والی پو' ہے۔",
            explanationEn = "Al-Falaq means 'The Daybreak' or 'The Splitting Dawn.'",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_02",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What does the name of Surah Al-Asr mean?",
            promptUr = "سورۃ العصر کے نام (العصر) کا کیا مفہوم ہے؟",
            arabicSnippet = "وَالْعَصْرِ",
            options = listOf("The Star", "The Declining Time / Epoch", "The Victory", "The Clatter"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Asr (103) • زمانے کی قسم",
            explanationUr = "العصر سے مراد 'زمانہ، گزرنے والا وقت' ہے۔ اللہ تعالیٰ نے وقت کی اہمیت کی قسم کھائی ہے۔",
            explanationEn = "Al-Asr refers to 'Time' or 'The Declining Day / Epoch.'",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_03",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What does 'Al-Mulk' mean in Surah Al-Mulk (Chapter 67)?",
            promptUr = "سورۃ الملک کے نام کا اردو اور انگریزی معنیٰ کیا ہے؟",
            arabicSnippet = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ",
            options = listOf("The Mercy", "The Sovereignty / Dominion", "The Light", "The Journey"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Mulk (67) • بادشاہت و اختیار",
            explanationUr = "الملک کا مطلب 'مکمل بادشاہت اور کائنات کا اختیار' ہے۔",
            explanationEn = "Al-Mulk translates to 'The Sovereignty' or 'The Dominion.'",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_04",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What is the meaning of 'Al-Ikhlas' (Surah 112)?",
            promptUr = "سورۃ الاخلاص کے نام کا مطلب کیا ہے؟",
            arabicSnippet = "قُلْ هُوَ اللَّهُ أَحَدٌ",
            options = listOf("The Sincerity / Pure Tawheed", "The Help", "The Gratitude", "The Charity"),
            correctIndex = 0,
            ruleOrRefTitle = "Surah Al-Ikhlas (112) • خالص توحید",
            explanationUr = "الاخلاص کا معنیٰ 'خالص عقیدہ، توحید اور خلوص' ہے۔",
            explanationEn = "Al-Ikhlas signifies 'Sincerity' and pure devotion to Allah's Oneness (Tawheed).",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_05",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What does the name 'Al-Kawthar' signify?",
            promptUr = "سورۃ الکوثر میں لفظ (الکوثر) کا مفہوم کیا ہے؟",
            arabicSnippet = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ",
            options = listOf("The Patience", "The Abundance / River in Jannah", "The Mountain", "The Morning"),
            correctIndex = 1,
            ruleOrRefTitle = "Surah Al-Kawthar (108) • خیرِ کثیر",
            explanationUr = "کوثر کا معنیٰ 'بے شمار بھلائی (خیرِ کثیر)' اور جنت کی عظیم نہر ہے۔",
            explanationEn = "Al-Kawthar means 'Abundance' and refers to the blessed river gifted to the Prophet ﷺ in Paradise.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_06",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What is the meaning of 'Al-Fatihah'?",
            promptUr = "سورۃ الفاتحہ کو 'الفاتحہ' کیوں کہا جاتا ہے؟",
            arabicSnippet = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            options = listOf("The Opening", "The Ending", "The Fortress", "The Reward"),
            correctIndex = 0,
            ruleOrRefTitle = "Surah Al-Fatihah (1) • کتاب کا آغاز",
            explanationUr = "الفاتحہ کا معنیٰ 'کھولنے والی' یعنی قرآنِ مجید کا افتتاحی باب ہے۔",
            explanationEn = "Al-Fatihah means 'The Opening,' as it opens the Holy Quran and every unit of prayer.",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_07",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What does 'An-Nasr' (Surah 110) mean?",
            promptUr = "سورۃ النصر کا کیا معنیٰ ہے؟",
            arabicSnippet = "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ",
            options = listOf("The Victory / Divine Help", "The Fire", "The Dawn", "The Elephants"),
            correctIndex = 0,
            ruleOrRefTitle = "Surah An-Nasr (110) • اللہ کی مدد",
            explanationUr = "النصر کا معنیٰ 'مدد اور نصرت' ہے اور الفتح سے مراد فتحِ مکہ ہے۔",
            explanationEn = "An-Nasr means 'The Divine Help / Victory.'",
            difficultyLabel = "Easy"
        ),
        DailyQuizQuestion(
            id = "sm_08",
            category = QuizCategory.SURAH_MEANINGS,
            promptEn = "What does 'Ad-Duha' (Surah 93) refer to?",
            promptUr = "سورۃ الضحیٰ میں (الضحیٰ) سے کیا مراد ہے؟",
            arabicSnippet = "وَالضُّحَىٰ وَاللَّيْلِ إِذَا سَجَىٰ",
            options = listOf("The Bright Morning Hours", "The Midnight", "The Rain", "The Desert"),
            correctIndex = 0,
            ruleOrRefTitle = "Surah Ad-Duha (93) • چاشت کا وقت",
            explanationUr = "الضحیٰ سے مراد 'چڑھتے ہوئے دن کی روشن روشنی (چاشت کا وقت)' ہے۔",
            explanationEn = "Ad-Duha refers to 'The Morning Brightness' (forenoon daylight).",
            difficultyLabel = "Medium"
        )
    )

    /**
     * Deterministic daily challenge: every student sees the exact same balanced set
     * for a given calendar date (`yyyy-MM-dd`), refreshed automatically each day.
     */
    fun getDailyChallenge(dateKey: String, count: Int = 6): List<DailyQuizQuestion> {
        val safeCount = count.coerceIn(1, allQuestions.size)
        val seed = dateKey.trim().ifBlank { "default_day" }.hashCode().toLong()
        val rng = Random(seed)
        val tajweed = allQuestions.filter { it.category == QuizCategory.TAJWEED }.shuffled(rng)
        val hifaz = allQuestions.filter { it.category == QuizCategory.HIFAZ }.shuffled(rng)
        val meanings = allQuestions.filter { it.category == QuizCategory.SURAH_MEANINGS }.shuffled(rng)

        val picked = mutableListOf<DailyQuizQuestion>()
        // Balance: 2-3 Tajweed, 2 Hifaz, 1-2 Surah Meanings
        picked += tajweed.take(3)
        picked += hifaz.take(2)
        picked += meanings.take(1)

        if (picked.size < safeCount) {
            val remaining = allQuestions.filterNot { it in picked }.shuffled(rng)
            picked += remaining.take(safeCount - picked.size)
        }
        return picked.take(safeCount)
    }

    fun getPracticeQuiz(category: QuizCategory, count: Int = 8): List<DailyQuizQuestion> {
        val pool = if (category == QuizCategory.DAILY_MIX) {
            allQuestions
        } else {
            allQuestions.filter { it.category == category }
        }
        return pool.shuffled().take(count.coerceAtMost(pool.size))
    }
}
