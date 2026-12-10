// Multi-source OpenStreetMap Mosque Finder (Overpass + Photon Komoot + Nominatim) + Leaflet Dark Map Controller

const OVERPASS_ENDPOINTS = [
  "https://lz4.overpass-api.de/api/interpreter",
  "https://overpass.kumi.systems/api/interpreter",
  "https://overpass.private.coffee/api/interpreter",
  "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
];

export function haversineMeters(lat1, lon1, lat2, lon2) {
  const R = 6371000;
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export function formatMosqueDistance(meters) {
  if (!Number.isFinite(meters) || meters <= 0) return "0 m";
  if (meters < 1000) return `${Math.round(meters)} m`;
  return `${(meters / 1000).toFixed(1)} km`;
}

function pickLocalizedMosqueName(tags, lang) {
  if (!tags) return "";
  if (lang?.startsWith("kmr") || lang?.startsWith("ckb")) {
    return tags["name:ku"] || tags["name:ckb"] || tags["name:ar"] || tags.name || tags["name:en"] || "";
  }
  if (lang === "ar") {
    return tags["name:ar"] || tags.name || tags["name:en"] || "";
  }
  if (lang === "tr") return tags["name:tr"] || tags.name || tags["name:en"] || "";
  if (lang === "fa") return tags["name:fa"] || tags.name || tags["name:ar"] || "";
  return tags["name:en"] || tags.name || tags["name:ar"] || "";
}

async function fetchJsonWithTimeout(url, timeoutMs = 8000) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const resp = await fetch(url, {
      signal: ctrl.signal,
      headers: { Accept: "application/json" }
    });
    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const ct = (resp.headers.get("content-type") || "").toLowerCase();
    const text = await resp.text();
    if (!ct.includes("json") && !text.trim().startsWith("{") && !text.trim().startsWith("[")) {
      throw new Error("Non-JSON response");
    }
    return JSON.parse(text);
  } finally {
    clearTimeout(timer);
  }
}

function finalizeMosqueList(items, maxDistanceMeters = 45000) {
  const deduped = [];
  const seenIds = new Set();
  const sorted = [...items]
    .filter((m) => Number.isFinite(m.lat) && Number.isFinite(m.lon) && m.distanceMeters <= maxDistanceMeters)
    .sort((a, b) => a.distanceMeters - b.distanceMeters);

  for (const m of sorted) {
    if (seenIds.has(m.id)) continue;
    const tooClose = deduped.some((existing) => haversineMeters(existing.lat, existing.lon, m.lat, m.lon) < 30);
    if (tooClose) continue;
    seenIds.add(m.id);
    deduped.push({ ...m, isNearest: false });
  }
  if (deduped.length > 0) deduped[0].isNearest = true;
  return deduped.slice(0, 60);
}

function parseOverpassJson(json, userLat, userLon, lang) {
  const out = [];
  for (const el of json.elements || []) {
    const lat = el.lat ?? el.center?.lat;
    const lon = el.lon ?? el.center?.lon;
    if (lat == null || lon == null) continue;
    const tags = el.tags || {};
    const street = tags["addr:street"] || tags["addr:suburb"] || tags["addr:city"] || null;
    out.push({
      id: `${el.type}_${el.id}`,
      name: pickLocalizedMosqueName(tags, lang),
      streetName: street,
      lat: Number(lat),
      lon: Number(lon),
      distanceMeters: haversineMeters(userLat, userLon, Number(lat), Number(lon)),
      isNearest: false
    });
  }
  return finalizeMosqueList(out);
}

async function queryOverpassRadius(lat, lon, radiusMeters, lang) {
  const query = `[out:json][timeout:12];(nwr["amenity"="place_of_worship"]["religion"="muslim"](around:${radiusMeters},${lat},${lon});nwr["building"="mosque"](around:${radiusMeters},${lat},${lon}););out center tags;`;
  for (const endpoint of OVERPASS_ENDPOINTS) {
    try {
      const json = await fetchJsonWithTimeout(`${endpoint}?data=${encodeURIComponent(query)}`, 8000);
      if (json && !json.error && Array.isArray(json.elements)) {
        const list = parseOverpassJson(json, lat, lon, lang);
        if (list.length > 0) return list;
      }
    } catch {}
  }
  return [];
}

function looksLikeMosqueFeature(props) {
  const osmVal = String(props.osm_value || "").toLowerCase();
  const osmKey = String(props.osm_key || "").toLowerCase();
  const name = String(props.name || "").toLowerCase();
  if (osmKey === "amenity" && osmVal === "place_of_worship") return true;
  if (osmKey === "building" && osmVal === "mosque") return true;
  return /mosque|masjid|jami|camii|مزگەفت|مزگه|مسجد|جامع/.test(name);
}

