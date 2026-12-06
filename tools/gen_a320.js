// Livree "MineAir France" (marque inventee) sur l'Airbus A320 de MTR (licence MIT).
// Usage : node tools/gen_a320.js <dossier assets/mtr extrait du jar MTR>
// Part de la livree Lufthansa de MTR pour savoir quelles zones sont peintes (derive, moteurs, ventre),
// les repeint en bleu nuit a partir de la texture blanche (le logo disparait), efface le nom
// et ecrit "MINEAIR FRANCE" a la place. Ecrit la texture et tools/out/a320_vehicles.json.
const fs = require('fs');
const path = require('path');
const { readPng, writePng } = require('./png');

const mtr = process.argv[2];
if (!mtr) { console.error('Usage : node tools/gen_a320.js <assets/mtr>'); process.exit(1); }
const base = readPng(path.join(mtr, 'textures/vehicle/a320.png'));
const lh = readPng(path.join(mtr, 'textures/vehicle/a320_lufthansa.png'));
const { w, px } = base;
const out = Buffer.from(px);
const NAVY = [27, 42, 107], RED = [200, 30, 45];
const diff = i => Math.abs(px[i] - lh.px[i]) + Math.abs(px[i + 1] - lh.px[i + 1]) + Math.abs(px[i + 2] - lh.px[i + 2]) > 40;

// Noms "Lufthansa" (en pixels de la texture 4096) : on n'y peint rien, on y ecrit la marque.
const WORDMARKS = [[780, 1630, 1390, 1740], [1650, 1700, 2270, 1800]];
const ERASE = WORDMARKS.concat([[2010, 770, 2090, 1390], [2170, 770, 2250, 1390], [0, 2530, 290, 2590]]); // noms sur le dessus, petits logos
const FINS = [[0, 2580, 362, 3000], [365, 2580, 735, 3000]]; // derives : peintes d'un bord a l'autre (le logo blanc disparait)
const inRect = (x, y, r) => x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
const spans = new Map(); // ligne -> [xmin, xmax] des pixels peints de chaque derive
FINS.forEach((r, k) => {
  for (let y = r[1]; y <= r[3]; y++) {
    let a = -1, b = -1;
    for (let x = r[0]; x <= r[2]; x++) if (diff((y * w + x) * 4)) { if (a < 0) a = x; b = x; }
    if (a >= 0) spans.set(k * 1e5 + y, [a, b]);
  }
});
const inFin = (x, y) => FINS.some((r, k) => { const s = inRect(x, y, r) && spans.get(k * 1e5 + y); return s && x >= s[0] && x <= s[1]; });

for (let y = 0; y < base.h; y++) for (let x = 0; x < w; x++) {
  const i = (y * w + x) * 4;
  if (!px[i + 3] || !(diff(i) || inFin(x, y)) || ERASE.some(r => inRect(x, y, r))) continue;
  const shade = (px[i] + px[i + 1] + px[i + 2]) / 765; // relief de la texture blanche
  for (let c = 0; c < 3; c++) out[i + c] = Math.round(NAVY[c] * (0.55 + 0.45 * shade));
}

// Police 5x7 (seulement les lettres utiles).
const FONT = {
  M: ['10001', '11011', '10101', '10101', '10001', '10001', '10001'], I: ['111', '010', '010', '010', '010', '010', '111'],
  N: ['10001', '11001', '10101', '10011', '10001', '10001', '10001'], E: ['11111', '10000', '10000', '11110', '10000', '10000', '11111'],
  A: ['01110', '10001', '10001', '11111', '10001', '10001', '10001'], R: ['11110', '10001', '10001', '11110', '10100', '10010', '10001'],
  F: ['11111', '10000', '10000', '11110', '10000', '10000', '10000'], C: ['01111', '10000', '10000', '10000', '10000', '10000', '01111'],
  ' ': ['00', '00', '00', '00', '00', '00', '00'],
};
// La marque prend la place exacte de l'ancien nom (boite des pixels peints dans le rectangle).
for (const r of WORDMARKS) {
  let x0 = 1e9, y0 = 1e9, x1 = -1, y1 = -1;
  for (let y = r[1]; y <= r[3]; y++) for (let x = r[0]; x <= r[2]; x++) {
    if (diff((y * w + x) * 4)) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
  }
  if (x1 < 0) throw new Error('nom introuvable dans ' + r);
  const text = 'MINEAIR FRANCE';
  const cols = [...text].reduce((n, ch) => n + FONT[ch][0].length + 1, -1);
  const s = Math.max(1, Math.floor(Math.min((x1 - x0 + 1) / cols, (y1 - y0 + 1) / 7)));
  let cx = x0 + Math.floor((x1 - x0 + 1 - cols * s) / 2);
  const cy = y0 + Math.floor((y1 - y0 + 1 - 7 * s) / 2);
  [...text].forEach((ch, k) => {
    const g = FONT[ch], color = k < 7 ? RED : NAVY; // "MINEAIR" en rouge, "FRANCE" en bleu
    for (let gy = 0; gy < 7; gy++) for (let gx = 0; gx < g[gy].length; gx++) {
      if (g[gy][gx] !== '1') continue;
      for (let dy = 0; dy < s; dy++) for (let dx = 0; dx < s; dx++) {
        const i = ((cy + gy * s + dy) * w + cx + gx * s + dx) * 4;
        out[i] = color[0]; out[i + 1] = color[1]; out[i + 2] = color[2]; out[i + 3] = 255;
      }
    }
    cx += (g[0].length + 1) * s;
  });
}

const tex = path.join(__dirname, '../src/main/resources/assets/lapapeterie_mtr/textures/vehicle/lp_a320_mineair.png');
writePng(tex, { w, h: base.h, px: out });

// Vehicules : l'A320 de MTR avec nos sons de reacteur, et la livree MineAir France.
const res = JSON.parse(fs.readFileSync(path.join(mtr, 'mtr_custom_resources.json'), 'utf8'));
const src = res.vehicles.find(v => v.id === 'a320');
const sounds = { legacySpeedSoundBaseResource: 'lapapeterie_a320', legacySpeedSoundCount: 1, legacyConstantPlaybackSpeed: false };
const mineair = JSON.parse(JSON.stringify({ ...src, ...sounds, id: 'lp_a320_mineair', name: 'Airbus A320 (MineAir France)', color: '1B2A6B' })
  .replaceAll('mtr:textures/vehicle/a320.png', 'lapapeterie_mtr:textures/vehicle/lp_a320_mineair.png'));
mineair.tags = (mineair.tags || []).filter(t => !t.startsWith('mod:')).concat('mod:lapapeterie_mtr');
fs.mkdirSync(path.join(__dirname, 'out'), { recursive: true });
fs.writeFileSync(path.join(__dirname, 'out/a320_vehicles.json'), JSON.stringify([{ ...src, ...sounds }, mineair], null, 1));
console.log('A320 MineAir France ecrit');
