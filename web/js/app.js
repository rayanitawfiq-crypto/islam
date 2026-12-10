import { JUZ_PAGES, LANGUAGES, RECITERS, SOUNDS, SURAHS, t } from "./i18n.js";
import { generateQuiz, speakArabic } from "./learn-data.js";
import {
  destroyMosqueMap,
  fetchNearbyMosques,
  mountMosqueLeafletMap,
  recenterMosqueMap,
  zoomMosqueMap
} from "./mosques.js";
import { CALC_METHODS, calculateDaySchedule, computeQiblaBearing, recommendedMethodFor } from "./prayer-calc.js";
import {
  formatDuration,
  localizedCityName,
  renderDhikrView,
  renderLearnView,
  renderPrayerView,
  renderQiblaView,
  renderQuranView
} from "./views-primary.js";
import {
  renderCalcSettingsView,
  renderCitySearchView,
  renderDonateView,
  renderModals,
  renderMonthlyView,
  renderMosquesView,
  renderNotifSettingsView,
  renderSettingsView,
  renderSoundPickerView,
  renderZakatAdminView,
  renderZakatSendView,
  renderZakatView
} from "./views-secondary.js";
import {
  approveZakatSubmission,
  compressReceiptToBase64,
  deleteAdminSubmission,
  deletePendingSubmission,
  fetchAdminSubmissions,
  fetchFundSummarySdk,
  fetchMySubmissions,
  initZakatFirebase,
  isZakatAdmin,
  rejectZakatSubmission,
  signInZakatGoogle,
  signOutZakat,
  submitZakatReceipt,
  updateFundSummary
} from "./zakat-firebase.js";

const STORAGE_KEY = "islam_web_state_v2";
const TOP_TABS = new Set(["prayer", "quran", "qibla", "dhikr", "learn"]);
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

function makeDefaultPerPrayer() {
  return {
    FAJR: { mode: "ADHAN", soundId: "FAJR_SPECIAL" },
    SUNRISE: { mode: "SILENT", soundId: "TONE_1" },
    DHUHR: { mode: "ADHAN", soundId: "MAKKAH" },
    ASR: { mode: "ADHAN", soundId: "MAKKAH" },
    MAGHRIB: { mode: "ADHAN", soundId: "MAKKAH" },
    ISHA: { mode: "ADHAN", soundId: "MAKKAH" }
  };
}

const defaultState = {
  lang: "kmr-Arab",
  theme: "dark",
  city: DEFAULT_CITY,
  calc: {
    method: "IRAQ_AWQAF",
    madhab: "SHAFI",
    highLatRule: "MIDDLE_OF_THE_NIGHT",
    use24h: false,
    hijriOffsetDays: 0,
    adjustments: { FAJR: 0, SUNRISE: 0, DHUHR: 0, ASR: 0, MAGHRIB: 0, ISHA: 0 }
  },
  notif: {
    masterMute: false,
    preReminderMin: 0,
    globalSoundId: "MAKKAH",
    perPrayer: makeDefaultPerPrayer()
  },
  quranPage: 1,
  quranBookmarks: [1],
  quranReciterId: "alafasy",
  quranPalette: "emerald",
  quranFont: "Scheherazade",
  quranFontSize: 25,
  quranStopAtAyahEnd: false,
  quranRepeat: "OFF", // OFF | AYAH | PAGE
  quranSavedAyahKey: null,
  tasbihCount: 0,
  tasbihToday: 0,
  tasbihTotal: 0,
  tasbihPhraseIdx: 0,
  learnCompleted: [],
  bestQuizPercent: 0
};

const VALID_ROUTES = new Set([
  "prayer", "quran", "qibla", "dhikr", "learn",
  "city-search", "monthly", "calc-settings", "notif-settings",
  "sound-picker", "mosques", "settings", "donate", "zakat",
  "zakat-send", "zakat-admin"
]);

function deepClone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

function loadSavedState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY) || localStorage.getItem("islam_web_state_v1");
    if (!raw) return deepClone(defaultState);
    const parsed = JSON.parse(raw);
    const validLang = LANGUAGES.some((l) => l.tag === parsed.lang) ? parsed.lang : defaultState.lang;
    const validCity =
      parsed.city && Number.isFinite(Number(parsed.city.lat)) && Number.isFinite(Number(parsed.city.lon))
        ? { ...DEFAULT_CITY, ...parsed.city, tz: parsed.city.tz || DEFAULT_CITY.tz }
        : { ...DEFAULT_CITY };
    return {
      ...deepClone(defaultState),
      ...parsed,
      lang: validLang,
      theme: parsed.theme === "light" ? "light" : "dark",
      city: validCity,
      calc: {
        ...defaultState.calc,
        ...(parsed.calc || {}),
        method: parsed.calc?.method || parsed.method || defaultState.calc.method,
        madhab: parsed.calc?.madhab || parsed.madhab || defaultState.calc.madhab,
        use24h: parsed.calc?.use24h ?? parsed.use24h ?? defaultState.calc.use24h,
        adjustments: { ...defaultState.calc.adjustments, ...(parsed.calc?.adjustments || {}) }
      },
      notif: {
        ...defaultState.notif,
        ...(parsed.notif || {}),
        perPrayer: { ...makeDefaultPerPrayer(), ...(parsed.notif?.perPrayer || {}) }
      }
    };
  } catch {
    return deepClone(defaultState);
  }
}

let state = loadSavedState();
const initialHash = (window.location.hash || "").replace(/^#\/?/, "");
let activeRoute = VALID_ROUTES.has(initialHash) ? initialHash : "prayer";
let routeStack = [];

const ctx = {
  citiesCache: [DEFAULT_CITY],
  adhkarCache: [],
  duasCache: [],
  localMushaf: {},
  quranPageCache: {},
  quranLoading: false,
  playingAyahIndex: -1,
  playingDhikrId: null,
  playingPreviewId: null,
  activeAdhanAlert: null,
  dhikrCategory: "morning",
  compassHeading: 0,
  compassActive: false,
  learnTab: "LETTERS",
  quiz: { questions: generateQuiz(8), index: 0, score: 0, selected: null, finished: false },
  citySearchQuery: "",
  monthlyYear: new Date().getFullYear(),
  monthlyMonth: new Date().getMonth() + 1,
  soundPickerPrayer: null,
  soundFilter: "ALL",
  test5sCountdown: 0,
  mosquesState: { loading: false, error: false, viewMode: "LIST", list: [], selectedId: null, usedGps: false, coords: null },
  zakatData: { loaded: false, totalAmountIqd: 0, approvedCount: 0, ramadanNote: "" },
  zakatForm: { name: "", amount: "", note: "", previewUrl: "", file: null },
  zakatUser: null,
  zakatMySubmissions: [],
  zakatAdminSubmissions: [],
  zakatAdminFilter: "ALL",
  zakatSubmitting: false,
  zoomReceiptUrl: "",
  modal: null,
  infoType: "contact",
  quranIndexTab: "SURAHS",
  quranSearchQuery: "",
  selectedAyah: null,
  cachedQuranCount: 0,
  cachingProgress: null
};

const audioPlayer = new Audio();
const firedAlerts = new Set();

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
  showToast._t = setTimeout(() => el.classList.add("hidden"), 2600);
}

