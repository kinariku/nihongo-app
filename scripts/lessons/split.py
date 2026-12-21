import json, sys
src=json.load(open(sys.argv[1])); OL={l['id']:l for l in src['lessons']}
def L(jp,r,en=None):
    d={"jp":jp,"r":r}
    if en: d["en"]=en
    return d
J=L
def E(*xs): return [{"en":x} for x in xs]
def ck(prompt,choices,answer,explain,play=None):
    d={"prompt":prompt,"choices":choices,"answer":answer,"explain":explain}
    if play: d["play"]=play
    return d
def card(title,body="",show=None,check=None,say=None):
    d={"type":"card","title":title}
    if body: d["body"]=body
    if show: d["show"]=show
    if check: d["check"]=check
    if say: d["say"]=say
    return d
units=[]; lessons=[]
PART={"zero":"Start from zero","talk":"First conversations"}
def U(id,title,goal): units.append({"id":id,"title":title,"goal":goal,"part":"zero" if id in ("vowels","length","n","cons","quiet","pitch","borrowed","scripts","replies") else "talk"})
def M(unit,id,title,goal,src_id,idx,extra=None,name=False,minutes=1):
    o=OL[src_id]; steps=[o['steps'][i] for i in idx]+(extra or [])
    # wrap: lines shown with meanings
    seen=[];
    for s in steps:
        for x in (s.get('show') or []):
            if x.get('en') and x['jp'] not in [y['jp'] for y in seen] and len(x["jp"])<=20 and " " not in x["jp"]: seen.append(x)
    w={"type":"wrap","canSay":seen[:4]}
    ow=o['steps'][-1]
    if name and ow['type']=='wrap': w["name"]=ow["name"]
    steps.append(w)
    lessons.append({"id":id,"title":title,"goal":goal,"minutes":minutes,"unit":unit,"steps":steps})

U("vowels","Vowels","Five clean vowels, the base of every word.")
M("vowels","v-five","Just five vowels","Hear the five vowel sounds.","vowels",[0,1,2,4,7],[card("Which word?","",None,ck("Listen. Which word was it?",[J("あめ","ame"),J("いめ","ime"),J("うめ","ume")],0,"あめ: a-me.",play="あめ"))])
M("vowels","v-u","う: flat lips","Say う without rounding your lips.","vowels",[3,8],[card("Hear it in a word","",[L("くつ","kutsu","shoes"),L("すし","sushi","sushi")],say="すし")])
M("vowels","v-glide","No glide at the end","Hold each vowel steady.","vowels",[6,5,9],[card("Steady or sliding?","",None,ck("Which is the Japanese way to say の?",E("“no”, steady","“noh-oo”, sliding"),0,"Japanese holds one sound: no."))],name=True)

U("length","Length","Held sounds make different words.")
M("length","l-bar","ー stretches a sound","Hear the long bar ー.","long",[0,1],[card("Copy or coffee?","",[L("コピー","kopii","copy"),L("コーヒー","koohii","coffee")],ck("Listen.",E("coffee","copy"),0,"コーヒー holds the コ too: ko-o-hi-i.",play="コーヒー")),card("Say it","Hold the ー for a full slot.",[L("ビール","biiru","beer")],say="ビール")])
M("length","l-hira","Long sounds in hiragana","Hear long vowels written as two kana.","long",[2,3,4,8],name=True)
M("length","l-oue","おう and えい","Know how おう and えい really sound.","long",[6],[card("How does it end?","",None,ck("Listen. How does せんせい end?",E("a long e: sensee","e then i: sen-se-i"),0,"えい is usually a long e.",play="せんせい")),card("Say it","",[L("ありがとう","arigatou","thank you")],say="ありがとう")])
M("length","l-tsu","Small っ","Hear the held breath of っ.","tsu",[0,1,2,3,5,4,6],name=True,minutes=2)

U("n","ん","The sound that hums and changes shape.")
M("n","n-slot","ん holds a slot","Hear the time ん takes.","n",[0,1],[card("Say it","Let the ん hum for a moment.",[L("こんな","konna","this kind of")],say="こんな")])
M("n","n-end","ん at the end","Say a word-final ん the Japanese way.","n",[2],[card("Hear it","",[L("ほん","hon","book"),L("ごはん","gohan","rice, meal")],ck("Listen. Does the tongue touch at the end?",E("No, it's a hum","Yes, like English n"),0,"A soft hum through the nose.",play="ごはん"))])
M("n","n-shape","ん changes shape","Hear ん become m, n or ng.","n",[3,4,5,6,7],name=True,minutes=2)

