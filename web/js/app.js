import {
  CALC_METHODS,
  calculateDaySchedule,
  computeDayMinutes,
  computeDistanceKm,
  computeQiblaBearing,
  formatMinutes,
  recommendedMethodFor
} from "./prayer-calc.js";
import { JUZ_PAGES, LANGUAGES, RECITERS, SOUNDS, SURAHS, t } from "./i18n.js";

const STORAGE_KEY = "islam_web_state_v1";
const DEFAULT_CITY = {
  name: "Duhok",
  ku: "دهوك",
  ar: "دهوك",
  country: "Iraq",
  countryKu: "عيراق",
  lat: 36.8669,
  lon: 42.9503,
  tz: "Asia/Baghdad"
};

const FIB_SVG = `
<svg viewBox="0 0 180 72" width="144" height="58" aria-label="First Iraqi Bank">
  <path fill="#00A69C" d="M14,10H54C59.52,10 64,14.48 64,20V52C64,57.52 59.52,62 54,62H14C8.48,62 4,57.52 4,52V20C4,14.48 8.48,10 14,10Z"/>
  <path fill="#FFFFFF" d="M16,22H44L40,29H23V33.5H37L33.5,40H23V50H16V22Z"/>
  <path fill="#B2EBE7" d="M46,22H53V50H46V22Z"/>
  <path fill="currentColor" d="M76,18H98V24.5H83.5V30.5H95.5V36.8H83.5V48H76V18Z"/>
  <path fill="currentColor" d="M103,18H110.5V48H103V18Z"/>
  <path fill="#00A69C" d="M117,18H132C137.8,18 141.5,20.9 141.5,25.7C141.5,28.8 139.6,31.2 136.6,32.2C140.4,33.2 142.8,35.9 142.8,39.8C142.8,44.9 138.7,48 132.4,48H117V18ZM124.4,30H131.1C133.4,30 134.8,28.8 134.8,27C134.8,25.2 133.4,24 131.1,24H124.4V30ZM124.4,42H131.6C134.2,42 135.8,40.7 135.8,38.7C135.8,36.7 134.2,35.4 131.6,35.4H124.4V42Z"/>
  <path fill="#00A69C" d="M76,54H168V57.5H76V54Z"/>
  <circle fill="#D4AF37" cx="153" cy="26" r="4"/>
</svg>`;

const defaultState = {
  lang: "kmr-Arab",
  theme: "dark",
  city: DEFAULT_CITY,
  method: "IRAQ_AWQAF",
  madhab: "SHAFI",
  use24h: false,
  soundId: "MAKKAH",
  soundMuted: false,
  soundFilter: "ALL",
  quranPage: 1,
  quranBookmarkPage: 1,
  quranReciterId: "alafasy",
  quranPalette: "emerald",
  quranSavedAyahKey: null,
  tasbihCount: 0,
  tasbihToday: 0,
  tasbihTotal: 0,
  tasbihPhraseIdx: 0
};

const TASBIH_PHRASES = [
  { ar: "سُبْحَانَ اللَّهِ", tr: "SubhanAllah" },
  { ar: "الْحَمْدُ لِلَّهِ", tr: "Alhamdulillah" },
  { ar: "اللَّهُ أَكْبَرُ", tr: "Allahu Akbar" },
  { ar: "أَسْتَغْفِرُ اللَّهَ", tr: "Astaghfirullah" },
  { ar: "لَا إِلَٰهَ إِلَّا اللَّهُ", tr: "La ilaha illallah" }
];

function loadSavedState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return { ...defaultState };
    return { ...defaultState, ...JSON.parse(raw) };
  } catch {
    return { ...defaultState };
  }
}

let state = loadSavedState();
let activeTab = "prayer";
let subView = null; // null | "soundPicker" | "donate" | "zakat"
let citiesCache = [];
let adhkarCache = [];
let duasCache = [];
let dhikrCategory = "morning";
let compassHeading = 0;
let compassActive = false;
let quranPageCache = {};
let quranLoading = false;
let playingAyahIndex = -1;
let audioPlayer = new Audio();
let playingPreviewId = null;
let playingDhikrId = null;
let zakatData = { loaded: false, totalAmountIqd: 0, approvedCount: 0, ramadanNote: "" };
let showCityModal = false;
let citySearchQuery = "";
let showMonthlyModal = false;

function saveState() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {}
}

function showToast(msg) {
  let el = document.getElementById("toast");
  if (!el) {
    el = document.createElement("div");
    el.id = "toast";
    el.className = "toast";
    document.body.appendChild(el);
  }
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), 2500);
}

function localizedCityName(city) {
  if (!city) return "Duhok";
  if (state.lang.startsWith("kmr") || state.lang.startsWith("ckb")) return city.ku || city.name;
  if (state.lang === "ar") return city.ar || city.name;
  return city.name;
}

function applyThemeAndDirection() {
  const langMeta = LANGUAGES.find((l) => l.tag === state.lang) || LANGUAGES[0];
  document.documentElement.dir = langMeta.rtl ? "rtl" : "ltr";
  document.documentElement.lang = state.lang;
  document.documentElement.setAttribute("data-theme", state.theme);
}

