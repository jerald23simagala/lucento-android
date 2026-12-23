/* Lumi engine. One character, drawn from code. Unit space: 200 x 200, y down.
   Everything is a function of (pose, time, theme), so web, SVG export and Kotlin give the same picture. */
(function(root){
const TAU=Math.PI*2, S=Math.sin, lerp=(a,b,k)=>a+(b-a)*k, clamp=(x,a,b)=>Math.min(b,Math.max(a,x)), smooth=x=>{x=clamp(x,0,1);return x*x*(3-2*x)};
// ---- geometry: M then cubic segments [c1x,c1y,c2x,c2y,x,y]
const SHELL=[[99,178],[63,178,36,154,36,119],[36,92,50,77,68,61],[85,46,90,30,107,17],[116,10.5,127.5,11,126.5,20],[125.6,28.5,118.5,34,122,45],[126,56,143,53,153,69],[162,83,165,99,165,117],[165,154,136,178,99,178]];
const CORE=[[100,164],[75,164,57,149,57,127],[57,108,69,98,80,87],[90,77,95,69,105,64],[111,61,116,65,117,73],[118,83,128,87,134,96],[141,106,144,115,144,127],[144,149,125,164,100,164]];
/* three tapered currents rising into the tip: light left, deep right, light lower right */
const VEIL=[[158,132],[161,106,150,84,133,73],[118,63,113,50,119,30],[121,24,119,20,115,24],[106,38,108,59,122,72],[140,88,150,104,146,134],[143,152,130,164,116,171],[140,168,156,152,158,132]];
const RIBBON=[[41,133],[36,106,50,86,66,71],[84,55,92,38,108,23],[112,19,116,19,113,25],[105,42,96,55,82,70],[66,87,53,104,54,132],[55,146,61,156,70,165],[53,158,43,147,41,133]];
const GLINT=[[88,172],[116,174,142,160,151,134],[153,128,156,130,155,136],[149,160,124,178,88,172]];
const THEMES={
 light:{auraC:'#5E8BFF',shell:['#7DAAFF','#4775FA','#2E58EA','#2143CB'],shellDim:['#8FA9E6','#5F7FD6','#4A69C6','#3A55AD'],deep:['#2443D6',.42],ribbon:['#9BDCFF',.52],lift:['#BFE4FF',.4],band:['#D8F3FF',.55],core:['#FFF6D0','#FFDD74','#FFC640','#FFB93F'],coreDim:['#FFE7B0','#FACB78','#F0B055','#E9A44E'],ice:['#C6E0FF',.66],glow:'#FFF8E6',glowA:.2,aura:0,shadow:.17,eye:'#17233F'},
 dark:{auraC:'#5E8BFF',shell:['#8DB8FF','#5585FF','#3A66F6','#2E52E0'],shellDim:['#8AA3DC','#5C79CB','#4662B8','#3951A3'],deep:['#2A49DA',.4],ribbon:['#B4E6FF',.5],lift:['#CBEAFF',.36],band:['#E2F6FF',.5],core:['#FFF7D8','#FFE084','#FFC94C','#FFBB4C'],coreDim:['#FBE2AC','#F2C473','#E6A954','#DD9D4C'],ice:['#CFE6FF',.62],glow:'#FFF8E8',glowA:.19,aura:.24,shadow:0,eye:'#141E38'},
 blue:{shell:['#E6F1FF','#C0DAFF','#9DC2FF','#88B2FF'],shellDim:['#DCE8FA','#BDD0F0','#A2BAE4','#8FAADB'],deep:['#7FA6F7',.42],ribbon:['#FFFFFF',.58],lift:['#FFFFFF',.5],band:['#FFFFFF',.5],core:['#FFF7D8','#FFE084','#FFC94C','#FFBB4C'],coreDim:['#F9E1B4','#F2C984','#E7B064','#DFA45A'],ice:['#FFFFFF',.42],glow:'#FFFAEE',glowA:.19,aura:.3,auraC:'#BBD5FF',shadow:0,eye:'#17233F'}};
const SHELL_AT=[0,.42,.78,1],CORE_AT=[0,.4,.78,1];
// ---- poses. eye = [upper lid, lower lid, dx, dy, tilt deg, half width]; lids are heights from the eye's centre line, up is negative
const O=[-11.4,11.4,0,0,0,8.2];
const POSES={
 neutral:{L:O,R:O},
 happy:{L:[-6.8,-4.6,0,3,0,8.8],R:[-6.8,-4.6,0,3,0,8.8],lum:1.04,rot:2},
 curious:{L:[-10,10,2,2.5,0,7.6],R:[-13.2,13.2,4,-5,0,9.2],rot:10,lean:3},
 thinking:{L:[-10.6,10,-5,-11,0,8],R:[-10.6,10,-5,-11,0,8],rot:-5,lean:-4,flow:.8},
 concerned:{L:[-8.8,9.6,1.5,1.5,-11,7.8],R:[-8.8,9.6,-1.5,1.5,11,7.8],lum:.7,sy:.96,sx:1.015,lean:7,tall:-9,flow:.6,float:.6},
 celebrating:{L:[-11.4,-8.8,-1,2,0,10.8],R:[-11.4,-8.8,1,2,0,10.8],lum:1.14,sx:1.035,sy:1.06,y:-8,flow:1.4},
 sleeping:{L:[3.6,5.4,0,6,0,8.6],R:[3.6,5.4,0,6,0,8.6],lum:.6,sy:.86,tall:-12,flow:.4,float:.35,breath:1.6},
 focused:{L:[-6.4,6.4,2.5,0,0,8.4],R:[-6.4,6.4,-2.5,0,0,8.4],flow:.6,float:.25,lean:-6,sy:1.015},
 welcoming:{L:[-12.6,12.6,-1,5,0,9.2],R:[-12.6,12.6,1,5,0,9.2],rot:-7,lean:-5,scale:1.07,lum:1.06},
 loading:{L:[-9,9,0,-4,0,7.8],R:[-9,9,0,-4,0,7.8],pulse:1,float:.4,flow:1.2}};
const BASE={rot:0,lean:0,sx:1,sy:1,scale:1,y:0,tall:0,lum:1,flow:1,float:1,breath:1,pulse:0};
const NUM=Object.keys(BASE);
const hexmix=(a,b,k)=>'#'+[1,3,5].map(i=>Math.round(lerp(parseInt(a.slice(i,i+2),16),parseInt(b.slice(i,i+2),16),k)).toString(16).padStart(2,'0')).join('');
const pose=n=>({...BASE,...POSES[n],L:POSES[n].L.slice(),R:POSES[n].R.slice()});
const mix=(a,b,k)=>{const o={};for(const n of NUM)o[n]=lerp(a[n],b[n],k);for(const e of['L','R'])o[e]=a[e].map((v,i)=>lerp(v,b[e][i],k));return o};
// ---- motion. Living deformation grows with height: the base is calm, the tip drifts.
function warp(p,ph,amp){return (x,y)=>{const h=clamp((178-y)/166,0,1),h2=h*h;
 const dx=p.lean*h2*1.6+amp*(h2*5.2*S(ph-h*2.4)+1.1*S(ph*.7+y*.05)), dy=amp*(1.6*h*S(ph*.8+x*.045)+h2*2.2*S(ph*.55+1))-p.tall*h2;
 return [101+(x+dx-101),y+dy]}}
const bend=(P,f)=>P.map((s,i)=>{const o=[];for(let j=0;j<s.length;j+=2)o.push(...f(s[j],s[j+1]));return o});
// blink: 0 open .. 1 shut. Uneven gaps, one double blink per cycle, so that it never reads as a timer.
const climbRate=p=>.13+.05*p.flow+.08*p.pulse; // body lengths a second. Add it up over time when poses change, or the band jumps
const BLINKS=[2.6,6.1,6.42,11.0,14.3],BLINK_LOOP=17;
function blink(t){t%=BLINK_LOOP;for(const b of BLINKS){const d=t-b;if(d>=0&&d<.2)return d<.08?smooth(d/.08):1-smooth((d-.08)/.12)}return 0}
// the core has no hard edge: a few stacked copies feather it without any blur
const FEATHER=[1.15,1.13,1.11,1.09,1.07,1.05,1.033,1.016];
/* frame -> list of drawing operations.
   o: {pose, t seconds, theme light|dark|blue, reveal 0..1, still, face, small, hop 0..1, gaze [x,y] -1..1} */
function frame(o){
 const hop=o.hop||0,gz=o.gaze||[0,0],p=gz[0]?{...o.pose,lean:o.pose.lean+5*gz[0]}:o.pose,T=THEMES[o.theme||'light'],t=o.t||0,r=o.reveal==null?1:o.reveal,A=o.still?.55:1;
 const ph=(o.still?1:t)*TAU/7; const flow=p.flow;
 const bre=o.still?0:S(t*TAU/3.8)*.011*p.breath, pul=o.still?0:p.pulse*S(t*TAU/2.4);
 const flo=o.still?0:S(t*TAU/4.6)*3.1*p.float, sway=o.still?0:S(t*TAU/6.3)*1.1*p.float;
 const body=smooth((r-.12)/.62), core=smooth(r/.5), eyes=smooth((r-.7)/.3);
 const f=warp(p,ph,A*(.55+.45*flow));
 const lum=clamp(p.lum+pul*.2+(o.still?0:S(t*TAU/3.8+.6)*.025),0,1.25);
const ops=[],dimK=clamp((1-lum)*1.9,0,1),ramp=(at,a,b,al)=>at.map((x,i)=>[x,hexmix(a[i],b[i],dimK),al]);
 const small=!!o.small; // under about 48 dp: bigger eyes, no hairline highlights
 const g={x:100,y:122,rot:p.rot+sway,sx:.94*(1-hop*.025)*p.scale*p.sx*(1-bre*.6+pul*.012)*lerp(.72,1,body),sy:.94*(1+hop*.045)*p.scale*p.sy*(1+bre+pul*.018)*lerp(.55,1,body),dy:3-hop*6+p.y+flo+(1-body)*10};
 if(T.shadow){const w=lerp(.55,1,body)*(1+(p.y+flo)*.02);ops.push({k:'ellipse',cx:100,cy:190,rx:40,ry:40,fill:{rad:[100,190,40],stops:[[0,'#17233F',T.shadow*body],[.5,'#17233F',T.shadow*.5*body],[1,'#17233F',0]]},g:{x:100,y:140,rot:0,sx:w,sy:w*.14,dy:0}})}
 if(T.aura)ops.push({k:'ellipse',cx:100,cy:112,rx:98,ry:98,fill:{rad:[100,112,98],stops:[[0,T.auraC,T.aura*body*lum],[.55,T.auraC,T.aura*.38*body*lum],[1,T.auraC,0]]},g});
const shell=bend(SHELL,f),amp=A*(.55+.45*flow);
 const cw=warp(p,ph+2.1,A*.8),cs=lerp(.2,1,core)*(1+pul*.05+(o.still?0:S(t*TAU/3.8+.3)*.014)+(clamp(p.lum,0,1.2)-1)*.1);
 const coreAt=z=>bend(CORE,(x,y)=>{const q=cw(x,y);return[101+(q[0]-101)*cs*z,128+(q[1]-128)*cs*z]});
 const a=body,clip=body>.02?shell:null;
 ops.push({k:'path',d:shell,fill:{rad:[94,124,112],stops:ramp(SHELL_AT,T.shell,T.shellDim,a)},g});
 if(!small){const deep=bend(VEIL,warp(p,ph*1.3+.7,amp*1.5)),rib=bend(RIBBON,warp(p,ph*.8+1.3,amp*1.7)),lift=bend(GLINT,warp(p,ph*1.6+2.2,amp*1.3));
  ops.push({k:'path',d:deep,clip:shell,fill:{lin:[118,22,136,170],stops:[[0,T.deep[0],T.deep[1]*.5*a],[.35,T.deep[0],T.deep[1]*a],[1,T.deep[0],0]]},g});
  ops.push({k:'stroke',d:deep,w:7,clip:shell,stroke:{lin:[118,22,136,170],stops:[[0,T.deep[0],T.deep[1]*.2*a],[.35,T.deep[0],T.deep[1]*.4*a],[1,T.deep[0],0]]},g});
  ops.push({k:'path',d:rib,clip:shell,fill:{lin:[112,20,56,166],stops:[[0,T.ribbon[0],T.ribbon[1]*a],[.5,T.ribbon[0],T.ribbon[1]*.7*a],[1,T.ribbon[0],0]]},g});
  for(const w of[4,9])ops.push({k:'stroke',d:rib,w,clip:shell,stroke:{lin:[112,20,56,166],stops:[[0,T.ribbon[0],T.ribbon[1]*.3*a],[.5,T.ribbon[0],T.ribbon[1]*.21*a],[1,T.ribbon[0],0]]},g});
  ops.push({k:'path',d:lift,clip:shell,fill:{lin:[90,170,156,130],stops:[[0,T.lift[0],0],[.55,T.lift[0],T.lift[1]*a],[1,T.lift[0],0]]},g});
  // a soft band of light climbs the shell: the plasma flow, and the loading signal
  const u=o.still?.62:(o.climb==null?t*climbRate(p):o.climb)%1,by=196-u*230,ba=T.band[1]*(.55+.45*p.pulse)*S(u*Math.PI)*a*clamp(lum,0,1);
  ops.push({k:'path',d:shell,clip:shell,fill:{lin:[88,by+34,112,by-34],stops:[[0,T.band[0],0],[.5,T.band[0],ba],[1,T.band[0],0]]},g});}
 const R=80*cs,li=core*lerp(.55,1,clamp(lum,0,1));
 ops.push({k:'ellipse',cx:103,cy:117,rx:R,ry:R,clip,fill:{rad:[103,117,R],stops:[[0,T.ice[0],T.ice[1]*li],[.52,T.ice[0],T.ice[1]*li],[.78,T.ice[0],T.ice[1]*.3*li],[1,T.ice[0],0]]},g});
 // light leaving the core: thin cream copies, never orange over blue
 for(const z of FEATHER)ops.push({k:'path',d:coreAt(z),clip,fill:{solid:[hexmix(T.glow,'#E9DCD0',dimK),T.glowA*core*lerp(.72,1,clamp(lum,0,1))]},g});
 const c1=coreAt(1);ops.push({k:'path',d:c1,fill:{rad:[99,126,72],stops:ramp(CORE_AT,T.core,T.coreDim,core)},g});
 if(lum>1)ops.push({k:'path',d:c1,fill:{rad:[98,128,52],stops:[[0,'#FFFBEA',clamp((lum-1)*2.4,0,.55)],[1,'#FFFBEA',0]]},g});
 if(o.face!==false&&eyes>0){const bl=o.still?0:blink(t+(o.seed||0));
  for(const s of[-1,1]){const e=s<0?p.L:p.R,op=clamp((e[1]-e[0]-3)/11,0,1),b=Math.max(bl*op,1-eyes),
   z=small?1.24:1,up=z*lerp(e[0],1.2,b*(op>0?1:0)),lo=z*lerp(e[1],3.4,b*(op>0?1:0)),w=z*e[5]*lerp(1,1.08,b);
   const c=f(101+s*(small?18.5:17.5)+e[2]+gz[0]*5,124+e[3]+gz[1]*7);
   ops.push({k:'eye',cx:c[0],cy:c[1],w,up,lo,sw:z*(small?1.12:1)*lerp(4.8,2.6,clamp((lo-up-2)/8,0,1)),tilt:e[4],fill:T.eye,alpha:smooth(eyes*2),hi:clamp((lo-up-8*z)/(4*z),0,1)*(1-b),g});}}
 return ops}
// eye outline: two cubic lids between rounded corners
const eyePath=e=>[[-e.w,(e.up+e.lo)*.0],[-e.w,e.up*1.333,e.w,e.up*1.333,e.w,0],[e.w,e.lo*1.333,-e.w,e.lo*1.333,-e.w,0]];
const rgba=(h,a)=>`rgba(${parseInt(h.slice(1,3),16)},${parseInt(h.slice(3,5),16)},${parseInt(h.slice(5,7),16)},${+a.toFixed(4)})`;
function draw(ctx,size,o){
 const k=size/200;ctx.save();ctx.scale(k,k);
 const tr=(P)=>{ctx.beginPath();ctx.moveTo(P[0][0],P[0][1]);for(let i=1;i<P.length;i++)ctx.bezierCurveTo(...P[i]);ctx.closePath()};
 const paint=f=>{if(f.solid)return rgba(...f.solid);const g=f.rad?ctx.createRadialGradient(f.rad[0],f.rad[1],0,f.rad[0],f.rad[1],Math.max(.01,f.rad[2])):ctx.createLinearGradient(...f.lin);for(const s of f.stops)g.addColorStop(s[0],rgba(s[1],s[2]));return g};
 for(const q of frame(o)){ctx.save();
  if(q.g){const g=q.g;ctx.translate(g.x,g.y+g.dy+0);ctx.translate(0,50);ctx.rotate(g.rot*Math.PI/180);ctx.scale(g.sx,g.sy);ctx.translate(-g.x,-g.y-50)}
  if(q.clip){tr(q.clip);ctx.clip()}
  if(q.k==='path'){tr(q.d);ctx.fillStyle=paint(q.fill);ctx.fill()}
  else if(q.k==='stroke'){tr(q.d);ctx.lineWidth=q.w;ctx.strokeStyle=paint(q.stroke);ctx.stroke()}
  else if(q.k==='ellipse'){ctx.beginPath();ctx.ellipse(q.cx,q.cy,q.rx,q.ry,0,0,TAU);ctx.fillStyle=paint(q.fill);ctx.fill()}
  else if(q.k==='eye'){ctx.globalAlpha=q.alpha;ctx.translate(q.cx,q.cy);ctx.rotate(q.tilt*Math.PI/180);tr(eyePath(q));ctx.fillStyle=ctx.strokeStyle=q.fill;ctx.lineJoin='round';ctx.lineWidth=q.sw;ctx.fill();ctx.stroke();
   if(q.hi>.02){ctx.globalAlpha=q.alpha*q.hi*.92;ctx.beginPath();ctx.arc(-q.w*.26,q.up*.4,q.w*.27,0,TAU);ctx.fillStyle='#fff';ctx.fill()}}
  ctx.restore()}
 ctx.restore()}
let uid=0;
function svg(o,size=512){const n=v=>+v.toFixed(2),P=P=>'M'+P[0].map(n).join(' ')+P.slice(1).map(s=>'C'+s.map(n).join(' ')).join('')+'Z';let defs='',body='';const cl={};
 const paint=f=>{if(f.solid)return[f.solid[0],f.solid[1]];const id='l'+(++uid);const st=f.stops.map(s=>`<stop offset="${s[0]}" stop-color="${s[1]}" stop-opacity="${n(s[2])}"/>`).join('');defs+=f.rad?`<radialGradient id="${id}" gradientUnits="userSpaceOnUse" cx="${n(f.rad[0])}" cy="${n(f.rad[1])}" r="${n(f.rad[2])}">${st}</radialGradient>`:`<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${f.lin[0]}" y1="${f.lin[1]}" x2="${f.lin[2]}" y2="${f.lin[3]}">${st}</linearGradient>`;return[`url(#${id})`,1]};
 let cur=null;
 for(const q of frame(o)){const G=q.g?`translate(${n(q.g.x)} ${n(q.g.y+q.g.dy+50)}) rotate(${n(q.g.rot)}) scale(${n(q.g.sx*1000)/1000} ${n(q.g.sy*1000)/1000}) translate(${-q.g.x} ${-q.g.y-50})`:'';
  let c='';if(q.clip){const d=P(q.clip);if(!cl[d]){cl[d]='l'+(++uid);defs+=`<clipPath id="${cl[d]}"><path d="${d}"/></clipPath>`}c=` clip-path="url(#${cl[d]})"`}
  let e='';if(q.k==='path'){const[a,b]=paint(q.fill);e=`<path d="${P(q.d)}" fill="${a}"${b<1?` fill-opacity="${n(b)}"`:''}${c}/>`}
  if(q.k==='stroke')e=`<path d="${P(q.d)}" fill="none" stroke="${paint(q.stroke)[0]}" stroke-width="${q.w}"${c}/>`;
  if(q.k==='ellipse')e=`<ellipse cx="${n(q.cx)}" cy="${n(q.cy)}" rx="${n(q.rx)}" ry="${n(q.ry)}" fill="${paint(q.fill)[0]}"${c}/>`;
  if(q.k==='eye')e=`<g id="eye-${q.cx<101?'left':'right'}${o.idp||''}" transform="translate(${n(q.cx)} ${n(q.cy)}) rotate(${q.tilt})"><path d="${P(eyePath(q))}" fill="${q.fill}" stroke="${q.fill}" stroke-width="${n(q.sw)}" stroke-linejoin="round"/>${q.hi>.02?`<circle cx="${n(-q.w*.26)}" cy="${n(q.up*.4)}" r="${n(q.w*.27)}" fill="#fff" fill-opacity="${n(q.hi*.92)}"/>`:''}</g>`;
  if(G!==cur){if(cur!==null)body+='</g>';body+=`<g${G?` transform="${G}"`:''}>`;cur=G}body+=e}
 return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 200 200"><defs>${defs}</defs>${body}</g></svg>\n`}
root.Lumi={SHELL,CORE,VEIL,RIBBON,GLINT,climbRate,THEMES,POSES,pose,mix,frame,draw,svg,blink,names:Object.keys(POSES)};
if(typeof module!=='undefined')module.exports=root.Lumi;
})(typeof window!=='undefined'?window:globalThis);
