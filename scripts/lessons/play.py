# 触って試すカード：メトロノーム（tap）、ピッチをなぞる（trace）、レジ（register）。visuals.py のあと、writing.py の前に通す
import json, sys
p=sys.argv[1]; d=json.load(open(p)); LS={l["id"]:l for l in d["lessons"]}
def M(s): return [[k,r,1 if h=="*" else 0] for k,r,h in (x.split(":")+[""] if x.count(":")==1 else x.split(":") for x in s.split())]
def W(label,en,m,note): return {"label":label,"en":en,"m":M(m),"note":note}
def ins(lid,after,card):
    st=LS[lid]["steps"]; st.insert(after,card)
ins("l-bar",1,{"type":"card","title":"Tap the beats","body":"Every slot gets one beat, including the long ー. Tap along with the clicks.",
  "tap":{"bpm":92,"words":[W("ビル","building","ビ:bi ル:ru","Two beats: ビ・ル."),W("ビール","beer","ビ:bi ー:i:* ル:ru","Three beats: the ー holds the i for a whole beat.")]}})
ins("l-tsu",1,{"type":"card","title":"Tap the silent beat","body":"っ is a beat with no sound. Keep tapping through it, so the word gets its full length.",
  "tap":{"bpm":92,"words":[W("きて","come","き:ki て:te","Two beats: き・て."),W("きって","stamp","き:ki っ:hold て:te","Three beats. The middle one is silent, but it still takes its time.")]}})
ins("n-slot",1,{"type":"card","title":"Tap the ん beat","body":"ん is a beat of its own, not part of the sound before it.",
  "tap":{"bpm":92,"words":[W("こな","flour","こ:ko な:na","Two beats: こ・な."),W("こんな","this kind of","こ:ko ん:n:* な:na","Three beats: ん gets its own.")]}})
def T(label,r,en,m,h,explain): return {"label":label,"r":r,"en":en,"m":[x.split(":") for x in m.split()],"h":h,"explain":explain}
mel={"id":"p-melody","title":"Phrases have a melody","goal":"Hear how a whole phrase goes up and down, and draw it.","minutes":3,"unit":"pitch","steps":[
 {"type":"card","tag":"why","title":"The tune, not the stress","body":"In English you punch one syllable. In Japanese a phrase has a tune: it usually goes up after the first beat, stays up, and drops once near the end. Getting the tune right matters more than any single sound.",
  "diff":{"english":"Stress: one syllable is louder and longer.","japanese":"Pitch: beats are just higher or lower, all the same length."}},
 {"type":"card","title":"Draw おはようございます","body":"Listen, then draw the tune.","trace":T("おはようございます","ohayoo gozaimasu","good morning","お:o は:ha よ:yo う:o ご:go ざ:za い:i ま:ma す:su",[0,1,1,1,1,1,1,1,0],"Up after お, then a long flat top, and down only on the last す."),"say":"おはようございます"},
 {"type":"card","title":"Draw すみません","body":"Same shape, shorter.","trace":T("すみません","sumimasen","excuse me","す:su み:mi ま:ma せ:se ん:n",[0,1,1,1,0],"Low, up, flat, then down on ん."),"say":"すみません"},
 {"type":"card","title":"Draw はじめまして","body":"This one drops a little earlier.","trace":T("はじめまして","hajimemashite","nice to meet you","は:ha じ:ji め:me ま:ma し:shi て:te",[0,1,1,1,0,0],"Up after は, and down from し. The drop lands earlier here."),"say":"はじめまして"},
 {"type":"wrap","canSay":[{"jp":"おはようございます","r":"ohayoo gozaimasu","en":"good morning"},{"jp":"すみません","r":"sumimasen","en":"excuse me"},{"jp":"はじめまして","r":"hajimemashite","en":"nice to meet you"}]}]}
i=[l["id"] for l in d["lessons"]].index("p-q"); d["lessons"].insert(i+1,mel)
def R(yen,say,r): return {"yen":yen,"say":say,"r":r}
st=LS["i-hundreds"]["steps"]; st.insert(len(st)-1,{"type":"card","title":"At the register","body":"Hear the price, then put the money in the tray and pay.",
 "register":{"rounds":[R(100,"ひゃくえんです。","hyaku en desu."),R(120,"ひゃくにじゅうえんです。","hyaku nijuu en desu."),R(350,"さんびゃくごじゅうえんです。","sanbyaku gojuu en desu."),R(680,"ろっぴゃくはちじゅうえんです。","roppyaku hachijuu en desu.")]}})
st=LS["i-big"]["steps"]; st.insert(len(st)-1,{"type":"card","title":"A bigger bill","body":"Now with せん. Listen for the thousands first.",
 "register":{"rounds":[R(1200,"せんにひゃくえんです。","sen nihyaku en desu."),R(1580,"せんごひゃくはちじゅうえんです。","sen gohyaku hachijuu en desu."),R(3000,"さんぜんえんです。","sanzen en desu.")]}})
json.dump(d,open(p,"w"),ensure_ascii=False,indent=1)
print("ok",len(d["lessons"]))
