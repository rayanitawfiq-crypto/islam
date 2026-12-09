package com.example.domain.quran

data class SurahMeta(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val ayahCount: Int,
    val startPage: Int
)

data class JuzMeta(
    val number: Int,
    val startPage: Int
)

data class QuranReciter(
    val id: String,
    val name: String,
    val arabicName: String,
    val shortName: String,
    val everyAyahFolder: String,
    val licenseNote: String
)

enum class QuranRepeatMode { OFF, AYAH, PAGE }

object QuranMetadata {

    val reciters: List<QuranReciter> = listOf(
        QuranReciter(
            id = "alafasy",
            name = "Mishary Rashid Alafasy",
            arabicName = "الشيخ مشاري راشد العفاسي",
            shortName = "العفاسي",
            everyAyahFolder = "Alafasy_128kbps",
            licenseNote = "EveryAyah.com / Islamic Network public recitation archive"
        ),
        QuranReciter(
            id = "muaiqly",
            name = "Maher Al-Muaiqly",
            arabicName = "الشيخ ماهر المعيقلي",
            shortName = "المعيقلي",
            everyAyahFolder = "MaherAlMuaiqly128kbps",
            licenseNote = "EveryAyah.com public recitation archive"
        ),
        QuranReciter(
            id = "sudais",
            name = "Abdurrahman As-Sudais",
            arabicName = "الشيخ عبد الرحمن السديس",
            shortName = "السديس",
            everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
            licenseNote = "EveryAyah.com public recitation archive"
        )
    )

    fun reciterById(id: String): QuranReciter =
        reciters.firstOrNull { it.id == id } ?: reciters.first()

    val juzList: List<JuzMeta> = listOf(
        JuzMeta(1, 1), JuzMeta(2, 22), JuzMeta(3, 42), JuzMeta(4, 62), JuzMeta(5, 82),
        JuzMeta(6, 102), JuzMeta(7, 121), JuzMeta(8, 142), JuzMeta(9, 162), JuzMeta(10, 182),
        JuzMeta(11, 201), JuzMeta(12, 222), JuzMeta(13, 242), JuzMeta(14, 262), JuzMeta(15, 282),
        JuzMeta(16, 302), JuzMeta(17, 322), JuzMeta(18, 342), JuzMeta(19, 362), JuzMeta(20, 382),
        JuzMeta(21, 402), JuzMeta(22, 422), JuzMeta(23, 442), JuzMeta(24, 462), JuzMeta(25, 482),
        JuzMeta(26, 502), JuzMeta(27, 522), JuzMeta(28, 542), JuzMeta(29, 562), JuzMeta(30, 582)
    )

