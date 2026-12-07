const {Img,hash,fbm,lerp,mix,hex}=require('./lib.cjs');
const OUT=process.argv[2]+'/textures/';
const clamp=(v,a=0,b=1)=>Math.max(a,Math.min(b,v));

// ---------- swords: diagonal, hilt bottom-left -> tip top-right (32x32)
function sword(P,wings){
  const im=new Img(32,32);
  const dx=Math.SQRT1_2,dy=-Math.SQRT1_2; // along blade
  const ox=3.5,oy=28.5;
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){
    const px=x+0.5-ox,py=y+0.5-oy;
    const t=px*dx+py*dy, s=px*(-dy)+py*dx; // s: perpendicular
    let col=null;
    const bladeStart=8.5,bladeEnd=39;
    if(t>=bladeStart&&t<bladeEnd){
      const k=(t-bladeStart)/(bladeEnd-bladeStart);
      const hw=3.3*(1-Math.pow(k,1.6))+0.2;
      if(Math.abs(s)<=hw){
        const e=Math.abs(s)/hw;
        let c=mix(hex(P.bladeA),hex(P.bladeB),clamp(0.5+s/hw*0.5));
        if(e<0.18)c=hex(P.core);
        else if(e>0.82)c=hex(P.edge);
        // runes
        if(e<0.5&&((Math.floor(t)%6)===2))c=mix(c,hex(P.rune),0.7);
        col=c;
      }
    }
    // tip glint
    if(t>=bladeEnd&&t<bladeEnd+1.2&&Math.abs(s)<0.6)col=hex(P.core);
    // guard
    const gw=wings?8.5:6.5;
    if(t>=5.2&&t<8.5&&Math.abs(s)<=gw-(t-5.2)*(wings?0.0:0.6)){
      let c=mix(hex(P.guardA),hex(P.guardB),clamp((s+gw)/(gw*2)));
      if(t<6.0||Math.abs(s)>gw-1)c=mix(c,[0,0,0],0.35);
      col=c;
    }
    if(wings&&t>=8.5&&t<12.5&&Math.abs(s)>5.2&&Math.abs(s)<=9.5-(t-8.5)*0.5-(Math.abs(s)-5.2)*0.0&&Math.abs(s)<=5.2+ (12.5-t)*1.2)col=hex(P.guardA);
    // gem
    if(Math.hypot(t-6.8,s)<1.6)col=hex(P.gem);
    // grip
    if(t>=0.5&&t<5.2&&Math.abs(s)<=1.3){const c=hex(P.grip);col=mix(c,[0,0,0],(Math.floor(t*1.5)%2)*0.25);}
    // pommel
    if(Math.hypot(t+0.8,s)<2.2)col=mix(hex(P.gem),[255,255,255],0.2);
    if(col)im.set(x,y,col[0],col[1],col[2]);
  }
  // outline
  const out=new Img(32,32);out.d.set(im.d);
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){
    if(im.get(x,y)[3]>0)continue;
    let near=false;for(const [a,b] of [[1,0],[-1,0],[0,1],[0,-1]]){const xx=x+a,yy=y+b;if(xx>=0&&yy>=0&&xx<32&&yy<32&&im.get(xx,yy)[3]>0)near=true;}
    if(near){const c=hex(P.outline);out.set(x,y,c[0],c[1],c[2],255);}
  }
  // sparkles
  for(let i=0;i<9;i++){const x=Math.floor(hash(i,1,P.seed)*30)+1,y=Math.floor(hash(i,2,P.seed)*30)+1;if(out.get(x,y)[3]===0){const c=hex(P.spark);out.set(x,y,c[0],c[1],c[2],200);}}
  return out;
}
sword({seed:1,bladeA:0x2a1458,bladeB:0x5a2fa8,edge:0xc9a0ff,core:0xf3e8ff,rune:0x9ae8ff,guardA:0x34304a,guardB:0x6a6590,gem:0x7ad8ff,grip:0x1a1624,outline:0x0a0614,spark:0xb68cff},false).save(OUT+'item/judgment.png');
sword({seed:2,bladeA:0xd8c070,bladeB:0xfff4c8,edge:0xffffff,core:0x9fe4ff,rune:0x58c8ff,guardA:0xe8b840,guardB:0xfff0a0,gem:0x4ad0ff,grip:0x4a3220,outline:0x3a2408,spark:0xfff2a0},true).save(OUT+'item/chosen_sword.png');

