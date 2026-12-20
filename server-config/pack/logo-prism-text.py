from PIL import Image, ImageDraw, ImageFilter, ImageChops
exec(open('text_prism.py').read().split("def hexc")[0])
def hexc(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
def lerp(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
HI=hexc('#FF9CFF'); TOP=hexc('#FF2BFF'); BOT=hexc('#E000F0'); EXT=(150,30,200,255); OUT=(52,10,70,255)
def letter(ch,bx,by,depth,e):
    g=G[ch]; w=len(g[0])*bx; h=7*by; pad=int(bx*2+depth*by)
    size=(w+pad*2,h+pad*2)
    mask=Image.new('L',size,0); md=ImageDraw.Draw(mask); ext=Image.new('L',size,0); ed=ImageDraw.Draw(ext)
    for r,row in enumerate(g):
        for c,v in enumerate(row):
            if v!='#': continue
            X=pad+c*bx; Y=pad+r*by
            md.rectangle([X-e,Y-e,X+bx-1+e,Y+by-1+e],fill=255)
            for k in range(1,int(depth*6)+1):
                o=k*by//6; ed.rectangle([X-e+o//2,Y-e+o,X+bx-1+e+o//2,Y+by-1+e+o],fill=255)
    both=ImageChops.lighter(mask,ext); k=(bx//5)*2+1
    outline=Image.eval(both.filter(ImageFilter.MaxFilter(k)),lambda v:255 if v>0 else 0)
    out=Image.new('RGBA',size,(0,0,0,0)); out.paste(OUT,(0,0),outline); out.paste(EXT,(0,0),ext)
    gimg=Image.new('RGBA',size); gd=ImageDraw.Draw(gimg)
    for yy in range(size[1]):
        t=(yy-pad+e)/(h+2*e)
        col=lerp(HI,TOP,min(1,max(0,t/0.22))) if t<0.22 else lerp(TOP,BOT,min(1,(t-0.22)/0.78))
        gd.line([0,yy,size[0],yy],fill=col+(255,))
    out.paste(gimg,(0,0),mask)
    return out,pad,w
def word(text,bx,by,depth,e,gap):
    parts=[letter(ch,bx,by,depth,e) for ch in text]
    pad=parts[0][1]; total=sum(p[2] for p in parts)+gap*(len(parts)-1)+pad*2
    im=Image.new('RGBA',(total,parts[0][0].height),(0,0,0,0)); x=0
    for img,pd,w in parts: im.alpha_composite(img,(x,0)); x+=w+gap
    a=im.split()[3]; thick=Image.eval(a.filter(ImageFilter.MaxFilter((bx//3)*2+1)),lambda v:255 if v>0 else 0)
    back=Image.new('RGBA',im.size,(0,0,0,0)); back.paste(OUT,(0,0),thick); back.alpha_composite(im)
    return back
bx=24; by=32
top=word('CHICKEN',bx,by,1.3,int(bx*0.16),int(bx*0.5)); bot=word('SMP',bx,by,1.3,int(bx*0.16),int(bx*0.5))
W=max(top.width,bot.width); ov=int(by*3.3)
canvas=Image.new('RGBA',(W,top.height+bot.height-ov),(0,0,0,0))
canvas.alpha_composite(bot,((W-bot.width)//2,top.height-ov))
canvas.alpha_composite(top,((W-top.width)//2,0))
# small white key between the lines
d=ImageDraw.Draw(canvas); cx=W//2; cy=top.height-ov+int(by*2.55); p=max(4,int(bx/2.6))
key=["..###..",".#...#.","..###..","...#...","..##...","...#...","..##..."]
for r,row in enumerate(key):
    for c,v in enumerate(row):
        if v=='#': d.rectangle([cx+(c-3)*p-1,cy+(r-6)*p-1,cx+(c-3)*p+p,cy+(r-6)*p+p],fill=OUT)
for r,row in enumerate(key):
    for c,v in enumerate(row):
        if v=='#': d.rectangle([cx+(c-3)*p,cy+(r-6)*p,cx+(c-3)*p+p-1,cy+(r-6)*p+p-1],fill=(255,255,255,255))
canvas=canvas.crop(canvas.getbbox()); canvas.save('chickensmp-prism-text.png'); print(canvas.size)
ref=Image.open('/mnt/user-data/uploads/87d271f1-image.png').convert('RGBA')
H=360; ref=ref.resize((int(ref.width*H/ref.height),H)); me=canvas.resize((int(canvas.width*H*0.8/canvas.height),int(H*0.8)))
c=Image.new('RGBA',(ref.width+me.width+60,H),(255,255,255,255)); c.alpha_composite(ref,(0,0)); c.alpha_composite(me,(ref.width+40,(H-me.height)//2))
c.convert('RGB').save('compare.jpg')
