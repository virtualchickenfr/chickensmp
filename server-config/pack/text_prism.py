import random
from PIL import Image, ImageDraw, ImageFilter
G={
'C':[".#####.","##...##","##.....","##.....","##.....","##...##",".#####."],
'H':["##...##","##...##","##...##","#######","##...##","##...##","##...##"],
'I':["######","..##..","..##..","..##..","..##..","..##..","######"],
'K':["##...##","##..##.","##.##..","####...","##.##..","##..##.","##...##"],
'E':["######","##....","##....","#####.","##....","##....","######"],
'N':["##...##","###..##","####.##","##.####","##..###","##...##","##...##"],
'S':[".#####.","##...##","##.....",".#####.",".....##","##...##",".#####."],
'M':["##...##","###.###","#######","##.#.##","##...##","##...##","##...##"],
'P':["######.","##...##","##...##","######.","##.....","##.....","##....."],
}
def hexc(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
def lerp(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
STOPS=[hexc('#E6F7FF'),hexc('#7FD3FE'),hexc('#00A4FC'),hexc('#0A6FE0')]
def grad(t):
    t=max(0,min(1,t))*(len(STOPS)-1); i=min(int(t),len(STOPS)-2); return lerp(STOPS[i],STOPS[i+1],t-i)
def word(text,b,depth,seed=1):
    random.seed(seed)
    cells=[];x=0
    for ch in text:
        g=G[ch]
        for r,row in enumerate(g):
            for cidx,v in enumerate(row):
                if v=='#': cells.append((x+cidx,r))
        x+=len(g[0])+1
    w=(x-1)*b; h=7*b
    pad=b*2+depth*b
    im=Image.new('RGBA',(w+pad*2,h+pad*2),(0,0,0,0))
    mask=Image.new('L',im.size,0); md=ImageDraw.Draw(mask)
    ext=Image.new('L',im.size,0); ed=ImageDraw.Draw(ext)
    for (cx,cy) in cells:
        X=pad+cx*b; Y=pad+cy*b
        e=int(b*0.3); md.rectangle([X-e,Y-e,X+b-1+e,Y+b-1+e],fill=255)
        for k in range(1,depth*4+1):
            o=k*b//4
            ed.rectangle([X-e,Y-e+o,X+b-1+e,Y+b-1+e+o],fill=255)
    both=ImageChops_max(mask,ext)
    k=(b//2)*2+1
    closed=both.filter(ImageFilter.MaxFilter(k)).filter(ImageFilter.MaxFilter(k)).filter(ImageFilter.MinFilter(k))
    outline=Image.eval(closed,lambda v:255 if v>0 else 0)
    out=Image.new('RGBA',im.size,(0,0,0,0))
    out.paste((40,8,56,255),(0,0),outline)
    out.paste((122,20,176,255),(0,0),ext)
    # clean face: one smooth vertical gradient over the whole word, no texture
    top_c=hexc('#FF5CFF'); bot_c=hexc('#E01FE0')
    gradimg=Image.new('RGBA',im.size)
    gd=ImageDraw.Draw(gradimg)
    for yy in range(im.height):
        t=(yy-pad)/max(1,h-1); gd.line([0,yy,im.width,yy],fill=lerp(top_c,bot_c,max(0,min(1,t)))+(255,))
    face=Image.new('RGBA',im.size,(0,0,0,0)); face.paste(gradimg,(0,0),mask)
    out.alpha_composite(face)
    return out
from PIL import ImageChops
def ImageChops_max(a,b): return ImageChops.lighter(a,b)
top=word('CHICKEN',26,2,1); bot=word('SMP',30,2,2)
W=max(top.width,bot.width)
canvas=Image.new('RGBA',(W,top.height+bot.height-150),(0,0,0,0))
canvas.alpha_composite(bot,((W-bot.width)//2,top.height-150))
canvas.alpha_composite(top,((W-top.width)//2,0))
canvas=canvas.crop(canvas.getbbox()); canvas.save('text_prism.png'); print(canvas.size)
