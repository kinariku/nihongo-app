import json, sys
p=sys.argv[1]; d=json.load(open(p))
def L(jp,r,en=None):
    x={"jp":jp,"r":r}
    if en: x["en"]=en
    return x
def E(*xs): return [{"en":x} for x in xs]
def ck(prompt,choices,answer,explain,play=None):
    c={"prompt":prompt,"choices":choices,"answer":answer,"explain":explain}
    if play: c["play"]=play
    return c
VMAP={"en":[
 {"w":"see","x":0.08,"y":0.08},{"w":"sit","x":0.2,"y":0.24},{"w":"day","x":0.14,"y":0.4,"slide":True},
 {"w":"pet","x":0.26,"y":0.56},{"w":"cat","x":0.16,"y":0.8},{"w":"bird","x":0.47,"y":0.42},
 {"w":"about","x":0.48,"y":0.58},{"w":"cup","x":0.63,"y":0.7},{"w":"father","x":0.56,"y":0.93},
 {"w":"thought","x":0.88,"y":0.76},{"w":"go","x":0.9,"y":0.44,"slide":True},{"w":"put","x":0.74,"y":0.26},{"w":"food","x":0.9,"y":0.08}],
 "jp":[{"k":"い","r":"i","x":0.13,"y":0.13},{"k":"え","r":"e","x":0.3,"y":0.47},{"k":"あ","r":"a","x":0.45,"y":0.86},{"k":"お","r":"o","x":0.8,"y":0.52},{"k":"う","r":"u","x":0.66,"y":0.16}]}
COMP=[{"jp":"あ","r":"a","like":"spa, father (short)","unlike":"cat, cake"},
      {"jp":"い","r":"i","like":"see (short)","unlike":"sit, eye"},
      {"jp":"う","r":"u","like":"food, with flat lips","unlike":"cute, cup"},
      {"jp":"え","r":"e","like":"pet, bed","unlike":"day, see"},
      {"jp":"お","r":"o","like":"more (no oo at the end)","unlike":"go, cow"}]
five={"id":"v-five","title":"Five vowels, next to English","goal":"See where the five Japanese vowels sit among the English ones.","minutes":2,"unit":"vowels","steps":[
 {"type":"card","title":"English has about 15. Japanese has 5.","body":"A rough map of where your tongue sits. Gray: English vowels, by key word. Coral: the five Japanese vowels. Tap a coral one to hear it.","vmap":VMAP},
 {"type":"card","tag":"diff","title":"Five fixed points","diff":{"english":"Spelling hides the sound: the a in cat, cake, car and about are four different vowels, and day and go slide between two.","japanese":"Each kana is one fixed point on the map, and it never slides. あ is always a, wherever you see it."}},
 {"type":"card","title":"Your closest English cousin","body":"Each Japanese vowel has an English word that's close, and a few that trap you.","compare":COMP},
 {"type":"card","title":"The sake trap","show":[L("さけ","sake","rice wine")],"check":ck("The e in sake sounds like…",E("e in pet","ay in day","ee in see"),0,"Sa-ke, with the e of pet. Not “saki”, not “sakay”.",play="さけ")},
 {"type":"card","title":"The karaoke trap","show":[L("カラオケ","karaoke","karaoke")],"check":ck("How many vowels do you say in karaoke?",E("4: ka-ra-o-ke","3: ca-ree-okey"),0,"Every vowel is said, each one steady: ka-ra-o-ke.",play="カラオケ")},
 {"type":"card","title":"Which vowel?","check":ck("Listen. Which vowel comes first?",E("a","e","o"),0,"あめ starts with あ: the a of spa.",play="あめ")},
 {"type":"card","title":"Which vowel?","check":ck("Listen. Which vowel comes first?",E("e","i","a"),0,"えき starts with え: the e of pet.",play="えき")},
 {"type":"card","title":"Say all five","body":"One steady sound each, all the same length.","show":[L("あいうえお","a i u e o")],"say":"あいうえお"},
]}
five["steps"].append({"type":"wrap","canSay":[L("さけ","sake","rice wine"),L("カラオケ","karaoke","karaoke"),L("あめ","ame","rain"),L("えき","eki","station")]})
glide_extra={"type":"card","title":"Go vs ご","body":"English “go” slides: goh-oo. Japanese ご stays on o.","show":[L("ご","go","five"),L("で","de","at, by")],"check":ck("Listen. Which is it closer to?",E("“go” cut short, no oo","“go” as in English"),0,"ご holds o, with nothing after it.",play="ご")}
for i,l in enumerate(d["lessons"]):
    if l["id"]=="v-five": d["lessons"][i]=five
    if l["id"]=="v-glide":
        l["steps"].insert(1,glide_extra)
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok")