function formatDuration(sec) {
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

function formatHijriDate(dateObj) {
  try {
    const loc = state.lang === "en" ? "en-u-ca-islamic-umalqura" : "ar-SA-u-ca-islamic-umalqura";
    return new Intl.DateTimeFormat(loc, { day: "numeric", month: "long", year: "numeric" }).format(dateObj);
  } catch {
    return "";
  }
}

function formatGregorianDate(dateObj) {
  try {
    return new Intl.DateTimeFormat(state.lang === "kmr-Arab" ? "ckb-IQ" : state.lang, {
      weekday: "long",
      day: "numeric",
      month: "short",
      year: "numeric",
      timeZone: state.city.tz || "Asia/Baghdad"
    }).format(dateObj);
  } catch {
    return dateObj.toDateString();
  }
}

async function fetchCities() {
  if (citiesCache.length) return citiesCache;
  try {
    const res = await fetch("./data/cities.json");
    citiesCache = await res.json();
  } catch {
    citiesCache = [DEFAULT_CITY];
  }
  return citiesCache;
}

async function fetchDhikrData() {
  if (!adhkarCache.length) {
    try {
      const r = await fetch("./data/adhkar_pack.json");
      adhkarCache = await r.json();
    } catch {}
  }
  if (!duasCache.length) {
    try {
      const r = await fetch("./data/quran_duas_pack.json");
      duasCache = await r.json();
    } catch {}
  }
}

async function fetchQuranPage(page) {
  if (quranPageCache[page]) return quranPageCache[page];
  quranLoading = true;
  render();
  try {
    const [utRes, trRes] = await Promise.all([
      fetch(`https://api.alquran.cloud/v1/page/${page}/quran-uthmani`),
      fetch(`https://api.alquran.cloud/v1/page/${page}/en.sahih`).catch(() => null)
    ]);
    const utJson = await utRes.json();
    const trJson = trRes ? await trRes.json().catch(() => null) : null;
    const transMap = {};
    if (trJson?.data?.ayahs) {
      for (const a of trJson.data.ayahs) {
        transMap[`${a.surah.number}:${a.numberInSurah}`] = a.text;
      }
    }
    const ayahs = (utJson?.data?.ayahs || []).map((a) => ({
      surah: a.surah.number,
      surahName: a.surah.name,
      ayah: a.numberInSurah,
      juz: a.juz,
      text: a.text,
      translation: transMap[`${a.surah.number}:${a.numberInSurah}`] || ""
    }));
    quranPageCache[page] = ayahs;
  } catch {
    quranPageCache[page] = [];
  }
  quranLoading = false;
  render();
  return quranPageCache[page];
}

async function fetchZakatSummary() {
  try {
    const url = "https://firestore.googleapis.com/v1/projects/gen-lang-client-0050801144/databases/ai-studio-android-islam-55475f2c-fd13-4ca1-b2ef-e0f6c2275809/documents/zakat_fund/summary";
    const res = await fetch(url);
    if (!res.ok) return;
    const doc = await res.json();
    const fields = doc.fields || {};
    zakatData = {
      loaded: true,
      totalAmountIqd: Number(fields.totalAmountIqd?.integerValue || 0),
      approvedCount: Number(fields.approvedCount?.integerValue || 0),
      ramadanNote: fields.ramadanNote?.stringValue || ""
    };
    if (subView === "zakat" || activeTab === "prayer") render();
  } catch {}
}

function stopAudio() {
  audioPlayer.pause();
  audioPlayer.currentTime = 0;
  audioPlayer.onended = null;
  playingPreviewId = null;
  playingDhikrId = null;
  playingAyahIndex = -1;
}

function playPreviewSound(sound) {
  if (playingPreviewId === sound.id) {
    stopAudio();
    render();
    return;
  }
  stopAudio();
  playingPreviewId = sound.id;
  audioPlayer.src = `./audio/${sound.file}`;
  audioPlayer.onended = () => {
    playingPreviewId = null;
    render();
  };
  audioPlayer.play().catch(() => {});
  render();
}

function playQuranPageFrom(idx) {
  const ayahs = quranPageCache[state.quranPage] || [];
  if (!ayahs.length || idx < 0 || idx >= ayahs.length) {
    stopAudio();
    render();
    return;
  }
  const reciter = RECITERS.find((r) => r.id === state.quranReciterId) || RECITERS[0];
  const a = ayahs[idx];
  const code = `${String(a.surah).padStart(3, "0")}${String(a.ayah).padStart(3, "0")}`;
  stopAudio();
  playingAyahIndex = idx;
  state.quranSavedAyahKey = `${a.surah}:${a.ayah}`;
  saveState();
  audioPlayer.src = `https://everyayah.com/data/${reciter.folder}/${code}.mp3`;
  audioPlayer.onended = () => {
    if (idx + 1 < ayahs.length) {
      playQuranPageFrom(idx + 1);
    } else if (state.quranPage < 604) {
      state.quranPage += 1;
      saveState();
      fetchQuranPage(state.quranPage).then(() => playQuranPageFrom(0));
    } else {
      stopAudio();
      render();
    }
  };
  audioPlayer.play().catch(() => {
    stopAudio();
    render();
  });
  render();
}

function renderPrayerView() {
  const now = new Date();
  const sched = calculateDaySchedule(now, state.city, {
    method: state.method,
    madhab: state.madhab,
    use24h: state.use24h
  });
  const labelMap = {
    FAJR: t(state.lang, "fajr"),
    SUNRISE: t(state.lang, "sunrise"),
    DHUHR: t(state.lang, "dhuhr"),
    ASR: t(state.lang, "asr"),
    MAGHRIB: t(state.lang, "maghrib"),
    ISHA: t(state.lang, "isha")
  };

  const rowsHtml = sched.entries.map((e) => `
    <div class="prayer-row ${e.isNext ? "is-next" : ""}">
      <span class="prayer-name">${labelMap[e.id]}</span>
      <span class="prayer-time">${e.formatted}</span>
    </div>
  `).join("");

  return `
    <div class="prayer-hero">
      <div class="hero-top">
        <button class="city-btn" id="open-city-modal">
          <span>📍</span>
          <span>${localizedCityName(state.city)}</span>
        </button>
        <div style="display:flex; gap:8px;">
          <button class="pill-btn" id="open-monthly-btn">${t(state.lang, "monthlyTable")}</button>
          <button class="pill-btn" id="hero-sound-btn">🔊</button>
        </div>
      </div>
      <div class="clock-display" id="live-clock">${sched.clockFormatted}</div>
      <div style="font-size:13.5px; color:var(--ink-muted);">
        ${formatHijriDate(now)} · ${formatGregorianDate(now)}
      </div>
      <div class="countdown-box">
        <div>
          <div style="font-size:12px; color:var(--ink-muted);">${t(state.lang, "nextPrayer")}</div>
          <div style="font-size:17px; font-weight:800; color:var(--secondary);">
            ${labelMap[sched.nextId]} · ${sched.nextTime}
          </div>
        </div>
        <div id="live-countdown" style="font-size:20px; font-weight:800; font-variant-numeric:tabular-nums; color:var(--primary);">
          -${formatDuration(sched.remainingSec)}
        </div>
      </div>
      <div class="progress-bar">
        <div class="progress-fill" id="live-progress" style="width:${Math.round(sched.progress * 100)}%"></div>
      </div>
    </div>

    <div class="prayer-list">${rowsHtml}</div>

    <div class="action-banners">
      <button class="banner-tile" id="home-zakat-btn">
        <h4>🤲 ${t(state.lang, "zakatTitle")}</h4>
        <p>${zakatData.loaded ? `${zakatData.totalAmountIqd.toLocaleString()} IQD` : t(state.lang, "zakatBadge")}</p>
      </button>
      <button class="banner-tile" id="home-donate-btn">
        <h4>💚 ${t(state.lang, "donateTitle")}</h4>
        <p>FIB · 07504852195</p>
      </button>
    </div>
  `;
}

function renderQuranView() {
  const ayahs = quranPageCache[state.quranPage];
  if (!ayahs && !quranLoading) {
    fetchQuranPage(state.quranPage);
  }
  const primarySurah = [...SURAHS].reverse().find((s) => s[2] <= state.quranPage) || SURAHS[0];
  const currentJuz = JUZ_PAGES.findLastIndex((p) => p <= state.quranPage) + 1;
  const surahOptions = SURAHS.map(
    (s) => `<option value="${s[2]}" ${s[0] === primarySurah[0] ? "selected" : ""}>${s[0]}. ${s[1]}</option>`
  ).join("");
  const reciterOptions = RECITERS.map(
    (r) => `<option value="${r.id}" ${r.id === state.quranReciterId ? "selected" : ""}>${r.name}</option>`
  ).join("");

  let bodyHtml = `<p style="text-align:center; padding:40px 0;">${t(state.lang, "loadingQuran")}</p>`;
  if (ayahs && ayahs.length) {
    const spans = ayahs.map((a, idx) => {
      const key = `${a.surah}:${a.ayah}`;
      const isActive = idx === playingAyahIndex || state.quranSavedAyahKey === key;
      return `<span class="ayah-span ${isActive ? "active-ayah" : ""}" data-ayah-idx="${idx}">${a.text}<span class="ayah-num">﴿${a.ayah}﴾</span></span>`;
    }).join(" ");
    bodyHtml = `
      <div class="surah-ornament">
        <h3>سورة ${primarySurah[1]}</h3>
        <div style="font-size:12px; opacity:0.8;">${t(state.lang, "quranPage")} ${state.quranPage}/604 · ${t(state.lang, "quranJuz")} ${currentJuz}</div>
      </div>
      <div class="ayah-block">${spans}</div>
    `;
  }

  return `
    <div class="section-header">
      <h2 class="page-title">${t(state.lang, "navQuran")}</h2>
      <div style="display:flex; gap:6px;">
        <button class="pill-btn ${state.quranBookmarkPage === state.quranPage ? "gold" : ""}" id="quran-bookmark-btn">🔖 ${t(state.lang, "quranBookmark")}</button>
      </div>
    </div>

    <div class="card" style="margin-bottom:12px; display:grid; gap:10px;">
      <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px;">
        <select class="select-field" id="quran-surah-select">${surahOptions}</select>
        <select class="select-field" id="quran-reciter-select">${reciterOptions}</select>
      </div>
      <div style="display:flex; align-items:center; justify-content:space-between; gap:8px; flex-wrap:wrap;">
        <div style="display:flex; gap:6px;">
          <button class="pill-btn" id="quran-prev-btn">◀</button>
          <span class="pill-btn" style="cursor:default;">${state.quranPage} / 604</span>
          <button class="pill-btn" id="quran-next-btn">▶</button>
        </div>
        <div style="display:flex; gap:6px;">
          ${playingAyahIndex >= 0
            ? `<button class="pill-btn gold" id="quran-stop-btn">⏹ ${t(state.lang, "quranPause")}</button>`
            : `<button class="pill-btn emerald" id="quran-play-btn">▶ ${t(state.lang, "quranPlayPage")}</button>`
          }
        </div>
      </div>
      <div class="chip-row" style="padding:0;">
        ${["emerald", "parchment", "sepia", "night"].map((p) =>
          `<button class="pill-btn ${state.quranPalette === p ? "gold" : ""}" data-mushaf-palette="${p}">${p}</button>`
        ).join("")}
      </div>
    </div>

    <div class="mushaf-frame mushaf-${state.quranPalette}">
      ${bodyHtml}
    </div>
  `;
}

function renderQiblaView() {
  const bearing = Math.round(computeQiblaBearing(state.city.lat, state.city.lon));
  const distKm = computeDistanceKm(state.city.lat, state.city.lon);
  const needleRot = Math.round(bearing - compassHeading);

  return `
    <div class="section-header">
      <h2 class="page-title">${t(state.lang, "qiblaTitle")}</h2>
      <button class="pill-btn" id="qibla-gps-btn">📍 ${t(state.lang, "useGps")}</button>
    </div>

    <div class="card" style="text-align:center;">
      <div style="font-size:14px; color:var(--ink-muted);">${localizedCityName(state.city)} · ${bearing}°</div>
      <div class="qibla-dial-wrap">
        <div class="qibla-needle" style="transform: rotate(${needleRot}deg);">
          <div class="kaaba-badge">🕋</div>
          <div style="width:3px; flex:1; background:linear-gradient(180deg, #f2c14e, transparent); margin-top:4px;"></div>
        </div>
        <div style="font-size:28px; font-weight:800; color:var(--secondary);">${bearing}°</div>
      </div>
      <div style="font-size:15px; font-weight:700; margin-bottom:12px;">
        ${t(state.lang, "qiblaDistance")}: ${distKm.toLocaleString()} km
      </div>
      ${!compassActive ? `<button class="pill-btn gold" id="enable-compass-btn">${t(state.lang, "qiblaEnableCompass")}</button>` : ""}
    </div>
  `;
}

function renderDhikrView() {
  const cats = [
    ["morning", t(state.lang, "dhikrMorning")],
    ["evening", t(state.lang, "dhikrEvening")],
    ["after_prayer", t(state.lang, "dhikrAfterPrayer")],
    ["sleep", t(state.lang, "dhikrSleep")],
    ["duas", t(state.lang, "dhikrDuas")],
    ["tasbih", t(state.lang, "dhikrTasbih")]
  ];

  const chips = cats.map(
    ([id, label]) => `<button class="pill-btn ${dhikrCategory === id ? "gold" : ""}" data-dhikr-cat="${id}">${label}</button>`
  ).join("");

  let contentHtml = "";
  if (dhikrCategory === "tasbih") {
    const phrase = TASBIH_PHRASES[state.tasbihPhraseIdx] || TASBIH_PHRASES[0];
    contentHtml = `
      <div class="card" style="text-align:center;">
        <div class="chip-row" style="justify-content:center;">
          ${TASBIH_PHRASES.map((p, i) => `
            <button class="pill-btn ${state.tasbihPhraseIdx === i ? "emerald" : ""}" data-tasbih-phrase="${i}">${p.ar}</button>
          `).join("")}
        </div>
        <button class="tasbih-ring" id="tasbih-tap-btn">
          <span style="font-family:Amiri,serif; font-size:24px; color:var(--secondary);">${phrase.ar}</span>
          <span style="font-size:44px; font-weight:800; margin:6px 0;">${state.tasbihCount}</span>
          <span style="font-size:12px; color:var(--ink-muted);">${t(state.lang, "tasbihTap")}</span>
        </button>
        <div style="display:flex; justify-content:center; gap:18px; margin-bottom:12px;">
          <span>${t(state.lang, "tasbihToday")}: <b>${state.tasbihToday}</b></span>
          <span>${t(state.lang, "tasbihTotal")}: <b>${state.tasbihTotal}</b></span>
        </div>
        <button class="pill-btn" id="tasbih-reset-btn">${t(state.lang, "tasbihReset")}</button>
      </div>
    `;
  } else if (dhikrCategory === "duas") {
    contentHtml = `<div style="display:grid; gap:10px;">${duasCache.map((d) => `
      <div class="card">
        <div style="font-family:Amiri,serif; font-size:23px; line-height:1.9; direction:rtl; margin-bottom:8px;">${d.arabic}</div>
        <div style="font-size:14px; color:var(--ink-muted);">${state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? d.meaningKu : d.meaningEn}</div>
      </div>
    `).join("")}</div>`;
  } else {
    const items = adhkarCache.filter((item) => item.category === dhikrCategory);
    contentHtml = `<div style="display:grid; gap:10px;">${items.map((item) => {
      const title = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? item.title : (item.titleEn || item.title);
      const meaning = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? item.translationKu : item.translation;
      const isPlaying = playingDhikrId === item.id;
      return `
        <div class="card">
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
            <strong style="color:var(--secondary);">${title || ""}</strong>
            <span class="badge">×${item.repeat}</span>
          </div>
          <div style="font-family:Amiri,serif; font-size:23px; line-height:1.9; direction:rtl; margin-bottom:8px;">${item.arabic}</div>
          ${meaning ? `<div style="font-size:13.5px; color:var(--ink-muted); margin-bottom:8px;">${meaning}</div>` : ""}
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <span style="font-size:11.5px; color:var(--ink-muted);">${item.source}</span>
            ${item.audioUrl ? `
              <button class="pill-btn ${isPlaying ? "gold" : "emerald"}" data-dhikr-audio="${item.id}">
                ${isPlaying ? t(state.lang, "stopAudio") : `🔊 ${t(state.lang, "playAudio")}`}
              </button>` : ""}
          </div>
        </div>
      `;
    }).join("")}</div>`;
  }

  return `
    <div class="section-header"><h2 class="page-title">${t(state.lang, "navDhikr")}</h2></div>
    <div class="chip-row">${chips}</div>
    ${contentHtml}
  `;
}

function renderSoundPickerView() {
  const filters = [
    ["ALL", t(state.lang, "filterAll")],
    ["ADHAN", t(state.lang, "filterAdhan")],
    ["TONE", t(state.lang, "filterTones")],
    ["SPECIAL", t(state.lang, "filterSpecial")],
    ["SILENT", t(state.lang, "filterSilent")]
  ];
  const isKuOrAr = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") || state.lang === "ar" || state.lang === "fa" || state.lang === "ur";
  const showSilent = state.soundFilter === "ALL" || state.soundFilter === "SILENT";
  const filtered = SOUNDS.filter((s) => {
    if (state.soundFilter === "ALL") return true;
    if (state.soundFilter === "ADHAN") return s.category === "ADHAN";
    if (state.soundFilter === "TONE") return s.category === "TONE";
    if (state.soundFilter === "SPECIAL") return Boolean(s.special);
    return false;
  });

  const silentCard = showSilent ? `
    <button class="sound-card ${state.soundMuted ? "selected" : ""}" id="sound-silent-tile">
      <div class="sound-badge">🔇</div>
      <div class="sound-title">${t(state.lang, "silentLabel")}</div>
      <div class="sound-sub">${t(state.lang, "filterSilent")}</div>
    </button>` : "";

  const cardsHtml = filtered.map((s) => {
    const selected = !state.soundMuted && state.soundId === s.id;
    const playing = playingPreviewId === s.id;
    return `
      <button class="sound-card ${selected || playing ? "selected" : ""}" data-sound-id="${s.id}">
        <div class="sound-badge">${selected || playing ? "📶" : "🔊"}</div>
        <div class="sound-title">${isKuOrAr ? s.ku : s.en}</div>
        <div class="sound-sub">${isKuOrAr ? s.subKu : s.subEn}</div>
      </button>
    `;
  }).join("");

  return `
    <div class="section-header">
      <button class="pill-btn outline-gold" id="subview-back-btn">${t(state.lang, "back")}</button>
      <h2 class="page-title">${t(state.lang, "soundChangeTitle")}</h2>
      <button class="pill-btn" id="test-sound-btn">🔔</button>
    </div>
    <div class="chip-row">
      ${filters.map(([id, label]) => `
        <button class="pill-btn ${state.soundFilter === id ? "gold" : ""}" data-sound-filter="${id}">${label}</button>
      `).join("")}
    </div>
    <div class="sound-grid">${silentCard}${cardsHtml}</div>
    ${playingPreviewId ? `<div style="margin-top:14px; text-align:center;"><button class="pill-btn gold" id="stop-preview-btn">${t(state.lang, "stopAudio")}</button></div>` : ""}
  `;
}

function renderDonateView() {
  return `
    <div class="section-header">
      <button class="pill-btn outline-gold" id="subview-back-btn">${t(state.lang, "back")}</button>
      <h2 class="page-title">${t(state.lang, "donateTitle")}</h2>
      <span></span>
    </div>
    <div class="card" style="text-align:center; display:grid; gap:14px;">
      <div>${FIB_SVG}</div>
      <p style="margin:0; color:var(--ink-muted); line-height:1.6;">${t(state.lang, "donateDesc")}</p>
      <div style="font-size:26px; font-weight:800; color:var(--secondary); letter-spacing:1px;">07504852195</div>
      <button class="pill-btn gold" id="copy-fib-btn">📋 ${t(state.lang, "copyNumber")}</button>
    </div>
  `;
}

function renderZakatView() {
  return `
    <div class="section-header">
      <button class="pill-btn outline-gold" id="subview-back-btn">${t(state.lang, "back")}</button>
      <h2 class="page-title">${t(state.lang, "zakatTitle")}</h2>
      <span></span>
    </div>
    <div class="card" style="display:grid; gap:14px; margin-bottom:14px;">
      <div style="display:flex; justify-content:space-between; align-items:center;">
        <span class="badge">${t(state.lang, "zakatBadge")}</span>
      </div>
      <div style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "zakatTotalLabel")}</div>
      <div style="font-size:32px; font-weight:800; color:var(--secondary);">
        ${zakatData.totalAmountIqd.toLocaleString()} IQD
      </div>
      <div style="font-size:13px; color:var(--primary);">
        ${t(state.lang, "zakatContributions")}: ${zakatData.approvedCount}
      </div>
      ${zakatData.ramadanNote ? `<div class="card" style="padding:10px;">${zakatData.ramadanNote}</div>` : ""}
    </div>
    <div class="card" style="display:grid; gap:12px;">
      <div style="text-align:center;">${FIB_SVG}</div>
      <p style="margin:0; line-height:1.65;">${t(state.lang, "zakatMission")}</p>
      <div style="font-size:22px; font-weight:800; color:var(--secondary); text-align:center;">07504852195</div>
      <button class="pill-btn gold" id="copy-fib-btn">📋 ${t(state.lang, "copyNumber")}</button>
      <p style="margin:0; font-size:13px; color:var(--ink-muted);">${t(state.lang, "zakatNoteAndroid")}</p>
    </div>
  `;
}

function renderSettingsView() {
  const activeSound = SOUNDS.find((s) => s.id === state.soundId) || SOUNDS[6];
  return `
    <div class="section-header">
      <h2 class="page-title">${t(state.lang, "settingsTitle")}</h2>
    </div>
    <div class="card settings-group" style="margin-bottom:14px;">
      <div class="settings-row" id="set-city-row">
        <span>📍 ${t(state.lang, "changeCity")}</span>
        <span class="badge">${localizedCityName(state.city)}</span>
      </div>
      <div class="settings-row" id="set-sound-row">
        <span>🔊 ${t(state.lang, "settingsSound")}</span>
        <span class="badge">${state.soundMuted ? t(state.lang, "silentLabel") : (state.lang.startsWith("en") ? activeSound.en : activeSound.ku)}</span>
      </div>
      <div class="settings-row" id="set-zakat-row">
        <span>🤲 ${t(state.lang, "zakatTitle")}</span>
        <span class="badge">FIB</span>
      </div>
      <div class="settings-row" id="set-donate-row">
        <span>💚 ${t(state.lang, "donateTitle")}</span>
        <span class="badge">07504852195</span>
      </div>
    </div>

    <div class="card settings-group" style="margin-bottom:14px;">
      <label style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "settingsLang")}</label>
      <select class="select-field" id="lang-select">
        ${LANGUAGES.map((l) => `<option value="${l.tag}" ${l.tag === state.lang ? "selected" : ""}>${l.label}</option>`).join("")}
      </select>

      <label style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "settingsMethod")}</label>
      <select class="select-field" id="method-select">
        ${Object.keys(CALC_METHODS).map((m) => `<option value="${m}" ${m === state.method ? "selected" : ""}>${m}</option>`).join("")}
      </select>

      <div class="settings-row" id="set-theme-row">
        <span>🎨 ${t(state.lang, "settingsTheme")}</span>
        <span class="badge">${state.theme === "dark" ? "🌙 Dark" : "☀️ Light"}</span>
      </div>
      <div class="settings-row" id="set-clock-row">
        <span>🕒 ${t(state.lang, "settingsClock")}</span>
        <span class="badge">${state.use24h ? "24h" : "12h"}</span>
      </div>
    </div>

    <div class="card" style="display:grid; gap:8px;">
      <strong style="color:var(--secondary);">📱 ${t(state.lang, "installAppTitle")}</strong>
      <p style="margin:0; font-size:13.5px; color:var(--ink-muted); line-height:1.6;">${t(state.lang, "installAppDesc")}</p>
    </div>
  `;
}

function renderModals() {
  if (showCityModal) {
    const q = citySearchQuery.trim().toLowerCase();
    const matches = citiesCache.filter((c) => {
      if (!q) return c.featured || c.country === "Iraq" || ["London", "New York", "Berlin", "Paris", "Cardiff", "Edinburgh"].includes(c.name);
      return `${c.name} ${c.ku || ""} ${c.ar || ""} ${c.country} ${c.countryKu || ""} ${c.aliases || ""}`.toLowerCase().includes(q);
    }).slice(0, 60);

    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "changeCity")}</strong>
            <button class="pill-btn" id="close-city-modal">✕</button>
          </div>
          <input class="input-field" id="city-search-input" value="${citySearchQuery}" placeholder="${t(state.lang, "searchCityPlaceholder")}" autofocus />
          <div class="scroll-list">
            ${matches.map((c) => `
              <button class="list-item-btn" data-pick-city="${c.name}|${c.lat}|${c.lon}">
                <span><strong>${localizedCityName(c)}</strong> · <small style="color:var(--ink-muted);">${c.countryKu || c.country}</small></span>
                <span>${c.tz}</span>
              </button>
            `).join("")}
          </div>
        </div>
      </div>
    `;
  }

  if (showMonthlyModal) {
    const now = new Date();
    const y = now.getFullYear();
    const m = now.getMonth() + 1;
    const days = new Date(y, m, 0).getDate();
    const rows = Array.from({ length: days }, (_, i) => {
      const d = i + 1;
      const mins = computeDayMinutes(y, m, d, state.city, { method: state.method, madhab: state.madhab });
      return `<tr>
        <td>${d}</td>
        <td>${formatMinutes(mins.FAJR, state.use24h)}</td>
        <td>${formatMinutes(mins.DHUHR, state.use24h)}</td>
        <td>${formatMinutes(mins.ASR, state.use24h)}</td>
        <td>${formatMinutes(mins.MAGHRIB, state.use24h)}</td>
        <td>${formatMinutes(mins.ISHA, state.use24h)}</td>
      </tr>`;
    }).join("");

    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "monthlyTable")} · ${localizedCityName(state.city)}</strong>
            <button class="pill-btn" id="close-monthly-modal">✕</button>
          </div>
          <div class="scroll-list">
            <table style="width:100%; border-collapse:collapse; font-size:12.5px; text-align:center;">
              <thead><tr style="color:var(--secondary);"><th>#</th><th>${t(state.lang, "fajr")}</th><th>${t(state.lang, "dhuhr")}</th><th>${t(state.lang, "asr")}</th><th>${t(state.lang, "maghrib")}</th><th>${t(state.lang, "isha")}</th></tr></thead>
              <tbody>${rows}</tbody>
            </table>
          </div>
        </div>
      </div>
    `;
  }

  return "";
}