// ---------- bow
function bow(pull,arrow){
  const im=new Img(32,32);
  const A=[27,4],B=[4,27];
  const pts=[];
  for(let i=0;i<=80;i++){const t=i/80;
    const cx=lerp(A[0],B[0],t),cy=lerp(A[1],B[1],t);
    const bulge=Math.sin(t*Math.PI)*12;
    pts.push([cx-bulge*Math.SQRT1_2,cy-bulge*Math.SQRT1_2,t]);}
  for(const [x,y,t] of pts){
    const w=1.9*(0.45+Math.sin(t*Math.PI)*0.75);
    for(let yy=-3;yy<=3;yy++)for(let xx=-3;xx<=3;xx++){
      if(Math.hypot(xx,yy)<=w){
        const c=mix(hex(0xd9a830),hex(0xfff6c8),clamp(0.5+(xx-yy)*0.18));
        im.set(Math.round(x+xx),Math.round(y+yy),c[0],c[1],c[2]);
      }}
  }
  // glow gem at grip
  const m=pts[40];im.set(Math.round(m[0]),Math.round(m[1]),90,220,255);im.set(Math.round(m[0])+1,Math.round(m[1]),160,240,255);
  // string
  const mid=[(A[0]+B[0])/2+pull*Math.SQRT1_2,(A[1]+B[1])/2+pull*Math.SQRT1_2];
  const line=(a,b)=>{const n=40;for(let i=0;i<=n;i++){const t=i/n;im.set(Math.round(lerp(a[0],b[0],t)),Math.round(lerp(a[1],b[1],t)),120,235,255);}};
  line([A[0],A[1]],mid);line(mid,[B[0],B[1]]);
  if(arrow){ // arrow from string mid toward bulge
    const dir=[-Math.SQRT1_2,-Math.SQRT1_2];
    for(let i=0;i<22;i++){const x=mid[0]+dir[0]*i,y=mid[1]+dir[1]*i;im.set(Math.round(x),Math.round(y),255,250,200);if(i>17){im.set(Math.round(x)+1,Math.round(y),255,255,255);}}
    im.set(Math.round(mid[0]+dir[0]*22),Math.round(mid[1]+dir[1]*22),255,255,255);
  }
  // outline
  const out=new Img(32,32);out.d.set(im.d);
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){if(im.get(x,y)[3]>0)continue;let n=false;for(const [a,b] of [[1,0],[-1,0],[0,1],[0,-1]]){const xx=x+a,yy=y+b;if(xx>=0&&yy>=0&&xx<32&&yy<32&&im.get(xx,yy)[3]>0)n=true;}if(n)out.set(x,y,58,36,8,255);}
  return out;
}
bow(0,false).save(OUT+'item/chosen_bow.png');
bow(0,true).save(OUT+'item/chosen_bow_pulling_0.png');
bow(4,true).save(OUT+'item/chosen_bow_pulling_1.png');
bow(7,true).save(OUT+'item/chosen_bow_pulling_2.png');

// ---------- armor icons
const rectm=(x0,y0,x1,y1)=>(x,y)=>x>=x0&&x<x1&&y>=y0&&y<y1;
const ell=(cx,cy,rx,ry)=>(x,y)=>((x-cx)/rx)**2+((y-cy)/ry)**2<=1;
const or=(...f)=>(x,y)=>f.some(g=>g(x,y));
const sub=(a,b)=>(x,y)=>a(x,y)&&!b(x,y);
function icon(mask,P,details){
  const im=new Img(32,32);
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){
    if(!mask(x,y))continue;
    let edge=false,inner=false;
    for(const [a,b] of [[1,0],[-1,0],[0,1],[0,-1]])if(!mask(x+a,y+b))edge=true;
    for(const [a,b] of [[2,0],[-2,0],[0,2],[0,-2]])if(!mask(x+a,y+b))inner=true;
    let c=mix(hex(P.light),hex(P.dark),clamp((x*0.5+y*0.8)/32*0.9-0.1+(hash(x,y,P.seed)-0.5)*0.15));
    if(inner&&!edge)c=hex(P.trim);
    if(edge)c=hex(P.outline);
    im.set(x,y,c[0],c[1],c[2]);
  }
  details(im);
  return im;
}
const SETS={
 hero:{seed:1,light:0xfff0b8,dark:0xb98a2a,trim:0xffd24a,outline:0x2a1a06,glow:0x4fd0ff,gem:0xff3a3a},
 future:{seed:2,light:0xe8f6ff,dark:0x4c6aa8,trim:0x62e6ff,outline:0x08142a,glow:0xb06aff,gem:0x62ffd8}};
