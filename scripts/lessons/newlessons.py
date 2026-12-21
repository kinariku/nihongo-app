# 足りなかった回：カタカナ語クイズ、街の看板、ていねい／くだけた、本当の速さ。play.py のあと、reorder.py の前に通す
import json, sys
p=sys.argv[1]; d=json.load(open(p))
def L(jp,r,en): return {"jp":jp,"r":r,"en":en}
def ck(prompt,choices,answer,explain,play=None):
    c={"prompt":prompt,"choices":choices,"answer":answer,"explain":explain}
    if play: c["play"]=play
    return c
def E(*xs): return [{"en":x} for x in xs]
def J(jp,r): return {"jp":jp,"r":r}
def wrap(lines): return {"type":"wrap","canSay":lines}
new=[]
# カタカナ語：めくって当てて、左右に振り分ける
Q=lambda jp,r,en,note="": {"jp":jp,"r":r,"en":en,"note":note}
new.append({"id":"b-quiz","title":"Guess the English","goal":"Read katakana words and guess the English inside.","minutes":3,"unit":"",
 "steps":[
  {"type":"card","title":"Say it, then guess","body":"Say each word out loud. The English is usually hiding in the sound. Tap to check, then swipe right if you got it, left if not.",
   "deck":[Q("マクドナルド","makudonarudo","McDonald's"),Q("アイスクリーム","aisukuriimu","ice cream"),Q("ハンバーガー","hanbaagaa","hamburger"),
           Q("スターバックス","sutaabakkusu","Starbucks"),Q("パソコン","pasokon","personal computer","Cut down to the first parts: pa-so-kon."),
           Q("エアコン","eakon","air conditioner","air + con, cut short."),Q("ペットボトル","pettobotoru","plastic bottle","From PET, the plastic."),
           Q("コンセント","konsento","power socket","A trap: not “consent”."),Q("マンション","manshon","apartment block","A trap: not a mansion."),
           Q("サラリーマン","sarariiman","office worker","Made in Japan from salary + man.")]},
  {"type":"card","title":"Not quite English","body":"Some katakana words were built in Japan and don't exist in English.","show":[L("コンセント","konsento","power socket"),L("サラリーマン","sarariiman","office worker")],
   "check":ck("Your phone is dead. You look for a…",[J("コンセント","konsento"),J("マンション","manshon"),J("エアコン","eakon")],0,"コンセント: the socket in the wall.")},
  wrap([L("パソコン","pasokon","computer"),L("エアコン","eakon","air conditioner"),L("コンセント","konsento","power socket")])]})
# 街の看板：さわるとめくれて読み方が出る
S=lambda kanji,kana,r,en,tone: {"text":kanji,"kana":kana,"r":r,"en":en,"tone":tone}
new.append({"id":"s-signs","title":"Signs around you","goal":"Read the signs you'll see on day one.","minutes":3,"unit":"",
 "steps":[
  {"type":"card","title":"Tap a sign","body":"These are on every street and station. Tap a sign to hear it and see what it means.",
   "signs":[S("出口","でぐち","deguchi","exit","green"),S("入口","いりぐち","iriguchi","entrance","green"),S("トイレ","トイレ","toire","toilet","blue"),
            S("駅","えき","eki","station","blue"),S("営業中","えいぎょうちゅう","eegyoochuu","open","red"),S("準備中","じゅんびちゅう","junbichuu","not open yet","gray"),
            S("押","おす","osu","push","gray"),S("引","ひく","hiku","pull","gray")]},
  {"type":"card","title":"Which door?","body":"",
   "check":ck("The door says 引. You…",E("pull it","push it","wait"),0,"引 (ひく): pull. 押 (おす) is push.")},
  {"type":"card","title":"Can you go in?","body":"",
   "check":ck("The shop sign says 準備中. It's…",E("not open yet","open","closed for good"),0,"準備中: getting ready. Come back a little later.")},
  wrap([L("でぐち","deguchi","exit"),L("トイレ","toire","toilet"),L("えき","eki","station")])]})
# ていねい／くだけた：スイッチで全部が入れ替わる
T=lambda pj,pr,cj,cr,en: {"polite":{"jp":pj,"r":pr},"casual":{"jp":cj,"r":cr},"en":en}
new.append({"id":"t-twins","title":"Polite and casual","goal":"Hear each phrase in its polite and its casual form.","minutes":3,"unit":"",
 "steps":[
  {"type":"card","tag":"diff","title":"Two forms of everything","body":"In English you change your tone. In Japanese the words change: a longer polite form for shops, work and new people, a short casual one for friends. Flip the switch.",
   "twins":[T("ありがとうございます","arigatoo gozaimasu","ありがとう","arigatoo","thank you"),T("おはようございます","ohayoo gozaimasu","おはよう","ohayoo","good morning"),
            T("すみません","sumimasen","ごめん","gomen","sorry"),T("だいじょうぶです","daijoobu desu","だいじょうぶ","daijoobu","it's fine"),
            T("そうです","soo desu","そう","soo","that's right")]},
  {"type":"card","title":"To a friend","body":"",
   "check":ck("You bump into your friend. You say…",[J("ごめん","gomen"),J("すみません","sumimasen")],0,"ごめん with friends. すみません with strangers.")},
  {"type":"card","title":"To a shop clerk","body":"",
   "check":ck("The clerk hands you your change. You say…",[J("ありがとうございます","arigatoo gozaimasu"),J("ありがとう","arigatoo")],0,"Use the long one with staff and people you don't know.")},
  wrap([L("ありがとう","arigatoo","thanks (friends)"),L("ごめん","gomen","sorry (friends)"),L("おはよう","ohayoo","morning (friends)")])]})
# 本当の速さ：書くとこう、聞くとこう
F=lambda full,fr,fast,fsr,en: {"full":{"jp":full,"r":fr},"fast":{"jp":fast,"r":fsr},"en":en}
new.append({"id":"f-fast","title":"Real speed","goal":"Hear how people really shorten words when they talk.","minutes":3,"unit":"",
 "steps":[
  {"type":"card","tag":"why","title":"Written vs heard","body":"In real talk, sounds get squeezed. Tap each side to hear the textbook form and the form people actually say.",
   "fast":[F("たべています","tabete imasu","たべてます","tabete masu","I'm eating"),F("ではないです","dewa nai desu","じゃないです","janai desu","it isn't"),
           F("わかりません","wakarimasen","わかんない","wakannai","I don't get it (casual)"),F("そうですね","soo desu ne","そっすね","sossu ne","yeah, right (very casual)")]},
  {"type":"card","title":"Which did you hear?","body":"",
   "check":ck("Listen. Which one was it?",[J("わかんない","wakannai"),J("わかりません","wakarimasen")],0,"わかんない: the fast, casual form.",play="わかんない")},
  wrap([L("たべてます","tabete masu","I'm eating"),L("じゃないです","janai desu","it isn't")])]})
ids={l["id"] for l in d["lessons"]}
for l in new:
    if l["id"] not in ids: d["lessons"].append(l)
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok",len(d["lessons"]))
