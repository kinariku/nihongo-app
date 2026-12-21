# 音の回とフレーズの回を交互に並べ、6回ずつの「ステージ」にまとめる。play.py のあと、writing.py の前に通す
import json, sys
p=sys.argv[1]; d=json.load(open(p)); LS={l["id"]:l for l in d["lessons"]}
# ステージごとに、音の回とフレーズの回をほぼ交互に
STAGES=[
 ("st1","Yes, please, no thanks","The five vowels, and the three replies you'll use most.",["v-five","r-hai","v-u","r-onegai","v-glide","r-daijoubu"]),
 ("st2","Hello and thank you","Long sounds, greetings, and the polite and casual pairs.",["l-bar","g-hello","l-hira","g-thanks","l-oue","g-sumimasen","t-twins"]),
 ("st3","Asking for things","Small っ and pitch, and how to ask for what you want.",["l-tsu","k-kudasai","p-ame","k-sumimasen","p-hashi","d-desu"]),
 ("st4","It is, it isn't","The melody of a phrase, and です・か・じゃない.",["p-q","d-ka","p-melody","j-janai","n-slot","j-fix"]),
 ("st5","This and that","ん and ら, and pointing at things.",["n-end","ko-kosoa","n-shape","ko-nan","c-ra","no-no"]),
 ("st6","Whose is it?","Tricky consonants, and の and も.",["c-rl","no-link","c-fu","no-you","c-tsu","mo-mo"]),
 ("st7","How much?","Quiet vowels, borrowed words, and paying at the register.",["q-quiet","i-ikura","b-vowel","i-ten","b-sounds","i-hundreds","b-quiz","i-big"]),
 ("st8","Reading around you","Signs, the three scripts, and Japanese at real speed.",["b-short","s-signs","b-meaning","s-hira","s-kata","s-kanji","s-space","f-fast"]),
]
order=[x for st in STAGES for x in st[3]]
missing=[l["id"] for l in d["lessons"] if l["id"] not in order]; extra=[x for x in order if x not in LS]
assert not missing and not extra,(missing,extra)
for sid,_,_,ids in STAGES:
    for x in ids: LS[x]["unit"]=sid
d["parts"]=[{"id":"start","title":"Start talking"},{"id":"around","title":"Get around"}]
d["units"]=[{"id":sid,"title":f"Stage {i+1} · {t}","goal":g,"part":"start" if i<4 else "around"} for i,(sid,t,g,_) in enumerate(STAGES)]
d["lessons"]=[LS[x] for x in order]
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok",len(order))
