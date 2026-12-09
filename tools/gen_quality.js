// Textures des blocs et objets : dessinees en 512 (icones 128), puis reduites par moyenne de zone pour chaque niveau.
// node tools/gen_quality.js
const fs = require('fs');
const path = require('path');
const { writePng } = require('./png');

const RES = path.join(__dirname, '../src/main/resources');
const LEVELS = { realistic: 512, very_high: 256, high: 128, '': 64, low: 32, very_low: 32 };

// ---------------------------------------------------------------- outils
const clamp = (v, a = 0, b = 255) => Math.max(a, Math.min(b, v));
const mix = (a, b, t) => a.map((x, i) => x + (b[i] - x) * t);
const sat = t => clamp(t, 0, 1);
const smooth = (a, b, x) => { const t = sat((x - a) / (b - a)); return t * t * (3 - 2 * t); };
function hash(x, y, s = 0) { let h = (x * 374761393 + y * 668265263 + s * 982451653) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
function vnoise(x, y, s) {
  const xi = Math.floor(x), yi = Math.floor(y), xf = x - xi, yf = y - yi;
  const u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf);
  const a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s);
  return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
}
// Bruit fractal : seules les octaves visibles a la resolution R sont ajoutees (-0.5..0.5).
function fbm(R, u, v, f0, s = 0, maxF = Infinity) {
  let sum = 0, amp = 0.5, tot = 0;
  for (let f = f0; f <= Math.min(R / 2, maxF); f *= 2) { sum += (vnoise(u * f, v * f, s + f) - 0.5) * amp; tot += amp; amp *= 0.55; }
  return tot ? sum / tot * 0.5 / 0.5 : 0;
}
// Cellules (gravillons, eclats) : renvoie [distance au centre le plus proche (en cellules), valeur aleatoire].
function cells(u, v, f, s) {
  const x = u * f, y = v * f, xi = Math.floor(x), yi = Math.floor(y); let best = 9, val = 0;
  for (let j = -1; j <= 1; j++) for (let i = -1; i <= 1; i++) {
    const cx = xi + i + hash(xi + i, yi + j, s), cy = yi + j + hash(xi + i, yi + j, s + 1); const d = Math.hypot(x - cx, y - cy);
    if (d < best) { best = d; val = hash(xi + i, yi + j, s + 2); }
  }
  return [best, val];
}
const box = (x, y, x0, y0, x1, y1) => x >= x0 && x < x1 && y >= y0 && y < y1;
function rbox(x, y, x0, y0, x1, y1, r) { // distance signee a un rectangle arrondi (<0 dedans)
  const cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, hx = (x1 - x0) / 2 - r, hy = (y1 - y0) / 2 - r;
  const dx = Math.abs(x - cx) - hx, dy = Math.abs(y - cy) - hy;
  return Math.hypot(Math.max(dx, 0), Math.max(dy, 0)) + Math.min(Math.max(dx, dy), 0) - r;
}

// Police 5x7 pour les inscriptions
const FONT = {
  A: ['01110', '10001', '10001', '11111', '10001', '10001', '10001'], B: ['11110', '10001', '10001', '11110', '10001', '10001', '11110'],
  C: ['01111', '10000', '10000', '10000', '10000', '10000', '01111'], E: ['11111', '10000', '10000', '11110', '10000', '10000', '11111'],
  G: ['01111', '10000', '10000', '10011', '10001', '10001', '01111'], I: ['11111', '00100', '00100', '00100', '00100', '00100', '11111'],
  L: ['10000', '10000', '10000', '10000', '10000', '10000', '11111'], M: ['10001', '11011', '10101', '10101', '10001', '10001', '10001'],
  N: ['10001', '11001', '10101', '10011', '10001', '10001', '10001'], O: ['01110', '10001', '10001', '10001', '10001', '10001', '01110'],
  P: ['11110', '10001', '10001', '11110', '10000', '10000', '10000'], R: ['11110', '10001', '10001', '11110', '10100', '10010', '10001'],
  S: ['01111', '10000', '10000', '01110', '00001', '00001', '11110'], T: ['11111', '00100', '00100', '00100', '00100', '00100', '00100'],
  U: ['10001', '10001', '10001', '10001', '10001', '10001', '01110'], V: ['10001', '10001', '10001', '10001', '10001', '01010', '00100'],
  H: ['10001', '10001', '10001', '11111', '10001', '10001', '10001'], D: ['11110', '10001', '10001', '10001', '10001', '10001', '11110'],
  F: ['11111', '10000', '10000', '11110', '10000', '10000', '10000'], K: ['10001', '10010', '10100', '11000', '10100', '10010', '10001'],
  W: ['10001', '10001', '10001', '10101', '10101', '11011', '10001'], X: ['10001', '10001', '01010', '00100', '01010', '10001', '10001'],
  Y: ['10001', '10001', '01010', '00100', '00100', '00100', '00100'], J: ['00111', '00010', '00010', '00010', '00010', '10010', '01100'],
  7: ['11111', '00001', '00010', '00100', '01000', '01000', '01000'], 9: ['01110', '10001', '10001', '01111', '00001', '00001', '01110'],
  Q: ['01110', '10001', '10001', '10001', '10101', '10010', '01101'],
  Z: ['11111', '00001', '00010', '00100', '01000', '10000', '11111'], ' ': ['00000', '00000', '00000', '00000', '00000', '00000', '00000'],
  0: ['01110', '10011', '10101', '10101', '10101', '11001', '01110'], 1: ['00100', '01100', '00100', '00100', '00100', '00100', '01110'],
  2: ['01110', '10001', '00001', '00110', '01000', '10000', '11111'], 3: ['11110', '00001', '00001', '01110', '00001', '00001', '11110'],
  4: ['00010', '00110', '01010', '10010', '11111', '00010', '00010'], 5: ['11111', '10000', '11110', '00001', '00001', '10001', '01110'],
  6: ['01110', '10000', '10000', '11110', '10001', '10001', '01110'], 8: ['01110', '10001', '10001', '01110', '10001', '10001', '01110'],
};
// Texte centre en cx, haut y0, hauteur h (unites de la grille 16). Renvoie true si (x, y) est sur une lettre.
function text(x, y, str, cx, y0, h) {
  const px = h / 7, cw = 6 * px, w = str.length * cw - px; const x0 = cx - w / 2;
  if (y < y0 || y >= y0 + h || x < x0 || x >= x0 + w) return false;
  // lettres vectorielles : traits arrondis reliant les points allumes de la grille 5x7 (pas d'escaliers en 512)
  const ci = Math.floor((x - x0) / cw), g = FONT[str[ci]]; if (!g) return false;
  const lx = (x - x0 - ci * cw) / px - 0.5, ly = (y - y0) / px - 0.5, rad = 0.5;
  const on = (i, j) => j >= 0 && j < 7 && i >= 0 && i < 5 && g[j][i] === '1';
  const gi = Math.round(lx), gj = Math.round(ly);
  for (let j = gj - 1; j <= gj + 1; j++) for (let i = gi - 1; i <= gi + 1; i++) {
    if (!on(i, j)) continue;
    if (Math.hypot(lx - i, ly - j) < rad) return true;
    for (const [di, dj] of [[1, 0], [0, 1], [1, 1], [-1, 1]]) {
      if (!on(i + di, j + dj)) continue;
      if (di && dj && (on(i + di, j) || on(i, j + dj))) continue; // diagonale seulement si pas d'angle droit
      const t = sat(((lx - i) * di + (ly - j) * dj) / (di * di + dj * dj));
      if (Math.hypot(lx - i - di * t, ly - j - dj * t) < rad) return true;
    }
  }
  return false;
}

