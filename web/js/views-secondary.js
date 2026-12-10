import { JUZ_PAGES, LANGUAGES, RECITERS, SOUNDS, SURAHS, t } from "./i18n.js";
import { formatMosqueDistance } from "./mosques.js";
import {
  CALC_METHODS,
  HIGH_LAT_RULES,
  computeDayMinutes,
  formatMinutes,
  getShortHijriDay
} from "./prayer-calc.js";
import { esc, getPrayerLabels, localizedCityName } from "./views-primary.js";
import { getZakatImageUrl, isZakatAdmin } from "./zakat-firebase.js";

const FIB_SVG = `
<svg viewBox="0 0 180 72" width="150" height="60" aria-label="First Iraqi Bank">
  <path fill="#00A69C" d="M14,10H54C59.52,10 64,14.48 64,20V52C64,57.52 59.52,62 54,62H14C8.48,62 4,57.52 4,52V20C4,14.48 8.48,10 14,10Z"/>
  <path fill="#FFFFFF" d="M16,22H44L40,29H23V33.5H37L33.5,40H23V50H16V22Z"/>
  <path fill="#B2EBE7" d="M46,22H53V50H46V22Z"/>
  <path fill="currentColor" d="M76,18H98V24.5H83.5V30.5H95.5V36.8H83.5V48H76V18Z"/>
  <path fill="currentColor" d="M103,18H110.5V48H103V18Z"/>
  <path fill="#00A69C" d="M117,18H132C137.8,18 141.5,20.9 141.5,25.7C141.5,28.8 139.6,31.2 136.6,32.2C140.4,33.2 142.8,35.9 142.8,39.8C142.8,44.9 138.7,48 132.4,48H117V18ZM124.4,30H131.1C133.4,30 134.8,28.8 134.8,27C134.8,25.2 133.4,24 131.1,24H124.4V30ZM124.4,42H131.6C134.2,42 135.8,40.7 135.8,38.7C135.8,36.7 134.2,35.4 131.6,35.4H124.4V42Z"/>
  <path fill="#00A69C" d="M76,54H168V57.5H76V54Z"/>
  <circle fill="#D4AF37" cx="153" cy="26" r="4"/>
</svg>`;

function subHeader(state, title, rightHtml = "") {
  return `
    <div class="top-bar">
      <button class="pill-btn outline-gold" id="subview-back-btn">${t(state.lang, "back")}</button>
      <h2 class="page-title" style="font-size:20px; text-align:center;">${esc(title)}</h2>
      <div>${rightHtml || ""}</div>
    </div>
  `;
}

export function renderCitySearchView(state, ctx) {
  const q = (ctx.citySearchQuery || "").trim().toLowerCase();
  const featured = ctx.citiesCache.filter((c) => c.featured || ["Duhok", "Erbil", "Sulaymaniyah", "Baghdad", "Makkah", "London"].includes(c.name)).slice(0, 8);
  const matches = ctx.citiesCache.filter((c) => {
    if (!q) return c.featured || c.country === "Iraq" || ["London", "New York", "Berlin", "Paris", "Istanbul", "Riyadh"].includes(c.name);
    return `${c.name} ${c.ku || ""} ${c.ar || ""} ${c.country} ${c.countryKu || ""} ${c.aliases || ""}`.toLowerCase().includes(q);
  }).slice(0, 60);

  return `
    ${subHeader(state, t(state.lang, "changeCity"), `<button class="pill-btn" id="city-gps-btn">📍 GPS</button>`)}
    <input class="input-field" id="city-search-input" value="${esc(ctx.citySearchQuery)}" placeholder="${t(state.lang, "searchCityPlaceholder")}" style="margin-bottom:10px;" />
    <div class="chip-row">
      ${featured.map((c) => `
        <button class="pill-btn ${c.name === state.city.name ? "gold" : ""}" data-pick-city="${esc(`${c.name}|${c.lat}|${c.lon}`)}">
          ${esc(localizedCityName(c, state.lang))}
        </button>
      `).join("")}
    </div>
    <div class="scroll-list" id="city-search-results">
      ${matches.length
        ? matches.map((c) => `
          <button class="list-item-btn" data-pick-city="${esc(`${c.name}|${c.lat}|${c.lon}`)}">
            <span><strong>${esc(localizedCityName(c, state.lang))}</strong> · <small style="color:var(--ink-muted);">${esc(c.countryKu || c.country)}</small></span>
            <span style="font-size:12px; color:var(--ink-muted);">${esc(c.tz)}</span>
          </button>
        `).join("")
        : `<div class="card" style="text-align:center; color:var(--ink-muted);">${t(state.lang, "noCitiesFound")}</div>`
      }
    </div>
  `;
}

export function renderMonthlyView(state, ctx) {
  const today = new Date();
  const y = ctx.monthlyYear;
  const m = ctx.monthlyMonth;
  const days = new Date(y, m, 0).getDate();
  const monthLabel = new Intl.DateTimeFormat(state.lang === "kmr-Arab" ? "ckb-IQ" : state.lang, {
    month: "long",
    year: "numeric"
  }).format(new Date(y, m - 1, 15));

  const rows = Array.from({ length: days }, (_, idx) => {
    const d = idx + 1;
    const isToday = y === today.getFullYear() && m === (today.getMonth() + 1) && d === today.getDate();
    const mins = computeDayMinutes(y, m, d, state.city, state.calc);
    const hijri = getShortHijriDay(new Date(y, m - 1, d, 12, 0, 0), state.calc.hijriOffsetDays);
    return `
      <tr class="${isToday ? "today-row" : ""}">
        <td><b>${d}</b> <small style="color:var(--ink-muted);">${hijri}</small></td>
        <td>${formatMinutes(mins.FAJR, state.calc.use24h)}</td>
        <td>${formatMinutes(mins.SUNRISE, state.calc.use24h)}</td>
        <td>${formatMinutes(mins.DHUHR, state.calc.use24h)}</td>
        <td>${formatMinutes(mins.ASR, state.calc.use24h)}</td>
        <td>${formatMinutes(mins.MAGHRIB, state.calc.use24h)}</td>
        <td>${formatMinutes(mins.ISHA, state.calc.use24h)}</td>
      </tr>
    `;
  }).join("");

  return `
    ${subHeader(state, `${t(state.lang, "monthlyTable")} · ${localizedCityName(state.city, state.lang)}`)}
    <div class="card" style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
      <button class="pill-btn" id="monthly-prev-btn">◀ ${t(state.lang, "prevMonth")}</button>
      <strong style="color:var(--secondary);">${esc(monthLabel)}</strong>
      <button class="pill-btn" id="monthly-next-btn">${t(state.lang, "nextMonth")} ▶</button>
    </div>
    <div class="card timetable-wrap" style="padding:6px;">
      <table class="timetable">
        <thead>
          <tr>
            <th>${t(state.lang, "colDay")}</th>
            <th>${t(state.lang, "fajr")}</th>
            <th>${t(state.lang, "sunrise")}</th>
            <th>${t(state.lang, "dhuhr")}</th>
            <th>${t(state.lang, "asr")}</th>
            <th>${t(state.lang, "maghrib")}</th>
            <th>${t(state.lang, "isha")}</th>
          </tr>
        </thead>
        <tbody>${rows}</tbody>
      </table>
    </div>
  `;
}

