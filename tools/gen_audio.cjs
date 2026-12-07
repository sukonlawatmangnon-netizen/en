// Procedural boss themes -> WAV -> OGG (ffmpeg/libvorbis)
const fs=require('fs');const {execFileSync}=require('child_process');
const SR=32000;
const FF=process.env.FFMPEG;
const OUT=process.argv[2]+'/sounds/';fs.mkdirSync(OUT,{recursive:true});
const f=(n)=>440*Math.pow(2,(n-69)/12); // midi->hz
function rng(seed){let s=seed;return()=>{s=(s*1664525+1013904223)>>>0;return s/4294967296;};}

function render(dur,cfg){
  const N=Math.floor(SR*dur);const L=new Float32Array(N),R=new Float32Array(N);
  const r=rng(cfg.seed);
  const add=(i,v,pan=0.5)=>{if(i<0||i>=N)return;L[i]+=v*(1-pan)*1.4;R[i]+=v*pan*1.4;};
  // pad voice (additive, vibrato, slow attack)
  function pad(midi,t0,len,amp,harm,pan,vib=5.2,att=1.2,rel=1.5,det=0.003){
    const fr=f(midi);const s0=Math.floor(t0*SR),n=Math.floor((len+rel)*SR);
    for(let k=0;k<3;k++){
      const d=1+(k-1)*det,ph0=r()*6.28;
      for(let i=0;i<n;i++){
        const t=i/SR;let env=Math.min(1,t/att);if(t>len)env*=Math.max(0,1-(t-len)/rel);
        const v=Math.sin(vib*t*6.283+ph0)*0.004;let sum=0;
        for(let h=1;h<=harm;h++){sum+=Math.sin(6.283*fr*d*h*t*(1+v)+ph0*h)/Math.pow(h,1.15);}
        add(s0+i,sum*env*amp/3,pan);
      }}
  }
  // taiko / deep hit
  function hit(t0,amp,low=1,len=1.0){
    const s0=Math.floor(t0*SR),n=Math.floor(len*SR);let ph=0;
    for(let i=0;i<n;i++){const t=i/SR;const fr=(48+70*Math.exp(-t*14))*low;ph+=6.283*fr/SR;
      const env=Math.exp(-t*(4.5/len*1.3));const nz=(r()*2-1)*Math.exp(-t*30)*0.35;
      add(s0+i,(Math.sin(ph)*env+nz)*amp,0.5);}
  }
  function snare(t0,amp){const s0=Math.floor(t0*SR),n=Math.floor(0.25*SR);for(let i=0;i<n;i++){const t=i/SR;add(s0+i,(r()*2-1)*Math.exp(-t*18)*amp,0.4+r()*0.2);}}
  function bell(midi,t0,amp,dec=2.8){const fr=f(midi),s0=Math.floor(t0*SR),n=Math.floor(dec*2.2*SR);
    for(let i=0;i<n;i++){const t=i/SR;const e=Math.exp(-t/dec*2.2);
      const v=Math.sin(6.283*fr*t)+0.5*Math.sin(6.283*fr*2.76*t)*Math.exp(-t*2)+0.3*Math.sin(6.283*fr*5.4*t)*Math.exp(-t*4);
      add(s0+i,v*e*amp,0.3+0.4*((midi%3)/3));}}
  function swell(midi,t0,len,amp,sawN=10,cut=1){ // brass-like saw swell
    const fr=f(midi),s0=Math.floor(t0*SR),n=Math.floor(len*SR);
    for(let i=0;i<n;i++){const t=i/SR,x=t/len;const env=Math.pow(Math.sin(Math.PI*Math.min(1,x)),1.4);
      const hmax=Math.max(2,Math.floor(2+sawN*env*cut));let sum=0;
      for(let h=1;h<=hmax;h++)sum+=Math.sin(6.283*fr*h*t)/h;
      add(s0+i,sum*env*amp,0.5);}
  }
  function rumble(t0,len,amp){const s0=Math.floor(t0*SR),n=Math.floor(len*SR);let lp=0,lp2=0;for(let i=0;i<n;i++){const t=i/SR;const env=Math.min(1,t/2)*Math.min(1,(len-t)/2);lp+=(r()*2-1-lp)*0.012;lp2+=(lp-lp2)*0.05;add(s0+i,lp2*env*amp*8,0.5);}}
  cfg.build({add,pad,hit,snare,bell,swell,rumble,f,r,N,dur});
  // reverb (4 comb + 2 allpass-ish) on a wet copy
  const wetL=new Float32Array(N),wetR=new Float32Array(N);
  const combs=[[0.0297,0.78],[0.0371,0.76],[0.0411,0.74],[0.0437,0.72],[0.0531,0.70]];
  for(const [d,g] of combs){const dl=Math.floor(d*SR),dr=Math.floor(d*1.07*SR);for(let i=dr;i<N;i++){wetL[i]+=(L[i-dl]+wetL[i-dl]*g)*0.2;wetR[i]+=(R[i-dr]+wetR[i-dr]*g)*0.2;}}
  const mix=cfg.wet;let peak=0;
  for(let i=0;i<N;i++){L[i]=L[i]+wetL[i]*mix;R[i]=R[i]+wetR[i]*mix;peak=Math.max(peak,Math.abs(L[i]),Math.abs(R[i]));}
  // loop-friendly: wrap the reverb tail onto the start is skipped; short fades
  const fade=Math.floor(0.4*SR);
  const g=0.85/peak;
  const buf=Buffer.alloc(N*4);
  for(let i=0;i<N;i++){let e=1;if(i<fade)e=i/fade;if(i>N-fade)e=(N-i)/fade;
    buf.writeInt16LE(Math.max(-32767,Math.min(32767,Math.round(L[i]*g*e*32767))),i*4);
    buf.writeInt16LE(Math.max(-32767,Math.min(32767,Math.round(R[i]*g*e*32767))),i*4+2);}
  return buf;
}
function wav(path,buf){const h=Buffer.alloc(44);h.write('RIFF',0);h.writeUInt32LE(36+buf.length,4);h.write('WAVEfmt ',8);h.writeUInt32LE(16,16);h.writeUInt16LE(1,20);h.writeUInt16LE(2,22);h.writeUInt32LE(SR,24);h.writeUInt32LE(SR*4,28);h.writeUInt16LE(4,32);h.writeUInt16LE(16,34);h.write('data',36);h.writeUInt32LE(buf.length,40);fs.writeFileSync(path,Buffer.concat([h,buf]));}

