import colorsys
from PIL import Image
SRC='/tmp/pack/x/assets/minecraft/textures/font/chickensmp_ah/'
F=Image.open('/tmp/mcfont/assets/minecraft/textures/font/ascii.png').convert('RGBA')
def glyph(ch):
    c=ord(ch);gx=(c%16)*8;gy=(c//16)*8;g=F.crop((gx,gy,gx+8,gy+8));w=0
    for x in range(8):
        if any(g.getpixel((x,y))[3] for y in range(8)): w=x+1
    return g,w
def render(s):
    out=[];x=0
    for ch in s:
        if ch==' ': x+=4;continue
        g,w=glyph(ch)
        out+=[(x+gx,gy) for gx in range(w) for gy in range(8) if g.getpixel((gx,gy))[3]]
        x+=w+1
    return out,x-1
def hue(rgb): return colorsys.rgb_to_hsv(*[v/255 for v in rgb])
def dominant_hue(im,box=None):
    hs=[]
    for p in (im.crop(box) if box else im).getdata():
        if p[3]==0: continue
        h,s,v=hue(p[:3])
        if s>0.5 and v>0.4: hs.append(h)
    hs.sort();return hs[len(hs)//2]
def shift(im,dh,box=None):
    im=im.copy();px=im.load()
    x0,y0,x1,y1=box or (0,0,im.width,im.height)
    for y in range(y0,y1):
        for x in range(x0,x1):
            r,g,b,a=px[x,y]
            if a==0: continue
            h,s,v=hue((r,g,b))
            if s<0.25 or v<0.2: continue
            nr,ng,nb=colorsys.hsv_to_rgb((h+dh)%1,s,v)
            px[x,y]=(round(nr*255),round(ng*255),round(nb*255),a)
    return im
def swap(im):
    im=im.copy();px=im.load()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,a=px[x,y]
            if a==0: continue
            h,s_,v=hue((r,g,b))
            if s_<0.25 or v<0.2: continue
            def d(a,b): return min(abs(a-b),1-abs(a-b))
            if d(h,ho)<0.045: nh=h+hp-ho
            elif d(h,hp)<0.08: nh=h+ho-hp
            else: continue
            nr,ng,nb=colorsys.hsv_to_rgb(nh%1,s_,v);px[x,y]=(round(nr*255),round(ng*255),round(nb*255),a)
    return im
def relabel(im,text):
    im=im.copy();px=im.load()
    row=[x for x in range(im.width) if px[x,1][3] and px[x,1][:3]==(16,17,22)]
    L,R=min(row)-1,max(row)+1        # outline columns at rows 2..
    # sample colours
    c=px[L+1,3];d=px[L+3,3];e=px[R-1,3]
    txt=None;sh=None
    for y in range(4,15):
        for x in range(L+2,R-1):
            p=px[x,y]
            if p!=d and p!=c and p!=e:
                if txt is None and sum(p[:3])<sum(d[:3]): txt=p
                if sh is None and sum(p[:3])>sum(d[:3]): sh=p
    pts,w=render(text)
    need=w+1+2*8
    oldw=R-L-1
    if need>oldw: L-=(need-oldw+1)//2; R+=(need-oldw)//2+((need-oldw)%2)
    # redraw box rows 1..18 between L..R using the original column style
    bg={}
    for y in range(0,19): bg[y]=px[0,y]
    for y in range(1,19):
        for x in range(L,R+1):
            if y==1: col=(16,17,22,255) if L<x<R else (bg[y] if y<16 else px[x,y])
            elif x==L or x==R: col=(16,17,22,255)
            elif x==L+1: col=c if y<18 else d
            elif x==R-1: col=e
            elif y==2: col=c
            else: col=d
            if y==1 and not (L<x<R): continue
            px[x,y]=col
    # row 16-18 outside box stays; text
    ox=L+1+((R-L-1)-(w+1))//2+1; oy=6
    for x,y in pts: px[ox+x+1,oy+y+1]=sh
    for x,y in pts: px[ox+x,oy+y]=txt
    return im
plus=Image.open(SRC+'rank_plus.png').convert('RGBA')
elite=Image.open(SRC+'rank_elite.png').convert('RGBA')
sup=Image.open(SRC+'rank_supreme.png').convert('RGBA')
pre=Image.open(SRC+'rank_prestige.png').convert('RGBA')
ranks=Image.open(SRC+'ranks.png').convert('RGBA')
global ho,hp
ho=dominant_hue(sup);hp=dominant_hue(pre)
print('orange',ho,'purple',hp)
out={'rank_plus':relabel(plus,'HERO RANK'),'rank_elite':relabel(elite,'TITAN RANK'),
     'rank_supreme':relabel(shift(sup,hp-ho),'MYTHIC RANK'),'rank_prestige':relabel(shift(pre,ho-hp),'IMMORTAL RANK')}
# overview: columns 3 and 4 swap hue (only banner area y 25..85)
r=swap(ranks)
out['ranks']=r
import os
os.makedirs('out',exist_ok=True)
for k,v in out.items(): v.save('out/%s.png'%k)
ims=[out[k] for k in ['ranks','rank_plus','rank_elite','rank_supreme','rank_prestige']]
s=Image.new('RGBA',(176*5,184),(40,40,40,255))
for i,im in enumerate(ims): s.alpha_composite(im,(176*i,0))
s.resize((176*5*2,184*2),Image.NEAREST).save('/tmp/newguis.png')
