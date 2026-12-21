import json
h=open('/home/user/lessonview/head.html').read(); a=open('/home/user/lessonview/app.js').read()
d=open('/home/claude/nihongo-app/android/app/src/main/assets/lessons/lessons.json').read()
d=json.dumps(json.loads(d),ensure_ascii=False,separators=(',',':'))
open('/home/user/lessonview/index.html','w').write(h+'<script>const DATA='+d.replace('</','<\\/')+';</script>\n<script>'+a+'</script>\n</body></html>\n')
