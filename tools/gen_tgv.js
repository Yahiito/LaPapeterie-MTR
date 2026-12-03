// Genere la rame a grande vitesse "Grande Vitesse Papeterie" pour MTR : modeles .bbmodel (format Blockbench
// "modded_entity" lu par MTR), fichiers de proprietes, definitions de positions et textures des livrees.
// node tools/gen_tgv.js   -> ecrit aussi tools/out/tgv_vehicles.json (fusionne par gen_resources.js)
// Repere MTR : unites = pixels (1/16 bloc), y vers le haut (plancher a 0), z = longueur, x = largeur.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { writePng } = require('./png');

const A = path.join(__dirname, '../src/main/resources/assets/lapapeterie_mtr');
for (const d of ['models/vehicle', 'properties/vehicle', 'properties/definition', 'textures/vehicle']) fs.mkdirSync(path.join(A, d), { recursive: true });
fs.mkdirSync(path.join(__dirname, 'out'), { recursive: true });

// ---------------------------------------------------------------- palette (cases de l'atlas)
const SLOTS = ['body', 'window', 'accent1', 'accent2', 'roof', 'skirt', 'door', 'floor', 'seat', 'end', 'light', 'nose', 'glass', 'grille', 'interior', 'black'];
// MTR lit uniquement le "box UV" (uv_offset) avec des tailles entieres : chaque couleur occupe une bande
// de 160 x 80 px, assez grande pour deplier un cube de 40 x 38 x 32 px. Les cubes longs sont coupes tous les 32 px.
const TW = 160, BAND = 80, TH = BAND * SLOTS.length;
function uvOf(slot) {
  const k = SLOTS.indexOf(slot);
  if (k < 0) throw new Error("slot " + slot);
  return [0, k * BAND];
}

// ---------------------------------------------------------------- construction des cubes
class Model {
  constructor() { this.groups = new Map(); this.elements = []; }
  cube(group, name, from, to, slot, opts = {}) {
    from = from.map(Math.round); to = to.map(Math.round);
    for (let i = 0; i < 3; i++) if (to[i] <= from[i]) to[i] = from[i] + 1;
    for (let z = from[2], n = 0; z < to[2]; z += 32, n++) {
      const uuid = crypto.randomUUID();
      const el = { name: name + (n ? "_" + n : ""), box_uv: true, rescale: false, locked: false, shade: true, mirror_uv: false,
        from: [from[0], from[1], z], to: [to[0], to[1], Math.min(to[2], z + 32)], autouv: 0, color: 0,
        origin: opts.origin || [0, 0, 0], uv_offset: uvOf(slot), type: "cube", uuid };
      if (opts.rotation) el.rotation = opts.rotation;
      this.elements.push(el);
      if (!this.groups.has(group)) this.groups.set(group, []);
      this.groups.get(group).push(uuid);
    }
  }
  // Cube symetrique en x (cote gauche + cote droit)
  pair(group, name, x0, x1, y0, y1, z0, z1, slot, opts = {}) {
    this.cube(group, name + '_l', [-x1, y0, z0], [-x0, y1, z1], slot, opts.left || {});
    this.cube(group, name + '_r', [x0, y0, z0], [x1, y1, z1], slot, opts.right || {});
  }
  toBbmodel(name) {
    return {
      meta: { format_version: '4.10', model_format: 'modded_entity', box_uv: true },
      name, model_identifier: name, modded_entity_flip_y: true,
      resolution: { width: TW, height: TH },
      elements: this.elements,
      outliner: [...this.groups.entries()].map(([g, children]) => ({
        name: g, origin: [0, 0, 0], color: 0, uuid: crypto.randomUUID(), export: true, mirror_uv: false,
        isOpen: false, locked: false, visibility: true, autouv: 0, children,
      })),
      textures: [{ name: name + '.png', id: '0', width: TW, height: TH, uv_width: TW, uv_height: TH, render_mode: 'default' }],
    };
  }
}

