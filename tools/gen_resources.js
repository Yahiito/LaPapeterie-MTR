// Assemble assets/mtr/mtr_custom_resources.json (MTR fusionne ce fichier avec ceux des autres mods/packs).
// Lancer apres gen_rails.js et gen_vehicles.js : node tools/gen_resources.js
const fs = require('fs');
const path = require('path');
const RAILS = [
  ['lp_beton', 'Traverses béton (La Papeterie)', 'A0A0A0'],
  ['lp_bois', 'Traverses bois (La Papeterie)', '6B4A2B'],
  ['lp_ballast', 'Ballast, traverses béton (La Papeterie)', '8C8577'],
  ['lp_ballast_bois', 'Ballast, traverses bois (La Papeterie)', '7A6550'],
  ['lp_tram_route', 'Tram dans la chaussée (La Papeterie)', '3A3A3E'],
  ['lp_tram_gazon', 'Tram engazonné (La Papeterie)', '4E8A35'],
  ['lp_dalle', 'Dalle béton métro (La Papeterie)', '8E8E8A'],
];
const out = {
  rails: RAILS.map(([id, name, color]) => ({
    id, name, color,
    modelResource: `lapapeterie_mtr:models/rail/${id}.obj`,
    textureResource: 'lapapeterie_mtr:models/rail/lp_rails.png',
    repeatInterval: 0.6,
  })),
  vehicles: JSON.parse(fs.readFileSync(path.join(__dirname, 'out/vehicles.json'), 'utf8'))
    .concat(JSON.parse(fs.readFileSync(path.join(__dirname, 'out/tgv_vehicles.json'), 'utf8')))
    .concat(JSON.parse(fs.readFileSync(path.join(__dirname, 'out/a320_vehicles.json'), 'utf8'))), // node tools/gen_a320.js
};
const dir = path.join(__dirname, '../src/main/resources/assets/mtr');
fs.mkdirSync(dir, { recursive: true });
fs.writeFileSync(path.join(dir, 'mtr_custom_resources.json'), JSON.stringify(out, null, 1));
console.log(`${out.rails.length} styles de voie, ${out.vehicles.length} voitures`);
