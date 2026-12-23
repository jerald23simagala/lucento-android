// Writes Lumi.kt. Geometry, colors and poses come from lumi.js, so the app, the showcase and the exports stay the same picture.
const L=require('./lumi.js'),fs=require('fs');
const f=v=>{let s=String(+(+v).toFixed(4));return s+'f'};
const arr=P=>`floatArrayOf(${P.flat().map(f).join(', ')})`.replace(/((?:[^,]+,){14})/g,'$1\n    ');
const col=h=>`Color(0xFF${h.slice(1).toUpperCase()})`,cols=a=>`listOf(${a.map(col).join(', ')})`;
const cap=s=>s[0].toUpperCase()+s.slice(1);
const DOC={neutral:'Relaxed, open eyes. The everyday look.',happy:'Gently curved closed eyes. Something small went well.',curious:'A tilt and uneven eyes. Empty states, an invitation to start.',thinking:'Eyes up. Working something out.',concerned:'Softer eyes, dimmer, tip lowered. Supportive, never blame.',celebrating:'Joyful closed eyes, taller and brighter. Milestones only.',sleeping:'Closed eyes, settled and small. Nothing to do.',focused:'Level lids, upright and steady. Guided steps.',welcoming:'Wide open eyes, leaning in. First meeting.',loading:'Calm open eyes while light climbs the body in a slow pulse.'};
const N=['rot','lean','sx','sy','scale','y','tall','lum','flow','float','breath','pulse'];
const states=L.names.map(n=>{const p=L.pose(n);return `    /** ${DOC[n]} */\n    ${cap(n)}(\n        ${N.map(k=>f(p[k])).join(', ')},\n        ${p.L.map(f).join(', ')},\n        ${p.R.map(f).join(', ')},\n    ),`}).join('\n');
const pal=(n,T)=>`    ${n}(
        shell = ${cols(T.shell)},
        shellDim = ${cols(T.shellDim)},
        core = ${cols(T.core)},
        coreDim = ${cols(T.coreDim)},
        deep = ${col(T.deep[0])}, deepAlpha = ${f(T.deep[1])},
        ribbon = ${col(T.ribbon[0])}, ribbonAlpha = ${f(T.ribbon[1])},
        lift = ${col(T.lift[0])}, liftAlpha = ${f(T.lift[1])},
        band = ${col(T.band[0])}, bandAlpha = ${f(T.band[1])},
        ice = ${col(T.ice[0])}, iceAlpha = ${f(T.ice[1])},
        glow = ${col(T.glow)}, glowAlpha = ${f(T.glowA)},
        aura = ${col(T.auraC)}, auraAlpha = ${f(T.aura)}, shadowAlpha = ${f(T.shadow)},
        eye = ${col(T.eye)},
    ),`;
let t=fs.readFileSync('Lumi.kt.tpl','utf8');
const R={STATES:states,PALETTES:`    /** On light and ivory surfaces: saturated shell, soft shadow, no aura. */\n${pal('Light',L.THEMES.light)}\n\n    /** On dark surfaces: brighter shell, restrained aura, no shadow. */\n${pal('Dark',L.THEMES.dark)}\n\n    /** On blue cards, chat bubbles and photos of sky: an ice-blue shell, so the outline never sinks into the ground. */\n${pal('Blue',L.THEMES.blue)}`,SHELL:arr(L.SHELL),CORE:arr(L.CORE),DEEP:arr(L.VEIL),RIBBON:arr(L.RIBBON),LIFT:arr(L.GLINT)};
for(const k in R)t=t.replace(`/*${k}*/`,()=>R[k]);
fs.writeFileSync(process.argv[2]||'Lumi.kt',t);