async function queryPhotonMosques(lat, lon) {
  const terms = ["mosque", "مسجد", "مزگەفت"];
  const requests = terms.map((q) => {
    const url = `https://photon.komoot.io/api/?q=${encodeURIComponent(q)}&lat=${lat}&lon=${lon}&limit=25`;
    return fetchJsonWithTimeout(url, 8000).catch(() => null);
  });
  const payloads = await Promise.all(requests);
  const out = [];
  for (const data of payloads) {
    for (const f of data?.features || []) {
      const coords = f.geometry?.coordinates;
      const props = f.properties || {};
      if (!Array.isArray(coords) || coords.length < 2) continue;
      if (!looksLikeMosqueFeature(props)) continue;
      const mLon = Number(coords[0]);
      const mLat = Number(coords[1]);
      const dist = haversineMeters(lat, lon, mLat, mLon);
      const id = `${props.osm_type || "p"}_${props.osm_id || `${mLat.toFixed(5)}_${mLon.toFixed(5)}`}`;
      out.push({
        id,
        name: props.name || "",
        streetName: props.street || props.district || props.city || props.county || null,
        lat: mLat,
        lon: mLon,
        distanceMeters: dist,
        isNearest: false
      });
    }
  }
  return finalizeMosqueList(out, 45000);
}

async function queryNominatimMosques(lat, lon) {
  const d = 0.25;
  const viewbox = `${lon - d},${lat + d},${lon + d},${lat - d}`;
  const url = `https://nominatim.openstreetmap.org/search?format=jsonv2&q=mosque&bounded=1&viewbox=${encodeURIComponent(viewbox)}&limit=30`;
  try {
    const arr = await fetchJsonWithTimeout(url, 8000);
    if (!Array.isArray(arr)) return [];
    const out = arr.map((item) => {
      const mLat = Number(item.lat);
      const mLon = Number(item.lon);
      return {
        id: `${item.osm_type || "n"}_${item.osm_id || item.place_id}`,
        name: item.name || (item.display_name || "").split(",")[0] || "",
        streetName: (item.display_name || "").split(",").slice(1, 3).join(", ").trim() || null,
        lat: mLat,
        lon: mLon,
        distanceMeters: haversineMeters(lat, lon, mLat, mLon),
        isNearest: false
      };
    });
    return finalizeMosqueList(out, 45000);
  } catch {
    return [];
  }
}

export async function fetchNearbyMosques(lat, lon, lang) {
  // Run Photon in parallel with a quick 5km Overpass lookup so list always returns fast and reliably
  const [overpass5, photonList] = await Promise.all([
    queryOverpassRadius(lat, lon, 5000, lang),
    queryPhotonMosques(lat, lon)
  ]);

  if (overpass5.length >= 5) {
    return finalizeMosqueList([...overpass5, ...photonList]);
  }
  if (overpass5.length > 0 || photonList.length >= 5) {
    return finalizeMosqueList([...overpass5, ...photonList]);
  }

  // Wider fallback (Overpass 20km + Nominatim)
  const [overpass20, nominatimList] = await Promise.all([
    queryOverpassRadius(lat, lon, 20000, lang),
    queryNominatimMosques(lat, lon)
  ]);
  const combined = finalizeMosqueList([...overpass5, ...photonList, ...overpass20, ...nominatimList]);
  return combined;
}

let leafletInstance = null;

export function destroyMosqueMap() {
  if (leafletInstance) {
    try {
      leafletInstance.remove();
    } catch {}
    leafletInstance = null;
  }
}

export function mountMosqueLeafletMap({
  containerId,
  userLat,
  userLon,
  mosques,
  selectedId,
  defaultName,
  onSelectMosque
}) {
  const el = document.getElementById(containerId);
  if (!el) return false;
  if (typeof window.L === "undefined") return false;

  destroyMosqueMap();
  const L = window.L;
  const map = L.map(el, { zoomControl: false, attributionControl: false }).setView([userLat, userLon], 14);
  leafletInstance = map;

  L.tileLayer("https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png", {
    subdomains: "abcd",
    maxZoom: 19
  }).addTo(map);

  // User blue location halo + dot
  L.circleMarker([userLat, userLon], {
    radius: 14,
    color: "transparent",
    fillColor: "#2196F3",
    fillOpacity: 0.25
  }).addTo(map);
  L.circleMarker([userLat, userLon], {
    radius: 7,
    color: "#ffffff",
    weight: 2.5,
    fillColor: "#2196F3",
    fillOpacity: 1
  }).addTo(map);

  const selectedMosque = mosques.find((m) => m.id === selectedId) || null;
  if (selectedMosque) {
    L.polyline(
      [[userLat, userLon], [selectedMosque.lat, selectedMosque.lon]],
      { color: "#F2C14E", weight: 3, dashArray: "6 6", opacity: 0.85 }
    ).addTo(map);
  }

  for (const m of mosques) {
    const isSel = m.id === selectedId;
    const marker = L.circleMarker([m.lat, m.lon], {
      radius: isSel ? 11 : 8,
      color: isSel ? "#FFFFFF" : "#F2C14E",
      weight: 2.2,
      fillColor: isSel ? "#F2C14E" : "#102A25",
      fillOpacity: 1
    }).addTo(map);
    marker.bindTooltip(`${m.name || defaultName} · ${formatMosqueDistance(m.distanceMeters)}`, {
      direction: "top",
      offset: [0, -8]
    });
    marker.on("click", () => onSelectMosque(m));
  }

  return true;
}

export function zoomMosqueMap(delta) {
  if (!leafletInstance) return;
  if (delta > 0) leafletInstance.zoomIn();
  else leafletInstance.zoomOut();
}

export function recenterMosqueMap(lat, lon) {
  if (!leafletInstance) return;
  leafletInstance.setView([lat, lon], 15, { animate: true });
}