export function renderCalcSettingsView(state) {
  const labels = getPrayerLabels(state.lang);
  const hlLabels = {
    MIDDLE_OF_THE_NIGHT: t(state.lang, "highLatMiddle"),
    SEVENTH_OF_THE_NIGHT: t(state.lang, "highLatSeventh"),
    TWILIGHT_ANGLE: t(state.lang, "highLatAngle")
  };

  return `
    ${subHeader(state, t(state.lang, "calcTitle"))}
    <div class="settings-section-label">${t(state.lang, "calcMethodSec")}</div>
    <div class="card" style="display:grid; gap:6px;">
      ${Object.values(CALC_METHODS).map((m) => `
        <button class="list-item-btn" data-calc-method="${m.id}" style="${state.calc.method === m.id ? "border-color:var(--secondary); background:var(--secondary-container);" : ""}">
          <span><strong>${esc(m.id.replaceAll("_", " "))}</strong> · <small style="color:var(--ink-muted);">${esc(m.detail)}</small></span>
          <span>${state.calc.method === m.id ? "✓" : ""}</span>
        </button>
      `).join("")}
    </div>

    <div class="settings-section-label">${t(state.lang, "calcAsrSec")}</div>
    <div class="segmented-bar">
      <button class="seg-tab ${state.calc.madhab === "SHAFI" ? "active" : ""}" data-calc-madhab="SHAFI">${t(state.lang, "madhabShafi")}</button>
      <button class="seg-tab ${state.calc.madhab === "HANAFI" ? "active" : ""}" data-calc-madhab="HANAFI">${t(state.lang, "madhabHanafi")}</button>
    </div>

    <div class="settings-section-label">${t(state.lang, "calcHighLatSec")}</div>
    <div class="wrap-chips" style="margin-bottom:10px;">
      ${HIGH_LAT_RULES.map((r) => `
        <button class="pill-btn ${state.calc.highLatRule === r ? "gold" : ""}" data-calc-highlat="${r}">${hlLabels[r]}</button>
      `).join("")}
    </div>

    <div class="settings-section-label">${t(state.lang, "calcAdjustmentsSec")}</div>
    <div class="card" style="display:grid; gap:10px;">
      ${["FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"].map((pid) => {
        const val = Number(state.calc.adjustments?.[pid] || 0);
        return `
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <strong>${labels[pid]}</strong>
            <div style="display:flex; align-items:center; gap:8px; flex-shrink:0;">
              <button class="pill-btn" data-adj-prayer="${pid}" data-adj-delta="-1">−</button>
              <span style="min-width:44px; text-align:center; font-weight:800; color:var(--secondary);">${val > 0 ? `+${val}` : val}m</span>
              <button class="pill-btn" data-adj-prayer="${pid}" data-adj-delta="1">+</button>
            </div>
          </div>
        `;
      }).join("")}
    </div>

    <div class="settings-section-label">${t(state.lang, "calcHijriOffset")}</div>
    <div class="card" style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
      <span>${t(state.lang, "calcHijriOffset")}</span>
      <div style="display:flex; align-items:center; gap:8px; flex-shrink:0;">
        <button class="pill-btn" data-hijri-delta="-1">−</button>
        <span style="min-width:40px; text-align:center; font-weight:800; color:var(--secondary);">${state.calc.hijriOffsetDays > 0 ? `+${state.calc.hijriOffsetDays}` : state.calc.hijriOffsetDays}</span>
        <button class="pill-btn" data-hijri-delta="1">+</button>
      </div>
    </div>

    <div class="card" style="margin-top:10px; display:flex; justify-content:space-between; align-items:center; gap:8px;">
      <strong>${t(state.lang, "settingsClock")}</strong>
      <button class="pill-btn ${state.calc.use24h ? "gold" : ""}" id="calc-toggle-24h">${state.calc.use24h ? "24h" : "12h"}</button>
    </div>
  `;
}