function applyThemeAndDirection() {
  const langMeta = LANGUAGES.find((l) => l.tag === state.lang) || LANGUAGES[0];
  document.documentElement.dir = langMeta.rtl ? "rtl" : "ltr";
  document.documentElement.lang = state.lang;
  document.documentElement.setAttribute("data-theme", state.theme);
}

function navigateTo(route, pushStack = true) {
  if (route === activeRoute) return;
  stopAllAudio();
  if (activeRoute === "mosques") destroyMosqueMap();
  if (pushStack) routeStack.push(activeRoute);
  activeRoute = route;
  if (window.location.hash !== `#${route}`) {
    history.replaceState(null, "", `#${route}`);
  }
  if (route === "zakat" || route === "zakat-send" || route === "zakat-admin") {
    fetchZakatSummary();
    refreshZakatUserLists();
  }
  if (route === "mosques" && !ctx.mosquesState.list.length && !ctx.mosquesState.loading) loadNearbyMosques(false);
  if (route === "city-search") fetchCities();
  ctx.modal = null;
  render();
  window.scrollTo(0, 0);
}

function goBack() {
  stopAllAudio();
  if (activeRoute === "mosques") destroyMosqueMap();
  const prev = routeStack.pop() || "prayer";
  activeRoute = prev;
  history.replaceState(null, "", `#${prev}`);
  ctx.modal = null;
  render();
}

function stopAllAudio() {
  audioPlayer.pause();
  audioPlayer.currentTime = 0;
  audioPlayer.onended = null;
  ctx.playingPreviewId = null;
  ctx.playingDhikrId = null;
  ctx.playingAyahIndex = -1;
}

let audioUnlocked = false;
function unlockAudioPlayback() {
  if (audioUnlocked) return;
  audioUnlocked = true;
  try {
    if (audioPlayer.paused && !ctx.playingPreviewId && ctx.playingAyahIndex < 0) {
      const prevVol = audioPlayer.volume;
      audioPlayer.volume = 0;
      audioPlayer.src = "./audio/tone_1.mp3";
      const p = audioPlayer.play();
      if (p && typeof p.then === "function") {
        p.then(() => {
          audioPlayer.pause();
          audioPlayer.currentTime = 0;
          audioPlayer.volume = prevVol;
        }).catch(() => {
          audioPlayer.volume = prevVol;
        });
      }
    }
  } catch {}
}

function playSoundFile(soundId, previewKey) {
  const sound = SOUNDS.find((s) => s.id === soundId) || SOUNDS[6];
  if (ctx.playingPreviewId === previewKey) {
    stopAllAudio();
    render();
    return;
  }
  stopAllAudio();
  ctx.playingPreviewId = previewKey;
  audioPlayer.volume = 1;
  audioPlayer.src = `./audio/${sound.file}`;
  audioPlayer.onended = () => {
    ctx.playingPreviewId = null;
    ctx.activeAdhanAlert = null;
    render();
  };
  audioPlayer.play().catch(() => {});
  render();
}

function countCachedQuranPages() {
  let c = 0;
  try {
    for (let i = 0; i < localStorage.length; i++) {
      if (localStorage.key(i)?.startsWith("islam_qpage_")) c++;
    }
  } catch {}
  ctx.cachedQuranCount = c;
}

async function fetchLocalMushaf() {
  if (Object.keys(ctx.localMushaf).length) return;
  try {
    const res = await fetch("./data/mushaf_madani.json");
    const arr = await res.json();
    for (const row of arr) {
      const p = row.pageNumber;
      if (!ctx.localMushaf[p]) ctx.localMushaf[p] = [];
      ctx.localMushaf[p].push({
        surah: row.surahNumber,
        surahName: "",
        ayah: row.ayahNumber,
        juz: row.juzNumber,
        text: row.arabicUthmani,
        translation: row.translationText || "",
        tafsir: row.tafsirText || ""
      });
    }
  } catch {}
}

async function loadQuranPage(page, silent = false) {
  if (ctx.quranPageCache[page]) return ctx.quranPageCache[page];
  try {
    const cached = localStorage.getItem(`islam_qpage_${page}`);
    if (cached) {
      ctx.quranPageCache[page] = JSON.parse(cached);
      if (!silent) render();
      return ctx.quranPageCache[page];
    }
  } catch {}

  if (!silent) {
    ctx.quranLoading = true;
    render();
  }
  await fetchLocalMushaf();

  try {
    const [utRes, trRes] = await Promise.all([
      fetch(`https://api.alquran.cloud/v1/page/${page}/quran-uthmani`),
      fetch(`https://api.alquran.cloud/v1/page/${page}/en.sahih`).catch(() => null)
    ]);
    const utJson = await utRes.json();
    const trJson = trRes ? await trRes.json().catch(() => null) : null;
    const transMap = {};
    if (trJson?.data?.ayahs) {
      for (const a of trJson.data.ayahs) transMap[`${a.surah.number}:${a.numberInSurah}`] = a.text;
    }
    const ayahs = (utJson?.data?.ayahs || []).map((a) => {
      const localMatch = (ctx.localMushaf[page] || []).find((x) => x.surah === a.surah.number && x.ayah === a.numberInSurah);
      return {
        surah: a.surah.number,
        surahName: a.surah.name,
        ayah: a.numberInSurah,
        juz: a.juz,
        text: a.text,
        translation: transMap[`${a.surah.number}:${a.numberInSurah}`] || localMatch?.translation || "",
        tafsir: localMatch?.tafsir || ""
      };
    });
    if (ayahs.length) {
      ctx.quranPageCache[page] = ayahs;
      try {
        localStorage.setItem(`islam_qpage_${page}`, JSON.stringify(ayahs));
      } catch {}
    } else if (ctx.localMushaf[page]) {
      ctx.quranPageCache[page] = ctx.localMushaf[page];
    }
  } catch {
    if (ctx.localMushaf[page]) ctx.quranPageCache[page] = ctx.localMushaf[page];
  }

  countCachedQuranPages();
  ctx.quranLoading = false;
  if (!silent) render();
  return ctx.quranPageCache[page] || [];
}

async function openAyahDetailModal(idx) {
  const ayahs = ctx.quranPageCache[state.quranPage] || [];
  const a = ayahs[idx];
  if (!a) return;
  ctx.selectedAyah = { ...a, idx };
  ctx.modal = "ayahDetail";
  render();

  if (!a.tafsir) {
    try {
      const res = await fetch(`https://api.alquran.cloud/v1/page/${state.quranPage}/ar.muyassar`);
      const json = await res.json();
      const match = (json?.data?.ayahs || []).find((x) => x.surah.number === a.surah && x.numberInSurah === a.ayah);
      if (match) {
        a.tafsir = match.text;
        if (ctx.modal === "ayahDetail" && ctx.selectedAyah?.ayah === a.ayah) {
          ctx.selectedAyah.tafsir = match.text;
          render();
        }
      }
    } catch {}
  }
}

