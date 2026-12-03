// Genere les styles de voie (OBJ + MTL + texture) pour MTR : node tools/gen_rails.js
// Repere des modeles MTR : z = sens de la voie (segment de -0.3 a 0.3, repete tous les 0.6 bloc),
// x = travers (rails a +-0.75), y = hauteur (0 = sol sous le noeud).
const fs = require('fs');
const path = require('path');
const { writePng, noise } = require('./png');

const OUT_MODELS = path.join(__dirname, '../src/main/resources/assets/lapapeterie_mtr/models/rail');
fs.mkdirSync(OUT_MODELS, { recursive: true });

// ---------------------------------------------------------------- atlas 256x256, cases de 64x64
const SW = 64;
const SWATCHES = {
  steel: [0, 0], steel_top: [1, 0], concrete: [2, 0], wood: [3, 0],
  ballast: [0, 1], asphalt: [1, 1], groove: [2, 1], concrete_dark: [3, 1],
  grass: [0, 2], fastener: [1, 2], paving: [2, 2], slab: [3, 2],
};
function swatchPixel(name, x, y) {
  const n = noise(x * 7 + name.length * 13, y * 11 + name.charCodeAt(0));
  x = x / 2; y = y / 2; // motifs a l'echelle d'une case de 32 px
  switch (name) {
    case 'steel': { const v = 95 + n * 25; return [v, v * 0.95, v * 0.9]; }
    case 'steel_top': { const v = 175 + n * 40; return [v, v, v * 1.02]; }
    case 'concrete': { const v = 160 + n * 30; return [v, v * 0.98, v * 0.94]; }
    case 'concrete_dark': { const v = 115 + n * 25; return [v, v * 0.98, v * 0.95]; }
    case 'wood': { const g = (Math.sin(y * 0.9 + n * 3) + 1) / 2; return [85 + g * 30 + n * 10, 55 + g * 20, 35 + g * 10]; }
    case 'ballast': { const k = noise(Math.floor(x) * 3, Math.floor(y) * 3); const v = 90 + k * 80; return [v, v * 0.96, v * 0.9]; }
    case 'asphalt': { const v = 55 + n * 25; return [v, v, v * 1.05]; }
    case 'groove': return [25, 25, 28];
    case 'grass': return [70 + n * 30, 120 + n * 40, 50 + n * 20];
    case 'fastener': { const v = 50 + n * 20; return [v, v, v]; }
    case 'paving': { const joint = x % 16 < 0.5 || y % 8 < 0.5; const v = joint ? 120 : 175 + n * 25; return [v, v * 0.97, v * 0.92]; }
    case 'slab': { const v = 140 + n * 20; return [v, v, v * 0.97]; }
  }
  return [255, 0, 255];
}
const ATLAS = 256;
const atlas = { w: ATLAS, h: ATLAS, px: Buffer.alloc(ATLAS * ATLAS * 4) };
for (const [name, [cx, cy]] of Object.entries(SWATCHES)) {
  for (let y = 0; y < SW; y++) for (let x = 0; x < SW; x++) {
    const [r, g, b] = swatchPixel(name, x, y);
    const i = ((cy * SW + y) * ATLAS + cx * SW + x) * 4;
    atlas.px[i] = Math.max(0, Math.min(255, r)); atlas.px[i + 1] = Math.max(0, Math.min(255, g));
    atlas.px[i + 2] = Math.max(0, Math.min(255, b)); atlas.px[i + 3] = 255;
  }
}
writePng(path.join(OUT_MODELS, 'lp_rails.png'), atlas);
fs.writeFileSync(path.join(OUT_MODELS, 'lp_rails.mtl'), 'newmtl lp_rails\nKd 1 1 1\nmap_Kd lp_rails.png\n');

