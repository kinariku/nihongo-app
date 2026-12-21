#!/bin/sh
# make a test copy with hooks exposed
python3 - <<'PY'
s=open('/home/user/lessonview/index.html').read()
s=s.replace('\nrender();\n}','\nrender();\nwindow.__go=go;window.__L=L;\n}',1)
open('/tmp/render/test.html','w').write(s)
PY
