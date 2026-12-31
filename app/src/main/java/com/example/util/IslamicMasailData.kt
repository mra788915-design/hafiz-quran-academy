package com.example.util

data class MasailEntry(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val summaryUr: String,
    val summaryEn: String,
    val arabicRef: String = "",
    val sourceRef: String = ""
)

data class MasailCategory(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val subtitleEn: String,
    val accentHex: Long,
    val accentEndHex: Long,
    val iconKey: String,
    val items: List<MasailEntry>
)

object IslamicMasailRepository {
    val CATEGORIES: List<MasailCategory> = listOf(
        MasailCategory(
            id = "emaan",
            titleEn = "Emaan Ka Bayan",
            titleUr = "ایمان کا بیان",
            subtitleEn = "Beliefs, Kalimas & Pillars of Islam",
            accentHex = 0xFF062C30,
            accentEndHex = 0xFF0E5352,
            iconKey = "allah",
            items = listOf(
                MasailEntry(
                    id = "em_1",
                    titleEn = "Emaan-e-Mufassal (Seven Articles of Faith)",
                    titleUr = "ایمانِ مفصل کے سات ارکان",
                    summaryUr = "اللہ تعالیٰ، فرشتوں، آسمانی کتابوں، رسولوں، آخرت کے دن، اچھی و بری تقدیر اور مرنے کے بعد دوبارہ اٹھائے جانے پر دل سے ایمان لانا اور زبان سے اقرار کرنا فرض ہے۔",
                    summaryEn = "Belief in Allah, Angels, Divine Books, Messengers, the Last Day, Divine Decree (good and bad), and Resurrection after death.",
                    arabicRef = "آمَنْتُ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ وَالْيَوْمِ الْآخِرِ وَالْقَدْرِ خَيْرِهِ وَشَرِّهِ مِنَ اللَّهِ تَعَالَى وَالْبَعْثِ بَعْدَ الْمَوْتِ",
                    sourceRef = "صحیح مسلم"
                ),
                MasailEntry(
                    id = "em_2",
                    titleEn = "Five Pillars of Islam",
                    titleUr = "اسلام کے پانچ بنیادی ستون",
                    summaryUr = "توحید و رسالت کی گواہی، پنجگانہ نماز، زکوٰۃ ادا کرنا، رمضان کے روزے رکھنا اور استطاعت ہونے پر بیت اللہ کا حج کرنا اسلام کے پانچ ستون ہیں۔",
                    summaryEn = "Shahadah, Salah (5 daily prayers), Zakat, Sawm (fasting in Ramadan), and Hajj once in a lifetime if able.",
                    sourceRef = "صحیح البخاری 8"
                ),
                MasailEntry(
                    id = "em_3",
                    titleEn = "Khatm-e-Nubuwwat (Finality of Prophethood)",
                    titleUr = "عقیدۂ ختمِ نبوت",
                    summaryUr = "حضرت محمد مصطفیٰ ﷺ اللہ تعالیٰ کے آخری نبی اور رسول ہیں، آپ ﷺ کے بعد قیامت تک کوئی نیا نبی نہیں آئے گا۔",
                    summaryEn = "Prophet Muhammad (peace be upon him) is the final Messenger of Allah; no prophet will come after him.",
                    arabicRef = "مَا كَانَ مُحَمَّدٌ أَبَا أَحَدٍ مِّن رِّجَالِكُمْ وَلَٰكِن رَّسُولَ اللَّهِ وَخَاتَمَ النَّبِيِّينَ",
                    sourceRef = "القرآن 33:40"
                )
            )
        ),
        MasailCategory(
            id = "wuzu",
            titleEn = "Wuzu Ka Tariqa",
            titleUr = "وضو کا مکمل طریقہ",
            subtitleEn = "Faraiz, Sunnahs & Breakers of Wuzu",
            accentHex = 0xFF0A665C,
            accentEndHex = 0xFF139A8A,
            iconKey = "water",
            items = listOf(
                MasailEntry(
                    id = "wz_1",
                    titleEn = "Four Faraiz (Obligatory Acts) of Wuzu",
                    titleUr = "وضو کے چار فرائض",
                    summaryUr = "۱۔ پورا چہرہ دھونا، ۲۔ دونوں ہاتھ کہنیوں سمیت دھونا، ۳۔ چوتھائی سر کا مسح کرنا، ۴۔ دونوں پاؤں ٹخنوں سمیت دھونا۔ ان میں سے کوئی ایک رہ جائے تو وضو نہیں ہوگا۔",
                    summaryEn = "1) Wash entire face, 2) Wash both arms including elbows, 3) Wipe one-fourth of the head, 4) Wash both feet including ankles.",
                    arabicRef = "يَا أَيُّهَا الَّذِينَ آمَنُوا إِذَا قُمْتُمْ إِلَى الصَّلَاةِ فَاغْسِلُوا وُجُوهَكُمْ وَأَيْدِيَكُمْ إِلَى الْمَرَافِقِ",
                    sourceRef = "القرآن 5:6"
                ),
                MasailEntry(
                    id = "wz_2",
                    titleEn = "Key Sunnahs of Wuzu",
                    titleUr = "وضو کی اہم سنتیں",
                    summaryUr = "نیت کرنا، بسم اللہ پڑھنا، تین بار گٹوں تک ہاتھ دھونا، مسواک کرنا، تین بار کلی کرنا، ناک میں پانی چڑھانا، داڑھی اور انگلیوں کا خلال کرنا اور ترتیب سے وضو کرنا۔",
                    summaryEn = "Making intention, saying Bismillah, washing hands to wrists 3×, Miswak, rinsing mouth & nose 3×, wiping whole head & ears, and following sequence.",
                    sourceRef = "صحیح مسلم"
                ),
                MasailEntry(
                    id = "wz_3",
                    titleEn = "What Breaks Wuzu (Nawaqis-e-Wuzu)",
                    titleUr = "وضو توڑنے والی چیزیں",
                    summaryUr = "پیشاب پاخانہ یا ہوا خارج ہونا، بدن سے بہنے والا خون یا پیپ نکلنا، منہ بھر کر قے آنا، سہارا لگا کر یا لیٹ کر سو جانا، بے ہوش ہونا یا نماز میں قہقہہ مار کر ہنسنا۔",
                    summaryEn = "Natural discharge, flowing blood/pus, mouthful vomiting, deep sleep leaning/lying down, fainting, or laughing aloud during Salah."
                )
            )
        ),
        MasailCategory(
            id = "ghusl",
            titleEn = "Ghusl Ka Tariqa",
            titleUr = "غسل کا مکمل طریقہ",
            subtitleEn = "3 Faraiz & Sunnah Method of Ghusl",
            accentHex = 0xFF15803D,
            accentEndHex = 0xFF22A957,
            iconKey = "shower",
            items = listOf(
                MasailEntry(
                    id = "gh_1",
                    titleEn = "Three Faraiz of Ghusl",
                    titleUr = "غسل کے تین فرائض",
                    summaryUr = "۱۔ اس طرح کلی کرنا کہ سارے منہ میں پانی پہنچ جائے، ۲۔ ناک کے نرم حصے تک پانی پہنچانا، ۳۔ پورے بدن پر اس طرح پانی بہانا کہ ایک بال کے برابر جگہ بھی خشک نہ رہے۔",
                    summaryEn = "1) Rinse the mouth thoroughly, 2) Rinse inside the nostrils up to the soft bone, 3) Pour water over the entire body leaving no spot dry."
                ),
                MasailEntry(
                    id = "gh_2",
                    titleEn = "Sunnah Method of Performing Ghusl",
                    titleUr = "غسل کا مسنون طریقہ",
                    summaryUr = "نیت کر کے دونوں ہاتھ گٹوں تک دھونا، نجاست دھونا، وضو کرنا، پھر تین مرتبہ سر پر پانی بہانا، پھر دائیں کندھے اور پھر بائیں کندھے پر پانی بہا کر سارا جسم دھونا۔",
                    summaryEn = "Wash hands, clean impurities, perform Wuzu, pour water thrice over head, then right shoulder, then left shoulder covering the whole body.",
                    sourceRef = "صحیح البخاری 248"
                )
            )
        ),
        MasailCategory(
            id = "tayammum",
            titleEn = "Tayammum Ka Tariqa",
            titleUr = "تیمم کا طریقہ",
            subtitleEn = "Dry Purification When Water Is Unavailable",
            accentHex = 0xFF8C5A16,
            accentEndHex = 0xFFC78424,
            iconKey = "sparkles",
            items = listOf(
                MasailEntry(
                    id = "ty_1",
                    titleEn = "When Tayammum Is Permitted",
                    titleUr = "تیمم کب جائز ہوتا ہے؟",
                    summaryUr = "جب پانی میسر نہ ہو یا بیماری کی وجہ سے پانی کا استعمال نقصان دہ ہو تو پاک مٹی یا مٹی کی جنس (مثلاً پتھر، اینٹ) سے تیمم جائز ہے۔",
                    summaryEn = "Permitted when water is unavailable or using water poses genuine medical harm, using clean earth/stone.",
                    sourceRef = "القرآن 4:43"
                ),
                MasailEntry(
                    id = "ty_2",
                    titleEn = "Three Faraiz of Tayammum",
                    titleUr = "تیمم کے تین فرائض",
                    summaryUr = "۱۔ طہارت کی نیت کرنا، ۲۔ پاک مٹی پر ہاتھ مار کر پورے چہرے پر پھیرنا، ۳۔ دوبارہ ہاتھ مار کر دونوں ہاتھوں پر کہنیوں سمیت پھیرنا۔",
                    summaryEn = "1) Intention of purification, 2) Strike clean earth and wipe entire face, 3) Strike again and wipe both arms including elbows."
                )
            )
        ),
        MasailCategory(
            id = "namaz",
            titleEn = "Namaz Ka Tariqa",
            titleUr = "نماز کے مسائل و طریقہ",
            subtitleEn = "Shara'it, Faraiz, Wajibat & Sajda Sahw",
            accentHex = 0xFF0B3B4B,
            accentEndHex = 0xFF156178,
            iconKey = "mosque",
            items = listOf(
                MasailEntry(
                    id = "nm_1",
                    titleEn = "Six Conditions (Shara'it) Before Namaz",
                    titleUr = "نماز کی چھ شرائط",
                    summaryUr = "۱۔ بدن کا پاک ہونا، ۲۔ کپڑوں کا پاک ہونا، ۳۔ جگہ کا پاک ہونا، ۴۔ ستر ڈھانپنا، ۵۔ نماز کا وقت ہونا، ۶۔ قبلہ رخ ہونا۔",
                    summaryEn = "Pure body, clean clothes, clean prayer spot, covering Awrah, prayer time entered, and facing the Qibla."
                ),
                MasailEntry(
                    id = "nm_2",
                    titleEn = "Sajda-e-Sahw (Prostration of Forgetfulness)",
                    titleUr = "سجدۂ سہو کب واجب ہوتا ہے؟",
                    summaryUr = "اگر نماز میں کوئی واجب بھول کر چھوٹ جائے یا فرض/واجب میں تاخیر ہو جائے تو آخری قعدہ میں التحیات کے بعد دائیں طرف سلام پھیر کر دو سجدے کریں، پھر التحیات، درود اور دعا پڑھ کر سلام پھیریں۔",
                    summaryEn = "If a Wajib act is missed forgetfully: after Tashahhud in final sitting, give Salam to the right, perform 2 Sajdahs, then complete Tashahhud, Durood, Dua, and Salam."
                ),
                MasailEntry(
                    id = "nm_3",
                    titleEn = "Qasr Namaz for Travelers (Musafir)",
                    titleUr = "مسافر کی قصر نماز کا حکم",
                    summaryUr = "شرعی سفر (تقریباً 77.2 کلومیٹر / 48 میل) پر روانہ ہونے والے مسافر پر چار رکعت والی فرض نماز (ظہر، عصر، عشاء) دو رکعت پڑھنا لازم ہے، جبکہ فجر اور مغرب پوری پڑھی جائیں گی۔",
                    summaryEn = "A traveler (~77 km+ journey) shortens 4-rak'ah Fard prayers (Dhuhr, Asr, Isha) to 2 rak'ahs; Fajr (2) and Maghrib (3) remain unchanged."
                )
            )
        ),
        MasailCategory(
            id = "roza",
            titleEn = "Roza & Ramadan",
            titleUr = "روزہ اور رمضان کے مسائل",
            subtitleEn = "Suhoor, Iftar, Fidyah & Invalidators",
            accentHex = 0xFF5B2C6F,
            accentEndHex = 0xFF884EA0,
            iconKey = "moon",
            items = listOf(
                MasailEntry(
                    id = "rz_1",
                    titleEn = "Eating or Drinking Forgetfully",
                    titleUr = "بھول کر کھانے پینے کا حکم",
                    summaryUr = "اگر روزے کی حالت میں بالکل بھول کر کچھ کھا یا پی لیا جائے تو روزہ نہیں ٹوٹتا؛ یاد آتے ہی فوراً رک جائیں اور روزہ پورا کریں۔",
                    summaryEn = "Eating or drinking purely out of forgetfulness does NOT break the fast. Stop immediately upon remembering and continue.",
                    sourceRef = "صحیح البخاری 1933"
                ),
                MasailEntry(
                    id = "rz_2",
                    titleEn = "Suhoor & Iftar Dua",
                    titleUr = "سحری اور افطاری کی مسنون دعا",
                    summaryUr = "افطاری کے وقت یہ مسنون دعا پڑھیں اور وقت ہونے میں جلدی نہ کریں، بلکہ غروبِ آفتاب کے یقین پر افطار کریں۔",
                    summaryEn = "Break the fast promptly once sunset is confirmed and recite the prophetic supplication.",
                    arabicRef = "اللَّهُمَّ إِنِّي لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَيْكَ تَوَكَّلْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
                    sourceRef = "سنن ابی داؤد"
                )
            )
        ),
        MasailCategory(
            id = "zakat",
            titleEn = "Zakat & Sadqa",
            titleUr = "زکوٰۃ اور صدقہ کے مسائل",
            subtitleEn = "Nisab, 2.5% Calculation & Eligible Recipients",
            accentHex = 0xFF0E6478,
            accentEndHex = 0xFF1491AB,
            iconKey = "heart",
            items = listOf(
                MasailEntry(
                    id = "zk_1",
                    titleEn = "Who Must Pay Zakat (Nisab & Rate)",
                    titleUr = "زکوٰۃ کا نصاب اور شرح",
                    summaryUr = "ساڑھے 52 تولہ چاندی یا ساڑھے 7 تولہ سونے کی مالیت (یا تجارتی مال/نقدی) پر پورا قمری سال گزر جائے تو کل مال کا اڑھائی فیصد (2.5%) زکوٰۃ ادا کرنا فرض ہے۔",
                    summaryEn = "2.5% annually on qualifying wealth (cash, gold, silver, trade assets) held above Nisab for one lunar year."
                ),
                MasailEntry(
                    id = "zk_2",
                    titleEn = "Eight Eligible Categories (Masarif-e-Zakat)",
                    titleUr = "مصارفِ زکوٰۃ (کن کو دی جا سکتی ہے؟)",
                    summaryUr = "فقراء، مساکین، عاملین، تالیفِ قلب، غلام آزاد کرنے، قرض داروں، فی سبیل اللہ اور مسافروں کو زکوٰۃ دی جا سکتی ہے۔ والدین، اولاد اور میاں بیوی کو زکوٰۃ نہیں دی جا سکتی۔",
                    summaryEn = "Zakat goes to the 8 categories mentioned in Surah At-Tawbah 9:60; it cannot be given to one's parents, children, or spouse.",
                    sourceRef = "القرآن 9:60"
                )
            )
        ),
        MasailCategory(
            id = "hajj",
            titleEn = "Hajj & Umrah",
            titleUr = "حج و عمرہ کے مسائل",
            subtitleEn = "Ihram, Tawaf, Sa'i & Faraiz",
            accentHex = 0xFF7D6608,
            accentEndHex = 0xFFB7950B,
            iconKey = "kaaba",
            items = listOf(
                MasailEntry(
                    id = "hj_1",
                    titleEn = "Three Faraiz of Hajj",
                    titleUr = "حج کے تین فرائض",
                    summaryUr = "۱۔ احرام باندھنا، ۲۔ وقوفِ عرفہ (9 ذوالحجہ)، ۳۔ طوافِ زیارت کرنا۔ وقوفِ عرفہ کے بغیر حج نہیں ہوتا۔",
                    summaryEn = "1) Ihram, 2) Standing at Arafat on 9th Dhul-Hijjah, 3) Tawaf-uz-Ziyarah."
                ),
                MasailEntry(
                    id = "hj_2",
                    titleEn = "Umrah Rituals",
                    titleUr = "عمرہ کا مختصر طریقہ",
                    summaryUr = "میقات سے احرام باندھ کر تلبیہ پڑھیں، کعبۃ اللہ کے سات چکر (طواف) کریں، صفا و مروہ کی سعی کریں اور حلق یا قصر (بال کٹوائیں) کروائیں۔",
                    summaryEn = "Enter Ihram at Miqat with Talbiyah, perform 7 rounds of Tawaf, Sa'i between Safa & Marwah, and shave/trim hair."
                )
            )
        ),
        MasailCategory(
            id = "nikah",
            titleEn = "Nikah & Family Rights",
            titleUr = "نکاح و حقوق العباد",
            subtitleEn = "Marriage Sunnahs, Parents & Neighbor Rights",
            accentHex = 0xFF9A3412,
            accentEndHex = 0xFFC2410C,
            iconKey = "family",
            items = listOf(
                MasailEntry(
                    id = "nk_1",
                    titleEn = "Simplicity in Nikah",
                    titleUr = "نکاح کو آسان بنانا",
                    summaryUr = "نکاح کے لیے ایجاب و قبول اور دو عاقل بالغ مسلمان مرد گواہ (یا ایک مرد دو عورتیں) اور مہر لازم ہے۔ سادگی اور فضول خرچی سے بچنا سنت ہے۔",
                    summaryEn = "Nikah requires offer & acceptance (Ijab-o-Qubool), valid witnesses, and Mahr; simplicity is a cherished Sunnah."
                ),
                MasailEntry(
                    id = "nk_2",
                    titleEn = "Rights of Parents (Walidain)",
                    titleUr = "والدین کی خدمت و اطاعت",
                    summaryUr = "قرآن مجید میں اللہ کی عبادت کے فوراً بعد والدین کے ساتھ احسان کا حکم دیا گیا ہے؛ ان کے آگے اُف تک کہنا منع ہے۔",
                    summaryEn = "Kindness and respect to parents is commanded right after worship of Allah in the Quran.",
                    arabicRef = "فَلَا تَقُل لَّهُمَا أُفٍّ وَلَا تَنْهَرْهُمَا وَقُل لَّهُمَا قَوْلًا كَرِيمًا",
                    sourceRef = "القرآن 17:23"
                )
            )
        ),
        MasailCategory(
            id = "janaza",
            titleEn = "Namaz-e-Janaza",
            titleUr = "نمازِ جنازہ و دعا",
            subtitleEn = "Takbeers, Method & Funeral Supplications",
            accentHex = 0xFF334155,
            accentEndHex = 0xFF475569,
            iconKey = "star",
            items = listOf(
                MasailEntry(
                    id = "jn_1",
                    titleEn = "Four Takbeers of Janaza Prayer",
                    titleUr = "نمازِ جنازہ کی چار تکبیریں",
                    summaryUr = "پہلی تکبیر کے بعد ثناء پڑھیں، دوسری کے بعد درودِ ابراہیمی، تیسری کے بعد جنازے کی مسنون دعا، اور چوتھی تکبیر کے بعد دونوں طرف سلام پھیر دیں۔",
                    summaryEn = "After 1st Takbeer: Sana; after 2nd: Durood-e-Ibrahim; after 3rd: Janaza Dua; after 4th: Salam to both sides."
                ),
                MasailEntry(
                    id = "jn_2",
                    titleEn = "Dua for Adult Funeral",
                    titleUr = "بالغ میت کی دعا",
                    summaryUr = "بالغ مرد یا عورت کی نمازِ جنازہ میں تیسری تکبیر کے بعد یہ دعا پڑھنا مسنون ہے۔",
                    summaryEn = "Recite after the 3rd Takbeer for an adult deceased.",
                    arabicRef = "اللَّهُمَّ اغْفِرْ لِحَيِّنَا وَمَيِّتِنَا وَشَاهِدِنَا وَغَائِبِنَا وَصَغِيرِنَا وَكَبِيرِنَا وَذَكَرِنَا وَأُنْثَانَا",
                    sourceRef = "سنن الترمذی"
                )
            )
        ),
        MasailCategory(
            id = "rozmarra",
            titleEn = "Rozmarra Masail",
            titleUr = "روزمرہ فقہی مسائل",
            subtitleEn = "Everyday Questions & Practical Guidance",
            accentHex = 0xFF1E3A8A,
            accentEndHex = 0xFF2563EB,
            iconKey = "qa",
            items = listOf(
                MasailEntry(
                    id = "rm_1",
                    titleEn = "Saying Salam & Replying",
                    titleUr = "سلام کرنے اور جواب دینے کا حکم",
                    summaryUr = "سلام کرنا سنتِ مؤکدہ ہے اور اس کا جواب دینا واجب ہے۔ پورا سلام کہنے (السلام علیکم ورحمۃ اللہ وبرکاتہ) سے 30 نیکیاں ملتی ہیں۔",
                    summaryEn = "Initiating Salam is emphasized Sunnah; replying is Wajib. The full greeting earns 30 rewards."
                ),
                MasailEntry(
                    id = "rm_2",
                    titleEn = "Honesty in Business & Promises",
                    titleUr = "کاروبار میں سچائی اور وعدہ وفا",
                    summaryUr = "ناپ تول میں کمی کرنا، عیب چھپا کر چیز بیچنا اور وعدہ خلافی کرنا سخت گناہ ہے؛ سچا اور دیانتدار تاجر قیامت کے دن انبیاء و صدیقین کے ساتھ ہوگا۔",
                    summaryEn = "Hiding defects or cheating in weights is strictly prohibited; an honest merchant is honored on Judgment Day.",
                    sourceRef = "جامع الترمذی 1209"
                )
            )
        ),
        MasailCategory(
            id = "halal",
            titleEn = "Halal & Haram",
            titleUr = "حلال و حرام کے اصول",
            subtitleEn = "Earning, Food Ethics & Avoiding Riba",
            accentHex = 0xFF065F46,
            accentEndHex = 0xFF059669,
            iconKey = "check",
            items = listOf(
                MasailEntry(
                    id = "hl_1",
                    titleEn = "Seeking Halal Livelihood",
                    titleUr = "کسبِ حلال کی فرضیت",
                    summaryUr = "دین کے بنیادی فرائض کے بعد رزقِ حلال کمانا بھی فرض ہے۔ حرام کمائی سے عبادات اور دعاؤں کی قبولیت متاثر ہوتی ہے۔",
                    summaryEn = "Earning a lawful livelihood is an obligation after essential acts of worship; it brings barakah and accepted prayers."
                ),
                MasailEntry(
                    id = "hl_2",
                    titleEn = "Prohibition of Interest (Riba)",
                    titleUr = "سود کی حرمت",
                    summaryUr = "قرآن و سنت میں سود کھانا، دینا، لکھنا اور اس پر گواہی دینا سب سخت حرام قرار دیا گیا ہے۔",
                    summaryEn = "Taking, giving, recording, or witnessing interest-based transactions is strictly forbidden.",
                    arabicRef = "وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا",
                    sourceRef = "القرآن 2:275"
                )
            )
        )
    )
}
