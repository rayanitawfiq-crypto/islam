// Exact 1:1 port of Android LearnCatalog.kt (28 Letters, 11 Harakat/Madd, 6 Tajweed Rules, 8-Question Quiz)

export const LEARN_LETTERS = [
  { id: "l_01", number: 1, name: "Alif", isolated: "ا", initial: "ا", medial: "ـا", finalForm: "ـا", makhraj: "Empty space of throat and mouth (long 'aa')" },
  { id: "l_02", number: 2, name: "Ba", isolated: "ب", initial: "بـ", medial: "ـبـ", finalForm: "ـب", makhraj: "Both lips pressed gently together" },
  { id: "l_03", number: 3, name: "Ta", isolated: "ت", initial: "تـ", medial: "ـتـ", finalForm: "ـت", makhraj: "Tip of tongue against upper front gum ridge" },
  { id: "l_04", number: 4, name: "Tha", isolated: "ث", initial: "ثـ", medial: "ـثـ", finalForm: "ـث", makhraj: "Tip of tongue touching edge of upper front teeth" },
  { id: "l_05", number: 5, name: "Jim", isolated: "ج", initial: "جـ", medial: "ـجـ", finalForm: "ـج", makhraj: "Middle of tongue against hard palate" },
  { id: "l_06", number: 6, name: "Ha", isolated: "ح", initial: "حـ", medial: "ـحـ", finalForm: "ـح", makhraj: "Middle throat, clear airy sound" },
  { id: "l_07", number: 7, name: "Kha", isolated: "خ", initial: "خـ", medial: "ـخـ", finalForm: "ـخ", makhraj: "Upper throat with gentle friction" },
  { id: "l_08", number: 8, name: "Dal", isolated: "د", initial: "د", medial: "ـد", finalForm: "ـد", makhraj: "Tip of tongue against upper gum ridge (non-connecting)" },
  { id: "l_09", number: 9, name: "Dhal", isolated: "ذ", initial: "ذ", medial: "ـذ", finalForm: "ـذ", makhraj: "Tip of tongue at edge of upper front teeth (voiced)" },
  { id: "l_10", number: 10, name: "Ra", isolated: "ر", initial: "ر", medial: "ـر", finalForm: "ـر", makhraj: "Tip of tongue lightly tapping upper palate" },
  { id: "l_11", number: 11, name: "Zay", isolated: "ز", initial: "ز", medial: "ـز", finalForm: "ـز", makhraj: "Tip of tongue behind lower teeth with buzz" },
  { id: "l_12", number: 12, name: "Sin", isolated: "س", initial: "سـ", medial: "ـسـ", finalForm: "ـس", makhraj: "Tip of tongue behind lower teeth, crisp 's'" },
  { id: "l_13", number: 13, name: "Shin", isolated: "ش", initial: "شـ", medial: "ـشـ", finalForm: "ـش", makhraj: "Middle of tongue near hard palate, 'sh'" },
  { id: "l_14", number: 14, name: "Sad", isolated: "ص", initial: "صـ", medial: "ـصـ", finalForm: "ـص", makhraj: "Heavy 's' with raised back of tongue" },
  { id: "l_15", number: 15, name: "Dad", isolated: "ض", initial: "ضـ", medial: "ـضـ", finalForm: "ـض", makhraj: "Side of tongue pressed against upper molars" },
  { id: "l_16", number: 16, name: "Ta (Heavy)", isolated: "ط", initial: "طـ", medial: "ـطـ", finalForm: "ـط", makhraj: "Heavy 't' with back of tongue elevated" },
  { id: "l_17", number: 17, name: "Za (Heavy)", isolated: "ظ", initial: "ظـ", medial: "ـظـ", finalForm: "ـظ", makhraj: "Heavy 'dh' at upper teeth edge" },
  { id: "l_18", number: 18, name: "'Ayn", isolated: "ع", initial: "عـ", medial: "ـعـ", finalForm: "ـع", makhraj: "Deep middle throat constriction" },
  { id: "l_19", number: 19, name: "Ghayn", isolated: "غ", initial: "غـ", medial: "ـغـ", finalForm: "ـغ", makhraj: "Upper throat voiced uvular sound" },
  { id: "l_20", number: 20, name: "Fa", isolated: "ف", initial: "فـ", medial: "ـفـ", finalForm: "ـف", makhraj: "Upper teeth lightly touching inside of lower lip" },
  { id: "l_21", number: 21, name: "Qaf", isolated: "ق", initial: "قـ", medial: "ـقـ", finalForm: "ـق", makhraj: "Deepest back of tongue against soft palate" },
  { id: "l_22", number: 22, name: "Kaf", isolated: "ك", initial: "كـ", medial: "ـكـ", finalForm: "ـك", makhraj: "Back of tongue forward of Qaf" },
  { id: "l_23", number: 23, name: "Lam", isolated: "ل", initial: "لـ", medial: "ـلـ", finalForm: "ـل", makhraj: "Front edge of tongue touching upper gums" },
  { id: "l_24", number: 24, name: "Mim", isolated: "م", initial: "مـ", medial: "ـمـ", finalForm: "ـم", makhraj: "Lips closed with nasal resonance" },
  { id: "l_25", number: 25, name: "Nun", isolated: "ن", initial: "نـ", medial: "ـنـ", finalForm: "ـن", makhraj: "Tongue tip on upper gums with nasal resonance" },
  { id: "l_26", number: 26, name: "Ha (Soft)", isolated: "ه", initial: "هـ", medial: "ـهـ", finalForm: "ـه", makhraj: "Deepest part of the throat" },
  { id: "l_27", number: 27, name: "Waw", isolated: "و", initial: "و", medial: "ـو", finalForm: "ـو", makhraj: "Rounding both lips" },
  { id: "l_28", number: 28, name: "Ya", isolated: "ي", initial: "يـ", medial: "ـيـ", finalForm: "ـي", makhraj: "Middle of tongue raised toward palate" }
];

