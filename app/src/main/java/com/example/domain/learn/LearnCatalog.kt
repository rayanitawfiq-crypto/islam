package com.example.domain.learn

data class ArabicLetterLesson(
    val id: String,
    val number: Int,
    val name: String,
    val isolated: String,
    val initial: String,
    val medial: String,
    val finalForm: String,
    val makhrajNote: String,
    val rawAudioName: String
)

data class HarakatMaddLesson(
    val id: String,
    val title: String,
    val symbol: String,
    val exampleArabic: String,
    val soundDescription: String
)

data class TajweedRuleLesson(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val lettersSummary: String,
    val ruleSummary: String
)

data class LearnQuizQuestion(
    val id: String,
    val prompt: String,
    val displayArabic: String,
    val options: List<String>,
    val correctIndex: Int
)

object LearnCatalog {
    val letters: List<ArabicLetterLesson> = listOf(
        ArabicLetterLesson("l_01", 1, "Alif", "ا", "ا", "ـا", "ـا", "Empty space of throat and mouth (long 'aa')", "learn_letter_01"),
        ArabicLetterLesson("l_02", 2, "Ba", "ب", "بـ", "ـبـ", "ـب", "Both lips pressed gently together", "learn_letter_02"),
        ArabicLetterLesson("l_03", 3, "Ta", "ت", "تـ", "ـتـ", "ـت", "Tip of tongue against upper front gum ridge", "learn_letter_03"),
        ArabicLetterLesson("l_04", 4, "Tha", "ث", "ثـ", "ـثـ", "ـث", "Tip of tongue touching edge of upper front teeth", "learn_letter_04"),
        ArabicLetterLesson("l_05", 5, "Jim", "ج", "جـ", "ـجـ", "ـج", "Middle of tongue against hard palate", "learn_letter_05"),
        ArabicLetterLesson("l_06", 6, "Ha", "ح", "حـ", "ـحـ", "ـح", "Middle throat, clear airy sound", "learn_letter_06"),
        ArabicLetterLesson("l_07", 7, "Kha", "خ", "خـ", "ـخـ", "ـخ", "Upper throat with gentle friction", "learn_letter_07"),
        ArabicLetterLesson("l_08", 8, "Dal", "د", "د", "ـد", "ـد", "Tip of tongue against upper gum ridge (non-connecting)", "learn_letter_08"),
        ArabicLetterLesson("l_09", 9, "Dhal", "ذ", "ذ", "ـذ", "ـذ", "Tip of tongue at edge of upper front teeth (voiced)", "learn_letter_09"),
        ArabicLetterLesson("l_10", 10, "Ra", "ر", "ر", "ـر", "ـر", "Tip of tongue lightly tapping upper palate", "learn_letter_10"),
        ArabicLetterLesson("l_11", 11, "Zay", "ز", "ز", "ـز", "ـز", "Tip of tongue behind lower teeth with buzz", "learn_letter_11"),
        ArabicLetterLesson("l_12", 12, "Sin", "س", "سـ", "ـسـ", "ـس", "Tip of tongue behind lower teeth, crisp 's'", "learn_letter_12"),
        ArabicLetterLesson("l_13", 13, "Shin", "ش", "شـ", "ـشـ", "ـش", "Middle of tongue near hard palate, 'sh'", "learn_letter_13"),
        ArabicLetterLesson("l_14", 14, "Sad", "ص", "صـ", "ـصـ", "ـص", "Heavy 's' with raised back of tongue", "learn_letter_14"),
        ArabicLetterLesson("l_15", 15, "Dad", "ض", "ضـ", "ـضـ", "ـض", "Side of tongue pressed against upper molars", "learn_letter_15"),
        ArabicLetterLesson("l_16", 16, "Ta (Heavy)", "ط", "طـ", "ـطـ", "ـط", "Heavy 't' with back of tongue elevated", "learn_letter_16"),
        ArabicLetterLesson("l_17", 17, "Za (Heavy)", "ظ", "ظـ", "ـظـ", "ـظ", "Heavy 'dh' at upper teeth edge", "learn_letter_17"),
        ArabicLetterLesson("l_18", 18, "'Ayn", "ع", "عـ", "ـعـ", "ـع", "Deep middle throat constriction", "learn_letter_18"),
        ArabicLetterLesson("l_19", 19, "Ghayn", "غ", "غـ", "ـغـ", "ـغ", "Upper throat voiced uvular sound", "learn_letter_19"),
        ArabicLetterLesson("l_20", 20, "Fa", "ف", "فـ", "ـفـ", "ـف", "Upper teeth lightly touching inside of lower lip", "learn_letter_20"),
        ArabicLetterLesson("l_21", 21, "Qaf", "ق", "قـ", "ـقـ", "ـق", "Deepest back of tongue against soft palate", "learn_letter_21"),
        ArabicLetterLesson("l_22", 22, "Kaf", "ك", "كـ", "ـكـ", "ـك", "Back of tongue forward of Qaf", "learn_letter_22"),
        ArabicLetterLesson("l_23", 23, "Lam", "ل", "لـ", "ـلـ", "ـل", "Front edge of tongue touching upper gums", "learn_letter_23"),
        ArabicLetterLesson("l_24", 24, "Mim", "م", "مـ", "ـمـ", "ـم", "Lips closed with nasal resonance", "learn_letter_24"),
        ArabicLetterLesson("l_25", 25, "Nun", "ن", "نـ", "ـنـ", "ـن", "Tongue tip on upper gums with nasal resonance", "learn_letter_25"),
        ArabicLetterLesson("l_26", 26, "Ha (Soft)", "ه", "هـ", "ـهـ", "ـه", "Deepest part of the throat", "learn_letter_26"),
        ArabicLetterLesson("l_27", 27, "Waw", "و", "و", "ـو", "ـو", "Rounding both lips", "learn_letter_27"),
        ArabicLetterLesson("l_28", 28, "Ya", "ي", "يـ", "ـيـ", "ـي", "Middle of tongue raised toward palate", "learn_letter_28")
    )