const W = 20;          // demi-largeur de caisse
const ROOF = 38;       // hauteur du toit
// Caisse commune (remorque ou partie arriere de la motrice) entre zA et zB.
function body(m, zA, zB, withWindows) {
  m.pair('body', 'skirt', W - 2, W - 1, -6, 2, zA, zB, 'skirt');
  m.pair('body', 'wall_low', W - 1, W, 2, 12, zA, zB, 'body');
  m.pair('body', 'stripe', W, W + 1, 8, 10, zA, zB, 'accent1');
  m.pair('body', 'stripe2', W, W + 1, 10, 11, zA, zB, 'accent2');
  if (withWindows) {
    m.pair('body', 'window_band', W - 1, W, 12, 24, zA, zB, 'window');
  } else {
    m.pair('body', 'wall_mid', W - 1, W, 12, 24, zA, zB, 'body');
  }
  m.pair('body', 'wall_high', W - 1, W, 24, 31, zA, zB, 'body');
  // Toit : pans inclines + dessus
  m.pair('body', 'roof_side', W - 1, W, 31, 36, zA, zB, 'roof', {
    left: { rotation: [0, 0, -35], origin: [-W, 31, 0] }, right: { rotation: [0, 0, 35], origin: [W, 31, 0] } });
  m.cube('body', 'roof_top', [-W + 3, ROOF - 1, zA], [W - 3, ROOF, zB], 'roof');
  // Interieur : plafond et parois claires
  m.cube('interior', 'ceiling', [-W + 2, ROOF - 3, zA], [W - 2, ROOF - 2, zB], 'interior');
  m.pair('interior', 'wall_in', W - 2, W - 1, 0, 31, zA, zB, 'interior');
}

// ---------------------------------------------------------------- remorque (20 blocs)
function trailer() {
  const m = new Model();
  const L = 160; // demi-longueur
  body(m, -L + 12, L - 12, true);
  // Plateformes d'acces aux extremites (portes)
  for (const s of [-1, 1]) {
    const z0 = s < 0 ? -L : L - 12, z1 = s < 0 ? -L + 12 : L;
    m.pair('body', 'skirt_end' + s, W - 2, W - 1, -6, 2, z0, z1, 'skirt');
    m.pair('door', 'door' + s, W - 1, W, 0, 30, z0 + 2, z1 - 2, 'door');
    m.pair('body', 'door_frame_a' + s, W - 1, W, 0, 31, z0, z0 + 2, 'body');
    m.pair('body', 'door_frame_b' + s, W - 1, W, 0, 31, z1 - 2, z1, 'body');
    m.pair('body', 'door_top' + s, W - 1, W, 30, 31, z0, z1, 'body');
    m.pair('body', 'roof_side_end' + s, W - 1, W, 31, 36, z0, z1, 'roof', {
      left: { rotation: [0, 0, -35], origin: [-W, 31, 0] }, right: { rotation: [0, 0, 35], origin: [W, 31, 0] } });
    m.cube('body', 'roof_top_end' + s, [-W + 3, ROOF - 1, z0], [W - 3, ROOF, z1], 'roof');
    m.pair('doorway', 'doorway' + s, W - 2, W, 0, 0.1, z0 + 2, z1 - 2, 'floor');
    // Soufflet d'intercirculation
    const ze = s < 0 ? -L : L;
    m.cube('end', 'end_wall' + s, [-W, 0, ze - 0.5], [W, 34, ze + 0.5], 'end', {});
  }
  // Plancher
  m.cube('floor', 'floor', [-W + 1, -0.1, -L], [W - 1, 0, L], 'floor');
  m.cube('interior', 'floor_visible', [-W + 1, -1, -L], [W - 1, 0, L], 'floor');
  // Sieges : rangees de 2+2 tous les 20 px
  for (let z = -L + 22; z <= L - 22; z += 20) {
    for (const x of [-15, -8, 8, 15]) {
      m.cube('seat', `seat_${z}_${x}`, [x - 3, 0, z - 3], [x + 3, 5, z + 3], 'seat');
      m.cube('seat', `back_${z}_${x}`, [x - 3, 5, z + 2], [x + 3, 13, z + 3], 'seat');
    }
  }
  return m;
}

