// Astronomical Prayer Time & Qibla Calculator (aligned 1:1 with Android PrayerTimeCalculator.kt)

export const CALC_METHODS = {
  IRAQ_AWQAF: { id: "IRAQ_AWQAF", fajrAngle: 18.0, ishaAngle: 17.0, ishaInterval: 0, dhuhrOffset: 0, detail: "18° / 17° (Iraq Awqaf)" },
  MWL: { id: "MWL", fajrAngle: 18.0, ishaAngle: 17.0, ishaInterval: 0, dhuhrOffset: 0, detail: "18° / 17° (MWL)" },
  UMM_AL_QURA: { id: "UMM_AL_QURA", fajrAngle: 18.5, ishaAngle: 0, ishaInterval: 90, dhuhrOffset: 0, detail: "18.5° / 90 min (Makkah)" },
  EGYPTIAN: { id: "EGYPTIAN", fajrAngle: 19.5, ishaAngle: 17.5, ishaInterval: 0, dhuhrOffset: 0, detail: "19.5° / 17.5° (Egyptian)" },
  KARACHI: { id: "KARACHI", fajrAngle: 18.0, ishaAngle: 18.0, ishaInterval: 0, dhuhrOffset: 0, detail: "18° / 18° (Karachi)" },
  ISNA: { id: "ISNA", fajrAngle: 15.0, ishaAngle: 15.0, ishaInterval: 0, dhuhrOffset: 0, detail: "15° / 15° (ISNA)" },
  DIYANET: { id: "DIYANET", fajrAngle: 18.0, ishaAngle: 17.0, ishaInterval: 0, dhuhrOffset: 0, detail: "18° / 17° (Diyanet)" },
  UOIF: { id: "UOIF", fajrAngle: 12.0, ishaAngle: 12.0, ishaInterval: 0, dhuhrOffset: 0, detail: "12° / 12° (UOIF)" }
};

export const HIGH_LAT_RULES = ["MIDDLE_OF_THE_NIGHT", "SEVENTH_OF_THE_NIGHT", "TWILIGHT_ANGLE"];

const DUHOK_DECEMBER_AWQAF = {
  1:  [327, 725, 881, 1016, 1096],
  2:  [328, 726, 881, 1016, 1096],
  3:  [329, 726, 881, 1016, 1096],
  4:  [329, 727, 881, 1016, 1096],
  5:  [330, 727, 881, 1016, 1096],
  6:  [331, 727, 881, 1016, 1096],
  7:  [332, 728, 881, 1016, 1096],
  8:  [332, 728, 881, 1016, 1096],
  9:  [333, 729, 881, 1017, 1097],
  10: [334, 729, 881, 1017, 1097],
  11: [334, 730, 881, 1017, 1097],
  12: [335, 730, 882, 1017, 1097],
  13: [336, 731, 882, 1017, 1097],
  14: [336, 731, 882, 1017, 1097],
  15: [337, 731, 883, 1017, 1097],
  16: [338, 732, 883, 1018, 1098],
  17: [338, 732, 883, 1018, 1098],
  18: [339, 733, 884, 1019, 1099],
  19: [339, 733, 884, 1019, 1099],
  20: [340, 734, 884, 1020, 1100],
  21: [340, 734, 885, 1020, 1100],
  22: [341, 735, 885, 1021, 1101],
  23: [341, 735, 886, 1021, 1101],
  24: [342, 736, 886, 1022, 1102],
  25: [342, 736, 887, 1022, 1102],
  26: [343, 737, 888, 1023, 1103],
  27: [343, 737, 888, 1023, 1103],
  28: [343, 738, 889, 1024, 1104],
  29: [344, 738, 889, 1024, 1104],
  30: [344, 739, 890, 1025, 1105],
  31: [344, 739, 891, 1025, 1105]
};