function playQuranFrom(idx) {
  const ayahs = ctx.quranPageCache[state.quranPage] || [];
  if (!ayahs.length || idx < 0 || idx >= ayahs.length) {
    stopAllAudio();
    render();
    return;
  }
  const reciter = RECITERS.find((r) => r.id === state.quranReciterId) || RECITERS[0];
  const a = ayahs[idx];
  const code = `${String(a.surah).padStart(3, "0")}${String(a.ayah).padStart(3, "0")}`;
  stopAllAudio();
  ctx.playingAyahIndex = idx;
  state.quranSavedAyahKey = `${a.surah}:${a.ayah}`;
  saveState();

  audioPlayer.src = `https://everyayah.com/data/${reciter.folder}/${code}.mp3`;
  audioPlayer.onended = () => {
    if (state.quranRepeat === "AYAH") {
      playQuranFrom(idx);
    } else if (state.quranStopAtAyahEnd) {
      stopAllAudio();
      showToast(t(state.lang, "quranSavedConfirmation"));
      render();
    } else if (idx + 1 < ayahs.length) {
      playQuranFrom(idx + 1);
    } else if (state.quranRepeat === "PAGE") {
      playQuranFrom(0);
    } else if (state.quranPage < 604) {
      state.quranPage += 1;
      saveState();
      loadQuranPage(state.quranPage).then(() => playQuranFrom(0));
    } else {
      stopAllAudio();
      render();
    }
  };
  audioPlayer.play().catch(() => {
    stopAllAudio();
    render();
  });
  render();
}

async function cacheAllQuranPages() {
  if (ctx.cachingProgress) return;
  ctx.cachingProgress = { done: ctx.cachedQuranCount };
  render();
  for (let p = 1; p <= 604; p += 6) {
    const batch = [];
    for (let k = p; k < p + 6 && k <= 604; k++) batch.push(loadQuranPage(k, true));
    await Promise.all(batch);
    ctx.cachingProgress = { done: Math.min(604, p + 5) };
    if (ctx.modal === "quranAppearance") render();
  }
  ctx.cachingProgress = null;
  countCachedQuranPages();
  showToast(`Cached ${ctx.cachedQuranCount}/604`);
  render();
}

function clearQuranCache() {
  try {
    const del = [];
    for (let i = 0; i < localStorage.length; i++) {
      const k = localStorage.key(i);
      if (k?.startsWith("islam_qpage_")) del.push(k);
    }
    del.forEach((k) => localStorage.removeItem(k));
  } catch {}
  ctx.quranPageCache = {};
  countCachedQuranPages();
  render();
}

async function fetchCities() {
  if (ctx.citiesCache.length > 1) return ctx.citiesCache;
  try {
    const res = await fetch("./data/cities.json");
    ctx.citiesCache = await res.json();
  } catch {}
  return ctx.citiesCache;
}

async function fetchDhikrData() {
  if (!ctx.adhkarCache.length) {
    try {
      ctx.adhkarCache = await (await fetch("./data/adhkar_pack.json")).json();
    } catch {}
  }
  if (!ctx.duasCache.length) {
    try {
      ctx.duasCache = await (await fetch("./data/quran_duas_pack.json")).json();
    } catch {}
  }
}

async function fetchZakatSummary() {
  try {
    const sdkData = await fetchFundSummarySdk().catch(() => null);
    if (sdkData) {
      ctx.zakatData = sdkData;
      if (["prayer", "zakat", "zakat-send", "zakat-admin", "settings"].includes(activeRoute)) render();
      return;
    }
    const url = "https://firestore.googleapis.com/v1/projects/gen-lang-client-0050801144/databases/ai-studio-android-islam-55475f2c-fd13-4ca1-b2ef-e0f6c2275809/documents/zakat_fund/summary";
    const res = await fetch(url);
    if (!res.ok) return;
    const fields = (await res.json()).fields || {};
    ctx.zakatData = {
      loaded: true,
      totalAmountIqd: Number(fields.totalAmountIqd?.integerValue || 0),
      approvedCount: Number(fields.approvedCount?.integerValue || 0),
      ramadanNote: fields.ramadanNote?.stringValue || ""
    };
    if (["prayer", "zakat", "zakat-send", "zakat-admin", "settings"].includes(activeRoute)) render();
  } catch {}
}

async function refreshZakatUserLists() {
  const user = ctx.zakatUser;
  if (!user) {
    ctx.zakatMySubmissions = [];
    ctx.zakatAdminSubmissions = [];
    return;
  }
  try {
    ctx.zakatMySubmissions = await fetchMySubmissions(user.uid);
  } catch {}
  if (isZakatAdmin(user)) {
    try {
      ctx.zakatAdminSubmissions = await fetchAdminSubmissions();
    } catch {}
  } else {
    ctx.zakatAdminSubmissions = [];
  }
  if (["zakat", "zakat-send", "zakat-admin"].includes(activeRoute)) render();
}

async function useGpsCity(onDone) {
  if (!navigator.geolocation) return;
  navigator.geolocation.getCurrentPosition((pos) => {
    state.city = {
      name: "GPS",
      ku: "GPS",
      ar: "GPS",
      country: "",
      countryKu: "",
      lat: pos.coords.latitude,
      lon: pos.coords.longitude,
      tz: Intl.DateTimeFormat().resolvedOptions().timeZone || state.city.tz
    };
    state.calc.method = recommendedMethodFor(state.city);
    saveState();
    if (onDone) onDone(pos.coords);
    else render();
  });
}

async function loadNearbyMosques(preferGps) {
  ctx.mosquesState.loading = true;
  ctx.mosquesState.error = false;
  render();
  let lat = state.city.lat;
  let lon = state.city.lon;
  let usedGps = false;

  if (preferGps && navigator.geolocation) {
    try {
      const pos = await new Promise((res, rej) => navigator.geolocation.getCurrentPosition(res, rej, { timeout: 6000 }));
      lat = pos.coords.latitude;
      lon = pos.coords.longitude;
      usedGps = true;
    } catch {}
  }

  try {
    const list = await fetchNearbyMosques(lat, lon, state.lang);
    ctx.mosquesState = {
      ...ctx.mosquesState,
      loading: false,
      error: false,
      usedGps,
      coords: { lat, lon },
      list,
      selectedId: list[0]?.id || null
    };
  } catch {
    ctx.mosquesState = { ...ctx.mosquesState, loading: false, error: true, usedGps, coords: { lat, lon } };
  }
  render();
}

async function showWebNotification(title, body, tag = "islam-prayer") {
  if (typeof Notification === "undefined" || Notification.permission !== "granted") return;
  const opts = {
    body,
    icon: "./assets/icon-192.png",
    badge: "./assets/icon-192.png",
    tag,
    renotify: true
  };
  try {
    if ("serviceWorker" in navigator) {
      const reg = await navigator.serviceWorker.getRegistration();
      if (reg && typeof reg.showNotification === "function") {
        await reg.showNotification(title, opts);
        return;
      }
    }
  } catch {}
  try {
    new Notification(title, opts);
  } catch {}
}