const px=(im,x,y,c)=>{const h=hex(c);im.set(x,y,h[0],h[1],h[2]);};
for(const [name,P] of Object.entries(SETS)){
  const helmet=or(ell(16,14,10,10),rectm(6,14,26,27));
  const helmetM=(x,y)=>(helmet(x,y)&&!rectm(9,16,23,19)(x,y)&&!(y>=22&&x>=13&&x<19))||rectm(15,2,17,9)(x,y)||(x>=3&&x<7&&y>=8&&y<15-(7-x)*0.0&&(x+y)%1===0&&y>=8+(x-3)*0)||(x>=25&&x<29&&y>=8&&y<15);
  icon(helmetM,P,im=>{for(let x=10;x<22;x++)px(im,x,17,P.glow);px(im,16,5,P.gem);px(im,16,6,P.gem);}).save(OUT+`item/${name}_helmet.png`);
  const chest=or(rectm(7,8,25,29),rectm(2,6,10,15),rectm(22,6,30,15));
  icon(sub(chest,ell(16,6,5,4)),P,im=>{for(let y=14;y<20;y++)for(let x=14;x<18;x++)if(Math.hypot(x-15.5,y-16.5)<2.6)px(im,x,y,P.gem);for(let y=21;y<27;y++)px(im,16,y,P.glow);}).save(OUT+`item/${name}_chestplate.png`);
  const legs=or(rectm(7,3,25,12),rectm(7,12,15,29),rectm(17,12,25,29));
  icon(legs,P,im=>{px(im,15,6,P.gem);px(im,16,6,P.gem);for(let y=14;y<26;y++){px(im,11,y,P.glow);px(im,21,y,P.glow);}}).save(OUT+`item/${name}_leggings.png`);
  const boots=or(rectm(4,8,13,23),rectm(2,21,14,28),rectm(19,8,28,23),rectm(18,21,30,28));
  icon(boots,P,im=>{for(let x=3;x<13;x++){px(im,x,25,P.glow);}for(let x=19;x<29;x++)px(im,x,25,P.glow);}).save(OUT+`item/${name}_boots.png`);
}

// ---------- armor layers 64x32
function layer(P,two){
  const im=new Img(64,32);
  const l=hex(P.light),d=hex(P.dark),t=hex(P.trim),g=hex(P.glow);
  for(let y=0;y<32;y++)for(let x=0;x<64;x++){
    const n=fbm(x*0.35,y*0.35,P.seed,3);
    let c=mix(d,l,clamp(n*1.1+(8-(y%16))*0.012));
    const px8=x%8,py8=y%8;
    if(px8===0||py8===0)c=mix(c,[0,0,0],0.4);
    else if(px8===1||py8===1)c=mix(c,t,0.4);
    if((x+y*2)%24===0)c=g;
    im.set(x,y,c[0],c[1],c[2]);
  }
  if(!two){
    // visor + eyes on helmet front (8..16, 8..16)
    for(let x=8;x<16;x++){im.set(x,11,10,10,14);im.set(x,12,10,10,14);}
    im.set(9,11,g[0],g[1],g[2]);im.set(10,11,g[0],g[1],g[2]);im.set(13,11,g[0],g[1],g[2]);im.set(14,11,g[0],g[1],g[2]);
    // chest core on body front (20..28, 20..32)
    for(let y=22;y<27;y++)for(let x=22;x<26;x++)if(Math.hypot(x-23.5,y-24.5)<2.3)im.setc(x,y,P.gemc);
  }
  return im;
}
layer({seed:1,light:0xfff0b8,dark:0xa97a28,trim:0xffd24a,glow:0x4fd0ff,gemc:0xff3a3a},false).save(OUT+'models/armor/hero_layer_1.png');
layer({seed:1,light:0xfff0b8,dark:0xa97a28,trim:0xffd24a,glow:0x4fd0ff,gemc:0xff3a3a},true).save(OUT+'models/armor/hero_layer_2.png');
layer({seed:2,light:0xe8f6ff,dark:0x3a5698,trim:0x62e6ff,glow:0xb06aff,gemc:0x62ffd8},false).save(OUT+'models/armor/future_layer_1.png');
layer({seed:2,light:0xe8f6ff,dark:0x3a5698,trim:0x62e6ff,glow:0xb06aff,gemc:0x62ffd8},true).save(OUT+'models/armor/future_layer_2.png');
console.log('items done');
