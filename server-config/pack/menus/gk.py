import json,os
from PIL import Image
V='/home/claude/gui/van/assets/minecraft/'
def _load():
    order=['include/space.json','include/default.json'];G={}
    d=json.load(open(V+'font/include/default.json'))
    for p in d['providers']:
        if p['type']!='bitmap': continue
        f=V+'textures/'+p['file'].split(':')[1]
        im=Image.open(f).convert('RGBA');rows=p['chars'];cw=im.width//len(rows[0]);ch=im.height//len(rows)
        for r,row in enumerate(rows):
            for c,chh in enumerate(row):
                if chh in G or chh=='\0': continue
                g=im.crop((c*cw,r*ch,(c+1)*cw,(r+1)*ch)).split()[3]
                bb=g.getbbox();w=(bb[2] if bb else 0)
                G[chh]=(g,w+1,p['ascent'])
    G[' ']=(None,4,7)
    return G
G=_load()
def tw(s,bold=False): return sum(G[c][1]+(1 if bold else 0) for c in s if c in G)-1
def text(im,x,y,s,col,bold=False,shadow=None):
    "y = top of an 8px line (ascent 7)"
    if shadow: text(im,x+1,y+1,s,shadow,bold)
    for c in s:
        g,a,asc=G[c]
        if g is not None:
            for k in ((0,1) if bold else (0,)):
                im.paste(Image.new('RGBA',g.size,col),(x+k,y+7-asc),g)
        x+=a+(1 if bold else 0)
    return x
SC=dict(zip('abcdefghijklmnopqrstuvwxyz','ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡxʏᴢ'))
def sc(s): return ''.join(SC.get(c.lower(),c) for c in s)
def rgb(h,a=255): h=h.lstrip('#');return (int(h[0:2],16),int(h[2:4],16),int(h[4:6],16),a)
def mix(a,b,t): return tuple(int(round(a[i]*(1-t)+b[i]*t)) for i in range(3))+(255,)
