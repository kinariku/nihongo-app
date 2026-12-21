# Adds the "Write kana" part. Stroke paths come from KanjiVG (CC BY-SA 3.0, http://kanjivg.tagaini.net),
# so the stroke data in lessons.json is shared under the same licence (see lessons/STROKES-LICENSE.md).
import json, sys, re, math
p=sys.argv[1]; kvg=sys.argv[2]; d=json.load(open(p))
def strokes(ch):
    s=open(f'{kvg}/{ord(ch):05x}.svg').read()
    out=[]
    for dd in re.findall(r'<path [^>]*d="([^"]*)"',s):
        toks=re.findall(r'[A-Za-z]|-?\d*\.?\d+(?:e-?\d+)?',dd)
        i=0; cur=(0,0); pts=[]; cmd=None
        while i<len(toks):
            t=toks[i]
            if t.isalpha(): cmd=t; i+=1; continue
            if cmd in 'Mm':
                x,y=float(toks[i]),float(toks[i+1]); i+=2
                cur=(cur[0]+x,cur[1]+y) if cmd=='m' else (x,y); pts.append(cur)
                cmd='l' if cmd=='m' else 'L'
            elif cmd in 'Cc':
                v=[float(x) for x in toks[i:i+6]]; i+=6
                if cmd=='c': v=[v[0]+cur[0],v[1]+cur[1],v[2]+cur[0],v[3]+cur[1],v[4]+cur[0],v[5]+cur[1]]
                p0=cur
                for k in range(1,21):
                    t_=k/20; a=(1-t_)**3; b=3*(1-t_)**2*t_; c_=3*(1-t_)*t_**2; e=t_**3
                    pts.append((a*p0[0]+b*v[0]+c_*v[2]+e*v[4], a*p0[1]+b*v[1]+c_*v[3]+e*v[5]))
                cur=(v[4],v[5])
            elif cmd in 'Ll':
                x,y=float(toks[i]),float(toks[i+1]); i+=2
                cur=(cur[0]+x,cur[1]+y) if cmd=='l' else (x,y); pts.append(cur)
            else: raise SystemExit('unsupported '+cmd)
        # resample to 24 points by arc length
        L=[0]
        for a,b in zip(pts,pts[1:]): L.append(L[-1]+math.dist(a,b))
        N=24; res=[]; j=0
        for k in range(N):
            target=L[-1]*k/(N-1)
            while j<len(L)-2 and L[j+1]<target: j+=1
            seg=L[j+1]-L[j] or 1; f=(target-L[j])/seg
            a,b=pts[j],pts[j+1]; res.append([round(a[0]+(b[0]-a[0])*f,1),round(a[1]+(b[1]-a[1])*f,1)])
        out.append({"d":dd,"p":res})
    nums=[(float(a),float(b)) for a,b in re.findall(r'matrix\(1 0 0 1 ([\d.]+) ([\d.]+)\)',s)]
    for o,nxy in zip(out,nums): o["n"]=[round(nxy[0],1),round(nxy[1],1)]
    return out
