"""Builds the Eclipse sound demo page: one self-contained HTML file (sounds and art inlined).

    python3 demo_page.py out_dir [ingame_recording.ogg]
"""

import base64
import json
import os
import sys

import build

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(build.ASSETS, "textures", "gui")
OUT = os.path.abspath(sys.argv[1])
REC = sys.argv[2] if len(sys.argv) > 2 else None


def b64(path):
    with open(path, "rb") as f:
        return base64.b64encode(f.read()).decode()


report = json.load(open(os.path.join(HERE, "REPORT.json")))
sounds = {n: b64(os.path.join(build.GAME, n + ".ogg")) for n in report}
for f in sorted(os.listdir(os.path.join(OUT, "directions"))):
    sounds["dir_" + f[:-4]] = b64(os.path.join(OUT, "directions", f))
if REC:
    sounds["ingame"] = b64(REC)
meta = {n: dict(art=m["artistic"], event=m["event"], ms=m["duration_ms"], lufs=m["lufs_m_max"], peak=m["peak_dbfs"])
        for n, m in report.items()}
art = {k: "data:image/png;base64," + b64(os.path.join(TEX, p)) for k, p in
       {"base": "wheel/base.png", "center": "wheel/center.png", "moon": "wheel/moon.png",
        "sparkle": "editor/sparkle.png"}.items()}
icons = {e: "data:image/png;base64," + b64(os.path.join(TEX, "emotes", e + ".png"))
         for e in ["dance", "clap", "no", "cheer", "lie", "sit", "yes", "wave"]}

MAIN = ["wheel_open", "center_hover", "emote_use", "wheel_close", "editor_open", "editor_pickup", "editor_drop",
        "editor_remove", "editor_invalid", "editor_cancel", "editor_save"]
DIRS = [("wheel_open", "Awakening of the Eclipse"), ("wheel_close", "Fading Moon"), ("emote_use", "Wish Granted"),
        ("editor_open", "Celestial Archive"), ("editor_save", "Blessing of the Journey")]