export function renderNotifSettingsView(state, ctx) {
  const labels = getPrayerLabels(state.lang);
  const hasNotifApi = typeof window !== "undefined" && typeof Notification !== "undefined";
  const perm = hasNotifApi ? Notification.permission : "unsupported";
  const permOk = perm === "granted";
  const isKuOrAr = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") || ["ar", "fa", "ur"].includes(state.lang);

  return `
    ${subHeader(state, t(state.lang, "notifTitle"))}
    <div class="settings-section-label">${t(state.lang, "notifPermissions")}</div>
    <div class="card" style="display:grid; gap:10px;">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:10px;">
        <div style="flex:1; min-width:0;">
          <div style="font-weight:700;">${t(state.lang, "permBrowserNotif")}</div>
          <div style="font-size:12.5px; color:${permOk ? "var(--primary)" : "var(--secondary)"};">
            ${permOk ? t(state.lang, "permOk") : t(state.lang, "permNeeded")}
          </div>
        </div>
        ${!permOk && perm !== "unsupported" ? `<button class="pill-btn gold" style="flex-shrink:0;" id="req-notif-perm">${t(state.lang, "btnAllow")}</button>` : ""}
      </div>
      ${perm === "unsupported"
        ? `<div style="font-size:12.5px; color:var(--secondary); line-height:1.6;">📲 ${t(state.lang, "notifIosNeedHomeScreen")}</div>`
        : `<div style="font-size:12px; color:var(--ink-muted); line-height:1.55;">${t(state.lang, "notifIosSoundTip")}</div>`
      }
    </div>

    <div class="settings-section-label">${t(state.lang, "notifGeneral")}</div>
    <div class="card" style="display:grid; gap:14px;">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:10px;">
        <div style="flex:1; min-width:0;">
          <div style="font-weight:700;">${t(state.lang, "masterMute")}</div>
          <div style="font-size:12px; color:var(--ink-muted); line-height:1.45;">${t(state.lang, "masterMuteDesc")}</div>
        </div>
        <button class="pill-btn ${state.notif.masterMute ? "danger" : "emerald"}" style="flex-shrink:0;" id="toggle-master-mute">
          ${state.notif.masterMute ? "🔇 ON" : "🔊 OFF"}
        </button>
      </div>

      <div>
        <div style="font-size:13px; font-weight:700; margin-bottom:8px;">${t(state.lang, "preReminder")}</div>
        <div class="wrap-chips">
          ${[0, 5, 10, 15, 20, 30].map((m) => `
            <button class="pill-btn ${state.notif.preReminderMin === m ? "gold" : ""}" data-pre-rem="${m}">
              ${m === 0 ? t(state.lang, "modeOff") : `${m}m`}
            </button>
          `).join("")}
        </div>
      </div>

      <div class="wrap-chips">
        <button class="pill-btn gold" style="flex:1;" id="notif-test-now">🔔 ${t(state.lang, "testNow")}</button>
        <button class="pill-btn emerald" style="flex:1;" id="notif-test-5s">⏱ ${ctx.test5sCountdown > 0 ? `${ctx.test5sCountdown}s...` : t(state.lang, "test5s")}</button>
        ${ctx.playingPreviewId ? `<button class="pill-btn danger" id="stop-preview-btn">⏹ ${t(state.lang, "stopAudio")}</button>` : ""}
      </div>
    </div>

    <div class="settings-section-label">${t(state.lang, "perPrayerTitle")}</div>
    <div style="display:grid; gap:10px;">
      ${["FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"].map((pid) => {
        const cfg = state.notif.perPrayer[pid] || { mode: "ADHAN", soundId: "MAKKAH" };
        const snd = SOUNDS.find((s) => s.id === cfg.soundId) || SOUNDS[6];
        const previewKey = `prayer_${pid}`;
        const playingThis = ctx.playingPreviewId === previewKey;
        return `
          <div class="card" style="display:grid; gap:10px;">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; flex-wrap:wrap;">
              <strong style="color:var(--secondary); font-size:16px;">${labels[pid]}</strong>
              <div style="display:flex; gap:6px; flex-wrap:wrap;">
                <button class="pill-btn ${playingThis ? "gold" : ""}" data-preview-prayer-sound="${pid}">
                  ${playingThis ? `⏹ ${t(state.lang, "stopAudio")}` : "▶"}
                </button>
                <button class="pill-btn outline-gold" data-open-sound-prayer="${pid}">
                  🎵 ${esc(isKuOrAr ? snd.ku : snd.en)}
                </button>
              </div>
            </div>
            <div class="wrap-chips">
              ${[
                ["ADHAN", t(state.lang, "modeAdhan")],
                ["DEFAULT", t(state.lang, "modeDefault")],
                ["SILENT", t(state.lang, "modeSilent")],
                ["OFF", t(state.lang, "modeOff")]
              ].map(([modeId, modeLabel]) => `
                <button class="pill-btn ${cfg.mode === modeId ? "gold" : ""}" data-prayer-mode="${pid}|${modeId}">${modeLabel}</button>
              `).join("")}
            </div>
          </div>
        `;
      }).join("")}
    </div>
  `;
}

export function renderSoundPickerView(state, ctx) {
  const labels = getPrayerLabels(state.lang);
  const targetPid = ctx.soundPickerPrayer;
  const activeCfg = targetPid
    ? (state.notif.perPrayer[targetPid] || { mode: "ADHAN", soundId: "MAKKAH" })
    : { mode: state.notif.masterMute ? "SILENT" : "ADHAN", soundId: state.notif.globalSoundId };
  const isSilent = activeCfg.mode === "SILENT" || activeCfg.mode === "OFF";

  const filters = [
    ["ALL", t(state.lang, "filterAll")],
    ["ADHAN", t(state.lang, "filterAdhan")],
    ["TONE", t(state.lang, "filterTones")],
    ["SPECIAL", t(state.lang, "filterSpecial")],
    ["SILENT", t(state.lang, "filterSilent")]
  ];
  const isKuOrAr = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") || ["ar", "fa", "ur"].includes(state.lang);
  const showSilent = ctx.soundFilter === "ALL" || ctx.soundFilter === "SILENT";
  const filtered = SOUNDS.filter((s) => {
    if (ctx.soundFilter === "ALL") return true;
    if (ctx.soundFilter === "ADHAN") return s.category === "ADHAN";
    if (ctx.soundFilter === "TONE") return s.category === "TONE";
    if (ctx.soundFilter === "SPECIAL") return Boolean(s.special);
    return false;
  });

  const silentCard = showSilent ? `
    <button class="sound-card ${isSilent ? "selected" : ""}" id="sound-silent-tile">
      <div class="sound-badge">🔇</div>
      <div class="sound-title">${t(state.lang, "silentLabel")}</div>
      <div class="sound-sub">${t(state.lang, "filterSilent")}</div>
    </button>` : "";

  const cardsHtml = filtered.map((s) => {
    const selected = !isSilent && activeCfg.soundId === s.id;
    const playing = ctx.playingPreviewId === s.id;
    return `
      <button class="sound-card ${selected || playing ? "selected" : ""}" data-sound-id="${s.id}">
        <div class="sound-badge">${selected || playing ? "📶" : "🔊"}</div>
        <div class="sound-title">${esc(isKuOrAr ? s.ku : s.en)}</div>
        <div class="sound-sub">${esc(isKuOrAr ? s.subKu : s.subEn)}</div>
      </button>
    `;
  }).join("");

  return `
    ${subHeader(state, t(state.lang, "soundChangeTitle"), `<button class="pill-btn" id="open-notif-settings">${t(state.lang, "advancedNotifBtn")}</button>`)}
    <div class="chip-row">
      <button class="pill-btn ${!targetPid ? "gold" : ""}" data-target-prayer="">${t(state.lang, "applyAllPrayers")}</button>
      ${["FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"].map((pid) => `
        <button class="pill-btn ${targetPid === pid ? "gold" : ""}" data-target-prayer="${pid}">${labels[pid]}</button>
      `).join("")}
    </div>
    <div class="chip-row">
      ${filters.map(([id, label]) => `
        <button class="pill-btn ${ctx.soundFilter === id ? "emerald" : ""}" data-sound-filter="${id}">${label}</button>
      `).join("")}
    </div>
    <div class="sound-grid">${silentCard}${cardsHtml}</div>
    <div style="display:flex; justify-content:center; gap:8px; margin-top:14px; flex-wrap:wrap;">
      ${ctx.playingPreviewId ? `<button class="pill-btn danger" id="stop-preview-btn">⏹ ${t(state.lang, "stopAudio")}</button>` : ""}
      <button class="pill-btn gold" id="notif-test-now">🔔 ${t(state.lang, "testNow")}</button>
    </div>
  `;
}