function render() {
  applyThemeAndDirection();
  const content = document.getElementById("main-content");
  if (!content) return;

  if (subView === "soundPicker") content.innerHTML = renderSoundPickerView();
  else if (subView === "donate") content.innerHTML = renderDonateView();
  else if (subView === "zakat") content.innerHTML = renderZakatView();
  else if (activeTab === "prayer") content.innerHTML = renderPrayerView();
  else if (activeTab === "quran") content.innerHTML = renderQuranView();
  else if (activeTab === "qibla") content.innerHTML = renderQiblaView();
  else if (activeTab === "dhikr") content.innerHTML = renderDhikrView();
  else content.innerHTML = renderSettingsView();

  const modalHost = document.getElementById("modal-host");
  if (modalHost) modalHost.innerHTML = renderModals();

  document.querySelectorAll(".nav-btn").forEach((btn) => {
    const tab = btn.dataset.tab;
    btn.classList.toggle("active", !subView && tab === activeTab);
    const labelMap = {
      prayer: t(state.lang, "navPrayer"),
      quran: t(state.lang, "navQuran"),
      qibla: t(state.lang, "navQibla"),
      dhikr: t(state.lang, "navDhikr"),
      settings: t(state.lang, "navSettings")
    };
    const span = btn.querySelector(".nav-label");
    if (span) span.textContent = labelMap[tab];
  });

  bindEvents();
}

