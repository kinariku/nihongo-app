import json, sys
def L(jp, r, en=None):
    d={"jp":jp,"r":r}
    if en: d["en"]=en
    return d
J=L
def E(*xs): return [{"en":x} for x in xs]
def line(who, jp, r, en): return {"who":who,"jp":jp,"r":r,"en":en}
def scene(place, emoji, lines): return {"type":"scene","place":place,"emoji":emoji,"lines":lines}
def ck(prompt, choices, answer, explain, play=None):
    d={"prompt":prompt,"choices":choices,"answer":answer,"explain":explain}
    if play: d["play"]=play
    return d
def card(title, body="", show=None, check=None, say=None, diff=None, tag=None):
    d={"type":"card","title":title}
    if tag: d["tag"]=tag
    if body: d["body"]=body
    if show: d["show"]=show
    if diff: d["diff"]={"english":diff[0],"japanese":diff[1]}
    if check: d["check"]=check
    if say: d["say"]=say
    return d
def why(title, body, show=None): return card(title, body, show, tag="why")
def notlike(title, english, japanese, show=None): return card(title, "", show, diff=(english,japanese), tag="diff")
def sayit(item, body="Listen, then hold the mic and say it. Compare your voice with the model."):
    return card("Say it", body, [item], say=item["jp"], tag="say")
def build(prompt, tiles, answer, full):
    return {"type":"build","prompt":prompt,"tiles":[L(a,b) for a,b in tiles],"answer":answer,"full":full}
def wrap(cansay, name): return {"type":"wrap","canSay":cansay,"name":name}
def lesson(id, title, goal, minutes, unit, steps): return {"id":id,"title":title,"goal":goal,"minutes":minutes,"unit":unit,"steps":steps}