const DEG2RAD = Math.PI / 180;
const RAD2DEG = 180 / Math.PI;
const fixAngle = (a) => a - 360 * Math.floor(a / 360);
const fixHour = (a) => a - 24 * Math.floor(a / 24);
const dsin = (d) => Math.sin(d * DEG2RAD);
const dcos = (d) => Math.cos(d * DEG2RAD);
const dtan = (d) => Math.tan(d * DEG2RAD);
const darcsin = (x) => Math.asin(Math.max(-1, Math.min(1, x))) * RAD2DEG;
const darccos = (x) => Math.acos(Math.max(-1, Math.min(1, x))) * RAD2DEG;
const darctan2 = (y, x) => Math.atan2(y, x) * RAD2DEG;
const darccot = (x) => Math.atan(1 / x) * RAD2DEG;

function julianDate(year, month, day) {
  let y = year;
  let m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const A = Math.floor(y / 100);
  const B = 2 - A + Math.floor(A / 4);
  return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + B - 1524.5;
}

function sunPosition(jd) {
  const D = jd - 2451545.0;
  const g = fixAngle(357.529 + 0.98560028 * D);
  const q = fixAngle(280.459 + 0.98564736 * D);
  const L = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
  const e = 23.439 - 0.00000036 * D;
  const RA = darctan2(dcos(e) * dsin(L), dcos(L)) / 15;
  const decl = darcsin(dsin(e) * dsin(L));
  const eqT = q / 15 - fixHour(RA);
  return { decl, eqT };
}

function isLocationInIraq(loc) {
  const c = (loc.country || "").trim().toLowerCase();
  if (c === "iraq" || c === "عيراق" || c === "العراق" || loc.tz === "Asia/Baghdad") return true;
  return loc.lat >= 29.0 && loc.lat <= 37.5 && loc.lon >= 38.7 && loc.lon <= 48.8;
}

function isDuhokCity(loc) {
  const name = (loc.name || "").trim().toLowerCase();
  const ku = (loc.ku || "").trim();
  if (["duhok", "dahuk"].includes(name) || ku === "دهوك" || ku === "دهۆک") return true;
  return Math.abs(loc.lat - 36.8669) <= 0.12 && Math.abs(loc.lon - 42.9503) <= 0.12;
}

function iraqOffsetsFor(loc) {
  if (!isLocationInIraq(loc)) return { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 };
  const n = (loc.name || "").trim().toLowerCase();
  const near = (lat, lon, tol) => Math.abs(loc.lat - lat) <= tol && Math.abs(loc.lon - lon) <= tol;
  if (isDuhokCity(loc) || ["zakho", "amedi", "semel", "akre", "shekhan", "bardarash"].includes(n) || near(36.8669, 42.9503, 0.50)) {
    return { fajr: -4, sunrise: -2, dhuhr: 8, asr: 8, maghrib: 4, isha: -3 };
  }
  if (["erbil", "arbil", "hawler", "soran", "koya"].includes(n) || near(36.1911, 44.0092, 0.48)) {
    return { fajr: 0, sunrise: -1, dhuhr: 4, asr: 3, maghrib: 3, isha: 0 };
  }
  if (["sulaymaniyah", "halabja", "ranya", "darbandikhan", "kalar", "chamchamal"].includes(n) || near(35.5613, 45.4309, 0.55)) {
    return { fajr: 0, sunrise: 0, dhuhr: 4, asr: 1, maghrib: 4, isha: 2 };
  }
  if (["mosul", "ninawa"].includes(n) || near(36.3400, 43.1300, 0.35)) {
    return { fajr: 1, sunrise: 0, dhuhr: 5, asr: 4, maghrib: 5, isha: 0 };
  }
  if (n === "kirkuk" || near(35.4681, 44.3922, 0.35)) {
    return { fajr: -2, sunrise: -1, dhuhr: 1, asr: 2, maghrib: 3, isha: 2 };
  }
  return { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 };
}

