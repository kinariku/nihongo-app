import json, sys
p=sys.argv[1]; d=json.load(open(p))
LS={l["id"]:l for l in d["lessons"]}
def mo(s):  # "ビ:bi ー:i ル:ru" -> [["ビ","bi",0],...]; a trailing * marks the slot to notice
    out=[]
    for x in s.split():
        k,r=x.split(":"); hl=r.endswith("*") or k=="ー"
        out.append([k,r.rstrip("*"),1 if hl else 0])
    return out
def B(label,en,m): return {"label":label,"en":en,"m":mo(m)}
def P(label,en,m,h): return {"label":label,"en":en,"m":mo(m),"h":h}
def M(en,jp,r): return {"en":en,"jp":jp,"r":r}
def first_card(lid):
    return next(s for s in LS[lid]["steps"] if s["type"]=="card")
V={
 "l-bar":("beats",[B("ビル","building","ビ:bi ル:ru"),B("ビール","beer","ビ:bi ー:i ル:ru"),B("コピー","copy","コ:ko ピ:pi ー:i"),B("コーヒー","coffee","コ:ko ー:o ヒ:hi ー:i")]),
 "l-hira":("beats",[B("おばさん","aunt","お:o ば:ba さ:sa ん:n"),B("おばあさん","grandmother","お:o ば:ba あ:a* さ:sa ん:n"),B("ゆき","snow","ゆ:yu き:ki"),B("ゆうき","courage","ゆ:yu う:u* き:ki")]),
 "l-tsu":("beats",[B("きて","come","き:ki て:te"),B("きって","stamp","き:ki っ:hold て:te"),B("さか","slope","さ:sa か:ka"),B("さっか","writer","さ:sa っ:hold か:ka")]),
 "n-slot":("beats",[B("こな","flour","こ:ko な:na"),B("こんな","this kind of","こ:ko ん:n* な:na"),B("ほん","book","ほ:ho ん:n*")]),
 "p-ame":("pitch",[P("雨","rain","あ:a め:me",[1,0]),P("飴","candy","あ:a め:me",[0,1])]),
 "p-hashi":("pitch",[P("箸","chopsticks","は:ha し:shi",[1,0]),P("橋","bridge","は:ha し:shi",[0,1])]),
 "p-q":("pitch",[P("これです。","it's this","こ:ko れ:re で:de す:su",[0,1,1,1]),P("これですか？","is it this?","こ:ko れ:re で:de す:su か:ka",[0,1,1,1,2])]),
 "b-vowel":("morph",[M("bus","バス","bas{u}"),M("ice","アイス","ais{u}"),M("test","テスト","tes{u}t{o}"),M("bed","ベッド","be{d}d{o}"),M("taxi","タクシー","tak{u}shii")]),
 "b-sounds":("morph",[M("hotel","ホテル","hote{ru}"),M("rice","ライス","{r}ais{u}"),M("milk","ミルク","mi{ru}k{u}"),M("video","ビデオ","{b}ideo")]),
 "b-short":("morph",[M("convenience store","コンビニ","konbini"),M("smartphone","スマホ","sumaho"),M("remote control","リモコン","rimokon")]),
}
for lid,(kind,data) in V.items():
    c=first_card(lid); c[kind]=data
    labels={x.get("label") or x.get("jp") for x in data}
    if "show" in c:
        rest=[x for x in c["show"] if x["jp"].rstrip("。？") not in {l.rstrip("。？") for l in labels}]
        if rest: c["show"]=rest
        else: del c["show"]
first_card("b-vowel").pop("show",None)
# これ・それ・あれ: the same map on the three intro cards, each lighting its own zone
Z=[{"word":"これ","r":"kore","where":"near me"},{"word":"それ","r":"sore","where":"near you"},{"word":"あれ","r":"are","where":"over there"}]
ZB=["Anything in your own space: in your hand, on your desk, on your plate.","Anything in the other person's space, even if they are standing right next to you.","Anything in neither space: across the room, across the street, in the sky."]
k=0
for s in LS["ko-kosoa"]["steps"]:
    if s["type"]=="card" and k<3:
        s["zones"]=Z; s["focus"]=k
        s.pop("show",None)
        s["body"]=ZB[k]
        k+=1