export function renderMosquesView(state, ctx) {
  const mState = ctx.mosquesState;
  const list = mState.list || [];
  const selected = list.find((m) => m.id === mState.selectedId) || null;
  const nearest = list[0] || null;
  const defName = t(state.lang, "mosqueDefaultName");

  const statusText = mState.usedGps ? t(state.lang, "mosquesUsingGps") : `${t(state.lang, "mosquesUsingCity")}: ${localizedCityName(state.city, state.lang)}`;

  let bodyHtml = "";
  if (mState.loading) {
    bodyHtml = `<div class="card" style="text-align:center; padding:34px 16px;">🕌 ${t(state.lang, "mosquesSearching")}</div>`;
  } else if (mState.error) {
    bodyHtml = `
      <div class="card" style="text-align:center; display:grid; gap:12px; padding:26px;">
        <div style="color:var(--danger);">${t(state.lang, "mosquesOfflineError")}</div>
        <button class="pill-btn gold" id="mosques-retry-btn">${t(state.lang, "mosquesRetry")}</button>
      </div>
    `;
  } else if (!list.length) {
    bodyHtml = `
      <div class="card" style="text-align:center; display:grid; gap:12px; padding:26px;">
        <div>${t(state.lang, "mosquesEmpty")}</div>
        <button class="pill-btn gold" id="mosques-retry-btn">${t(state.lang, "mosquesRetry")}</button>
      </div>
    `;
  } else if (mState.viewMode === "MAP") {
    bodyHtml = `
      <div class="mosque-map-box">
        <div id="mosque-map"></div>
        ${nearest ? `
          <button class="map-nearest-pill" data-select-mosque="${nearest.id}">
            <span class="badge">${t(state.lang, "mosqueNearest")}</span>
            <span style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">${esc(nearest.name || defName)}</span>
            <strong style="color:var(--secondary);">${formatMosqueDistance(nearest.distanceMeters)}</strong>
          </button>` : ""}
        <div class="map-controls-col">
          <button class="map-ctrl-btn" id="map-zoom-in">+</button>
          <button class="map-ctrl-btn" id="map-zoom-out">−</button>
          <button class="map-ctrl-btn" id="map-recenter">⌖</button>
        </div>
        ${selected ? `
          <div class="map-selected-card">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; margin-bottom:6px;">
              <strong>${esc(selected.name || defName)}</strong>
              <span class="badge">${formatMosqueDistance(selected.distanceMeters)}</span>
            </div>
            <div style="font-size:12.5px; color:#b8c7c1; margin-bottom:10px;">${esc(selected.streetName || t(state.lang, "mosqueStreetUnknown"))}</div>
            <div style="display:flex; gap:8px;">
              <a class="pill-btn gold" style="flex:1; text-decoration:none;" target="_blank" rel="noopener" href="https://www.google.com/maps/dir/?api=1&destination=${selected.lat},${selected.lon}">Google Maps</a>
              <a class="pill-btn emerald" style="flex:1; text-decoration:none;" target="_blank" rel="noopener" href="https://waze.com/ul?ll=${selected.lat},${selected.lon}&navigate=yes">Waze</a>
            </div>
          </div>` : ""}
      </div>
    `;
  } else {
    bodyHtml = `<div style="display:grid; gap:10px;">${list.map((m) => `
      <div class="card ${m.isNearest ? "card-gold" : ""}" style="display:grid; gap:8px;">
        <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
          <div style="min-width:0; flex:1;">
            ${m.isNearest ? `<span class="badge" style="margin-bottom:4px; display:inline-block;">${t(state.lang, "mosqueNearest")}</span>` : ""}
            <div style="font-weight:800; font-size:16px;">${esc(m.name || defName)}</div>
            <div style="font-size:12.5px; color:var(--ink-muted);">${esc(m.streetName || t(state.lang, "mosqueStreetUnknown"))}</div>
          </div>
          <span class="badge" style="flex-shrink:0;">${formatMosqueDistance(m.distanceMeters)}</span>
        </div>
        <div style="display:flex; gap:8px;">
          <a class="pill-btn gold" style="flex:1; text-decoration:none;" target="_blank" rel="noopener" href="https://www.google.com/maps/dir/?api=1&destination=${m.lat},${m.lon}">Google Maps</a>
          <a class="pill-btn" style="flex:1; text-decoration:none;" target="_blank" rel="noopener" href="https://waze.com/ul?ll=${m.lat},${m.lon}&navigate=yes">Waze</a>
        </div>
      </div>
    `).join("")}</div>`;
  }

  return `
    ${subHeader(state, `${t(state.lang, "mosquesTitle")} ${list.length ? `(${list.length})` : ""}`, `<button class="pill-btn" id="mosques-refresh-btn">↻</button>`)}
    <div style="font-size:12.5px; color:var(--ink-muted); margin:-6px 4px 10px;">📍 ${esc(statusText)}</div>
    <div class="segmented-bar">
      <button class="seg-tab ${mState.viewMode === "LIST" ? "active" : ""}" data-mosque-view="LIST">${t(state.lang, "mosquesTabList")}</button>
      <button class="seg-tab ${mState.viewMode === "MAP" ? "active" : ""}" data-mosque-view="MAP">${t(state.lang, "mosquesTabMap")}</button>
    </div>
    ${bodyHtml}
  `;
}

