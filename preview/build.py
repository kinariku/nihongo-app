# 中身を一度に見るページ（index.html）を作る：python3 preview/build.py
import json, os
here=os.path.dirname(os.path.abspath(__file__)); root=os.path.dirname(here)
h=open(f'{here}/head.html').read(); a=open(f'{here}/app.js').read()
d=json.load(open(f'{root}/android/app/src/main/assets/lessons/lessons.json'))
d=json.dumps(d,ensure_ascii=False,separators=(',',':'))
open(f'{here}/index.html','w').write(h+'<script>const DATA='+d.replace('</','<\\/')+';</script>\n<script>'+a+'</script>\n</body></html>\n')
print('wrote preview/index.html')
