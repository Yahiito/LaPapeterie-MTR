// Genere les rames "La Papeterie" : nouvelles livrees sur des modeles de MTR (licence MIT).
// Usage : node tools/gen_vehicles.js <dossier assets/mtr extrait du jar MTR>
// Ecrit les textures recolorees et tools/out/vehicles.json (fusionne ensuite par gen_resources.js).
const fs = require('fs');
const path = require('path');
const { readPng, writePng, rgb2hsl, hsl2rgb } = require('./png');

const mtrAssets = process.argv[2];
if (!mtrAssets) { console.error('Usage : node tools/gen_vehicles.js <assets/mtr>'); process.exit(1); }
const OUT_TEX = path.join(__dirname, '../src/main/resources/assets/lapapeterie_mtr/textures/vehicle');
fs.mkdirSync(OUT_TEX, { recursive: true });
fs.mkdirSync(path.join(__dirname, 'out'), { recursive: true });

// Livrees originales (aucune marque reelle). hue 0..1, sat = saturation imposee, light = facteur de luminosite.
const LIVERIES = [
  { id: 'lp_metro', label: 'Métro Papeterie', family: 'family:mpl_16', match: v => true,
    texture: 'mpl_16.png', hue: 0.47, sat: 0.75, light: 0.95, color: '1A9E8F' },
  { id: 'lp_ter', label: 'TER Papeterie', family: 'family:br_423', match: v => true,
    texture: 'br_423.png', hue: 0.11, sat: 0.9, light: 1.05, color: 'F2A900',
    erase: [[916, 692, 950, 716]] }, // logo DB
  { id: 'lp_intercite', label: 'Intercité Papeterie', family: 'family:class_802', match: v => v.id.includes('_gwr'),
    texture: 'class_802_gwr.png', hue: 0.63, sat: 0.7, light: 0.85, color: '1F3E8C' },
  { id: 'lp_tram', label: 'Tram Papeterie', family: 'family:s700', match: v => true,
    texture: 's700.png', hue: 0.97, sat: 0.65, light: 0.9, color: '8C1C2E',
    erase: [[2414,817,2575,865],[1467,382,1585,430],[947,1529,1041,1573],[24,1603,117,1643],[24,2357,117,2399],[692,2606,858,2653]] }, // logos Sound Transit / Link
];

// "Class 802 Diesel Cab (GWR, Forwards, Mini)" -> "Intercité Papeterie Diesel - cabine avant (mini)"
const WORDS = { 'Trailer': 'remorque', 'Forwards': 'cabine avant', 'Backwards': 'cabine arrière', 'Double': 'double cabine',
  'Front': 'avant', 'Middle': 'milieu', 'Back': 'arrière', 'Low Floor': 'plancher bas', 'Mini': 'mini' };
function frenchName(label, v) {
  const inside = v.name.includes('(') ? v.name.substring(v.name.indexOf('(') + 1, v.name.lastIndexOf(')')) : '';
  const parts = inside.split(',').map(p => p.trim()).filter(p => p && p !== 'GWR' && p !== 'Normal');
  if (/trailer/i.test(v.id) && !parts.includes('Trailer')) parts.unshift('Trailer');
  const fr = parts.map(p => WORDS[p] || p);
  return label + (/diesel/.test(v.id) ? ' Diesel' : '') + (fr.length ? ' - ' + fr.join(', ') : '');
}

const resources = JSON.parse(fs.readFileSync(path.join(mtrAssets, 'mtr_custom_resources.json'), 'utf8'));
const vehicles = [];

for (const lv of LIVERIES) {
  // Texture : les pixels colores (livree d'origine) prennent la teinte de la nouvelle livree ;
  // blancs, gris, noirs et vitres sont conserves.
  const src = readPng(path.join(mtrAssets, 'textures/vehicle', lv.texture));
  const px = src.px;
  for (let i = 0; i < px.length; i += 4) {
    if (px[i + 3] === 0) continue;
    const [, s, l] = rgb2hsl(px[i], px[i + 1], px[i + 2]);
    if (s < 0.25 || l < 0.03 || l > 0.95) continue;
    const [r, g, b] = hsl2rgb(lv.hue, Math.min(1, lv.sat * (0.6 + s * 0.4)), Math.min(0.92, l * lv.light));
    px[i] = r; px[i + 1] = g; px[i + 2] = b;
  }
  // Effacement des logos de marques reelles : chaque ligne du rectangle prend la couleur du pixel juste a gauche.
  for (const [x0, y0, x1, y1] of lv.erase || []) {
    for (let y = y0; y <= y1; y++) {
      const ref = (y * src.w + Math.max(0, x0 - 2)) * 4;
      for (let x = x0; x <= x1; x++) { const i = (y * src.w + x) * 4; for (let c = 0; c < 4; c++) px[i + c] = px[ref + c]; }
    }
  }
  writePng(path.join(OUT_TEX, `${lv.id}.png`), src);
  const ourTexture = `lapapeterie_mtr:textures/vehicle/${lv.id}.png`;
  const mtrTexture = `mtr:textures/vehicle/${lv.texture}`;

  const family = resources.vehicles.filter(v => (v.tags || []).includes(lv.family) && lv.match(v));
  for (const v of family) {
    const copy = JSON.parse(JSON.stringify(v));
    const familyPrefix = lv.family.substring('family:'.length);
    copy.id = lv.id + v.id.substring(familyPrefix.length).replace('_gwr', '').replace('_sound_transit', '');
    copy.name = frenchName(lv.label, v);
    copy.color = lv.color;
    delete copy.wikipediaArticle;
    copy.tags = (v.tags || []).filter(t => !t.startsWith('family:') && !t.startsWith('iso_3166:'))
      .concat([`family:${lv.id}`, 'iso_3166:FR', 'mod:lapapeterie_mtr']);
    for (const key of ['models', 'bogie1Models', 'bogie2Models']) {
      (copy[key] || []).forEach(m => { if (m.textureResource === mtrTexture) m.textureResource = ourTexture; });
    }
    vehicles.push(copy);
  }
  console.log(`${lv.label} : ${family.length} voitures`);
}
fs.writeFileSync(path.join(__dirname, 'out/vehicles.json'), JSON.stringify(vehicles, null, 1));