export function renderSettingsView(state, ctx) {
  const curLang = LANGUAGES.find((l) => l.tag === state.lang) || LANGUAGES[0];
  const activeSound = SOUNDS.find((s) => s.id === state.notif.globalSoundId) || SOUNDS[6];
  const isKuOrAr = state.lang.startsWith("kmr") || state.lang.startsWith("ckb") || ["ar", "fa", "ur"].includes(state.lang);

  return `
    ${subHeader(state, t(state.lang, "settingsTitle"))}
    <div class="settings-section-label">${t(state.lang, "settingsMainEssentials")}</div>
    <div class="card">
      <div class="settings-row" data-nav="city-search">
        <span class="settings-icon-tile">📍</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "changeCity")}</span>
        <span class="badge">${esc(localizedCityName(state.city, state.lang))}</span>
      </div>
      <div class="settings-row" data-nav="mosques">
        <span class="settings-icon-tile">🕌</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "mosquesTitle")}</span>
        <span>›</span>
      </div>
      <div class="settings-row" data-nav="notif-settings">
        <span class="settings-icon-tile">🔔</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsSound")}</span>
        <span class="badge">${state.notif.masterMute ? t(state.lang, "silentLabel") : esc(isKuOrAr ? activeSound.ku : activeSound.en)}</span>
      </div>
      <div class="settings-row" id="open-lang-modal">
        <span class="settings-icon-tile">🌐</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsLang")}</span>
        <span class="badge">${esc(curLang.label)}</span>
      </div>
      <div class="settings-row" id="go-tasbih-shortcut">
        <span class="settings-icon-tile">📿</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "dhikrTasbih")}</span>
        <span>›</span>
      </div>
      <div class="settings-row" data-nav="zakat">
        <span class="settings-icon-tile">🤲</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "zakatTitle")}</span>
        <span class="badge">${ctx.zakatData.loaded ? `${ctx.zakatData.totalAmountIqd.toLocaleString()} IQD` : "FIB"}</span>
      </div>
      <div class="settings-row" data-nav="donate">
        <span class="settings-icon-tile">💚</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "donateTitle")}</span>
        <span class="badge">07504852195</span>
      </div>
      <div class="settings-row" data-nav="calc-settings">
        <span class="settings-icon-tile">🧮</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsMethod")}</span>
        <span class="badge">${esc(state.calc.method.replaceAll("_", " "))}</span>
      </div>
    </div>

    <div class="settings-section-label">${t(state.lang, "settingsAboutSection")}</div>
    <div class="card">
      <div class="settings-row" id="open-appearance-modal">
        <span class="settings-icon-tile">🎨</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsTheme")}</span>
        <span class="badge">${state.theme === "dark" ? "🌙 Dark" : "☀️ Light"}</span>
      </div>
      <div class="settings-row" data-info-modal="contact">
        <span class="settings-icon-tile">✉️</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsContact")}</span>
        <span>›</span>
      </div>
      <div class="settings-row" data-info-modal="licenses">
        <span class="settings-icon-tile">📜</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsLicenses")}</span>
        <span>›</span>
      </div>
      <div class="settings-row" data-info-modal="privacy">
        <span class="settings-icon-tile">🛡️</span>
        <span style="flex:1; font-weight:700;">${t(state.lang, "settingsPrivacy")}</span>
        <span>›</span>
      </div>
    </div>
  `;
}

export function renderDonateView(state) {
  return `
    ${subHeader(state, t(state.lang, "donateTitle"))}
    <div class="card card-fib" style="text-align:center; display:grid; gap:12px; margin-bottom:12px;">
      <div>${FIB_SVG}</div>
      <strong style="color:var(--fib);">${t(state.lang, "donateBankName")}</strong>
      <p style="margin:0; font-size:13.5px; color:var(--ink-muted); line-height:1.6;">${t(state.lang, "donateDesc")}</p>
      <div dir="ltr" style="font-size:28px; font-weight:800; color:var(--secondary); letter-spacing:1.5px; padding:10px; border-radius:14px; background:var(--surface-variant);">
        07504852195
      </div>
      <div style="display:flex; gap:8px;">
        <button class="pill-btn fib" style="flex:1;" id="copy-fib-btn">📋 ${t(state.lang, "copyNumber")}</button>
        <button class="pill-btn" style="flex:1;" id="share-fib-btn">🔗 ${t(state.lang, "shareBtn")}</button>
      </div>
    </div>

    <div class="card" style="display:grid; gap:8px; margin-bottom:12px;">
      <strong style="color:var(--secondary);">${t(state.lang, "donateStepsTitle")}</strong>
      <div style="font-size:13.5px; color:var(--ink-muted);">1. ${t(state.lang, "donateStep1")}</div>
      <div style="font-size:13.5px; color:var(--ink-muted);">2. ${t(state.lang, "donateStep2")}</div>
      <div style="font-size:13.5px; color:var(--ink-muted);">3. ${t(state.lang, "donateStep3")}</div>
    </div>

    <div class="card card-gold" style="text-align:center; color:var(--secondary); font-weight:700;">
      🤲 ${t(state.lang, "donateJazakallah")}
    </div>
  `;
}

function renderGoogleAccountCard(state, ctx) {
  const user = ctx.zakatUser;
  const isAdmin = isZakatAdmin(user);
  if (!user) {
    return `
      <div class="card" style="display:grid; gap:10px; margin-top:12px;">
        <div style="font-size:13px; color:var(--ink-muted); line-height:1.55;">${t(state.lang, "zakatSignInPrompt")}</div>
        <button class="pill-btn outline-gold" id="zakat-signin-btn">🔐 ${t(state.lang, "zakatGoogleSignIn")}</button>
      </div>
    `;
  }
  return `
    <div class="card" style="display:grid; gap:10px; margin-top:12px;">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; flex-wrap:wrap;">
        <div style="min-width:0; flex:1;">
          <div style="font-size:11.5px; color:var(--primary); font-weight:700;">${t(state.lang, "zakatSignedInAs")}</div>
          <div style="font-weight:700; font-size:13.5px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">${esc(user.email || user.displayName || "Google")}</div>
        </div>
        <button class="pill-btn" id="zakat-signout-btn">${t(state.lang, "zakatGoogleSignOut")}</button>
      </div>
      ${isAdmin ? `<button class="pill-btn gold" data-nav="zakat-admin">🛡️ ${t(state.lang, "zakatAdminBtn")}</button>` : ""}
    </div>
  `;
}

function statusPillHtml(state, status) {
  const s = (status || "PENDING").toUpperCase();
  if (s === "APPROVED") return `<span class="status-pill approved">${t(state.lang, "zakatStatusApproved")}</span>`;
  if (s === "REJECTED") return `<span class="status-pill rejected">${t(state.lang, "zakatStatusRejected")}</span>`;
  return `<span class="status-pill pending">${t(state.lang, "zakatStatusPending")}</span>`;
}

