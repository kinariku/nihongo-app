const chromium=require('@sparticuz/chromium');const puppeteer=require('puppeteer-core');
(async()=>{
 const b=await puppeteer.launch({executablePath:await chromium.executablePath(),args:[...chromium.args,'--no-sandbox'],headless:true,defaultViewport:{width:1100,height:1000,deviceScaleFactor:1}});
 const p=await b.newPage();const errs=[];p.on('pageerror',e=>errs.push(e.message));
 await p.goto('file:///tmp/render/test.html');await new Promise(r=>setTimeout(r,400));
 const list=await p.evaluate(()=>{const o=[];__L.forEach((l,li)=>l.steps.forEach((s,si)=>{if(s.type==='write')o.push([li,si,s.kana,s.strokes.map(x=>x.p)])}));return o});
 const draw=async(pts,jit)=>{const r=await p.evaluate(()=>{const b=document.getElementById('wg').getBoundingClientRect();return[b.left,b.top,b.width]});
  const m=q=>[r[0]+q[0]/109*r[2]+(Math.random()-.5)*jit,r[1]+q[1]/109*r[2]+(Math.random()-.5)*jit];
  let a=m(pts[0]);await p.mouse.move(a[0],a[1]);await p.mouse.down();for(const q of pts.slice(1)){a=m(q);await p.mouse.move(a[0],a[1],{steps:1})}await p.mouse.up()};
 const bad=[];let revOk=0,revN=0;
 for(const [li,si,k,S] of list){
  await p.evaluate((li,si)=>__go(li,si),li,si);
  await p.click('[data-wphase="trace"]');
  // reversed first stroke should not count
  await draw([...S[0]].reverse(),0);revN++;
  const n0=await p.evaluate(()=>document.querySelector('.wmsg').textContent);
  if(/other way round/.test(n0))revOk++;
  for(const s of S)await draw(s,3);
  for(const s of S)await draw(s,6);
  const done=await p.evaluate(()=>!document.querySelector('[data-nav="1"]').disabled);
  if(!done)bad.push(k);
 }
 console.log('chars',list.length,'not finished:',bad.join(' ')||'none','| reversed caught',revOk,'/',revN,'errs',errs);
 await b.close();
})();
