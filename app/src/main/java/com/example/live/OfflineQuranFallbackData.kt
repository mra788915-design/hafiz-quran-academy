package com.example.live

/**
 * Bundled instant-offline Ayahs (Arabic + Urdu + English) for key Academy Surahs.
 * All remaining Surahs (1..114) and Paras (1..30) are fetched and cached on-device by QuranRepository.
 */
val OFFLINE_QURAN_AYAHS_BY_SURAH: Map<Int, List<QuranAyahItem>> = mapOf(
    1 to listOf(
        QuranAyahItem(1, 1, "Al-Fatihah", "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے", "In the name of Allah, the Entirely Merciful, the Especially Merciful."),
        QuranAyahItem(2, 1, "Al-Fatihah", "الْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ", "سب طرح کی تعریف اللہ ہی کے لیے ہے جو تمام مخلوقات کا پروردگار ہے", "All praise is due to Allah, Lord of the worlds."),
        QuranAyahItem(3, 1, "Al-Fatihah", "الرَّحْمٰنِ الرَّحِيمِ", "بڑا مہربان نہایت رحم والا", "The Entirely Merciful, the Especially Merciful."),
        QuranAyahItem(4, 1, "Al-Fatihah", "مَالِكِ يَوْمِ الدِّينِ", "انصاف کے دن کا حاکم", "Sovereign of the Day of Recompense."),
        QuranAyahItem(5, 1, "Al-Fatihah", "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "ہم تیری ہی عبادت کرتے ہیں اور تجھ ہی سے مدد مانگتے ہیں", "It is You we worship and You we ask for help."),
        QuranAyahItem(6, 1, "Al-Fatihah", "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "ہم کو سیدھے رستے چلا", "Guide us to the straight path."),
        QuranAyahItem(7, 1, "Al-Fatihah", "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "ان لوگوں کے رستے جن پر تو اپنا فضل و کرم کرتا رہا، نہ ان کے جن پر غصے ہوتا رہا اور نہ گمراہوں کے", "The path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray.")
    ),
    97 to listOf(
        QuranAyahItem(1, 97, "Al-Qadr", "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "ہم نے اس قرآن کو شب قدر میں نازل فرمایا ہے", "Indeed, We sent the Qur'an down during the Night of Decree."),
        QuranAyahItem(2, 97, "Al-Qadr", "وَمَا أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ", "اور تمہیں کیا معلوم کہ شب قدر کیا ہے", "And what can make you know what is the Night of Decree?"),
        QuranAyahItem(3, 97, "Al-Qadr", "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "شب قدر ہزار مہینے سے بہتر ہے", "The Night of Decree is better than a thousand months."),
        QuranAyahItem(4, 97, "Al-Qadr", "تَنَزَّلُ الْمَلَائِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", "اس میں فرشتے اور روح القدس ہر کام کے انتظام کے لیے اپنے پروردگار کے حکم سے اترتے ہیں", "The angels and the Spirit descend therein by permission of their Lord for every matter."),
        QuranAyahItem(5, 97, "Al-Qadr", "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "یہ رات طلوع فجر تک سراسر سلامتی ہے", "Peace it is until the emergence of dawn.")
    ),
    103 to listOf(
        QuranAyahItem(1, 103, "Al-Asr", "وَالْعَصْرِ", "عصر کی قسم", "By time,"),
        QuranAyahItem(2, 103, "Al-Asr", "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ", "کہ بےشک انسان نقصان میں ہے", "Indeed, mankind is in loss,"),
        QuranAyahItem(3, 103, "Al-Asr", "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "مگر وہ لوگ جو ایمان لائے اور نیک عمل کرتے رہے اور آپس میں حق کی وصیت اور صبر کی تاکید کرتے رہے", "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.")
    ),
    105 to listOf(
        QuranAyahItem(1, 105, "Al-Fil", "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَابِ الْفِيلِ", "کیا تم نے نہیں دیکھا کہ تمہارے پروردگار نے ہاتھی والوں کے ساتھ کیا کیا", "Have you not considered how your Lord dealt with the companions of the elephant?"),
        QuranAyahItem(2, 105, "Al-Fil", "أَلَمْ يَجْعَلْ كَيْدَهُمْ فِي تَضْلِيلٍ", "کیا ان کا داؤ بےکار نہیں کر دیا", "Did He not make their plan into misguidance?"),
        QuranAyahItem(3, 105, "Al-Fil", "وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ", "اور ان پر جھنڈ کے جھنڈ پرندے بھیجے", "And He sent against them birds in flocks,"),
        QuranAyahItem(4, 105, "Al-Fil", "تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ", "جو ان پر کھنگر کی پتھریاں پھینکتے تھے", "Striking them with stones of hard clay,"),
        QuranAyahItem(5, 105, "Al-Fil", "فَجَعَلَهُمْ كَعَصْفٍ مَّأْكُولٍ", "تو ان کو کھائے ہوئے بھوسے کی طرح کر دیا", "And He made them like eaten straw.")
    ),
    106 to listOf(
        QuranAyahItem(1, 106, "Quraysh", "لِإِيلَافِ قُرَيْشٍ", "قریش کے مانوس کرنے کی وجہ سے", "For the accustomed security of the Quraysh,"),
        QuranAyahItem(2, 106, "Quraysh", "إِيلَافِهِمْ رِحْلَةَ الشِّتَاءِ وَالصَّيْفِ", "یعنی ان کو جاڑے اور گرمی کے سفر سے مانوس کرنے کے باعث", "Their accustomed security in the caravan of winter and summer."),
        QuranAyahItem(3, 106, "Quraysh", "فَلْيَعْبُدُوا رَبَّ هَٰذَا الْبَيْتِ", "ان کو چاہیے کہ اس گھر کے مالک کی عبادت کریں", "Let them worship the Lord of this House,"),
        QuranAyahItem(4, 106, "Quraysh", "الَّذِي أَطْعَمَهُم مِّن جُوعٍ وَآمَنَهُم مِّنْ خَوْفٍ", "جس نے ان کو بھوک میں کھانا دیا اور خوف سے امن بخشا", "Who has fed them, saving them from hunger and made them safe from fear.")
    ),
    107 to listOf(
        QuranAyahItem(1, 107, "Al-Ma'un", "أَرَأَيْتَ الَّذِي يُكَذِّبُ بِالدِّينِ", "بھلا تم نے اس شخص کو دیکھا جو جزا و سزا کو جھٹلاتا ہے", "Have you seen the one who denies the Recompense?"),
        QuranAyahItem(2, 107, "Al-Ma'un", "فَذَٰلِكَ الَّذِي يَدُعُّ الْيَتِيمَ", "یہی وہ ہے جو یتیم کو دھکے دیتا ہے", "For that is the one who drives away the orphan"),
        QuranAyahItem(3, 107, "Al-Ma'un", "وَلَا يَحُضُّ عَلَىٰ طَعَامِ الْمِسْكِينِ", "اور مسکین کو کھانا کھلانے کی ترغیب نہیں دیتا", "And does not encourage the feeding of the poor."),
        QuranAyahItem(4, 107, "Al-Ma'un", "فَوَيْلٌ لِّلْمُصَلِّينَ", "تو ان نمازیوں کے لیے ہلاکت ہے", "So woe to those who pray"),
        QuranAyahItem(5, 107, "Al-Ma'un", "الَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ", "جو اپنی نماز سے غافل رہتے ہیں", "Who are heedless of their prayer,"),
        QuranAyahItem(6, 107, "Al-Ma'un", "الَّذِينَ هُمْ يُرَاءُونَ", "جو ریاکاری کرتے ہیں", "Those who make show of their deeds"),
        QuranAyahItem(7, 107, "Al-Ma'un", "وَيَمْنَعُونَ الْمَاعُونَ", "اور برتنے کی چیزیں روک رکھتے ہیں", "And withhold simple assistance.")
    ),
    108 to listOf(
        QuranAyahItem(1, 108, "Al-Kawthar", "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ", "بےشک ہم نے تم کو کوثر عطا فرمائی ہے", "Indeed, We have granted you Al-Kawthar."),
        QuranAyahItem(2, 108, "Al-Kawthar", "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "تو اپنے پروردگار کے لیے نماز پڑھو اور قربانی کرو", "So pray to your Lord and sacrifice."),
        QuranAyahItem(3, 108, "Al-Kawthar", "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "کچھ شک نہیں کہ تمہارا دشمن ہی بےنام و نشان رہے گا", "Indeed, your enemy is the one cut off.")
    ),
    109 to listOf(
        QuranAyahItem(1, 109, "Al-Kafirun", "قُلْ يَا أَيُّهَا الْكَافِرُونَ", "کہہ دو کہ اے کافرو", "Say, O disbelievers,"),
        QuranAyahItem(2, 109, "Al-Kafirun", "لَا أَعْبُدُ مَا تَعْبُدُونَ", "جن بتوں کو تم پوجتے ہو میں ان کو نہیں پوجتا", "I do not worship what you worship."),
        QuranAyahItem(3, 109, "Al-Kafirun", "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "اور جس معبود کی میں عبادت کرتا ہوں اس کی تم عبادت نہیں کرتے", "Nor are you worshippers of what I worship."),
        QuranAyahItem(4, 109, "Al-Kafirun", "وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ", "اور جن کی تم پرستش کرتے ہو میں ان کا پرستار نہیں ہوں", "Nor will I be a worshipper of what you worship."),
        QuranAyahItem(5, 109, "Al-Kafirun", "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "اور نہ تم اس کی عبادت کرنے والے ہو جس کی میں عبادت کرتا ہوں", "Nor will you be worshippers of what I worship."),
        QuranAyahItem(6, 109, "Al-Kafirun", "لَكُمْ دِينُكُمْ وَلِيَ دِينِ", "تمہارے لیے تمہارا دین اور میرے لیے میرا دین", "For you is your religion, and for me is my religion.")
    ),
    110 to listOf(
        QuranAyahItem(1, 110, "An-Nasr", "إِذَا جَاءَ نَصْرُ اللّٰهِ وَالْفَتْحُ", "جب اللہ کی مدد آ پہنچی اور فتح حاصل ہو گئی", "When the victory of Allah has come and the conquest,"),
        QuranAyahItem(2, 110, "An-Nasr", "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللّٰهِ أَفْوَاجًا", "اور تم نے دیکھ لیا کہ لوگ غول کے غول اللہ کے دین میں داخل ہو رہے ہیں", "And you see the people entering into the religion of Allah in multitudes,"),
        QuranAyahItem(3, 110, "An-Nasr", "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "تو اپنے پروردگار کی تعریف کے ساتھ تسبیح کرو اور اس سے مغفرت مانگو بےشک وہ معاف کرنے والا ہے", "Then exalt Him with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance.")
    ),
    111 to listOf(
        QuranAyahItem(1, 111, "Al-Masad", "تَبَّتْ يَدَا أَبِي لَهَبٍ وَتَبَّ", "ابو لہب کے دونوں ہاتھ ٹوٹیں اور وہ ہلاک ہو", "May the hands of Abu Lahab be ruined, and ruined is he."),
        QuranAyahItem(2, 111, "Al-Masad", "مَا أَغْنَىٰ عَنْهُ مَالُهُ وَمَا كَسَبَ", "نہ تو اس کا مال ہی اس کے کچھ کام آیا اور نہ وہ جو اس نے کمایا", "His wealth will not avail him or that which he gained."),
        QuranAyahItem(3, 111, "Al-Masad", "سَيَصْلَىٰ نَارًا ذَاتَ لَهَبٍ", "وہ جلد بھڑکتی ہوئی آگ میں داخل ہو گا", "He will enter to burn in a Fire of blazing flame"),
        QuranAyahItem(4, 111, "Al-Masad", "وَامْرَأَتُهُ حَمَّالَةَ الْحَطَبِ", "اور اس کی جورو بھی جو ایندھن سر پر اٹھائے پھرتی ہے", "And his wife as well, the carrier of firewood."),
        QuranAyahItem(5, 111, "Al-Masad", "فِي جِيدِهَا حَبْلٌ مِّن مَّسَدٍ", "اس کے گلے میں مونج کی رسی ہو گی", "Around her neck is a rope of twisted fiber.")
    ),
    112 to listOf(
        QuranAyahItem(1, 112, "Al-Ikhlas", "قُلْ هُوَ اللّٰهُ أَحَدٌ", "کہہ دو کہ وہ اللہ ایک ہے", "Say, He is Allah, who is One,"),
        QuranAyahItem(2, 112, "Al-Ikhlas", "اللّٰهُ الصَّمَدُ", "اللہ بےنیاز ہے", "Allah, the Eternal Refuge."),
        QuranAyahItem(3, 112, "Al-Ikhlas", "لَمْ يَلِدْ وَلَمْ يُولَدْ", "نہ اس نے کسی کو جنا اور نہ وہ جنا گیا", "He neither begets nor is born,"),
        QuranAyahItem(4, 112, "Al-Ikhlas", "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "اور کوئی اس کا ہمسر نہیں", "Nor is there to Him any equivalent.")
    ),
    113 to listOf(
        QuranAyahItem(1, 113, "Al-Falaq", "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "کہہ دو کہ میں صبح کے پروردگار کی پناہ مانگتا ہوں", "Say, I seek refuge in the Lord of daybreak"),
        QuranAyahItem(2, 113, "Al-Falaq", "مِن شَرِّ مَا خَلَقَ", "ہر چیز کی برائی سے جو اس نے پیدا کی", "From the evil of that which He created"),
        QuranAyahItem(3, 113, "Al-Falaq", "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "اور شب تاریک کی برائی سے جب اس کا اندھیرا چھا جائے", "And from the evil of darkness when it settles"),
        QuranAyahItem(4, 113, "Al-Falaq", "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "اور گرہوں میں پھونکنے والیوں کی برائی سے", "And from the evil of the blowers in knots"),
        QuranAyahItem(5, 113, "Al-Falaq", "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "اور حسد کرنے والے کی برائی سے جب وہ حسد کرے", "And from the evil of an envier when he envies.")
    ),
    114 to listOf(
        QuranAyahItem(1, 114, "An-Nas", "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "کہہ دو کہ میں لوگوں کے پروردگار کی پناہ مانگتا ہوں", "Say, I seek refuge in the Lord of mankind,"),
        QuranAyahItem(2, 114, "An-Nas", "مَلِكِ النَّاسِ", "لوگوں کے بادشاہ کی", "The Sovereign of mankind,"),
        QuranAyahItem(3, 114, "An-Nas", "إِلَٰهِ النَّاسِ", "لوگوں کے معبود کی", "The God of mankind,"),
        QuranAyahItem(4, 114, "An-Nas", "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "وسوسہ ڈالنے والے پیچھے ہٹ جانے والے کے شر سے", "From the evil of the retreating whisperer,"),
        QuranAyahItem(5, 114, "An-Nas", "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "جو لوگوں کے دلوں میں وسوسے ڈالتا ہے", "Who whispers evil into the breasts of mankind,"),
        QuranAyahItem(6, 114, "An-Nas", "مِنَ الْجِنَّةِ وَالنَّاسِ", "خواہ وہ جنات میں سے ہو یا انسانوں میں سے", "From among the jinn and mankind.")
    )
)
