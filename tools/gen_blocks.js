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

// Les textures sont dessinees par tools/gen_quality.js (tous niveaux de qualite).

// ---------------------------------------------------------------- modeles (elements Minecraft)
const T = n => `lapapeterie_mtr:block/${n}`;
function el(from, to, faces, extra = {}) {
  const f = {};
  // 't!' : la face recoit toute la texture (uv 0..16) au lieu de la portion deduite des coordonnees.
  // Sinon les UV sont calculees comme Minecraft le ferait, puis ramenees dans 0..16 (elements qui depassent du bloc :
  // sans cela la face lit la texture voisine dans l'atlas).
  const [x1, y1, z1] = from, [x2, y2, z2] = to;
  const auto = { north: [16 - x2, 16 - y2, 16 - x1, 16 - y1], south: [x1, 16 - y2, x2, 16 - y1], east: [16 - z2, 16 - y2, 16 - z1, 16 - y1],
    west: [z1, 16 - y2, z2, 16 - y1], up: [x1, z1, x2, z2], down: [x1, 16 - z2, x2, 16 - z1] };
  const fit = ([a, b, c, d]) => {
    const fix1 = (lo, hi) => { if (hi - lo > 16) return [0, 16]; if (lo < 0) return [0, hi - lo]; if (hi > 16) return [16 - (hi - lo), 16]; return [lo, hi]; };
    const [u1, u2] = fix1(a, c), [v1, v2] = fix1(b, d); return [u1, v1, u2, v2];
  };
  for (const [dir, t] of Object.entries(faces)) f[dir] = t.endsWith('!') ? { texture: '#' + t.slice(0, -1), uv: [0, 0, 16, 16] } : { texture: '#' + t, uv: fit(auto[dir]) };
  return { from, to, faces: f, ...extra };
}
const all = t => ({ north: t, south: t, east: t, west: t, up: t, down: t });