    val harakatMadd: List<HarakatMaddLesson> = listOf(
        HarakatMaddLesson("hm_1", "Fatha", "ـَ", "بَ", "Short 'a' vowel placed above the letter"),
        HarakatMaddLesson("hm_2", "Kasra", "ـِ", "بِ", "Short 'i' vowel placed below the letter"),
        HarakatMaddLesson("hm_3", "Damma", "ـُ", "بُ", "Short 'u' vowel placed above the letter"),
        HarakatMaddLesson("hm_4", "Tanween Fath", "ـً", "بًا", "Double Fatha producing '-an' ending"),
        HarakatMaddLesson("hm_5", "Tanween Kasr", "ـٍ", "بٍ", "Double Kasra producing '-in' ending"),
        HarakatMaddLesson("hm_6", "Tanween Damm", "ـٌ", "بٌ", "Double Damma producing '-un' ending"),
        HarakatMaddLesson("hm_7", "Sukun", "ـْ", "أَبْ", "Marks absence of vowel; consonant stops cleanly"),
        HarakatMaddLesson("hm_8", "Shadda", "ـّ", "رَبَّ", "Doubles the consonant (gemination: hold then release)"),
        HarakatMaddLesson("hm_9", "Madd Alif", "ـَا", "قَا", "Natural 2-count elongation after Fatha"),
        HarakatMaddLesson("hm_10", "Madd Ya", "ـِي", "قِي", "Natural 2-count elongation after Kasra"),
        HarakatMaddLesson("hm_11", "Madd Waw", "ـُو", "قُو", "Natural 2-count elongation after Damma")
    )

    val tajweedRules: List<TajweedRuleLesson> = listOf(
        TajweedRuleLesson(
            id = "tj_1",
            title = "Izhar Halqi (Clear Pronunciation)",
            arabicTitle = "الإظهار الحلقي",
            lettersSummary = "ء هـ ع ح غ خ",
            ruleSummary = "Pronounce Noon Sakinah (نْ) or Tanween clearly without extra nasalization before throat letters."
        ),
        TajweedRuleLesson(
            id = "tj_2",
            title = "Idgham (Merging)",
            arabicTitle = "الإدغام",
            lettersSummary = "ي ر م ل و ن (يَرْمَلُون)",
            ruleSummary = "Merge Noon Sakinah or Tanween into the following letter (with Ghunnah for ي ن م و, without Ghunnah for ل ر)."
        ),
        TajweedRuleLesson(
            id = "tj_3",
            title = "Iqlab (Conversion)",
            arabicTitle = "الإقلاب",
            lettersSummary = "ب",
            ruleSummary = "Convert Noon Sakinah or Tanween before Ba (ب) into a light hidden Meem with 2-count Ghunnah."
        ),
        TajweedRuleLesson(
            id = "tj_4",
            title = "Ikhfa Haqiqi (Concealment)",
            arabicTitle = "الإخفاء الحقيقي",
            lettersSummary = "Remaining 15 letters",
            ruleSummary = "Hold a light nasal Ghunnah (2 counts) between Izhar and Idgham without pressing the tongue tip."
        ),
        TajweedRuleLesson(
            id = "tj_5",
            title = "Qalqalah (Echoing Bounce)",
            arabicTitle = "القلقلة",
            lettersSummary = "ق ط ب ج د (قُطْبُ جَدّ)",
            ruleSummary = "When these 5 letters carry Sukun or stop at the end of an ayah, release with a crisp echo."
        ),
        TajweedRuleLesson(
            id = "tj_6",
            title = "Ghunnah (Nasal Resonance)",
            arabicTitle = "الغنة",
            lettersSummary = "نّ / مّ",
            ruleSummary = "Noon Mushaddadah and Meem Mushaddadah always carry a clear 2-count nasal hum."
        )
    )

    val totalLessonsCount: Int = letters.size + harakatMadd.size + tajweedRules.size

    fun generateQuiz(count: Int = 8): List<LearnQuizQuestion> {
        val letterQuestions = letters.shuffled().take(5).mapIndexed { idx, target ->
            val distractors = letters.filter { it.id != target.id }.shuffled().take(3)
            val all = (distractors + target).shuffled()
            val showMedial = idx % 2 == 1
            LearnQuizQuestion(
                id = "q_letter_$idx",
                prompt = if (showMedial) "Identify this medial letter form:" else "Identify this Arabic letter:",
                displayArabic = if (showMedial) target.medial else target.isolated,
                options = all.map { it.name },
                correctIndex = all.indexOfFirst { it.id == target.id }
            )
        }
        val harakatQuestions = harakatMadd.shuffled().take(3).mapIndexed { idx, target ->
            val distractors = harakatMadd.filter { it.id != target.id }.shuffled().take(3)
            val all = (distractors + target).shuffled()
            LearnQuizQuestion(
                id = "q_hm_$idx",
                prompt = "Which sign or Madd is shown?",
                displayArabic = target.exampleArabic,
                options = all.map { it.title },
                correctIndex = all.indexOfFirst { it.id == target.id }
            )
        }
        return (letterQuestions + harakatQuestions).shuffled().take(count)
    }
}
