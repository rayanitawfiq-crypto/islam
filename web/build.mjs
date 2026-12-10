import fs from "node:fs";
import path from "node:path";

function parseBasePath() {
  const args = process.argv.slice(2);
  let base = process.env.BASE_PATH || "/";
  for (let i = 0; i < args.length; i++) {
    if (args[i].startsWith("--base=")) {
      base = args[i].slice("--base=".length);
    } else if (args[i] === "--base" && args[i + 1]) {
      base = args[i + 1];
      i++;
    }
  }
  if (!base.startsWith("/")) base = `/${base}`;
  if (!base.endsWith("/")) base = `${base}/`;
  return base;
}

const rootDir = process.cwd();
const srcDir = path.join(rootDir, "web");
const distDir = path.join(rootDir, "dist");
const basePath = parseBasePath();
const buildStamp = Date.now().toString(36);

fs.rmSync(distDir, { recursive: true, force: true });
fs.mkdirSync(distDir, { recursive: true });

function copyDir(from, to) {
  fs.mkdirSync(to, { recursive: true });
  for (const entry of fs.readdirSync(from, { withFileTypes: true })) {
    if (entry.name === "build.mjs") continue;
    const srcPath = path.join(from, entry.name);
    const dstPath = path.join(to, entry.name);
    if (entry.isDirectory()) {
      copyDir(srcPath, dstPath);
    } else {
      fs.copyFileSync(srcPath, dstPath);
    }
  }
}

copyDir(srcDir, distDir);

// Bundle Leaflet from node_modules into dist/vendor/leaflet
const leafletSrc = path.join(rootDir, "node_modules", "leaflet", "dist");
if (fs.existsSync(leafletSrc)) {
  copyDir(leafletSrc, path.join(distDir, "vendor", "leaflet"));
}

// Keep all paths relative (./) so site works at any repo subpath (/islam/, /Islam/, /),
// and add cache-busting query string on styles.css + app.js
const indexPath = path.join(distDir, "index.html");
let indexHtml = fs.readFileSync(indexPath, "utf8");
if (fs.existsSync(leafletSrc)) {
  indexHtml = indexHtml
    .replace("https://unpkg.com/leaflet@1.9.4/dist/leaflet.css", "./vendor/leaflet/leaflet.css")
    .replace("https://unpkg.com/leaflet@1.9.4/dist/leaflet.js", "./vendor/leaflet/leaflet.js")
    .replaceAll(' crossorigin=""', "");
}
indexHtml = indexHtml
  .replace('href="./styles.css"', `href="./styles.css?v=${buildStamp}"`)
  .replace('src="./js/app.js"', `src="./js/app.js?v=${buildStamp}"`);
fs.writeFileSync(indexPath, indexHtml, "utf8");

// Stamp Service Worker cache version so every deploy busts old cache automatically
const swPath = path.join(distDir, "sw.js");
if (fs.existsSync(swPath)) {
  let swText = fs.readFileSync(swPath, "utf8");
  swText = swText.replace('const CACHE_NAME = "islam-pwa-v3";', `const CACHE_NAME = "islam-pwa-${buildStamp}";`);
  fs.writeFileSync(swPath, swText, "utf8");
}

// Keep manifest paths relative so Add-to-Home-Screen works across any GitHub Pages subpath
const manifestPath = path.join(distDir, "manifest.webmanifest");
if (fs.existsSync(manifestPath)) {
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  manifest.start_url = "./";
  manifest.scope = "./";
  fs.writeFileSync(manifestPath, JSON.stringify(manifest, null, 2) + "\n", "utf8");
}

console.log(`Built ./dist successfully (base hint: ${basePath}, stamp: ${buildStamp})`);