ROM={'あ':'a','い':'i','う':'u','え':'e','お':'o','か':'ka','き':'ki','く':'ku','け':'ke','こ':'ko','さ':'sa','し':'shi','す':'su','せ':'se','そ':'so'}
TIP={
 'あ':"The last stroke goes down, loops round and sweeps out, all without lifting.",
 'い':"The first stroke ends in a small flick toward the second.",
 'う':"A short dash, then one curve that bends round and sweeps down.",
 'え':"The second stroke zigzags and ends in a sweep to the right.",
 'お':"Like あ, but the dot comes last, at the top right.",
 'か':"The first stroke bends down and flicks. The dot comes last.",
 'き':"Two lines across, one down through them, then the curve. People often join the last two when writing fast.",
 'く':"One stroke, like a < sign.",
 'け':"A line down that flicks up, then a line across, then a long line down through it.",
 'こ':"Two strokes. The top one ends in a small flick toward the bottom one.",
 'さ':"A line across, a line down through it, then a curve below. Some fonts join the last two; by hand they stay apart.",
 'し':"One stroke: straight down, then curve up to the right.",
 'す':"A line across, then down through it with a small loop at the crossing.",
 'せ':"A line across, a short line down with a flick, then a long line down that turns right.",
 'そ':"One stroke: a small zigzag, then a long sweep. Some fonts split it in two.",
}
ROM.update({'た':'ta','ち':'chi','つ':'tsu','て':'te','と':'to','な':'na','に':'ni','ぬ':'nu','ね':'ne','の':'no','は':'ha','ひ':'hi','ふ':'fu','へ':'he','ほ':'ho','ま':'ma','み':'mi','む':'mu','め':'me','も':'mo','や':'ya','ゆ':'yu','よ':'yo','ら':'ra','り':'ri','る':'ru','れ':'re','ろ':'ro','わ':'wa','を':'o (wo)','ん':'n'})
TIP.update({
 'た':"A line across, a line slanting down through it, then two short lines on the right, like a small こ.",
 'ち':"A line across, then one stroke down through it that swings out into a big curve to the right.",
 'つ':"One stroke: across, then round and down to the left.",
 'て':"One stroke: across, then turn back and curve down to the left.",
 'と':"A short slanted dash, then a stroke that curves down to the left and runs along the bottom to the right.",
 'な':"A line across, a slanted line down through it, a short dash on the right, then a stroke down with a small loop at the bottom.",
 'に':"A line down on the left with a flick, then two short lines on the right, like a small こ.",
 'ぬ':"A short slant down, then one long stroke round that ends in a small loop. め is the same without the loop.",
 'ね':"A line straight down, then one stroke that zigzags across it and ends in a loop. れ kicks out instead, and わ ends in a curve.",
 'の':"One stroke: a short line down through the middle, then all the way round to the left, up and over.",
 'は':"A line down on the left, a line across, then a line down through it with a loop at the bottom.",
 'ひ':"One stroke: a small hook, a wide bowl, and a little tail at the end.",
 'ふ':"Four small parts: the top, the middle curve, then the left dot and the right dot.",
 'へ':"One stroke, like a low hill: a short climb, then a long slope down.",
 'ほ':"Like は, with one more line across at the top.",
 'ま':"Two lines across, then a line down through them with a loop at the bottom.",
 'み':"One stroke that zigzags and ends in a loop, then a short line crossing it on the right.",
 'む':"A line across, then down through it into a loop that swings right and up, then a dot at the top right.",
 'め':"A short slant down, then one long stroke round. ぬ is the same with a loop at the end.",
 'も':"The long stroke comes first: down, curving up at the bottom. Then the two lines across it.",
 'や':"The curve comes first, then the small dot, then the long line down.",
 'ゆ':"One stroke that goes down and curls round to the right, then a long line down through it.",
 'よ':"The short line across comes first, then the long stroke down with a loop at the bottom.",
 'ら':"A short dash, then a line down that swings round into a curve.",
 'り':"A short line down with a flick, then a longer one that sweeps down to the left.",
 'る':"One stroke: a zigzag at the top, then round with a small loop at the end. ろ has no loop.",
 'れ':"A line straight down, then one stroke that zigzags across it and kicks out to the right at the end.",
 'ろ':"One stroke: a zigzag, then a big curve. Like る without the loop.",
 'わ':"A line straight down, then a stroke that zigzags across it and ends in a big curve.",
 'を':"A line across, a zigzag through it, then a long curve on the right. You'll mostly see it as a little word after a noun.",
 'ん':"One stroke: a long slant down, back up, then a curve out to the right.",
})
def W(ch): return {"type":"write","kana":ch,"r":ROM[ch],"tip":TIP[ch],"strokes":strokes(ch)}
def wrap(chars):
    return {"type":"wrap","noAdd":True,"canSay":[{"jp":c,"r":ROM[c],"en":(lambda n:f"{n} stroke"+("" if n==1 else "s"))(len(strokes(c)))} for c in chars]}