html = r"""<!DOCTYPE html>
<html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>ReMoticons · Eclipse · Sons da interface</title>
<style>
:root{--navy:#0b1230;--navy2:#141d46;--gold:#d8b45a;--gold2:#f3dd9b;--marble:#f4efe6;--ink:#1b2245;--muted:#8d93b5}
*{box-sizing:border-box}body{margin:0;font-family:Georgia,'Times New Roman',serif;color:var(--marble);
background:radial-gradient(1200px 600px at 50% -10%,#24306b 0%,var(--navy) 55%,#060a1c 100%);min-height:100vh}
body:before{content:"";position:fixed;inset:0;pointer-events:none;background-image:
radial-gradient(1px 1px at 12% 20%,#fff8 50%,transparent),radial-gradient(1px 1px at 72% 12%,#ffe9a888 50%,transparent),
radial-gradient(1.5px 1.5px at 40% 70%,#fff6 50%,transparent),radial-gradient(1px 1px at 88% 60%,#fff7 50%,transparent),
radial-gradient(1px 1px at 25% 85%,#ffe9a877 50%,transparent),radial-gradient(1px 1px at 60% 40%,#fff5 50%,transparent)}
header{text-align:center;padding:28px 16px 6px}header img{width:34px;vertical-align:middle;filter:drop-shadow(0 0 6px #f3dd9b88)}
h1{font-weight:normal;letter-spacing:.08em;color:var(--gold2);margin:6px 0 2px;font-size:28px}
.sub{color:var(--muted);font-style:italic;margin:0}
main{max-width:1040px;margin:0 auto;padding:10px 14px 60px}
section{margin:22px 0;padding:18px;border:1px solid #d8b45a66;border-radius:14px;background:linear-gradient(180deg,#141d46cc,#0b1230cc);
box-shadow:inset 0 0 0 1px #0006,0 8px 30px #0008}
h2{font-weight:normal;color:var(--gold2);margin:0 0 4px;font-size:20px;letter-spacing:.04em}
h2:before{content:"\2726  ";color:var(--gold)}
.note{color:var(--muted);font-size:14px;margin:0 0 12px}
.bar{display:flex;gap:14px;align-items:center;flex-wrap:wrap}
button,.btn{font:inherit;cursor:pointer;border-radius:10px;border:1px solid var(--gold);padding:8px 14px;
background:linear-gradient(180deg,#fbf7ef,#e6dccb);color:var(--ink);box-shadow:0 2px 0 #9c7222,0 0 0 1px #0003}
button.dark{background:linear-gradient(180deg,#1f2a5e,#121a40);color:var(--gold2)}
button:active{transform:translateY(1px);box-shadow:0 1px 0 #9c7222}
button.playing{outline:2px solid var(--gold2);box-shadow:0 0 14px #f3dd9b88}
input[type=range]{accent-color:var(--gold);width:180px}
.cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:12px}
.card{background:linear-gradient(180deg,#fbf7ef,#ece3d3);color:var(--ink);border-radius:12px;padding:12px;border:1px solid var(--gold);
position:relative}
.card .art{font-size:17px;color:#2a2f63}.card .tech{font-family:ui-monospace,Menlo,monospace;font-size:12px;color:#6b5a2a}
.card .ev{font-size:13px;color:#4a4f70;margin:6px 0 10px;min-height:34px}.card .meta{font-size:12px;color:#7a6f55}
.card button{position:absolute;right:10px;bottom:10px;padding:6px 12px}
.wheelwrap{display:flex;gap:22px;flex-wrap:wrap;align-items:center;justify-content:center}
#wheel{position:relative;width:340px;height:340px;touch-action:none;user-select:none}
#wheel img.base{position:absolute;inset:0;width:100%;height:100%}
#wheel img.center{position:absolute;left:50%;top:50%;width:132px;height:132px;transform:translate(-50%,-50%)}
#wheel .icon{position:absolute;width:40px;height:40px;transform:translate(-50%,-50%);filter:brightness(0) saturate(100%) invert(83%) sepia(30%) saturate(700%) hue-rotate(5deg);opacity:.85;transition:transform .12s}
#wheel .icon.on{transform:translate(-50%,-50%) scale(1.25);opacity:1;filter:drop-shadow(0 0 6px #f3dd9b)}
#hl{position:absolute;inset:0;pointer-events:none}
table{border-collapse:collapse;width:100%}td,th{padding:7px 6px;border-bottom:1px solid #d8b45a33;text-align:left}
th{color:var(--gold2);font-weight:normal}td button{padding:5px 10px;font-size:14px}
.pill{display:inline-block;padding:2px 8px;border-radius:999px;border:1px solid #d8b45a88;color:var(--gold2);font-size:12px;margin-left:6px}
.log{font-family:ui-monospace,Menlo,monospace;font-size:12px;color:var(--muted);height:120px;overflow:auto;background:#0006;border-radius:8px;padding:8px;margin-top:10px}
footer{color:var(--muted);text-align:center;font-size:13px;padding:20px}
</style></head><body>
<header><img src="%%MOON%%" alt=""> <h1>ReMoticons · Eclipse</h1>
<p class="sub">Sons da interface: um antigo artefato celestial nas mãos de um aventureiro</p></header>
<main>
<section><div class="bar"><button id="start" class="dark">✦ Ativar o som</button>
<label>Volume <input id="vol" type="range" min="0" max="1" step="0.01" value="0.8"></label>
<span class="note" style="margin:0">Os arquivos são os mesmos do mod (OGG, mono, 44,1 kHz), tocados no volume com que foram masterizados.</span></div></section>

<section><h2>Experiência completa</h2>
<p class="note">A mesma sequência que rodei no cliente do Minecraft: abrir a roda, passar rápido pelas oito fatias, usar um emote,
abrir de novo, ir ao editor, arrastar emotes, uma ação inválida, remover, salvar, fechar a roda e cancelar o editor.</p>
<div class="bar"><button id="scenario">▶ Tocar a sequência (aqui na página)</button>%%REC%%</div>
<div class="log" id="log"></div></section>

<section><h2>Roda: hover rápido</h2>
<p class="note">Passe o mouse ou o dedo pela roda. Cada fatia tem sua nota (Ré pentatônico em volta do círculo) e dois toques que se
alternam; o código espera 55 ms entre dois hovers, toca a fatia onde o cursor parou e deixa no máximo 3 soando. O sol do centro tem
o seu próprio som.</p>
<div class="wheelwrap"><div id="wheel"><img class="base" src="%%BASE%%" alt=""><canvas id="hl" width="680" height="680"></canvas>
<img class="center" src="%%CENTER%%" alt="">%%ICONS%%</div>
<div><button id="sweep">↻ Varredura rápida (8 fatias em 0,4 s)</button><br><br><button id="sweep2">↻ Varredura lenta</button>
<p class="note" style="max-width:300px;margin-top:14px">Toques isolados de cada fatia:</p><div id="takes"></div></div></div></section>

<section><h2>Os efeitos</h2><p class="note">Nome artístico, arquivo, quando toca, duração e loudness (máximo momentâneo).</p>
<div class="cards" id="cards"></div></section>

<section><h2>Editor: variações de hover</h2>
<p class="note">Cinco toques de celesta; o mod sorteia um diferente do anterior.</p>
<div class="bar" id="eh"></div></section>

<section><h2>As três direções estudadas</h2>
<p class="note">A Celestial (cristal, glockenspiel, poeira de estrela) · B Jornada do aventureiro (harpa, celesta, sinos de vento) ·
C Eclipse arcano (tigela, metal dourado, cor lídia, espaço maior) · F a versão final, que junta a base de harpa de B, o motivo de cristal
de A e o metal dourado e o ar de C. Só a F está no mod.</p>
<table><thead><tr><th>Efeito</th><th>A</th><th>B</th><th>C</th><th>Final</th></tr></thead><tbody id="dirs"></tbody></table></section>
</main>
<footer>Todos os sons foram sintetizados em código (art/sfx/eclipse), sem samples nem bibliotecas de terceiros.</footer>
<script>
const DATA=%%SOUNDS%%;const META=%%META%%;const MAIN=%%MAIN%%;const DIRS=%%DIRS%%;
const SLOT_NOTES=["Ré6","Mi6","Fá#6","Lá6","Si6","Lá6","Fá#6","Mi6"];
let ctx=null,out=null;const buf={};
function b2a(b){const s=atob(b),a=new Uint8Array(s.length);for(let i=0;i<s.length;i++)a[i]=s.charCodeAt(i);return a.buffer}
async function init(){if(ctx)return;ctx=new (window.AudioContext||window.webkitAudioContext)();out=ctx.createGain();
out.gain.value=+document.getElementById('vol').value;out.connect(ctx.destination);
await Promise.all(Object.keys(DATA).map(async k=>{buf[k]=await ctx.decodeAudioData(b2a(DATA[k]))}));
document.getElementById('start').textContent='✦ Som ativo'}
document.getElementById('start').onclick=init;
document.getElementById('vol').oninput=e=>{if(out)out.gain.value=+e.target.value};
function play(k,when){if(!ctx||!buf[k])return null;const s=ctx.createBufferSource();s.buffer=buf[k];s.connect(out);
s.start(when||ctx.currentTime);return s}
async function tap(k,btn){await init();const s=play(k);if(btn&&s){btn.classList.add('playing');s.onended=()=>btn.classList.remove('playing')}}
// --- the same hover rules as client/Sfx.java ---
const GAP=55,VOICES=3;let last=-1e9,pending=-1,take=[0,1,0,1,1,0,1,0],voices=[];
function ring(slot,t){pending=-1;last=t;take[slot]^=1;const s=play('wheel_hover_'+slot+'_'+'ab'[take[slot]]);
if(s){voices.push(s);while(voices.length>VOICES){try{voices.shift().stop()}catch(e){}}}}
function hover(slot){const t=performance.now();if(t-last<GAP){pending=slot;return}ring(slot,t)}
let cur=-2;setInterval(()=>{if(pending>=0&&pending===cur&&performance.now()-last>=GAP)ring(pending,performance.now());
else if(pending>=0&&pending!==cur)pending=-1},16);
const W=document.getElementById('wheel'),HL=document.getElementById('hl').getContext('2d');
function draw(s){HL.clearRect(0,0,680,680);if(s<0)return;HL.save();HL.translate(340,340);HL.rotate(-Math.PI/2+(s-0.5)*Math.PI/4);
HL.beginPath();HL.arc(0,0,320,0,Math.PI/4);HL.arc(0,0,136,Math.PI/4,0,true);HL.closePath();
const g=HL.createRadialGradient(0,0,130,0,0,320);g.addColorStop(0,'#f3dd9b00');g.addColorStop(1,'#f3dd9b55');HL.fillStyle=g;HL.fill();HL.restore()}
function slotAt(x,y){const r=Math.hypot(x,y);if(r<0.2*340)return -1;if(r>0.5*340)return -2;let a=Math.atan2(x,-y);if(a<0)a+=2*Math.PI;
return Math.floor((a+Math.PI/8)/(Math.PI/4))%8}
function move(cx,cy){const b=W.getBoundingClientRect();const s=slotAt(cx-b.left-b.width/2,cy-b.top-b.height/2);
if(s!==cur){cur=s;draw(s);document.querySelectorAll('#wheel .icon').forEach((e,i)=>e.classList.toggle('on',i===s));
if(s>=0)hover(s);else if(s===-1)play('center_hover')}}
W.addEventListener('pointermove',e=>{if(ctx)move(e.clientX,e.clientY)});W.addEventListener('pointerdown',async e=>{await init();move(e.clientX,e.clientY)});
W.addEventListener('pointerleave',()=>{cur=-2;draw(-1)});
async function sweep(ms){await init();const b=W.getBoundingClientRect();for(let i=0;i<=8;i++){setTimeout(()=>{const a=(i%8)*Math.PI/4;
move(b.left+b.width/2+Math.sin(a)*120,b.top+b.height/2-Math.cos(a)*120)},i*ms)}setTimeout(()=>{cur=-2;draw(-1)},9*ms+400)}
document.getElementById('sweep').onclick=()=>sweep(50);document.getElementById('sweep2').onclick=()=>sweep(260);
const T=document.getElementById('takes');for(let s=0;s<8;s++){const d=document.createElement('div');d.style.margin='4px 0';
d.innerHTML='<span style="display:inline-block;width:110px">Fatia '+s+' · '+SLOT_NOTES[s]+'</span>';
for(const t of 'ab'){const bt=document.createElement('button');bt.textContent=t.toUpperCase();bt.style.padding='3px 10px';bt.style.marginRight='6px';
bt.onclick=()=>tap('wheel_hover_'+s+'_'+t,bt);d.appendChild(bt)}T.appendChild(d)}
const C=document.getElementById('cards');for(const k of MAIN){const m=META[k];const c=document.createElement('div');c.className='card';
c.innerHTML='<div class="art">'+m.art+'</div><div class="tech">'+k+'.ogg</div><div class="ev">'+m.event+'</div><div class="meta">'+
Math.round(m.ms)+' ms · '+m.lufs.toFixed(1)+' LUFS</div>';const bt=document.createElement('button');bt.textContent='▶';bt.onclick=()=>tap(k,bt);
c.appendChild(bt);C.appendChild(c)}
{const c=document.createElement('div');c.className='card';const m=META['wheel_hover_0_a'];c.innerHTML='<div class="art">Starlight</div><div class="tech">wheel_hover_0..7_a|b.ogg</div><div class="ev">o cursor entra numa fatia (16 toques)</div><div class="meta">'+Math.round(m.ms)+' ms · '+m.lufs.toFixed(1)+' LUFS</div>';
const bt=document.createElement('button');bt.textContent='▶';bt.onclick=()=>tap('wheel_hover_'+Math.floor(Math.random()*8)+'_'+'ab'[Math.random()*2|0],bt);c.appendChild(bt);C.appendChild(c)}
{const c=document.createElement('div');c.className='card';const m=META['editor_hover_0'];c.innerHTML='<div class="art">Tiny Constellation</div><div class="tech">editor_hover_0..4.ogg</div><div class="ev">o mouse passa num cartão ou botão (5 toques)</div><div class="meta">'+Math.round(m.ms)+' ms · '+m.lufs.toFixed(1)+' LUFS</div>';
const bt=document.createElement('button');bt.textContent='▶';bt.onclick=()=>ehover(bt);c.appendChild(bt);C.appendChild(c)}
let lastEH=-1;function ehover(btn){let v=Math.floor(Math.random()*4);if(lastEH>=0&&v>=lastEH)v++;lastEH=v;tap('editor_hover_'+v,btn)}
const EH=document.getElementById('eh');for(let v=0;v<5;v++){const bt=document.createElement('button');bt.textContent='Toque '+(v+1);bt.onclick=()=>tap('editor_hover_'+v,bt);EH.appendChild(bt)}
{const bt=document.createElement('button');bt.className='dark';bt.textContent='Passar por 6 cartões';bt.onclick=async()=>{await init();for(let i=0;i<6;i++)setTimeout(()=>ehover(),i*140)};EH.appendChild(bt)}
const D=document.getElementById('dirs');for(const [k,n] of DIRS){const tr=document.createElement('tr');tr.innerHTML='<td>'+n+'<span class="pill">'+k+'</span></td>';
for(const d of 'ABCF'){const td=document.createElement('td');const bt=document.createElement('button');bt.textContent=d==='F'?'▶ final':'▶ '+d;
if(d==='F')bt.className='dark';bt.onclick=()=>tap('dir_'+k+'_'+d,bt);td.appendChild(bt);tr.appendChild(td)}D.appendChild(tr)}
// the session of the in-game test, with the same hover rules simulated frame by frame
const SCRIPT=[[0,'open'],[1.78,'use'],[2.57,'open'],[3.17,'h5'],[3.78,'center'],[4.49,'editor_open'],[4.64,'eh'],[4.78,'eh'],[4.92,'eh'],
[5.19,'eh'],[5.37,'editor_pickup'],[5.98,'editor_drop'],[6.18,'eh'],[6.38,'editor_pickup'],[6.97,'editor_drop'],[7.17,'editor_pickup'],
[7.37,'editor_invalid'],[7.97,'editor_remove'],[8.49,'eh'],[9.09,'editor_save'],[10.08,'open'],[10.77,'wheel_close'],[11.38,'open'],
[12.08,'editor_open'],[12.82,'editor_cancel']];
const NAMES={open:'abrir a roda',use:'usar emote',h5:'hover fatia 5',center:'hover no sol',editor_open:'abrir o editor',eh:'hover num cartão',
editor_pickup:'pegar emote',editor_drop:'encaixar',editor_invalid:'ação inválida',editor_remove:'remover da roda',editor_save:'salvar',
wheel_close:'fechar a roda',editor_cancel:'cancelar o editor'};
document.getElementById('scenario').onclick=async()=>{await init();const L=document.getElementById('log');L.textContent='';const t0=ctx.currentTime+0.15;
const ev=[];let lastH=-1e9,pend=-1,tk=[0,1,0,1,1,0,1,0],lastE=-1;
for(let f=0;f<1000;f++){const t=f*0.016;if(t>1.0)break;let slot=t<0.14?-1:(t<0.97?Math.floor((t-0.14)/0.045)%8:2);
if(f===0||slot!==ev.cur){ev.cur=slot;if(slot>=0){if((t-lastH)*1000<GAP)pend=slot;else{lastH=t;tk[slot]^=1;ev.push([t,'wheel_hover_'+slot+'_'+'ab'[tk[slot]],'hover fatia '+slot])}}}
if(pend>=0&&pend===slot&&(t-lastH)*1000>=GAP){lastH=t;tk[pend]^=1;ev.push([t,'wheel_hover_'+pend+'_'+'ab'[tk[pend]],'hover fatia '+pend+' (esperou)']);pend=-1}}
for(const [t,k] of SCRIPT){let n=k;if(k==='open')n='wheel_open';else if(k==='use')n='emote_use';else if(k==='center')n='center_hover';
else if(k==='h5'){n='wheel_hover_5_a'}else if(k==='eh'){let v=Math.floor(Math.random()*4);if(lastE>=0&&v>=lastE)v++;lastE=v;n='editor_hover_'+v}
ev.push([t,n,NAMES[k]])}ev.sort((a,b)=>a[0]-b[0]);
for(const [t,n,label] of ev){play(n,t0+t);setTimeout(()=>{L.textContent+=t.toFixed(2)+' s  '+label+'  ('+n+')\n';L.scrollTop=1e9},(t+0.15)*1000)}};
%%RECJS%%
</script></body></html>"""

