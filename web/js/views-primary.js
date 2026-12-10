import { JUZ_PAGES, RECITERS, SURAHS, t } from "./i18n.js";
import { LEARN_HARAKAT, LEARN_LETTERS, LEARN_TAJWEED, TOTAL_LESSONS } from "./learn-data.js";
import { calculateDaySchedule, computeDistanceKm, computeQiblaBearing } from "./prayer-calc.js";

export const TASBIH_PHRASES = [
  { ar: "سُبْحَانَ اللَّهِ", tr: "SubhanAllah" },
  { ar: "الْحَمْدُ لِلَّهِ", tr: "Alhamdulillah" },
  { ar: "اللَّهُ أَكْبَرُ", tr: "Allahu Akbar" },
  { ar: "أَسْتَغْفِرُ اللَّهَ", tr: "Astaghfirullah" },
  { ar: "لَا إِلَٰهَ إِلَّا اللَّهُ", tr: "La ilaha illallah" }
];

export function esc(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

export function localizedCityName(city, lang) {
  if (!city) return "Duhok";
  if (lang.startsWith("kmr") || lang.startsWith("ckb")) return city.ku || city.name;
  if (lang === "ar") return city.ar || city.name;
  return city.name;
}

export function formatDuration(sec) {
  const sAll = Math.max(0, Math.floor(sec));
  const h = Math.floor(sAll / 3600);
  const m = Math.floor((sAll % 3600) / 60);
  const s = sAll % 60;
  return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

export function formatHijriDate(dateObj, lang, hijriOffsetDays = 0) {
  try {
    const shifted = new Date(dateObj.getTime() + Number(hijriOffsetDays || 0) * 86400000);
    const loc = lang === "en" ? "en-u-ca-islamic-umalqura" : "ar-SA-u-ca-islamic-umalqura";
    return new Intl.DateTimeFormat(loc, { day: "numeric", month: "long", year: "numeric" }).format(shifted);
  } catch {
    return "";
  }
}

export function formatGregorianDate(dateObj, lang, tz) {
  try {
    const locale = lang === "kmr-Arab" ? "ckb-IQ" : lang;
    return new Intl.DateTimeFormat(locale, {
      weekday: "long",
      day: "numeric",
      month: "short",
      year: "numeric",
      timeZone: tz || "Asia/Baghdad"
    }).format(dateObj);
  } catch {
    return dateObj.toDateString();
  }
}

export function getPrayerLabels(lang) {
  return {
    FAJR: t(lang, "fajr"),
    SUNRISE: t(lang, "sunrise"),
    DHUHR: t(lang, "dhuhr"),
    ASR: t(lang, "asr"),
    MAGHRIB: t(lang, "maghrib"),
    ISHA: t(lang, "isha")
  };
}

const ICONS = {
  gps: `<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor" aria-hidden="true"><path d="M12,8A4,4 0 0,0 8,12A4,4 0 0,0 12,16A4,4 0 0,0 16,12A4,4 0 0,0 12,8M20.94,11A8.994,8.994 0 0,0 13,3.06V1H11V3.06A8.994,8.994 0 0,0 3.06,11H1V13H3.06A8.994,8.994 0 0,0 11,20.94V23H13V20.94A8.994,8.994 0 0,0 20.94,13H23V11H20.94M12,19A7,7 0 0,1 5,12A7,7 0 0,1 12,5A7,7 0 0,1 19,12A7,7 0 0,1 12,19Z"/></svg>`,
  mosque: `<svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true"><path d="M12,2C9.5,4.2 8,6.5 8,9H16C16,6.5 14.5,4.2 12,2ZM4,9V21H7V13H17V21H20V9H18V12H6V9H4ZM10,21V16.5C10,15.4 10.9,14.5 12,14.5C13.1,14.5 14,15.4 14,16.5V21H10Z"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true"><path d="M19.14,12.94C19.18,12.64 19.2,12.33 19.2,12C19.2,11.68 19.18,11.36 19.13,11.06L21.16,9.48C21.34,9.34 21.39,9.07 21.28,8.87L19.36,5.55C19.24,5.33 18.99,5.26 18.77,5.33L16.38,6.29C15.88,5.91 15.35,5.59 14.76,5.35L14.4,2.81C14.36,2.57 14.16,2.4 13.92,2.4H10.08C9.84,2.4 9.65,2.57 9.61,2.81L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33C5.02,5.25 4.77,5.33 4.65,5.55L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48L4.89,11.06C4.84,11.36 4.8,11.69 4.8,12C4.8,12.31 4.82,12.64 4.87,12.94L2.84,14.52C2.66,14.66 2.61,14.93 2.72,15.13L4.64,18.45C4.76,18.67 5.01,18.74 5.23,18.67L7.62,17.71C8.12,18.09 8.65,18.41 9.24,18.65L9.6,21.19C9.65,21.43 9.84,21.6 10.08,21.6H13.92C14.16,21.6 14.36,21.43 14.4,21.19L14.76,18.65C15.35,18.41 15.89,18.08 16.38,17.71L18.77,18.67C18.99,18.75 19.24,18.67 19.36,18.45L21.28,15.13C21.4,14.91 21.34,14.66 21.15,14.52L19.14,12.94M12,15.6A3.6,3.6 0 0,1 8.4,12A3.6,3.6 0 0,1 12,8.4A3.6,3.6 0 0,1 15.6,12A3.6,3.6 0 0,1 12,15.6Z"/></svg>`,
  bell: `<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor" aria-hidden="true"><path d="M12,22A2,2 0 0,0 14,20H10A2,2 0 0,0 12,22M18,16V11C18,7.93 16.36,5.36 13.5,4.68V4A1.5,1.5 0 0,0 12,2.5A1.5,1.5 0 0,0 10.5,4V4.68C7.63,5.36 6,7.92 6,11V16L4,18V19H20V18L18,16Z"/></svg>`,
  bellOff: `<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor" aria-hidden="true"><path d="M20.84,22.73L17.11,19H4V18L6,16V11C6,9.5 6.4,8.1 7.1,6.9L1.11,0.92L2.39,-0.35L22.11,19.38L20.84,22.73M18,14.8V11C18,7.93 16.36,5.36 13.5,4.68V4A1.5,1.5 0 0,0 12,2.5A1.5,1.5 0 0,0 10.5,4V4.68C10.11,4.77 9.74,4.9 9.4,5.08L18,13.68V14.8M12,22A2,2 0 0,0 14,20H10A2,2 0 0,0 12,22Z"/></svg>`,
  calendar: `<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor" aria-hidden="true"><path d="M19,19H5V8H19M16,1V3H8V1H6V3H5C3.89,3 3,3.89 3,5V19A2,2 0 0,0 5,21H19A2,2 0 0,0 21,19V5C21,3.89 20.1,3 19,3H18V1"/></svg>`,
  heart: `<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor" aria-hidden="true"><path d="M12,21.35L10.55,20.03C5.4,15.36 2,12.27 2,8.5C2,5.41 4.42,3 7.5,3C9.24,3 10.91,3.81 12,5.08C13.09,3.81 14.76,3 16.5,3C19.58,3 22,5.41 22,8.5C22,12.27 18.6,15.36 13.45,20.03L12,21.35Z"/></svg>`
};

export function renderPrayerView(state, ctx) {
  const now = new Date();
  const sched = calculateDaySchedule(now, state.city, state.calc);
  const labels = getPrayerLabels(state.lang);

  const alertBanner = ctx.activeAdhanAlert ? `
    <div class="active-adhan-banner">
      <div>
        <div style="font-weight:800; color:var(--secondary);">${esc(labels[ctx.activeAdhanAlert.prayerId] || ctx.activeAdhanAlert.prayerId)}</div>
        <div style="font-size:12.5px; color:var(--ink-muted);">${esc(ctx.activeAdhanAlert.soundLabel)}</div>
      </div>
      <button class="pill-btn danger" id="stop-active-adhan">${t(state.lang, "stopAudio")}</button>
    </div>
  ` : "";

  const rowsHtml = sched.entries.map((e) => {
    const pCfg = state.notif?.perPrayer?.[e.id] || { mode: "ADHAN", soundId: "MAKKAH" };
    const isMuted = state.notif?.masterMute || pCfg.mode === "OFF" || pCfg.mode === "SILENT";
    return `
      <div class="prayer-row ${e.isNext ? "is-next" : ""}" data-open-sound-prayer="${e.id}">
        <span class="prayer-name">${labels[e.id]}</span>
        ${e.isNext ? `<span class="next-badge"><span class="next-dot"></span>${t(state.lang, "nextPrayer")}</span>` : ""}
        <span class="prayer-time">${e.formatted}</span>
        <span class="bell-circle" title="${esc(pCfg.mode)}">${isMuted ? ICONS.bellOff : ICONS.bell}</span>
      </div>
    `;
  }).join("");

  return `
    <div class="location-pill-bar">
      <div class="location-pill" id="open-city-search">
        <button class="gps-square-btn" id="prayer-gps-btn" type="button" aria-label="${t(state.lang, "useGps")}">${ICONS.gps}</button>
        <span class="city-badge-inner">${esc(localizedCityName(state.city, state.lang))}</span>
      </div>
      <div style="display:flex; gap:8px;">
        <button class="circle-icon-btn" id="go-mosques" aria-label="${t(state.lang, "mosquesTitle")}">${ICONS.mosque}</button>
        <button class="circle-icon-btn" id="go-settings" aria-label="${t(state.lang, "navSettings")}">${ICONS.settings}</button>
      </div>
    </div>

    ${alertBanner}

    <div class="clock-hero-center">
      <div class="clock-display" id="live-clock">${sched.clockFormatted}</div>
      <div class="dates-line">
        <span style="color:var(--ink-muted);">${esc(formatGregorianDate(now, state.lang, state.city.tz))}</span>
        <span class="dot-sep"></span>
        <span style="color:var(--secondary); font-weight:700;">${esc(formatHijriDate(now, state.lang, state.calc.hijriOffsetDays))}</span>
      </div>
    </div>

    <div class="countdown-card">
      <div class="progress-bar">
        <div class="progress-fill" id="live-progress" style="width:${Math.round(sched.progress * 100)}%"></div>
      </div>
      <div class="countdown-meta">
        <span style="color:var(--ink-muted);">${labels[sched.prevId]} ${sched.prevTime}</span>
        <span style="font-weight:800; color:var(--primary);" id="live-countdown">${t(state.lang, "timeRemaining")} ${formatDuration(sched.remainingSec)}</span>
        <span style="color:var(--secondary); font-weight:700;">${labels[sched.nextId]} ${sched.nextTime}</span>
      </div>
    </div>

    <div class="prayer-list">${rowsHtml}</div>

    <button class="banner-row-btn" id="go-monthly">
      <span class="banner-icon-box">${ICONS.calendar}</span>
      <span style="flex:1;">
        <div style="font-weight:700; font-size:15px;">${t(state.lang, "monthlyTable")}</div>
        <div style="font-size:12.5px; color:var(--ink-muted);">${esc(localizedCityName(state.city, state.lang))}</div>
      </span>
      <span style="color:var(--secondary); font-weight:800;">›</span>
    </button>

    <button class="banner-row-btn card-gold" id="go-zakat">
      <span class="banner-icon-box">${ICONS.heart}</span>
      <span style="flex:1;">
        <div style="font-weight:800; font-size:15.5px; color:var(--secondary);">${t(state.lang, "zakatTitle")}</div>
        <div style="font-size:12.5px; color:var(--ink-muted);">${ctx.zakatData.loaded ? `${ctx.zakatData.totalAmountIqd.toLocaleString()} IQD · ` : ""}${t(state.lang, "zakatSubtitleShort")}</div>
      </span>
      <span style="color:var(--secondary); font-weight:800;">›</span>
    </button>
  `;
}

export function renderQuranView(state, ctx) {
  const ayahs = ctx.quranPageCache[state.quranPage];
  const primarySurah = [...SURAHS].reverse().find((s) => s[3] <= state.quranPage) || SURAHS[0];
  let currentJuz = 1;
  for (let i = 0; i < JUZ_PAGES.length; i++) {
    if (JUZ_PAGES[i] <= state.quranPage) currentJuz = i + 1;
  }
  const bookmarked = (state.quranBookmarks || []).includes(state.quranPage);
  const reciter = RECITERS.find((r) => r.id === state.quranReciterId) || RECITERS[0];

  let bodyHtml = `<p style="text-align:center; padding:42px 0; color:var(--ink-muted);">${t(state.lang, "loadingQuran")}</p>`;
  if (ayahs && ayahs.length) {
    let lastSurahOnPage = null;
    const blocks = [];
    let currentRuns = [];
    const flushRuns = () => {
      if (currentRuns.length) {
        blocks.push(`<div class="ayah-block" style="font-family:'${state.quranFont}', 'Amiri', serif; font-size:${state.quranFontSize}px;">${currentRuns.join(" ")}</div>`);
        currentRuns = [];
      }
    };
    ayahs.forEach((a, idx) => {
      if (a.surah !== lastSurahOnPage && a.ayah === 1) {
        flushRuns();
        const sMeta = SURAHS.find((s) => s[0] === a.surah);
        blocks.push(`
          <div class="surah-ornament">
            <h3>سورة ${esc(sMeta ? sMeta[1] : a.surahName)}</h3>
            <div style="font-size:12px; opacity:0.85;">${esc(sMeta ? sMeta[2] : "")} · ${t(state.lang, "quranPage")} ${state.quranPage}/604 · ${t(state.lang, "quranJuz")} ${a.juz || currentJuz}</div>
          </div>
        `);
      }
      lastSurahOnPage = a.surah;
      const key = `${a.surah}:${a.ayah}`;
      const isPlayingThis = idx === ctx.playingAyahIndex;
      const isSaved = state.quranSavedAyahKey === key;
      const cls = isPlayingThis ? "active-ayah" : (isSaved ? "saved-ayah" : "");
      currentRuns.push(
        `<span class="ayah-span ${cls}" data-ayah-idx="${idx}">${esc(a.text)}<span class="ayah-num">﴿${a.ayah}﴾</span></span>`
      );
    });
    flushRuns();
    bodyHtml = blocks.join("");
  }

  const repeatLabel = state.quranRepeat === "AYAH"
    ? t(state.lang, "quranRepeatAyah")
    : (state.quranRepeat === "PAGE" ? t(state.lang, "quranRepeatPage") : t(state.lang, "quranRepeatOff"));

  return `
    <div class="top-bar">
      <div style="display:flex; gap:6px;">
        <button class="pill-btn" id="quran-open-index">☰ ${esc(primarySurah[1])}</button>
        <button class="pill-btn" id="quran-open-appearance" aria-label="${t(state.lang, "quranAppearance")}">Aa</button>
      </div>
      <div style="display:flex; gap:6px;">
        <button class="pill-btn emerald" id="quran-save-pos">💾 ${t(state.lang, "quranSavePos")}</button>
        <button class="pill-btn ${bookmarked ? "gold" : ""}" id="quran-toggle-bookmark" aria-label="Bookmark">🔖</button>
      </div>
    </div>

    <div class="card" style="margin-bottom:10px; display:flex; align-items:center; justify-content:space-between; gap:8px;">
      <button class="pill-btn" id="quran-prev-btn">◀</button>
      <div style="text-align:center;">
        <div style="font-weight:800; color:var(--secondary);">${esc(primarySurah[1])} · ${t(state.lang, "quranJuz")} ${currentJuz}</div>
        <div style="font-size:12px; color:var(--ink-muted);">${t(state.lang, "quranPage")} ${state.quranPage} / 604</div>
      </div>
      <button class="pill-btn" id="quran-next-btn">▶</button>
    </div>

    <div class="mushaf-frame mushaf-${state.quranPalette}" style="margin-bottom:12px;">
      ${bodyHtml}
    </div>

    <div class="card card-gold" style="display:grid; gap:10px;">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; flex-wrap:wrap;">
        <div>
          <div style="font-size:11.5px; color:var(--ink-muted);">${t(state.lang, "quranReciter")}</div>
          <div style="font-weight:800; color:var(--secondary);">${esc(reciter.name)}</div>
        </div>
        <div style="display:flex; gap:6px;">
          ${ctx.playingAyahIndex >= 0
            ? `<button class="pill-btn danger" id="quran-stop-btn">⏹ ${t(state.lang, "quranPause")}</button>`
            : `<button class="pill-btn emerald" id="quran-play-btn">▶ ${t(state.lang, "quranPlayPage")}</button>`
          }
        </div>
      </div>
      <div class="chip-row" style="padding:0;">
        ${RECITERS.map((r) => `
          <button class="pill-btn ${r.id === state.quranReciterId ? "gold" : ""}" data-quran-reciter="${r.id}">${esc(r.short)}</button>
        `).join("")}
      </div>
      <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <button class="pill-btn ${state.quranStopAtAyahEnd ? "gold" : ""}" id="quran-stop-end-btn">⏸ ${t(state.lang, "quranStopAyahEnd")}</button>
        <button class="pill-btn ${state.quranRepeat !== "OFF" ? "gold" : ""}" id="quran-repeat-btn">🔁 ${repeatLabel}</button>
      </div>
    </div>
  `;
}

export function renderQiblaView(state, ctx) {
  const bearing = Math.round(computeQiblaBearing(state.city.lat, state.city.lon));
  const distKm = computeDistanceKm(state.city.lat, state.city.lon);
  const needleRot = Math.round(bearing - ctx.compassHeading);

  return `
    <div class="top-bar">
      <h2 class="page-title">${t(state.lang, "qiblaTitle")}</h2>
      <button class="pill-btn" id="qibla-gps-btn">${ICONS.gps} ${t(state.lang, "useGps")}</button>
    </div>

    <div class="card card-gold" style="text-align:center; display:grid; gap:12px;">
      <div style="font-size:14px; color:var(--ink-muted);">${esc(localizedCityName(state.city, state.lang))} · ${bearing}°</div>
      <div class="qibla-dial-wrap">
        <div class="qibla-needle" style="transform: rotate(${needleRot}deg);">
          <div class="kaaba-badge">🕋</div>
          <div style="width:3px; flex:1; background:linear-gradient(180deg, #f2c14e, transparent); margin-top:4px;"></div>
        </div>
        <div style="font-size:30px; font-weight:800; color:var(--secondary);">${bearing}°</div>
      </div>
      <div style="font-size:15px; font-weight:700;">
        ${t(state.lang, "qiblaDistance")}: <span style="color:var(--primary);">${distKm.toLocaleString()} km</span>
      </div>
      ${!ctx.compassActive ? `<button class="pill-btn gold" id="enable-compass-btn">${t(state.lang, "qiblaEnableCompass")}</button>` : ""}
    </div>
  `;
}

export function renderDhikrView(state, ctx) {
  const cats = [
    ["morning", t(state.lang, "dhikrMorning")],
    ["evening", t(state.lang, "dhikrEvening")],
    ["after_prayer", t(state.lang, "dhikrAfterPrayer")],
    ["sleep", t(state.lang, "dhikrSleep")],
    ["duas", t(state.lang, "dhikrDuas")],
    ["tasbih", t(state.lang, "dhikrTasbih")]
  ];

  const chips = cats.map(
    ([id, label]) => `<button class="pill-btn ${ctx.dhikrCategory === id ? "gold" : ""}" data-dhikr-cat="${id}">${label}</button>`
  ).join("");

  let contentHtml = "";
  if (ctx.dhikrCategory === "tasbih") {
    const phrase = TASBIH_PHRASES[state.tasbihPhraseIdx] || TASBIH_PHRASES[0];
    contentHtml = `
      <div class="card card-gold" style="text-align:center;">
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
  } else if (ctx.dhikrCategory === "duas") {
    contentHtml = `<div style="display:grid; gap:10px;">${ctx.duasCache.map((d) => `
      <div class="card">
        <div style="font-size:12px; color:var(--secondary); font-weight:700; margin-bottom:6px;">${esc(d.surahArabic || "")}</div>
        <div style="font-family:Amiri,serif; font-size:23px; line-height:1.9; direction:rtl; margin-bottom:8px;">${esc(d.arabic)}</div>
        <div style="font-size:14px; color:var(--ink-muted);">${esc(state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? d.meaningKu : d.meaningEn)}</div>
      </div>
    `).join("")}</div>`;
  } else {
    const items = ctx.adhkarCache.filter((item) => item.category === ctx.dhikrCategory);
    contentHtml = `<div style="display:grid; gap:10px;">${items.map((item) => {
      const title = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? item.title : (state.lang === "ar" ? (item.titleAr || item.title) : (item.titleEn || item.title));
      const meaning = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") ? item.translationKu : item.translation;
      const isPlaying = ctx.playingDhikrId === item.id;
      return `
        <div class="card">
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
            <strong style="color:var(--secondary);">${esc(title || "")}</strong>
            <span class="badge">×${item.repeat}</span>
          </div>
          <div style="font-family:Amiri,serif; font-size:23px; line-height:1.9; direction:rtl; margin-bottom:8px;">${esc(item.arabic)}</div>
          ${meaning ? `<div style="font-size:13.5px; color:var(--ink-muted); margin-bottom:8px;">${esc(meaning)}</div>` : ""}
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <span style="font-size:11.5px; color:var(--ink-muted);">${esc(item.source || "")}</span>
            ${(item.audioUrl || item.ayahCodes?.length) ? `
              <button class="pill-btn ${isPlaying ? "gold" : "emerald"}" data-dhikr-audio="${item.id}">
                ${isPlaying ? t(state.lang, "stopAudio") : `🔊 ${t(state.lang, "playAudio")}`}
              </button>` : ""}
          </div>
        </div>
      `;
    }).join("")}</div>`;
  }

  return `
    <div class="top-bar"><h2 class="page-title">${t(state.lang, "navDhikr")}</h2></div>
    <div class="chip-row">${chips}</div>
    ${contentHtml}
  `;
}

export function renderLearnView(state, ctx) {
  const completed = new Set(state.learnCompleted || []);
  const pct = Math.round((completed.size / TOTAL_LESSONS) * 100);
  const tabs = [
    ["LETTERS", t(state.lang, "learnLetters")],
    ["HARAKAT", t(state.lang, "learnHarakat")],
    ["TAJWEED", t(state.lang, "learnTajweed")],
    ["QUIZ", t(state.lang, "learnQuiz")]
  ];

  let bodyHtml = "";
  if (ctx.learnTab === "LETTERS") {
    bodyHtml = `<div style="display:grid; gap:10px;">${LEARN_LETTERS.map((l) => {
      const done = completed.has(l.id);
      return `
        <div class="card">
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <div style="display:flex; align-items:center; gap:10px;">
              <span class="badge">${l.number}</span>
              <div>
                <div style="font-weight:800;">${esc(l.name)}</div>
                <div style="font-size:12.5px; color:var(--ink-muted);">${esc(l.makhraj)}</div>
              </div>
            </div>
            <div style="display:flex; gap:6px;">
              <button class="pill-btn emerald" data-speak="${esc(l.isolated)}">🔊</button>
              <button class="pill-btn ${done ? "gold" : ""}" data-learn-toggle="${l.id}">${done ? "✓" : t(state.lang, "learnMarkComplete")}</button>
            </div>
          </div>
          <div class="forms-grid" dir="rtl">
            <div><div style="font-size:11px; color:var(--ink-muted);">${t(state.lang, "learnIsolated")}</div><div style="font-family:Amiri,serif; font-size:28px;">${l.isolated}</div></div>
            <div><div style="font-size:11px; color:var(--ink-muted);">${t(state.lang, "learnInitial")}</div><div style="font-family:Amiri,serif; font-size:28px;">${l.initial}</div></div>
            <div><div style="font-size:11px; color:var(--ink-muted);">${t(state.lang, "learnMedial")}</div><div style="font-family:Amiri,serif; font-size:28px;">${l.medial}</div></div>
            <div><div style="font-size:11px; color:var(--ink-muted);">${t(state.lang, "learnFinal")}</div><div style="font-family:Amiri,serif; font-size:28px;">${l.finalForm}</div></div>
          </div>
        </div>
      `;
    }).join("")}</div>`;
  } else if (ctx.learnTab === "HARAKAT") {
    bodyHtml = `<div style="display:grid; gap:10px;">${LEARN_HARAKAT.map((h) => {
      const done = completed.has(h.id);
      return `
        <div class="card" style="display:flex; justify-content:space-between; align-items:center; gap:12px;">
          <div style="min-width:60px; text-align:center;">
            <div style="font-family:Amiri,serif; font-size:34px; color:var(--secondary);">${h.example}</div>
            <div style="font-size:12px; color:var(--ink-muted);">${h.symbol}</div>
          </div>
          <div style="flex:1;">
            <div style="font-weight:800;">${esc(h.title)}</div>
            <div style="font-size:13px; color:var(--ink-muted);">${esc(h.desc)}</div>
          </div>
          <div style="display:flex; gap:6px; flex-direction:column;">
            <button class="pill-btn emerald" data-speak="${esc(h.example)}">🔊</button>
            <button class="pill-btn ${done ? "gold" : ""}" data-learn-toggle="${h.id}">${done ? "✓" : "+"}</button>
          </div>
        </div>
      `;
    }).join("")}</div>`;
  } else if (ctx.learnTab === "TAJWEED") {
    bodyHtml = `<div style="display:grid; gap:10px;">${LEARN_TAJWEED.map((tj) => {
      const done = completed.has(tj.id);
      return `
        <div class="card" style="display:grid; gap:8px;">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <div>
              <div style="font-family:Amiri,serif; font-size:22px; color:var(--secondary);">${tj.arTitle}</div>
              <div style="font-weight:800;">${esc(tj.title)}</div>
            </div>
            <button class="pill-btn ${done ? "gold" : ""}" data-learn-toggle="${tj.id}">${done ? t(state.lang, "learnCompleted") : t(state.lang, "learnMarkComplete")}</button>
          </div>
          <div class="badge" style="max-width:none; width:fit-content;">${esc(tj.letters)}</div>
          <p style="margin:0; font-size:13.5px; color:var(--ink-muted); line-height:1.6;">${esc(tj.summary)}</p>
        </div>
      `;
    }).join("")}</div>`;
  } else {
    const qz = ctx.quiz;
    if (qz.finished) {
      const scorePct = Math.round((qz.score / qz.questions.length) * 100);
      bodyHtml = `
        <div class="card card-gold" style="text-align:center; display:grid; gap:14px; padding:26px 18px;">
          <div style="font-size:42px;">🎓</div>
          <div style="font-size:22px; font-weight:800; color:var(--secondary);">
            ${t(state.lang, "learnQuizScore", { c: qz.score, t: qz.questions.length })} (${scorePct}%)
          </div>
          <button class="pill-btn gold" id="quiz-restart-btn">${t(state.lang, "learnQuizRestart")}</button>
        </div>
      `;
    } else {
      const q = qz.questions[qz.index];
      const promptKey = q.promptType === "medial" ? "learnQuizPromptMedial" : (q.promptType === "harakat" ? "learnQuizPromptHarakat" : "learnQuizPromptLetter");
      bodyHtml = `
        <div class="card" style="display:grid; gap:12px;">
          <div style="display:flex; justify-content:space-between; font-size:13px; color:var(--ink-muted);">
            <span>${qz.index + 1} / ${qz.questions.length}</span>
            <span>${qz.score} ✓</span>
          </div>
          <div style="font-weight:700;">${t(state.lang, promptKey)}</div>
          <div class="card" style="text-align:center; font-family:Amiri,serif; font-size:56px; color:var(--secondary); padding:20px;">
            ${esc(q.displayArabic)}
          </div>
          <div style="display:grid; gap:8px;">
            ${q.options.map((opt, idx) => {
              let cls = "";
              if (qz.selected !== null) {
                if (idx === q.correctIndex) cls = "correct";
                else if (idx === qz.selected) cls = "wrong";
              }
              return `<button class="quiz-opt ${cls}" data-quiz-opt="${idx}" ${qz.selected !== null ? "disabled" : ""}>${esc(opt)}</button>`;
            }).join("")}
          </div>
          ${qz.selected !== null ? `<button class="pill-btn gold" id="quiz-next-btn">${t(state.lang, "learnQuizNext")}</button>` : ""}
        </div>
      `;
    }
  }

  return `
    <div class="top-bar"><h2 class="page-title">${t(state.lang, "navLearn")}</h2></div>
    <div class="card card-gold" style="margin-bottom:12px;">
      <div style="display:flex; justify-content:space-between; font-size:13px; margin-bottom:8px;">
        <span><b>${t(state.lang, "learnProgress")}</b> (${completed.size}/${TOTAL_LESSONS})</span>
        <span style="color:var(--secondary); font-weight:700;">${t(state.lang, "learnQuizBest")}: ${state.bestQuizPercent || 0}%</span>
      </div>
      <div class="progress-bar"><div class="progress-fill" style="width:${pct}%"></div></div>
    </div>
    <div class="segmented-bar">
      ${tabs.map(([id, label]) => `<button class="seg-tab ${ctx.learnTab === id ? "active" : ""}" data-learn-tab="${id}">${label}</button>`).join("")}
    </div>
    ${bodyHtml}
  `;
}