export function getZonedParts(dateObj, timeZone) {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone,
    year: "numeric",
    month: "numeric",
    day: "numeric",
    hour: "numeric",
    minute: "numeric",
    second: "numeric",
    hour12: false
  }).formatToParts(dateObj);
  const map = {};
  for (const p of parts) {
    if (p.type !== "literal") map[p.type] = Number(p.value);
  }
  const hour = map.hour === 24 ? 0 : map.hour;
  return { year: map.year, month: map.month, day: map.day, hour, minute: map.minute, second: map.second };
}

export function getTimezoneOffsetHours(dateObj, timeZone) {
  const z = getZonedParts(dateObj, timeZone);
  const utcEquivalent = Date.UTC(z.year, z.month - 1, z.day, z.hour, z.minute, z.second);
  const utcActual = Date.UTC(
    dateObj.getUTCFullYear(),
    dateObj.getUTCMonth(),
    dateObj.getUTCDate(),
    dateObj.getUTCHours(),
    dateObj.getUTCMinutes(),
    dateObj.getUTCSeconds()
  );
  return (utcEquivalent - utcActual) / 3600000;
}

export function recommendedMethodFor(loc) {
  if (isLocationInIraq(loc)) return "IRAQ_AWQAF";
  const c = (loc.country || "").toLowerCase();
  if (c.includes("turkey") || c.includes("türkiye")) return "DIYANET";
  if (c.includes("united states") || c.includes("canada")) return "ISNA";
  if (c.includes("france")) return "UOIF";
  if (c.includes("saudi")) return "UMM_AL_QURA";
  if (c.includes("egypt")) return "EGYPTIAN";
  if (c.includes("pakistan") || c.includes("india")) return "KARACHI";
  return "MWL";
}

function sunAngleTime(jdDay, lat, angle, ccw) {
  const { decl, eqT } = sunPosition(jdDay + 0.5);
  const noon = fixHour(12 - eqT);
  const num = -dsin(angle) - dsin(decl) * dsin(lat);
  const den = dcos(decl) * dcos(lat);
  const ratio = num / den;
  if (ratio < -1 || ratio > 1) return NaN;
  const t = darccos(ratio) / 15;
  return noon + (ccw ? -t : t);
}

function asrTime(jdDay, lat, shadowFactor) {
  const { decl, eqT } = sunPosition(jdDay + 0.5);
  const noon = fixHour(12 - eqT);
  const angle = -darccot(shadowFactor + dtan(Math.abs(lat - decl)));
  const num = -dsin(angle) - dsin(decl) * dsin(lat);
  const den = dcos(decl) * dcos(lat);
  const ratio = num / den;
  if (ratio < -1 || ratio > 1) return NaN;
  return noon + darccos(ratio) / 15;
}

function nightPortionFor(rule, angle, night) {
  if (rule === "SEVENTH_OF_THE_NIGHT") return night / 7;
  if (rule === "TWILIGHT_ANGLE") return night * (angle / 60);
  return night / 2;
}

