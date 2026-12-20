#!/usr/bin/env bash
# chibi-tts・chibi-yomi（simulacra-inc、Apache-2.0）のモデルを Hugging Face から取り、アプリの assets に置く。
# 版と SHA-256 は chibi-runtime 0.2.0 のカタログと同じ（assets/chibi/runtime/js/catalog.mjs）。違えば止まる。
set -euo pipefail
OUT="$(cd "$(dirname "$0")/.." && pwd)/android/app/src/main/assets/chibi/models"

get() { # repo revision file sha256 dest
  local dest="$OUT/$5"
  mkdir -p "$(dirname "$dest")"
  if [ -f "$dest" ] && echo "$4  $dest" | sha256sum -c --status; then return; fi
  curl -fsSL --retry 3 -o "$dest.part" "https://huggingface.co/$1/resolve/$2/$3"
  echo "$4  $dest.part" | sha256sum -c --status || { echo "SHA-256 mismatch: $3" >&2; rm -f "$dest.part"; exit 1; }
  mv "$dest.part" "$dest"
}

get simulacra-inc/chibi-tts f1d97065f3bd87586e2af41aef24e9acc8569c95 chibi-runtime/chibi-tts-int4.gguf \
  1679d028b8a70e3fe5838b1b96be94ec3f97dd375dfd7122b038b9cdd1004fe2 chibi-tts/chibi-runtime/chibi-tts-int4.gguf
get simulacra-inc/chibi-yomi d76d99c3c193db5bdd3086cb1723e80fb70749fd chibi-runtime/chibi-yomi-int4.gguf \
  a3257c28c7c8666c9918bcd59e9865098d94382af58bb515198816bade85a873 chibi-yomi/chibi-runtime/chibi-yomi-int4.gguf
get simulacra-inc/chibi-yomi d76d99c3c193db5bdd3086cb1723e80fb70749fd words.tsv \
  81fe65501b38d1428b8b23b721163d4cd80a2add9789f30fa1b66f799c0e5c3e chibi-yomi/words.tsv
echo "chibi models ready in $OUT"
