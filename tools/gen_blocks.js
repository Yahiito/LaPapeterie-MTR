// Genere textures, modeles, blockstates, loot tables des blocs de gare : node tools/gen_blocks.js
const fs = require('fs');
const path = require('path');
const { writePng, noise } = require('./png');

const RES = path.join(__dirname, '../src/main/resources');
const A = path.join(RES, 'assets/lapapeterie_mtr');
const D = path.join(RES, 'data/lapapeterie_mtr');
for (const d of ['textures/block', 'models/block', 'models/item', 'blockstates']) fs.mkdirSync(path.join(A, d), { recursive: true });
fs.mkdirSync(path.join(D, 'loot_tables/blocks'), { recursive: true });
const write = (file, obj) => fs.writeFileSync(file, JSON.stringify(obj, null, 2) + '\n');

// ---------------------------------------------------------------- textures 16x16
// Textures 64x64 : le motif est dessine sur une grille 16x16, le bruit (grain) est calcule a chaque pixel.
const TS = 64;
function tex(name, fn) {
  const img = { w: TS, h: TS, px: Buffer.alloc(TS * TS * 4) };
  for (let y = 0; y < TS; y++) for (let x = 0; x < TS; x++) {
    const n = noise(x + name.length * 31, y + name.charCodeAt(0)) * 0.7 + noise((x >> 2) + 7, (y >> 2) + 3) * 0.3;
    const [r, g, b, a = 255] = fn(x >> 2, y >> 2, n);
    const i = (y * TS + x) * 4;
    img.px[i] = clamp(r); img.px[i + 1] = clamp(g); img.px[i + 2] = clamp(b); img.px[i + 3] = a;
  }
  writePng(path.join(A, 'textures/block', name + '.png'), img);
}
const clamp = v => Math.max(0, Math.min(255, Math.round(v)));
const concrete = n => { const v = 168 + n * 24; return [v, v * 0.98, v * 0.94]; };

tex('quai_beton', (x, y, n) => concrete(n));
// Dessus de bordure : beton + liseré blanc cote voie (bas de la texture = nord du modele, cote voie)
tex('quai_bordure_top', (x, y, n) => y >= 13 ? [235, 235, 230] : y === 12 ? [120, 120, 115] : concrete(n));
tex('quai_bordure_side', (x, y, n) => y <= 1 ? [235, 235, 230] : concrete(n * 0.8));
// Bande d'eveil de vigilance : plots en relief sur fond blanc casse
tex('bande_eveil', (x, y, n) => {
  const dot = ((x % 4) - 1.5) ** 2 + ((y % 4) - 1.5) ** 2 < 1.6;
  return dot ? [250, 250, 245] : [214 + n * 10, 214 + n * 10, 205];
});
tex('metal_gris', (x, y, n) => { const v = 120 + n * 20 + (y % 4 === 0 ? -10 : 0); return [v, v * 1.02, v * 1.06]; });
tex('metal_fonce', (x, y, n) => { const v = 55 + n * 15; return [v, v, v * 1.08]; });
tex('bois_banc', (x, y, n) => { const g = (Math.sin(x * 0.8 + n * 2) + 1) / 2; return y % 5 === 4 ? [70, 45, 25] : [150 + g * 30, 100 + g * 20, 55 + g * 10]; });
tex('poubelle', (x, y, n) => { const hole = x % 3 === 1 && y % 3 === 1; return hole ? [30, 30, 32] : [40 + n * 10, 110 + n * 15, 75 + n * 10]; });
tex('poubelle_top', (x, y, n) => (x === 0 || y === 0 || x === 15 || y === 15) ? [40, 110, 75] : (x > 4 && x < 11 && y > 4 && y < 11) ? [20, 20, 22] : [55, 120, 85]);
// Composteur : boitier jaune, fente et voyant
tex('composteur_face', (x, y, n) => {
  if (y >= 3 && y <= 4 && x >= 4 && x <= 11) return [25, 25, 25];          // fente
  if (y >= 7 && y <= 9 && x >= 6 && x <= 9) return [60, 200, 90];           // voyant
  if (y >= 12 && y <= 13 && x >= 3 && x <= 12) return [40, 40, 40];        // grille
  return [235 + n * 10, 190 + n * 10, 30];
});
tex('composteur_side', (x, y, n) => [225 + n * 10, 180 + n * 10, 30]);
// Panneaux : fond bleu nuit, picto blanc
tex('panneau_quai', (x, y, n) => {
  const border = x === 0 || y === 0 || x === 15 || y === 15;
  const glyph = (y >= 4 && y <= 11) && ((x >= 3 && x <= 4) || (x >= 11 && x <= 12) || ((y === 4 || y === 11) && x > 4 && x < 11) || (x >= 9 && y >= 10 && x - 9 === y - 10));
  return border ? [230, 230, 230] : glyph ? [250, 250, 250] : [28, 52, 120];
});
tex('panneau_sortie', (x, y, n) => {
  const border = x === 0 || y === 0 || x === 15 || y === 15;
  // fleche vers la droite + bonhomme stylise
  const arrow = (y === 8 && x >= 3 && x <= 12) || (x === 12 - Math.abs(y - 8) && Math.abs(y - 8) <= 3 && x >= 9);
  return border ? [230, 230, 230] : arrow ? [250, 250, 250] : [20, 120, 60];
});
tex('horloge', (x, y, n) => {
  const d = Math.hypot(x - 7.5, y - 7.5);
  if (d > 7.6) return [0, 0, 0, 0];
  if (d > 6.6) return [40, 40, 45];
  if ((x === 7 || x === 8) && y >= 3 && y <= 8) return [20, 20, 20];      // grande aiguille
  if (y === 8 && x >= 8 && x <= 11) return [20, 20, 20];                   // petite aiguille
  return [245, 245, 240];
});