// ---------------------------------------------------------------- geometrie
class Mesh {
  constructor() { this.v = []; this.vt = []; this.vn = []; this.f = []; }
  // quad a b c d (ordre quelconque), oriente vers "out" ; uv = case de l'atlas
  quad(pts, out, swatch) {
    const [a, b, c] = pts;
    const u = [b[0] - a[0], b[1] - a[1], b[2] - a[2]];
    const w = [c[0] - a[0], c[1] - a[1], c[2] - a[2]];
    let n = [u[1] * w[2] - u[2] * w[1], u[2] * w[0] - u[0] * w[2], u[0] * w[1] - u[1] * w[0]];
    if (n[0] * out[0] + n[1] * out[1] + n[2] * out[2] < 0) { pts = [...pts].reverse(); n = n.map(x => -x); }
    const l = Math.hypot(...n) || 1; n = n.map(x => x / l);
    const [cx, cy] = SWATCHES[swatch];
    const m = 1 / ATLAS; // marge d'un pixel
    const u0 = (cx * SW) / ATLAS + m, u1 = ((cx + 1) * SW) / ATLAS - m;
    // MTR lit les coordonnees v de haut en bas (pas d'inversion OpenGL).
    const v0 = (cy * SW) / ATLAS + m, v1 = ((cy + 1) * SW) / ATLAS - m;
    const uvs = [[u0, v0], [u1, v0], [u1, v1], [u0, v1]];
    const base = this.v.length, tb = this.vt.length;
    pts.forEach(p => this.v.push(p));
    uvs.forEach(t => this.vt.push(t));
    this.vn.push(n);
    const ni = this.vn.length;
    this.f.push([0, 1, 2, 3].map(i => `${base + i + 1}/${tb + i + 1}/${ni}`).join(' '));
  }
  box(x0, x1, y0, y1, z0, z1, swatch, topSwatch = swatch, faces = 'all') {
    const all = faces === 'all';
    this.quad([[x0, y1, z0], [x1, y1, z0], [x1, y1, z1], [x0, y1, z1]], [0, 1, 0], topSwatch);
    if (all || faces.includes('-y')) this.quad([[x0, y0, z0], [x1, y0, z0], [x1, y0, z1], [x0, y0, z1]], [0, -1, 0], swatch);
    this.quad([[x0, y0, z0], [x0, y1, z0], [x0, y1, z1], [x0, y0, z1]], [-1, 0, 0], swatch);
    this.quad([[x1, y0, z0], [x1, y1, z0], [x1, y1, z1], [x1, y0, z1]], [1, 0, 0], swatch);
    if (all || faces.includes('z')) {
      this.quad([[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0]], [0, 0, -1], swatch);
      this.quad([[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]], [0, 0, 1], swatch);
    }
  }
  toObj(name) {
    return `# La Papeterie - MTR : style de voie ${name}\nmtllib lp_rails.mtl\no ${name}\n`
      + this.v.map(p => `v ${p.map(x => x.toFixed(5)).join(' ')}`).join('\n') + '\n'
      + this.vt.map(t => `vt ${t.map(x => x.toFixed(5)).join(' ')}`).join('\n') + '\n'
      + this.vn.map(n => `vn ${n.map(x => x.toFixed(5)).join(' ')}`).join('\n') + '\n'
      + 'usemtl lp_rails\n' + this.f.map(f => `f ${f}`).join('\n') + '\n';
  }
}