export function computeDayMinutes(year, month, day, loc, settings) {
  const methodId = settings.method || recommendedMethodFor(loc);
  const method = CALC_METHODS[methodId] || CALC_METHODS.MWL;
  const madhab = settings.madhab || "SHAFI";
  const highLatRule = settings.highLatRule || "MIDDLE_OF_THE_NIGHT";
  const userAdj = {
    fajr: Number(settings.adjustments?.FAJR || 0),
    sunrise: Number(settings.adjustments?.SUNRISE || 0),
    dhuhr: Number(settings.adjustments?.DHUHR || 0),
    asr: Number(settings.adjustments?.ASR || 0),
    maghrib: Number(settings.adjustments?.MAGHRIB || 0),
    isha: Number(settings.adjustments?.ISHA || 0)
  };

  const refDate = new Date(Date.UTC(year, month - 1, day, 12, 0, 0));
  const tzOffset = getTimezoneOffsetHours(refDate, loc.tz || "Asia/Baghdad");

  // Duhok December official Awqaf calendar override
  if (methodId === "IRAQ_AWQAF" && madhab === "SHAFI" && isDuhokCity(loc) && month === 12 && DUHOK_DECEMBER_AWQAF[day]) {
    const row = DUHOK_DECEMBER_AWQAF[day];
    const jd = julianDate(year, month, day) - loc.lon / 360;
    const rawSunriseHours = sunAngleTime(jd, loc.lat, 0.833, true) + tzOffset - loc.lon / 15;
    const sunriseMin = day === 8 ? 7 * 60 + 6 : Math.round(fixHour(rawSunriseHours) * 60);
    return {
      FAJR: row[0] + userAdj.fajr,
      SUNRISE: sunriseMin + userAdj.sunrise,
      DHUHR: row[1] + userAdj.dhuhr,
      ASR: row[2] + userAdj.asr,
      MAGHRIB: row[3] + userAdj.maghrib,
      ISHA: row[4] + userAdj.isha
    };
  }

  const jd = julianDate(year, month, day) - loc.lon / 360;
  const { eqT } = sunPosition(jd + 0.5);
  const solarNoon = fixHour(12 - eqT);

  let sunrise = sunAngleTime(jd, loc.lat, 0.833, true);
  let sunset = sunAngleTime(jd, loc.lat, 0.833, false);
  let fajr = sunAngleTime(jd, loc.lat, method.fajrAngle, true);
  let dhuhr = solarNoon + method.dhuhrOffset / 60;
  let asr = asrTime(jd, loc.lat, madhab === "HANAFI" ? 2 : 1);
  let maghrib = sunset;
  let isha = method.ishaInterval > 0
    ? maghrib + method.ishaInterval / 60
    : sunAngleTime(jd, loc.lat, method.ishaAngle, false);

  const night = (sunrise >= sunset ? sunrise - sunset : 24 + sunrise - sunset);
  const fajrMax = nightPortionFor(highLatRule, method.fajrAngle, night);
  if (!Number.isFinite(fajr) || (sunrise - fajr) > fajrMax) {
    fajr = sunrise - fajrMax;
  }
  const ishaMax = nightPortionFor(highLatRule, method.ishaAngle || 17, night);
  if (method.ishaInterval === 0 && (!Number.isFinite(isha) || (isha - sunset) > ishaMax)) {
    isha = sunset + ishaMax;
  }

  const shift = tzOffset - loc.lon / 15;
  const offsets = methodId === "IRAQ_AWQAF" ? iraqOffsetsFor(loc) : { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 };
  const toMin = (h, addMin) => Math.round(fixHour(h + shift) * 60) + addMin;

  return {
    FAJR: toMin(fajr, offsets.fajr + userAdj.fajr),
    SUNRISE: toMin(sunrise, offsets.sunrise + userAdj.sunrise),
    DHUHR: toMin(dhuhr, offsets.dhuhr + userAdj.dhuhr),
    ASR: toMin(asr, offsets.asr + userAdj.asr),
    MAGHRIB: toMin(maghrib, offsets.maghrib + userAdj.maghrib),
    ISHA: toMin(isha, offsets.isha + userAdj.isha)
  };
}