// ---- chord progressions (midi roots), D minor
const PROG1=[[38,45,50,53],[34,41,46,50],[41,45,48,53],[36,43,48,52],[38,45,50,53],[34,41,46,50],[31,38,43,46],[33,40,45,49]];

const tracks={
 boss_theme_1:{dur:48,seed:11,wet:0.55,build:(m)=>{
   const beat=60/72;
   // marching drums
   for(let b=0;b*beat<m.dur-1;b++){const t=b*beat;m.hit(t,b%4===0?0.9:0.55,1,0.9);if(b%2===1)m.snare(t,0.12);if(b%4===3)m.hit(t+beat/2,0.35,1.2,0.5);}
   PROG1.forEach((ch,i)=>{const t0=i*6;ch.forEach((n,k)=>m.pad(n+(k>1?12:0),t0,6,0.12-k*0.012,6,0.3+k*0.13));m.pad(ch[0]-12,t0,6,0.22,3,0.5);});
   const mel=[62,65,69,67,65,64,62,60,62,65,69,72,70,69,67,65];
   mel.forEach((n,i)=>{m.bell(n+12,i*3+1.5,0.10,2.0);});
   m.rumble(0,m.dur,0.05);
 }},
 boss_theme_2:{dur:48,seed:22,wet:0.7,build:(m)=>{
   const beat=60/96;
   for(let b=0;b*beat<m.dur-1;b++){const t=b*beat;
     m.hit(t,b%4===0?1.0:0.5,0.9,0.7);if(b%4===2)m.hit(t,0.8,0.8,0.8);if(b%4===1||b%4===3)m.snare(t,0.14);
     const note=[38,38,41,38,45,38,41,36][b%8]-12+12; // low ostinato
     m.swell(note,t,beat*0.9,0.05,6,0.8);}
   PROG1.forEach((ch,i)=>{const t0=i*6;
     ch.forEach((n,k)=>m.pad(n+12+(k%2)*12,t0,6,0.10,9,0.2+k*0.18,5.5,1.4,1.6));
     m.swell(ch[0],t0,6,0.10,14,1);
     m.snare(t0,0.45);});
   for(let i=0;i<24;i++){const sc=[74,77,81,79,76,72,69,77];m.bell(sc[i%8]+((i>>3)*0),i*2+0.5,0.09,2.6);}
   m.rumble(0,m.dur,0.07);
 }},
 boss_theme_3:{dur:64,seed:33,wet:0.85,build:(m)=>{
   const beat=60/54;
   for(let b=0;b*beat<m.dur-1;b++){const t=b*beat;
     if(b%4===0){m.hit(t,1.15,0.7,2.4);m.hit(t+0.02,0.7,0.5,3.0);}
     else if(b%4===2){m.hit(t,0.85,0.8,1.6);}
     else m.hit(t,0.35,1.1,0.8);
     if(b%8===0)m.bell(50,t,0.28,5.5);
     if(b%8===4)m.bell(45,t,0.2,5.0);}
   // tremolo-ish pulse of fear
   for(let b=0;b*beat/2<m.dur-1;b++){m.swell(26,b*beat/2,beat*0.5,0.05,5,0.5);}
   const P3=[[26,33,38,41],[26,33,37,41],[22,29,34,38],[25,32,37,40],[26,33,38,41],[24,31,36,39],[22,29,34,38],[33,40,45,49]];
   P3.forEach((ch,i)=>{const t0=i*8;
     ch.forEach((n,k)=>{m.swell(n+(k>1?12:0),t0,8,0.17-k*0.02,16,1);m.pad(n+24+(k%2)*12,t0,8,0.09,10,0.15+k*0.2,5,2.2,2.2);});
     m.pad(ch[0],t0,8,0.4,3,0.5,3,1.5,2);});
   // choir stabs
   for(let i=0;i<8;i++){m.pad([62,65,69,70,67,65,62,57][i]+12,i*8+4,3.5,0.12,12,0.3+0.4*(i%2),5.5,0.5,1.8);}
   m.rumble(0,m.dur,0.14);
 }}
};
for(const [name,cfg] of Object.entries(tracks)){
  console.log('rendering',name);
  const buf=render(cfg.dur,cfg);
  const w='/tmp/'+name+'.wav';wav(w,buf);
  execFileSync(FF,['-y','-loglevel','error','-i',w,'-c:a','libvorbis','-q:a','3',OUT+name+'.ogg']);
}
console.log('audio done');
