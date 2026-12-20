import json,zipfile,shutil,sys
A=int(sys.argv[1]); out=sys.argv[2]
dims=json.load(open('/tmp/sbf/dims.json'))
src='/tmp/packedit/chickensmp-pack.zip'
zin=zipfile.ZipFile(src)
zout=zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED)
for it in zin.infolist():
    data=zin.read(it.filename)
    if it.filename=='assets/minecraft/font/default.json':
        j=json.loads(data)
        j['providers']=[p for p in j['providers'] if '' not in ''.join(p.get('chars',[]))]
        j['providers'].append({'type':'bitmap','file':'chickensmp:font/scoreboard/frame.png','ascent':A,'height':dims['H'],'chars':['']})
        data=json.dumps(j,ensure_ascii=False,indent=1).encode()
    zout.writestr(it,data)
zout.write('/tmp/sbf/sb_frame.png','assets/chickensmp/textures/font/scoreboard/frame.png')
zout.close()