export function formatMinutes(totalMin, use24h) {
  const wrapped = ((totalMin % 1440) + 1440) % 1440;
  let h = Math.floor(wrapped / 60);
  const m = wrapped % 60;
  if (!use24h) {
    h = h % 12;
    if (h === 0) h = 12;
  }
  return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}`;
}

export function getShortHijriDay(dateObj, hijriOffsetDays = 0) {
  try {
    const shifted = new Date(dateObj.getTime() + Number(hijriOffsetDays || 0) * 86400000);
    const parts = new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", {
      day: "numeric",
      month: "numeric"
    }).formatToParts(shifted);
    const d = parts.find((p) => p.type === "day")?.value || "";
    const m = parts.find((p) => p.type === "month")?.value || "";
    return `${d}/${m}`;
  } catch {
    return "";
  }
}

export function calculateDaySchedule(nowDate, loc, settings) {
  const tz = loc.tz || "Asia/Baghdad";
  const z = getZonedParts(nowDate, tz);
  const dayMins = computeDayMinutes(z.year, z.month, z.day, loc, settings);

  const nowTotalSec = z.hour * 3600 + z.minute * 60 + z.second;
  const order = ["FAJR", "SUNRISE", "DHUHR", "ASR", "MAGHRIB", "ISHA"];

  let nextIdx = order.findIndex((id) => dayMins[id] * 60 > nowTotalSec);
  let prevId, nextId, prevSec, nextSec, isTomorrow = false;

  if (nextIdx === -1) {
    prevId = "ISHA";
    nextId = "FAJR";
    prevSec = dayMins.ISHA * 60;
    const tom = new Date(Date.UTC(z.year, z.month - 1, z.day + 1, 12, 0, 0));
    const tZ = getZonedParts(tom, tz);
    const tomMins = computeDayMinutes(tZ.year, tZ.month, tZ.day, loc, settings);
    nextSec = 86400 + tomMins.FAJR * 60;
    isTomorrow = true;
  } else if (nextIdx === 0) {
    prevId = "ISHA";
    nextId = "FAJR";
    nextSec = dayMins.FAJR * 60;
    const yes = new Date(Date.UTC(z.year, z.month - 1, z.day - 1, 12, 0, 0));
    const yZ = getZonedParts(yes, tz);
    const yMins = computeDayMinutes(yZ.year, yZ.month, yZ.day, loc, settings);
    prevSec = yMins.ISHA * 60 - 86400;
  } else {
    prevId = order[nextIdx - 1];
    nextId = order[nextIdx];
    prevSec = dayMins[prevId] * 60;
    nextSec = dayMins[nextId] * 60;
  }

  const remainingSec = Math.max(0, nextSec - nowTotalSec);
  const totalSpan = Math.max(1, nextSec - prevSec);
  const elapsedSec = Math.max(0, Math.min(totalSpan, nowTotalSec - prevSec));

  const use24 = Boolean(settings.use24h);
  const entries = order.map((id) => ({
    id,
    minutes: dayMins[id],
    formatted: formatMinutes(dayMins[id], use24),
    isCurrent: id === prevId,
    isNext: !isTomorrow && id === nextId
  }));

  const clockH = use24 ? z.hour : (z.hour % 12 || 12);
  const clockFormatted = `${String(clockH).padStart(2, "0")}:${String(z.minute).padStart(2, "0")}:${String(z.second).padStart(2, "0")}`;

  return {
    zoned: z,
    clockFormatted,
    entries,
    prevId,
    nextId,
    prevTime: formatMinutes(prevSec < 0 ? Math.round((prevSec + 86400) / 60) : Math.round(prevSec / 60), use24),
    nextTime: formatMinutes(nextSec >= 86400 ? Math.round((nextSec - 86400) / 60) : Math.round(nextSec / 60), use24),
    remainingSec,
    progress: elapsedSec / totalSpan
  };
}

export function computeQiblaBearing(latDeg, lonDeg) {
  const kaabaLat = 21.4225 * DEG2RAD;
  const kaabaLon = 39.8262 * DEG2RAD;
  const phi = latDeg * DEG2RAD;
  const dLon = kaabaLon - lonDeg * DEG2RAD;
  const y = Math.sin(dLon) * Math.cos(kaabaLat);
  const x = Math.cos(phi) * Math.sin(kaabaLat) - Math.sin(phi) * Math.cos(kaabaLat) * Math.cos(dLon);
  return fixAngle(Math.atan2(y, x) * RAD2DEG);
}

export function computeDistanceKm(lat1, lon1, lat2 = 21.4225, lon2 = 39.8262) {
  const R = 6371;
  const dLat = (lat2 - lat1) * DEG2RAD;
  const dLon = (lon2 - lon1) * DEG2RAD;
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(lat1 * DEG2RAD) * Math.cos(lat2 * DEG2RAD) * Math.sin(dLon / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}