// ---------------------------------------------------------------- rendu
// fn(x, y, R) avec x, y en unites de la grille 16 (0..16) -> [r, g, b, a?, relief?]
function render(R, fn) {
  const px = Buffer.alloc(R * R * 4), ss = R >= 256 ? 2 : 3, e = 16 / R;
  for (let j = 0; j < R; j++) for (let i = 0; i < R; i++) {
    let r = 0, g = 0, b = 0, a = 0;
    for (let sj = 0; sj < ss; sj++) for (let si = 0; si < ss; si++) {
      const c = fn((i + (si + 0.5) / ss) * e, (j + (sj + 0.5) / ss) * e, R);
      const al = c[3] === undefined ? 255 : c[3]; r += c[0] * al; g += c[1] * al; b += c[2] * al; a += al;
    }
    const x = (i + 0.5) * e, y = (j + 0.5) * e, h0 = fn(x, y, R)[4] || 0;
    const dx = ((fn(x + e, y, R)[4] || 0) - (fn(x - e, y, R)[4] || 0)) / (2 * e);
    const dy = ((fn(x, y + e, R)[4] || 0) - (fn(x, y - e, R)[4] || 0)) / (2 * e);
    const nl = Math.hypot(dx, dy, 1); const shade = clamp((-dx * -0.45 + -dy * -0.6 + 0.66) / nl / 0.66, 0.45, 1.45);
    void h0;
    const o = (j * R + i) * 4, k = a ? 1 / a : 0;
    px[o] = clamp(Math.round(r * k * shade)); px[o + 1] = clamp(Math.round(g * k * shade)); px[o + 2] = clamp(Math.round(b * k * shade));
    px[o + 3] = Math.round(a / (ss * ss));
  }
  return { w: R, h: R, px };
}

// ---------------------------------------------------------------- matieres
function concrete(x, y, R, s = 0, base = [176, 174, 168]) {
  const u = x / 16, v = y / 16;
  const big = fbm(R, u, v, 2, 11 + s, 8), mid = fbm(R, u, v, 8, 21 + s), fine = fbm(R, u, v, 48, 31 + s);
  let c = base.map(k => k + big * 26 + mid * 14 + fine * 12);
  if (R >= 64) { const [d, val] = cells(u, v, Math.min(R / 3, 90), 41 + s); const rad = 0.18 + val * 0.2; if (d < rad) c = c.map(k => k + (val > 0.5 ? 22 : -26) * (1 - d / rad)); }
  if (R >= 128) { const [d] = cells(u, v, 40, 51 + s); if (d < 0.08) c = c.map(k => k * 0.62); }
  const stain = smooth(0.15, 0.35, fbm(R, u, v, 3, 61 + s, 12)); c = c.map(k => k * (1 - stain * 0.12));
  return [...c, 255, fine * 0.12 + mid * 0.1];
}
function brushed(x, y, R, base, s = 0) {
  const u = x / 16, v = y / 16;
  const streak = fbm(R, u * 0.08, v, 16, 70 + s) * 18 + fbm(R, u, v, 4, 71 + s, 8) * 8;
  let c = base.map(k => k + streak);
  if (R >= 128) { const sc = Math.abs(((u * 3 + v * 7 + vnoise(u * 2, v * 2, 72 + s)) * 9) % 1 - 0.5); if (sc < 0.01 && hash(Math.floor(u * 9), Math.floor(v * 9), 73 + s) > 0.7) c = c.map(k => k + 25); }
  return [...c, 255, 0];
}
function coated(x, y, R, base, s = 0) { // peinture poudre (peau d'orange)
  const u = x / 16, v = y / 16, peel = fbm(R, u, v, 64, 80 + s), m = fbm(R, u, v, 4, 81 + s, 16);
  return [...base.map(k => k + m * 10 + peel * 6), 255, peel * 0.25];
}
// Bord biseaute d'un panneau (hauteur qui monte sur `w` unites)
const bevel = (x, y, x0, y0, x1, y1, w) => smooth(0, w, Math.min(x - x0, x1 - x, y - y0, y1 - y));
const screw = (x, y, cx, cy, r) => { const d = Math.hypot(x - cx, y - cy); if (d > r) return null; const slot = Math.abs((x - cx) - (y - cy)) < r * 0.22; return [slot ? 70 : 170, slot ? 70 : 172, slot ? 74 : 176, 255, slot ? -0.1 : Math.sqrt(1 - (d / r) ** 2) * 0.5]; };