const MODELS = {
  haut_parleur: { parent: "minecraft:block/block", textures: { particle: T("haut_parleur"), h: T("haut_parleur"), m: T("metal_gris") },
    elements: [el([7.5, 13, 7.5], [8.5, 16, 8.5], all("m")), el([4, 6, 5], [12, 13, 11], { north: "h!", south: "m", east: "m", west: "m", up: "m", down: "m" })] },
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
      el([4.5, 10, 5], [11.5, 18, 11], { north: 'f!', south: 's!', east: 's!', west: 's!', up: 's', down: 's' }), // boitier
    ] },
  panneau_quai: { parent: 'minecraft:block/block', render_type: 'minecraft:cutout', textures: { particle: T('panneau_quai'), p: T('panneau_quai'), m: T('metal_gris') },
    elements: [
      el([7.5, 0, 7.5], [8.5, 10, 8.5], all('m')),
      el([2, 10, 7], [14, 22, 9], { north: 'p!', south: 'p!', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  panneau_sortie: { parent: 'minecraft:block/block', render_type: 'minecraft:cutout', textures: { particle: T('panneau_sortie'), p: T('panneau_sortie'), m: T('metal_gris') },
    elements: [
      el([7.5, 14, 7.5], [8.5, 16, 8.5], all('m')),                                    // suspente au plafond
      el([1, 2, 7], [15, 14, 9], { north: 'p!', south: 'p!', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  horloge_quai: { parent: 'minecraft:block/block', render_type: 'minecraft:cutout', textures: { particle: T('horloge'), c: T('horloge'), m: T('metal_fonce') },
    elements: [
      el([7.5, 10.9, 7.5], [8.5, 16, 8.5], all('m')),
      // boitier rond : tranches horizontales qui suivent le cadran (centre 8,6 ; rayon 5)
      ...Array.from({ length: 10 }, (_, i) => {
        const y1 = 1 + i, y2 = y1 + 1, yc = (y1 + y2) / 2, h = Math.sqrt(25 - (yc - 6) ** 2);
        const x1 = 8 - h, x2 = 8 + h, k = 1.6;
        const uv = [(x1 - 3) * k, (11 - y2) * k, (x2 - 3) * k, (11 - y1) * k];
        return { from: [x1, y1, 7], to: [x2, y2, 9], faces: {
          north: { texture: '#c', uv }, south: { texture: '#c', uv },
          east: { texture: '#m', uv: [7, 0, 9, 1] }, west: { texture: '#m', uv: [7, 0, 9, 1] },
          up: { texture: '#m', uv: [0, 7, 16, 9] }, down: { texture: '#m', uv: [0, 7, 16, 9] } } };
      }),
    ] },

  // ------------------------------------------------ nouveaux blocs (gare et aeroport)
  quai_marquage: { parent: 'minecraft:block/cube', textures: {
    particle: T('quai_beton'), up: T('quai_marquage'), down: T('quai_beton'),
    north: T('quai_beton'), south: T('quai_beton'), east: T('quai_beton'), west: T('quai_beton') } },
  garde_corps: { parent: 'minecraft:block/block', textures: { particle: T('metal_gris'), m: T('metal_gris'), f: T('metal_fonce') },
    elements: [
      el([0, 0, 7], [1.5, 16, 9], all('f')), el([14.5, 0, 7], [16, 16, 9], all('f')),           // poteaux
      el([0, 14.5, 6.5], [16, 16, 9.5], all('m')),                                               // main courante
      el([1.5, 8, 7.5], [14.5, 9, 8.5], all('m')), el([1.5, 1.5, 7.5], [14.5, 2.5, 8.5], all('m')),
      ...[4, 7.5, 11].map(x => el([x, 2.5, 7.75], [x + 1, 14.5, 8.25], all('m'))),             // barreaux
    ] },
  barriere_quai: { parent: 'minecraft:block/block', textures: { particle: T('barriere'), b: T('barriere'), f: T('metal_fonce') },
    elements: [
      el([0.5, 0, 7], [2, 14, 9], all('f')), el([14, 0, 7], [15.5, 14, 9], all('f')),
      el([2, 3, 7.5], [14, 13, 8.5], { north: 'b!', south: 'b!', east: 'f', west: 'f', up: 'f', down: 'f' }),
    ] },
  distributeur: { parent: 'minecraft:block/block', textures: { particle: T('distributeur_side'), f: T('distributeur_face'), s: T('distributeur_side'), m: T('metal_fonce') },
    elements: [
      el([2, 0, 4], [14, 8, 12], { north: 's', south: 's', east: 's', west: 's', up: 's', down: 'm' }),
      el([2, 8, 4], [14, 23, 12], { north: 'f!', south: 's!', east: 's!', west: 's!', up: 's', down: 's' }),
      el([1.5, 23, 3], [14.5, 24, 12.5], all('m')),                                              // auvent
    ] },
  pilier: { parent: 'minecraft:block/block', textures: { particle: T('pilier'), p: T('pilier'), b: T('quai_beton') },
    elements: [el([4, 0, 4], [12, 16, 12], { north: 'p', south: 'p', east: 'p', west: 'p', up: 'b', down: 'b' })] },
  abri_quai: { parent: 'minecraft:block/block', textures: { particle: T('abri_toit'), p: T('abri_pub'), t: T('abri_toit'), f: T('metal_fonce') },
    elements: [
      el([0, 0, 13], [1, 15, 14], all('f')), el([15, 0, 13], [16, 15, 14], all('f')),
      el([1, 1, 13.2], [15, 15, 13.8], { north: 'p!', south: 'p!', east: 'f', west: 'f', up: 'f', down: 'f' }),
      el([0, 15, 2], [16, 16, 16], { north: 'f', south: 'f', east: 'f', west: 'f', up: 't', down: 't' }),
    ] },
  comptoir_enregistrement: { parent: 'minecraft:block/block', textures: { particle: T('comptoir_face'), f: T('comptoir_face'), t: T('comptoir_top'), m: T('metal_fonce'), e: T('ecran_face') },
    elements: [
      el([0, 0, 6], [16, 14, 16], { north: 'f!', south: 'm', east: 'm', west: 'm', up: 't', down: 'm' }),
      el([0, 14, 5], [16, 15, 16], all('t')),
      el([7.5, 15, 12], [8.5, 17, 13], all('m')),
      el([4.5, 17, 12], [11.5, 21.5, 12.6], { north: 'm', south: 'e', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  sieges_attente: { parent: 'minecraft:block/block', textures: { particle: T('siege'), s: T('siege'), m: T('metal_gris') },
    elements: [
      el([1, 0, 7], [3, 4, 9], all('m')), el([13, 0, 7], [15, 4, 9], all('m')),
      el([0, 4, 6], [16, 5, 10], all('m')),
      el([0.5, 5, 3], [7.5, 6, 11], all('s')), el([8.5, 5, 3], [15.5, 6, 11], all('s')),
      el([0.5, 6, 10], [7.5, 14, 11], all('s')), el([8.5, 6, 10], [15.5, 14, 11], all('s')),
    ] },
  potelet: { parent: 'minecraft:block/block', textures: { particle: T('metal_gris'), m: T('metal_gris'), f: T('metal_fonce'), b: T('sangle') },
    elements: [
      el([5, 0, 5], [11, 1, 11], all('f')),
      el([7, 1, 7], [9, 14, 9], all('m')),
      el([6.5, 14, 6.5], [9.5, 15, 9.5], all('f')),
      el([0, 11.5, 7.75], [16, 13.5, 8.25], all('b')),
    ] },
  // Tapis : coeur (caisson + bande) + un rebord par cote sans voisin (blockstate multipart, voir plus bas).
  tapis_bagages: { parent: 'minecraft:block/block', textures: { particle: T('tapis'), c: T('tapis'), m: T('metal_gris'), f: T('metal_fonce') },
    elements: [
      el([0, 0, 0], [16, 6, 16], { north: 'm', south: 'm', east: 'm', west: 'm', up: 'f', down: 'f' }),
      el([0, 6, 0], [16, 7, 16], { north: 'f', south: 'f', east: 'f', west: 'f', up: 'c', down: 'f' }),
    ] },
  tapis_bagages_bord: { textures: { particle: T('metal_gris'), m: T('metal_gris') },
    elements: [el([0, 6, 0], [16, 7.5, 1], all('m'))] },
  panneau_porte: { parent: 'minecraft:block/block', render_type: 'minecraft:cutout', textures: { particle: T('panneau_porte'), p: T('panneau_porte'), m: T('metal_fonce') },
    elements: [
      el([7.5, 14, 7.5], [8.5, 16, 8.5], all('m')),
      el([2, 2, 7], [14, 14, 9], { north: 'p!', south: 'p!', east: 'm', west: 'm', up: 'm', down: 'm' }),
    ] },
  carrelage_aeroport: { parent: 'minecraft:block/cube_all', textures: { all: T('carrelage_aeroport') } },
};
// Ajoute les UV par defaut des faces (Minecraft les deduit des coordonnees si absentes).
for (const [name, model] of Object.entries(MODELS)) write(path.join(A, 'models/block', name + '.json'), model);

// ---------------------------------------------------------------- blockstates (orientes ou non)
const ORIENTED = ["haut_parleur", "ecran_departs", "ecran_arrivees", 'quai_bordure', 'banc_quai', 'composteur', 'panneau_quai', 'panneau_sortie', 'horloge_quai',
  'quai_marquage', 'garde_corps', 'barriere_quai', 'distributeur', 'abri_quai', 'comptoir_enregistrement', 'sieges_attente', 'potelet', 'panneau_porte'];
const MULTIPART = { tapis_bagages: () => ({ multipart: [{ apply: { model: 'lapapeterie_mtr:block/tapis_bagages' } },
  ...Object.entries(Y).map(([dir, y]) => ({ when: { [dir]: 'false' }, apply: y ? { model: 'lapapeterie_mtr:block/tapis_bagages_bord', y } : { model: 'lapapeterie_mtr:block/tapis_bagages_bord' } }))] }) };
const PARTS = ['tapis_bagages_bord'];
const Y = { north: 0, east: 90, south: 180, west: 270 };
for (const name of Object.keys(MODELS).filter(n => !PARTS.includes(n))) {
  const model = `lapapeterie_mtr:block/${name}`;
  const variants = ORIENTED.includes(name)
    ? Object.fromEntries(Object.entries(Y).map(([f, y]) => [`facing=${f}`, y ? { model, y } : { model }]))
    : { '': { model } };
  write(path.join(A, 'blockstates', name + '.json'), MULTIPART[name] ? MULTIPART[name]() : { variants });
  write(path.join(A, 'models/item', name + '.json'), { parent: model });
  write(path.join(D, 'loot_tables/blocks', name + '.json'), {
    type: 'minecraft:block',
    pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `lapapeterie_mtr:${name}` }], conditions: [{ condition: 'minecraft:survives_explosion' }] }],
  });
}
// Tags : minables a la pioche
const tagDir = path.join(RES, 'data/minecraft/tags/blocks/mineable');
fs.mkdirSync(tagDir, { recursive: true });
write(path.join(tagDir, 'pickaxe.json'), { replace: false, values: Object.keys(MODELS).filter(n => !PARTS.includes(n)).map(n => `lapapeterie_mtr:${n}`) });
console.log('blocs ok :', Object.keys(MODELS).join(', '));
