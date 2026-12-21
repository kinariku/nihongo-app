{
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const PLAY='<svg viewBox="0 0 24 24" fill="currentColor"><path d="M6 4v16a1 1 0 0 0 1.5.9l13-8a1 1 0 0 0 0-1.8l-13-8A1 1 0 0 0 6 4z"/></svg>';
const L=DATA.lessons;
let li=0,si=0,st={},view='list',done=new Set();try{done=new Set(JSON.parse(localStorage.getItem('lvd')||'[]'))}catch(e){}
try{const s=JSON.parse(localStorage.getItem('lv')||'{}');if(L[s.li]){li=s.li;si=Math.min(s.si|0,L[li].steps.length-1)}}catch(e){}
const save=()=>{try{localStorage.setItem('lv',JSON.stringify({li,si}));localStorage.setItem('lvd',JSON.stringify([...done]))}catch(e){}};
let voice=null;
const pickVoice=()=>{try{voice=speechSynthesis.getVoices().find(v=>/^ja/i.test(v.lang))||null}catch(e){}};
try{pickVoice();speechSynthesis.onvoiceschanged=pickVoice}catch(e){}
let sayEl=null;const sayOff=()=>{if(sayEl){sayEl.classList.remove('playing');sayEl=null}};
const say=(t,el)=>{try{speechSynthesis.cancel();sayOff();const u=new SpeechSynthesisUtterance(t);u.lang='ja-JP';if(voice)u.voice=voice;u.rate=.85;if(el){sayEl=el;el.classList.add('playing');u.onend=u.onerror=sayOff}speechSynthesis.speak(u)}catch(e){}};
const SPK='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.5h3l4.5-4v13l-4.5-4H4z" fill="currentColor" stroke="none"/><path d="M15.5 9a4 4 0 0 1 0 6M18.5 6.5a7.5 7.5 0 0 1 0 11"/></svg>';
const st2=(jp,size)=>`<button class="stx" data-say="${esc(jp)}"><span class="jp"${size?` style="font-size:${size}px"`:''}>${esc(jp)}</span></button>`;
const pb=(t,big)=>`<button class="play${big?' big':''}" data-say="${esc(t)}" aria-label="Play">${PLAY}</button>`;
const exRow=x=>`<div class="row"><div class="ex">${st2(x.jp)}<span class="r">${esc(x.r)}</span>${x.en?`<span class="en">${esc(x.en)}</span>`:''}</div></div>`;
const KIND={scene:'Scene',point:'Notice',why:'How it works',diff:'Not like English',card:'Learn',say:'Say it',pick:'Try it',build:'Build it',wrap:'You can now say'};
// ===== 触って試す画面：メトロノーム（拍を叩く）・ピッチをなぞる・レジで払う =====
let AC=null;const actx=()=>{try{AC=AC||new (window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume()}catch(_){}return AC};
function click(at,hi){const a=actx();if(!a)return;const o=a.createOscillator(),g=a.createGain();o.frequency.value=hi?1320:880;g.gain.setValueAtTime(0.0001,at);g.gain.exponentialRampToValueAtTime(hi?.35:.22,at+.004);g.gain.exponentialRampToValueAtTime(0.0001,at+.07);o.connect(g).connect(a.destination);o.start(at);o.stop(at+.08)}
// --- メトロノーム ---
function tapHtml(t){const w=t.words[st.tw||0],r=st.tr||{},run=r.phase==='run',res=r.phase==='done';
 const chips=t.words.length>1?`<div class="mtc">${t.words.map((x,i)=>`<button class="chip${i===(st.tw||0)?' on':''}" data-tw="${i}" ${run?'disabled':''}>${esc(x.label)}</button>`).join('')}</div>`:'';
 const boxes=w.m.map(([k,rr,hl],i)=>{const hit=r.hits&&r.hits[i];return `<span class="bx mtx${k==='っ'?' tsu':hl?' hold':''}${res?(hit?' ok':' miss'):''}" data-mi="${i}"><b>${esc(k)}</b><i>${esc(rr)}</i></span>`}).join('');
 const n=w.m.length,ok=r.hits?r.hits.filter(Boolean).length:0;
 const msg=run?'Tap on every beat, the quiet ones too.':res?`${ok} of ${n} on the beat. ${w.note||''}`:`${n} beats. Press start, wait for two clicks, then tap along.`;
 return `<div class="mt">${chips}<div class="mtrow"><svg viewBox="0 0 64 84" class="mtm" aria-hidden="true"><path d="M20 80h24l-6-62h-12z" class="mtbody"/><g class="mtarm" id="mtarm"><line x1="32" y1="72" x2="32" y2="10"/><circle cx="32" cy="26" r="4.5"/></g><circle cx="32" cy="72" r="3" class="mtpin"/></svg><div class="bxs mtbs">${boxes}</div></div>
 <button class="mtpad${run?' run':''}" id="mtpad">${run?'Tap':res?'Again':'Start'}</button><div class="mtmsg${res&&ok===n?' good':''}">${res&&ok===n?'✓ ':''}${esc(msg)}</div>
 <button class="stx mtsay" data-say="${esc(w.label)}"><span class="jp">${esc(w.label)}</span></button><span class="r mten">${esc(w.en)}</span></div>`}
function tapBind(){const pad=document.getElementById('mtpad');if(!pad)return;const s=L[li].steps[si],t=s.tap;
 pad.onpointerdown=e=>{e.preventDefault();const r=st.tr||{};
  if(r.phase==='run'){r.taps.push(performance.now());pad.classList.remove('hit');void pad.offsetWidth;pad.classList.add('hit');return}
  const w=t.words[st.tw||0],bpm=t.bpm||96,iv=60000/bpm,n=w.m.length,a=actx(),t0=performance.now()+250,at0=a?a.currentTime+.25:0;
  st.tr={phase:'run',taps:[],t0,iv};render();
  const arm=document.getElementById("mtarm"),boxes=[...document.querySelectorAll(".mtx")];arm&&arm.style.setProperty("--iv",iv+"ms");
  for(let i=0;i<n+2;i++){const due=t0+i*iv;if(a)click(at0+i*iv/1000,i<2);
   setTimeout(()=>{if(st.tr!==r2())return;arm&&(arm.style.transform=`rotate(${i%2?24:-24}deg)`);boxes.forEach(b=>b.classList.remove('on'));if(i>=2&&boxes[i-2])boxes[i-2].classList.add('on')},Math.max(0,due-performance.now()))}
  const cur=st.tr;function r2(){return cur}
  setTimeout(()=>{if(st.tr!==cur)return;const beats=[...Array(n)].map((_,i)=>t0+(i+2)*iv),used=new Set();
   cur.hits=beats.map(b=>{let best=-1,bd=1e9;cur.taps.forEach((x,j)=>{const d=Math.abs(x-b);if(!used.has(j)&&d<bd){bd=d;best=j}});if(best>=0&&bd<=Math.min(180,iv*.4)){used.add(best);return true}return false});
   cur.phase='done';render()},t0+(n+2)*iv-performance.now()+200)}}
// --- ピッチをなぞる ---
function traceSvg(tr){const n=tr.m.length,W=Math.max(220,n*40),cx=i=>34+(i+.5)*(W-34)/n,Y=[78,30],mine=st.th||[],ck=st.tck;
 let g=`<rect x="34" y="12" width="${W-34}" height="42" rx="8" class="trhi"/><rect x="34" y="58" width="${W-34}" height="42" rx="8" class="trlo"/><text x="26" y="37" class="trax">high</text><text x="26" y="83" class="trax">low</text>`;
 if(ck)g+=`<polyline class="trtarget" points="${tr.h.map((h,i)=>`${cx(i)},${Y[h]}`).join(' ')}"/>`;
 const pts=mine.map((h,i)=>h==null?null:[cx(i),Y[h]]);let seg=[];const segs=[];pts.forEach(p=>{if(p)seg.push(p);else{if(seg.length)segs.push(seg);seg=[]}});if(seg.length)segs.push(seg);
 g+=segs.map(sg=>`<polyline class="trmine" points="${sg.map(p=>p.join(',')).join(' ')}"/>`).join('');
 g+=pts.map((p,i)=>p?`<circle cx="${p[0]}" cy="${p[1]}" r="5.5" class="trdot${ck?(mine[i]===tr.h[i]?' ok':' no'):''}"/>`:'').join('');
 g+=tr.m.map(([k,r],i)=>`<text x="${cx(i)}" y="122" class="trk">${esc(k)}</text><text x="${cx(i)}" y="142" class="trr">${esc(r)}</text>`).join('');
 return {g,W}}
function traceHtml(tr){const {g,W}=traceSvg(tr),mine=st.th||[],full=tr.m.every((_,i)=>mine[i]!=null),ck=st.tck,ok=ck&&tr.h.every((h,i)=>mine[i]===h);
 return `<div class="tr"><div class="trtop"><button class="stx" data-say="${esc(tr.label)}"><span class="jp" style="font-size:20px">${esc(tr.label)}</span></button><span class="r">${esc(tr.r)} · ${esc(tr.en)}</span></div>
 <svg viewBox="0 0 ${W} 148" class="trs" id="trs">${g}</svg>
 <div class="trmsg${ok?' good':''}">${ck?(ok?'✓ '+esc(tr.explain):esc(tr.explain)):full?'Done? Check it against the real melody.':'Listen, then drag your finger across the boxes: up for high, down for low.'}</div>
 <div class="wact">${ck?'<button class="btn sec sm" data-trclear>Try again</button>':`<button class="btn sec sm" data-trclear>Clear</button><button class="btn sm" data-trcheck ${full?'':'disabled'}>Check</button>`}</div></div>`}
function traceBind(){const sv=document.getElementById('trs');if(!sv)return;const tr=L[li].steps[si].trace,n=tr.m.length;
 const at=e=>{const b=sv.getBoundingClientRect(),vb=sv.viewBox.baseVal,x=(e.clientX-b.left)/b.width*vb.width,y=(e.clientY-b.top)/b.height*vb.height;const cw=(vb.width-34)/n,fx=(x-34)/cw,i=Math.floor(fx),off=fx-i;if(i<0||i>=n||y<6||y>106||off<.2||off>.8)return;const h=y<56?1:0;st.th=st.th||[];if(st.th[i]!==h){st.th[i]=h;const {g}=traceSvg(tr);sv.innerHTML=g;const full=tr.m.every((_,k)=>st.th[k]!=null);const c=document.querySelector('[data-trcheck]');if(c)c.disabled=!full;const m=document.querySelector('.trmsg');if(m&&full)m.textContent='Done? Check it against the real melody.'}};
 let down=false;sv.onpointerdown=e=>{if(st.tck)return;down=true;sv.setPointerCapture(e.pointerId);at(e)};sv.onpointermove=e=>{if(down)at(e)};sv.onpointerup=sv.onpointercancel=()=>{down=false}}
// --- レジ ---
const MONEY=[1000,500,100,50,10,5,1];
function coin(v,sm){const big=v===1000;if(big)return `<span class="bill${sm?' sm':''}"><b>1000</b></span>`;return `<span class="coin c${v}${sm?' sm':''}"><b>${v}</b></span>`}
function regHtml(rg){const k=Math.min(st.rk||0,rg.rounds.length-1),rd=rg.rounds[k],tray=st.tray||[],sum=tray.reduce((a,b)=>a+b,0),res=st.rres;
 return `<div class="rg"><div class="rgtop"><span class="small">Customer ${k+1} of ${rg.rounds.length}</span><button class="rgplay" data-say="${esc(rd.say)}" aria-label="Hear the price">${PLAY}</button><span class="rghint">Tap to hear the price</span></div>
 <div class="rgtray${res==='ok'?' ok':''}">${tray.length?tray.map((v,i)=>`<button class="rgt" data-rgout="${i}" ${res==='ok'?'disabled':''}>${coin(v,1)}</button>`).join(''):'<span class="rgempty">Your tray</span>'}</div>
 <div class="rgpal">${MONEY.map(v=>`<button class="rgm" data-rgin="${v}" ${res==='ok'?'disabled':''}>${coin(v)}</button>`).join('')}</div>
 ${res==='ok'?`<div class="fb good">✓ ${esc(rd.r)} · ${rd.yen.toLocaleString()} yen<br><span class="jp">${esc(rd.say)}</span></div><div class="wact">${k<rg.rounds.length-1?'<button class="btn sm" data-rgnext>Next customer</button>':'<button class="btn sec sm" data-rgagain>Play again</button>'}</div>`
 :res==='no'?`<div class="fb">That's ${sum.toLocaleString()} yen. Listen again and fix your tray.</div><div class="wact"><button class="btn sm" data-rgpay ${tray.length?'':'disabled'}>Pay</button></div>`
 :`<div class="wact"><button class="btn sec sm" data-rgclear ${tray.length?'':'disabled'}>Clear</button><button class="btn sm" data-rgpay ${tray.length?'':'disabled'}>Pay</button></div>`}</div>`}
function playClick(b,d){const s=L[li].steps[si];
 if(d.tw!=null){st.tw=+d.tw;st.tr=null;render();return true}
 if(d.trclear!=null){st.th=[];st.tck=0;render();return true}
 if(d.trcheck!=null){st.tck=1;render();return true}
 if(d.rgin!=null){st.tray=(st.tray||[]).concat(+d.rgin).sort((a,b)=>b-a);if(st.rres==='no')st.rres=null;render();return true}
 if(d.rgout!=null){st.tray.splice(+d.rgout,1);st.rres=null;render();return true}
 if(d.rgclear!=null){st.tray=[];st.rres=null;render();return true}
 if(d.rgpay!=null){const rd=s.register.rounds[st.rk||0],sum=(st.tray||[]).reduce((a,b)=>a+b,0);st.rres=sum===rd.yen?'ok':'no';render();return true}
 if(d.rgnext!=null){st.rk=(st.rk||0)+1;st.tray=[];st.rres=null;render();const p=document.querySelector('.rgplay');p&&say(p.dataset.say,p);return true}
 if(d.rgagain!=null){st.rk=0;st.tray=[];st.rres=null;render();return true}
 return false}

// --- カタカナ語：めくって、左右に振り分ける ---
function deckHtml(dk){const i=st.dk||0,res=st.dres||[];
 if(i>=dk.length){const ok=res.filter(Boolean).length;return `<div class="dk"><div class="dkend"><b>${ok} of ${dk.length}</b><span>${ok===dk.length?'All of them. Nice.':ok>=dk.length/2?'Most of them. The traps get everyone.':'The sound is the key: say them out loud.'}</span></div>
  <div class="dkmiss">${dk.map((c,k)=>res[k]?'':`<button class="dkm" data-say="${esc(c.jp)}"><b>${esc(c.jp)}</b> ${esc(c.en)}</button>`).join('')}</div><div class="wact"><button class="btn sec sm" data-dkagain>Again</button></div></div>`}
 const c=dk[i],f=st.dflip;
 return `<div class="dk"><div class="dkn">${i+1} / ${dk.length}</div><div class="dkstack">${i+1<dk.length?'<div class="dkback"></div>':''}
 <div class="dkcard${f?' flip':''}" id="dkcard"><div class="dkf"><span class="jp">${esc(c.jp)}</span><span class="r">${esc(c.r)}</span><span class="dkh">Tap to check</span></div>
 <div class="dkb"><span class="jp sm">${esc(c.jp)}</span><b>${esc(c.en)}</b>${c.note?`<span class="r">${esc(c.note)}</span>`:''}</div></div></div>
 <div class="wact dkbtns"><button class="btn sec sm" data-dk="0" ${f?'':'disabled'}>← Missed</button><button class="btn sm" data-dk="1" ${f?'':'disabled'}>Got it →</button></div></div>`}
function deckBind(){const el=document.getElementById('dkcard');if(!el)return;let x0=null,dx=0;
 el.onpointerdown=e=>{x0=e.clientX;dx=0;el.setPointerCapture(e.pointerId);el.style.transition='none'};
 el.onpointermove=e=>{if(x0==null||!st.dflip)return;dx=e.clientX-x0;el.style.transform=`translateX(${dx}px) rotate(${dx/18}deg)`};
 el.onpointerup=e=>{el.style.transition='';if(x0==null)return;const d=dx;x0=null;
  if(!st.dflip){if(Math.abs(d)<8){st.dflip=1;const c=L[li].steps[si].deck[st.dk||0];say(c.jp);render()}return}
  if(Math.abs(d)>70){deckAnswer(d>0?1:0,d>0?1:-1)}else el.style.transform=''}}
function deckAnswer(ok,dir){const el=document.getElementById('dkcard');st.dres=st.dres||[];st.dres[st.dk||0]=!!ok;
 if(el){el.style.transform=`translateX(${(dir||(ok?1:-1))*420}px) rotate(${(dir||(ok?1:-1))*18}deg)`;el.style.opacity='0'}
 setTimeout(()=>{st.dk=(st.dk||0)+1;st.dflip=0;render()},220)}
// --- 看板：さわるとめくれる ---
function signsHtml(sg){const fl=st.sf||[];return `<div class="sgs">${sg.map((x,i)=>`<button class="sg t-${x.tone}${fl[i]?' open':''}" data-sg="${i}"><span class="sgk">${esc(x.text)}</span>${fl[i]?`<span class="sgr"><b>${esc(x.kana)}</b> ${esc(x.r)}</span><span class="sge">${esc(x.en)}</span>`:''}</button>`).join('')}</div>`}
// --- ていねい／くだけた ---
function twinsHtml(tw){const c=!!st.casual;return `<div class="tw"><div class="seg"><button class="${c?'':'on'}" data-tw2="0">Polite<span>shops, work</span></button><button class="${c?'on':''}" data-tw2="1">Casual<span>friends, family</span></button></div>
 ${tw.map(x=>{const f=c?x.casual:x.polite;return `<div class="twr${c?' cas':''}">${st2(f.jp,19)}<span class="r">${esc(f.r)} · ${esc(x.en)}</span></div>`}).join('')}</div>`}
// --- 本当の速さ ---
function fastHtml(fs){return `<div class="fs"><div class="fsh"><span>Written</span><span></span><span>Heard</span></div>${fs.map(x=>`<div class="fsr"><div>${st2(x.full.jp,16)}<span class="r">${esc(x.full.r)}</span></div><span class="fsa">→</span><div class="fsh2">${st2(x.fast.jp,16)}<span class="r">${esc(x.fast.r)}</span></div><div class="fse">${esc(x.en)}</div></div>`).join('')}</div>`}
function play2Click(b,d){
 if(d.dk!=null){deckAnswer(+d.dk);return true}
 if(d.dkagain!=null){st.dk=0;st.dres=[];st.dflip=0;render();return true}
 if(d.sg!=null){const s=L[li].steps[si],i=+d.sg;st.sf=st.sf||[];st.sf[i]=1;say(s.signs[i].kana);render();return true}
 if(d.tw2!=null){st.casual=+d.tw2;render();return true}
 return false}

// --- 母音のつまみ：あごの開きと唇の丸さ ---
const VT=[['い','i',.08,.05],['え','e',.5,.1],['あ','a',.95,.4],['お','o',.55,.92],['う','u',.15,.5]];
function vNear(o,r){let b=VT[0],bd=9;for(const v of VT){const d=(v[2]-o)**2+(v[3]-r)**2;if(d<bd){bd=d;b=v}}return b}
function mouthSvg(o,r){const rx=36-16*r,ry=4+24*o,irx=Math.max(4,rx-7),iry=Math.max(0,ry-6);
 return `<ellipse cx="60" cy="50" rx="${rx.toFixed(1)}" ry="${ry.toFixed(1)}" class="mlip"/>${iry>0.5?`<ellipse cx="60" cy="50" rx="${irx.toFixed(1)}" ry="${iry.toFixed(1)}" class="min"/>`:`<line x1="${(60-irx).toFixed(1)}" y1="50" x2="${(60+irx).toFixed(1)}" y2="50" class="mshut"/>`}${o>.35&&r<.6?`<rect x="${(60-irx*.6).toFixed(1)}" y="${(50-iry).toFixed(1)}" width="${(irx*1.2).toFixed(1)}" height="${Math.min(6,iry*.45).toFixed(1)}" rx="2" class="mteeth"/>`:''}`}
function mouthHtml(){const o=st.mo??.95,r=st.mr??.4,v=vNear(o,r);
 return `<div class="mo"><div class="motop"><svg viewBox="0 0 120 100" class="mosv" id="mosv">${mouthSvg(o,r)}</svg><button class="mov" data-say="${v[0]}" id="mov"><b>${v[0]}</b><span>${v[1]}</span></button></div>
 <label class="msl"><span>closed</span><input type="range" min="0" max="100" value="${Math.round(o*100)}" id="mso"><span>open</span></label>
 <label class="msl"><span>spread</span><input type="range" min="0" max="100" value="${Math.round(r*100)}" id="msr"><span>round</span></label>
 <p class="small" style="margin:0">Slide to find each vowel. Japanese vowels sit at five fixed spots, and you hear the one you land on.</p></div>`}
function mouthBind(){const a=document.getElementById('mso'),b=document.getElementById('msr');if(!a)return;let last=vNear(st.mo??.95,st.mr??.4)[0];
 const up=()=>{st.mo=a.value/100;st.mr=b.value/100;document.getElementById('mosv').innerHTML=mouthSvg(st.mo,st.mr);const v=vNear(st.mo,st.mr),m=document.getElementById('mov');m.dataset.say=v[0];m.innerHTML=`<b>${v[0]}</b><span>${v[1]}</span>`;if(v[0]!==last){last=v[0];m.classList.remove('pop');void m.offsetWidth;m.classList.add('pop');say(v[0],m)}};
 a.oninput=b.oninput=up}
// --- ら の舌：横から見た口 ---
const TMODE={ra:{lab:'ら',say:'ら',cap:'The tip taps the ridge behind your top teeth once, very fast, and drops. Like the tt in American “butter”.'},
 r:{lab:'English r',cap:'The tip curls back and never touches anything.'},l:{lab:'English l',cap:'The tip presses on the ridge and stays there while you hold the sound.'}};
function tongueTip(m,t){const rest=[152,118],ridge=[158,70],curl=[132,80];const lerp=(a,b,k)=>[a[0]+(b[0]-a[0])*k,a[1]+(b[1]-a[1])*k],ease=k=>k<0?0:k>1?1:k*k*(3-2*k);
 if(m==='ra'){if(t<.35)return [lerp(rest,ridge,ease(t/.35)),t>.3];if(t<.42)return [ridge,true];return [lerp(ridge,rest,ease((t-.42)/.3)),false]}
 if(m==='l'){if(t<.3)return [lerp(rest,ridge,ease(t/.3)),t>.27];if(t<.8)return [ridge,true];return [lerp(ridge,rest,ease((t-.8)/.2)),false]}
 if(t<.35)return [lerp(rest,curl,ease(t/.35)),false];if(t<.75)return [curl,false];return [lerp(curl,rest,ease((t-.75)/.25)),false]}
function tongueSvg(m,t){const [[x,y],touch]=tongueTip(m,t),curl=m==='r'&&t>.08&&t<.92;
 const lift=(112-y)/40,dx=x-150;
 const tong=`M30 146 C34 ${(104-lift*6).toFixed(1)} ${(92+dx*.2).toFixed(1)} ${(92-lift*10).toFixed(1)} ${(x-14).toFixed(1)} ${(y+4).toFixed(1)} Q${(x+(curl?-4:2)).toFixed(1)} ${(y-(curl?9:3)).toFixed(1)} ${(x+3).toFixed(1)} ${(y+2).toFixed(1)} Q${(x+4).toFixed(1)} ${(y+9).toFixed(1)} ${(x-10).toFixed(1)} ${(y+14).toFixed(1)} C112 ${(132-lift*4).toFixed(1)} 72 140 30 150 Z`;
 return `<path d="M18 70 C50 30 120 26 150 50 Q156 60 166 62" class="tpal"/><path d="M164 58 h12 l-2 24 h-8 Z" class="tteeth"/><path d="M162 132 h12 l-2 -20 h-8 Z" class="tteeth"/><path d="M60 150 C100 146 140 140 170 134" class="tpal"/>
 <path d="${tong}" class="tong"/>${touch?`<circle cx="160" cy="66" r="8" class="ttouch"/>`:''}<text x="132" y="42" class="tlab">ridge</text><text x="182" y="74" class="tlab">teeth</text>`}
function tongueHtml(){const m=st.tm||'ra',slow=!!st.tslow;
 return `<div class="tg"><div class="seg seg3">${Object.entries(TMODE).map(([k,v])=>`<button class="${k===m?'on':''}" data-tm="${k}">${esc(v.lab)}</button>`).join('')}</div>
 <svg viewBox="0 0 220 150" class="tgsv" id="tgsv">${tongueSvg(m,0)}</svg><p class="tgcap">${esc(TMODE[m].cap)}</p>
 <div class="wact"><button class="btn sec sm" data-tslow>${slow?'Normal speed':'Slow motion'}</button><button class="btn sm" data-tplay>Play</button></div></div>`}
function tonguePlay(){const m=st.tm||'ra',dur=st.tslow?2700:900,sv=document.getElementById('tgsv');if(!sv)return;if(TMODE[m].say&&!st.tslow)say(TMODE[m].say);const t0=performance.now();
 const f=now=>{const t=Math.min(1,(now-t0)/dur);if(!document.body.contains(sv))return;sv.innerHTML=tongueSvg(m,t);if(t<1)requestAnimationFrame(f)};requestAnimationFrame(f)}
// --- あいさつの時計 ---
const GB=[[4,10.5,'おはようございます','ohayoo gozaimasu','good morning'],[10.5,18,'こんにちは','konnichiwa','hello'],[18,28,'こんばんは','konbanwa','good evening']];
function greetAt(h){const x=h<4?h+24:h;return GB.find(g=>x>=g[0]&&x<g[1])||GB[2]}
function clockSvg(h){const C=100,R=78,ang=a=>(a/24)*2*Math.PI-Math.PI/2,P=(a,r)=>[C+r*Math.cos(ang(a)),C+r*Math.sin(ang(a))];
 const arc=(a0,a1,cls)=>{const [x0,y0]=P(a0,R),[x1,y1]=P(a1,R);return `<path d="M${x0.toFixed(1)} ${y0.toFixed(1)} A${R} ${R} 0 ${a1-a0>12?1:0} 1 ${x1.toFixed(1)} ${y1.toFixed(1)}" class="${cls}"/>`};
 const g=greetAt(h);let s=arc(4,10.5,'cb'+(g===GB[0]?' on':''))+arc(10.5,18,'cb'+(g===GB[1]?' on':''))+arc(18,28,'cb'+(g===GB[2]?' on':''));
 for(const k of [0,6,12,18]){const [x,y]=P(k,R-22);s+=`<text x="${x.toFixed(1)}" y="${(y+4).toFixed(1)}" class="ctk">${k}</text>`}
 const [kx,ky]=P(h,R);s+=`<line x1="${C}" y1="${C}" x2="${kx.toFixed(1)}" y2="${ky.toFixed(1)}" class="chand"/><circle cx="${C}" cy="${C}" r="4" class="cpin"/><circle cx="${kx.toFixed(1)}" cy="${ky.toFixed(1)}" r="12" class="cknob"/>`;
 return s}
function clockHtml(){const h=st.ch??8,g=greetAt(h),hh=Math.floor(h),mm=Math.round((h-hh)*60/15)*15%60;
 return `<div class="ck2"><svg viewBox="0 0 200 200" class="cksv" id="cksv">${clockSvg(h)}</svg>
 <div class="ckout"><span class="cktime">${String(hh%24).padStart(2,'0')}:${String(mm).padStart(2,'0')}</span>${st2(g[2],20)}<span class="r">${g[3]} · ${g[4]}</span></div>
 <p class="small" style="margin:0">Drag the hand round the day. Going to bed? That's おやすみなさい.</p></div>`}
function clockBind(){const sv=document.getElementById('cksv');if(!sv)return;let down=false,last=greetAt(st.ch??8)[2];
 const at=e=>{const b=sv.getBoundingClientRect(),x=e.clientX-b.left-b.width/2,y=e.clientY-b.top-b.height/2;let a=Math.atan2(y,x)+Math.PI/2;if(a<0)a+=2*Math.PI;st.ch=Math.round(a/(2*Math.PI)*24*4)/4%24;
  sv.innerHTML=clockSvg(st.ch);const g=greetAt(st.ch),o=document.querySelector('.ckout'),hh=Math.floor(st.ch),mm=Math.round((st.ch-hh)*60);o.innerHTML=`<span class="cktime">${String(hh).padStart(2,'0')}:${String(mm).padStart(2,'0')}</span>${st2(g[2],20)}<span class="r">${g[3]} · ${g[4]}</span>`;if(g[2]!==last){last=g[2];say(g[2])}};
 sv.onpointerdown=e=>{down=true;sv.setPointerCapture(e.pointerId);at(e)};sv.onpointermove=e=>{if(down)at(e)};sv.onpointerup=sv.onpointercancel=()=>{down=false}}
// --- これ・それ・あれ：パンを動かす ---
const KZ=[[0,.36,'これ','kore','this, near me'],[.36,.7,'それ','sore','that, near you'],[.7,1.01,'あれ','are','that over there']];
function kosoaSvg(x){const X=20+x*280,z=KZ.find(k=>x>=k[0]&&x<k[1]);
 return `<rect x="20" y="20" width="100.8" height="96" rx="10" class="kz${z===KZ[0]?' on':''}"/><rect x="122.8" y="20" width="93.2" height="96" rx="10" class="kz${z===KZ[1]?' on':''}"/><rect x="218" y="20" width="82" height="96" rx="10" class="kz${z===KZ[2]?' on':''}"/>
 <g class="kp"><circle cx="44" cy="78" r="9"/><path d="M30 116 q14 -26 28 0 z"/></g><text x="44" y="134" class="kpl">you</text>
 <g class="kp"><circle cx="190" cy="78" r="9"/><path d="M176 116 q14 -26 28 0 z"/></g><text x="190" y="134" class="kpl">friend</text><text x="259" y="134" class="kpl">over there</text>
 <g transform="translate(${X.toFixed(1)} 52)" class="kbread" id="kbread"><ellipse cx="0" cy="0" rx="17" ry="11"/><path d="M-9 -6 q4 6 0 12 M0 -9 q4 8 0 18 M9 -6 q4 6 0 12" class="kcut"/></g>`}
function kosoaHtml(){const x=st.kx??.12,z=KZ.find(k=>x>=k[0]&&x<k[1]);
 return `<div class="ks"><svg viewBox="0 0 320 140" class="kssv" id="kssv">${kosoaSvg(x)}</svg><div class="ksout">${st2(z[2],24)}<span class="r">${z[3]} · ${z[4]}</span></div><p class="small" style="margin:0">Drag the bread. The word changes with whose side it's on.</p></div>`}
function kosoaBind(){const sv=document.getElementById('kssv');if(!sv)return;let down=false,last=KZ.find(k=>(st.kx??.12)>=k[0]&&(st.kx??.12)<k[1])[2];
 const at=e=>{const b=sv.getBoundingClientRect(),x=((e.clientX-b.left)/b.width*320-20)/280;st.kx=Math.max(0,Math.min(1,x));sv.innerHTML=kosoaSvg(st.kx);const z=KZ.find(k=>st.kx>=k[0]&&st.kx<k[1]);document.querySelector('.ksout').innerHTML=`${st2(z[2],24)}<span class="r">${z[3]} · ${z[4]}</span>`;if(z[2]!==last){last=z[2];say(z[2])}};
 sv.onpointerdown=e=>{down=true;sv.setPointerCapture(e.pointerId);at(e)};sv.onpointermove=e=>{if(down)at(e)};sv.onpointerup=sv.onpointercancel=()=>{down=false}}
// --- の のブロック ---
function chainEn(ch,N){const ws=ch.filter(x=>x!=='の').map(x=>N.find(n=>n.jp===x));return ws.map((w,i)=>i<ws.length-1?(w.poss||w.en+"'s"):w.en).join(' ')}
function chainHtml(c){const ch=st.chain||[],N=c.nouns,lastNo=ch[ch.length-1]==='の',needNo=ch.length&&!lastNo,ok=ch.length&&!lastNo;
 const jp=ch.join('');
 return `<div class="cn"><div class="cnrow">${ch.length?ch.map((x,i)=>`<button class="cnb${x==='の'?' no':''} snap" data-cnout="${i}">${esc(x)}</button>`).join(''):'<span class="rgempty">Tap the blocks to build</span>'}</div>
 <div class="cnout">${ok?`${st2(jp,20)}<span class="r">${esc(chainEn(ch,N))}</span>`:`<span class="small" style="margin:0">${lastNo?'Add a word after の.':'Start with a word.'}</span>`}</div>
 <div class="cnpal">${N.map(n=>`<button class="cnb" data-cnin="${esc(n.jp)}" ${needNo?'disabled':''}>${esc(n.jp)}<small>${esc(n.en)}</small></button>`).join('')}<button class="cnb no" data-cnin="の" ${needNo?'':'disabled'}>の</button></div>
 <div class="wact"><button class="btn sec sm" data-cnclear ${ch.length?'':'disabled'}>Clear</button></div></div>`}
function play3Click(b,d){
 if(d.tm!=null){st.tm=d.tm;render();setTimeout(tonguePlay,50);return true}
 if(d.tslow!=null){st.tslow=!st.tslow;render();return true}
 if(d.tplay!=null){tonguePlay();return true}
 if(d.cnin!=null){st.chain=(st.chain||[]).concat(d.cnin);render();return true}
 if(d.cnout!=null){st.chain=(st.chain||[]).slice(0,+d.cnout);render();return true}
 if(d.cnclear!=null){st.chain=[];render();return true}
 return false}

function stepHtml(s){
 switch(s.type){
 case'write':return writeHtml(s);
 case'scene':return `<h2>${esc(s.place)}</h2><div class="card one">${s.emoji?`<div class="emoji">${esc(s.emoji)}</div>`:''}${s.lines.map(l=>`<div class="line${l.who==='You'?' you':''}">${l.who?`<span class="who">${esc(l.who)}</span>`:''}<div class="bubble">${st2(l.jp,18)}<div class="r">${esc(l.r)}</div><div class="en">${esc(l.en)}</div></div></div>`).join('')}</div>`;
 case'point':return `<div class="kind">${KIND.point}</div><h2>${esc(s.title)}</h2>
  ${s.blocks?`<div class="card"><div class="blocks${s.beats?' beats':''}">${s.blocks.map((b,i)=>`${i&&!s.beats?'<span class="plus">+</span>':''}<div class="blk${b.key?' key':''}"><div class="jp">${esc(b.jp)}</div>${b.en?`<div class="en">${esc(b.en)}</div>`:''}</div>`).join('')}</div>${s.beats?`<div class="small" style="margin-top:8px">${s.blocks.length} beats</div>`:''}</div>`:''}
  <div class="card"><p class="body">${esc(s.body)}</p></div>
  ${s.examples?`<div class="card" style="display:flex;flex-direction:column;gap:12px">${s.examples.map(exRow).join('')}</div>`:''}`;
 case'why':return `<div class="kind why">${KIND.why}</div><div class="why-card"><span class="bulb">!</span><div><h2 style="margin:0 0 6px;font-size:19px">${esc(s.title)}</h2><p class="body">${esc(s.body)}</p></div></div>
  ${s.examples?`<div class="card" style="display:flex;flex-direction:column;gap:12px">${s.examples.map(exRow).join('')}</div>`:''}`;
 case'card':{const c=s.check,p=st.picked,tl=s.tag==='diff'?'Not like English':s.tag==='why'?'How it works':'';
  const items=(s.show||[]).map(x=>`<div class="row"><div class="ex">${st2(x.jp,19)}<span class="r">${esc(x.r)}${x.en?' · '+esc(x.en):''}</span></div></div>`).join('');
  const parts=[s.body?`<p class="body">${esc(s.body)}</p>`:'',s.vmap?vmapHtml(s.vmap):'',s.beats?beatsHtml(s.beats):'',s.pitch?pitchHtml(s.pitch):'',s.morph?morphHtml(s.morph):'',s.quiet?morphHtml(s.quiet,1):'',s.scripts?scriptsHtml(s.scripts):'',s.order?orderHtml(s.order):'',s.zones?zonesHtml(s.zones,s.focus):'',s.tap?tapHtml(s.tap):'',s.trace?traceHtml(s.trace):'',s.register?regHtml(s.register):'',s.deck?deckHtml(s.deck):'',s.signs?signsHtml(s.signs):'',s.twins?twinsHtml(s.twins):'',s.fast?fastHtml(s.fast):'',s.mouth?mouthHtml():'',s.tongue?tongueHtml():'',s.clock?clockHtml():'',s.kosoa?kosoaHtml():'',s.chain?chainHtml(s.chain):'',s.compare?`<div class="cmp">${s.compare.map(r=>`<div class="crow"><div class="ck">${st2(r.jp,22)} <span class="r">${esc(r.r)}</span></div><div class="cw"><div><span class="lk">like</span> ${esc(r.like)}</div><div class="nt"><span class="lk">not</span> ${esc(r.unlike)}</div></div></div>`).join('')}</div>`:'',s.diff?`<div class="dl"><b>EN</b> ${esc(s.diff.english)}</div><div class="dl jpl"><b>JP</b> ${esc(s.diff.japanese)}</div>`:'',items,
   c?`<div class="row" style="margin-top:4px"><div class="body" style="font-weight:700">${esc(c.prompt)}</div>${c.play?pb(c.play,1):''}</div>
   ${c.choices.map((x,i)=>{const cls=p==null?'':i===c.answer?' ok':' no';return `<button class="choice in${cls}" data-pick="${i}" ${p!=null?'disabled':''}>${x.jp?`<span class="jp" style="font-size:18px">${esc(x.jp)}</span> <span class="r">${esc(x.r)}</span>`:esc(x.en)}</button>`}).join('')}
   ${p!=null?`<div class="fb${p===c.answer?' good':''}">${p===c.answer?'✓ ':''}${esc(c.explain)}</div>`:''}`:''].filter(Boolean).join('');
  return `${tl?`<div class="kind${s.tag==='why'?' why':''}">${tl}</div>`:''}<h2>${esc(s.title)}</h2><div class="card one">${parts}</div>${s.say?sayDock(s.say):''}`}
 case'diff':return `<div class="kind">${KIND.diff}</div><h2>${esc(s.title)}</h2>
  <div class="card vs"><div class="side"><div class="lab">English</div><p class="body">${esc(s.english)}</p></div><div class="side jpside"><div class="lab">Japanese</div><p class="body">${esc(s.japanese)}</p></div></div>
  ${s.examples?`<div class="card" style="display:flex;flex-direction:column;gap:12px">${s.examples.map(exRow).join('')}</div>`:''}`;
 case'pick':{const p=st.picked;return `<div class="kind">${KIND.pick}</div><h2>${esc(s.prompt)}</h2>
  ${s.play?`<div class="card center">${pb(s.play,1)}<div class="small" style="margin-top:8px">Sound only · tap to hear again</div></div>`:''}
  ${s.choices.map((c,i)=>{const cls=p==null?'':i===s.answer?' ok':i===p?' no':' no';return `<button class="choice${cls}" data-pick="${i}" ${p!=null?'disabled':''}>${c.jp?`<span class="jp" style="font-size:18px">${esc(c.jp)}</span><br><span class="r">${esc(c.r)}</span>`:esc(c.en)}</button>`}).join('')}
  ${p!=null?`<div class="note${p===s.answer?' good':''}">${p===s.answer?'Yes! ':'Not quite. '}${esc(s.explain)}</div>`:''}`}
 case'build':{const sel=st.sel||[],ok=st.ok;return `<h2>${esc(s.prompt)}</h2><div class="card one">
  <div class="slot in${ok?' ok':''}">${sel.map((ti,k)=>`<button class="tile" data-un="${k}">${esc(s.tiles[ti].jp)}</button>`).join('')||'<span class="small" style="margin:0 6px">Tap the pieces in order</span>'}</div>
  <div class="tiles">${s.tiles.map((t,i)=>`<button class="tile${sel.includes(i)?' used':''}" data-tile="${i}">${esc(t.jp)}</button>`).join('')}</div>
  ${ok!=null?`<div class="fb${ok?' good':''}">${ok?'✓ Yes!':"Not quite. Here's the answer:"}</div>${st.note?`<p class="body" style="margin:0;font-size:14px;color:var(--sub)">${esc(st.note)}</p>`:''}${exRow(s.full)}${ok?'':'<div class="wact"><button class="btn sec sm" data-retry>Try again</button></div>'}`:''}</div>`}
 case'wrap':if(s.noAdd)return `<h2>You can now write</h2><div class="card one"><div class="done-ring">✓</div><div class="wtiles" style="grid-template-columns:repeat(${s.canSay.length},1fr)">${s.canSay.map(x=>`<button class="wt" data-say="${esc(x.jp)}"><b class="jp">${esc(x.jp)}</b><span class="r">${esc(x.r)}</span><span class="n">${esc(x.en)}</span></button>`).join('')}</div><p class="wtip" style="border:0;text-align:center;padding:0">Tap one to hear it. Write the row once more on paper to make it stick.</p></div>`;
 case'wrap':return `<h2>${s.noAdd?'You can now write':s.canSay.length?esc(KIND.wrap):'Done'}</h2><div class="card one"><div class="done-ring">✓</div>${s.canSay.map((x,i)=>`<div class="row"><div class="ex">${st2(x.jp,18)}<span class="r">${esc(x.r)}</span><span class="en">${esc(x.en)}</span></div>${s.noAdd?'':`<button class="add${(st.added||[]).includes(i)?' done':''}" data-add="${i}">${(st.added||[]).includes(i)?'In My 100':'+ My 100'}</button>`}</div>`).join('')}
  ${s.name?`<div class="namebox"><div class="small" style="margin:0">The proper name</div><div class="jp">${esc(s.name.jp)} <span class="r">${esc(s.name.r)}</span></div><div class="en">${esc(s.name.en)}</div><p class="body" style="margin-top:6px;font-size:15px">${esc(s.name.body)}</p></div>`:''}</div>`;
 }}
function brief(s){
 switch(s.type){
 case'scene':return [s.place,s.lines.map(l=>`<b>${esc(l.jp)}</b> ${esc(l.en)}`).join('<br>')];
 case'point':return [s.title,`${esc(s.body)}${s.examples?'<br>'+s.examples.map(x=>`<b>${esc(x.jp)}</b> ${esc(x.en||'')}`).join(' · '):''}`];
 case'why':return [s.title,esc(s.body)];
 case'card':return [s.title,[s.body?esc(s.body):'',s.vmap?'Vowel map: English vs Japanese':'',s.beats?'Slots: '+s.beats.map(b=>esc(b.label)+' '+b.m.length).join(', '):'',s.pitch?'Pitch: '+s.pitch.map(p=>esc(p.label)+' '+p.h.map(h=>h?'H':'L').join('')).join(', '):'',s.morph?'From English: '+s.morph.map(x=>esc(x.en)+' → '+esc(x.jp)).join(', '):'',s.zones?'Map: これ・それ・あれ':'',s.compare?s.compare.map(r=>`<b>${esc(r.jp)}</b> like ${esc(r.like)}, not ${esc(r.unlike)}`).join('<br>'):'',s.diff?`<b>Japanese:</b> ${esc(s.diff.japanese)}`:'',s.show?s.show.map(x=>`<b>${esc(x.jp)}</b> ${esc(x.en||'')}`).join(' · '):'',s.check?`Try: ${esc(s.check.prompt)} ${s.check.play?'(hear) <b>'+esc(s.check.play)+'</b> ':''}→ <b>${esc(s.check.choices[s.check.answer].jp||s.check.choices[s.check.answer].en)}</b>`:'',s.say?'Say it aloud':''].filter(Boolean).join('<br>')];
 case'diff':return [s.title,`English: ${esc(s.english)}<br><b>Japanese:</b> ${esc(s.japanese)}`];
 case'pick':return [s.prompt,(s.play?`🔊 <b>${esc(s.play)}</b> → `:'')+s.choices.map((c,i)=>i===s.answer?`<b>${esc(c.jp||c.en)}</b>`:esc(c.jp||c.en)).join(' / ')];
 case'build':return [s.prompt,`<b>${esc(s.full.jp)}</b> ${esc(s.full.en)}`];
 case'write':return ['Write '+s.kana+' ('+s.r+')',s.strokes.length+' strokes. '+esc(s.tip)];
 case'wrap':return [s.name?`${s.name.jp} (${s.name.r}): ${s.name.en}`:'Wrap-up',s.canSay.map(x=>`<b>${esc(x.jp)}</b>`).join(' · ')];
 }}
function beatsHtml(a){
 const rows=a.map(b=>`<button class="bt" data-say="${esc(b.label)}"><i class="spk lead">${SPK}</i><span class="bxs">${b.m.map(([k,r,hl])=>`<span class="bx${k==='っ'?' tsu':hl?' hold':''}"><b>${esc(k)}</b><i>${esc(r)}</i></span>`).join('')}</span><span class="bten">${esc(b.en)}</span></button>`);
 let h='';rows.forEach((r,i)=>{if(i&&i%2===0)h+='<hr class="vsep">';h+=r});
 return `<div class="vis">${h}</div>`}
function pitchHtml(a){
 const W=36,HI=22,LO=44,RISE=8,KY=72,H=80;
 return `<div class="vis">${a.map(p=>{const n=p.m.length,w=W*n;
  const y=h=>h===0?LO:h===1?HI:RISE;
  const pts=p.m.map((k,i)=>[W/2+W*i,y(p.h[i])]);
  let svg=`<line x1="2" x2="${w-2}" y1="${HI}" y2="${HI}" class="gd"/><line x1="2" x2="${w-2}" y1="${LO}" y2="${LO}" class="gd"/>`;
  svg+=`<polyline points="${pts.map(q=>q.join(',')).join(' ')}" class="pl2"/>`;
  pts.forEach((q,i)=>{
   if(p.h[i]===2&&i>0){const[px,py]=pts[i-1],[x,yy]=q,dx=x-px,dy=yy-py,L=Math.hypot(dx,dy),ux=dx/L,uy=dy/L,tx=x+ux*3,ty=yy+uy*3,bx=x-ux*7,by=yy-uy*7;
    svg+=`<path d="M${tx.toFixed(1)} ${ty.toFixed(1)} L${(bx-uy*5).toFixed(1)} ${(by+ux*5).toFixed(1)} L${(bx+uy*5).toFixed(1)} ${(by-ux*5).toFixed(1)}Z" class="ah"/>`}
   else svg+=`<circle cx="${q[0]}" cy="${q[1]}" r="5" class="dt"/>`});
  svg+=p.m.map(([k],i)=>`<text x="${W/2+W*i}" y="${KY}" class="kn">${esc(k)}</text>`).join('');
  return `<button class="bt" data-say="${esc(p.label)}"><i class="spk lead">${SPK}</i><svg class="pt" width="${w}" height="${H}" viewBox="0 0 ${w} ${H}">${svg}</svg><span class="bten"><b>${esc(p.label.replace(/[。？]/g,''))}</b>${esc(p.en)}</span></button>`}).join('')}</div>`}
function morphHtml(a,quiet){
 return `<div class="vis">${a.map(x=>`<button class="bt mo" data-say="${esc(x.jp)}"><i class="spk lead">${SPK}</i><span class="mow"><span class="mfrom">${esc(x.en)}</span><span class="mto"><b class="jp">${esc(x.jp)}</b><span class="mr${quiet?' q':''}">${esc(x.r).replace(/\{([^}]*)\}/g,'<em>$1</em>')}</span></span></span></button>`).join('')}</div>`}
function scriptsHtml(a){
 return `<div class="scr">${a.map(x=>`<button class="sg ${x.k}" data-say="${esc(x.t)}"><b class="jp">${esc(x.t)}</b><i></i><span class="sk">${esc(x.k)}</span><span class="r">${esc(x.r)}</span></button>`).join('')}</div>`}
function orderHtml(o){
 const row=(lab,a)=>`<div class="or"><span class="ol">${lab}</span><span class="oc">${a.map(([t,k],i)=>`${i?'<span class="os"></span>':''}<span class="ch${k?' on':''}${lab==='JP'?' jp':''}">${esc(t)}</span>`).join('')}</span></div>`;
 return `<div class="ord">${row('EN',o.en)}${row('JP',o.jp)}</div>`}
const ICON={
 me:'<svg viewBox="0 0 24 24"><circle cx="12" cy="7" r="4.5"/><path d="M3.5 22c0-5 3.8-8.5 8.5-8.5s8.5 3.5 8.5 8.5z"/></svg>',
 far:'<svg viewBox="0 0 24 24"><path d="M2 21 9 9.5l4 5.5 3-4 6 10z"/></svg>'};
function zonesHtml(z,f){
 const ic=[ICON.me,ICON.me,ICON.far];
 return `<div class="zones">${z.map((x,i)=>`<button class="zn${i===f?' on':''}${i===2?' far':''}" data-say="${esc(x.word)}"><span class="zw">${esc(x.where)}</span><span class="zi">${ic[i]}</span><b class="jp">${esc(x.word)}</b><span class="r">${esc(x.r)}</span></button>`).join('')}</div>`}
function vmapHtml(m){
 const lab=p=>{const o={l:[-7,4,'end'],r:[7,4,'start'],b:[0,18,'middle'],t:[0,-8,'middle']}[p.at||'r'];return `<circle cx="${p.x}" cy="${p.y}" r="3" class="ed"/><text x="${p.x+o[0]}" y="${p.y+o[1]}" text-anchor="${o[2]}" class="et">${esc(p.w)}</text>`};
 return `<div class="vm"><svg viewBox="0 0 320 232" class="vms">
 <path d="M44 26H300V206H124Z" class="tz"/>
 <text x="172" y="14" class="ax">front  ←   tongue   →  back</text>
 <text x="30" y="30" class="ax ax2">closed</text><text x="109" y="209" class="ax ax2">open</text>
 ${m.en.map(lab).join('')}
 ${m.jp.map(p=>`<g class="vj" data-say="${esc(p.k)}" tabindex="0"><circle cx="${p.x}" cy="${p.y}" r="17"/><text x="${p.x}" y="${p.y+6}">${esc(p.k)}</text></g>`).join('')}
 </svg><div class="vleg"><span><i class="g"></i>English</span><span><i class="c"></i>Japanese</span></div></div>`}
// ---- writing practice: watch → trace → write ----
const WPH=['watch','trace','write'];
function resample(pts,N=24){
 if(pts.length<2)return null;const L=[0];for(let i=1;i<pts.length;i++)L.push(L[i-1]+Math.hypot(pts[i][0]-pts[i-1][0],pts[i][1]-pts[i-1][1]));
 if(L[L.length-1]<2)return null;const out=[];let j=0;
 for(let k=0;k<N;k++){const t=L[L.length-1]*k/(N-1);while(j<L.length-2&&L[j+1]<t)j++;const sg=(L[j+1]-L[j])||1,f=(t-L[j])/sg;out.push([pts[j][0]+(pts[j+1][0]-pts[j][0])*f,pts[j][1]+(pts[j+1][1]-pts[j][1])*f])}
 return out}
function judge(u,t,T){let a=0,b=0;const n=t.length;for(let k=0;k<n;k++){a+=Math.hypot(u[k][0]-t[k][0],u[k][1]-t[k][1]);b+=Math.hypot(u[k][0]-t[n-1-k][0],u[k][1]-t[n-1-k][1])}a/=n;b/=n;return{ok:a<T&&a<=b,rev:b<a&&b<T}}
function wordHtml(s){const w=s.word,i=w.jp.indexOf(s.kana);const jp=i<0?esc(w.jp):esc(w.jp.slice(0,i))+`<b class="wk">${esc(s.kana)}</b>`+esc(w.jp.slice(i+1));
 return `<div class="wword"><div class="wl">${esc(s.lead||'')}</div><button class="stx" data-say="${esc(w.jp)}"><span class="jp" style="font-size:24px">${jp}</span></button><div class="r">${esc(w.r)} · ${esc(w.en)}</div></div>`}
function writeHtml(s){
 const ph=st.phase||'watch',n=st.n||0,S=s.strokes,pi=WPH.indexOf(ph);
 const tabs=WPH.map((p,i)=>{const dn=ph==='done'||i<pi;return `<span class="wp${p===ph?' on':''}${dn?' dn':''}">${dn?'✓ ':''}${p[0].toUpperCase()+p.slice(1)}</span>`}).join('<span class="wpl"></span>');
 let g=`<rect x=".5" y=".5" width="108" height="108" rx="10" class="wbg"/><line x1="54.5" y1="6" x2="54.5" y2="103" class="wx"/><line x1="6" y1="54.5" x2="103" y2="54.5" class="wx"/>`;
 if(ph==='watch'){g+=S.map((x,i)=>`<path d="${x.d}" pathLength="1" class="wanim" style="animation-delay:${(i*.8+.2).toFixed(2)}s"/>`).join('');
  g+=S.map((x,i)=>`<text x="${x.n[0]}" y="${x.n[1]}" class="wnum" style="animation-delay:${(i*.8+.2).toFixed(2)}s">${i+1}</text>`).join('')}
 else{
  if(ph==='trace')g+=S.map(x=>`<path d="${x.d}" class="wfaint"/>`).join('');
  g+=S.slice(0,ph==='done'?S.length:n).map(x=>`<path d="${x.d}" class="wink"/>`).join('');
  if(st.hint!=null)g+=`<path d="${S[st.hint].d}" pathLength="1" class="wanim whint"/>`;
  if(ph==='trace'&&n<S.length){const p0=S[n].p[0];g+=`<circle cx="${p0[0]}" cy="${p0[1]}" r="3.4" class="wdot"/><text x="${S[n].n[0]}" y="${S[n].n[1]}" class="wnum on">${n+1}</text>`}
 }
 g+=`<polyline id="wlive" class="wink wlive" points=""/>`;
 const msg=ph==='watch'?`${S.length} strokes. Watch the order, then trace it.`:ph==='trace'?(st.msg||`Stroke ${n+1} of ${S.length}: start at the dot.`):ph==='write'?(st.msg||`Now from memory. Stroke ${n+1} of ${S.length}.`):'Written in the right order.';
 const act=ph==='watch'?`<button class="btn sec sm" data-wagain>Watch again</button><button class="btn sm" data-wphase="trace">Trace it</button>`:ph==='done'?`<button class="btn sec sm" data-wphase="write">Write it again</button>`:`<button class="btn sec sm" data-wphase="watch">Watch</button>`;
 return `<div class="kind">Write it</div><h2>Write ${esc(s.kana)} <span class="wr">${esc(s.r)}</span></h2><div class="card one">
 <div class="wtop"><div class="wps">${tabs}</div><button class="spkb" data-say="${esc(s.kana)}" aria-label="Hear it">${SPK}</button></div>
 <svg viewBox="0 0 109 109" class="wg${ph==='trace'||ph==='write'?' live':''}" id="wg">${g}</svg>
 <div class="wmsg${ph==='done'?' ok':''}">${ph==='done'?'<b>✓</b> ':''}${esc(msg)}</div>
 <div class="wact">${act}</div>${ph==='done'&&s.word?wordHtml(s):''}
 <p class="wtip">${esc(s.tip)}</p>
 <div class="wcr">Stroke data: KanjiVG, CC BY-SA 3.0</div></div>`}
function wBind(){
 const svg=document.getElementById('wg');if(!svg||!svg.classList.contains('live'))return;
 const s=L[li].steps[si],live=svg.querySelector('#wlive');let pts=null;
 const at=e=>{const r=svg.getBoundingClientRect();return[(e.clientX-r.left)/r.width*109,(e.clientY-r.top)/r.height*109]};
 svg.onpointerdown=e=>{e.preventDefault();svg.setPointerCapture(e.pointerId);pts=[at(e)];live.setAttribute('points','')};
 svg.onpointermove=e=>{if(!pts)return;pts.push(at(e));live.setAttribute('points',pts.map(p=>p.map(v=>v.toFixed(1)).join(',')).join(' '))};
 svg.onpointerup=svg.onpointercancel=e=>{if(!pts)return;const u=resample(pts);pts=null;if(!u){live.setAttribute('points','');return}
  const n=st.n||0,S=s.strokes;if(n>=S.length)return;
  const r=judge(u,S[n].p,st.phase==='trace'?12:16);
  if(r.ok){st.n=n+1;st.hint=null;st.msg='';
   if(st.n===S.length){if(st.phase==='trace'){st.phase='write';st.n=0;st.msg='Nice. Now write it from memory.'}else{st.phase='done'}}}
  else{st.hint=n;st.msg=r.rev?'Right line, other way round. Start from the other end.':st.phase==='trace'?'Start at the dot and follow the gray line.':`Not quite. Here is stroke ${n+1}; try it again.`}
  render()}}
const MIC='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="3" width="6" height="11" rx="3" fill="currentColor" stroke="none"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"/></svg>';
function sayDock(t){return `<div class="sdock"><div class="sd mid"><button class="mic${st.recording?' on':''}" id="mic" aria-label="Hold to record">${MIC}</button><span>${st.recording?'Recording…':'Hold to say it'}</span></div></div>${st.micMsg?`<p class="small" style="text-align:center;margin:6px 0 0">${esc(st.micMsg)}</p>`:''}${pitchHtml()}`}
function pitchTrack(x,sr){
 const D=Math.max(1,Math.round(sr/16000)),fs=sr/D,n=Math.floor(x.length/D),y=new Float32Array(n);
 for(let i=0;i<n;i++){let a=0;for(let k=0;k<D;k++)a+=x[i*D+k];y[i]=a/D}
 const W=Math.round(fs*0.04),H=Math.round(fs*0.01),lo=Math.floor(fs/500),hi=Math.ceil(fs/70);
 const fr=[];let mx=0;
 for(let s=0;s+W+hi<n;s+=H){let e=0;for(let i=0;i<W;i++)e+=y[s+i]*y[s+i];e=Math.sqrt(e/W);fr.push({s,e});if(e>mx)mx=e}
 const d=new Float32Array(hi+1),out=[];
 for(const f of fr){
  let f0=0;
  if(f.e>mx*0.08){
   for(let tau=1;tau<=hi;tau++){let a=0;for(let i=0;i<W;i++){const v=y[f.s+i]-y[f.s+i+tau];a+=v*v}d[tau]=a}
   let run=0,best=-1;
   for(let tau=1;tau<=hi;tau++){run+=d[tau];const c=d[tau]*tau/(run||1);d[tau]=c}
   for(let tau=lo;tau<hi;tau++){if(d[tau]<0.15){while(tau+1<hi&&d[tau+1]<d[tau])tau++;best=tau;break}}
   if(best>0){const a=d[best-1],b=d[best],c=d[best+1],den=a-2*b+c,p=den?0.5*(a-c)/den:0;f0=fs/(best+p)}
  }
  out.push({t:f.s/fs,f:f0});
 }
 const v=out.filter(o=>o.f>0).map(o=>o.f).sort((a,b)=>a-b);
 if(v.length<5)return {runs:[],dur:x.length/sr};
 const med=v[Math.floor(v.length/2)];
 let st=out.map(o=>o.f>0?12*Math.log2(o.f/med):null);
 // 跳びすぎた点（オクターブの取り違え）を落とし、5点の中央値でならす
 st=st.map((s,i)=>{if(s==null)return null;const nb=st.slice(Math.max(0,i-3),i+4).filter(q=>q!=null).sort((a,b)=>a-b);const m=nb[Math.floor(nb.length/2)];return Math.abs(s-m)>6?null:s});
 const sm=st.map((s,i)=>{if(s==null)return null;const nb=st.slice(Math.max(0,i-2),i+3).filter(q=>q!=null).sort((a,b)=>a-b);return nb[Math.floor(nb.length/2)]});
 const runs=[];let cur=[];
 sm.forEach((s,i)=>{if(s==null){if(cur.length)runs.push(cur);cur=[];return}cur.push({t:out[i].t,st:s})});
 if(cur.length)runs.push(cur);
 return {runs:runs.filter(r=>r.length>=4),dur:x.length/sr};
}

// 線を描く：横は声の出はじめから終わりまで、縦はその人の真ん中から±7半音
function pitchSvg(tr,cls){if(!tr||!tr.runs.length)return'';const a=tr.runs[0][0].t,b=tr.runs[tr.runs.length-1].slice(-1)[0].t,w=Math.max(.2,b-a);
 return tr.runs.map(r=>`<polyline class="${cls}" points="${r.map(p=>`${(8+(p.t-a)/w*284).toFixed(1)},${(48-Math.max(-7,Math.min(7,p.st))*5).toFixed(1)}`).join(' ')}"/>`).join('')}
function pitchHtml(){const p=st.pitch;if(!st.rec)return'';
 const head=`<div class="pvh"><b>Your voice</b><span class="pvt">${st.minePlaying?'Playing…':'Tap to play'}</span></div>`;
 let body;
 if(p==null)body=`<p class="small" style="margin:0">Listening to your voice…</p>`;
 else if(!p.runs.length)body=`<p class="small" style="margin:0">I couldn't hear a clear voice. Try again a little louder.</p>`;
 else body=`<svg viewBox="0 0 300 96" class="pvs"><line x1="8" x2="292" y1="48" y2="48" class="pmid"/>${pitchSvg(p,'pyou')}</svg><div class="pvax"><span>start</span><span>higher ↑ · lower ↓</span><span>end</span></div>`;
 return `<button class="pv${st.minePlaying?' playing':''}" data-mine aria-label="Play your voice">${head}${body}</button>`}
async function analyze(blob){try{const ac=new (window.AudioContext||window.webkitAudioContext)();const buf=await ac.decodeAudioData(await blob.arrayBuffer());ac.close&&ac.close();
 const ch=buf.getChannelData(0);st.pitch=pitchTrack(ch,buf.sampleRate)}catch(e){st.pitch={runs:[]}}render()}
window.__pitch=(x,sr)=>{st.rec=st.rec||'data:,';st.pitch=pitchTrack(x,sr);render()};
function micBind(){const m=document.getElementById('mic');if(!m)return;const t=L[li].steps[si].say;let rec=null,chunks=[],t0=0;
 const stop=()=>{if(rec&&rec.state==='recording')rec.stop()};
 m.onpointerdown=async e=>{e.preventDefault();m.setPointerCapture(e.pointerId);try{speechSynthesis.cancel()}catch(_){}
  if(!navigator.mediaDevices||!window.MediaRecorder){st.micMsg='Recording works in the app. This page can only show the button.';return render()}
  try{const sm=await navigator.mediaDevices.getUserMedia({audio:true});rec=new MediaRecorder(sm);chunks=[];t0=Date.now();
   rec.ondataavailable=ev=>chunks.push(ev.data);
   rec.onstop=()=>{sm.getTracks().forEach(x=>x.stop());st.recording=false;if(Date.now()-t0>300){if(st.rec)URL.revokeObjectURL(st.rec);const bl=new Blob(chunks,{type:rec.mimeType});st.rec=URL.createObjectURL(bl);st.pitch=null;render();analyze(bl);say(t);setTimeout(()=>{try{new Audio(st.rec).play()}catch(_){}},1600)}else render()};
   rec.start();st.recording=true;m.classList.add('on');m.nextElementSibling.textContent='Recording…';
   if(!m.matches(':active')&&e.pointerType==='mouse'&&!(e.buttons&1))stop()}
  catch(err){st.micMsg='The microphone is blocked here. Recording works in the app.';render()}};
 m.onpointerup=m.onpointercancel=()=>stop()}
function listHtml(){
 const U=DATA.units||[],P=DATA.parts||[],nx=L.findIndex(l=>!done.has(l.id)),n=L.filter(l=>done.has(l.id)).length;
 let h=`<h2 style="font-size:28px">Lessons</h2><div class="card one"><div><b style="font-size:30px">${n}</b> <span class="small">/ ${L.length} lessons</span></div><div class="track" style="flex:none"><i style="width:${n/L.length*100}%"></i></div>`;
 if(nx>=0)h+=`<div class="small" style="margin:4px 0 0">Up next</div><div class="jp" style="font-size:18px">${esc(L[nx].title)}</div><div class="en">${esc(L[nx].goal)}</div><button class="btn" data-les="${nx}">▶ Start · ${L[nx].minutes} min</button>`;
 h+=`</div>`;
 for(const p of P){h+=`<div class="lp">${esc(p.title)}</div>`;
  for(const u of U.filter(u=>u.part===p.id)){h+=`<div class="lu">${esc(u.title)}<span>${esc(u.goal)}</span></div>`;
   let k=0;for(let i=0;i<L.length;i++){const l=L[i];if(l.unit!==u.id)continue;k++;const dn=done.has(l.id),up=i===nx;
    h+=`<button class="lrow" data-les="${i}"><span class="num${dn?' dn':up?' up':''}">${dn?'✓':k}</span><span class="lt"><b>${esc(l.title)}</b><span>${esc(l.goal)}</span></span><span class="small" style="margin:0">${l.minutes} min</span></button>`}}}
 return h;
}
function render(){
 const les=L[li],s=les.steps[si],U=DATA.units||[];
 const bar=document.getElementById('bar'),sc=document.getElementById('screen'),ft=document.getElementById('foot');
 if(view==='list'){
  bar.innerHTML=`<span style="flex:1"></span><span class="gear">⚙</span>`;
  const top=sc.scrollTop;sc.innerHTML=listHtml();sc.scrollTop=top;
  ft.innerHTML=`<div class="dock"><span class="on"><i class="di"></i><small>Lessons</small></span><span><i class="di"></i><small>My 100</small></span></div>`;
 } else {
  bar.innerHTML=`<button class="x" data-close aria-label="Close">✕</button><div class="track"><i style="width:${(si+1)/les.steps.length*100}%"></i></div><span class="count">${si+1} / ${les.steps.length}</span>`;
  const keep=s.type==='write'?sc.scrollTop:0;sc.innerHTML=stepHtml(s);sc.scrollTop=keep;wBind();micBind();tapBind();traceBind();deckBind();mouthBind();clockBind();kosoaBind();
  const need=((s.type==='pick'||(s.type==='card'&&s.check))&&st.picked==null)||(s.type==='build'&&st.ok==null)||(s.type==='write'&&st.phase!=='done');
  const last=si===les.steps.length-1;
  ft.innerHTML=last?`<button class="btn sec" data-close-done>Back to lessons</button>${li<L.length-1?'<button class="btn" data-next-lesson>Next lesson</button>':''}`:
   `${si>0?'<button class="btn sec" data-nav="-1">Back</button>':''}${s.type==='build'&&st.ok==null?((st.sel||[]).length?`<button class="btn" data-check>Check</button>`:`<button class="btn skip" data-nav="1">Skip</button>`):`<button class="btn${need?' skip':''}" data-nav="1">${need?'Skip':'Next'}</button>`}`;
 }
 const un=U.find(u=>u.id===les.unit);document.getElementById('outline').innerHTML=`<div class="small" style="margin:0 0 2px">${esc(un?un.title:'')}</div><h3>${esc(les.title)}</h3><p class="goal">${esc(les.goal)} · about ${les.minutes} min · ${les.steps.length} cards</p>`+
  les.steps.map((x,i)=>{const [t,d]=brief(x);return `<button class="step" data-go="${i}" aria-current="${view==='lesson'&&i===si}"><span class="k${x.type==='why'?' why':''}">${KIND[x.type]}</span><span class="t">${esc(t)}</span><span class="d">${d}</span></button>`}).join('');
 save();
}
const go=(l,s)=>{li=l;si=s;st={};view='lesson';render()};
document.addEventListener('click',e=>{
 const b=e.target.closest('button,[data-say]');if(!b)return;const d=b.dataset,s=L[li].steps[si];if(view==='lesson'&&(playClick(b,d)||play2Click(b,d)||play3Click(b,d)))return;
 if(d.say!=null)return say(d.say,b);
 if(d.les!=null)return go(+d.les,0);
 if(d.close!=null){view='list';try{speechSynthesis.cancel()}catch(e){}return render()}
 if(d.closeDone!=null){done.add(L[li].id);view='list';return render()}
 if(d.nextLesson!=null){done.add(L[li].id);return go(li+1,0)}
 if(d.go!=null){go(li,+d.go);if(innerWidth<861)document.querySelector('.phone').scrollIntoView({behavior:'smooth'});return}
 if(d.nav!=null){const n=si+(+d.nav);return go(li,Math.max(0,Math.min(n,L[li].steps.length-1)))}
 if(d.pick!=null){st.picked=+d.pick;const c=s.type==='card'?s.check:s;if(c.play)say(c.play);else say(c.choices[c.answer].jp||'');return render()}
 if(d.tile!=null){(st.sel=st.sel||[]).push(+d.tile);return render()}
 if(d.un!=null&&st.ok==null){st.sel.splice(+d.un,1);return render()}
 if(d.check!=null){const got=st.sel.map(i=>s.tiles[i].jp).join('|');const alt=(s.alts||[]).find(x=>x.a.join('|')===got);st.ok=got===s.answer.join('|')||!!alt;st.note=alt?alt.note:null;say(s.full.jp);return render()}
 if(d.retry!=null){st.sel=[];st.ok=null;st.note=null;return render()}
 if(d.mine!=null){if(st.rec)try{const au=new Audio(st.rec);st.minePlaying=1;b.classList.add('playing');au.onended=()=>{st.minePlaying=0;b.classList.remove('playing')};au.play()}catch(_){}return}
 if(d.wagain!=null){st.phase='watch';return render()}
 if(d.wphase!=null){st.phase=d.wphase;st.n=0;st.hint=null;st.msg='';return render()}
 if(d.add!=null){(st.added=st.added||[]).push(+d.add);return render()}
});
document.addEventListener('keydown',e=>{if(e.target.closest('input,textarea'))return;if(e.key==='ArrowRight'){const n=document.querySelector('[data-nav="1"]:not([disabled])');n&&n.click()}if(e.key==='ArrowLeft'){const n=document.querySelector('[data-nav="-1"]');n&&n.click()}});
render();
}
