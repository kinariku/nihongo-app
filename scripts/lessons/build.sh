#!/bin/sh
# レッスンの中身（lessons.json）を作り直す。書き順のデータは KanjiVG（CC BY-SA 3.0）の main の zip を展開したフォルダを渡す
#   sh scripts/lessons/build.sh /path/to/kanjivg/kanji
set -e
cd "$(dirname "$0")"
OUT=../../android/app/src/main/assets/lessons/lessons.json
KVG=${1:?KanjiVG の kanji フォルダを指定}
TMP=$(mktemp -d)
python3 -I lessons.py "$TMP/base.json" >/dev/null
python3 -I split.py "$TMP/base.json" "$OUT" >/dev/null
python3 -I vowels.py "$OUT" >/dev/null
python3 -I visuals.py "$OUT" >/dev/null
python3 -I play.py "$OUT" >/dev/null
python3 -I newlessons.py "$OUT" >/dev/null
python3 -I reorder.py "$OUT"
python3 -I writing.py "$OUT" "$KVG"
python3 -I romaji.py "$OUT" >/dev/null
python3 ../../preview/build.py