const Z = 0.3; // demi-longueur du segment
// Rail continu (pas de faces aux bouts du segment, pour eviter les coutures) : patin + ame + champignon.
function rails(mesh, base) {
  for (const s of [-1, 1]) {
    const x = s * 0.75;
    mesh.box(x - 0.06, x + 0.06, base, base + 0.025, -Z, Z, 'steel', 'steel', []);
    mesh.box(x - 0.015, x + 0.015, base + 0.025, base + 0.12, -Z, Z, 'steel', 'steel', []);
    mesh.box(x - 0.035, x + 0.035, base + 0.12, base + 0.16, -Z, Z, 'steel', 'steel_top', []);
  }
}
function fasteners(mesh, base) {
  for (const s of [-1, 1]) for (const d of [-1, 1]) {
    const x = s * 0.75 + d * 0.085;
    mesh.box(x - 0.025, x + 0.025, base, base + 0.04, -0.06, 0.06, 'fastener');
  }
}
function sleeper(mesh, base, swatch, half = 1.25, depth = 0.11) {
  mesh.box(-half, half, base - 0.1, base, -depth, depth, swatch);
}
function ballastBed(mesh, top, half, swatch = 'ballast') {
  // Talus trapezoidal continu : dessus plat, flancs en pente jusqu'au sol.
  const bottom = 0, foot = half + (top - bottom) * 2;
  mesh.quad([[-half, top, -Z], [half, top, -Z], [half, top, Z], [-half, top, Z]], [0, 1, 0], swatch);
  mesh.quad([[half, top, -Z], [foot, bottom, -Z], [foot, bottom, Z], [half, top, Z]], [1, 1, 0], swatch);
  mesh.quad([[-half, top, -Z], [-foot, bottom, -Z], [-foot, bottom, Z], [-half, top, Z]], [-1, 1, 0], swatch);
}

const STYLES = {
  // Traverses beton bi-bloc sur le sol
  lp_beton: m => { sleeper(m, 0.1, 'concrete'); fasteners(m, 0.1); rails(m, 0.1); },
  // Traverses bois
  lp_bois: m => { sleeper(m, 0.1, 'wood', 1.3, 0.12); fasteners(m, 0.1); rails(m, 0.1); },
  // Voie sur ballast, traverses beton (grandes lignes)
  lp_ballast: m => { ballastBed(m, 0.12, 1.55); sleeper(m, 0.2, 'concrete'); fasteners(m, 0.2); rails(m, 0.2); },
  // Voie sur ballast, traverses bois (lignes classiques)
  lp_ballast_bois: m => { ballastBed(m, 0.12, 1.55); sleeper(m, 0.2, 'wood', 1.3, 0.12); fasteners(m, 0.2); rails(m, 0.2); },
  // Tram encastre dans la chaussee : enrobe au ras du champignon, gorges sombres
  lp_tram_route: m => {
    const top = 0.26;
    m.box(-1.5, -0.8, 0, top, -Z, Z, 'asphalt', 'asphalt', []);
    m.box(-0.7, 0.7, 0, top, -Z, Z, 'asphalt', 'asphalt', []);
    m.box(0.8, 1.5, 0, top, -Z, Z, 'asphalt', 'asphalt', []);
    for (const s of [-1, 1]) {
      const x = s * 0.75;
      m.box(x - 0.05, x + 0.05, 0, top - 0.04, -Z, Z, 'groove', 'groove', []);
      m.box(x - 0.035 + s * 0.02, x + 0.035 + s * 0.02, top - 0.04, top, -Z, Z, 'steel', 'steel_top', []);
    }
  },
  // Tram engazonne
  lp_tram_gazon: m => {
    const top = 0.22;
    m.box(-1.5, 1.5, 0, top, -Z, Z, 'grass', 'grass', []);
    for (const s of [-1, 1]) {
      const x = s * 0.75;
      m.box(x - 0.07, x + 0.07, top, top + 0.02, -Z, Z, 'concrete_dark', 'concrete_dark', []);
      m.box(x - 0.035, x + 0.035, top + 0.02, top + 0.06, -Z, Z, 'steel', 'steel_top', []);
    }
  },
  // Dalle beton (metro, tunnel)
  lp_dalle: m => {
    m.box(-1.4, 1.4, 0, 0.1, -Z, Z, 'slab', 'slab', []);
    for (const s of [-1, 1]) m.box(s * 0.75 - 0.15, s * 0.75 + 0.15, 0.1, 0.18, -0.2, 0.2, 'concrete_dark');
    fasteners(m, 0.18);
    rails(m, 0.18);
  },
};

for (const [name, build] of Object.entries(STYLES)) {
  const mesh = new Mesh();
  build(mesh);
  fs.writeFileSync(path.join(OUT_MODELS, `${name}.obj`), mesh.toObj(name));
}
module.exports = { STYLES: Object.keys(STYLES) };
console.log('rails ok :', Object.keys(STYLES).join(', '));