# vowel map: hand-placed so no label touches a circle or another label (viewBox 320x232)
vm={"en":[
 {"w":"see","x":58,"y":33,"at":"b"},{"w":"sit","x":112,"y":62,"at":"r"},{"w":"bed","x":94,"y":138,"at":"r"},
 {"w":"cat","x":124,"y":188,"at":"r"},{"w":"cup","x":208,"y":132,"at":"r"},{"w":"father","x":288,"y":196,"at":"l"},
 {"w":"thought","x":293,"y":152,"at":"l"},{"w":"put","x":262,"y":62,"at":"b"},{"w":"food","x":294,"y":32,"at":"l"}],
 "jp":[{"k":"い","r":"i","x":90,"y":46},{"k":"え","r":"e","x":106,"y":104},{"k":"あ","r":"a","x":196,"y":184},{"k":"お","r":"o","x":272,"y":108},{"k":"う","r":"u","x":226,"y":44}]}
c=LS["v-five"]["steps"][0]
c["vmap"]=vm
c["body"]="Where your tongue sits for each vowel. Gray: English, by a word that has it. Coral: Japanese. Tap one to hear it."

def card(lid,title):
    return next(s for s in LS[lid]["steps"] if s.get("title")==title)
def drop_show(c,words):
    if "show" in c:
        rest=[x for x in c["show"] if x["jp"] not in words]
        if rest: c["show"]=rest
        else: del c["show"]
# quiet vowels: the part in {} is barely said
Q=[M("is","です","des{u}"),M("I like it","すき","s{u}ki")]
c=card("q-quiet","Some vowels go quiet"); c["quiet"]=Q; drop_show(c,{"です","すき"})
c=card("q-quiet","More quiet vowels"); c["quiet"]=[M("did","ました","mash{i}ta"),M("nice to meet you","はじめまして","hajimemash{i}te")]; drop_show(c,{"ました","はじめまして"})
# three scripts in one line
S=[{"t":"日本","r":"nihon","k":"kanji"},{"t":"の","r":"no","k":"hiragana"},{"t":"コーヒー","r":"koohii","k":"katakana"}]
card("s-hira","Three scripts in one line")["scripts"]=S
card("s-hira","Three scripts in one line").pop("show",None)
card("s-space","No spaces")["scripts"]=S
# word order: [text, 1 = the part to notice]
card("k-kudasai","The verb comes last")["order"]={"en":[["Give me",1],["a coffee",0]],"jp":[["コーヒー",0],["ください",1]]}
card("j-janai","The “not” comes last")["order"]={"en":[["It's",0],["not",1],["coffee",0]],"jp":[["コーヒー",0],["じゃないです",1]]}
card("mo-mo","Little words go after")["order"]={"en":[["of",1],["Japan",0]],"jp":[["にほん",0],["の",1]]}
c=card("b-meaning","Not only from English")
c["morph"]=[M("Portuguese pão","パン","pan"),M("German Arbeit, “work”","アルバイト","arubaito"),M("French enquête","アンケート","ankeeto"),M("Russian ikra","イクラ","ikura")]
c["tag"]="diff"
# builds where another order or word is natural Japanese too
for s in LS["i-ikura"]["steps"]:
    if s["type"]=="build":
        s["alts"]=[{"a":["これ","いくら","なん","です","か"],"note":"いくらなんですか works too. The なん (from のです) makes it softer, like “so how much is it?”"},
                   {"a":["いくら","です","か","これ"],"note":"いくらですか、これ works too in speech: the thing you're pointing at can come last, as an afterthought."}]
# scenes: no emoji, the place name says enough
for l in d["lessons"]:
    for s in l["steps"]:
        if s["type"]=="scene": s.pop("emoji",None)
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok")