function bindEvents() {
  document.getElementById("open-city-modal")?.addEventListener("click", async () => {
    await fetchCities();
    showCityModal = true;
    render();
  });
  document.getElementById("open-monthly-btn")?.addEventListener("click", () => {
    showMonthlyModal = true;
    render();
  });
  document.getElementById("hero-sound-btn")?.addEventListener("click", () => {
    subView = "soundPicker";
    render();
  });
  document.getElementById("home-zakat-btn")?.addEventListener("click", () => {
    subView = "zakat";
    fetchZakatSummary();
    render();
  });
  document.getElementById("home-donate-btn")?.addEventListener("click", () => {
    subView = "donate";
    render();
  });

  document.getElementById("subview-back-btn")?.addEventListener("click", () => {
    stopAudio();
    subView = null;
    render();
  });

  document.getElementById("copy-fib-btn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText("07504852195");
    showToast(t(state.lang, "copied"));
  });

  // Sound Picker
  document.querySelectorAll("[data-sound-filter]").forEach((el) => {
    el.addEventListener("click", () => {
      state.soundFilter = el.dataset.soundFilter;
      saveState();
      render();
    });
  });
  document.getElementById("sound-silent-tile")?.addEventListener("click", () => {
    stopAudio();
    state.soundMuted = true;
    saveState();
    render();
  });
  document.querySelectorAll("[data-sound-id]").forEach((el) => {
    el.addEventListener("click", () => {
      const sound = SOUNDS.find((s) => s.id === el.dataset.soundId);
      if (!sound) return;
      state.soundMuted = false;
      state.soundId = sound.id;
      saveState();
      playPreviewSound(sound);
    });
  });
  document.getElementById("stop-preview-btn")?.addEventListener("click", () => {
    stopAudio();
    render();
  });
  document.getElementById("test-sound-btn")?.addEventListener("click", () => {
    const sound = SOUNDS.find((s) => s.id === state.soundId) || SOUNDS[6];
    if (!state.soundMuted) playPreviewSound(sound);
    if ("Notification" in window && Notification.permission !== "granted") {
      Notification.requestPermission();
    } else if ("Notification" in window && Notification.permission === "granted") {
      new Notification(t(state.lang, "appName"), { body: `${localizedCityName(state.city)} · ${sound.ku}` });
    }
  });

  // Quran events
  document.getElementById("quran-surah-select")?.addEventListener("change", (e) => {
    stopAudio();
    state.quranPage = Number(e.target.value) || 1;
    saveState();
    fetchQuranPage(state.quranPage);
  });
  document.getElementById("quran-reciter-select")?.addEventListener("change", (e) => {
    state.quranReciterId = e.target.value;
    saveState();
    if (playingAyahIndex >= 0) playQuranPageFrom(playingAyahIndex);
  });
  document.getElementById("quran-prev-btn")?.addEventListener("click", () => {
    if (state.quranPage > 1) {
      stopAudio();
      state.quranPage -= 1;
      saveState();
      fetchQuranPage(state.quranPage);
    }
  });
  document.getElementById("quran-next-btn")?.addEventListener("click", () => {
    if (state.quranPage < 604) {
      stopAudio();
      state.quranPage += 1;
      saveState();
      fetchQuranPage(state.quranPage);
    }
  });
  document.getElementById("quran-bookmark-btn")?.addEventListener("click", () => {
    state.quranBookmarkPage = state.quranPage;
    saveState();
    showToast(`${t(state.lang, "quranPage")} ${state.quranPage}`);
    render();
  });
  document.getElementById("quran-play-btn")?.addEventListener("click", () => playQuranPageFrom(0));
  document.getElementById("quran-stop-btn")?.addEventListener("click", () => {
    stopAudio();
    render();
  });
  document.querySelectorAll("[data-ayah-idx]").forEach((el) => {
    el.addEventListener("click", () => playQuranPageFrom(Number(el.dataset.ayahIdx)));
  });
  document.querySelectorAll("[data-mushaf-palette]").forEach((el) => {
    el.addEventListener("click", () => {
      state.quranPalette = el.dataset.mushafPalette;
      saveState();
      render();
    });
  });

  // Qibla
  document.getElementById("qibla-gps-btn")?.addEventListener("click", () => {
    navigator.geolocation?.getCurrentPosition((pos) => {
      state.city = {
        ...state.city,
        name: "GPS",
        ku: "GPS",
        ar: "GPS",
        lat: pos.coords.latitude,
        lon: pos.coords.longitude,
        tz: Intl.DateTimeFormat().resolvedOptions().timeZone || state.city.tz
      };
      saveState();
      render();
    });
  });
  document.getElementById("enable-compass-btn")?.addEventListener("click", async () => {
    if (typeof DeviceOrientationEvent !== "undefined" && typeof DeviceOrientationEvent.requestPermission === "function") {
      const res = await DeviceOrientationEvent.requestPermission().catch(() => "denied");
      if (res !== "granted") return;
    }
    compassActive = true;
    window.addEventListener("deviceorientation", (ev) => {
      const heading = ev.webkitCompassHeading ?? (ev.alpha != null ? 360 - ev.alpha : 0);
      compassHeading = heading;
      const needle = document.querySelector(".qibla-needle");
      if (needle) {
        const bearing = Math.round(computeQiblaBearing(state.city.lat, state.city.lon));
        needle.style.transform = `rotate(${Math.round(bearing - compassHeading)}deg)`;
      }
    });
    render();
  });

  // Dhikr & Tasbih
  document.querySelectorAll("[data-dhikr-cat]").forEach((el) => {
    el.addEventListener("click", () => {
      dhikrCategory = el.dataset.dhikrCat;
      render();
    });
  });
  document.querySelectorAll("[data-tasbih-phrase]").forEach((el) => {
    el.addEventListener("click", () => {
      state.tasbihPhraseIdx = Number(el.dataset.tasbihPhrase);
      state.tasbihCount = 0;
      saveState();
      render();
    });
  });
  document.getElementById("tasbih-tap-btn")?.addEventListener("click", () => {
    state.tasbihCount += 1;
    state.tasbihToday += 1;
    state.tasbihTotal += 1;
    saveState();
    render();
  });
  document.getElementById("tasbih-reset-btn")?.addEventListener("click", () => {
    state.tasbihCount = 0;
    saveState();
    render();
  });
  document.querySelectorAll("[data-dhikr-audio]").forEach((el) => {
    el.addEventListener("click", () => {
      const id = el.dataset.dhikrAudio;
      if (playingDhikrId === id) {
        stopAudio();
        render();
        return;
      }
      const item = adhkarCache.find((x) => x.id === id);
      if (!item?.audioUrl) return;
      stopAudio();
      playingDhikrId = id;
      audioPlayer.src = item.audioUrl;
      audioPlayer.onended = () => {
        playingDhikrId = null;
        render();
      };
      audioPlayer.play().catch(() => {});
      render();
    });
  });

  // Settings
  document.getElementById("set-city-row")?.addEventListener("click", async () => {
    await fetchCities();
    showCityModal = true;
    render();
  });
  document.getElementById("set-sound-row")?.addEventListener("click", () => {
    subView = "soundPicker";
    render();
  });
  document.getElementById("set-zakat-row")?.addEventListener("click", () => {
    subView = "zakat";
    fetchZakatSummary();
    render();
  });
  document.getElementById("set-donate-row")?.addEventListener("click", () => {
    subView = "donate";
    render();
  });
  document.getElementById("lang-select")?.addEventListener("change", (e) => {
    state.lang = e.target.value;
    saveState();
    render();
  });
  document.getElementById("method-select")?.addEventListener("change", (e) => {
    state.method = e.target.value;
    saveState();
    render();
  });
  document.getElementById("set-theme-row")?.addEventListener("click", () => {
    state.theme = state.theme === "dark" ? "light" : "dark";
    saveState();
    render();
  });
  document.getElementById("set-clock-row")?.addEventListener("click", () => {
    state.use24h = !state.use24h;
    saveState();
    render();
  });

  // Modals
  document.getElementById("close-city-modal")?.addEventListener("click", () => {
    showCityModal = false;
    render();
  });
  document.getElementById("close-monthly-modal")?.addEventListener("click", () => {
    showMonthlyModal = false;
    render();
  });
  document.getElementById("modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "modal-backdrop") {
      showCityModal = false;
      showMonthlyModal = false;
      render();
    }
  });
  document.getElementById("city-search-input")?.addEventListener("input", (e) => {
    citySearchQuery = e.target.value;
    const list = document.querySelector(".scroll-list");
    if (!list) return;
    const q = citySearchQuery.trim().toLowerCase();
    const matches = citiesCache.filter((c) =>
      `${c.name} ${c.ku || ""} ${c.ar || ""} ${c.country} ${c.countryKu || ""} ${c.aliases || ""}`.toLowerCase().includes(q)
    ).slice(0, 60);
    list.innerHTML = matches.map((c) => `
      <button class="list-item-btn" data-pick-city="${c.name}|${c.lat}|${c.lon}">
        <span><strong>${localizedCityName(c)}</strong> · <small style="color:var(--ink-muted);">${c.countryKu || c.country}</small></span>
        <span>${c.tz}</span>
      </button>
    `).join("");
    document.querySelectorAll("[data-pick-city]").forEach(bindPickCity);
  });
  document.querySelectorAll("[data-pick-city]").forEach(bindPickCity);
}