export function renderZakatView(state, ctx) {
  const isAdmin = isZakatAdmin(ctx.zakatUser);
  return `
    ${subHeader(state, t(state.lang, "zakatTitle"))}
    <div class="card card-gold" style="display:grid; gap:12px; margin-bottom:12px;">
      <div><span class="badge">${t(state.lang, "zakatBadge")}</span></div>
      <div style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "zakatTotalLabel")}</div>
      <div style="font-size:34px; font-weight:800; color:var(--secondary); font-variant-numeric:tabular-nums;">
        ${ctx.zakatData.totalAmountIqd.toLocaleString()} IQD
      </div>
      <div style="font-size:13.5px; color:var(--primary); font-weight:700;">
        ${t(state.lang, "zakatContributions")}: ${ctx.zakatData.approvedCount}
      </div>
      ${ctx.zakatData.ramadanNote ? `<div class="card" style="padding:10px; font-size:13px;">${esc(ctx.zakatData.ramadanNote)}</div>` : ""}
    </div>

    <div class="card card-fib" style="display:grid; gap:10px; margin-bottom:12px;">
      <div style="text-align:center;">${FIB_SVG}</div>
      <strong style="color:var(--secondary);">${t(state.lang, "zakatMissionTitle")}</strong>
      <p style="margin:0; font-size:13.5px; color:var(--ink-muted); line-height:1.65;">${t(state.lang, "zakatMission")}</p>
      <div dir="ltr" style="font-size:24px; font-weight:800; color:var(--secondary); text-align:center;">07504852195</div>
      <button class="pill-btn fib" id="copy-fib-btn">📋 ${t(state.lang, "copyNumber")}</button>
    </div>

    <div style="display:grid; gap:10px;">
      <button class="pill-btn gold" style="min-height:50px;" data-nav="zakat-send">📤 ${t(state.lang, "zakatSendCta")}</button>
      ${isAdmin ? `<button class="pill-btn outline-gold" data-nav="zakat-admin">🛡️ ${t(state.lang, "zakatAdminBtn")}</button>` : ""}
    </div>

    ${renderGoogleAccountCard(state, ctx)}
  `;
}

export function renderZakatSendView(state, ctx) {
  const zf = ctx.zakatForm;
  const user = ctx.zakatUser;
  const myList = ctx.zakatMySubmissions || [];

  return `
    ${subHeader(state, t(state.lang, "zakatSendCta"))}
    <div class="card card-fib" style="display:grid; gap:12px; margin-bottom:12px;">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; flex-wrap:wrap;">
        <span dir="ltr" style="font-weight:800; color:var(--secondary); font-size:18px;">FIB: 07504852195</span>
        <button class="pill-btn fib" id="copy-fib-btn">📋 ${t(state.lang, "copyNumber")}</button>
      </div>

      ${!user ? `
        <div style="font-size:13px; color:var(--ink-muted); line-height:1.6;">${t(state.lang, "zakatSignInPrompt")}</div>
        <button class="pill-btn gold" style="min-height:48px;" id="zakat-signin-btn">🔐 ${t(state.lang, "zakatGoogleSignIn")}</button>
      ` : `
        <input class="input-field" id="zakat-name-input" value="${esc(zf.name || user.displayName || "")}" placeholder="${t(state.lang, "zakatDonorName")}" />
        <div class="wrap-chips">
          ${[10000, 25000, 50000, 100000, 120000].map((amt) => `
            <button class="pill-btn ${Number(zf.amount) === amt ? "gold" : ""}" data-zakat-preset="${amt}">${amt.toLocaleString()}</button>
          `).join("")}
        </div>
        <input class="input-field" id="zakat-amount-input" type="number" value="${esc(zf.amount)}" placeholder="${t(state.lang, "zakatAmount")}" />
        <input class="input-field" id="zakat-note-input" value="${esc(zf.note)}" placeholder="${t(state.lang, "zakatNote")}" />
        <label class="pill-btn" style="cursor:pointer;">
          🖼️ ${t(state.lang, "zakatPickScreenshot")}
          <input type="file" id="zakat-file-input" accept="image/*" style="display:none;" />
        </label>
        ${zf.previewUrl ? `<img src="${zf.previewUrl}" alt="Receipt preview" style="max-height:220px; width:100%; object-fit:contain; border-radius:14px;" />` : ""}
        <button class="pill-btn gold" style="min-height:48px;" id="zakat-submit-web" ${ctx.zakatSubmitting ? "disabled" : ""}>
          ${ctx.zakatSubmitting ? "⏳ ..." : `📤 ${t(state.lang, "zakatSubmit")}`}
        </button>
      `}
    </div>

    ${renderGoogleAccountCard(state, ctx)}

    ${user ? `
      <div class="settings-section-label">${t(state.lang, "zakatMySubmissions")}</div>
      <div style="display:grid; gap:10px;">
        ${myList.length ? myList.map((s) => `
          <div class="card" style="display:grid; gap:8px;">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
              <strong>${esc(s.donorName)} · ${Number(s.amountIqd).toLocaleString()} IQD</strong>
              ${statusPillHtml(state, s.status)}
            </div>
            ${s.note ? `<div style="font-size:12.5px; color:var(--ink-muted);">${esc(s.note)}</div>` : ""}
            ${s.screenshotBase64 ? `<img class="receipt-thumb" data-zoom-receipt="${esc(getZakatImageUrl(s.screenshotBase64))}" src="${esc(getZakatImageUrl(s.screenshotBase64))}" alt="Receipt" />` : ""}
            ${s.status === "PENDING" ? `
              <button class="pill-btn danger" data-delete-my-sub="${esc(s.id)}">🗑 ${t(state.lang, "zakatDelete")}</button>
            ` : ""}
          </div>
        `).join("") : `<div class="card" style="text-align:center; color:var(--ink-muted);">${t(state.lang, "zakatNoSubmissions")}</div>`}
      </div>
    ` : ""}
  `;
}

