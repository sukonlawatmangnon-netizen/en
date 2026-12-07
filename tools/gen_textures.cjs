const {Img,hash,vnoise,fbm,lerp,mix,hex}=require('./lib.cjs');
const OUT=process.argv[2]+'/textures/';
const ZONES={bone:[0,160,128,208],plate:[128,160,256,208],eye:[0,208,64,256],glow:[64,208,128,256],dark:[128,208,192,256]};

function bodyTexture(P,seed){
  const img=new Img(256,256), gl=new Img(256,256);
  const [c0,c1,c2]=P.fur.map(hex);
  // ---- fur (everything above y=160)
  for(let y=0;y<160;y++)for(let x=0;x<256;x++){
    const streak=fbm(x*0.55,y*0.09,seed,4);
    const fine=hash(x,y,seed)*0.25;
    let t=streak*0.9+fine-0.12;
    // tufts: occasional dark strands
    if(hash(x>>1,y>>3,seed+9)>0.93)t-=0.28;
    if(hash(x,y>>2,seed+4)>0.96)t+=0.25;
    t=Math.max(0,Math.min(1,t));
    const c=t<0.5?mix(c0,c1,t*2):mix(c1,c2,(t-0.5)*2);
    img.set(x,y,c[0],c[1],c[2]);
  }
  // ---- bone (rings)
  const b0=hex(P.bone[0]),b1=hex(P.bone[1]);
  for(let y=160;y<208;y++)for(let x=0;x<128;x++){
    const ring=Math.sin((x+y*0.3)*0.9)*0.5+0.5;
    const n=fbm(x*0.3,y*0.3,seed+20,3);
    const c=mix(b0,b1,Math.min(1,ring*0.5+n*0.6));
    img.set(x,y,c[0],c[1],c[2]);
  }
  // ---- plates (dark metal w/ engraved eyes)
  const p0=hex(P.plate[0]),p1=hex(P.plate[1]),trim=hex(P.trim);
  const runeC=hex(P.rune);
  for(let y=160;y<208;y++)for(let x=128;x<256;x++){
    const n=fbm(x*0.25,y*0.25,seed+30,3);
    let c=mix(p0,p1,n);
    const lx=(x-128)%16,ly=(y-160)%16;
    if(lx===0||ly===0)c=mix(c,[0,0,0],0.45);
    else if(lx===1||ly===1)c=mix(c,trim,0.28);
    // eye motif in each tile
    const dx=lx-8,dy=ly-8;const e=(dx*dx)/36+(dy*dy)/12;
    let rune=false;
    if(e<1.0&&e>0.55){c=mix(c,trim,0.85);}
    if(dx*dx+dy*dy<5){c=[10,8,6];}
    if(Math.abs(dx)<=5&&dy===-5){c=mix(c,trim,0.6);}
    img.set(x,y,c[0],c[1],c[2]);
    // glowing runes: ring of the eye motif
    if(e<1.0&&e>0.7){gl.set(x,y,runeC[0],runeC[1],runeC[2]);}
    if(dx*dx+dy*dy<3){gl.set(x,y,255,255,255);}
  }
  // ---- eyes (white with dark pupil) : front face of small cubes begins ~ (1,209)
  const e0=hex(P.eye);
  for(let y=208;y<256;y++)for(let x=0;x<64;x++){
    img.set(x,y,e0[0],e0[1],e0[2]);gl.set(x,y,e0[0],e0[1],e0[2]);
  }
  for(const im of [img,gl]){ for(let yy=209;yy<=213;yy++)for(let xx=1;xx<=6;xx++){
    const cx=xx-3.5,cy=yy-211;
    if(cx*cx*0.9+cy*cy<1.6){im.set(xx,yy,P.pupil[0],P.pupil[1],P.pupil[2]);}
  } }
  // ---- glow zone
  const g0=hex(P.glow[0]),g1=hex(P.glow[1]);
  for(let y=208;y<256;y++)for(let x=64;x<128;x++){
    const t=fbm(x*0.3,y*0.3,seed+50,3);
    const c=mix(g0,g1,t);
    img.set(x,y,c[0],c[1],c[2]);gl.set(x,y,c[0],c[1],c[2]);
  }
  // ---- dark zone
  for(let y=208;y<256;y++)for(let x=128;x<192;x++){
    const n=fbm(x*0.4,y*0.4,seed+60,3);
    const c=mix([14,12,12],[40,34,32],n);
    img.set(x,y,c[0],c[1],c[2]);
  }
  // unused corner: fill with fur-like noise so stray UVs look fine
  for(let y=208;y<256;y++)for(let x=192;x<256;x++){const t=fbm(x*0.5,y*0.1,seed,3);const c=mix(c0,c1,t);img.set(x,y,c[0],c[1],c[2]);}
  // glow texture: black elsewhere (additive layer)
  for(let y=0;y<256;y++)for(let x=0;x<256;x++){const i=(y*256+x)*4;if(gl.d[i+3]===0){gl.d[i]=0;gl.d[i+1]=0;gl.d[i+2]=0;gl.d[i+3]=255;}}
  return [img,gl];
}