// ---------------------------------------------------------------- textures des blocs
const BLOCKS = {
  quai_beton: (x, y, R) => {
    const c = concrete(x, y, R); const j = Math.min(x, 16 - x, y, 16 - y);
    if (j < 0.25) return [...c.slice(0, 3).map(k => k * 0.62), 255, -0.4]; // joint de dalle
    return c;
  },
  quai_bordure_top: (x, y, R) => {
    if (y < 10.8) return BLOCKS.quai_beton(x, y, R);
    if (y < 11.3) return [70, 70, 68, 255, -0.5];                              // joint
    const u = x / 16, v = y / 16; const [d, val] = cells(u, v, Math.min(R / 2.5, 120), 5);
    let granite = [150, 150, 146].map(k => k + fbm(R, u, v, 16, 6) * 20 + (d < 0.35 ? (val - 0.5) * 70 : 0));
    let h = 0;
    if (R >= 64 && y < 13.2) { const g = (x * 2) % 1; if (g < 0.22) { granite = granite.map(k => k * 0.7); h = -0.3; } } // stries antiderapantes
    if (y >= 13.3 && y < 15.3) {                                                // liseré blanc use
      const wear = -Math.abs(fbm(R, u, v, 6, 7) + fbm(R, u, v, 40, 8) * 0.5);
      if (wear < 0.2) granite = mix([238, 238, 232], [225, 224, 218], fbm(R, u, v, 30, 9) + 0.5);
    }
    if (y >= 15.3) { granite = granite.map(k => k * (0.95 - (y - 15.3) * 0.35)); h = -(y - 15.3); }
    return [...granite, 255, h];
  },
  quai_bordure_side: (x, y, R) => {
    const u = x / 16, v = y / 16;
    if (y < 1.6) { const wear = fbm(R, u, v, 6, 7); return [...(wear < 0.25 ? [236, 236, 230] : [150, 150, 146]).map(k => k + fbm(R, u, v, 40, 3) * 10), 255, 0]; }
    if (y < 4) { const [d, val] = cells(u, v, Math.min(R / 2.5, 120), 5); return [...[146, 146, 142].map(k => k + (d < 0.35 ? (val - 0.5) * 60 : 0) + fbm(R, u, v, 16, 6) * 16), 255, 0.3]; }
    if (y < 4.4) return [60, 60, 58, 255, -0.4];
    const c = concrete(x, y, R, 3, [160, 158, 152]);
    const streak = smooth(0.1, 0.5, fbm(R, u * 6, v * 0.4, 4, 90)) * smooth(4, 16, y);
    const dirt = smooth(9, 16, y) * 0.35;
    return [...c.slice(0, 3).map((k, i) => k * (1 - streak * 0.3 - dirt) + (i === 0 ? 6 : 0) * dirt), 255, c[4]];
  },
  bande_eveil: (x, y, R) => {
    const u = x / 16, v = y / 16, p = 16 / 5; const cx = (Math.floor(x / p) + 0.5) * p, cy = (Math.floor(y / p) + 0.5) * p;
    const d = Math.hypot(x - cx, y - cy), r = 1.15;
    let c = [226, 222, 208].map(k => k + fbm(R, u, v, 32, 2) * 14 + fbm(R, u, v, 4, 3, 16) * 10);
    if (d < r) { const hgt = Math.sqrt(1 - (d / r) ** 2); return [...c.map(k => k + 10 - (fbm(R, u, v, 64, 4) < -0.1 ? 20 : 0)), 255, hgt * 1.3]; }
    const crease = smooth(r + 0.5, r, d); c = c.map(k => k * (1 - crease * 0.18));
    return [...c, 255, 0];
  },
  metal_gris: (x, y, R) => brushed(x, y, R, [138, 142, 148]),
  metal_fonce: (x, y, R) => coated(x, y, R, [56, 58, 63]),
  bois_banc: (x, y, R) => {
    const slat = Math.floor(y / 4), ly = y - slat * 4; if (ly > 3.5) return [28, 22, 18, 255, -0.8];
    const u = x / 16, v = y / 16, sv = hash(slat, 0, 9);
    const warp = fbm(R, u, v, 2, 10 + slat, 8) * 3; const ring = (Math.sin((ly + warp) * 9 + u * 1.5 + sv * 6) + 1) / 2;
    const grain = fbm(R, u * 0.15, v, 32, 12 + slat) * 22;
    let c = mix([168, 112, 62], [126, 78, 40], ring * 0.7 + sv * 0.3).map(k => k + grain);
    if (R >= 64) { const knot = Math.hypot((x - 3 - sv * 10) * 0.6, ly - 1.7); if (knot < 0.7) c = c.map(k => k * (0.6 + knot * 0.5)); }
    for (const sx of [1.2, 14.8]) { const s = screw(x, ly, sx, 1.75, 0.42); if (s) return s; }
    const edge = Math.min(ly, 3.5 - ly); return [...c, 255, smooth(0, 0.4, edge) * 0.4];
  },
  poubelle: (x, y, R) => {
    const base = coated(x, y, R, [38, 104, 70]);
    if (y < 1.5 || y > 14.5) return [...base.slice(0, 3).map(k => k * 0.9), 255, 0.3];
    const p = R >= 64 ? 1.6 : 3.2; const cx = (Math.floor(x / p) + 0.5) * p, cy = (Math.floor((y - 1.5) / p) + 0.5) * p + 1.5;
    const d = Math.hypot(x - cx, y - cy), r = p * 0.3;
    if (d < r) { const t = (y - cy) / r; return [18 + t * 8, 22 + t * 8, 20 + t * 8, 255, -0.6]; }
    return base;
  },
  poubelle_top: (x, y, R) => {
    const d = Math.max(Math.abs(x - 8), Math.abs(y - 8));
    if (d > 7) return [...coated(x, y, R, [44, 112, 76]).slice(0, 3), 255, 0.4];
    if (d > 5.5) { const c = brushed(x, y, R, [120, 124, 128]); return [...c.slice(0, 3), 255, smooth(5.5, 6.3, d) * 0.4]; }
    const u = x / 16, v = y / 16, wr = fbm(R, u, v, 6, 30) + fbm(R, u * 3, v, 16, 31) * 0.5;
    return [22 + wr * 30, 22 + wr * 30, 24 + wr * 32, 255, wr * 0.8];      // sac poubelle
  },
  composteur_face: (x, y, R) => {
    let c = coated(x, y, R, [238, 186, 24]); let h = bevel(x, y, 0, 0, 16, 16, 0.8) * 0.6;
    if (text(x, y, 'COMPOSTEZ', 8, 1.0, 1.4)) return [30, 30, 30, 255, h];
    if (rbox(x, y, 2.5, 3, 13.5, 5, 0.6) < 0) {                                // fente
      const inner = rbox(x, y, 3.2, 3.6, 12.8, 4.4, 0.2) < 0; return inner ? [12, 12, 14, 255, -1] : [150, 152, 156, 255, 0.2];
    }
    const ax = Math.abs(x - 8); if (y > 5.6 && y < 6.8 && ax < 1.3 - (6.8 - y) * 0.9) return [30, 30, 30, 255, h];  // fleche
    const dl = Math.hypot(x - 8, y - 8.6);
    if (dl < 1.1) { const t = dl / 1.1; return [mix([200, 255, 210], [40, 190, 80], t)].flat().concat([255, 0.4 * (1 - t)]); }
    if (dl < 1.6) { c = mix(c, [120, 230, 140], (1.6 - dl) * 0.8); h = -0.2; }
    if (box(x, y, 3, 11, 13, 14)) { const sl = (y - 11) % 1; return sl < 0.55 ? [30, 30, 32, 255, -0.6] : [200, 158, 20, 255, 0.2]; }
    return [...c.slice(0, 3), 255, h];
  },
  composteur_side: (x, y, R) => {
    const c = coated(x, y, R, [230, 178, 22]); const h = bevel(x, y, 0, 0, 16, 16, 0.8) * 0.6;
    if (rbox(x, y, 3, 9, 13, 13, 0.4) < 0) { const l = box(x, y, 4, 10, 12, 10.5) || box(x, y, 4, 11, 10, 11.5) || box(x, y, 4, 12, 11, 12.4); return [...(l ? [90, 90, 96] : [244, 244, 238]), 255, 0.15]; }
    return [...c.slice(0, 3), 255, h];
  },
  panneau_quai: (x, y, R) => {
    const u = x / 16, v = y / 16; const d = rbox(x, y, 0, 0, 16, 16, 1.2);
    if (d > 0) return [0, 0, 0, 0];
    const enamel = [28, 54, 124].map(k => k + fbm(R, u, v, 8, 40) * 8);
    if (d > -0.5) return [190, 192, 196, 255, 0.4];                          // tranche alu
    if (d > -1.1) return [244, 244, 240, 255, 0];                            // filet blanc
    if (text(x, y, 'VOIE', 8, 2.0, 2.3)) return [248, 248, 244, 255, 0.05];
    return [...enamel.map(k => k + (1 - v) * 10), 255, 0];
  },
  panneau_sortie: (x, y, R) => {
    const u = x / 16, v = y / 16; const d = rbox(x, y, 0, 0, 16, 16, 1);
    if (d > 0) return [0, 0, 0, 0];
    if (d > -0.5) return [190, 192, 196, 255, 0.4];
    if (d > -1.0) return [244, 244, 240, 255, 0];
    const arrow = (y > 5.3 && y < 6.9 && x > 3 && x < 10.5) || (x >= 9.5 && x < 13 && Math.abs(y - 6.1) < (13 - x) * 0.95);
    if (arrow) return [248, 248, 244, 255, 0.05];
    return [...[18, 128, 66].map(k => k + fbm(R, u, v, 8, 41) * 8 + (1 - v) * 10), 255, 0];
  },
  horloge: (x, y, R) => {
    const dx = x - 8, dy = y - 8, d = Math.hypot(dx, dy);
    if (d > 7.8) return [0, 0, 0, 0];
    if (d > 6.7) { const t = (d - 6.7) / 1.1; return [...brushed(x, y, R, [70, 72, 78]).slice(0, 3), 255, Math.sin(t * Math.PI) * 0.9]; }
    const ang = Math.atan2(dx, -dy); const ang2 = (ang + 2 * Math.PI) % (2 * Math.PI);
    const h12 = ang2 / (2 * Math.PI) * 12, m60 = ang2 / (2 * Math.PI) * 60;
    if (d > 5.2 && d < 6.4 && Math.abs(h12 - Math.round(h12)) * d * 0.52 < 0.28) return [26, 26, 28, 255, 0];
    if (R >= 128 && d > 5.9 && d < 6.4 && Math.abs(m60 - Math.round(m60)) * d * 0.105 < 0.05) return [60, 60, 62, 255, 0];
    const glass = 0.08 * smooth(4, -6, dx + dy);
    return [...[246, 246, 240].map(k => k - (d / 6.7) * 10 + glass * 120), 255, 0];
  },
  ecran_face: (x, y, R) => {
    if (Math.min(x, 16 - x, y, 16 - y) < 0.7) return [...coated(x, y, R, [34, 35, 38]).slice(0, 3), 255, 0.3];
    let c = [13, 15, 20]; const u = x / 16, v = y / 16;
    if (R >= 256) { const gx = (x * 8) % 1, gy = (y * 8) % 1; if (gx < 0.25 || gy < 0.25) c = [7, 8, 11]; }
    c = c.map(k => k + smooth(10, -6, x + y - 6) * 14 + fbm(R, u, v, 4, 50, 8) * 4);
    return [...c, 255, 0];
  },
  ecran_dos: (x, y, R) => {
    const c = coated(x, y, R, [76, 78, 82]); let h = bevel(x, y, 0, 0, 16, 16, 0.6) * 0.4;
    for (const [sx, sy] of [[1.2, 1.2], [14.8, 1.2], [1.2, 14.8], [14.8, 14.8]]) { const s = screw(x, y, sx, sy, 0.45); if (s) return s; }
    if (box(x, y, 4, 5, 12, 11)) { const sl = (y - 5) % 1.2; if (sl < 0.5 && x > 4.4 && x < 11.6) return [20, 20, 22, 255, -0.6]; }
    if (box(x, y, 10.5, 12.5, 14, 14.2)) return [...(box(x, y, 11, 13, 13.5, 13.3) ? [70, 70, 70] : [230, 230, 225]), 255, 0.1];
    return [...c.slice(0, 3), 255, h];
  },
  detecteur_side: (x, y, R) => {
    const c = coated(x, y, R, [116, 118, 124]); const h = bevel(x, y, 0, 0, 16, 16, 0.8) * 0.5;
    const d = Math.hypot(x - 8, y - 7.5);
    if (d < 2.2) { const t = d / 2.2; const hl = Math.hypot(x - 7.3, y - 6.8) < 0.55; return [...(hl ? [255, 210, 210] : mix([255, 70, 60], [140, 10, 10], t)), 255, (1 - t * t) * 0.8]; }
    if (d < 3.1) return [28, 28, 30, 255, 0.5 + (3.1 - d) * 0.2];
    if (box(x, y, 4, 12, 12, 14)) { const stripe = ((x + y) % 1.4) < 0.7; return [...(stripe ? [245, 200, 0] : [25, 25, 25]), 255, 0.1]; }
    return [...c.slice(0, 3), 255, h];
  },
  detecteur_top: (x, y, R) => {
    const e = Math.min(x, 16 - x, y, 16 - y);
    if (e < 1) return [...coated(x, y, R, [60, 60, 64]).slice(0, 3), 255, 0.4];
    for (const [sx, sy] of [[2, 2], [14, 2], [2, 14], [14, 14]]) { const s = screw(x, y, sx, sy, 0.5); if (s) return s; }
    const stripe = ((x + y) / 2.4) % 2 < 1; const u = x / 16, v = y / 16; const wear = fbm(R, u, v, 12, 60) > 0.28;
    return [...(stripe && !wear ? [244, 196, 0] : [28, 28, 28]).map(k => k + fbm(R, u, v, 48, 61) * 10), 255, 0];
  },
  haut_parleur: (x, y, R) => {
    const c = coated(x, y, R, [222, 222, 216]); const h = bevel(x, y, 0, 0, 16, 16, 0.8) * 0.5;
    const g = rbox(x, y, 1.6, 1.6, 14.4, 12.6, 1.4);
    if (g < 0) { const p = R >= 128 ? 0.8 : 1.6; const cx = (Math.floor(x / p) + 0.5) * p, cy = (Math.floor(y / p) + 0.5) * p; if (Math.hypot(x - cx, y - cy) < p * 0.3) return [30, 30, 34, 255, -0.4]; return [...c.slice(0, 3), 255, -0.15]; }
    if (g < 0.35) return [180, 180, 176, 255, 0.3];
    if (box(x, y, 5.5, 13.6, 10.5, 14.6)) return [70, 120, 190, 255, 0.05];
    return [...c.slice(0, 3), 255, h];
  },

  // ------------------------------------------------ nouveaux blocs
  quai_marquage: (x, y, R) => {
    const c = BLOCKS.quai_beton(x, y, R); const u = x / 16, v = y / 16;
    if (y > 11 && y < 13) { const wear = fbm(R, u, v, 8, 70) + fbm(R, u, v, 48, 71) * 0.6; if (Math.abs(wear) < 0.42) return [244 + fbm(R, u, v, 32, 72) * 10, 200, 28, 255, 0.08]; }
    return c;
  },
  barriere: (x, y, R) => {
    const c = coated(x, y, R, [236, 236, 232]); const h = bevel(x, y, 0, 0, 16, 16, 0.6) * 0.4;
    if ((y > 3 && y < 5.5) || (y > 10.5 && y < 13)) { const ch = ((x - y) % 4 + 4) % 4 < 2; return [...(ch ? [205, 30, 34] : [244, 244, 240]), 255, h]; }
    const u = x / 16, v = y / 16; const dirt = smooth(10, 16, y) * (0.1 + fbm(R, u, v, 6, 73) * 0.2);
    return [...c.slice(0, 3).map(k => k * (1 - dirt)), 255, h];
  },
  distributeur_face: (x, y, R) => {
    const body = coated(x, y, R, [32, 62, 118]); const h = bevel(x, y, 0, 0, 16, 16, 0.6) * 0.5;
    // bandeau rouge eclaire avec inscription
    if (y < 2.6) {
      if (y > 2.35) return [150, 20, 28, 255, -0.2];
      if (text(x, y, 'BILLETS', 8, 0.55, 1.5)) return [255, 255, 255, 255, 0.05];
      const glow = 1 - Math.abs(y - 1.3) / 1.3 * 0.25; return [215 * glow, 32 * glow, 42 * glow, 255, 0.2];
    }
    const sw = screw(x, y, 0.8, 3.3, 0.28) || screw(x, y, 15.2, 3.3, 0.28) || screw(x, y, 0.8, 15.2, 0.28) || screw(x, y, 15.2, 15.2, 0.28); if (sw) return sw;
    const sc = rbox(x, y, 2.5, 3.5, 13.5, 9.5, 0.5);
    if (sc < 0) { // ecran tactile vitre
      const refl = smooth(0.3, 0, Math.abs((x - 2.5) - (9.5 - y) * 0.6 - 3)) * 0.18;
      const L = c => [...c.map(k => k + (255 - k) * refl), 255, 0];
      if (y < 4.6) { if (text(x, y, 'ACHAT DE BILLETS', 8, 3.95, 0.5)) return L([255, 255, 255]); return L([24, 92, 170]); }
      const tiles = [[3.4, 5.1, 7.7, 6.9, 'TER'], [8.3, 5.1, 12.6, 6.9, 'TGV'], [3.4, 7.3, 7.7, 9.0, 'METRO'], [8.3, 7.3, 12.6, 9.0, 'AVION']];
      for (const [x0, y0, x1, y1, t] of tiles) {
        const d = rbox(x, y, x0, y0, x1, y1, 0.25);
        if (d < 0) { if (text(x, y, t, (x0 + x1) / 2, (y0 + y1) / 2 - 0.3, 0.6)) return L([255, 255, 255]); return L([60 + (y1 - y) * 14, 140 + (y1 - y) * 10, 225]); }
        if (d < 0.08) return L([150, 200, 250]);
      }
      return L([14, 40 + (y - 3.5) * 5, 84 + (y - 3.5) * 7]);
    }
    if (sc < 0.12) return [90, 92, 98, 255, 0.6];
    if (sc < 0.5) return [22, 22, 26, 255, 0.4];
    // clavier : touches biseautees avec chiffres
    if (box(x, y, 2.9, 10.2, 8.5, 13.5)) {
      const kx = Math.floor((x - 2.9) / 1.86), ky = Math.floor((y - 10.2) / 1.1), lx = (x - 2.9) - kx * 1.86, ly = (y - 10.2) - ky * 1.1;
      if (lx < 0.15 || ly < 0.12 || kx > 2 || ky > 2) return [30, 30, 34, 255, -0.3];
      const digit = String(ky * 3 + kx + 1);
      if (text(x, y, digit, 2.9 + kx * 1.86 + 1.0, 10.2 + ky * 1.1 + 0.32, 0.5)) return [40, 40, 46, 255, 0.3];
      const top = Math.min(lx - 0.15, 1.86 - lx, ly - 0.12, 1.1 - ly);
      return [205 + top * 30, 207 + top * 30, 212 + top * 30, 255, 0.3 + smooth(0, 0.18, top) * 0.3];
    }
    // lecteur de carte avec voyant
    if (box(x, y, 9.4, 10.3, 13.1, 11.7)) {
      if (box(x, y, 9.8, 10.85, 12.7, 11.15)) return [6, 6, 8, 255, -0.7];
      if (Math.hypot(x - 12.75, y - 11.4) < 0.15) return [80, 255, 120, 255, 0.2];
      return [168, 170, 176, 255, 0.35 - (y - 10.3) * 0.05];
    }
    if (rbox(x, y, 9.4, 12, 13.1, 13.4, 0.2) < 0) { if (box(x, y, 10.6, 12.3, 11.9, 13.0)) return [8, 8, 10, 255, -0.6]; if (text(x, y, 'CB', 12.5, 12.4, 0.5)) return [255, 255, 255, 255, 0]; return [50, 190, 90, 255, 0.25]; }
    // trappe de sortie des billets + grille haut-parleur
    const tr = rbox(x, y, 4, 14, 12, 15.6, 0.3);
    if (tr < 0) return [10 + (y - 14) * 6, 10 + (y - 14) * 6, 12 + (y - 14) * 6, 255, -0.8];
    if (tr < 0.15) return [120, 122, 128, 255, 0.5];
    if (box(x, y, 13.6, 10.3, 15.2, 13.4) && Math.hypot((x - 13.6) % 0.4 - 0.2, (y - 10.3) % 0.4 - 0.2) < 0.1) return [12, 14, 20, 255, -0.4];
    return [...body.slice(0, 3), 255, h];
  },
  distributeur_side: (x, y, R) => {
    const c = coated(x, y, R, [32, 62, 118]); const h = bevel(x, y, 0, 0, 16, 16, 0.6) * 0.5;
    if (y < 2.6) return [210, 30, 40, 255, h];
    if (y > 5 && y < 6) return [240, 240, 236, 255, h];
    return [...c.slice(0, 3), 255, h];
  },
  pilier: (x, y, R) => {
    const u = x / 16, v = y / 16; let c = concrete(x, y, R, 9, [214, 212, 206]);
    if (y > 13.5) return [...coated(x, y, R, [70, 72, 76]).slice(0, 3), 255, y < 13.8 ? 0.5 : 0];
    if (R >= 64 && (x % 4) < 0.12) c = [...c.slice(0, 3).map(k => k * 0.88), 255, -0.2];   // banches
    const grime = smooth(9, 13.5, y) * 0.12; return [...c.slice(0, 3).map(k => k * (1 - grime)), 255, c[4]];
  },
  abri_pub: (x, y, R) => {
    if (Math.min(x, 16 - x, y, 16 - y) < 1) return [...brushed(x, y, R, [170, 174, 180]).slice(0, 3), 255, 0.5];
    if (Math.min(x, 16 - x, y, 16 - y) < 1.3) return [50, 52, 56, 255, -0.3];
    const sky = mix([250, 196, 120], [90, 150, 220], smooth(2, 9, 16 - y));
    if (Math.hypot(x - 11, y - 5) < 1.8) return [255, 246, 214, 255, 0];
    const hill = 10 + Math.sin(x * 0.7) * 1.2 + Math.sin(x * 0.23 + 1) * 1.5; if (y > hill) { if (text(x, y, 'LA PAPETERIE', 8, 12.2, 1.3)) return [255, 255, 255, 255, 0]; return [52 + (y - hill) * 3, 110 - (y - hill) * 4, 60, 255, 0]; }
    if (text(x, y, 'MTR', 5, 2.4, 2.6)) return [255, 255, 255, 255, 0];
    return [...sky, 255, 0];
  },
  abri_toit: (x, y, R) => {
    if ((x % 8) < 0.7 || Math.min(y, 16 - y) < 0.7) return [...brushed(x, y, R, [150, 154, 160]).slice(0, 3), 255, 0.4];
    const u = x / 16, v = y / 16; const refl = smooth(0, 16, x + y) * 25;
    return [118 + refl + fbm(R, u, v, 8, 80) * 10, 150 + refl, 160 + refl, 255, 0];
  },
  comptoir_face: (x, y, R) => {
    const u = x / 16, v = y / 16;
    // plinthe inox brossee
    if (y > 14.6) { if (y < 14.75) return [30, 30, 34, 255, -0.3]; return [...brushed(x, y, R, [120, 124, 130]).slice(0, 3), 255, 0.2]; }
    // bandeau bleu avec filet blanc et logo
    if (y > 9 && y < 10.6) {
      if (Math.abs(y - 10.4) < 0.05) return [240, 240, 240, 255, 0];
      if (text(x, y, 'ENREGISTREMENT', 6, 9.35, 0.75)) return [255, 255, 255, 255, 0];
      return [24 + v * 10, 52, 120 + fbm(R, u, v, 8, 401) * 8, 255, 0.1];
    }
    // afficheur : cadre, vitre sombre (le numero est dessine en jeu)
    const d = rbox(x, y, 10, 2, 14.5, 7, 0.4);
    if (d < 0) { const refl = smooth(0.25, 0, Math.abs((x - 10) - (7 - y) * 0.7 - 1.2)) * 0.12; return [20 + refl * 200, 20 + refl * 200, 26 + refl * 200, 255, 0.1]; }
    if (d < 0.25) return [70, 72, 78, 255, 0.5];
    // fente imprimante etiquettes bagages
    if (box(x, y, 2, 6.2, 6.5, 6.6)) return [8, 8, 10, 255, -0.7];
    if (box(x, y, 1.8, 5.6, 6.7, 7.2)) return [160, 162, 168, 255, 0.35];
    if (text(x, y, 'ETIQUETTE', 4.25, 4.6, 0.6)) return [90, 92, 98, 255, 0];
    // panneaux stratifies blancs avec joints verticaux
    const seam = Math.min(x % 5.33, 5.33 - (x % 5.33));
    if (seam < 0.05) return [150, 150, 148, 255, -0.4];
    const c = coated(x, y, R, [236, 236, 232]); const h = bevel(x, y, 0, 0, 16, 16, 0.4) * 0.3 + smooth(0, 0.25, seam) * 0.15;
    return [...c.slice(0, 3).map(k => k - v * 10), 255, h];
  },
  comptoir_top: (x, y, R) => {
    const u = x / 16, v = y / 16; const [d, val] = cells(u, v, Math.min(R / 2.2, 140), 90);
    let c = [70, 72, 76].map(k => k + fbm(R, u, v, 6, 91) * 18 + (d < 0.32 ? (val - 0.4) * 80 : 0));
    c = c.map(k => k + smooth(16, 0, x + y) * 14);
    return [...c, 255, 0];
  },
  siege: (x, y, R) => {
    // coque en plastique moule bleu ardoise, legere perforation visible seulement en haute qualite
    const u = x / 16, v = y / 16;
    const grain = fbm(R, u, v, 32, 98) * 4;
    let c = [58 + grain, 70 + grain, 92 + grain];
    const shade = 0.5 + 0.5 * smooth(0, 16, 16 - y);
    c = c.map(k => k * (0.88 + shade * 0.18));
    if (R >= 256 && Math.min(x, 16 - x, y, 16 - y) > 1.5) {
      const p = 0.8, cx = (Math.floor(x / p) + 0.5) * p, cy = (Math.floor(y / p) + 0.5) * p;
      if (Math.hypot(x - cx, y - cy) < 0.13) return [30, 36, 48, 255, -0.3];
    }
    return [...c, 255, bevel(x, y, 0, 0, 16, 16, 1.2) * 0.6];
  },
  sangle: (x, y, R) => {
    const u = x / 16, v = y / 16; const e = Math.min(y % 8, 8 - (y % 8));
    if (e < 0.5) return [240, 240, 240, 255, 0.1];
    const weave = R >= 128 ? ((Math.floor(x * 4) + Math.floor(y * 4)) % 2) * 8 : 0;
    return [28 + weave, 64 + weave, 156 + weave + fbm(R, u, v, 16, 92) * 10, 255, 0];
  },
  tapis: (x, y, R) => {
    const u = x / 16, v = y / 16;
    const ly = y % 2; const plate = ly > 0.2;
    const grain = fbm(R, u, v, 64, 93) * 10 + fbm(R, u, v, 4, 94, 8) * 6;
    return plate ? [38 + grain, 38 + grain, 41 + grain, 255, smooth(0.2, 0.6, ly) * 0.3] : [12, 12, 14, 255, -0.4];
  },
  panneau_porte: (x, y, R) => {
    const d = rbox(x, y, 0, 0, 16, 16, 0.8);
    if (d > 0) return [0, 0, 0, 0];
    if (d > -0.45) return [40, 40, 44, 255, 0.4];
    if (text(x, y, 'PORTES', 8, 2.2, 2.6)) return [20, 20, 22, 255, 0];
    if ((x > 9.6 && x < 12.4 && Math.abs(y - 12.9) < (12.4 - x) * 0.95) || box(x, y, 4.2, 12.4, 9.8, 13.4)) return [20, 20, 22, 255, 0];
    const u = x / 16, v = y / 16; return [252, 204 + fbm(R, u, v, 8, 95) * 8, 0, 255, 0];
  },
  carrelage_aeroport: (x, y, R) => {
    const tx = x % 8, ty = y % 8; if (Math.min(tx, 8 - tx, ty, 8 - ty) < 0.18) return [168, 166, 160, 255, -0.3];
    const u = x / 16, v = y / 16; let c = [214, 208, 196].map(k => k + fbm(R, u, v, 4, 96, 16) * 10);
    if (R >= 64) { const [d, val] = cells(u, v, Math.min(R / 2.6, 110), 97); const r = 0.16 + val * 0.24; if (d < r) c = val < 0.3 ? [70, 70, 72] : val < 0.55 ? [150, 146, 140] : val < 0.75 ? [176, 96, 64] : [246, 244, 240]; }
    c = c.map(k => k + smooth(8, 0, (x % 8) + (y % 8)) * 10);
    return [...c, 255, 0];
  },
};