function triggerPrayerAlert(prayerId, forcedSoundId) {
  const cfg = state.notif.perPrayer[prayerId] || { mode: "ADHAN", soundId: "MAKKAH" };
  if (!forcedSoundId && (state.notif.masterMute || cfg.mode === "OFF")) return;
  const soundId = forcedSoundId || (cfg.mode === "DEFAULT" ? "TONE_1" : cfg.soundId);
  const snd = SOUNDS.find((s) => s.id === soundId) || SOUNDS[6];
  const isKuOrAr = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") || ["ar", "fa", "ur"].includes(state.lang);

  ctx.activeAdhanAlert = {
    prayerId,
    soundLabel: isKuOrAr ? `${snd.ku} · ${snd.subKu}` : `${snd.en} · ${snd.subEn}`
  };

  showWebNotification(
    `${t(state.lang, "appName")} · ${prayerId}`,
    `${localizedCityName(state.city, state.lang)} · ${ctx.activeAdhanAlert.soundLabel}`,
    `islam-${prayerId}`
  );

  if (forcedSoundId || cfg.mode !== "SILENT") {
    playSoundFile(soundId, `alert_${prayerId}`);
  } else {
    render();
  }
}

function checkPrayerAlerts(sched) {
  const z = sched.zoned;
  const nowMin = z.hour * 60 + z.minute;
  const dayKey = `${z.year}-${z.month}-${z.day}`;
  const pre = Number(state.notif.preReminderMin || 0);

  for (const e of sched.entries) {
    if (pre > 0 && nowMin === (e.minutes - pre)) {
      const k = `${dayKey}_${e.id}_pre_${pre}`;
      if (!firedAlerts.has(k)) {
        firedAlerts.add(k);
        showWebNotification(
          t(state.lang, "appName"),
          `${e.id} · ${pre}m (${e.formatted})`,
          `islam-pre-${e.id}`
        );
      }
    }
    if (nowMin === e.minutes) {
      const k = `${dayKey}_${e.id}_exact`;
      if (!firedAlerts.has(k)) {
        firedAlerts.add(k);
        triggerPrayerAlert(e.id);
      }
    }
  }
}

function render() {
  applyThemeAndDirection();
  const content = document.getElementById("main-content");
  const nav = document.getElementById("main-nav");
  const isTop = TOP_TABS.has(activeRoute);

  nav?.classList.toggle("hidden-nav", !isTop);
  content?.classList.toggle("no-nav", !isTop);

  if (activeRoute === "prayer") content.innerHTML = renderPrayerView(state, ctx);
  else if (activeRoute === "quran") {
    if (!ctx.quranPageCache[state.quranPage] && !ctx.quranLoading) loadQuranPage(state.quranPage);
    content.innerHTML = renderQuranView(state, ctx);
  } else if (activeRoute === "qibla") content.innerHTML = renderQiblaView(state, ctx);
  else if (activeRoute === "dhikr") content.innerHTML = renderDhikrView(state, ctx);
  else if (activeRoute === "learn") content.innerHTML = renderLearnView(state, ctx);
  else if (activeRoute === "city-search") content.innerHTML = renderCitySearchView(state, ctx);
  else if (activeRoute === "monthly") content.innerHTML = renderMonthlyView(state, ctx);
  else if (activeRoute === "calc-settings") content.innerHTML = renderCalcSettingsView(state);
  else if (activeRoute === "notif-settings") content.innerHTML = renderNotifSettingsView(state, ctx);
  else if (activeRoute === "sound-picker") content.innerHTML = renderSoundPickerView(state, ctx);
  else if (activeRoute === "mosques") content.innerHTML = renderMosquesView(state, ctx);
  else if (activeRoute === "settings") content.innerHTML = renderSettingsView(state, ctx);
  else if (activeRoute === "donate") content.innerHTML = renderDonateView(state);
  else if (activeRoute === "zakat") content.innerHTML = renderZakatView(state, ctx);
  else if (activeRoute === "zakat-send") content.innerHTML = renderZakatSendView(state, ctx);
  else if (activeRoute === "zakat-admin") content.innerHTML = renderZakatAdminView(state, ctx);

  const modalHost = document.getElementById("modal-host");
  if (modalHost) modalHost.innerHTML = renderModals(state, ctx);

  const navLabels = {
    prayer: t(state.lang, "navPrayer"),
    quran: t(state.lang, "navQuran"),
    qibla: t(state.lang, "navQibla"),
    dhikr: t(state.lang, "navDhikr"),
    learn: t(state.lang, "navLearn")
  };
  document.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.tab === activeRoute);
    const span = btn.querySelector(".nav-label");
    if (span) span.textContent = navLabels[btn.dataset.tab] || "";
  });

  if (activeRoute === "mosques" && ctx.mosquesState.viewMode === "MAP" && ctx.mosquesState.list.length) {
    requestAnimationFrame(() => {
      const c = ctx.mosquesState.coords || { lat: state.city.lat, lon: state.city.lon };
      mountMosqueLeafletMap({
        containerId: "mosque-map",
        userLat: c.lat,
        userLon: c.lon,
        mosques: ctx.mosquesState.list,
        selectedId: ctx.mosquesState.selectedId,
        defaultName: t(state.lang, "mosqueDefaultName"),
        onSelectMosque: (m) => {
          ctx.mosquesState.selectedId = m.id;
          render();
        }
      });
    });
  }

  bindEvents();
}

