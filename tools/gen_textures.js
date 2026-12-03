// Genere les textures 16x16 des items (node tools/gen_textures.js).
const fs = require('fs'); const zlib = require('zlib'); const path = require('path');
function crc32(buf){let c,crc=0xffffffff;for(let n=0;n<buf.length;n++){c=(crc^buf[n])&0xff;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;crc=(crc>>>8)^c;}return (crc^0xffffffff)>>>0;}
function chunk(t,d){const l=Buffer.alloc(4);l.writeUInt32BE(d.length);const td=Buffer.concat([Buffer.from(t),d]);const c=Buffer.alloc(4);c.writeUInt32BE(crc32(td));return Buffer.concat([l,td,c]);}
function png(px){const w=16,h=16;const raw=Buffer.alloc((w*4+1)*h);for(let y=0;y<h;y++){raw[y*(w*4+1)]=0;for(let x=0;x<w;x++){const p=px[y][x]||[0,0,0,0];p.forEach((v,i)=>raw[y*(w*4+1)+1+x*4+i]=v);}}
const ih=Buffer.alloc(13);ih.writeUInt32BE(w,0);ih.writeUInt32BE(h,4);ih[8]=8;ih[9]=6;return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',ih),chunk('IDAT',zlib.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);}
// Regle de voie : equerre jaune graduee en diagonale
const px=Array.from({length:16},()=>Array(16).fill(null));
const Y=[236,190,40,255],D=[150,110,20,255],K=[40,40,40,255];
for(let i=0;i<14;i++){const x=1+i,y=14-i;px[y][x]=Y;px[y-1]&&(px[y-1][x]=Y);if(y+1<16)px[y+1][x]=D;if(i%3===0&&y-2>=0)px[y-2][x]=K;}
fs.writeFileSync(path.join(__dirname,'../src/main/resources/assets/lapapeterie_mtr/textures/item/regle_de_voie.png'),png(px));
console.log('ok');