U("cons","Consonants","Sounds romaji gets wrong.")
M("cons","c-ra","ら is a tap","Make the ら tap.","ra",[0,1,2,3,4,5,7],minutes=2)
M("cons","c-rl","R and L are one sound","See why R and L merge in Japanese.","ra",[6],[card("How would it sound?","",None,ck("How would “lemon” sound?",E("remon","lemon","remonu"),0,"L → the ら tap: remon.")),card("Rice or lice?","",[L("ライス","raisu","rice")],ck("In katakana, “rice” and “lice” are…",E("both ライス","two different words"),0,"One sound covers both."))],name=True)
M("cons","c-fu","ふ is a gentle blow","Make ふ without your teeth.","futsu",[0,1])
M("cons","c-tsu","つ is ts","Start a word with ts.","futsu",[2,3])

U("quiet","Quiet vowels","Vowels you see but don't hear.")
M("quiet","q-quiet","Quiet い and う","Hear vowels that disappear.","futsu",[4,5,6,7],name=True)

U("pitch","Pitch","High and low, not loud and soft.")
M("pitch","p-ame","雨 and 飴","Hear pitch tell two words apart.","pitch",[0,1,2,4])
M("pitch","p-hashi","箸 and 橋","Hear the same pattern in another pair.","pitch",[3,5])
M("pitch","p-q","Questions rise","Hear a question go up at the end.","pitch",[6],[card("Question or statement?","",None,ck("Listen.",E("question","statement"),0,"It rose on か.",play="これですか？"))],name=True)

U("borrowed","Borrowed words","English you already know, in Japanese sounds.")
M("borrowed","b-vowel","Add a vowel","Hear the vowel added to English words.","known",[0,1,2,7])
M("borrowed","b-sounds","L, R, th, v","Hear how missing sounds are swapped.","known",[3,4])
M("borrowed","b-short","Shortened words","Recognise cut-down words.","known",[5],[card("What is it?","",[L("パソコン","pasokon","PC (personal computer)")],ck("Listen.",E("computer","passport","person"),0,"パソコン: personal computer.",play="パソコン"))])
M("borrowed","b-meaning","Shifted meanings","Spot borrowed words that changed meaning.","known",[6],[card("Not only from English","がいらいご means words from abroad, and plenty came before English did: Portuguese traders in the 1500s, Dutch scholars, German doctors, French and Russian too. They're written in katakana all the same, and some changed meaning on the way.",None,None),card("What is it?","",None,ck("アルバイト comes from…",E("German","English"),0,"German Arbeit, “work”. In Japan it means a part-time job.")),card("What is it?","",None,ck("マンション means…",E("an apartment block","a mansion"),0,"A normal apartment building.")),card("What is it?","",None,ck("スマートな人 usually means…",E("someone slim or smooth and polished","someone very intelligent"),0,"スマート is slim, or smooth: スマートな対応 is a polished way of handling things. For intelligent, people say 頭がいい."))],name=True)

U("scripts","Scripts","Three ways to write, and what each is for.")
M("scripts","s-hira","Hiragana","Recognise the round script.","scripts",[0,1])
M("scripts","s-kata","Katakana","Recognise the angular script.","scripts",[2],[card("Which one?","",None,ck("Which one is katakana?",[J("ホテル","hoteru"),J("ありがとう","arigatou"),J("日本","nihon")],0,"Straight lines: ホテル."))])
M("scripts","s-kanji","Kanji","Know what kanji are for.","scripts",[3],[card("Which one?","",None,ck("Which one is written in kanji?",[J("日本","nihon"),J("にほん","nihon"),J("ニホン","nihon")],0,"日本: two kanji, sun and origin."))])
M("scripts","s-space","No spaces, and romaji","Read a line with no spaces.","scripts",[4,5],name=True)

