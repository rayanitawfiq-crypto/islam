// Overpass OpenStreetMap Mosque Finder + Leaflet Dark Map Controller

const OVERPASS_ENDPOINTS = [
  "https://overpass-api.de/api/interpreter",
  "https://overpass.kumi.systems/api/interpreter",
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

function parseOverpassJson(json, userLat, userLon, lang) {
  const seen = new Set();
  const list = [];
  for (const el of json.elements || []) {
    const lat = el.lat ?? el.center?.lat;
    const lon = el.lon ?? el.center?.lon;
    if (lat == null || lon == null) continue;
    const id = `${el.type}_${el.id}`;
    if (seen.has(id)) continue;
    seen.add(id);
    const tags = el.tags || {};
    const street = tags["addr:street"] || tags["addr:suburb"] || tags["addr:city"] || null;
    list.push({
      id,
      name: pickLocalizedMosqueName(tags, lang),
      streetName: street,
      lat,
      lon,
      distanceMeters: haversineMeters(userLat, userLon, lat, lon),
      isNearest: false
    });
  }
  list.sort((a, b) => a.distanceMeters - b.distanceMeters);
  if (list.length > 0) list[0].isNearest = true;
  return list.slice(0, 60);
}

async function queryOverpassRadius(lat, lon, radiusMeters, lang) {
  const query = `[out:json][timeout:18];(nwr["amenity"="place_of_worship"]["religion"="muslim"](around:${radiusMeters},${lat},${lon});nwr["building"="mosque"](around:${radiusMeters},${lat},${lon}););out center tags;`;
  for (const endpoint of OVERPASS_ENDPOINTS) {
    try {
      const resp = await fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
        body: "data=" + encodeURIComponent(query)
      });
      if (!resp.ok) continue;
      const json = await resp.json();
      return parseOverpassJson(json, lat, lon, lang);
    } catch {}
  }
  throw new Error("Overpass unreachable");
}

export async function fetchNearbyMosques(lat, lon, lang) {
  const r5 = await queryOverpassRadius(lat, lon, 5000, lang);
  if (r5.length >= 5) return r5;
  const r15 = await queryOverpassRadius(lat, lon, 15000, lang);
  if (r15.length > 0) return r15;
  return queryOverpassRadius(lat, lon, 35000, lang);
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