function bindEvents() {
  document.getElementById("subview-back-btn")?.addEventListener("click", goBack);
  document.getElementById("open-city-search")?.addEventListener("click", () => navigateTo("city-search"));
  document.getElementById("prayer-gps-btn")?.addEventListener("click", (e) => {
    e.stopPropagation();
    useGpsCity();
  });
  document.getElementById("go-mosques")?.addEventListener("click", () => navigateTo("mosques"));
  document.getElementById("go-settings")?.addEventListener("click", () => navigateTo("settings"));
  document.getElementById("go-monthly")?.addEventListener("click", () => navigateTo("monthly"));
  document.getElementById("go-zakat")?.addEventListener("click", () => navigateTo("zakat"));
  document.getElementById("stop-active-adhan")?.addEventListener("click", () => {
    stopAllAudio();
    ctx.activeAdhanAlert = null;
    render();
  });
  document.querySelectorAll("[data-nav]").forEach((el) => {
    el.addEventListener("click", () => navigateTo(el.dataset.nav));
  });
  document.querySelectorAll("[data-open-sound-prayer]").forEach((el) => {
    el.addEventListener("click", () => {
      ctx.soundPickerPrayer = el.dataset.openSoundPrayer;
      navigateTo("sound-picker");
    });
  });

  // City search
  document.getElementById("city-gps-btn")?.addEventListener("click", () => useGpsCity(() => goBack()));
  document.getElementById("city-search-input")?.addEventListener("input", (e) => {
    ctx.citySearchQuery = e.target.value;
    const resBox = document.getElementById("city-search-results");
    if (!resBox) return;
    const q = ctx.citySearchQuery.trim().toLowerCase();
    const matches = ctx.citiesCache.filter((c) =>
      `${c.name} ${c.ku || ""} ${c.ar || ""} ${c.country} ${c.countryKu || ""} ${c.aliases || ""}`.toLowerCase().includes(q)
    ).slice(0, 60);
    resBox.innerHTML = matches.map((c) => `
      <button class="list-item-btn" data-pick-city="${c.name}|${c.lat}|${c.lon}">
        <span><strong>${localizedCityName(c, state.lang)}</strong> · <small style="color:var(--ink-muted);">${c.countryKu || c.country}</small></span>
        <span style="font-size:12px; color:var(--ink-muted);">${c.tz}</span>
      </button>
    `).join("");
    bindPickCityButtons();
  });
  bindPickCityButtons();

  // Monthly
  document.getElementById("monthly-prev-btn")?.addEventListener("click", () => {
    ctx.monthlyMonth -= 1;
    if (ctx.monthlyMonth < 1) { ctx.monthlyMonth = 12; ctx.monthlyYear -= 1; }
    render();
  });
  document.getElementById("monthly-next-btn")?.addEventListener("click", () => {
    ctx.monthlyMonth += 1;
    if (ctx.monthlyMonth > 12) { ctx.monthlyMonth = 1; ctx.monthlyYear += 1; }
    render();
  });

  // Calc settings
  document.querySelectorAll("[data-calc-method]").forEach((el) => el.addEventListener("click", () => {
    state.calc.method = el.dataset.calcMethod; saveState(); render();
  }));
  document.querySelectorAll("[data-calc-madhab]").forEach((el) => el.addEventListener("click", () => {
    state.calc.madhab = el.dataset.calcMadhab; saveState(); render();
  }));
  document.querySelectorAll("[data-calc-highlat]").forEach((el) => el.addEventListener("click", () => {
    state.calc.highLatRule = el.dataset.calcHighlat; saveState(); render();
  }));
  document.querySelectorAll("[data-adj-prayer]").forEach((el) => el.addEventListener("click", () => {
    const pid = el.dataset.adjPrayer;
    const d = Number(el.dataset.adjDelta);
    const next = Math.max(-10, Math.min(10, (state.calc.adjustments[pid] || 0) + d));
    state.calc.adjustments[pid] = next;
    saveState();
    render();
  }));
  document.querySelectorAll("[data-hijri-delta]").forEach((el) => el.addEventListener("click", () => {
    state.calc.hijriOffsetDays = Math.max(-2, Math.min(2, (state.calc.hijriOffsetDays || 0) + Number(el.dataset.hijriDelta)));
    saveState();
    render();
  }));
  document.getElementById("calc-toggle-24h")?.addEventListener("click", () => {
    state.calc.use24h = !state.calc.use24h; saveState(); render();
  });

  // Notifications & Sound Picker (sync gesture calls for iOS Safari / PWA compatibility)
  document.getElementById("req-notif-perm")?.addEventListener("click", () => {
    unlockAudioPlayback();
    if (typeof Notification === "undefined") {
      showToast(t(state.lang, "notifIosNeedHomeScreen"));
      return;
    }
    try {
      const res = Notification.requestPermission((perm) => {
        if (perm === "granted") showWebNotification(t(state.lang, "appName"), t(state.lang, "permOk"), "islam-perm");
        render();
      });
      if (res && typeof res.then === "function") {
        res.then((perm) => {
          if (perm === "granted") showWebNotification(t(state.lang, "appName"), t(state.lang, "permOk"), "islam-perm");
          render();
        }).catch(() => render());
      }
    } catch {}
  });
  document.getElementById("toggle-master-mute")?.addEventListener("click", () => {
    unlockAudioPlayback();
    state.notif.masterMute = !state.notif.masterMute; saveState(); render();
  });
  document.querySelectorAll("[data-pre-rem]").forEach((el) => el.addEventListener("click", () => {
    unlockAudioPlayback();
    state.notif.preReminderMin = Number(el.dataset.preRem); saveState(); render();
  }));
  document.getElementById("notif-test-now")?.addEventListener("click", () => {
    unlockAudioPlayback();
    if (typeof Notification !== "undefined" && Notification.permission === "default") {
      Notification.requestPermission().then(() => triggerPrayerAlert(ctx.soundPickerPrayer || "FAJR", state.notif.globalSoundId)).catch(() => triggerPrayerAlert(ctx.soundPickerPrayer || "FAJR", state.notif.globalSoundId));
      return;
    }
    triggerPrayerAlert(ctx.soundPickerPrayer || "FAJR", state.notif.globalSoundId);
  });
  document.getElementById("notif-test-5s")?.addEventListener("click", () => {
    unlockAudioPlayback();
    if (ctx.test5sCountdown > 0) return;
    if (typeof Notification !== "undefined" && Notification.permission === "default") {
      Notification.requestPermission().catch(() => {});
    }
    ctx.test5sCountdown = 5;
    render();
    const timer = setInterval(() => {
      ctx.test5sCountdown -= 1;
      if (ctx.test5sCountdown <= 0) {
        clearInterval(timer);
        triggerPrayerAlert("FAJR", state.notif.globalSoundId);
      } else {
        render();
      }
    }, 1000);
  });
  document.querySelectorAll("[data-preview-prayer-sound]").forEach((el) => el.addEventListener("click", () => {
    unlockAudioPlayback();
    const pid = el.dataset.previewPrayerSound;
    const cfg = state.notif.perPrayer[pid];
    playSoundFile(cfg?.soundId || "MAKKAH", `prayer_${pid}`);
  }));
  document.querySelectorAll("[data-prayer-mode]").forEach((el) => el.addEventListener("click", () => {
    const [pid, mode] = el.dataset.prayerMode.split("|");
    state.notif.perPrayer[pid].mode = mode;
    saveState();
    render();
  }));
  document.getElementById("open-notif-settings")?.addEventListener("click", () => navigateTo("notif-settings"));
  document.querySelectorAll("[data-target-prayer]").forEach((el) => el.addEventListener("click", () => {
    ctx.soundPickerPrayer = el.dataset.targetPrayer || null;
    render();
  }));
  document.querySelectorAll("[data-sound-filter]").forEach((el) => el.addEventListener("click", () => {
    ctx.soundFilter = el.dataset.soundFilter;
    render();
  }));
  document.getElementById("sound-silent-tile")?.addEventListener("click", () => {
    stopAllAudio();
    if (ctx.soundPickerPrayer) state.notif.perPrayer[ctx.soundPickerPrayer].mode = "SILENT";
    else state.notif.masterMute = true;
    saveState();
    render();
  });
  document.querySelectorAll("[data-sound-id]").forEach((el) => el.addEventListener("click", () => {
    const sid = el.dataset.soundId;
    if (ctx.soundPickerPrayer) {
      state.notif.perPrayer[ctx.soundPickerPrayer] = { mode: "ADHAN", soundId: sid };
    } else {
      state.notif.masterMute = false;
      state.notif.globalSoundId = sid;
      for (const pid of ["FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"]) {
        state.notif.perPrayer[pid].soundId = sid;
        if (state.notif.perPrayer[pid].mode === "SILENT") state.notif.perPrayer[pid].mode = "ADHAN";
      }
    }
    saveState();
    playSoundFile(sid, sid);
  }));
  document.getElementById("stop-preview-btn")?.addEventListener("click", () => { stopAllAudio(); render(); });

  // Quran
  document.getElementById("quran-open-index")?.addEventListener("click", () => { ctx.modal = "quranIndex"; render(); });
  document.getElementById("quran-open-appearance")?.addEventListener("click", () => { countCachedQuranPages(); ctx.modal = "quranAppearance"; render(); });
  document.getElementById("quran-prev-btn")?.addEventListener("click", () => {
    if (state.quranPage > 1) { stopAllAudio(); state.quranPage -= 1; saveState(); loadQuranPage(state.quranPage); }
  });
  document.getElementById("quran-next-btn")?.addEventListener("click", () => {
    if (state.quranPage < 604) { stopAllAudio(); state.quranPage += 1; saveState(); loadQuranPage(state.quranPage); }
  });
  document.getElementById("quran-save-pos")?.addEventListener("click", () => {
    const ayahs = ctx.quranPageCache[state.quranPage] || [];
    const cur = ayahs[ctx.playingAyahIndex] || ayahs[0];
    if (cur) state.quranSavedAyahKey = `${cur.surah}:${cur.ayah}`;
    if (!state.quranBookmarks.includes(state.quranPage)) state.quranBookmarks.push(state.quranPage);
    saveState();
    showToast(`${t(state.lang, "quranSavedConfirmation")} (${t(state.lang, "quranPage")} ${state.quranPage})`);
    render();
  });
  document.getElementById("quran-toggle-bookmark")?.addEventListener("click", () => {
    const has = state.quranBookmarks.includes(state.quranPage);
    state.quranBookmarks = has ? state.quranBookmarks.filter((p) => p !== state.quranPage) : [...state.quranBookmarks, state.quranPage];
    saveState();
    render();
  });
  document.getElementById("quran-play-btn")?.addEventListener("click", () => playQuranFrom(0));
  document.getElementById("quran-stop-btn")?.addEventListener("click", () => { stopAllAudio(); render(); });
  document.getElementById("quran-stop-end-btn")?.addEventListener("click", () => {
    state.quranStopAtAyahEnd = !state.quranStopAtAyahEnd; saveState(); render();
  });
  document.getElementById("quran-repeat-btn")?.addEventListener("click", () => {
    const order = ["OFF", "AYAH", "PAGE"];
    state.quranRepeat = order[(order.indexOf(state.quranRepeat) + 1) % order.length];
    saveState();
    render();
  });
  document.querySelectorAll("[data-quran-reciter]").forEach((el) => el.addEventListener("click", () => {
    state.quranReciterId = el.dataset.quranReciter; saveState();
    if (ctx.playingAyahIndex >= 0) playQuranFrom(ctx.playingAyahIndex);
    else render();
  }));
  document.querySelectorAll("[data-ayah-idx]").forEach((el) => el.addEventListener("click", () => openAyahDetailModal(Number(el.dataset.ayahIdx))));

  // Qibla
  document.getElementById("qibla-gps-btn")?.addEventListener("click", () => useGpsCity());
  document.getElementById("enable-compass-btn")?.addEventListener("click", async () => {
    if (typeof DeviceOrientationEvent !== "undefined" && typeof DeviceOrientationEvent.requestPermission === "function") {
      const res = await DeviceOrientationEvent.requestPermission().catch(() => "denied");
      if (res !== "granted") return;
    }
    ctx.compassActive = true;
    window.addEventListener("deviceorientation", (ev) => {
      ctx.compassHeading = ev.webkitCompassHeading ?? (ev.alpha != null ? 360 - ev.alpha : 0);
      const needle = document.querySelector(".qibla-needle");
      if (needle) {
        const bearing = Math.round(computeQiblaBearing(state.city.lat, state.city.lon));
        needle.style.transform = `rotate(${Math.round(bearing - ctx.compassHeading)}deg)`;
      }
    });
    render();
  });

  // Dhikr & Tasbih
  document.querySelectorAll("[data-dhikr-cat]").forEach((el) => el.addEventListener("click", () => {
    ctx.dhikrCategory = el.dataset.dhikrCat; render();
  }));
  document.querySelectorAll("[data-tasbih-phrase]").forEach((el) => el.addEventListener("click", () => {
    state.tasbihPhraseIdx = Number(el.dataset.tasbihPhrase); state.tasbihCount = 0; saveState(); render();
  }));
  document.getElementById("tasbih-tap-btn")?.addEventListener("click", () => {
    navigator.vibrate?.(18);
    state.tasbihCount += 1; state.tasbihToday += 1; state.tasbihTotal += 1; saveState(); render();
  });
  document.getElementById("tasbih-reset-btn")?.addEventListener("click", () => {
    state.tasbihCount = 0; saveState(); render();
  });
  document.querySelectorAll("[data-dhikr-audio]").forEach((el) => el.addEventListener("click", () => {
    const id = el.dataset.dhikrAudio;
    if (ctx.playingDhikrId === id) { stopAllAudio(); render(); return; }
    const item = ctx.adhkarCache.find((x) => x.id === id);
    if (!item) return;
    const reciter = RECITERS.find((r) => r.id === state.quranReciterId) || RECITERS[0];
    const codes = item.ayahCodes || [];
    if (item.audioUrl) {
      stopAllAudio(); ctx.playingDhikrId = id; audioPlayer.src = item.audioUrl;
      audioPlayer.onended = () => { ctx.playingDhikrId = null; render(); };
      audioPlayer.play().catch(() => {}); render();
    } else if (codes.length) {
      let ci = 0;
      stopAllAudio(); ctx.playingDhikrId = id;
      const playNextCode = () => {
        if (ci >= codes.length) { ctx.playingDhikrId = null; render(); return; }
        audioPlayer.src = `https://everyayah.com/data/${reciter.folder}/${codes[ci++]}.mp3`;
        audioPlayer.onended = playNextCode;
        audioPlayer.play().catch(() => { ctx.playingDhikrId = null; render(); });
      };
      playNextCode();
      render();
    }
  }));

  // Learn
  document.querySelectorAll("[data-learn-tab]").forEach((el) => el.addEventListener("click", () => {
    ctx.learnTab = el.dataset.learnTab; render();
  }));
  document.querySelectorAll("[data-speak]").forEach((el) => el.addEventListener("click", () => {
    if (!speakArabic(el.dataset.speak)) showToast("Speech unavailable");
  }));
  document.querySelectorAll("[data-learn-toggle]").forEach((el) => el.addEventListener("click", () => {
    const id = el.dataset.learnToggle;
    const set = new Set(state.learnCompleted || []);
    if (set.has(id)) set.delete(id); else set.add(id);
    state.learnCompleted = [...set];
    saveState();
    render();
  }));
  document.querySelectorAll("[data-quiz-opt]").forEach((el) => el.addEventListener("click", () => {
    const idx = Number(el.dataset.quizOpt);
    const qz = ctx.quiz;
    if (qz.selected !== null) return;
    qz.selected = idx;
    if (idx === qz.questions[qz.index].correctIndex) qz.score += 1;
    render();
  }));
  document.getElementById("quiz-next-btn")?.addEventListener("click", () => {
    const qz = ctx.quiz;
    if (qz.index + 1 < qz.questions.length) { qz.index += 1; qz.selected = null; }
    else {
      qz.finished = true;
      const pct = Math.round((qz.score / qz.questions.length) * 100);
      if (pct > (state.bestQuizPercent || 0)) { state.bestQuizPercent = pct; saveState(); }
    }
    render();
  });
  document.getElementById("quiz-restart-btn")?.addEventListener("click", () => {
    ctx.quiz = { questions: generateQuiz(8), index: 0, score: 0, selected: null, finished: false };
    render();
  });

  // Mosques
  document.getElementById("mosques-refresh-btn")?.addEventListener("click", () => loadNearbyMosques(true));
  document.getElementById("mosques-retry-btn")?.addEventListener("click", () => loadNearbyMosques(false));
  document.querySelectorAll("[data-mosque-view]").forEach((el) => el.addEventListener("click", () => {
    ctx.mosquesState.viewMode = el.dataset.mosqueView;
    if (ctx.mosquesState.viewMode !== "MAP") destroyMosqueMap();
    render();
  }));
  document.querySelectorAll("[data-select-mosque]").forEach((el) => el.addEventListener("click", () => {
    ctx.mosquesState.selectedId = el.dataset.selectMosque; render();
  }));
  document.getElementById("map-zoom-in")?.addEventListener("click", () => zoomMosqueMap(1));
  document.getElementById("map-zoom-out")?.addEventListener("click", () => zoomMosqueMap(-1));
  document.getElementById("map-recenter")?.addEventListener("click", () => {
    const c = ctx.mosquesState.coords || { lat: state.city.lat, lon: state.city.lon };
    recenterMosqueMap(c.lat, c.lon);
  });

  // Settings, Donate & Zakat
  document.getElementById("go-tasbih-shortcut")?.addEventListener("click", () => {
    ctx.dhikrCategory = "tasbih"; navigateTo("dhikr");
  });
  document.getElementById("open-lang-modal")?.addEventListener("click", () => { ctx.modal = "language"; render(); });
  document.getElementById("open-appearance-modal")?.addEventListener("click", () => { countCachedQuranPages(); ctx.modal = "appearance"; render(); });
  document.querySelectorAll("[data-info-modal]").forEach((el) => el.addEventListener("click", () => {
    ctx.infoType = el.dataset.infoModal; ctx.modal = "info"; render();
  }));
  document.getElementById("copy-fib-btn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText("07504852195"); showToast(t(state.lang, "copied"));
  });
  document.getElementById("share-fib-btn")?.addEventListener("click", () => {
    if (navigator.share) navigator.share({ title: t(state.lang, "donateTitle"), text: "First Iraqi Bank (FIB): 07504852195" }).catch(() => {});
    else { navigator.clipboard?.writeText("07504852195"); showToast(t(state.lang, "copied")); }
  });
  document.getElementById("zakat-signin-btn")?.addEventListener("click", async () => {
    try {
      const user = await signInZakatGoogle();
      if (user) {
        ctx.zakatUser = user;
        await refreshZakatUserLists();
        await fetchZakatSummary();
        render();
      }
    } catch (err) {
      if (err?.code === "auth/unauthorized-domain") {
        showToast(`Authorize ${location.hostname} in Firebase Auth`);
      } else if (err?.code !== "auth/popup-closed-by-user") {
        showToast(err?.message || "Google Sign-In failed");
      }
    }
  });
  document.getElementById("zakat-signout-btn")?.addEventListener("click", async () => {
    await signOutZakat().catch(() => {});
    ctx.zakatUser = null;
    ctx.zakatMySubmissions = [];
    ctx.zakatAdminSubmissions = [];
    render();
  });
  document.getElementById("zakat-name-input")?.addEventListener("input", (e) => { ctx.zakatForm.name = e.target.value; });
  document.getElementById("zakat-amount-input")?.addEventListener("input", (e) => { ctx.zakatForm.amount = e.target.value; });
  document.getElementById("zakat-note-input")?.addEventListener("input", (e) => { ctx.zakatForm.note = e.target.value; });
  document.querySelectorAll("[data-zakat-preset]").forEach((el) => el.addEventListener("click", () => {
    ctx.zakatForm.amount = el.dataset.zakatPreset; render();
  }));
  document.getElementById("zakat-file-input")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    ctx.zakatForm.file = file;
    ctx.zakatForm.previewUrl = URL.createObjectURL(file);
    render();
  });
  document.getElementById("zakat-submit-web")?.addEventListener("click", async () => {
    if (ctx.zakatSubmitting) return;
    const name = (ctx.zakatForm.name || ctx.zakatUser?.displayName || "").trim();
    const amount = Number(ctx.zakatForm.amount);
    if (!name || !Number.isFinite(amount) || amount <= 0 || !ctx.zakatForm.file) {
      showToast("Fill name, IQD amount, and receipt screenshot");
      return;
    }
    ctx.zakatSubmitting = true;
    render();
    try {
      const b64 = await compressReceiptToBase64(ctx.zakatForm.file);
      await submitZakatReceipt({
        donorName: name,
        amountIqd: amount,
        note: ctx.zakatForm.note,
        screenshotBase64: b64
      });
      ctx.zakatForm = { name: "", amount: "", note: "", previewUrl: "", file: null };
      showToast(t(state.lang, "zakatReceiptSent"));
      await refreshZakatUserLists();
    } catch (err) {
      showToast(err?.message || "Submit failed");
    } finally {
      ctx.zakatSubmitting = false;
      render();
    }
  });
  document.querySelectorAll("[data-delete-my-sub]").forEach((el) => el.addEventListener("click", async () => {
    try {
      await deletePendingSubmission(el.dataset.deleteMySub);
      await refreshZakatUserLists();
    } catch (err) {
      showToast(err?.message || "Delete failed");
    }
  }));
  document.querySelectorAll("[data-zoom-receipt]").forEach((el) => el.addEventListener("click", () => {
    ctx.zoomReceiptUrl = el.dataset.zoomReceipt;
    ctx.modal = "receiptZoom";
    render();
  }));
  document.querySelectorAll("[data-admin-filter]").forEach((el) => el.addEventListener("click", () => {
    ctx.zakatAdminFilter = el.dataset.adminFilter;
    render();
  }));
  document.getElementById("admin-refresh-btn")?.addEventListener("click", async () => {
    await fetchZakatSummary();
    await refreshZakatUserLists();
  });
  document.getElementById("admin-save-fund-btn")?.addEventListener("click", async () => {
    const addRaw = document.getElementById("admin-add-amount")?.value?.trim();
    const exactRaw = document.getElementById("admin-exact-total")?.value?.trim();
    const noteRaw = document.getElementById("admin-ramadan-note")?.value ?? null;
    try {
      await updateFundSummary({
        addAmountIqd: addRaw ? Number(addRaw) : null,
        exactTotalIqd: exactRaw ? Number(exactRaw) : null,
        ramadanNote: noteRaw
      });
      showToast("✓ Updated");
      await fetchZakatSummary();
    } catch (err) {
      showToast(err?.message || "Update failed");
    }
  });
  document.querySelectorAll("[data-admin-approve]").forEach((el) => el.addEventListener("click", async () => {
    try {
      await approveZakatSubmission(el.dataset.adminApprove);
      showToast("✓ Approved");
      await fetchZakatSummary();
      await refreshZakatUserLists();
    } catch (err) {
      showToast(err?.message || "Approve failed");
    }
  }));
  document.querySelectorAll("[data-admin-reject]").forEach((el) => el.addEventListener("click", async () => {
    try {
      await rejectZakatSubmission(el.dataset.adminReject);
      showToast("Rejected");
      await refreshZakatUserLists();
    } catch (err) {
      showToast(err?.message || "Reject failed");
    }
  }));
  document.querySelectorAll("[data-admin-delete]").forEach((el) => el.addEventListener("click", async () => {
    try {
      await deleteAdminSubmission(el.dataset.adminDelete);
      await refreshZakatUserLists();
    } catch (err) {
      showToast(err?.message || "Delete failed");
    }
  }));

  // Modals
  document.getElementById("close-modal-btn")?.addEventListener("click", () => { ctx.modal = null; render(); });
  document.getElementById("modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "modal-backdrop") { ctx.modal = null; render(); }
  });
  document.querySelectorAll("[data-qindex-tab]").forEach((el) => el.addEventListener("click", () => {
    ctx.quranIndexTab = el.dataset.qindexTab; render();
  }));
  document.querySelectorAll("[data-jump-page]").forEach((el) => el.addEventListener("click", () => {
    stopAllAudio(); state.quranPage = Number(el.dataset.jumpPage) || 1; ctx.modal = null; saveState(); loadQuranPage(state.quranPage);
  }));
  document.getElementById("quran-search-input")?.addEventListener("input", (e) => {
    ctx.quranSearchQuery = e.target.value;
    render();
    document.getElementById("quran-search-input")?.focus();
  });
  document.querySelectorAll("[data-mushaf-palette]").forEach((el) => el.addEventListener("click", () => {
    state.quranPalette = el.dataset.mushafPalette; saveState(); render();
  }));
  document.querySelectorAll("[data-quran-font]").forEach((el) => el.addEventListener("click", () => {
    state.quranFont = el.dataset.quranFont; saveState(); render();
  }));
  document.querySelectorAll("[data-qfont-delta]").forEach((el) => el.addEventListener("click", () => {
    state.quranFontSize = Math.max(18, Math.min(36, state.quranFontSize + Number(el.dataset.qfontDelta)));
    saveState(); render();
  }));
  document.getElementById("cache-all-quran-btn")?.addEventListener("click", cacheAllQuranPages);
  document.getElementById("clear-quran-cache-btn")?.addEventListener("click", clearQuranCache);
  document.getElementById("ayah-play-from-here")?.addEventListener("click", () => {
    const idx = ctx.selectedAyah?.idx ?? 0; ctx.modal = null; playQuranFrom(idx);
  });
  document.getElementById("ayah-save-stop")?.addEventListener("click", () => {
    const a = ctx.selectedAyah;
    if (a) state.quranSavedAyahKey = `${a.surah}:${a.ayah}`;
    if (!state.quranBookmarks.includes(state.quranPage)) state.quranBookmarks.push(state.quranPage);
    saveState(); ctx.modal = null; showToast(t(state.lang, "quranSavedConfirmation")); render();
  });
  document.getElementById("ayah-copy-btn")?.addEventListener("click", () => {
    const a = ctx.selectedAyah;
    if (a) navigator.clipboard?.writeText(`${a.text} ﴿${a.ayah}﴾`);
    showToast(t(state.lang, "copied"));
  });
  document.querySelectorAll("[data-pick-lang]").forEach((el) => el.addEventListener("click", () => {
    state.lang = el.dataset.pickLang; ctx.modal = null; saveState(); render();
  }));
  document.querySelectorAll("[data-set-theme]").forEach((el) => el.addEventListener("click", () => {
    state.theme = el.dataset.setTheme; saveState(); render();
  }));
}

