// Tiny raster + PNG helpers (no dependencies)
const zlib = require('zlib');
const fs = require('fs');
function crc32(buf){let c,crc=0xffffffff;for(let n=0;n<buf.length;n++){c=(crc^buf[n])&0xff;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;crc=(crc>>>8)^c;}return(crc^0xffffffff)>>>0;}
function chunk(type,data){const len=Buffer.alloc(4);len.writeUInt32BE(data.length);const td=Buffer.concat([Buffer.from(type),data]);const crc=Buffer.alloc(4);crc.writeUInt32BE(crc32(td));return Buffer.concat([len,td,crc]);}
class Img{
  constructor(w,h){this.w=w;this.h=h;this.d=new Uint8ClampedArray(w*h*4);}
  set(x,y,r,g,b,a=255){x=x|0;y=y|0;if(x<0||y<0||x>=this.w||y>=this.h)return;const i=(y*this.w+x)*4;this.d[i]=r;this.d[i+1]=g;this.d[i+2]=b;this.d[i+3]=a;}
  setc(x,y,c,a=255){this.set(x,y,(c>>16)&255,(c>>8)&255,c&255,a);}
  get(x,y){const i=(y*this.w+x)*4;return[this.d[i],this.d[i+1],this.d[i+2],this.d[i+3]];}
  blend(x,y,c,a){x=x|0;y=y|0;if(x<0||y<0||x>=this.w||y>=this.h)return;const i=(y*this.w+x)*4;const pa=this.d[i+3]/255;const na=a+pa*(1-a);if(na<=0)return;
    const r=(c[0]*a+this.d[i]*pa*(1-a))/na,g=(c[1]*a+this.d[i+1]*pa*(1-a))/na,b=(c[2]*a+this.d[i+2]*pa*(1-a))/na;this.d[i]=r;this.d[i+1]=g;this.d[i+2]=b;this.d[i+3]=na*255;}
  rect(x0,y0,x1,y1,c,a=255){for(let y=y0;y<y1;y++)for(let x=x0;x<x1;x++)this.setc(x,y,c,a);}
  png(){const raw=Buffer.alloc((this.w*4+1)*this.h);for(let y=0;y<this.h;y++){raw[y*(this.w*4+1)]=0;for(let x=0;x<this.w*4;x++)raw[y*(this.w*4+1)+1+x]=this.d[y*this.w*4+x];}
    const ihdr=Buffer.alloc(13);ihdr.writeUInt32BE(this.w,0);ihdr.writeUInt32BE(this.h,4);ihdr[8]=8;ihdr[9]=6;
    return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',ihdr),chunk('IDAT',zlib.deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))]);}
  save(p){fs.mkdirSync(require('path').dirname(p),{recursive:true});fs.writeFileSync(p,this.png());}
}
// deterministic hash noise
function hash(x,y,s=0){let h=(x*374761393+y*668265263+s*982451653)|0;h=(h^(h>>>13))*1274126177|0;h=h^(h>>>16);return(h>>>0)/4294967295;}
function vnoise(x,y,s=0){const xi=Math.floor(x),yi=Math.floor(y);const xf=x-xi,yf=y-yi;const u=xf*xf*(3-2*xf),v=yf*yf*(3-2*yf);
  const a=hash(xi,yi,s),b=hash(xi+1,yi,s),c=hash(xi,yi+1,s),d=hash(xi+1,yi+1,s);return a+(b-a)*u+(c-a)*v+(a-b-c+d)*u*v;}
function fbm(x,y,s=0,o=4){let v=0,a=0.5,f=1;for(let i=0;i<o;i++){v+=a*vnoise(x*f,y*f,s+i);f*=2;a*=0.5;}return v;}
function lerp(a,b,t){return a+(b-a)*t;}
function mix(c1,c2,t){return[lerp(c1[0],c2[0],t),lerp(c1[1],c2[1],t),lerp(c1[2],c2[2],t)];}
function hex(c){return[(c>>16)&255,(c>>8)&255,c&255];}
module.exports={Img,hash,vnoise,fbm,lerp,mix,hex};
