// Genere les textures des connecteurs rapides en recolorant celles du connecteur 300 de MTR (tools/src/).
// node tools/gen_textures.js
const fs = require('fs'); const zlib = require('zlib'); const path = require('path');

function readPng(file) {
  const buf = fs.readFileSync(file); let pos = 8; let w, h; const idat = [];
  while (pos < buf.length) {
    const len = buf.readUInt32BE(pos); const type = buf.toString('ascii', pos + 4, pos + 8); const data = buf.subarray(pos + 8, pos + 8 + len);
    if (type === 'IHDR') { w = data.readUInt32BE(0); h = data.readUInt32BE(4); if (data[8] !== 8 || data[9] !== 6) throw new Error('RGBA 8 bits attendu'); }
    if (type === 'IDAT') idat.push(data);
    pos += 12 + len;
  }
  const raw = zlib.inflateSync(Buffer.concat(idat)); const bpp = 4, stride = w * bpp; const out = Buffer.alloc(h * stride);
  for (let y = 0; y < h; y++) {
    const f = raw[y * (stride + 1)];
    for (let x = 0; x < stride; x++) {
      const v = raw[y * (stride + 1) + 1 + x];
      const a = x >= bpp ? out[y * stride + x - bpp] : 0; const b = y > 0 ? out[(y - 1) * stride + x] : 0; const c = x >= bpp && y > 0 ? out[(y - 1) * stride + x - bpp] : 0;
      let p;
      switch (f) { case 0: p = 0; break; case 1: p = a; break; case 2: p = b; break; case 3: p = (a + b) >> 1; break;
        case 4: { const pa = Math.abs(b - c), pb = Math.abs(a - c), pc = Math.abs(a + b - 2 * c); p = pa <= pb && pa <= pc ? a : pb <= pc ? b : c; break; } }
      out[y * stride + x] = (v + p) & 255;
    }
  }
  return { w, h, px: out };
}
function crc32(buf){let c,crc=0xffffffff;for(let n=0;n<buf.length;n++){c=(crc^buf[n])&0xff;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;crc=(crc>>>8)^c;}return (crc^0xffffffff)>>>0;}
function chunk(t,d){const l=Buffer.alloc(4);l.writeUInt32BE(d.length);const td=Buffer.concat([Buffer.from(t),d]);const c=Buffer.alloc(4);c.writeUInt32BE(crc32(td));return Buffer.concat([l,td,c]);}
function writePng(file, { w, h, px }) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; px.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4); }
  const ih = Buffer.alloc(13); ih.writeUInt32BE(w, 0); ih.writeUInt32BE(h, 4); ih[8] = 8; ih[9] = 6;
  fs.writeFileSync(file, Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]), chunk('IHDR', ih), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]));
}
function rgb2hsl(r,g,b){r/=255;g/=255;b/=255;const mx=Math.max(r,g,b),mn=Math.min(r,g,b);let h=0,s=0;const l=(mx+mn)/2;if(mx!==mn){const d=mx-mn;s=l>0.5?d/(2-mx-mn):d/(mx+mn);h=mx===r?(g-b)/d+(g<b?6:0):mx===g?(b-r)/d+2:(r-g)/d+4;h/=6;}return[h,s,l];}
function hsl2rgb(h,s,l){if(s===0)return[l,l,l].map(v=>Math.round(v*255));const q=l<0.5?l*(1+s):l+s-l*s,p=2*l-q;const f=t=>{t=(t+1)%1;return t<1/6?p+(q-p)*6*t:t<1/2?q:t<2/3?p+(q-p)*(2/3-t)*6:p;};return[f(h+1/3),f(h),f(h-1/3)].map(v=>Math.round(v*255));}

// vitesse -> [teinte (0..1) ou null pour gris, facteur de luminosite]
const COLORS = { 350: [0.0, 1.0], 400: [0.9, 1.0], 500: [0.28, 1.0], 600: [0.12, 1.1], 800: [null, 0.45], 1000: [null, 1.35] };
const dir = path.join(__dirname, '../src/main/resources/assets/lapapeterie_mtr/textures/item');
fs.mkdirSync(dir, { recursive: true });
for (const variant of ['', '_one_way']) {
  const src = readPng(path.join(__dirname, 'src', 'rail_connector_300' + variant + '.png'));
  for (const [speed, [hue, light]] of Object.entries(COLORS)) {
    const px = Buffer.from(src.px);
    for (let i = 0; i < px.length; i += 4) {
      if (px[i + 3] === 0) continue;
      const [, s, l] = rgb2hsl(px[i], px[i + 1], px[i + 2]);
      if (s < 0.2) continue; // parties grises (rail) conservees
      const [r, g, b] = hsl2rgb(hue === null ? 0 : hue, hue === null ? 0 : s, Math.min(1, l * light));
      px[i] = r; px[i + 1] = g; px[i + 2] = b;
    }
    writePng(path.join(dir, `rail_connector_${speed}${variant}.png`), { w: src.w, h: src.h, px });
  }
}
console.log('ok');