tex("ecran_face", (x, y, n) => [18 + n * 6, 20 + n * 6, 26 + n * 6]);
tex("ecran_dos", (x, y, n) => { const v = 70 + n * 12 + (x % 8 === 0 ? -15 : 0); return [v, v, v * 1.05]; });
// Detecteur : boitier gris, capteur rouge
tex("detecteur_side", (x, y, n) => (x >= 5 && x <= 10 && y >= 5 && y <= 10) ? ((x - 7.5) ** 2 + (y - 7.5) ** 2 < 5 ? [220, 40, 40] : [30, 30, 32]) : [110 + n * 15, 112 + n * 15, 118 + n * 15]);
tex("detecteur_top", (x, y, n) => (x === 0 || y === 0 || x === 15 || y === 15) ? [60, 60, 64] : (y % 4 === 2 ? [250, 200, 0] : [120 + n * 15, 122 + n * 15, 128 + n * 15]));

tex("haut_parleur", (x, y, n) => (x % 2 === 0 && y % 2 === 0 && x > 1 && x < 14 && y > 1 && y < 14) ? [35, 35, 38] : [215 + n * 10, 215 + n * 10, 210 + n * 10]);

// ---------------------------------------------------------------- modeles (elements Minecraft)
const T = n => `lapapeterie_mtr:block/${n}`;
function el(from, to, faces, extra = {}) {
  const f = {};
  for (const [dir, t] of Object.entries(faces)) f[dir] = { texture: '#' + t, ...(dir === 'up' || dir === 'down' ? {} : {}) };
  return { from, to, faces: f, ...extra };
}
const all = t => ({ north: t, south: t, east: t, west: t, up: t, down: t });

