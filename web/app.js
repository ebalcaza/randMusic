// =====================================================================
// RandMusic — demos interactivas del sitio
//  1. Barras del visualizador del teléfono de muestra.
//  2. Demo del aleatorio (cada mezcla es distinta a la anterior).
//  3. Temas: los mismos colores que la app (ui/theme/AppPalettes.kt).
// =====================================================================

// ---------- 0. LINK DE DESCARGA  ✏️ EDITAR AQUÍ ----------
// Todos los botones "Descargar" usan esta dirección.
//  - Si el APK está dentro del sitio (carpeta web/descargas/):
//      "descargas/RandMusic.apk"
//  - Si lo subiste como Release de GitHub (recomendado, ver docs/PUBLICAR_APK.md):
//      "https://github.com/TU-USUARIO/TU-REPO/releases/latest/download/RandMusic.apk"
const DOWNLOAD_URL = "descargas/RandMusic.apk";
document.querySelectorAll("a[data-download]").forEach((a) => (a.href = DOWNLOAD_URL));

// ---------- 1. Visualizador ----------
const bars = document.getElementById("bars");
for (let i = 0; i < 18; i++) {
  const b = document.createElement("i");
  b.style.setProperty("--h", `${35 + Math.random() * 60}%`);
  b.style.animationDelay = `${(i * 0.07).toFixed(2)}s`;
  b.style.animationDuration = `${0.7 + Math.random() * 0.8}s`;
  bars.appendChild(b);
}

// ---------- 2. Aleatorio ----------
const SONGS = [
  ["Luces de la ciudad", "3:41"], ["Viaje en el tiempo", "4:05"], ["Mañana de sol", "2:58"],
  ["Ritmo del sur", "3:22"], ["Noche eléctrica", "5:10"], ["Café y lluvia", "3:07"],
  ["Ruta 40", "4:33"], ["Eco", "2:49"],
];
const playlist = document.getElementById("playlist");
const countEl = document.getElementById("shuffle-count");
let lastOrder = "";
let count = 0;

/**
 * Igual que el botón "Aleatorio" de una lista en la app: mezcla TODA la
 * lista y arranca por una canción al azar. Nunca repite la mezcla
 * anterior ni empieza por la misma canción que la vez pasada.
 */
let lastFirst = "";
function shuffle() {
  let order;
  do {
    order = [...SONGS];
    for (let i = order.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [order[i], order[j]] = [order[j], order[i]];
    }
  } while (order.map((s) => s[0]).join() === lastOrder || order[0][0] === lastFirst);
  lastOrder = order.map((s) => s[0]).join();
  lastFirst = order[0][0];

  playlist.innerHTML = "";
  order.forEach(([title, dur], i) => {
    const li = document.createElement("li");
    if (i === 0) li.className = "now";
    li.style.animationDelay = `${i * 0.04}s`;
    li.innerHTML = `<span></span><small></small>`;
    li.firstChild.textContent = title;
    li.lastChild.textContent = dur;
    playlist.appendChild(li);
  });
}
document.getElementById("shuffle-btn").addEventListener("click", () => {
  shuffle();
  countEl.textContent = `Mezclas generadas: ${++count} · ninguna igual a la anterior`;
});
shuffle();

// ---------- 3. Temas ----------
// [nombre, fondo, paneles, principal, acento (complementario), texto, degradé medio]
const THEMES = [
  ["Oscuro", "#0B0F0D", "#161B18", "#1DB954", "#8CF5B4", "#FFFFFF", "#10291B"],
  ["Claro", "#F6F7FB", "#FFFFFF", "#5B3CC4", "#E8A317", "#1A1C24", "#E9E4FA"],
  ["Rojo", "#150407", "#26090E", "#E53935", "#26C6DA", "#FFF1F2", "#4A0E17"],
  ["Azul", "#050B1A", "#0D1830", "#2979FF", "#FF9100", "#EAF1FF", "#0C2459"],
  ["Verde", "#03140B", "#082616", "#00C853", "#D500F9", "#E8FFF1", "#0B3D22"],
  ["Amarillo", "#141204", "#25210A", "#FFD600", "#7C4DFF", "#FFFBE6", "#3D3409"],
  ["Rosa", "#1A0612", "#2C0B1F", "#FF4FA3", "#00E5B0", "#FFEEF6", "#4D1235"],
];
const phone = document.getElementById("phone");
const themesEl = document.getElementById("themes");
const SLOTS = ["Fondo", "Paneles", "Principal", "Acento", "Texto"];
const pickers = [];

function paintPhone([bg, panel, primary, accent, text]) {
  phone.style.setProperty("--p-bg", bg);
  phone.style.setProperty("--p-panel", panel);
  phone.style.setProperty("--p-primary", primary);
  phone.style.setProperty("--p-accent", accent);
  phone.style.setProperty("--p-text", text);
}

function selectButton(btn) {
  themesEl.querySelectorAll(".theme-btn").forEach((b) => b.setAttribute("aria-pressed", b === btn));
}

THEMES.forEach(([name, bg, panel, primary, accent, text, mid], i) => {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = "theme-btn";
  btn.style.setProperty("--t-bg", bg);
  btn.style.setProperty("--t-bg2", mid);
  btn.style.setProperty("--t-text", text);
  btn.setAttribute("aria-pressed", i === 0);
  btn.innerHTML = `<span></span><div class="sw">${[primary, accent, text, panel]
    .map((c) => `<i style="background:${c}"></i>`).join("")}</div>`;
  btn.firstChild.textContent = name;
  btn.addEventListener("click", () => {
    const colors = [bg, panel, primary, accent, text];
    paintPhone(colors);
    selectButton(btn);
    pickers.forEach((p, k) => (p.value = colors[k]));
    phone.scrollIntoView({ behavior: "smooth", block: "center" });
  });
  themesEl.appendChild(btn);
});

// Selector de 5 colores (tema personalizado).
const pickersEl = document.getElementById("pickers");
SLOTS.forEach((label, k) => {
  const wrap = document.createElement("label");
  const input = document.createElement("input");
  input.type = "color";
  input.value = THEMES[0][k + 1];
  input.addEventListener("input", () => {
    paintPhone(pickers.map((p) => p.value));
    selectButton(null);
  });
  pickers.push(input);
  wrap.append(input, label);
  pickersEl.appendChild(wrap);
});