// ---------------------------------------------------------------- objets : connecteurs rapides
const SPEED = { 350: [214, 38, 38], 400: [206, 50, 160], 500: [60, 170, 60], 600: [240, 140, 20], 800: [60, 60, 64], 1000: [235, 235, 235] };
function connector(speed, oneWay) {
  const col = SPEED[speed]; const label = String(speed); const dark = speed === 1000;
  return (x, y, R) => {
    // badge de vitesse (pastille)
    const bd = Math.hypot(x - 4.6, y - 4.6);
    if (bd < 4.2) {
      if (bd > 3.5) return [30, 30, 32, 255, 0.5];
      const tc = dark ? [30, 30, 32] : [255, 255, 255];
      if (text(x, y, label, 4.6, 3.45, label.length > 3 ? 2.0 : 2.3)) return [...tc, 255, 0.1];
      return [...col.map(k => k + (4.6 - y) * 4), 255, (1 - bd / 3.5) * 0.3];
    }
    // troncon de voie en diagonale (bas gauche -> haut droite)
    const a = (x - y) / Math.SQRT2, t = (x + y) / Math.SQRT2;       // a : ecart transversal, t : position le long
    if (t < 9 || t > 21.5) return [0, 0, 0, 0];
    if (oneWay && Math.abs(a) < 1.2 && t > 13.5 && t < 17.5) { const tip = t > 15.8 ? (17.5 - t) * 0.7 : 0.45; if (Math.abs(a) < tip) return [255, 255, 255, 255, 0.4]; }
    for (const ra of [-2.1, 2.1]) if (Math.abs(a - ra) < 0.55) { const hl = a - ra < -0.1; return [...(hl ? [225, 228, 232] : [140, 144, 150]), 255, 0.6]; }
    const tie = ((t - 9) % 2.5) < 1.3;
    if (tie && Math.abs(a) < 3.6) return [...col.map(k => k * 0.55 + 70), 255, 0.3];
    return [0, 0, 0, 0];
  };
}