icons_html = ""
for i, e in enumerate(["dance", "clap", "no", "cheer", "lie", "sit", "yes", "wave"]):
    import math
    a = i * math.pi / 4
    x = 50 + math.sin(a) * 33.5
    y = 50 - math.cos(a) * 33.5
    icons_html += f'<img class="icon" src="{icons[e]}" style="left:{x:.1f}%;top:{y:.1f}%" alt="">'
rec_btn = '<button id="rec" class="dark">▶ Gravação real do jogo</button><span class="note" style="margin:0">saída de áudio do Minecraft durante o teste</span>' if REC else ""
rec_js = "document.getElementById('rec').onclick=async e=>{await init();tap('ingame',e.target)};" if REC else ""
page = (html.replace("%%SOUNDS%%", json.dumps(sounds)).replace("%%META%%", json.dumps(meta, ensure_ascii=False))
        .replace("%%MAIN%%", json.dumps(MAIN)).replace("%%DIRS%%", json.dumps(DIRS)).replace("%%MOON%%", art["moon"])
        .replace("%%BASE%%", art["base"]).replace("%%CENTER%%", art["center"]).replace("%%ICONS%%", icons_html)
        .replace("%%REC%%", rec_btn).replace("%%RECJS%%", rec_js))
path = os.path.join(OUT, "eclipse-sons-demo.html")
with open(path, "w") as f:
    f.write(page)
print(path, round(len(page) / 1024), "KB")
