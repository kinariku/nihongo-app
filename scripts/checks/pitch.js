// 声の高さの線（F0）を取り出す。x: Float32Array（モノラル）, sr: サンプリング周波数
// 返り値: {runs:[[{t,st}...]...], dur} t=秒, st=その人の真ん中からの半音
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
