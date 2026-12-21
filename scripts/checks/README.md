# 見た目のチェック用スクリプト（手元用）

プレビューのページを headless Chromium（`npm i puppeteer-core @sparticuz/chromium`、作業フォルダは /tmp/render）で開いて、スマホ幅の画面写真を撮ったり、すき間を測ったりするもの。パスは作ったときのまま（/tmp/render など）なので、使うときは直してください。

- `steps.js` … レッスンの各画面をスマホ幅で撮る
- `audit.js` … 文字や図どうしのすき間を測る
- `wtest.js`・`wall.js` … 書き練習の判定を試す
- `pitch.js` … ピッチ線の確認
- `page.py`・`make-test-page.sh` … テスト用のページを作る
- `fill-page-shot.mjs` … 自動入力の見本ページ（preview/fill）を撮る
