"""TikTok edit. python3 tt.py [out] [every nth frame as sheet: --sheet]"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
from lib2 import *; from tt_cap import *
W,H,FPS=1080,1920,30; T=CUT[-1][2]; OUT=sys.argv[1]; SH='--sheet' in sys.argv
LT={'T1':(lut(1.08,gam=.93),1.08),'T2':(lut(1.12,gam=.80),1.12),'T3-0fireRing':(lut(1.14,gam=.66),1.12),'T4-train':(lut(1.08,gam=.88),1.1),'T5-snow':(lut(1.12,gam=.92),1.14),'T6':(lut(1.12,gam=.68),1.15)}
TOP=scrim(H,W,top=.38,bot=.18); END=scrim(H,W,top=.2,bot=.35,h=.5)
logo=cv2.imread('/home/claude/mainwt/assets/logo.png',-1); lw=900; logo=cv2.resize(logo,(lw,round(logo.shape[0]*lw/logo.shape[1])),interpolation=cv2.INTER_AREA).astype(np.float32); LA=logo[...,3]/255; LP=logo[...,:3]*LA[...,None]
OR=(255,107,31)
def lines(im,t,c,y,size=88):
    t0,t1,ls,span=c
    if not t0<=t<t1: return
    n=sum(len(l.split()) for l in ls); k=0; L=[]
    for l in ls:
        r=[]
        for w in l.split(): r.append((w,t0+span*k/max(1,n))); k+=1
        L.append(r)
    out=eo((t1-t)/.12); 
    if out>=1: words(im,t,L,W/2,y,size)
    else:
        b=im.copy(); words(b,t,L,W/2,y,size); cv2.addWeighted(b,out,im,1-out,0,im)
def price(im,t):
    """Immortal 9.99 -> struck out -> 6.99"""
    a=eo((t-.05)/.25)
    if a<=0: return
    put(im,'Immortal rank',W/2,340,54,al=a,name='mona',wght=700,track=-.01)
    u=io((t-1.15)/.35); y=520; s=int(round(172-78*u)); x=W/2-u*0
    if u<1 or True: 
        yy=y-u*0; 
        if t<1.15: put(im,'€9.99',W/2,y+(1-a)*40,172,al=a)
        else: put(im,'€9.99',W/2-322*u,y-6*u,s,al=1-.25*u,color=(225,230,240))
    k=io((t-.72)/.22)
    if k>0:
        w=width('€9.99',s)+30; cx=W/2-322*u; cv2.line(im,(int(cx-w/2),int(y-s*.30-6*u)),(int(cx-w/2+w*k),int(y-s*.40-6*u)),(29,18,179)[::1],max(6,int(s*.075)),cv2.LINE_AA)
    v=(t-1.25)/.3
    if v>0: put(im,'€6.99',W/2+178,y+10+(1-eo(v))*30,176,al=eo(v),color=OR)
def endcard(im,t):
    a=eo((t-.15)/.4); blit(im,LP,LA,W/2-lw/2,430+(1-a)*36,a)
    a=eo((t-.75)/.35); put(im,'chickensmp.net',W/2,1010+(1-a)*26,98,al=a)
    a=eo((t-1.15)/.35); put(im,'Free to join on Java and Bedrock',W/2,1086+(1-a)*18,46,al=a,name='mona',wght=650,track=-.01)
    a=eo((t-1.9)/.35); put(im,'30% off until January 12',W/2,1300+(1-a)*22,70,al=a,color=OR)
def frame(i,cl):
    t=i/FPS; n,(name,a,b,s)=next((k,c) for k,c in enumerate(CUT) if c[1]<=t<c[2]+1e-9 and (t<c[2] or c is CUT[-1]))
    if name not in cl: cl.clear(); cl[name]=Clip(name,s)
    im=cl[name].at(t-a); L,sat=LT[name]
    z=1.0
    if n and t-a<.2 : z=1+.045*(1-eo((t-a)/.2))
    im=scale(grade(im,L,sat),z); im=cv2.multiply(im,cv2.merge([np.repeat(END if name=='T6' else TOP,W,1)]*3),scale=1/255)
    if name=='T4-train':
        q=(t-a+s)-2.35
        if 0<=q<.35: g=(1-q/.35)*16; im=np.roll(im,(int(g*math.sin(q*90)),int(g*math.cos(q*70))),(0,1))
    if name=='T2': price(im,t-a); 
    if name=='T6': endcard(im,t-a)
    for c in CAP: lines(im,t,c,1372 if name=='T2' else 1420 if name=='T3-0fireRing' else 330)
    if name!='T1' and t-a<.1 and name in('T2','T3-0fireRing'): im=cv2.addWeighted(im,1,np.full_like(im,255),.35*(1-(t-a)/.1),0)
    return im
if __name__=='__main__':
    N=int(T*FPS); cl={}
    if SH:
        ims=[cv2.resize(frame(i,cl),(270,480),interpolation=cv2.INTER_AREA) for i in range(6,N,20)]; ims+=[ims[0]*0]*((-len(ims))%9); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+9]) for r in range(0,len(ims),9)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,'/home/claude/vid/edit/tt_mix.wav')
        for i in range(N): p.stdin.write(frame(i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok')
