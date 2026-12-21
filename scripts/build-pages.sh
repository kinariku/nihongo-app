#!/bin/sh
# 見本ページを1つのサイトにまとめる（GitHub Pages 用）。出力：_site/
set -e
cd "$(dirname "$0")/.."
rm -rf _site && mkdir -p _site/lessons _site/fill _site/clip _site/search
python3 preview/build.py
mv preview/index.html _site/lessons/index.html
cp preview/fill/index.html _site/fill/
cp preview/clip/index.html _site/clip/
cp preview/search/index.html _site/search/
cp preview/site/index.html _site/index.html
touch _site/.nojekyll
echo "wrote _site/"