function bindPickCity(btn) {
  btn.addEventListener("click", () => {
    const [name, lat, lon] = btn.dataset.pickCity.split("|");
    const picked = citiesCache.find((c) => c.name === name && String(c.lat) === lat && String(c.lon) === lon);
    if (picked) {
      state.city = picked;
      state.method = recommendedMethodFor(picked);
      saveState();
    }
    showCityModal = false;
    render();
  });
}

// Navigation buttons
document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    stopAudio();
    subView = null;
    activeTab = btn.dataset.tab;
    render();
  });
});

// Live 1s ticker updating prayer clock & countdown cleanly without full DOM flash
setInterval(() => {
  if (activeTab !== "prayer" || subView || showCityModal || showMonthlyModal) return;
  const sched = calculateDaySchedule(new Date(), state.city, {
    method: state.method,
    madhab: state.madhab,
    use24h: state.use24h
  });
  const clk = document.getElementById("live-clock");
  const cd = document.getElementById("live-countdown");
  const pg = document.getElementById("live-progress");
  if (clk) clk.textContent = sched.clockFormatted;
  if (cd) cd.textContent = `-${formatDuration(sched.remainingSec)}`;
  if (pg) pg.style.width = `${Math.round(sched.progress * 100)}%`;
}, 1000);

// Boot
fetchCities();
fetchDhikrData();
fetchZakatSummary();
render();

setTimeout(() => {
  document.getElementById("splash-overlay")?.classList.add("fade-out");
}, 1250);

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("./sw.js").catch(() => {});
}