export function renderZakatAdminView(state, ctx) {
  const user = ctx.zakatUser;
  const isAdmin = isZakatAdmin(user);

  if (!isAdmin) {
    return `
      ${subHeader(state, t(state.lang, "zakatAdminBtn"))}
      <div class="card card-gold" style="display:grid; gap:12px; text-align:center;">
        <div style="font-size:28px;">🛡️</div>
        <strong>${t(state.lang, "zakatAdminLocked")}</strong>
        ${!user
          ? `<button class="pill-btn gold" id="zakat-signin-btn">🔐 ${t(state.lang, "zakatGoogleSignIn")}</button>`
          : `<div style="font-size:13px; color:var(--ink-muted);">${esc(user.email || "")}</div>
             <button class="pill-btn" id="zakat-signout-btn">${t(state.lang, "zakatGoogleSignOut")}</button>`}
      </div>
    `;
  }

  const filter = ctx.zakatAdminFilter || "ALL";
  const allSubs = ctx.zakatAdminSubmissions || [];
  const subs = filter === "PENDING" ? allSubs.filter((s) => s.status === "PENDING") : allSubs;

  return `
    ${subHeader(state, t(state.lang, "zakatAdminBtn"), `<button class="pill-btn" id="admin-refresh-btn">↻</button>`)}

    <div class="card card-gold" style="display:grid; gap:10px; margin-bottom:12px;">
      <div style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "zakatTotalLabel")}</div>
      <div style="font-size:30px; font-weight:800; color:var(--secondary);">${ctx.zakatData.totalAmountIqd.toLocaleString()} IQD</div>
      <div style="font-size:13px; color:var(--primary);">${t(state.lang, "zakatContributions")}: ${ctx.zakatData.approvedCount}</div>

      <input class="input-field" id="admin-add-amount" type="number" placeholder="${t(state.lang, "zakatAddAmountPlaceholder")}" />
      <input class="input-field" id="admin-exact-total" type="number" placeholder="${t(state.lang, "zakatExactTotalPlaceholder")}" />
      <input class="input-field" id="admin-ramadan-note" value="${esc(ctx.zakatData.ramadanNote)}" placeholder="${t(state.lang, "zakatRamadanNotePlaceholder")}" />
      <button class="pill-btn gold" id="admin-save-fund-btn">💾 ${t(state.lang, "zakatUpdateFundBtn")}</button>
    </div>

    <div class="segmented-bar">
      <button class="seg-tab ${filter === "ALL" ? "active" : ""}" data-admin-filter="ALL">${t(state.lang, "zakatFilterAll")} (${allSubs.length})</button>
      <button class="seg-tab ${filter === "PENDING" ? "active" : ""}" data-admin-filter="PENDING">${t(state.lang, "zakatFilterPending")} (${allSubs.filter((x) => x.status === "PENDING").length})</button>
    </div>

    <div style="display:grid; gap:10px;">
      ${subs.length ? subs.map((s) => `
        <div class="card" style="display:grid; gap:10px;">
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <div style="min-width:0; flex:1;">
              <strong>${esc(s.donorName)}</strong>
              <div style="font-size:16px; font-weight:800; color:var(--secondary);">${Number(s.amountIqd).toLocaleString()} IQD</div>
            </div>
            ${statusPillHtml(state, s.status)}
          </div>
          ${s.note ? `<div style="font-size:13px; color:var(--ink-muted);">${esc(s.note)}</div>` : ""}
          ${s.screenshotBase64 ? `<img class="receipt-thumb" data-zoom-receipt="${esc(getZakatImageUrl(s.screenshotBase64))}" src="${esc(getZakatImageUrl(s.screenshotBase64))}" alt="Receipt" />` : ""}
          <div class="wrap-chips">
            ${s.status === "PENDING" ? `
              <button class="pill-btn emerald" style="flex:1;" data-admin-approve="${esc(s.id)}">✓ ${t(state.lang, "zakatApprove")}</button>
              <button class="pill-btn" style="flex:1;" data-admin-reject="${esc(s.id)}">✕ ${t(state.lang, "zakatReject")}</button>
            ` : ""}
            <button class="pill-btn danger" data-admin-delete="${esc(s.id)}">🗑 ${t(state.lang, "zakatDelete")}</button>
          </div>
        </div>
      `).join("") : `<div class="card" style="text-align:center; color:var(--ink-muted);">${t(state.lang, "zakatNoSubmissions")}</div>`}
    </div>
  `;
}