// calque « noeud selectionne » (premier clic fait) : anneau lumineux sur le noeud de depart + halo de voie
function connectorSelected() {
  return (x, y, R) => {
    const d = Math.hypot(x - 13.4, y - 13.4);
    if (d > 1.55 && d < 2.45) return [120, 255, 150, 255, 0.3];
    if (d < 0.95) return [230, 255, 235, 255, 0.5];
    const a = (x - y) / Math.SQRT2, t = (x + y) / Math.SQRT2;
    if (t > 9 && t < 21.5 && Math.abs(Math.abs(a) - 3.15) < 0.32) return [90, 235, 130, 220, 0];
    return [0, 0, 0, 0];
  };
}

// Detail commun aux blocs (dessines en 512) : salissure vers le bas, usure, micro-rayures et grain.
function weathered(fn, seed) {
  return (x, y, R) => {
    const c = fn(x, y, R); const a = c[3] === undefined ? 255 : c[3]; if (!a) return c;
    const u = x / 16, v = y / 16;
    const grime = 0.6 * smooth(0.05, 0.45, fbm(R, u, v, 3, 300 + seed, 32) + v * 0.35 - 0.2) * 0.16;
    const grain = fbm(R, u, v, 96, 310 + seed) * 4;
    const sc = (Math.abs(((u * 5 + v * 11 + vnoise(u * 3, v * 3, 320 + seed)) * 23) % 1 - 0.5) < 0.006 && hash(Math.floor(u * 17), Math.floor(v * 17), 330 + seed) > 0.8) ? 14 : 0;
    const dust = cells(u, v, 140, 340 + seed)[0] < 0.07 ? -18 : 0;
    const out = c.slice(0, 3).map(k => k * (1 - grime) + grain + sc + dust);
    return [...out, a, c[4] || 0];
  };
}
// Reduction par moyenne de zone (alpha premultiplie) : chaque niveau vient du dessin le plus grand.
function downscale(img, R) {
  if (img.w === R) return img; const f = img.w / R, px = Buffer.alloc(R * R * 4);
  for (let j = 0; j < R; j++) for (let i = 0; i < R; i++) {
    let r = 0, g = 0, b = 0, a = 0;
    for (let y = j * f; y < (j + 1) * f; y++) for (let x = i * f; x < (i + 1) * f; x++) {
      const o = (y * img.w + x) * 4, al = img.px[o + 3]; r += img.px[o] * al; g += img.px[o + 1] * al; b += img.px[o + 2] * al; a += al;
    }
    const o = (j * R + i) * 4, k = a ? 1 / a : 0;
    px[o] = Math.round(r * k); px[o + 1] = Math.round(g * k); px[o + 2] = Math.round(b * k); px[o + 3] = Math.round(a / (f * f));
  }
  return { w: R, h: R, px };
}

// ---------------------------------------------------------------- ecriture
const jobs = Object.entries(BLOCKS).map(([n, fn], i) => ['block', n, weathered(fn, i)]);
for (const s of Object.keys(SPEED)) for (const ow of [false, true]) jobs.push(['item', `rail_connector_${s}${ow ? '_one_way' : ''}`, connector(+s, ow)]);
jobs.push(['item', 'rail_connector_selected', connectorSelected()]);
const only = process.argv[2];
for (const [kind, name, fn] of jobs) {
  if (only && name !== only) continue;
  const top = kind === 'item' ? 128 : 512;                       // icones d'items plafonnees a 128 px
  const big = render(top, fn);
  for (const [lvl, R] of Object.entries(LEVELS)) {
    const base = lvl ? path.join(RES, 'lapapeterie_quality', lvl, 'assets/lapapeterie_mtr/textures') : path.join(RES, 'assets/lapapeterie_mtr/textures');
    fs.mkdirSync(path.join(base, kind), { recursive: true });
    writePng(path.join(base, kind, name + '.png'), downscale(big, Math.min(R, top)));
  }
}
console.log('textures ok');
module.exports = { BLOCKS };
