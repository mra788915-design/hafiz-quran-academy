package com.example.live

val COMPLETE_MADNI_QAIDA_LESSONS: List<MadniQaidaLesson> = listOf(
    MadniQaidaLesson(
        lessonNumber = 1,
        titleUrdu = "سبق ١: حروفِ مفردات",
        titleEnglish = "Huroof-e-Mufradat (Individual Letters)",
        tajweedSummaryUrdu = "تمام 29 حروف کو ان کے صحیح مخرج سے ادا کریں۔ موٹے حروف (خ ص ض ط ظ غ ق) کو پرُ یعنی موٹا پڑھیں۔",
        tajweedSummaryEnglish = "Articulate all 29 Arabic letters from their exact Makharij. Pronounce bold letters (خ ص ض ط ظ غ ق) with full mouth resonance (Tafkheem).",
        drills = listOf(
            "ا", "ب", "ت", "ث", "ج", "ح", "خ",
            "د", "ذ", "ر", "ز", "س", "ش", "ص",
            "ض", "ط", "ظ", "ع", "غ", "ف", "ق",
            "ک", "ل", "م", "ن", "و", "ہ", "ء", "ی"
        )
    ),
    MadniQaidaLesson(
        lessonNumber = 2,
        titleUrdu = "سبق ٢: حروفِ مرکبات",
        titleEnglish = "Huroof-e-Murakkabat (Joined Letters)",
        tajweedSummaryUrdu = "جب دو یا زیادہ حروف آپس میں مل جائیں تو ان کی شکل بدل جاتی ہے، ہر حرف کو الگ پہچان کر صاف پڑھیں۔",
        tajweedSummaryEnglish = "Identify individual letters inside joined/compound Arabic forms accurately without blending their sounds.",
        drills = listOf("لا", "با", "تا", "ثا", "جا", "حا", "خا", "لب", "لت", "کب", "کف", "لما", "نما", "بیت", "نحن", "سمع", "حکم", "فضل")
    ),
    MadniQaidaLesson(
        lessonNumber = 3,
        titleUrdu = "سبق ٣: حروفِ مقطعات",
        titleEnglish = "Huroof-e-Muqatta'at (Abbreviated Letters)",
        tajweedSummaryUrdu = "جن حروف پر مد (~) ہو ان کو 6 حرکات کے برابر لمبا کر کے پڑھیں اور جہاں دو حروف کے درمیان غنہ ہو وہاں ناک میں آواز ٹھہرائیں۔",
        tajweedSummaryEnglish = "Elongate letters carrying the Madd sign (~) for 6 counts, and observe nasal Ghunnah where letters merge.",
        drills = listOf("الٓمّٓ", "الٓمّٓصٓ", "الٓرٰ", "الٓمّٓرٰ", "کٓھٰیٰعٓصٓ", "طٰہٰ", "طٰسٓمّٓ", "طٰسٓ", "یٰسٓ", "صٓ", "حٰمٓ", "عٓسٓقٓ", "قٓ", "نٓ")
    ),
    MadniQaidaLesson(
        lessonNumber = 4,
        titleUrdu = "سبق ٤: حرکات (زبر، زیر، پیش)",
        titleEnglish = "Harakaat (Zabar, Zer, Pesh)",
        tajweedSummaryUrdu = "زبر، زیر اور پیش کو بغیر کھینچے اور بغیر جھٹکا دیے معروف آواز کے ساتھ جلدی اور واضح پڑھیں۔",
        tajweedSummaryEnglish = "Pronounce short vowels (Fatha/Zabar, Kasra/Zer, Damma/Pesh) crisply for 1 count without stretching or jerking.",
        drills = listOf("اَ اِ اُ", "بَ بِ بُ", "تَ تِ تُ", "ثَ ثِ ثُ", "جَ جِ جُ", "حَ حِ حُ", "خَ خِ خُ", "دَرَسَ", "کَتَبَ", "خَلَقَ", "جَعَلَ", "عَلِمَ", "حُسِنَ", "رُزِقَ")
    ),
    MadniQaidaLesson(
        lessonNumber = 5,
        titleUrdu = "سبق ٥: تنوین (دو زبر، دو زیر، دو پیش)",
        titleEnglish = "Tanween (Double Vowels)",
        tajweedSummaryUrdu = "دو زبر، دو زیر اور دو پیش کو تنوین کہتے ہیں۔ تنوین کی آواز کے آخر میں نون ساکن کی آواز (نْ) آتی ہے۔",
        tajweedSummaryEnglish = "Double vowels produce an 'n' sound at the end (an, in, un). Pronounce clearly without dragging the vowel.",
        drills = listOf("اً اٍ اٌ", "بً بٍ بٌ", "تً تٍ تٌ", "ثً ثٍ ثٌ", "اَبَدًا", "عَلِیْمًا", "حَکِیْمٍ", "کِتَابٌ", "رَسُوْلٌ", "خَیْرًا", "شَرًّا", "قَوْمٍ")
    ),
    MadniQaidaLesson(
        lessonNumber = 6,
        titleUrdu = "سبق ٦: حرکات و تنوین کی مشق",
        titleEnglish = "Practice of Harakaat & Tanween",
        tajweedSummaryUrdu = "قرآنی الفاظ میں حرکات اور تنوین کی رواں مشق کریں، موٹے اور باریک حروف کا فرق قائم رکھیں۔",
        tajweedSummaryEnglish = "Fluent word drill combining short vowels and Tanween while maintaining light vs. heavy letter distinctions.",
        drills = listOf("اَحَدٌ", "صَمَدٌ", "لَھَبٍ", "مَسَدٍ", "کُفُوًا", "حَسَدَ", "وَقَبَ", "غَسَقٍ", "اِذَا", "قَدَرَ", "شَرَعَ", "فَعَلَ")
    ),
    MadniQaidaLesson(
        lessonNumber = 7,
        titleUrdu = "سبق ٧: حروفِ مدّہ",
        titleEnglish = "Huroof-e-Maddah (Long Vowels)",
        tajweedSummaryUrdu = "الف سے پہلے زبر، واؤ ساکن سے پہلے پیش اور یا ساکن سے پہلے زیر ہو تو ان کو ایک الف (2 حرکات) کے برابر کھینچ کر پڑھیں۔",
        tajweedSummaryEnglish = "Stretch Alif Maddah, Waw Maddah, and Ya Maddah naturally for 2 counts (one Alif duration).",
        drills = listOf("بَا بُوْ بِیْ", "تَا تُوْ تِیْ", "ثَا ثُوْ ثِیْ", "قَالَ", "یَقُوْلُ", "قِیْلَ", "مَا لَہٗ", "فِیْھَا", "نُوْحِیْھَا", "اُوْتِیْ", "کَانُوْا")
    ),
    MadniQaidaLesson(
        lessonNumber = 8,
        titleUrdu = "سبق ٨: کھڑی حرکات",
        titleEnglish = "Khari Harakaat (Standing Vowels)",
        tajweedSummaryUrdu = "کھڑا زبر، کھڑی زیر اور الٹا پیش بھی حروفِ مدّہ کے قائم مقام ہیں، ان کو بھی ایک الف کے برابر کھینچ کر پڑھیں۔",
        tajweedSummaryEnglish = "Standing Fatha, Standing Kasra, and Inverted Damma equal 2 counts of elongation just like Huroof-e-Maddah.",
        drills = listOf("بٰ بِٖ بٗ", "تٰ تِٖ تٗ", "اِلٰہَ", "مٰلِکِ", "کِتٰبٌ", "ھٰذَا", "بِہٖ", "رَسُوْلِہٖ", "لَہٗ", "مِثْلُہٗ", "اٰمَنَ", "عَلٰی")
    ),
    MadniQaidaLesson(
        lessonNumber = 9,
        titleUrdu = "سبق ٩: حروفِ لین",
        titleEnglish = "Huroof-e-Leen (Soft Diphthongs)",
        tajweedSummaryUrdu = "واؤ ساکن اور یا ساکن سے پہلے زبر ہو تو حروفِ لین کہلاتے ہیں۔ انہیں بغیر جھٹکا دیے نرمی سے جلد پڑھیں۔",
        tajweedSummaryEnglish = "Waw Sakin or Ya Sakin preceded by Zabar/Fatha are read softly and smoothly without stretching like Maddah.",
        drills = listOf("بَوْ بَیْ", "تَوْ تَیْ", "ثَوْ ثَیْ", "خَوْفٌ", "بَیْتٍ", "قُرَیْشٍ", "صَیْفِ", "یَوْمَ", "قَوْمٍ", "کَیْفَ", "لَیْلٍ", "عَلَیْکُمْ")
    ),
    MadniQaidaLesson(
        lessonNumber = 10,
        titleUrdu = "سبق ١٠: سکون / جزم و حروفِ قلقلہ",
        titleEnglish = "Sukoon (Jazm) & Qalqalah",
        tajweedSummaryUrdu = "جزم والے حرف کو پچھلے متحرک حرف سے ملا کر پڑھیں۔ اگر جزم حروفِ قلقلہ (ق ط ب ج د) پر ہو تو آواز لوٹا کر ہلکی جنبش دیں۔",
        tajweedSummaryEnglish = "Connect a Sukoon letter smoothly to the preceding vowel. Echo/bounce the sound on Qalqalah letters (ق ط ب ج د) when paused or carrying Jazm.",
        drills = listOf("اَبْ اَتْ اَثْ", "اَقْ اَطْ اَبْ اَجْ اَدْ", "اَحْمَدُ", "یَعْلَمُ", "یَخْلُقُ", "اِبْرَاھِیْمُ", "یَدْخُلُوْنَ", "قَدْ", "لَقَدْ", "تَبْ", "اَجْرٌ")
    ),
    MadniQaidaLesson(
        lessonNumber = 11,
        titleUrdu = "سبق ١١: مشقِ سکون",
        titleEnglish = "Practice of Sukoon in Quranic Words",
        tajweedSummaryUrdu = "قرآنی الفاظ میں جزم کی مکمل مشق کریں تاکہ حروف آپس میں نہ کٹیں اور نہ ہی حرکت زائد پیدا ہو۔",
        tajweedSummaryEnglish = "Drill longer Quranic words containing Jazm while avoiding accidental extra vowel echoes on non-Qalqalah letters.",
        drills = listOf("اَلْحَمْدُ", "اَنْعَمْتَ", "اِھْدِنَا", "نَعْبُدُ", "نَسْتَعِیْنُ", "الْمُسْتَقِیْمَ", "مَغْضُوْبِ", "یُوْسْوِسُ", "فَسَبِّحْ", "وَاسْتَغْفِرْہُ")
    ),
    MadniQaidaLesson(
        lessonNumber = 12,
        titleUrdu = "سبق ١٢: تشدید و نون و میم مشدّد",
        titleEnglish = "Tashdeed (Doubled Letters) & Ghunnah",
        tajweedSummaryUrdu = "تشدید والا حرف دو مرتبہ پڑھا جاتا ہے۔ نّ اور مّ (نون و میم مشدد) پر ہمیشہ ایک الف کے برابر غنہ کریں۔",
        tajweedSummaryEnglish = "Pronounce a Mushaddad letter twice (first with Sukoon, then with its vowel). Always hold nasal Ghunnah for 2 counts on نّ and مّ.",
        drills = listOf("اَبَّ اَبِّ اَبُّ", "اِنَّ", "ثُمَّ", "عَمَّ", "اَنَّ", "مِمَّا", "رَبِّ", "تَبَّتْ", "حَقًّا", "کَلَّا", "جَنَّاتٍ", "مُحَمَّدٌ")
    ),
    MadniQaidaLesson(
        lessonNumber = 13,
        titleUrdu = "سبق ١٣: مشقِ تشدید",
        titleEnglish = "Practice of Tashdeed",
        tajweedSummaryUrdu = "تشدید کے ساتھ سختی اور ٹھہراؤ کے ساتھ ادائیگی کی مشق کریں۔",
        tajweedSummaryEnglish = "Apply firm double-letter articulation in full Quranic expressions.",
        drills = listOf("اِیَّاکَ", "الصِّرَاطَ", "الَّذِیْنَ", "الرَّحْمٰنِ", "الرَّحِیْمِ", "رَبِّ الْعٰلَمِیْنَ", "النَّفّٰثٰتِ", "الْوَسْوَاسِ الْخَنَّاسِ")
    ),
    MadniQaidaLesson(
        lessonNumber = 14,
        titleUrdu = "سبق ١٤: تشدید مع سکون",
        titleEnglish = "Tashdeed Followed by Sukoon",
        tajweedSummaryUrdu = "تشدید اور جزم کے اکٹھے آنے پر دونوں کی ادائیگی الگ الگ اور صاف کریں۔",
        tajweedSummaryEnglish = "Articulate consecutive Tashdeed and Sukoon clearly without dropping either letter.",
        drills = listOf("رَبِّ الْفَلَقِ", "رَبِّ النَّاسِ", "اَسْتَغْفِرُ اللّٰہَ", "وَلَتَعْلَمُنَّ", "فَبَشِّرْھُمْ", "تَضْرِبْ", "یَسْتَبْشِرُوْنَ", "قَدَّمْتُ")
    ),
    MadniQaidaLesson(
        lessonNumber = 15,
        titleUrdu = "سبق ١٥: تشدید مع تشدید",
        titleEnglish = "Consecutive Double Tashdeed",
        tajweedSummaryUrdu = "جب ایک لفظ میں دو مرتبہ تشدید آئے تو دونوں حروف پر برابر دباؤ اور وضاحت رکھیں۔",
        tajweedSummaryEnglish = "Give full weight to back-to-back Mushaddad letters inside single Quranic words.",
        drills = listOf("عِلِّیِّیْنَ", "مُزَّمِّلُ", "مُدَّثِّرُ", "یُصَلُّوْنَ", "یَتَفَکَّرُوْنَ", "اِلَّا الَّذِیْنَ", "یَتَطَھَّرُوْنَ", "لِلْمُتَّقِیْنَ")
    ),
    MadniQaidaLesson(
        lessonNumber = 16,
        titleUrdu = "سبق ١٦: تشدید بعد حروفِ مدّہ",
        titleEnglish = "Madd-e-Lazim (Tashdeed after Madd)",
        tajweedSummaryUrdu = "حرفِ مدّہ کے بعد تشدید آئے تو مدِ لازم ہوتی ہے، اسے 6 حرکات تک کھینچ کر تشدید سے ملائیں۔",
        tajweedSummaryEnglish = "Stretch the vowel for 6 full counts before landing firmly onto the Mushaddad letter.",
        drills = listOf("وَلَا الضَّالِّیْنَ", "دَابَّةٍ", "اَلْحَاقَّةُ", "اَلطَّامَّةُ", "اَلصَّاخَّةُ", "اَتُحَاجُّوْنِّیْ", "جَانٌّ", "اٰلْـٰٔنَ")
    ),
    MadniQaidaLesson(
        lessonNumber = 17,
        titleUrdu = "سبق ١٧: قواعدِ مدّات",
        titleEnglish = "Rules of Elongation (Madd-e-Muttasil & Munfasil)",
        tajweedSummaryUrdu = "ہمزہ ایک ہی کلمے میں ہو تو مدِ متصل (4–5 حرکات) اور دوسرے کلمے میں ہو تو مدِ منفصل (3–4 حرکات) کھینچیں۔",
        tajweedSummaryEnglish = "Observe Madd-e-Muttasil (4–5 counts within one word) and Madd-e-Munfasil (3–4 counts across two words).",
        drills = listOf("جَاءَ", "شَاءَ", "سُوْءَ", "اُوْلٰٓئِکَ", "اِنَّا اَعْطَیْنٰکَ", "یٰاَیُّھَا", "قُوْا اَنْفُسَکُمْ", "فِیْ اَحْسَنِ", "بِمَا اُنْزِلَ")
    ),
    MadniQaidaLesson(
        lessonNumber = 18,
        titleUrdu = "سبق ١٨: نون ساکن و تنوین کے قواعد",
        titleEnglish = "Noon Sakin & Tanween (Izhar, Idgham, Iqlab, Ikhfa)",
        tajweedSummaryUrdu = "حروفِ حلقی پر اظہار (بغیر غنہ)، یرملون پر ادغام، ب پر اقلاب (م میں بدل کر غنہ)، اور باقی 15 حروف پر اخفاء کریں۔",
        tajweedSummaryEnglish = "Apply Izhar before throat letters, Idgham before يرملون, Iqlab (convert to Meem) before ب, and Ikhfa on the remaining 15 letters.",
        drills = listOf("مِنْ خَوْفٍ (اظہار)", "عَلِیْمٌ حَکِیْمٌ (اظہار)", "مَن یَّقُوْلُ (ادغام)", "مِنْ رَّبِّھِمْ (ادغام)", "مِنْ بَعْدِ (اقلاب)", "مِنْ شَرِّ (اخفاء)", "اَنْزَلْنٰہُ (اخفاء)")
    ),
    MadniQaidaLesson(
        lessonNumber = 19,
        titleUrdu = "سبق ١٩: میم ساکن کے قواعد",
        titleEnglish = "Meem Sakin (Ikhfa, Idgham, Izhar Shafawi)",
        tajweedSummaryUrdu = "م ساکن کے بعد ب آئے تو اخفائے شفوی، م آئے تو ادغامِ شفوی (غنہ کے ساتھ) اور باقی حروف پر اظہارِ شفوی کریں۔",
        tajweedSummaryEnglish = "Apply nasal hiding before ب (Ikhfa Shafawi), merging before م (Idgham Shafawi), and clear pronunciation before all other letters.",
        drills = listOf("تَرْمِیْھِمْ بِحِجَارَةٍ", "عَلَیْھِمْ مُّؤْصَدَةٌ", "لَکُمْ دِیْنُکُمْ", "اَنْعَمْتَ عَلَیْھِمْ", "ھُمْ فِیْھَا", "رَبَّھُمْ بِھِمْ")
    ),
    MadniQaidaLesson(
        lessonNumber = 20,
        titleUrdu = "سبق ٢٠: لفظِ اللہ اور راء (ر) کے قواعد",
        titleEnglish = "Lafz-e-Allah & Raa (ر) Heavy/Light Rules",
        tajweedSummaryUrdu = "لفظِ اللہ سے پہلے زبر یا پیش ہو تو پرُ (موٹا) اور زیر ہو تو باریک پڑھیں۔ اسی طرح ر پر زبر/پیش ہو تو پرُ اور زیر ہو تو باریک۔",
        tajweedSummaryEnglish = "Read 'Allah' heavy after Fatha/Damma and light after Kasra. Likewise read Raa (ر) bold with Fatha/Damma and light with Kasra.",
        drills = listOf("ہُوَ اللّٰهُ", "نَصْرُ اللّٰهِ", "بِسْمِ اللّٰهِ", "فِیْ دِیْنِ اللّٰهِ", "رَبِّ", "رُزِقْنَا", "رِزْقًا", "فِرْعَوْنَ", "وَاصْبِرْ")
    ),
    MadniQaidaLesson(
        lessonNumber = 21,
        titleUrdu = "سبق ٢١: وقف کے قواعد و علامات",
        titleEnglish = "Waqf (Stopping Signs & Ending Rules)",
        tajweedSummaryUrdu = "آیت کے آخر یا وقف پر آخری حرف کو ساکن کر دیں، دو زبر کو ایک الف مدّہ اور گول ة کو ہ ساکنہ سے بدلیں۔",
        tajweedSummaryEnglish = "Pause by turning the final vowel into Sukoon, double Zabar into Alif, and round Taa (ة) into Haa (هْ). Follow رموزِ اوقاف signs (م، ط، ج، لا).",
        drills = listOf("م (وقفِ لازم)", "ط (وقفِ مطلق)", "ج (وقفِ جائز)", "لا (نہ رکیں)", "عَلِیْمًا -> عَلِیْمَا", "رَحْمَةً -> رَحْمَهْ", "الْعَالَمِیْنَ -> الْعَالَمِیْنْ")
    ),
    MadniQaidaLesson(
        lessonNumber = 22,
        titleUrdu = "سبق ٢٢: تجوید کی عملی مشق (تلاوت)",
        titleEnglish = "Applied Tajweed Practice on Short Surahs",
        tajweedSummaryUrdu = "مدنی قاعدہ کے تمام قواعد (مخارج، مدّات، غنہ، قلقلہ اور وقف) کو سورۃ الفاتحہ اور سورۃ الاخلاص پر لاگو کریں۔",
        tajweedSummaryEnglish = "Combine all 21 lessons while reciting Surah Al-Fatihah and Surah Al-Ikhlas smoothly with accurate stops and elongations.",
        drills = listOf("اَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِیْنَ", "مٰلِکِ يَوْمِ الدِّيْنِ", "اِھْدِنَا الصِّرَاطَ الْمُسْتَقِیْمَ", "قُلْ هُوَ اللّٰهُ اَحَدٌ", "اَللّٰهُ الصَّمَدُ", "لَمْ يَلِدْ وَلَمْ يُوْلَدْ")
    )
)