// ---------------------------------------------------------------- motrice (22 blocs), nez en z negatif
function powerCar() {
  const m = new Model();
  const L = 176;
  const NOSE = 64; // longueur du nez
  body(m, -L + NOSE, L, false);
  // Grilles d'aeration sur les flancs
  for (let z = -L + NOSE + 20; z < L - 40; z += 36) m.pair('body', 'grille' + z, W, W + 1, 14, 24, z, z + 24, 'grille');
  // Porte de cabine
  m.pair('door', 'cab_door', W, W + 1, 2, 28, -L + NOSE + 4, -L + NOSE + 14, 'door');
  // Nez profile : tranches dont la largeur et la hauteur diminuent (profil parabolique)
  const slices = 16;
  for (let i = 0; i < slices; i++) {
    const t0 = i / slices, t1 = (i + 1) / slices;
    const z0 = -L + NOSE * t0, z1 = -L + NOSE * t1;
    const k = 1 - (1 - (t0 + t1) / 2) ** 2;           // 0 au bout du nez, 1 contre la caisse
    const half = 9 + (W - 9) * Math.sqrt(k);
    const top = 12 + (ROOF - 12) * k;
    const glassFrom = 0.45, glassTo = 0.8;               // zone du pare-brise
    const isGlass = t0 >= glassFrom && t1 <= glassTo;
    m.cube('head', 'nose_low' + i, [-half, -6, z0], [half, 8, z1], 'nose');
    m.cube('head', 'nose_stripe' + i, [-half - 1, 8, z0], [half + 1, 10, z1], 'accent1');
    m.cube('head', 'nose_high' + i, [-half, 10, z0], [half, top, z1], 'nose', 'nose');
    if (isGlass) m.cube('head', 'windshield' + i, [-half + 3, top, z0], [half - 3, top + 1, z1], 'glass');
  }
  // Pare-brise (plaque sombre sur le dessus du nez) et phares
  m.cube('head', 'headlight_l', [-8, 2, -L - 0.1], [-4, 5, -L + 1], 'light');
  m.cube('head', 'headlight_r', [4, 2, -L - 0.1], [8, 5, -L + 1], 'light');
  m.cube('head', 'coupler', [-3, -6, -L - 3], [3, -2, -L], 'black');
  // Interieur de cabine
  m.cube('floor', 'floor', [-W + 1, -0.1, -L + NOSE - 20], [W - 1, 0, L], 'floor');
  m.cube('interior', 'floor_visible', [-W + 1, -1, -L + NOSE - 20], [W - 1, 0, L], 'floor');
  m.cube('seat', 'driver_seat', [-4, 0, -L + NOSE - 12], [4, 8, -L + NOSE - 6], 'seat');
  m.cube('end', 'end_wall', [-W, 0, L - 0.5], [W, 34, L + 0.5], 'end');
  return m;
}

// ---------------------------------------------------------------- livrees (couleurs d'inspiration, sans logo ni marque)
const LIVERIES = {
  lp_lgv_argent: {
    label: 'Grande Vitesse Papeterie (argent)', color: 'B8BAC0',
    body: '#DADBDF', window: '#2A2E37', accent1: '#6E2A5E', accent2: '#9EA1A8', roof: '#8B8E95', skirt: '#3A3D44',
    door: '#C4C6CB', floor: '#6A6D73', seat: '#5B3A66', end: '#2E3136', light: '#FFF4D6', nose: '#DADBDF',
    glass: '#15181D', grille: '#7C7F86', interior: '#E8E6E1', black: '#1A1A1A',
  },
  lp_lgv_bleu: {
    label: 'Grande Vitesse Papeterie (bleu et rose)', color: '00A3E0',
    body: '#00A3E0', window: '#0C2B4B', accent1: '#E5007E', accent2: '#FFFFFF', roof: '#0A86BE', skirt: '#1C3452',
    door: '#E5007E', floor: '#56657A', seat: '#00A3E0', end: '#1C3452', light: '#FFF4D6', nose: '#00A3E0',
    glass: '#0E1B2B', grille: '#0A7FB3', interior: '#EEF3F7', black: '#1A1A1A',
  },
};
function hex(c) { return [1, 3, 5].map(i => parseInt(c.substr(i, 2), 16)); }
for (const [id, lv] of Object.entries(LIVERIES)) {
  const img = { w: TW, h: TH, px: Buffer.alloc(TW * TH * 4) };
  SLOTS.forEach((slot, k) => {
    const [r, g, b] = hex(lv[slot]);
    for (let y = 0; y < BAND; y++) for (let x = 0; x < TW; x++) {
      const i = ((k * BAND + y) * TW + x) * 4;
      const shade = slot === "grille" && y % 4 < 2 ? 0.8 : 1;
      img.px[i] = r * shade; img.px[i + 1] = g * shade; img.px[i + 2] = b * shade; img.px[i + 3] = 255;
    }
  });
  writePng(path.join(A, 'textures/vehicle', id + '.png'), img);
}

