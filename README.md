# nihongo-app（仮の名前）

英語を話す人のための日本語アプリ。いまは最初のマイルストーン My 100 の最小版。

## My 100（最小版）

英語を話す人の日本語のはじめの一歩。フレーズカードを1枚ずつ作ってその場で録音し、100枚の箱にためて、短い練習でくり返す。

```
android/         Android アプリ（Kotlin・Jetpack Compose・まわるUIキット）
mawaru-ui-kit/   まわるUIキット（git submodule。部品・色・まわるサンズ）
worker/          サーバー（Cloudflare Worker・D1・R2。cf CLI で動かす）
```

## アプリでできること
- **基本のレッスン**（学ぶ人・英語の説明、日本語の中身）：下のタブの「Lessons」。1回1〜2分で、1枚ずつのカード（ひと言の説明・聞く音・すぐ1問・言ってみる・英語との違い）を数枚、最後にまとめ。まとめのフレーズは1タップで My 100 に入る。中身は `android/app/src/main/assets/lessons/lessons.json`（1回＝1テーマの短い回が48回。Start from zero の9テーマと First conversations の6テーマ）。声は chibi-tts で端末の中で作り、`files/lesson-audio/` にためる
- **カードを作る**（作る人・日本語の画面）：日本語、英語の意味、ひらがな（かなだけのフレーズなら自動）、ローマ字（自動）、PT（大文字が高い音。下書きは自動で、拍をタップして高低を直す）、その場で録音。ミニ会話・ひとことメモ・場面は書きたいカードだけ。イラストの枠は空のまま
- **自動で埋める**（作る人）：カードを作る画面のいちばん上に「お腹すいた」や "I'm starving" をひとこと入れて押すと、AI（Claude）が日本語・英語の意味・直訳・ひらがな・高さの下書き・例文・ミニ会話の A・ひとことメモ・場面を埋める。どれも下で直せる。高さは chibi の読みと合えば chibi を、合わなければ AI のものを下書きにする。サーバー（`POST /api/fill`、作る人の鍵が要る）が Claude API を呼ぶ。同じ言葉の2回目はためた答えを返す（「作り直す」で呼び直す）
- **実際の場面**（作る人が選ぶ → 学ぶ人のカード）：カードを作る画面の「実際の場面（YouTube）」で、「YouTubeで探す」からそのフレーズを言っている公式の動画を探し、リンクを貼って、見ながら「ここから」「ここまで」を押す（0.1 秒ずつ直せる、15 秒まで）。学ぶ人がカードを開くと、声のあとにその数秒が音つきで GIF のようにくり返し流れる。YouTube の公式の埋め込み（IFrame Player API）で流すだけで、動画は保存も切り出しもしない。プレーヤーの上には何も重ねない、200×200 以上、半分より多く見えているときだけ流す、Referer はアプリの ID（`https://works.mawaru.nihongo`）。カードに持つのは動画の番号・区間・題名・チャンネル名（`clip`）だけ。見本ページ：`preview/clip/index.html`
- **My 100 の箱**（学ぶ人・英語の画面）：ためた枚数（14 / 100）、カードの一覧、行の再生ボタンですぐ聞ける。カードを開くと声が鳴る
- **ミニ練習**：3〜5枚、1〜2分。聞いてまねる（押している間だけ録音、離すとお手本→自分の声）、音で選ぶ（声だけ聞いて意味を選ぶ）、会話の「ここ！」（ミニ会話があるカードだけ）。まだ練習していないカード、続けて正解していないカードを先に出す（細かい復習の計算はしない）

ログインはなし。色は「主な画面」の決まり（グレーの地に白いカードだけ、メインはコーラル、正解はミント、まちがいに赤は使わない）。文字は全部まわるサンズ（まる）。

## 声の自動づくり（chibi-tts）
日本語を入れると、[chibi-yomi](https://huggingface.co/simulacra-inc/chibi-yomi) が漢字の読みとアクセントを出し（ひらがなと PT の下書きになる）、[chibi-tts](https://github.com/simulacra-inc/chibi-tts) がその読みで声を作る。どちらも simulacra-inc の Apache-2.0。端末の中だけで動く（WebView の WebAssembly、`android/app/src/main/assets/chibi/`）。
- PT を直すと、直した高さで声を作り直す。マイクで録れば自分の声に替わる
- 声は Mio と Yamato。ミニ会話の A はもう一方の声
- モデル（約10MB）はリポジトリに入れず、ビルドのときに `scripts/fetch-chibi-models.sh` が Hugging Face から取って APK に入れる（版と SHA-256 を固定）。入っていなければアプリが最初の1回だけ取りに行く

## データの置き場所
- サーバーの設定がない APK：カードも声も**その端末の中だけ**（ひとりで試す用）
- サーバーあり：作る人の端末 → Worker → 学ぶ人の端末。端末にもコピーを持つので、すぐ鳴って電波がなくても使える
  - D1：カード（`cards`）と、学ぶ人の進み具合（`progress`、端末ごと）。表は最初のアクセスで Worker が作る
  - R2：声（m4a）
  - 鍵は2つ。**アプリの鍵**（APK に入る。読む・進み具合を書く）と、**作る人の鍵**（作る人の端末の設定画面で入れる。カードと声を書く・消す）

## サーバーを作る（cf CLI）
```sh
cd worker
npm ci
cp secrets.example.json secrets.json   # APP_KEY と CREATOR_KEY を長いランダムな文字列に。ANTHROPIC_API_KEY も入れる
npx cf auth login --no-browser
npx cf deploy --secrets-file secrets.json   # D1「my100」と R2「my100-audio」もこのとき作られる
```
`ANTHROPIC_API_KEY` は Claude Console（https://platform.claude.com）で作る API キー。自動入力の AI 代はこの Console のアカウントに付く（目安：1枚あたり数円）。キーがなくても、自動入力以外はそのまま動く。

出てきた URL（`https://my100-api.<アカウント>.workers.dev`）を、GitHub の Settings → Secrets and variables → Actions に入れる：
- Variables：`MY100_API_BASE` = その URL
- Secrets：`MY100_APP_KEY` = secrets.json の APP_KEY

次の main へのビルドから、サーバーにつながる APK になる。作る人の端末では、設定 → 作る人の鍵 に CREATOR_KEY を入れる。

手元で試すとき：`worker/.dev.vars` に `APP_KEY=…` と `CREATOR_KEY=…`（自動入力も試すなら `ANTHROPIC_API_KEY=…`）を書いて `npx cf dev`。

## APK
main に push すると GitHub Actions がビルドし、Releases の「android-latest」に `my100.apk` を置く。スマホでそのファイルを開けば入る（初回は「提供元不明のアプリ」を許可）。

## まだのこと
- PT の下書きは「1拍目が低く、2拍目から高い」の仮置き。アクセント辞書を入れれば下書きが賢くなる
- 漢字の読みは自動で出ない（ひらがなを入れる）
- イラストの差し込み、ゲームの形の追加、ダーク表示

## レッスンの中身

- `scripts/lessons/`：レッスン（`android/app/src/main/assets/lessons/lessons.json`）を作るスクリプト。`sh scripts/lessons/build.sh <KanjiVG の kanji フォルダ>` で作り直す
- `preview/`：中身をスマホの大きさで一度に見るページ。`python3 preview/build.py` で `preview/index.html` ができる