const PAL={
 b1:{fur:[0x625f58,0x84817a,0xa9a597],bone:[0x8a7a5a,0xd8cba6],plate:[0x3b3830,0x5a5548],trim:0xe0b84a,rune:0xffc040,eye:0xfff0c0,pupil:[20,10,5],glow:[0xff9a20,0xffe070]},
 b2:{fur:[0x7f8da0,0xbcc9d8,0xf0f6fb],bone:[0x9aa6bd,0xe8f0ff],plate:[0x1b2540,0x34456e],trim:0x8fe8ff,rune:0x66e8ff,eye:0xd8ffff,pupil:[10,30,60],glow:[0x3ad8ff,0xb8ffff]},
 b3:{fur:[0x4f4a38,0x77714f,0xa29c78],bone:[0x7a6c4c,0xcbbf98],plate:[0x4a4332,0x6e6548],trim:0xd9b45a,rune:0xff3320,eye:0xfffbe8,pupil:[10,5,5],glow:[0xff2010,0xffa030]},
 mn:{fur:[0x59635a,0x818b7c,0xaab5a4],bone:[0x9d9378,0xe6dec0],plate:[0x2a2a28,0x45453f],trim:0x9c8a4a,rune:0xffb03a,eye:0xff5a3a,pupil:[10,0,0],glow:[0xff8a1a,0xffd36a]}
};
for(const [n,seed,key] of [['boss_1',1,'b1'],['boss_2',2,'b2'],['boss_3',3,'b3'],['minion',4,'mn']]){
  const [a,g]=bodyTexture(PAL[key],seed);
  // minion: ragged dark stains on cloth + blood drips
  if(n==='minion'){for(let y=0;y<120;y++)for(let x=0;x<256;x++){const s=fbm(x*0.4,y*0.05,77,3);if(s>0.62-(y<30?0.15:0)){const t=(s-0.55)*3;const c=a.get(x,y);a.set(x,y,lerp(c[0],0x55,t),lerp(c[1],0x2a,t),lerp(c[2],0x2c,t));}}}
  a.save(OUT+'entity/'+n+'.png'); g.save(OUT+'entity/'+n+'_glow.png');
}

// ---------------- aura swirl (tileable 64x64)
{const im=new Img(64,64);const T=Math.PI*2/64;
 for(let y=0;y<64;y++)for(let x=0;x<64;x++){
  let v=Math.sin(T*(x*2+y))+Math.sin(T*(y*3-x))*0.8+Math.sin(T*(x*3+y*2+10))*0.6+Math.sin(T*(x+y*4))*0.5;
  v=(v+2.9)/5.8;v=Math.pow(Math.max(0,Math.min(1,v)),1.6);
  const c=Math.round(40+215*v);im.set(x,y,c,c,c);}
 im.save(OUT+'entity/boss_aura.png');}

// ---------------- magic circle sigil (256x256 RGBA, white)
{const N=256,C=128;const im=new Img(N,N);
 const dist=(px,py,x0,y0,x1,y1)=>{const dx=x1-x0,dy=y1-y0;let t=((px-x0)*dx+(py-y0)*dy)/(dx*dx+dy*dy);t=Math.max(0,Math.min(1,t));const qx=x0+t*dx,qy=y0+t*dy;return Math.hypot(px-qx,py-qy);};
 const lines=[];const addPoly=(r,n,step,rot)=>{for(let i=0;i<n;i++){const a0=rot+i*step*Math.PI*2/n,a1=rot+(i+1)*step*Math.PI*2/n;lines.push([C+Math.cos(a0)*r,C+Math.sin(a0)*r,C+Math.cos(a1)*r,C+Math.sin(a1)*r,2]);}};
 addPoly(92,6,2,-Math.PI/2);addPoly(92,6,2,Math.PI/2-Math.PI/3*0);addPoly(64,8,3,0);
 for(let i=0;i<72;i++){const a=i*Math.PI*2/72;const r0=104,r1=i%6===0?124:112;lines.push([C+Math.cos(a)*r0,C+Math.sin(a)*r0,C+Math.cos(a)*r1,C+Math.sin(a)*r1,i%6===0?2.5:1.2]);}
 for(let i=0;i<24;i++){const a=i*Math.PI*2/24+0.1;const r=114;for(let k=0;k<3;k++){const aa=a+k*0.025;const h=hash(i,k,5);lines.push([C+Math.cos(aa)*(r-3),C+Math.sin(aa)*(r-3),C+Math.cos(aa+(h-0.5)*0.04)*(r+3+h*2),C+Math.sin(aa+(h-0.5)*0.04)*(r+3+h*2),1.2]);}}
 const rings=[[126,2.5],[102,2],[96,1.2],[66,1.8],[40,2.2],[22,1.5]];
 for(let y=0;y<N;y++)for(let x=0;x<N;x++){
  let a=0;const r=Math.hypot(x-C,y-C);
  for(const [rr,w] of rings){a=Math.max(a,1-(Math.abs(r-rr)-w/2));}
  for(const l of lines){if(Math.abs(x-(l[0]+l[2])/2)>140)continue;a=Math.max(a,1-(dist(x,y,l[0],l[1],l[2],l[3])-l[4]/2));}
  // central eye
  const ex=(x-C)/20,ey=(y-C)/9;const e=ex*ex+ey*ey;a=Math.max(a,1-Math.abs(Math.sqrt(e)-1)*9);
  if(r<6)a=Math.max(a,1);
  a=Math.max(0,Math.min(1,a));
  // soft glow
  const glow=Math.max(0,1-Math.abs(r-126)/10)*0.12;
  a=Math.max(a,glow);
  im.set(x,y,255,255,255,Math.round(a*255));}
 im.save(OUT+'entity/sigil.png');}
console.log('entity textures done');