U("replies","Replies","Answer offers before you know any nouns.")
M("replies","r-hai","はい","Use はい, and know what it agrees with.","replies",[1,6],[card("What does はい mean here?","",None,ck("“ふくろ、いりませんか。” (Don't you need a bag?) “はい.” means…",E("Right, I don't need one.","Yes, I need one."),0,"はい agrees with the question as asked."))])
M("replies","r-onegai","おねがいします","Say yes, please.","replies",[0,2,4])
M("replies","r-daijoubu","だいじょうぶです","Say no, thanks, softly.","replies",[3,5,7,8],name=True)

U("greet","Greetings","Hello, thanks and すみません.")
M("greet","g-hello","Hello by the clock","Pick the greeting for the time of day.","hello",[0,1,2,3,4,10],minutes=2)
M("greet","g-thanks","Thank you, two sizes","Choose casual or polite thanks.","hello",[5],[card("Say it","",[L("ありがとうございます","arigatou gozaimasu","thank you")],say="ありがとうございます")])
M("greet","g-sumimasen","すみません","Use one word for excuse me, sorry and thanks.","hello",[6,7,8,9],name=True)

U("ask","Asking for things","Order anything with ください.")
M("ask","k-kudasai","Thing + ください","Ask for things.","kudasai",[0,1,2,3,4,5,6,8,9],minutes=2)
M("ask","k-sumimasen","すみません first","Get attention, then ask.","kudasai",[7,10],name=True)

U("is","Saying what it is","です, か and じゃないです.")
M("is","d-desu","Word + です","Say what something is.","desu",[0,1,2,3,4,7])
M("is","d-ka","Ask with か","Turn it into a question.","desu",[5,6,8],name=True)
M("is","j-janai","Word + じゃないです","Say what it isn't.","janai",[0,1,2,3,4,7])
M("is","j-fix","Not X, it's Y","Correct someone.","janai",[5,6],[card("Fix it","",None,ck("Your order is tea, but they bring coffee. You say…",[J("コーヒーじゃないです。おちゃです。","koohii janai desu. ocha desu."),J("コーヒーです。おちゃじゃないです。","koohii desu. ocha janai desu.")],0,"What it isn't, then what it is."))],name=True)

U("point","Pointing","これ, それ, あれ and なん.")
M("point","ko-kosoa","これ・それ・あれ","Point at things by whose side they're on.","kore",[0,1,2,3,4,5,6,7],minutes=2)
M("point","ko-nan","What is it?","Ask what something is.","kore",[8,9,10],name=True)

U("whose","Whose and too","の and も.")
M("whose","no-no","A の B","Say whose it is.","no",[0,1,2,3,5,7])
M("whose","no-link","の links nouns","Describe one noun with another.","no",[4],[card("Which one?","",None,ck("“Japanese beer” is…",[J("にほんのビール","nihon no biiru"),J("ビールのにほん","biiru no nihon")],0,"The describing word comes first."))])
M("whose","no-you","Names, not “you”","Talk to someone without あなた.","no",[6],[card("Which is natural?","",None,ck("Asking Kim if it's Kim's umbrella:",[J("キムさんのかさですか。","kimu-san no kasa desu ka."),J("あなたのかさですか。","anata no kasa desu ka.")],0,"Use the name with さん."))],name=True)
M("whose","mo-mo","Word + も","Say “too”.","mo",[0,1,2,3,4,5,6],name=True)

U("price","Numbers and prices","Ask how much, and understand the answer.")
M("price","i-ikura","いくらですか","Ask the price.","ikura",[0,1,10])
M("price","i-ten","1 to 10","Count from 1 to 10.","ikura",[2,3,4])
M("price","i-hundreds","Hundreds","Hear hundreds, sound changes included.","ikura",[5,6,8])
M("price","i-big","Thousands and まん","Read big prices.","ikura",[7,9],name=True)

for l in lessons:
    assert len([s for s in l['steps'] if s['type']!='wrap'])>=2, l['id']
json.dump({"version":4,"parts":[{"id":k,"title":v} for k,v in PART.items()],"units":units,"lessons":lessons},open(sys.argv[2],'w'),ensure_ascii=False,indent=1)
print(len(units),len(lessons),[ (l['id'],len(l['steps'])) for l in lessons if len(l['steps'])<4])
