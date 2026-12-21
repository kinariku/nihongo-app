const chromium=require('@sparticuz/chromium');const puppeteer=require('puppeteer-core');
(async()=>{
 const b=await puppeteer.launch({executablePath:await chromium.executablePath(),args:[...chromium.args,'--no-sandbox'],headless:true,defaultViewport:{width:1100,height:1000,deviceScaleFactor:2}});
 const p=await b.newPage();const errs=[];p.on('pageerror',e=>errs.push(e.message));
 await p.goto('file:///tmp/render/test.html');await new Promise(r=>setTimeout(r,400));
 const shot=async n=>{const el=await p.$('.phone');await el.screenshot({path:`/tmp/render/out/${n}.png`})};
 const li=await p.evaluate(()=>__L.findIndex(x=>x.id==='w-a'));
 await p.evaluate(li=>__go(li,1),li); await new Promise(r=>setTimeout(r,1300)); await shot('w-watch-mid');
 await new Promise(r=>setTimeout(r,1500)); await shot('w-watch');
 await p.click('[data-wphase="trace"]'); await new Promise(r=>setTimeout(r,200)); await shot('w-trace0');
 const strokes=await p.evaluate(li=>__L[li].steps[1].strokes.map(s=>s.p),li);
 const draw=async(pts,jit=0)=>{const r=await p.evaluate(()=>{const b=document.getElementById('wg').getBoundingClientRect();return[b.left,b.top,b.width]});
  const m=q=>[r[0]+q[0]/109*r[2]+(Math.random()-.5)*jit,r[1]+q[1]/109*r[2]+(Math.random()-.5)*jit];
  let a=m(pts[0]);await p.mouse.move(a[0],a[1]);await p.mouse.down();for(const q of pts.slice(1)){a=m(q);await p.mouse.move(a[0],a[1],{steps:2})}await p.mouse.up();await new Promise(r=>setTimeout(r,120))};
 // wrong way round on stroke 1
 await draw([...strokes[0]].reverse()); await shot('w-trace-rev');
 await new Promise(r=>setTimeout(r,800));
 await draw(strokes[0],2); await shot('w-trace1');
 for(const s of strokes.slice(1))await draw(s,2);
 await shot('w-write0');
 for(const s of strokes)await draw(s,4);
 await shot('w-done');
 const need=await p.evaluate(()=>document.querySelector('[data-nav="1"]').disabled);
 console.log('next disabled after done:',need,'errs',errs);
 await b.close();
})();