export function renderModals(state, ctx) {
  if (ctx.modal === "receiptZoom" && ctx.zoomReceiptUrl) {
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>🖼️ Receipt</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <img src="${esc(ctx.zoomReceiptUrl)}" alt="Receipt full view" style="width:100%; max-height:70dvh; object-fit:contain; border-radius:14px;" />
        </div>
      </div>
    `;
  }

  if (ctx.modal === "quranIndex") {
    const tab = ctx.quranIndexTab || "SURAHS";
    const q = (ctx.quranSearchQuery || "").trim().toLowerCase();
    let listHtml = "";
    if (tab === "SURAHS") {
      listHtml = SURAHS.map((s) => `
        <button class="list-item-btn" data-jump-page="${s[3]}">
          <span><b>${s[0]}. ${esc(s[1])}</b> · <small style="color:var(--ink-muted);">${esc(s[2])}</small></span>
          <span class="badge">${t(state.lang, "quranPage")} ${s[3]}</span>
        </button>
      `).join("");
    } else if (tab === "JUZ") {
      listHtml = JUZ_PAGES.map((p, idx) => `
        <button class="list-item-btn" data-jump-page="${p}">
          <span><b>${t(state.lang, "quranJuz")} ${idx + 1}</b></span>
          <span class="badge">${t(state.lang, "quranPage")} ${p}</span>
        </button>
      `).join("");
    } else if (tab === "BOOKMARKS") {
      const bms = state.quranBookmarks || [];
      listHtml = bms.length
        ? bms.map((p) => {
            const surah = [...SURAHS].reverse().find((s) => s[3] <= p) || SURAHS[0];
            return `
              <button class="list-item-btn" data-jump-page="${p}">
                <span>🔖 <b>${esc(surah[1])}</b></span>
                <span class="badge">${t(state.lang, "quranPage")} ${p}</span>
              </button>
            `;
          }).join("")
        : `<div style="text-align:center; color:var(--ink-muted); padding:20px;">No bookmarks yet</div>`;
    } else {
      const surahHits = q ? SURAHS.filter((s) => `${s[0]} ${s[1]} ${s[2]}`.toLowerCase().includes(q)).slice(0, 25) : SURAHS.slice(0, 10);
      listHtml = `
        <input class="input-field" id="quran-search-input" value="${esc(ctx.quranSearchQuery)}" placeholder="${t(state.lang, "quranSearch")}..." style="margin-bottom:8px;" />
        ${/^\d+$/.test(q) && Number(q) >= 1 && Number(q) <= 604 ? `<button class="list-item-btn" data-jump-page="${Number(q)}"><span><b>${t(state.lang, "quranPage")} ${q}</b></span><span>Go ▶</span></button>` : ""}
        ${surahHits.map((s) => `
          <button class="list-item-btn" data-jump-page="${s[3]}">
            <span><b>${s[0]}. ${esc(s[1])}</b> (${esc(s[2])})</span>
            <span class="badge">${s[3]}</span>
          </button>
        `).join("")}
      `;
    }
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "navQuran")}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <div class="segmented-bar" style="margin:0;">
            ${[
              ["SURAHS", t(state.lang, "quranSurahs")],
              ["JUZ", t(state.lang, "quranJuz")],
              ["BOOKMARKS", t(state.lang, "quranBookmarks")],
              ["SEARCH", t(state.lang, "quranSearch")]
            ].map(([id, label]) => `<button class="seg-tab ${tab === id ? "active" : ""}" data-qindex-tab="${id}">${label}</button>`).join("")}
          </div>
          <div class="scroll-list">${listHtml}</div>
        </div>
      </div>
    `;
  }

  if (ctx.modal === "quranAppearance") {
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "quranAppearance")}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <div style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "quranTheme")}</div>
          <div class="chip-row" style="padding:0;">
            ${["emerald", "parchment", "sepia", "night"].map((p) => `
              <button class="pill-btn ${state.quranPalette === p ? "gold" : ""}" data-mushaf-palette="${p}">${p}</button>
            `).join("")}
          </div>
          <div style="font-size:13px; color:var(--ink-muted);">Font · Arabic Calligraphic Style</div>
          <div class="chip-row" style="padding:0;">
            ${[
              ["Scheherazade", "Scheherazade"],
              ["Amiri", "Amiri"],
              ["NotoNaskhArabic", "Naskh"]
            ].map(([fid, label]) => `
              <button class="pill-btn ${state.quranFont === fid ? "gold" : ""}" data-quran-font="${fid}">${label}</button>
            `).join("")}
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <span>Size: <b>${state.quranFontSize}px</b></span>
            <div style="display:flex; gap:8px;">
              <button class="pill-btn" data-qfont-delta="-2">A−</button>
              <button class="pill-btn" data-qfont-delta="2">A+</button>
            </div>
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center; border-top:1px solid var(--border); padding-top:10px;">
            <span>Offline Cache</span>
            <span class="badge">${ctx.cachedQuranCount} / 604</span>
          </div>
          <button class="pill-btn emerald" id="cache-all-quran-btn" ${ctx.cachingProgress ? "disabled" : ""}>
            ${ctx.cachingProgress ? `⬇ ${ctx.cachingProgress.done} / 604` : `⬇ ${t(state.lang, "quranDownloadFull")}`}
          </button>
          <button class="pill-btn danger" id="clear-quran-cache-btn">🗑 ${t(state.lang, "downloadsClearQuran")}</button>
        </div>
      </div>
    `;
  }

  if (ctx.modal === "ayahDetail" && ctx.selectedAyah) {
    const a = ctx.selectedAyah;
    const surahMeta = SURAHS.find((s) => s[0] === a.surah);
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>سورة ${esc(surahMeta ? surahMeta[1] : a.surahName)} · ${a.ayah}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <div style="font-family:'${state.quranFont}', Amiri, serif; font-size:26px; line-height:1.9; direction:rtl; text-align:right; color:var(--secondary);">
            ${esc(a.text)} ﴿${a.ayah}﴾
          </div>
          ${a.translation ? `
            <div>
              <div style="font-size:12px; color:var(--primary); font-weight:700; margin-bottom:4px;">${t(state.lang, "quranTranslation")}</div>
              <div style="font-size:14px; line-height:1.6;">${esc(a.translation)}</div>
            </div>` : ""}
          <div>
            <div style="font-size:12px; color:var(--secondary); font-weight:700; margin-bottom:4px;">${t(state.lang, "quranTafsir")}</div>
            <div style="font-size:14.5px; line-height:1.8; direction:rtl; color:var(--ink-muted);">
              ${esc(a.tafsir || "...")}
            </div>
          </div>
          <div style="display:flex; gap:8px; flex-wrap:wrap;">
            <button class="pill-btn emerald" id="ayah-play-from-here">▶ ${t(state.lang, "quranPlayPage")}</button>
            <button class="pill-btn gold" id="ayah-save-stop">💾 ${t(state.lang, "quranSavePos")}</button>
            <button class="pill-btn" id="ayah-copy-btn">📋 Copy</button>
          </div>
        </div>
      </div>
    `;
  }

  if (ctx.modal === "language") {
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "settingsLang")}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <div class="scroll-list">
            ${LANGUAGES.map((l) => `
              <button class="list-item-btn" data-pick-lang="${l.tag}" style="${state.lang === l.tag ? "border-color:var(--secondary); background:var(--secondary-container);" : ""}">
                <span><strong>${esc(l.label)}</strong></span>
                <span>${state.lang === l.tag ? "✓" : ""}</span>
              </button>
            `).join("")}
          </div>
        </div>
      </div>
    `;
  }

  if (ctx.modal === "appearance") {
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${t(state.lang, "settingsTheme")}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <div class="segmented-bar" style="margin:0;">
            <button class="seg-tab ${state.theme === "dark" ? "active" : ""}" data-set-theme="dark">🌙 Dark</button>
            <button class="seg-tab ${state.theme === "light" ? "active" : ""}" data-set-theme="light">☀️ Light</button>
          </div>
          <div style="font-size:13px; color:var(--ink-muted);">${t(state.lang, "quranReciter")}</div>
          <div class="scroll-list">
            ${RECITERS.map((r) => `
              <button class="list-item-btn" data-quran-reciter="${r.id}" style="${state.quranReciterId === r.id ? "border-color:var(--secondary); background:var(--secondary-container);" : ""}">
                <span><b>${esc(r.name)}</b></span>
                <span>${state.quranReciterId === r.id ? "✓" : ""}</span>
              </button>
            `).join("")}
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center; padding-top:6px;">
            <span>Quran Offline Cache</span>
            <span class="badge">${ctx.cachedQuranCount} / 604</span>
          </div>
          <button class="pill-btn danger" id="clear-quran-cache-btn">🗑 ${t(state.lang, "downloadsClearQuran")}</button>
        </div>
      </div>
    `;
  }

  if (ctx.modal === "info") {
    const infoMap = {
      contact: [t(state.lang, "settingsContact"), t(state.lang, "settingsContactBody")],
      licenses: [t(state.lang, "settingsLicenses"), "AlQuran Cloud API · EveryAyah Audio · OpenStreetMap Overpass · Photon · Leaflet · Amiri & Scheherazade New Fonts"],
      privacy: [t(state.lang, "settingsPrivacy"), "Your prayer city, preferences, bookmarks, and learning progress stay stored locally in your browser. GPS coordinates are used strictly on-device for prayer timing, Qibla compass, and nearby mosque lookups."]
    };
    const [head, body] = infoMap[ctx.infoType] || infoMap.contact;
    return `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong>${esc(head)}</strong>
            <button class="pill-btn" id="close-modal-btn">✕</button>
          </div>
          <p style="margin:0; line-height:1.65; color:var(--ink-muted);">${esc(body)}</p>
        </div>
      </div>
    `;
  }

  return "";
}
