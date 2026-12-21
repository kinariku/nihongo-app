# ローマ字の決まりを1つにそろえる：のばす音は同じ字を2つ（おう→oo、えい→ee）。最後に通す
import json, re, sys
p=sys.argv[1]; d=json.load(open(p))
WORDS={}
def conv(w):
    x=w.replace('ou','oo')
    x=re.sub(r'ei','ee',x)
    return x
def collect(o):
    if isinstance(o,dict):
        r=o.get('r')
        if isinstance(r,str) and 'jp' in o:
            for w in re.findall(r"[a-z{}]+",r):
                c=w.replace('{','').replace('}','')
                if ('ou' in c or 'ei' in c): WORDS[c]=conv(c)
        for v in o.values(): collect(v)
    elif isinstance(o,list):
        for v in o: collect(v)
collect(d)
WORDS['chouon']='choo-on'
WORDS['sumaatofon']='sumaatofon'
def fix(s):
    for a,b in sorted(WORDS.items(),key=lambda x:-len(x[0])):
        s=re.sub(r'(?<![A-Za-z])'+re.escape(a)+r'(?![A-Za-z])',b,s)
    return s
def walk(o):
    if isinstance(o,dict):
        for k,v in list(o.items()):
            if isinstance(v,str):
                if k in('r','body','ex','note','tip','english','japanese','why','prompt','like','unlike','en') or k=='r': o[k]=fix(v)
            else: walk(v)
    elif isinstance(o,list):
        for i,v in enumerate(o):
            if isinstance(v,str): o[i]=fix(v)
            else: walk(v)
walk(d)
# おう・えいの説明に、ここでの書き方をひと言
for l in d['lessons']:
    for s in l['steps']:
        if s.get('title')=="おう and えい are long":
            s['body']="Written おう and えい are usually said as a long o and a long e. The romaji here follows the sound, so it doubles the letter: arigatoo, sensee."
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
print(sorted(WORDS.items()))