const MODELS = {
  haut_parleur: { parent: "minecraft:block/block", textures: { particle: T("haut_parleur"), h: T("haut_parleur"), m: T("metal_gris") },
    elements: [el([7.5, 13, 7.5], [8.5, 16, 8.5], all("m")), el([4, 6, 5], [12, 13, 11], { north: "h", south: "m", east: "m", west: "m", up: "m", down: "m" })] },
  ecran_departs: { parent: "minecraft:block/block", textures: { particle: T("ecran_dos"), f: T("ecran_face"), d: T("ecran_dos") },
    elements: [el([0, 0, 14], [16, 16, 16], { north: "f", south: "d", east: "d", west: "d", up: "d", down: "d" })] },
  ecran_arrivees: { parent: "lapapeterie_mtr:block/ecran_departs" },
  detecteur_train: { parent: "minecraft:block/cube_bottom_top", textures: { side: T("detecteur_side"), top: T("detecteur_top"), bottom: T("detecteur_top") } },
  quai_beton: { parent: 'minecraft:block/cube_all', textures: { all: T('quai_beton') } },
  quai_bordure: { parent: 'minecraft:block/cube', textures: {
    particle: T('quai_beton'), up: T('quai_bordure_top'), down: T('quai_beton'),
    north: T('quai_bordure_side'), south: T('quai_beton'), east: T('quai_beton'), west: T('quai_beton') } },
  bande_eveil: { parent: 'minecraft:block/block', textures: { particle: T('bande_eveil'), t: T('bande_eveil') },
    elements: [el([0, 0, 0], [16, 1, 16], all('t'))] },
  banc_quai: { parent: 'minecraft:block/block', textures: { particle: T('bois_banc'), w: T('bois_banc'), m: T('metal_fonce') },
    elements: [
      el([1, 0, 4], [3, 7, 12], all('m')), el([13, 0, 4], [15, 7, 12], all('m')),     // pieds
      el([0, 7, 3], [16, 8.5, 13], all('w')),                                          // assise
      el([1, 8.5, 11.5], [3, 15, 13], all('m')), el([13, 8.5, 11.5], [15, 15, 13], all('m')), // montants dossier
      el([0, 10, 12], [16, 15, 13.5], all('w')),                                       // dossier
    ] },
  poubelle_quai: { parent: 'minecraft:block/block', textures: { particle: T('poubelle'), s: T('poubelle'), t: T('poubelle_top'), m: T('metal_fonce') },
    elements: [
      el([4, 0, 4], [12, 1, 12], all('m')),
      el([4.5, 1, 4.5], [11.5, 13, 11.5], { north: 's', south: 's', east: 's', west: 's', up: 't', down: 's' }),
    ] },
  composteur: { parent: 'minecraft:block/block', textures: { particle: T('composteur_side'), f: T('composteur_face'), s: T('composteur_side'), m: T('metal_gris') },
    elements: [
      el([6.5, 0, 7], [9.5, 10, 10], all('m')),                                        // pied
      el([4.5, 10, 5], [11.5, 18, 11], { north: 'f', south: 's', east: 's', west: 's', up: 's', down: 's' }), // boitier
    ] },
  panneau_quai: { parent: 'minecraft:block/block', textures: { particle: T('panneau_quai'), p: T('panneau_quai'), m: T('metal_gris') },
    elements: [
      el([7.5, 0, 7.5], [8.5, 10, 8.5], all('m')),
      el([2, 10, 7], [14, 22, 9], { north: 'p', south: 'p', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  panneau_sortie: { parent: 'minecraft:block/block', textures: { particle: T('panneau_sortie'), p: T('panneau_sortie'), m: T('metal_gris') },
    elements: [
      el([7.5, 12, 7.5], [8.5, 16, 8.5], all('m')),                                    // suspente au plafond
      el([1, 4, 7], [15, 12, 9], { north: 'p', south: 'p', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  horloge_quai: { parent: 'minecraft:block/block', textures: { particle: T('horloge'), c: T('horloge'), m: T('metal_fonce') },
    elements: [
      el([7.5, 12, 7.5], [8.5, 16, 8.5], all('m')),
      el([3, 1, 7], [13, 11, 9], { north: 'c', south: 'c', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
};
// Ajoute les UV par defaut des faces (Minecraft les deduit des coordonnees si absentes).
for (const [name, model] of Object.entries(MODELS)) write(path.join(A, 'models/block', name + '.json'), model);

// ---------------------------------------------------------------- blockstates (orientes ou non)
const ORIENTED = ["haut_parleur", "ecran_departs", "ecran_arrivees", 'quai_bordure', 'banc_quai', 'composteur', 'panneau_quai', 'panneau_sortie', 'horloge_quai'];
const Y = { north: 0, east: 90, south: 180, west: 270 };
for (const name of Object.keys(MODELS)) {
  const model = `lapapeterie_mtr:block/${name}`;
  const variants = ORIENTED.includes(name)
    ? Object.fromEntries(Object.entries(Y).map(([f, y]) => [`facing=${f}`, y ? { model, y } : { model }]))
    : { '': { model } };
  write(path.join(A, 'blockstates', name + '.json'), { variants });
  write(path.join(A, 'models/item', name + '.json'), { parent: model });
  write(path.join(D, 'loot_tables/blocks', name + '.json'), {
    type: 'minecraft:block',
    pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `lapapeterie_mtr:${name}` }], conditions: [{ condition: 'minecraft:survives_explosion' }] }],
  });
}
// Tags : minables a la pioche
const tagDir = path.join(RES, 'data/minecraft/tags/blocks/mineable');
fs.mkdirSync(tagDir, { recursive: true });
write(path.join(tagDir, 'pickaxe.json'), { replace: false, values: Object.keys(MODELS).map(n => `lapapeterie_mtr:${n}`) });
console.log('blocs ok :', Object.keys(MODELS).join(', '));
