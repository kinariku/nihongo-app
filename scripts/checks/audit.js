const chromium=require('@sparticuz/chromium');const puppeteer=require('puppeteer-core');
(async()=>{
 const b=await puppeteer.launch({executablePath:await chromium.executablePath(),args:[...chromium.args,'--no-sandbox'],headless:true,defaultViewport:{width:1100,height:1000,deviceScaleFactor:1}});
 const p=await b.newPage();await p.goto('file:///tmp/render/test.html');await new Promise(r=>setTimeout(r,400));
 const n=await p.evaluate(()=>__L.length);const out=[];
 for(let li=0;li<n;li++){const steps=await p.evaluate(li=>__L[li].steps.length,li);
  for(let si=0;si<steps;si++){
   await p.evaluate((li,si)=>__go(li,si),li,si);await new Promise(r=>setTimeout(r,30));
   const issues=await p.evaluate(()=>{
    const scr=document.getElementById('screen');const res=[];
    // leaves: text runs (per text node), svg text, svg circles, inline svg icons
    const leaves=[];
    const tw=document.createTreeWalker(scr,NodeFilter.SHOW_TEXT);let t;
    while(t=tw.nextNode()){if(!t.textContent.trim())continue;const pe=t.parentElement;if(pe.closest('svg'))continue;
      const r=document.createRange();r.selectNodeContents(t);for(const q of r.getClientRects())if(q.width>1)leaves.push({r:q,el:pe,s:t.textContent.trim().slice(0,18)})}
    scr.querySelectorAll('svg text').forEach(e=>{const q=e.getBoundingClientRect();if(q.width)leaves.push({r:q,el:e,s:'svg:'+e.textContent})});
    scr.querySelectorAll('svg circle').forEach(e=>{const q=e.getBoundingClientRect();if(q.width)leaves.push({r:q,el:e,s:'circle'})});
    const gap=(a,b)=>{const dx=Math.max(a.left-b.right,b.left-a.right,0),dy=Math.max(a.top-b.bottom,b.top-a.bottom,0);
      const ix=Math.min(a.right,b.right)-Math.max(a.left,b.left),iy=Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top);
      if(ix>0&&iy>0)return -Math.min(ix,iy);return Math.max(dx,dy)};
    for(let i=0;i<leaves.length;i++)for(let j=i+1;j<leaves.length;j++){const A=leaves[i],B=leaves[j];
      if(A.el===B.el)continue;
      const g=gap(A.r,B.r);
      const svgPair=A.el.closest('svg')||B.el.closest('svg');
      // same visual line, different elements: allow tight inline neighbours only if >=3px
      if(g< (svgPair?4:1.5))res.push(`${A.s} <> ${B.s} gap ${g.toFixed(1)}`)}
    // text too close to card edges
    scr.querySelectorAll('.card').forEach(c=>{const cr=c.getBoundingClientRect();leaves.forEach(L=>{if(!c.contains(L.el))return;
      const m=Math.min(L.r.left-cr.left,cr.right-L.r.right,L.r.top-cr.top,cr.bottom-L.r.bottom);if(m<8)res.push(`${L.s} near card edge ${m.toFixed(1)}`)})});
    return res});
   if(issues.length)out.push(`${await p.evaluate(li=>__L[li].id,li)}:${si} `+[...new Set(issues)].slice(0,6).join(' | '));
  }}
 console.log(out.length);console.log(out.join('\n'));await b.close();
})();
