package com.example.live

val COMPLETE_NAMAZ_AND_DUAS_DATA: List<NamazAndDuaItem> = listOf(
    // --- COMPLETE NAMAZ STEP-BY-STEP ---
    NamazAndDuaItem(
        id = "n1",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "1. Takbeer-e-Tahreema (Starting Prayer)",
        titleUrdu = "تکبیرِ تحریمہ",
        arabicText = "اَللّٰهُ اَكْبَرُ",
        urduTranslation = "اللہ سب سے بڑا ہے",
        englishTranslation = "Allah is the Greatest",
        referenceNote = "Raise hands to earlobes (men) / shoulders (women), then fold hands."
    ),
    NamazAndDuaItem(
        id = "n2",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "2. Sana (Opening Supplication in Qiyam)",
        titleUrdu = "ثناء (نماز کی ابتدا)",
        arabicText = "سُبْحَانَكَ اللّٰهُمَّ وَبِحَمْدِكَ وَتَبَارَكَ اسْمُكَ وَتَعَالٰى جَدُّكَ وَلَا إِلٰهَ غَيْرُكَ",
        urduTranslation = "اے اللہ! تو پاک ہے اور تیری ہی تعریف ہے، تیرا نام بہت برکت والا ہے، تیری شان بہت بلند ہے اور تیرے سوا کوئی معبود نہیں۔",
        englishTranslation = "Glory be to You, O Allah, and praise be to You. Blessed is Your name and exalted is Your majesty, and there is no deity worthy of worship except You."
    ),
    NamazAndDuaItem(
        id = "n3",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "3. Ta'awwuz & Tasmiyah",
        titleUrdu = "تعوذ اور تسمیہ",
        arabicText = "أَعُوذُ بِاللّٰهِ مِنَ الشَّيْطَانِ الرَّجِيمِ ۝ بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ",
        urduTranslation = "میں اللہ کی پناہ مانگتا ہوں شیطان مردود سے۔ شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے۔",
        englishTranslation = "I seek refuge in Allah from the accursed Satan. In the name of Allah, the Entirely Merciful, the Especially Merciful."
    ),
    NamazAndDuaItem(
        id = "n4",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "4. Tasbeeh in Ruku (Bowing)",
        titleUrdu = "رکوع کی تسبیح",
        arabicText = "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
        urduTranslation = "پاک ہے میرا پروردگار عظمت والا۔ (کم از کم 3 بار پڑھیں)",
        englishTranslation = "Glory be to my Lord, the Most Great. (Recite at least 3 times)"
    ),
    NamazAndDuaItem(
        id = "n5",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "5. Tasmee & Tahmeed in Qawmah (Standing from Ruku)",
        titleUrdu = "قومہ (تسمیع و تحمید)",
        arabicText = "سَمِعَ اللّٰهُ لِمَنْ حَمِدَهٗ ۝ رَبَّنَا وَلَكَ الْحَمْدُ",
        urduTranslation = "اللہ نے اس کی سن لی جس نے اس کی تعریف کی۔ اے ہمارے رب! اور تیرے ہی لیے تمام تعریفیں ہیں۔",
        englishTranslation = "Allah hears the one who praises Him. Our Lord, to You belongs all praise."
    ),
    NamazAndDuaItem(
        id = "n6",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "6. Tasbeeh in Sajdah (Prostration)",
        titleUrdu = "سجدہ کی تسبیح",
        arabicText = "سُبْحَانَ رَبِّيَ الْأَعْلٰى",
        urduTranslation = "پاک ہے میرا پروردگار سب سے بلند۔ (کم از کم 3 بار پڑھیں)",
        englishTranslation = "Glory be to my Lord, the Most High. (Recite at least 3 times)"
    ),
    NamazAndDuaItem(
        id = "n7",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "7. Jalsah (Dua Between Two Sajdahs)",
        titleUrdu = "جلسہ (دو سجدوں کے درمیان کی دعا)",
        arabicText = "اَللّٰهُمَّ اغْفِرْ لِي وَارْحَمْنِي وَاهْدِنِي وَعَافِنِي وَارْزُقْنِي",
        urduTranslation = "اے اللہ! مجھے بخش دے، مجھ پر رحم فرما، مجھے ہدایت دے، مجھے عافیت عطا فرما اور مجھے رزق عطا فرما۔",
        englishTranslation = "O Allah, forgive me, have mercy on me, guide me, grant me well-being, and provide for me."
    ),
    NamazAndDuaItem(
        id = "n8",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "8. Tashahhud (Attahiyyat in Qa'dah)",
        titleUrdu = "تشہد (التحیات)",
        arabicText = "اَلتَّحِيَّاتُ لِلّٰهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، اَلسَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللّٰهِ وَبَرَكَاتُهٗ، اَلسَّلَامُ عَلَيْنَا وَعَلٰى عِبَادِ اللّٰهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَّا إِلٰهَ إِلَّا اللّٰهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهٗ وَرَسُولُهٗ",
        urduTranslation = "تمام قولی، بدنی اور مالی عبادتیں اللہ ہی کے لیے ہیں۔ اے نبی! آپ پر سلام ہو اور اللہ کی رحمت اور اس کی برکتیں ہوں۔ ہم پر اور اللہ کے نیک بندوں پر سلام ہو۔ میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں اور گواہی دیتا ہوں کہ حضرت محمد ﷺ اس کے بندے اور رسول ہیں۔",
        englishTranslation = "All greetings, prayers, and pure words belong to Allah. Peace be upon you, O Prophet, and the mercy of Allah and His blessings. Peace be upon us and upon the righteous servants of Allah. I bear witness that none has the right to be worshipped except Allah, and I bear witness that Muhammad is His servant and Messenger."
    ),
    NamazAndDuaItem(
        id = "n9",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "9. Durood-e-Ibrahimi",
        titleUrdu = "درودِ ابراہیمی",
        arabicText = "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ وَّعَلٰى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلٰى إِبْرَاهِيمَ وَعَلٰى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَّجِيدٌ ۝ اَللّٰهُمَّ بَارِكْ عَلٰى مُحَمَّدٍ وَّعَلٰى آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلٰى إِبْرَاهِيمَ وَعَلٰى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَّجِيدٌ",
        urduTranslation = "اے اللہ! حضرت محمد ﷺ پر اور حضرت محمد ﷺ کی آل پر رحمت نازل فرما جس طرح تو نے حضرت ابراہیمؑ اور ان کی آل پر رحمت نازل فرمائی، بےشک تو بڑی تعریف والا اور بزرگی والا ہے۔ اے اللہ! حضرت محمد ﷺ پر اور ان کی آل پر برکت نازل فرما جس طرح تو نے حضرت ابراہیمؑ اور ان کی آل پر برکت نازل فرمائی، بےشک تو بڑی تعریف والا اور بزرگی والا ہے۔",
        englishTranslation = "O Allah, send mercy upon Muhammad and upon the family of Muhammad, as You sent mercy upon Ibrahim and upon the family of Ibrahim; indeed You are Praiseworthy and Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; indeed You are Praiseworthy and Glorious."
    ),
    NamazAndDuaItem(
        id = "n10",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "10. Dua-e-Masurah (Before Ending Salam)",
        titleUrdu = "دعائے ماثورہ",
        arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلٰوةِ وَمِنْ ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ ۝ رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
        urduTranslation = "اے میرے رب! مجھے نماز قائم کرنے والا بنا اور میری اولاد میں سے بھی، اے ہمارے رب! میری دعا قبول فرما۔ اے ہمارے رب! مجھے، میرے والدین کو اور سب مؤمنوں کو حساب کے دن معاف فرما۔",
        englishTranslation = "My Lord, make me an establisher of prayer, and from my descendants. Our Lord, accept my supplication. Our Lord, forgive me and my parents and the believers on the Day the account is established."
    ),
    NamazAndDuaItem(
        id = "n11",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "11. Salam (Ending Prayer)",
        titleUrdu = "سلام (نماز کا اختتام)",
        arabicText = "اَلسَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللّٰهِ",
        urduTranslation = "تم پر سلامتی اور اللہ کی رحمت ہو۔ (پہلے دائیں اور پھر بائیں طرف منہ پھیر کر پڑھیں)",
        englishTranslation = "Peace and mercy of Allah be upon you. (Turn head first to the right, then to the left)"
    ),
    NamazAndDuaItem(
        id = "n12",
        category = NamazDuaCategory.NAMAZ,
        titleEnglish = "12. Dua-e-Qunoot (Witr Prayer)",
        titleUrdu = "دعائے قنوت (نمازِ وتر)",
        arabicText = "اَللّٰهُمَّ إِنَّا نَسْتَعِينُكَ وَنَسْتَغْفِرُكَ وَنُؤْمِنُ بِكَ وَنَتَوَكَّلُ عَلَيْكَ وَنُثْنِي عَلَيْكَ الْخَيْرَ وَنَشْكُرُكَ وَلَا نَكْفُرُكَ وَنَخْلَعُ وَنَتْرُكُ مَنْ يَّفْجُرُكَ ۝ اَللّٰهُمَّ إِيَّاكَ نَعْبُدُ وَلَكَ نُصَلِّي وَنَسْجُدُ وَإِلَيْكَ نَسْعٰى وَنَحْفِدُ وَنَرْجُو رَحْمَتَكَ وَنَخْشٰى عَذَابَكَ إِنَّ عَذَابَكَ بِالْكُفَّارِ مُلْحِقٌ",
        urduTranslation = "اے اللہ! ہم تجھ ہی سے مدد مانگتے ہیں، تجھ سے بخشش چاہتے ہیں، تجھ پر ایمان رکھتے ہیں، تجھ پر بھروسہ کرتے ہیں، تیری بہترین تعریف کرتے ہیں، تیرا شکر ادا کرتے ہیں، تیری ناشکری نہیں کرتے اور جو تیری نافرمانی کرے اس سے علیحدگی اختیار کرتے ہیں۔ اے اللہ! ہم تیری ہی عبادت کرتے ہیں، تیرے ہی لیے نماز پڑھتے اور سجدہ کرتے ہیں، تیری ہی طرف دوڑتے اور جھپٹتے ہیں، تیری رحمت کے امیدوار ہیں اور تیرے عذاب سے ڈرتے ہیں، بےشک تیرا عذاب کافروں کو پہنچنے والا ہے۔",
        englishTranslation = "O Allah, we seek Your help, ask Your forgiveness, believe in You, rely upon You, praise You in the best manner, thank You, are not ungrateful to You, and forsake whoever disobeys You. O Allah, You alone we worship, to You we pray and prostrate, to You we strive and hasten, we hope for Your mercy and fear Your punishment; indeed Your punishment will overtake the disbelievers."
    ),

    // --- SIX KALIMAS ---
    NamazAndDuaItem(
        id = "k1",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "1st Kalima: Tayyibah (Purity)",
        titleUrdu = "پہلا کلمہ طیب",
        arabicText = "لَا إِلٰهَ إِلَّا اللّٰهُ مُحَمَّدٌ رَّسُولُ اللّٰهِ",
        urduTranslation = "اللہ کے سوا کوئی معبود نہیں، حضرت محمد ﷺ اللہ کے رسول ہیں۔",
        englishTranslation = "There is none worthy of worship except Allah, and Muhammad (SAW) is the Messenger of Allah."
    ),
    NamazAndDuaItem(
        id = "k2",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "2nd Kalima: Shahadat (Testimony)",
        titleUrdu = "دوسرا کلمہ شہادت",
        arabicText = "أَشْهَدُ أَنْ لَّا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيكَ لَهٗ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهٗ وَرَسُولُهٗ",
        urduTranslation = "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے اس کا کوئی شریک نہیں، اور میں گواہی دیتا ہوں کہ حضرت محمد ﷺ اس کے بندے اور رسول ہیں۔",
        englishTranslation = "I bear witness that there is none worthy of worship except Allah, Alone without any partner, and I bear witness that Muhammad is His servant and Messenger."
    ),
    NamazAndDuaItem(
        id = "k3",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "3rd Kalima: Tamjeed (Glorification)",
        titleUrdu = "تیسرا کلمہ تمجید",
        arabicText = "سُبْحَانَ اللّٰهِ وَالْحَمْدُ لِلّٰهِ وَلَا إِلٰهَ إِلَّا اللّٰهُ وَاللّٰهُ أَكْبَرُ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللّٰهِ الْعَلِيِّ الْعَظِيمِ",
        urduTranslation = "اللہ پاک ہے اور تمام تعریفیں اللہ کے لیے ہیں، اللہ کے سوا کوئی معبود نہیں اور اللہ سب سے بڑا ہے، اور گناہوں سے بچنے اور نیکی کرنے کی طاقت صرف بلند و عظمت والے اللہ کی مدد سے ہے۔",
        englishTranslation = "Glory be to Allah, all praise belongs to Allah, there is no deity except Allah, and Allah is the Greatest. There is no power nor strength except through Allah, the Most High, the Most Great."
    ),
    NamazAndDuaItem(
        id = "k4",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "4th Kalima: Tawheed (Oneness of Allah)",
        titleUrdu = "چوتھا کلمہ توحید",
        arabicText = "لَا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيكَ لَهٗ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِي وَيُمِيتُ وَهُوَ حَيٌّ لَّا يَمُوتُ أَبَدًا أَبَدًا ذُو الْجَلَالِ وَالْإِكْرَامِ بِيَدِهِ الْخَيْرُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيرٌ",
        urduTranslation = "اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے اس کا کوئی شریک نہیں، اسی کی بادشاہی اور اسی کی تعریف ہے، وہی زندہ کرتا اور مارتا ہے اور وہ ہمیشہ زندہ رہنے والا ہے اسے کبھی موت نہیں آئے گی، عظمت اور بزرگی والا ہے، اسی کے ہاتھ میں تمام بھلائی ہے اور وہ ہر چیز پر قادر ہے۔",
        englishTranslation = "There is no deity except Allah, Alone without partner. To Him belongs dominion and praise; He gives life and causes death, and He is Ever-Living who never dies, Possessor of Majesty and Honor. In His hand is all goodness, and He is capable over all things."
    ),
    NamazAndDuaItem(
        id = "k5",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "5th Kalima: Istighfar (Seeking Forgiveness)",
        titleUrdu = "پانچواں کلمہ استغفار",
        arabicText = "أَسْتَغْفِرُ اللّٰهَ رَبِّي مِنْ كُلِّ ذَنْبٍ أَذْنَبْتُهٗ عَمْدًا أَوْ خَطَأً سِرًّا أَوْ عَلَانِيَةً وَأَتُوبُ إِلَيْهِ مِنَ الذَّنْبِ الَّذِي أَعْلَمُ وَمِنَ الذَّنْبِ الَّذِي لَا أَعْلَمُ إِنَّكَ أَنْتَ عَلَّامُ الْغُيُوبِ وَسَتَّارُ الْعُيُوبِ وَغَفَّارُ الذُّنُوبِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللّٰهِ الْعَلِيِّ الْعَظِيمِ",
        urduTranslation = "میں اپنے پروردگار اللہ سے ہر اس گناہ کی معافی مانگتا ہوں جو میں نے جان بوجھ کر یا بھول چوک سے، چھپ کر یا ظاہر ہو کر کیا، اور میں اس کی بارگاہ میں توبہ کرتا ہوں ان گناہوں سے بھی جنہیں میں جانتا ہوں اور ان سے بھی جنہیں نہیں جانتا۔ بےشک تو غیبوں کا جاننے والا، عیبوں کا چھپانے والا اور گناہوں کو بخشنے والا ہے۔",
        englishTranslation = "I seek forgiveness from Allah, my Lord, from every sin I committed knowingly or unknowingly, secretly or openly, and I repent to Him from the sin I know and the sin I do not know. Indeed You are the Knower of the unseen, Concealer of faults, and Forgiver of sins."
    ),
    NamazAndDuaItem(
        id = "k6",
        category = NamazDuaCategory.KALIMA,
        titleEnglish = "6th Kalima: Radd-e-Kufr (Rejection of Disbelief)",
        titleUrdu = "چھٹا کلمہ ردِ کفر",
        arabicText = "اَللّٰهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ أَنْ أُشْرِكَ بِكَ شَيْئًا وَّأَنَا أَعْلَمُ بِهٖ وَأَسْتَغْفِرُكَ لِمَا لَا أَعْلَمُ بِهٖ تُبْتُ عَنْهُ وَتَبَرَّأْتُ مِنَ الْكُفْرِ وَالشِّرْكِ وَالْكِذْبِ وَالْغِيبَةِ وَالْبِدْعَةِ وَالنَّمِيمَةِ وَالْفَوَاحِشِ وَالْبُهْتَانِ وَالْمَعَاصِي كُلِّهَا وَأَسْلَمْتُ وَأَقُولُ لَا إِلٰهَ إِلَّا اللّٰهُ مُحَمَّدٌ رَّسُولُ اللّٰهِ",
        urduTranslation = "اے اللہ! میں تیری پناہ مانگتا ہوں اس بات سے کہ جان بوجھ کر تیرے ساتھ کسی کو شریک کروں اور جسے میں نہیں جانتا اس سے معافی مانگتا ہوں۔ میں نے اس سے توبہ کی اور کفر، شرک، جھوٹ، غیبت، بدعت، چغلی، بےحیائی، بہتان اور تمام گناہوں سے بیزار ہوا، اسلام لایا اور کہتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، حضرت محمد ﷺ اللہ کے رسول ہیں۔",
        englishTranslation = "O Allah, I seek refuge in You from knowingly associating anything with You and seek Your forgiveness for what I do not know. I repent from it and disavow disbelief, polytheism, falsehood, backbiting, innovation, slander, indecency, and all sins. I submit and affirm: there is no deity except Allah and Muhammad is the Messenger of Allah."
    ),

    // --- MASNOON DUAIN ---
    NamazAndDuaItem(
        id = "d1",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Before Sleeping",
        titleUrdu = "سونے سے پہلے کی دعا",
        arabicText = "اَللّٰهُمَّ بِاسْمِكَ أَمُوتُ وَأَحْيَا",
        urduTranslation = "اے اللہ! میں تیرے ہی نام کے ساتھ مرتا (سوتا) ہوں اور جیتا (جاگتا) ہوں۔",
        englishTranslation = "O Allah, in Your name I die (sleep) and I live (wake)."
    ),
    NamazAndDuaItem(
        id = "d2",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Upon Waking Up",
        titleUrdu = "نیند سے بیدار ہونے کی دعا",
        arabicText = "اَلْحَمْدُ لِلّٰهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
        urduTranslation = "تمام تعریفیں اس اللہ کے لیے ہیں جس نے ہمیں موت (نیند) کے بعد زندہ فرمایا اور اسی کی طرف اٹھ کر جانا ہے۔",
        englishTranslation = "All praise is for Allah who gave us life after causing us to sleep, and unto Him is the resurrection."
    ),
    NamazAndDuaItem(
        id = "d3",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Before Eating",
        titleUrdu = "کھانا کھانے سے پہلے کی دعا",
        arabicText = "بِسْمِ اللّٰهِ وَعَلٰى بَرَكَةِ اللّٰهِ",
        urduTranslation = "اللہ کے نام سے اور اللہ کی برکت کے ساتھ (کھانا شروع کرتا ہوں)۔ اگر شروع میں بھول جائیں تو پڑھیں: بِسْمِ اللّٰهِ أَوَّلَهٗ وَآخِرَهٗ",
        englishTranslation = "In the name of Allah and upon the blessings of Allah. (If forgotten at start: Bismillahi awwalahu wa akhirahu)"
    ),
    NamazAndDuaItem(
        id = "d4",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua After Eating",
        titleUrdu = "کھانا کھانے کے بعد کی دعا",
        arabicText = "اَلْحَمْدُ لِلّٰهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِمِينَ",
        urduTranslation = "تمام تعریفیں اللہ ہی کے لیے ہیں جس نے ہمیں کھلایا اور پلایا اور ہمیں مسلمانوں میں سے بنایا۔",
        englishTranslation = "All praise is due to Allah who fed us, gave us drink, and made us among the Muslims."
    ),
    NamazAndDuaItem(
        id = "d5",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua When Drinking Milk",
        titleUrdu = "دودھ پینے کی دعا",
        arabicText = "اَللّٰهُمَّ بَارِكْ لَنَا فِيهِ وَزِدْنَا مِنْهُ",
        urduTranslation = "اے اللہ! ہمارے لیے اس میں برکت عطا فرما اور ہمیں اس سے زیادہ عنایت فرما۔",
        englishTranslation = "O Allah, bless us in it and grant us more of it."
    ),
    NamazAndDuaItem(
        id = "d6",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Leaving the Home",
        titleUrdu = "گھر سے نکلنے کی دعا",
        arabicText = "بِسْمِ اللّٰهِ تَوَكَّلْتُ عَلَى اللّٰهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللّٰهِ",
        urduTranslation = "اللہ کے نام کے ساتھ، میں نے اللہ پر بھروسہ کیا اور نیکی کی طاقت اور گناہ سے بچاؤ صرف اللہ کی توفیق سے ہے۔",
        englishTranslation = "In the name of Allah, I place my trust in Allah; there is no power or strength except through Allah."
    ),
    NamazAndDuaItem(
        id = "d7",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Entering the Home",
        titleUrdu = "گھر میں داخل ہونے کی دعا",
        arabicText = "اَللّٰهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلَجِ وَخَيْرَ الْمَخْرَجِ بِسْمِ اللّٰهِ وَلَجْنَا وَبِسْمِ اللّٰهِ خَرَجْنَا وَعَلَى اللّٰهِ رَبِّنَا تَوَكَّلْنَا",
        urduTranslation = "اے اللہ! میں تجھ سے اندر آنے کی بھلائی اور باہر جانے کی بھلائی مانگتا ہوں۔ اللہ کے نام سے ہم داخل ہوئے، اللہ کے نام سے ہم نکلے اور ہم نے اپنے رب اللہ پر بھروسہ کیا۔",
        englishTranslation = "O Allah, I ask You for the goodness of entering and the goodness of leaving. In the name of Allah we enter, in the name of Allah we leave, and upon Allah our Lord we rely."
    ),
    NamazAndDuaItem(
        id = "d8",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Entering the Masjid",
        titleUrdu = "مسجد میں داخل ہونے کی دعا",
        arabicText = "اَللّٰهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
        urduTranslation = "اے اللہ! میرے لیے اپنی رحمت کے دروازے کھول دے۔ (دایاں قدم اندر رکھیں)",
        englishTranslation = "O Allah, open for me the doors of Your mercy. (Step in with right foot)"
    ),
    NamazAndDuaItem(
        id = "d9",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Leaving the Masjid",
        titleUrdu = "مسجد سے نکلنے کی دعا",
        arabicText = "اَللّٰهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
        urduTranslation = "اے اللہ! بےشک میں تجھ سے تیرا فضل مانگتا ہوں۔ (بایاں قدم باہر رکھیں)",
        englishTranslation = "O Allah, indeed I ask You from Your bounty. (Step out with left foot)"
    ),
    NamazAndDuaItem(
        id = "d10",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua Entering & Leaving Washroom",
        titleUrdu = "بیت الخلا میں جانے اور نکلنے کی دعا",
        arabicText = "اَللّٰهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ ۝ غُفْرَانَكَ",
        urduTranslation = "داخل ہوتے وقت: اے اللہ! میں خبیث جنوں اور خبیث جنیوں سے تیری پناہ مانگتا ہوں۔ نکلتے وقت: اے اللہ! میں تیری بخشش چاہتا ہوں۔",
        englishTranslation = "Entering: O Allah, I seek refuge in You from male and female impurities. Leaving: I seek Your forgiveness (Ghufranak)."
    ),
    NamazAndDuaItem(
        id = "d11",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua for Increase in Knowledge & Ease in Learning",
        titleUrdu = "علم میں اضافے اور سبق یاد ہونے کی دعا",
        arabicText = "رَبِّ زِدْنِي عِلْمًا ۝ رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي وَاحْلُلْ عُقْدَةً مِّنْ لِّسَانِي يَفْقَهُوا قَوْلِي",
        urduTranslation = "اے میرے رب! میرے علم میں اضافہ فرما۔ اے میرے رب! میرا سینہ کھول دے، میرا کام آسان کر دے اور میری زبان کی گرہ کھول دے تاکہ لوگ میری بات سمجھ سکیں۔",
        englishTranslation = "My Lord, increase me in knowledge. My Lord, expand for me my breast, ease for me my task, and untie the knot from my tongue that they may understand my speech."
    ),
    NamazAndDuaItem(
        id = "d12",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua for Parents",
        titleUrdu = "والدین کے لیے دعا",
        arabicText = "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
        urduTranslation = "اے میرے رب! ان دونوں (والدین) پر رحم فرما جیسا کہ انہوں نے مجھے بچپن میں پالا۔",
        englishTranslation = "My Lord, have mercy upon them both as they brought me up when I was small."
    ),
    NamazAndDuaItem(
        id = "d13",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua for Traveling (Safar)",
        titleUrdu = "سفر کی دعا",
        arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهٗ مُقْرِنِينَ وَإِنَّا إِلٰى رَبِّنَا لَمُنْقَلِبُونَ",
        urduTranslation = "پاک ہے وہ ذات جس نے اس سواری کو ہمارے بس میں کر دیا حالانکہ ہم اسے قابو کرنے والے نہ تھے، اور بےشک ہم اپنے رب کی طرف لوٹ کر جانے والے ہیں۔",
        englishTranslation = "Glory be to Him who has subjected this to us, and we could never have had it by our efforts. And surely, to our Lord we are returning."
    ),
    NamazAndDuaItem(
        id = "d14",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua After Wudu (Ablution)",
        titleUrdu = "وضو کے بعد کی دعا",
        arabicText = "أَشْهَدُ أَنْ لَّا إِلٰهَ إِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيكَ لَهٗ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهٗ وَرَسُولُهٗ ۝ اَللّٰهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
        urduTranslation = "میں گواہی دیتا ہوں کہ اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے اور حضرت محمد ﷺ اس کے بندے اور رسول ہیں۔ اے اللہ! مجھے توبہ کرنے والوں اور پاک رہنے والوں میں شامل فرما۔",
        englishTranslation = "I bear witness that none has the right to be worshipped except Allah alone, and Muhammad is His servant and Messenger. O Allah, make me among those who constantly repent and among those who purify themselves."
    ),
    NamazAndDuaItem(
        id = "d15",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua After Azan",
        titleUrdu = "اذان کے بعد کی دعا",
        arabicText = "اَللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلٰوةِ الْقَائِمَةِ آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَّحْمُودًا الَّذِي وَعَدْتَّهٗ",
        urduTranslation = "اے اللہ! اس کامل دعوت اور قائم ہونے والی نماز کے رب، حضرت محمد ﷺ کو وسیلہ اور فضیلت عطا فرما اور انہیں مقامِ محمود پر فائز فرما جس کا تو نے ان سے وعدہ فرمایا ہے۔",
        englishTranslation = "O Allah, Lord of this perfect call and established prayer, grant Muhammad Al-Wasilah and superiority, and raise him to the praised station which You have promised him."
    ),
    NamazAndDuaItem(
        id = "d16",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua When Looking in a Mirror",
        titleUrdu = "آئینہ دیکھنے کی دعا",
        arabicText = "اَللّٰهُمَّ أَنْتَ حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي",
        urduTranslation = "اے اللہ! جس طرح تو نے میری صورت خوبصورت بنائی ہے اسی طرح میرے اخلاق بھی خوبصورت بنا دے۔",
        englishTranslation = "O Allah, just as You have made my appearance good, make my character good as well."
    ),
    NamazAndDuaItem(
        id = "d17",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua When Wearing New Clothes",
        titleUrdu = "نیا لباس پہننے کی دعا",
        arabicText = "اَلْحَمْدُ لِلّٰهِ الَّذِي كَسَانِي هٰذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِّنِّي وَلَا قُوَّةٍ",
        urduTranslation = "تمام تعریفیں اس اللہ کے لیے ہیں جس نے مجھے یہ کپڑا پہنایا اور میری کسی طاقت و قوت کے بغیر مجھے یہ عطا فرمایا۔",
        englishTranslation = "All praise is to Allah who clothed me with this garment and provided it for me without any might or power from myself."
    ),
    NamazAndDuaItem(
        id = "d18",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua When It Rains",
        titleUrdu = "بارش کے وقت کی دعا",
        arabicText = "اَللّٰهُمَّ صَيِّبًا نَّافِعًا",
        urduTranslation = "اے اللہ! اسے فائدہ مند اور برکت والی بارش بنا دے۔",
        englishTranslation = "O Allah, make it a beneficial and blessed rain."
    ),
    NamazAndDuaItem(
        id = "d19",
        category = NamazDuaCategory.MASNOON_DUA,
        titleEnglish = "Dua for Healing & Relief from Distress",
        titleUrdu = "بیماری سے شفا اور پریشانی دور کرنے کی دعا",
        arabicText = "لَا إِلٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ ۝ أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ وَاشْفِ أَنْتَ الشَّافِي",
        urduTranslation = "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بےشک میں ہی قصورواروں میں سے تھا۔ اے لوگوں کے رب! تکلیف دور فرما اور شفا عطا فرما، تو ہی شفا دینے والا ہے۔",
        englishTranslation = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers. Remove the harm, O Lord of mankind, and heal, for You are the Healer."
    )
)