    // Standard 15-line Madani Mushaf (604 pages) surah index
    val surahs: List<SurahMeta> = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatihah", 7, 1),
        SurahMeta(2, "البقرة", "Al-Baqarah", 286, 2),
        SurahMeta(3, "آل عمران", "Ali 'Imran", 200, 50),
        SurahMeta(4, "النساء", "An-Nisa", 176, 77),
        SurahMeta(5, "المائدة", "Al-Ma'idah", 120, 106),
        SurahMeta(6, "الأنعام", "Al-An'am", 165, 128),
        SurahMeta(7, "الأعراف", "Al-A'raf", 206, 151),
        SurahMeta(8, "الأنفال", "Al-Anfal", 75, 177),
        SurahMeta(9, "التوبة", "At-Tawbah", 129, 187),
        SurahMeta(10, "يونس", "Yunus", 109, 208),
        SurahMeta(11, "هود", "Hud", 123, 221),
        SurahMeta(12, "يوسف", "Yusuf", 111, 235),
        SurahMeta(13, "الرعد", "Ar-Ra'd", 43, 249),
        SurahMeta(14, "إبراهيم", "Ibrahim", 52, 255),
        SurahMeta(15, "الحجر", "Al-Hijr", 99, 262),
        SurahMeta(16, "النحل", "An-Nahl", 128, 267),
        SurahMeta(17, "الإسراء", "Al-Isra", 111, 282),
        SurahMeta(18, "الكهف", "Al-Kahf", 110, 293),
        SurahMeta(19, "مريم", "Maryam", 98, 305),
        SurahMeta(20, "طه", "Taha", 135, 312),
        SurahMeta(21, "الأنبياء", "Al-Anbya", 112, 322),
        SurahMeta(22, "الحج", "Al-Hajj", 78, 332),
        SurahMeta(23, "المؤمنون", "Al-Mu'minun", 118, 342),
        SurahMeta(24, "النور", "An-Nur", 64, 350),
        SurahMeta(25, "الفرقان", "Al-Furqan", 77, 359),
        SurahMeta(26, "الشعراء", "Ash-Shu'ara", 227, 367),
        SurahMeta(27, "النمل", "An-Naml", 93, 377),
        SurahMeta(28, "القصص", "Al-Qasas", 88, 385),
        SurahMeta(29, "العنكبوت", "Al-'Ankabut", 69, 396),
        SurahMeta(30, "الروم", "Ar-Rum", 60, 404),
        SurahMeta(31, "لقمان", "Luqman", 34, 411),
        SurahMeta(32, "السجدة", "As-Sajdah", 30, 415),
        SurahMeta(33, "الأحزاب", "Al-Ahzab", 73, 418),
        SurahMeta(34, "سبإ", "Saba", 54, 428),
        SurahMeta(35, "فاطر", "Fatir", 45, 434),
        SurahMeta(36, "يس", "Ya-Sin", 83, 440),
        SurahMeta(37, "الصافات", "As-Saffat", 182, 446),
        SurahMeta(38, "ص", "Sad", 88, 453),
        SurahMeta(39, "الزمر", "Az-Zumar", 75, 458),
        SurahMeta(40, "غافر", "Ghafir", 85, 467),
        SurahMeta(41, "فصلت", "Fussilat", 54, 477),
        SurahMeta(42, "الشورى", "Ash-Shuraa", 53, 483),
        SurahMeta(43, "الزخرف", "Az-Zukhruf", 89, 489),
        SurahMeta(44, "الدخان", "Ad-Dukhan", 59, 496),
        SurahMeta(45, "الجاثية", "Al-Jathiyah", 37, 499),
        SurahMeta(46, "الأحقاف", "Al-Ahqaf", 35, 502),
        SurahMeta(47, "محمد", "Muhammad", 38, 507),
        SurahMeta(48, "الفتح", "Al-Fath", 29, 511),
        SurahMeta(49, "الحجرات", "Al-Hujurat", 18, 515),
        SurahMeta(50, "ق", "Qaf", 45, 518),
        SurahMeta(51, "الذاريات", "Adh-Dhariyat", 60, 520),
        SurahMeta(52, "الطور", "At-Tur", 49, 523),
        SurahMeta(53, "النجم", "An-Najm", 62, 526),
        SurahMeta(54, "القمر", "Al-Qamar", 55, 528),
        SurahMeta(55, "الرحمن", "Ar-Rahman", 78, 531),
        SurahMeta(56, "الواقعة", "Al-Waqi'ah", 96, 534),
        SurahMeta(57, "الحديد", "Al-Hadid", 29, 537),
        SurahMeta(58, "المجادلة", "Al-Mujadila", 22, 542),
        SurahMeta(59, "الحشر", "Al-Hashr", 24, 545),
        SurahMeta(60, "الممتحنة", "Al-Mumtahanah", 13, 549),
        SurahMeta(61, "الصف", "As-Saf", 14, 551),
        SurahMeta(62, "الجمعة", "Al-Jumu'ah", 11, 553),
        SurahMeta(63, "المنافقون", "Al-Munafiqun", 11, 554),
        SurahMeta(64, "التغابن", "At-Taghabun", 18, 556),
        SurahMeta(65, "الطلاق", "At-Talaq", 12, 558),
        SurahMeta(66, "التحريم", "At-Tahrim", 12, 560),
        SurahMeta(67, "الملك", "Al-Mulk", 30, 562),
        SurahMeta(68, "القلم", "Al-Qalam", 52, 564),
        SurahMeta(69, "الحاقة", "Al-Haqqah", 52, 566),
        SurahMeta(70, "المعارج", "Al-Ma'arij", 44, 568),
        SurahMeta(71, "نوح", "Nuh", 28, 570),
        SurahMeta(72, "الجن", "Al-Jinn", 28, 572),
        SurahMeta(73, "المزمل", "Al-Muzzammil", 20, 574),
        SurahMeta(74, "المدثر", "Al-Muddaththir", 56, 575),
        SurahMeta(75, "القيامة", "Al-Qiyamah", 40, 577),
        SurahMeta(76, "الإنسان", "Al-Insan", 31, 578),
        SurahMeta(77, "المرسلات", "Al-Mursalat", 50, 580),
        SurahMeta(78, "النبإ", "An-Naba", 40, 582),
        SurahMeta(79, "النازعات", "An-Nazi'at", 46, 583),
        SurahMeta(80, "عبس", "'Abasa", 42, 585),
        SurahMeta(81, "التكوير", "At-Takwir", 29, 586),
        SurahMeta(82, "الانفطار", "Al-Infitar", 19, 587),
        SurahMeta(83, "المطففين", "Al-Mutaffifin", 36, 587),
        SurahMeta(84, "الانشقاق", "Al-Inshiqaq", 25, 589),
        SurahMeta(85, "البروج", "Al-Buruj", 22, 590),
        SurahMeta(86, "الطارق", "At-Tariq", 17, 591),
        SurahMeta(87, "الأعلى", "Al-A'la", 19, 591),
        SurahMeta(88, "الغاشية", "Al-Ghashiyah", 26, 592),
        SurahMeta(89, "الفجر", "Al-Fajr", 30, 593),
        SurahMeta(90, "البلد", "Al-Balad", 20, 594),
        SurahMeta(91, "الشمس", "Ash-Shams", 15, 595),
        SurahMeta(92, "الليل", "Al-Layl", 21, 595),
        SurahMeta(93, "الضحى", "Ad-Duhaa", 11, 596),
        SurahMeta(94, "الشرح", "Ash-Sharh", 8, 596),
        SurahMeta(95, "التين", "At-Tin", 8, 597),
        SurahMeta(96, "العلق", "Al-'Alaq", 19, 597),
        SurahMeta(97, "القدر", "Al-Qadr", 5, 598),
        SurahMeta(98, "البينة", "Al-Bayyinah", 8, 598),
        SurahMeta(99, "الزلزلة", "Az-Zalzalah", 8, 599),
        SurahMeta(100, "العاديات", "Al-'Adiyat", 11, 599),
        SurahMeta(101, "القارعة", "Al-Qari'ah", 11, 600),
        SurahMeta(102, "التكاثر", "At-Takathur", 8, 600),
        SurahMeta(103, "العصر", "Al-'Asr", 3, 601),
        SurahMeta(104, "الهمزة", "Al-Humazah", 9, 601),
        SurahMeta(105, "الفيل", "Al-Fil", 5, 601),
        SurahMeta(106, "قريش", "Quraysh", 4, 602),
        SurahMeta(107, "الماعون", "Al-Ma'un", 7, 602),
        SurahMeta(108, "الكوثر", "Al-Kawthar", 3, 602),
        SurahMeta(109, "الكافرون", "Al-Kafirun", 6, 603),
        SurahMeta(110, "النصر", "An-Nasr", 3, 603),
        SurahMeta(111, "المسد", "Al-Masad", 5, 603),
        SurahMeta(112, "الإخلاص", "Al-Ikhlas", 4, 604),
        SurahMeta(113, "الفلق", "Al-Falaq", 5, 604),
        SurahMeta(114, "الناس", "An-Nas", 6, 604)
    )

    fun surahByNumber(number: Int): SurahMeta? = surahs.getOrNull(number - 1)

    fun primarySurahForPage(page: Int): SurahMeta {
        return surahs.lastOrNull { it.startPage <= page } ?: surahs.first()
    }

    fun juzForPage(page: Int): Int {
        return juzList.lastOrNull { it.startPage <= page }?.number ?: 1
    }
}