Z="zero"; T="talk"
lessons=[
lesson("vowels","Five clean vowels","Hear and say the five sounds every Japanese word is built on.",3,Z,[
 card("Japanese has five vowels","Just five, and each kana always says the same one. Tap each to hear it.",[L("あ","a"),L("い","i"),L("う","u"),L("え","e"),L("お","o")]),
 card("あ: open, like “a” in father","Drop your jaw a little. Short and clean.",[L("あめ","ame","rain")],ck("Which vowel comes first?",E("a","e","o"),0,"あい starts with あ: a.",play="あい")),
 card("い: “ee”, but short","Like “see”, cut short.",[L("いえ","ie","house")],ck("Which vowel comes first?",E("i","e","u"),0,"いえ: i, then e.",play="いえ")),
 card("う: “oo” with flat lips","Don't round or push your lips out. Keep them relaxed, like a quiet “oo”.",[L("うえ","ue","up, above")],say="うえ"),
 card("え: “e” as in pet","Not “ay”. Just “e”, no slide.",[L("えき","eki","station")],ck("Which vowel comes first?",E("e","i","a"),0,"えき starts with え: e.",play="えき")),
 card("お: “o”, held steady","Like the start of “oh”, without the “oo” at the end.",[L("おと","oto","sound")],say="おと"),
 notlike("No glide at the end","Vowels slide: “no” is really “noh-oo”, “day” is “deh-ee”.","Each vowel holds one steady sound. の is just “no”. Keep that, and you already sound less foreign.",[L("の","no")]),
 card("Which word?","",None,ck("Listen. Which word was it?",[J("あおい","aoi"),J("あい","ai"),J("おい","oi")],0,"あおい: a-o-i, three vowels, each one said.",play="あおい")),
 card("Which word?","",None,ck("Listen. Which word was it?",[J("うえ","ue"),J("いえ","ie"),J("え","e")],0,"うえ: u-e. Flat lips on the u.",play="うえ")),
 sayit(L("あいうえお","a i u e o"),"One steady sound each, all the same length."),
 wrap([L("あおい","aoi","blue"),L("いえ","ie","house"),L("うえ","ue","up, above"),L("えき","eki","station")],
   {"jp":"ぼいん","r":"boin","en":"vowels","body":"Five vowels and a handful of consonants make up the whole sound system. It's one of the smallest in the world."}),
]),
lesson("long","Long and short sounds","Hear when a held vowel makes a different word.",3,Z,[
 card("Hold it, and it's a new word","Holding a vowel for one more slot changes the meaning. Katakana marks it with ー.",[L("ビル","biru","building"),L("ビール","biiru","beer")]),
 card("Building or beer?","",None,ck("Listen.",E("beer","building"),0,"The long ー: bi-i-ru.",play="ビール")),
 card("Same idea in hiragana","Hiragana writes the extra slot as another vowel.",[L("おばさん","obasan","aunt"),L("おばあさん","obaasan","grandmother")],ck("Listen. Who is it?",E("grandmother","aunt"),0,"おばあさん holds the あ.",play="おばあさん")),
 card("Snow or courage?","",[L("ゆき","yuki","snow"),L("ゆうき","yuuki","courage")],ck("Listen.",E("snow","courage"),0,"Short ゆ: ゆき, snow.",play="ゆき")),
 card("Picture or yes?","",[L("え","e","picture"),L("ええ","ee","yes (casual)")],ck("Listen.",E("yes (casual)","picture"),0,"Two slots: ええ.",play="ええ")),
 notlike("Length is meaning","Holding a vowel longer is just emphasis: “sooo good”.","A longer vowel is a different word. ビル is a building, ビール is beer."),
 card("おう and えい are long","Written おう and えい are usually said as a long o and a long e.",[L("ありがとう","arigatou","thank you (ends in a long o)"),L("せんせい","sensei","teacher (ends in a long e)")]),
 sayit(L("ビール","biiru","beer")),
 sayit(L("おばあさん","obaasan","grandmother")),
 wrap([L("ビール","biiru","beer"),L("おばあさん","obaasan","grandmother"),L("ゆき","yuki","snow")],
   {"jp":"ちょうおん","r":"chouon","en":"long vowel","body":"One extra slot of the same vowel. Easy to hear once you listen for it."}),
]),
lesson("tsu","The small っ pause","Hear the held breath that a small っ makes.",3,Z,[
 card("っ is a held breath","A small っ isn't said. Get ready for the next sound, hold it for one slot, then let go: ki-(hold)-te.",[L("きて","kite","come"),L("きって","kitte","stamp")]),
 card("Come or stamp?","",None,ck("Listen.",E("stamp","come"),0,"There was a pause: ki-(hold)-te.",play="きって")),
 card("Slope or writer?","",[L("さか","saka","slope"),L("さっか","sakka","writer")],ck("Listen.",E("slope","writer"),0,"No pause: さか.",play="さか")),
 card("Was there or went?","",[L("いた","ita","was there"),L("いった","itta","went")],ck("Listen.",E("went","was there"),0,"The pause: i-(hold)-ta.",play="いった")),
 card("You'll hear it everywhere","",[L("ちょっと","chotto","a little"),L("ざっし","zasshi","magazine")],say="ちょっと"),
 notlike("Double letters mean longer","Double letters don't change length: the tt in “kitten” isn't held.","Romaji doubles the letter (kitte) to show the held slot, and the word really is one slot longer."),
 sayit(L("きって","kitte","stamp")),
 wrap([L("きって","kitte","stamp"),L("ちょっと","chotto","a little")],
   {"jp":"そくおん","r":"sokuon","en":"the small っ","body":"A silent slot. You feel it as a tiny stop before the next sound."}),
]),
lesson("n","ん, the humming n","Hear how ん holds time and changes shape.",4,Z,[
 card("One syllable, two slots","ほん sounds like one syllable, “hon”, and Japanese speakers hear it that way too. But the ん still holds its own slot of time.",[L("ほん","hon","book")]),
 card("Flour or “this kind of”?","The held ん is what keeps these apart.",[L("こな","kona","flour"),L("こんな","konna","this kind of")],ck("Listen.",E("this kind of","flour"),0,"The ん held: ko-n-na.",play="こんな")),
 card("At the end, nothing touches","Your tongue doesn't touch the roof of your mouth. The air hums out through your nose, close to the ng in “sing” without the g.",[L("にほん","nihon","Japan")],say="にほん"),
 card("Before p, b, m it's m","Your lips close because the next sound needs them.",[L("さんぽ","sanpo","a walk (sounds like sampo)"),L("しんぶん","shinbun","newspaper (sounds like shimbun)")],ck("Listen. How does ん sound here?",E("like m","like n","like ng"),0,"Before p: m. sampo.",play="さんぽ")),
 card("Before k, g it's ng","The back of your tongue rises, ready for the k or g.",[L("りんご","ringo","apple"),L("さんか","sanka","joining")],ck("Listen. How does ん sound here?",E("like ng","like m","like n"),0,"Before g: ng. ringo.",play="りんご")),
 card("Before t, d, n it's a plain n","",[L("みんな","minna","everyone"),L("ほんと","honto","really")]),
 notlike("One letter, three shapes","n is one fixed sound: your tongue touches the ridge behind your teeth.","ん takes the shape of whatever comes next: m, n or ng. You don't plan it; your mouth simply gets ready for the next sound."),
 sayit(L("さんぽ","sanpo","a walk")),
 wrap([L("にほん","nihon","Japan"),L("さんぽ","sanpo","a walk"),L("りんご","ringo","apple"),L("みんな","minna","everyone")],
   {"jp":"ん","r":"n","en":"the moraic n","body":"One sound that changes shape, and always one slot long."}),
]),
lesson("ra","ら, the tongue tap","Make the ら sound: not R, not L.",4,Z,[
 card("Not R, not L","Tap the tip of your tongue once, quickly, just behind your top teeth. It's the tt in American “butter” or “water”.",[L("ら り る れ ろ","ra ri ru re ro","one quick tap each")]),
 card("Where you already make it","",None,ck("Which English word has the ら sound?",E("butter (American)","red","love"),0,"The quick tt in American “butter” is a tongue tap, just like ら.")),
 card("ありがとう","One light tap in the middle: a-ri-ga-tou.",[L("ありがとう","arigatou","thank you")],say="ありがとう"),
 card("さくら","",[L("さくら","sakura","cherry blossom")],say="さくら"),
 card("What is it?","",[L("ラーメン","raamen","ramen")],ck("Listen.",E("ramen","lemon","rain"),0,"ラーメン: raa-men.",play="ラーメン")),
 card("To English ears: r, l or d","Because it's so quick, learners hear it differently. Some hear arigatou as “adigato”. Aim for one light tap, not a rolled or curled R.",[L("りんご","ringo","apple")]),
 notlike("One sound where English has two","R and L are different sounds: “rice” and “lice” are different words.","Japanese has one sound in that space, the ら tap. So rice and lice both become ライス, and some Japanese speakers mix up r and l in English."),
 card("What is it?","",None,ck("Listen.",E("car","cream","clam"),0,"くるま: car. One tap on the る.",play="くるま")),
 wrap([L("ありがとう","arigatou","thank you"),L("さくら","sakura","cherry blossom"),L("くるま","kuruma","car"),L("ラーメン","raamen","ramen")],
   {"jp":"らぎょう","r":"ragyou","en":"the ra row","body":"ら り る れ ろ: one tap each. Romaji writes R because it was the nearest English letter."}),
]),
lesson("futsu","ふ, つ and quiet vowels","Make ふ and つ, and hear vowels that disappear.",4,Z,[
 card("ふ is a gentle blow","No teeth on your lip. Round your lips slightly and blow, like cooling hot soup. It sits between f and h.",[L("ふじさん","fujisan","Mt. Fuji")],say="ふじさん"),
 card("Boat or winter?","",[L("ふね","fune","boat"),L("ふゆ","fuyu","winter")],ck("Listen.",E("winter","boat"),0,"ふゆ: winter.",play="ふゆ")),
 card("つ is “ts”, as in cats","English has it only at the end of words. Japanese starts words with it.",[L("つくえ","tsukue","desk"),L("つなみ","tsunami","tsunami")],say="つくえ"),
 card("Moon or like?","",[L("つき","tsuki","moon"),L("すき","suki","I like it")],ck("Listen.",E("moon","I like it"),0,"ts at the start: つき, moon.",play="つき")),
 card("Some vowels go quiet","い and う often go silent between k, s, t, h and p, and at the end of です and ます.",[L("です","desu","is (sounds like dess)"),L("すき","suki","I like it (sounds like ski)")]),
 card("How does it really sound?","",None,ck("How does です usually sound?",E("dess","deh-soo","days"),0,"The う goes quiet: dess.",play="です")),
 card("More quiet vowels","",[L("ました","mashita","did (sounds like mashta)"),L("はじめまして","hajimemashite","nice to meet you (hajimemashte)")],say="はじめまして"),
 notlike("Not every letter is said","Every written vowel is usually said.","Written vowels can disappear in speech. Saying every one fully is what makes Japanese sound like a textbook."),
 wrap([L("ふじさん","fujisan","Mt. Fuji"),L("つくえ","tsukue","desk"),L("です","desu","is"),L("はじめまして","hajimemashite","nice to meet you")],
   {"jp":"むせいか","r":"museika","en":"vowel devoicing","body":"Linguists call the quiet vowels devoiced. Romaji shows them; your ears won't."}),
]),
lesson("pitch","High and low","Hear how pitch, not stress, tells words apart.",3,Z,[
 card("Pitch, not stress","Japanese doesn't make syllables louder. It steps the pitch up or down, and that can change the word.",[L("雨","ame","rain: high → low"),L("飴","ame","candy: low → high")]),
 card("Rain or candy?","",None,ck("Listen.",E("rain","candy"),0,"雨 starts high and drops.",play="雨")),
 card("Rain or candy?","",None,ck("Listen.",E("candy","rain"),0,"飴 starts low and rises.",play="飴")),
 card("Chopsticks or bridge?","",[L("箸","hashi","chopsticks: high → low"),L("橋","hashi","bridge: low → high")],ck("Listen.",E("chopsticks","bridge"),0,"箸 drops after は.",play="箸")),
 notlike("Two notes, not a punch","Stress makes part of a word louder and longer: REcord (a thing) vs reCORD (to do it).","Loudness stays even. The pitch steps between high and low, like two notes on a piano."),
 card("Don't freeze over it","Context almost always tells you which word it is: nobody eats with bridges. Pitch makes you sound natural, so listen for it, but keep talking."),
 card("Questions rise at the end","",[L("これですか","kore desu ka","is it this? (rises on か)")],say="これですか"),
 wrap([L("雨","ame","rain"),L("飴","ame","candy"),L("箸","hashi","chopsticks"),L("橋","hashi","bridge")],
   {"jp":"アクセント","r":"akusento","en":"pitch accent","body":"Where a word steps down. These are Tokyo patterns; other regions can differ."}),
]),
lesson("known","Words you already know","Understand English words said the Japanese way.",4,Z,[
 card("You already know thousands","Everyday Japanese is full of English, said with Japanese sounds.",[L("タクシー","takushii","taxi"),L("ホテル","hoteru","hotel")]),
 card("A vowel after each consonant","Japanese sounds end in a vowel, so English words get one.",[L("バス","basu","bus"),L("アイス","aisu","ice cream")],ck("Listen. What is it?",E("ice cream","eyes","rice"),0,"アイス is short for ice cream.",play="アイス")),
 card("After t and d, it's o","",[L("テスト","tesuto","test"),L("ベッド","beddo","bed")],ck("How would “bed” sound?",E("beddo","bedu","bedi"),0,"After d the added vowel is o: beddo.")),
 card("L and R become the ら tap","",[L("ホテル","hoteru","hotel"),L("ライス","raisu","rice")],ck("How would “milk” sound?",E("miruku","milku","miluku"),0,"L → ら tap, and a vowel after each consonant: mi-ru-ku.")),
 card("th → s, v → b","",[L("サンキュー","sankyuu","thank you"),L("ビデオ","bideo","video")],ck("Listen. What is it?",E("video","bed","radio"),0,"v → b: bideo.",play="ビデオ")),
 card("Long words get cut","Borrowed words are often shortened to their first parts.",[L("コンビニ","konbini","convenience store"),L("スマホ","sumaho","smartphone"),L("リモコン","rimokon","remote control")],ck("Listen. What is it?",E("smartphone","small","summer"),0,"スマホ: sumaho, from sumaatofon (smartphone).",play="スマホ")),
 notlike("Same word, new meaning","You'd expect a borrowed word to keep its English meaning.","Many shift once they arrive. マンション is an apartment block, スマート is about looking slim or doing things smoothly, not about being intelligent, and クレーム is a complaint.",[L("マンション","manshon","apartment block"),L("スマート","sumaato","slim; smooth and polished"),L("クレーム","kureemu","complaint")]),
 card("What is it?","",None,ck("Listen.",E("taxi","tax","ticket"),0,"タクシー: ta-ku-shii.",play="タクシー")),
 wrap([L("タクシー","takushii","taxi"),L("コンビニ","konbini","convenience store"),L("スマホ","sumaho","smartphone"),L("コーヒー","koohii","coffee")],
   {"jp":"がいらいご","r":"gairaigo","en":"borrowed words","body":"Words from other languages, mostly English but also Portuguese, Dutch, German, French and more. Most are written in katakana, and spotting them gives you a big head start."}),
]),
lesson("scripts","Three ways to write","Tell hiragana, katakana and kanji apart.",3,Z,[
 card("Three scripts in one line","You don't need to read them yet, only tell them apart.",[L("日本のコーヒー","nihon no koohii","Japanese coffee")]),
 card("Hiragana: round","Japanese words and the small grammar bits.",[L("の","no"),L("ありがとう","arigatou","thank you")],ck("Which one is hiragana?",[J("の","no"),J("コ","ko"),J("日","nichi")],0,"Round and curvy: の.")),
 card("Katakana: angular","Borrowed words and names from abroad.",[L("コーヒー","koohii","coffee"),L("タクシー","takushii","taxi")],ck("Which script is タクシー in?",E("katakana","hiragana","kanji"),0,"Straight lines, borrowed word: katakana.")),
 card("Kanji: meaning","Characters from Chinese. One character can be a whole idea.",[L("日","nichi","sun, day"),L("本","hon","origin, book"),L("日本","nihon","Japan")],ck("Which one is kanji?",[J("本","hon"),J("ほ","ho"),J("ホ","ho")],0,"本 is a kanji: a whole idea in one character.")),
 notlike("No spaces","Spaces mark every word.","No spaces. The switch between scripts shows where words start: 日本 / の / コーヒー."),
 card("Romaji is a helper","Handy to start, but signs and menus use kana and kanji. You'll move off it step by step.",[L("コンビニ","konbini","convenience store")]),
 wrap([L("日本","nihon","Japan"),L("コーヒー","koohii","coffee")],
   {"jp":"もじ","r":"moji","en":"letters, characters","body":"ひらがな hiragana, カタカナ katakana, かんじ kanji: three scripts, one language."}),
]),
lesson("replies","Yes, no, please","Answer simple offers politely.",4,Z,[
 card("At the counter","You'll hear this at almost every shop.",[L("ふくろ、いりますか。","fukuro, irimasu ka.","Do you need a bag?"),L("おねがいします。","onegai shimasu.","Yes, please.")]),
 card("はい: yes, and more","It also means “I'm listening”, and “here!” when your name is called.",[L("はい","hai","yes")]),
 card("おねがいします: yes, please","Accept an offer, or ask someone to do something for you.",[L("おねがいします","onegai shimasu","yes, please")],say="おねがいします"),
 card("だいじょうぶです: no, thanks","いいえ is correct but can sound blunt. To turn down an offer, say “I'm fine (without it)”.",[L("だいじょうぶです","daijoubu desu","I'm fine, no thanks"),L("いいえ","iie","no")],say="だいじょうぶです"),
 card("You want the bag","",None,ck("The clerk offers a bag. You say…",[J("おねがいします","onegai shimasu"),J("だいじょうぶです","daijoubu desu"),J("いいえ","iie")],0,"おねがいします accepts the offer.")),
 card("You don't want the bag","",None,ck("The softest answer is…",[J("だいじょうぶです","daijoubu desu"),J("おねがいします","onegai shimasu"),J("はい","hai")],0,"だいじょうぶです: I'm fine without it.")),
 notlike("はい agrees with the question","“Don't you need a bag?” “No, I don't.”","ふくろ、いりませんか。 はい means “Right, I don't.” You agree with what was asked.",[L("ふくろ、いりませんか。","fukuro, irimasen ka.","Don't you need a bag?"),L("はい、だいじょうぶです。","hai, daijoubu desu.","Right, I'm fine.")]),
 why("Why Japanese avoids a flat no","A direct no can feel like rejecting the person. So people say something else is fine, or say ちょっと… (“it's a bit…”) and let it trail off.",[L("ちょっと…","chotto…","it's a bit… (a soft no)")]),
 card("Here you go","",[L("どうぞ","douzo","here you go, go ahead")],ck("Listen. What did they say?",E("No thanks, I'm fine","Yes, please","Here you go"),0,"だいじょうぶです turns down an offer.",play="だいじょうぶです。")),
 wrap([L("はい","hai","yes"),L("だいじょうぶです","daijoubu desu","no thanks"),L("おねがいします","onegai shimasu","yes, please"),L("どうぞ","douzo","here you go")],
   {"jp":"へんじ","r":"henji","en":"replies","body":"With these four you can get through most shop counters before you know a single noun."}),
]),
# ---------- First conversations ----------
lesson("hello","Hello, thanks, excuse me","Greet, thank and get someone's attention.",4,T,[
 scene("A café in the morning","☕",[line("Staff","いらっしゃいませ。","irasshaimase.","Welcome!"),line("You","おはようございます。","ohayou gozaimasu.","Good morning."),line("Staff","どうぞ。","douzo.","Here you go."),line("You","ありがとうございます。","arigatou gozaimasu.","Thank you.")]),
 card("Good morning","In the morning, with anyone.",[L("おはようございます","ohayou gozaimasu","good morning")],say="おはようございます"),
 card("Hello","From late morning until dusk.",[L("こんにちは","konnichiwa","hello")]),
 card("Good evening","After dark.",[L("こんばんは","konbanwa","good evening")],ck("8 p.m., at a friend's door. You say…",[J("こんばんは","konbanwa"),J("こんにちは","konnichiwa"),J("おはようございます","ohayou gozaimasu")],0,"After dark: こんばんは.")),
 why("Why は sounds like “wa”","こんにちは is the start of an old sentence: “As for today…”. The は is a marker meaning “as for”, and as a marker it's always said “wa”.",[L("こんにちは","konnichiwa")]),
 card("Thanks, two sizes","ございます is a politeness ending. With staff, coworkers and new people, use the long one.",[L("ありがとう","arigatou","thanks (friends, family)"),L("ありがとうございます","arigatou gozaimasu","thank you (everyone else)")],ck("Thanking a shop clerk:",[J("ありがとうございます","arigatou gozaimasu"),J("ありがとう","arigatou")],0,"Someone you don't know: the long one.")),
 card("すみません 1: excuse me","Calling staff over. Raising a hand with it is normal.",[L("すみません！","sumimasen!","excuse me!")],say="すみません"),
 card("すみません 2: sorry","You bumped into someone.",[L("あ、すみません。","a, sumimasen.","oh, sorry")]),
 card("すみません 3: thanks for the trouble","Someone holds the door for you.",[L("すみません。","sumimasen.","thanks, sorry to trouble you")],ck("You want the waiter to come over.",[J("すみません！","sumimasen!"),J("ありがとう","arigatou"),J("こんにちは","konnichiwa")],0,"すみません！ calls staff.")),
 why("One feeling behind すみません","It comes from すむ, “to be settled”. すみません is “this isn't settled”: you know you've put someone out. That one feeling covers sorry, excuse me and a humble thank-you."),
 notlike("No “How are you?”","Greetings come with a check-in: “Hi, how are you?” “Good, you?”","Greetings stand alone, with no check-in. After a long time apart, people say it's been a while instead.",[L("おひさしぶりです。","ohisashiburi desu.","It's been a while. (polite)"),L("ひさしぶり！","hisashiburi!","Long time no see! (friends)")]),
 wrap([L("おはようございます。","ohayou gozaimasu.","Good morning."),L("こんにちは。","konnichiwa.","Hello."),L("ありがとうございます。","arigatou gozaimasu.","Thank you."),L("すみません。","sumimasen.","Excuse me. / Sorry.")],
   {"jp":"あいさつ","r":"aisatsu","en":"greetings","body":"Set phrases. Learn each one whole, like a single word."}),
]),
lesson("kudasai","Ask for something","Order things with one word plus ください.",4,T,[
 scene("Ordering at a café","☕",[line("Staff","いらっしゃいませ。","irasshaimase.","Welcome!"),line("You","すみません、コーヒー、ください。","sumimasen, koohii, kudasai.","Excuse me, a coffee, please."),line("Staff","はい、どうぞ。","hai, douzo.","Sure, here you go.")]),
 card("Thing + ください","Say what you want, then ください. That's a full, polite request.",[L("コーヒー、ください。","koohii, kudasai.","A coffee, please.")],say="コーヒー、ください。"),
 why("The verb comes last","ください is a verb: “give me, please”. Japanese puts the verb at the very end, so the thing comes first: “coffee, give me”. Every Japanese sentence is built this way."),
 card("Swap the thing: water","",[L("みず、ください。","mizu, kudasai.","Water, please.")],ck("Listen. What do they want?",E("water","tea","coffee"),0,"みず: water.",play="みず、ください。")),
 card("Swap the thing: tea","",[L("おちゃ、ください。","ocha, kudasai.","Tea, please.")],ck("Listen. What do they want?",E("tea","water","juice"),0,"おちゃ: tea.",play="おちゃ、ください。")),
 card("Swap the thing: beer","",[L("ビール、ください。","biiru, kudasai.","A beer, please.")],ck("Listen. What do they want?",E("beer","building","bread"),0,"ビール: beer, with the long ー.",play="ビール、ください。")),
 card("Swap the thing: cake","",[L("ケーキ、ください。","keeki, kudasai.","Cake, please.")],say="ケーキ、ください。"),
 card("Start with すみません","Get attention first, then ask. Polite and completely normal.",[L("すみません、ビール、ください。","sumimasen, biiru, kudasai.","Excuse me, a beer, please.")]),
 notlike("No “a”, no “the”, no plural","You have to choose: a coffee, the coffee, two coffees.","Just コーヒー. One cup or five, new or already mentioned, the word stays the same and the situation fills in the rest."),
 build("Ask for water.",[("みず","mizu"),("ください","kudasai"),("コーヒー","koohii"),("です","desu")],["みず","ください"],L("みず、ください。","mizu, kudasai.","Water, please.")),
 build("Get their attention, then ask for cake.",[("ケーキ","keeki"),("すみません","sumimasen"),("ありがとう","arigatou"),("ください","kudasai")],["すみません","ケーキ","ください"],L("すみません、ケーキ、ください。","sumimasen, keeki, kudasai.","Excuse me, a cake, please.")),
 wrap([L("コーヒー、ください。","koohii, kudasai.","A coffee, please."),L("みず、ください。","mizu, kudasai.","Water, please."),L("すみません、おちゃ、ください。","sumimasen, ocha, kudasai.","Excuse me, tea, please.")],
   {"jp":"〜をください","r":"~ o kudasai","en":"please give me ~","body":"The full form is コーヒーをください. を marks the thing you want, and people often drop it in quick speech."}),
]),
lesson("desu","Say what something is","Say “I'm a… / It's a…” and ask with か.",4,T,[
 scene("Meeting someone at a party","🎉",[line("Aki","がくせいですか。","gakusei desu ka.","Are you a student?"),line("You","いいえ、エンジニアです。","iie, enjinia desu.","No, I'm an engineer."),line("Aki","へえ、すごい！","hee, sugoi!","Oh, cool!")]),
 card("Word + です","です after a word means “is”, “am” or “are”. Polite and safe everywhere.",[L("エンジニアです。","enjinia desu.","I'm an engineer.")],say="エンジニアです。"),
 why("No “I”, no “it”","Japanese leaves out who or what you're talking about when it's clear. がくせいです means “I'm a student” about yourself, and “she's a student” when you point at her."),
 card("Same shape: student","",[L("がくせいです。","gakusei desu.","I'm a student.")],ck("Listen. What did they say?",E("I'm a student.","I'm an engineer.","Are you a student?"),0,"がくせい: student.",play="がくせいです。")),
 card("Same shape: coffee","",[L("コーヒーです。","koohii desu.","It's coffee.")]),
 card("Ask: add か","Put か at the very end. Nothing else moves.",[L("がくせいですか。","gakusei desu ka.","Are you a student?")],ck("Listen. Statement or question?",E("question","statement"),0,"It ended in か.",play="エンジニアですか。")),
 card("Answer: はい or いいえ","Then say it again with です.",[L("はい、がくせいです。","hai, gakusei desu.","Yes, I'm a student."),L("いいえ、エンジニアです。","iie, enjinia desu.","No, I'm an engineer.")],ck("がくせいですか？ You are a student.",[J("はい、がくせいです。","hai, gakusei desu."),J("いいえ、がくせいです。","iie, gakusei desu."),J("はい、がくせいですか。","hai, gakusei desu ka.")],0,"Yes, then the word with です.")),
 notlike("Polite lives in the ending","Politeness is extra words: please, sir, would you mind.","It's built into the ending. です is the polite form; close friends drop it or say だ. Start with です: it's safe with everyone."),
 build("Ask: Is it beer?",[("です","desu"),("ビール","biiru"),("ください","kudasai"),("か","ka")],["ビール","です","か"],L("ビールですか。","biiru desu ka.","Is it beer?")),
 wrap([L("がくせいです。","gakusei desu.","I'm a student."),L("エンジニアです。","enjinia desu.","I'm an engineer."),L("コーヒーですか。","koohii desu ka.","Is it coffee?")],
   {"jp":"です・か","r":"desu / ka","en":"the polite “is” / the question marker","body":"Put any word in front of です, and add か to ask."}),
]),
lesson("janai","Say it's not","Correct someone: “It's not X, it's Y.”",3,T,[
 scene("A mixed-up order","🍵",[line("Staff","コーヒーですか。","koohii desu ka.","Is this your coffee?"),line("You","いいえ、コーヒーじゃないです。おちゃです。","iie, koohii janai desu. ocha desu.","No, not coffee. It's tea."),line("Staff","あ、すみません！","a, sumimasen!","Oh, sorry!")]),
 card("Word + じゃないです","Swap です for じゃないです to say “isn't”.",[L("コーヒーじゃないです。","koohii janai desu.","It's not coffee.")],say="コーヒーじゃないです。"),
 card("Same shape: student","",[L("がくせいじゃないです。","gakusei janai desu.","I'm not a student.")],ck("Listen. What did they say?",E("I'm not a student.","I'm a student.","Are you a student?"),0,"じゃないです: am not.",play="がくせいじゃないです。")),
 card("Same shape: beer","",[L("ビールじゃないです。","biiru janai desu.","It's not beer.")],ck("Listen. Yes or no?",E("It isn't","It is"),0,"It ended in じゃないです.",play="ビールじゃないです。")),
 notlike("The “not” comes last","“Not” comes early, so you know it's a no right away.","It comes at the very end: コーヒーじゃないです. You only know it's a no when the sentence finishes, so Japanese listeners wait for the end."),
 card("Fix it in two steps","Say what it isn't, then what it is.",[L("いいえ、ビールじゃないです。ジュースです。","iie, biiru janai desu. juusu desu.","No, it's not beer. It's juice.")]),
 card("You'll also hear ではありません","Same meaning, more formal: writing, announcements, textbooks. じゃないです is what most people say.",[L("ではありません","dewa arimasen","is not (formal)")]),
 build("Say: It's not tea.",[("か","ka"),("おちゃ","ocha"),("です","desu"),("じゃないです","janai desu")],["おちゃ","じゃないです"],L("おちゃじゃないです。","ocha janai desu.","It's not tea.")),
 wrap([L("コーヒーじゃないです。","koohii janai desu.","It's not coffee."),L("がくせいじゃないです。","gakusei janai desu.","I'm not a student.")],
   {"jp":"じゃないです","r":"janai desu","en":"is not (polite, spoken)","body":"ない is the “not” ending you'll meet on many words later."}),
]),
lesson("kore","This, that, over there","Point at things and ask what they are.",4,T,[
 scene("At a bakery","🥐",[line("You","すみません、それ、なんですか。","sumimasen, sore, nan desu ka.","Excuse me, what's that?"),line("Staff","これですか。メロンパンです。","kore desu ka. meronpan desu.","This? It's melon bread."),line("You","じゃあ、それ、ください。","jaa, sore, kudasai.","Then I'll have that, please.")]),
 card("これ: near me","",[L("これ","kore","this (near me)")]),
 card("それ: near you","",[L("それ","sore","that (near you)")]),
 card("あれ: far from us both","",[L("あれ","are","that over there")]),
 notlike("Whose side is it on?","“This” and “that” are about distance from me.","これ・それ・あれ are about territory: mine, yours, or nobody's. The same bread is それ to you and これ to the clerk holding it."),
 card("The clerk holds the bread","",None,ck("You ask about it with…",[J("これ","kore"),J("それ","sore"),J("あれ","are")],1,"It's on the clerk's side: それ.")),
 card("A sign across the street","",None,ck("You point at it with…",[J("これ","kore"),J("それ","sore"),J("あれ","are")],2,"Away from both of you: あれ.")),
 card("A cake in your hand","",None,ck("You say…",[J("これ","kore"),J("それ","sore"),J("あれ","are")],0,"Your side: これ.")),
 card("What is it? なんですか","なん means “what”.",[L("それ、なんですか。","sore, nan desu ka.","What's that?")],say="それ、なんですか。"),
 card("Point and ask","No need to know the name. Works in every shop.",[L("これ、ください。","kore, kudasai.","This one, please.")]),
 build("Ask what that thing over there is.",[("か","ka"),("あれ","are"),("これ","kore"),("です","desu"),("なん","nan")],["あれ","なん","です","か"],L("あれ、なんですか。","are, nan desu ka.","What's that over there?")),
 wrap([L("これ、ください。","kore, kudasai.","This one, please."),L("それ、なんですか。","sore, nan desu ka.","What's that?"),L("あれ、なんですか。","are, nan desu ka.","What's that over there?")],
   {"jp":"こそあど","r":"ko-so-a-do","en":"this / that / over there / which","body":"A set: これ・それ・あれ, and どれ for “which one”. Later: ここ・そこ・あそこ・どこ."}),
]),
lesson("no","Whose is it?","Say “my”, “Kim's”, “Japanese” with の.",4,T,[
 scene("A lost umbrella","☂️",[line("Staff","これ、だれのかさですか。","kore, dare no kasa desu ka.","Whose umbrella is this?"),line("You","あ、わたしのです！","a, watashi no desu!","Oh, it's mine!")]),
 card("A の B = A's B","Owner first, then the thing, like “my umbrella”.",[L("わたしのかさ","watashi no kasa","my umbrella")]),
 card("Same shape: Kim's","",[L("キムさんのかさ","kimu-san no kasa","Kim's umbrella")]),
 card("Same shape: whose","だれ means “who”.",[L("だれのかさ","dare no kasa","whose umbrella")],ck("Listen. What did they ask?",E("Whose is it?","It's mine.","What is it?"),0,"だれの: whose.",play="だれのですか。")),
 card("の links two nouns","Not only owning: the first noun describes the second.",[L("にほんのビール","nihon no biiru","Japanese beer"),L("コーヒーのケーキ","koohii no keeki","coffee cake")]),
 card("Drop the thing","When it's clear, stop after の.",[L("わたしのです。","watashi no desu.","It's mine.")],say="わたしのです。"),
 notlike("Names, not “you”","“You” works for everyone, all the time.","あなた can sound cold or even rude. People use the name with さん, or leave the person out entirely."),
 build("Say: It's my umbrella.",[("かさ","kasa"),("か","ka"),("わたし","watashi"),("です","desu"),("の","no")],["わたし","の","かさ","です"],L("わたしのかさです。","watashi no kasa desu.","It's my umbrella.")),
 wrap([L("わたしのです。","watashi no desu.","It's mine."),L("だれのですか。","dare no desu ka.","Whose is it?"),L("にほんのビール","nihon no biiru","Japanese beer")],
   {"jp":"の","r":"no","en":"the linking particle","body":"One little word for “'s”, “of” and “from”: A の B, where A tells you which B."}),
]),
lesson("mo","Me too, this too","Add “too” with も.",3,T,[
 scene("Ordering with a friend","🍰",[line("Aki","コーヒー、ください。","koohii, kudasai.","A coffee, please."),line("You","わたしも！","watashi mo!","Me too!"),line("Aki","あと、ケーキも。","ato, keeki mo.","And cake too.")]),
 card("Word + も = that too","Put も right after the word it adds.",[L("わたしも。","watashi mo.","Me too.")],say="わたしも。"),
 card("Same shape: cake too","",[L("ケーキもください。","keeki mo kudasai.","Cake too, please.")]),
 card("Same shape: this too","",[L("これもください。","kore mo kudasai.","This one too, please.")],ck("Listen. What did they say?",E("This one too, please.","This one, please.","What is this?"),0,"も after これ: this one too.",play="これもください。")),
 card("Same shape: student too","",[L("わたしもがくせいです。","watashi mo gakusei desu.","I'm a student too.")]),
 notlike("Little words go after","Small linking words go in front: “to Tokyo”, “of Japan”.","They go after the word they belong to: わたしも, わたしの. These after-words are particles, and they do most of the work in Japanese grammar."),
 build("Say: I'm an engineer too.",[("エンジニア","enjinia"),("の","no"),("わたし","watashi"),("です","desu"),("も","mo")],["わたし","も","エンジニア","です"],L("わたしもエンジニアです。","watashi mo enjinia desu.","I'm an engineer too.")),
 wrap([L("わたしも。","watashi mo.","Me too."),L("これもください。","kore mo kudasai.","This one too, please.")],
   {"jp":"も","r":"mo","en":"“too / also”","body":"A particle, like の and か. Particles are the glue of Japanese."}),
]),
lesson("ikura","How much is it?","Ask prices and understand the answer.",5,T,[
 scene("A market stall","🍎",[line("You","すみません、これ、いくらですか。","sumimasen, kore, ikura desu ka.","Excuse me, how much is this?"),line("Staff","ひゃくえんです。","hyaku en desu.","It's 100 yen."),line("You","じゃあ、これ、ください。","jaa, kore, kudasai.","Then I'll take this, please.")]),
 card("いくらですか = how much?","Point with これ, then ask.",[L("これ、いくらですか。","kore, ikura desu ka.","How much is this?")],say="これ、いくらですか。"),
 card("1 to 5","",[L("いち","ichi","1"),L("に","ni","2"),L("さん","san","3"),L("よん","yon","4"),L("ご","go","5")],ck("Listen. Which number?",E("3","4","5"),0,"さん: 3.",play="さん")),
 card("6 to 10","",[L("ろく","roku","6"),L("なな","nana","7"),L("はち","hachi","8"),L("きゅう","kyuu","9"),L("じゅう","juu","10")],ck("Listen. Which number?",E("8","6","9"),0,"はち: 8.",play="はち")),
 why("4 and 7 have two names","4 is し or よん, and 7 is しち or なな. し sounds like the word for death, and し and しち are easy to mix up, so in prices people say よん and なな."),
 card("Hundreds: ひゃく","",[L("ひゃく","hyaku","100"),L("にひゃく","nihyaku","200"),L("ごひゃく","gohyaku","500")]),
 card("Sound changes: 300, 600, 800","After さん, ひゃく becomes びゃく; after ろく and はち, ぴゃく. Easier to say fast.",[L("さんびゃく","sanbyaku","300"),L("ろっぴゃく","roppyaku","600"),L("はっぴゃく","happyaku","800")],ck("Listen. How much?",E("¥300","¥3,000","¥30"),0,"さんびゃく: 300.",play="さんびゃくえんです。")),
 card("Thousands: せん","After さん, せん becomes ぜん.",[L("せん","sen","1,000"),L("さんぜん","sanzen","3,000")],ck("Listen. How much?",E("¥3,000","¥300","¥30,000"),0,"さんぜん: 3,000.",play="さんぜんえんです。")),
 card("Hundreds again","",None,ck("Listen. How much?",E("¥800","¥8","¥80"),0,"はっぴゃく: 800.",play="はっぴゃくえんです。")),
 notlike("Counting in ten-thousands","Big numbers go in thousands: ten thousand, a hundred thousand.","There's a word for 10,000: まん. ¥10,000 is いちまんえん, ¥100,000 is じゅうまんえん.",[L("いちまんえん","ichiman en","¥10,000")]),
 build("Ask how much this is.",[("なん","nan"),("か","ka"),("いくら","ikura"),("これ","kore"),("です","desu")],["これ","いくら","です","か"],L("これ、いくらですか。","kore, ikura desu ka.","How much is this?")),
 wrap([L("これ、いくらですか。","kore, ikura desu ka.","How much is this?"),L("ひゃくえんです。","hyaku en desu.","It's 100 yen.")],
   {"jp":"すうじ","r":"suuji","en":"numbers","body":"With 1 to 10, ひゃく, せん and まん you can read almost any price."}),
]),
]
units=[{"id":"zero","title":"Start from zero","goal":"Sounds and pronunciation first, then scripts and your first replies. No words needed."},
       {"id":"talk","title":"First conversations","goal":"Greet, order, ask and answer in real places."}]
for l in lessons:
    for s in l["steps"]:
        if s["type"]=="build":
            tj=[t["jp"] for t in s["tiles"]]; assert all(a in tj for a in s["answer"]), l["id"]
        if s["type"]=="card" and "check" in s:
            c=s["check"]; assert 0<=c["answer"]<len(c["choices"]), (l["id"], s["title"])
json.dump({"version":3,"units":units,"lessons":lessons}, open(sys.argv[1],"w"), ensure_ascii=False, indent=1)
print(len(lessons), sum(len(l["steps"]) for l in lessons), sum(1 for l in lessons for s in l["steps"] if s.get("check")))