intro={"type":"card","tag":"why","title":"Strokes have an order",
 "body":"Each kana is written in a set order: top before bottom, left before right. The order is what makes handwriting look natural, and phones read handwriting by it too. Watch, trace, then write it yourself.",
 "diff":{"english":"Letters are mostly written however feels easy.","japanese":"Every stroke has a fixed order and direction, and its own ending: a stop, a flick, or a sweep."}}
# 1文字ずつ、その字で始まる単語と一緒に。ローマ字はのばす音を2文字（romaji.py と同じ決まり）
WORD={
 'あ':("あめ","ame","rain"),'い':("いぬ","inu","dog"),'う':("うみ","umi","sea"),'え':("えき","eki","station"),'お':("おちゃ","ocha","green tea"),
 'か':("かさ","kasa","umbrella"),'き':("きって","kitte","stamp"),'く':("くつ","kutsu","shoes"),'け':("けさ","kesa","this morning"),'こ':("これ","kore","this"),
 'さ':("さかな","sakana","fish"),'し':("しお","shio","salt"),'す':("すし","sushi","sushi"),'せ':("せんせい","sensee","teacher"),'そ':("それ","sore","that"),
 'た':("たまご","tamago","egg"),'ち':("ちず","chizu","map"),'つ':("つくえ","tsukue","desk"),'て':("てがみ","tegami","letter"),'と':("とけい","tokee","clock"),
 'な':("なまえ","namae","name"),'に':("にほん","nihon","Japan"),'ぬ':("ぬいぐるみ","nuigurumi","stuffed toy"),'ね':("ねこ","neko","cat"),'の':("のみもの","nomimono","drink"),
 'は':("はな","hana","flower"),'ひ':("ひと","hito","person"),'ふ':("ふくろ","fukuro","bag"),'へ':("へや","heya","room"),'ほ':("ほん","hon","book"),
 'ま':("まど","mado","window"),'み':("みず","mizu","water"),'む':("むし","mushi","bug"),'め':("めがね","megane","glasses"),'も':("もも","momo","peach"),
 'や':("やま","yama","mountain"),'ゆ':("ゆき","yuki","snow"),'よ':("よる","yoru","night"),
 'ら':("らいねん","rainen","next year"),'り':("りんご","ringo","apple"),'る':("るす","rusu","not at home"),'れ':("れいぞうこ","reezooko","fridge"),'ろ':("ろうそく","roosoku","candle"),
 'わ':("わたし","watashi","I, me"),
 'を':("みずをください","mizu o kudasai","Water, please."),
 'ん':("ほん","hon","book"),
}
LEAD={'を':"を never starts a word. It goes right after the thing, and sounds like お:",'ん':"ん never starts a word. It comes at the end or in the middle:"}
ORDER="あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをん"
def W2(ch):
    w=W(ch); jp,r,en=WORD[ch]
    w["word"]={"jp":jp,"r":r,"en":en}
    w["lead"]=LEAD.get(ch,f"{ch} starts")
    return w
d["parts"]=[x for x in d["parts"] if x["id"]!="write"]
d["units"]=[x for x in d["units"] if x["id"]!="w-hira"]
d["lessons"]=[l for l in d["lessons"] if not l["id"].startswith("w-")]
# 各レッスンのまとめの前に、1文字ずつ（あいうえお順）。最初の1回だけ「書き順がある」の説明を先に
for k,ch in enumerate(ORDER):
    if k>=len(d["lessons"]): break
    st=d["lessons"][k]["steps"]
    at=len(st)-1 if st and st[-1]["type"]=="wrap" else len(st)
    ins=([intro] if k==0 else [])+[W2(ch)]
    st[at:at]=ins
    d["lessons"][k]["minutes"]=d["lessons"][k].get("minutes",2)+1
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok",sum(1 for l in d["lessons"] for x in l["steps"] if x["type"]=="write"),len(d["lessons"]))