export const LEARN_HARAKAT = [
  { id: "hm_1", title: "Fatha", symbol: "ـَ", example: "بَ", desc: "Short 'a' vowel placed above the letter" },
  { id: "hm_2", title: "Kasra", symbol: "ـِ", example: "بِ", desc: "Short 'i' vowel placed below the letter" },
  { id: "hm_3", title: "Damma", symbol: "ـُ", example: "بُ", desc: "Short 'u' vowel placed above the letter" },
  { id: "hm_4", title: "Tanween Fath", symbol: "ـً", example: "بًا", desc: "Double Fatha producing '-an' ending" },
  { id: "hm_5", title: "Tanween Kasr", symbol: "ـٍ", example: "بٍ", desc: "Double Kasra producing '-in' ending" },
  { id: "hm_6", title: "Tanween Damm", symbol: "ـٌ", example: "بٌ", desc: "Double Damma producing '-un' ending" },
  { id: "hm_7", title: "Sukun", symbol: "ـْ", example: "أَبْ", desc: "Marks absence of vowel; consonant stops cleanly" },
  { id: "hm_8", title: "Shadda", symbol: "ـّ", example: "رَبَّ", desc: "Doubles the consonant (hold then release)" },
  { id: "hm_9", title: "Madd Alif", symbol: "ـَا", example: "قَا", desc: "Natural 2-count elongation after Fatha" },
  { id: "hm_10", title: "Madd Ya", symbol: "ـِي", example: "قِي", desc: "Natural 2-count elongation after Kasra" },
  { id: "hm_11", title: "Madd Waw", symbol: "ـُو", example: "قُو", desc: "Natural 2-count elongation after Damma" }
];

export const LEARN_TAJWEED = [
  {
    id: "tj_1",
    title: "Izhar Halqi (Clear Pronunciation)",
    arTitle: "الإظهار الحلقي",
    letters: "ء هـ ع ح غ خ",
    summary: "Pronounce Noon Sakinah (نْ) or Tanween clearly without extra nasalization before throat letters."
  },
  {
    id: "tj_2",
    title: "Idgham (Merging)",
    arTitle: "الإدغام",
    letters: "ي ر م ل و ن (يَرْمَلُون)",
    summary: "Merge Noon Sakinah or Tanween into the following letter (with Ghunnah for ي ن م و, without Ghunnah for ل ر)."
  },
  {
    id: "tj_3",
    title: "Iqlab (Conversion)",
    arTitle: "الإقلاب",
    letters: "ب",
    summary: "Convert Noon Sakinah or Tanween before Ba (ب) into a light hidden Meem with 2-count Ghunnah."
  },
  {
    id: "tj_4",
    title: "Ikhfa Haqiqi (Concealment)",
    arTitle: "الإخفاء الحقيقي",
    letters: "Remaining 15 letters",
    summary: "Hold a light nasal Ghunnah (2 counts) between Izhar and Idgham without pressing the tongue tip."
  },
  {
    id: "tj_5",
    title: "Qalqalah (Echoing Bounce)",
    arTitle: "القلقلة",
    letters: "ق ط ب ج د (قُطْبُ جَدّ)",
    summary: "When these 5 letters carry Sukun or stop at the end of an ayah, release with a crisp echo."
  },
  {
    id: "tj_6",
    title: "Ghunnah (Nasal Resonance)",
    arTitle: "الغنة",
    letters: "نّ / مّ",
    summary: "Noon Mushaddadah and Meem Mushaddadah always carry a clear 2-count nasal hum."
  }
];

export const TOTAL_LESSONS = LEARN_LETTERS.length + LEARN_HARAKAT.length + LEARN_TAJWEED.length;

function shuffle(arr) {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function generateQuiz(count = 8) {
  const letterQs = shuffle(LEARN_LETTERS).slice(0, 5).map((target, idx) => {
    const distractors = shuffle(LEARN_LETTERS.filter((l) => l.id !== target.id)).slice(0, 3);
    const all = shuffle([...distractors, target]);
    const showMedial = idx % 2 === 1;
    return {
      id: `q_letter_${idx}`,
      promptType: showMedial ? "medial" : "isolated",
      displayArabic: showMedial ? target.medial : target.isolated,
      options: all.map((o) => o.name),
      correctIndex: all.findIndex((o) => o.id === target.id)
    };
  });

  const harakatQs = shuffle(LEARN_HARAKAT).slice(0, 3).map((target, idx) => {
    const distractors = shuffle(LEARN_HARAKAT.filter((h) => h.id !== target.id)).slice(0, 3);
    const all = shuffle([...distractors, target]);
    return {
      id: `q_hm_${idx}`,
      promptType: "harakat",
      displayArabic: target.example,
      options: all.map((o) => o.title),
      correctIndex: all.findIndex((o) => o.id === target.id)
    };
  });

  return shuffle([...letterQs, ...harakatQs]).slice(0, count);
}

export function speakArabic(text) {
  if (!("speechSynthesis" in window)) return false;
  try {
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = "ar-SA";
    utter.rate = 0.85;
    window.speechSynthesis.speak(utter);
    return true;
  } catch {
    return false;
  }
}