function bindPickCityButtons() {
  document.querySelectorAll("[data-pick-city]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const [name, lat, lon] = btn.dataset.pickCity.split("|");
      const picked = ctx.citiesCache.find((c) => c.name === name && String(c.lat) === lat && String(c.lon) === lon);
      if (picked) {
        state.city = picked;
        state.calc.method = recommendedMethodFor(picked);
        saveState();
      }
      goBack();
    });
  });
}

document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    routeStack = [];
    stopAllAudio();
    if (activeRoute === "mosques") destroyMosqueMap();
    activeRoute = btn.dataset.tab;
    history.replaceState(null, "", `#${activeRoute}`);
    render();
  });
});

setInterval(() => {
  const sched = calculateDaySchedule(new Date(), state.city, state.calc);
  checkPrayerAlerts(sched);
  if (activeRoute !== "prayer" || ctx.modal) return;
  const clk = document.getElementById("live-clock");
  const cd = document.getElementById("live-countdown");
  const pg = document.getElementById("live-progress");
  if (clk) clk.textContent = sched.clockFormatted;
  if (cd) cd.textContent = `${t(state.lang, "timeRemaining")} ${formatDuration(sched.remainingSec)}`;
  if (pg) pg.style.width = `${Math.round(sched.progress * 100)}%`;
}, 1000);

// Boot with fail-safe splash dismiss and corrupted-storage recovery
setTimeout(() => {
  document.getElementById("splash-overlay")?.classList.add("fade-out");
}, 950);

try {
  countCachedQuranPages();
  render();
  window.__ISLAM_APP_READY__ = true;
} catch {
  try { localStorage.removeItem(STORAGE_KEY); } catch {}
  state = deepClone(defaultState);
  activeRoute = "prayer";
  render();
  window.__ISLAM_APP_READY__ = true;
}

fetchCities();
fetchDhikrData();
fetchLocalMushaf();
fetchZakatSummary();

initZakatFirebase((user) => {
  ctx.zakatUser = user;
  refreshZakatUserLists();
  if (["zakat", "zakat-send", "zakat-admin"].includes(activeRoute)) render();
});

if ("serviceWorker" in navigator) {
  navigator.serviceWorker
    .register("./sw.js")
    .then((reg) => {
      reg.update().catch(() => {});
    })
    .catch(() => {});
}