// ---------------------------------------------------------------- fichiers MTR
const write = (f, o) => fs.writeFileSync(f, JSON.stringify(o, null, 1) + '\n');
write(path.join(A, 'models/vehicle/lp_lgv_remorque.bbmodel'), trailer().toBbmodel('lp_lgv_remorque'));
write(path.join(A, 'models/vehicle/lp_lgv_motrice.bbmodel'), powerCar().toBbmodel('lp_lgv_motrice'));
write(path.join(A, 'properties/definition/lp_lgv.json'), {
  positionDefinitions: [
    { name: 'main', positions: [{}] },
    { name: 'mainFlipped', positionsFlipped: [{}] },
  ],
});
function properties(def, groups) {
  const part = (name, extra) => ({ names: [name], positionDefinitions: [def], ...extra });
  const parts = [];
  for (const g of groups) {
    if (g === 'floor') parts.push(part(g, { type: 'FLOOR' }));
    else if (g === 'doorway') parts.push(part(g, { type: 'DOORWAY' }));
    else if (g === 'interior' || g === 'seat') parts.push(part(g, { renderStage: 'INTERIOR' }));
    else parts.push(part(g, { renderStage: 'EXTERIOR' }));
  }
  return { parts };
}
write(path.join(A, 'properties/vehicle/lp_lgv_remorque.json'), properties('main', ['body', 'door', 'doorway', 'end', 'floor', 'seat', 'interior']));
write(path.join(A, 'properties/vehicle/lp_lgv_motrice_1.json'), properties('main', ['body', 'door', 'head', 'end', 'floor', 'seat', 'interior']));
write(path.join(A, 'properties/vehicle/lp_lgv_motrice_2.json'), properties('mainFlipped', ['body', 'door', 'head', 'end', 'floor', 'seat', 'interior']));

const bogie = { modelResource: 'mtr:models/vehicle/bogie_1.bbmodel', textureResource: 'mtr:textures/vehicle/bogie_1.png',
  modelPropertiesResource: 'mtr:properties/vehicle/bogie_1.json', positionDefinitionsResource: 'mtr:properties/definition/origin.json' };
const vehicles = [];
for (const [id, lv] of Object.entries(LIVERIES)) {
  const model = (kind, props) => ({
    modelResource: `lapapeterie_mtr:models/vehicle/lp_lgv_${kind}.bbmodel`,
    textureResource: `lapapeterie_mtr:textures/vehicle/${id}.png`,
    modelPropertiesResource: `lapapeterie_mtr:properties/vehicle/${props}.json`,
    positionDefinitionsResource: 'lapapeterie_mtr:properties/definition/lp_lgv.json',
  });
  const base = (vid, name, models, length, gang1, gang2, type) => ({
    id: vid, name, color: lv.color, transportMode: 'TRAIN', width: 2, couplingPadding1: 0, couplingPadding2: 0,
    tags: [`family:${id}`, 'iso_3166:FR', `type:${type}`, 'doors:2', 'mod:lapapeterie_mtr'],
    models, bogie1Models: [bogie], bogie2Models: [bogie],
    hasGangway1: gang1, hasGangway2: gang2, hasBarrier1: true, hasBarrier2: true,
    bveSoundBaseResource: 'iet_electric', length, bogie1Position: -(length / 2 - 3), bogie2Position: length / 2 - 3,
  });
  vehicles.push(base(`${id}_motrice_1`, `${lv.label} - motrice avant`, [model('motrice', 'lp_lgv_motrice_1')], 22, false, false, 'cab'));
  vehicles.push(base(`${id}_remorque`, `${lv.label} - remorque`, [model('remorque', 'lp_lgv_remorque')], 20, true, true, 'trailer'));
  vehicles.push(base(`${id}_motrice_2`, `${lv.label} - motrice arrière`, [model('motrice', 'lp_lgv_motrice_2')], 22, false, false, 'cab'));
}
write(path.join(__dirname, 'out/tgv_vehicles.json'), vehicles);
console.log('LGV ok :', vehicles.length, 'vehicules');
