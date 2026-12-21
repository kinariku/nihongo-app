// usage: node steps.js lessonId [lessonId...]  -> /tmp/render/out/<id>-<i>.png (phone only)
const chromium=require('@sparticuz/chromium');const puppeteer=require('puppeteer-core');const fs=require('fs');
(async()=>{
 fs.mkdirSync('/tmp/render/out',{recursive:true});
 const b=await puppeteer.launch({executablePath:await chromium.executablePath(),args:[...chromium.args,'--no-sandbox'],headless:true,defaultViewport:{width:1100,height:1000,deviceScaleFactor:2}});
 const p=await b.newPage(); const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await p.goto('file:///tmp/render/test.html'); await new Promise(r=>setTimeout(r,500));
 for(const id of process.argv.slice(2)){
  const [lid,only]=id.split(':');
  const n=await p.evaluate(lid=>{const i=__L.findIndex(x=>x.id===lid);return i<0?-1:__L[i].steps.length},lid);
  if(n<0){console.log('no',lid);continue}
  for(let s=0;s<n;s++){
   if(only!=null && String(s)!==only) continue;
   await p.evaluate((lid,s)=>{__go(__L.findIndex(x=>x.id===lid),s)},lid,s);
   await new Promise(r=>setTimeout(r,150));
   const el=await p.$('.phone'); await el.screenshot({path:`/tmp/render/out/${lid}-${s}.png`});
  }
  console.log(lid,n);
 }
 if(errs.length)console.log('ERRS',errs);
 await b.close();
})();
