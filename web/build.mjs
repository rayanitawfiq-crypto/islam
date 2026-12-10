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
  const leafletDst = path.join(distDir, "vendor", "leaflet");
  copyDir(leafletSrc, leafletDst);
}

// Inject <base href="..."> in dist/index.html for subpath hosting (e.g. /islam/)
const indexPath = path.join(distDir, "index.html");
let indexHtml = fs.readFileSync(indexPath, "utf8");
if (!indexHtml.includes("<base ")) {
  indexHtml = indexHtml.replace(
    "<head>",
    `<head>\n  <base href="${basePath}" />`
  );
}
if (fs.existsSync(leafletSrc)) {
  indexHtml = indexHtml
    .replace(
      'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" crossorigin=""',
      './vendor/leaflet/leaflet.css"'
    )
    .replace(
      'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" crossorigin=""',
      './vendor/leaflet/leaflet.js"'
    );
}
fs.writeFileSync(indexPath, indexHtml, "utf8");

// Update manifest start_url and scope to match basePath
const manifestPath = path.join(distDir, "manifest.webmanifest");
if (fs.existsSync(manifestPath)) {
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  manifest.start_url = basePath;
  manifest.scope = basePath;
  fs.writeFileSync(manifestPath, JSON.stringify(manifest, null, 2) + "\n", "utf8");
}

console.log(`Built ./dist successfully with base path: ${basePath}`);
