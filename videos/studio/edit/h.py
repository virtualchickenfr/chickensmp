"""Five hiring TikToks (Social Media Manager). python3 h.py <1..5> <out> [--sheet]
CUT = (clip, from, to, start in the clip, speed); CAP = (from, to, lines, time for all words[, y])"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
_a=sys.argv; sys.argv=['x','x']; import tt; from tt import *; sys.argv=_a
B=.6; BAR=2.4
V={
 1:dict(T=16.8,END=12.0,CUT=[('EDIT',0,7.2,0,1),('T3-0fireRing',7.2,7.8,.5,1),('V-v5',7.8,8.4,1.3,1),('H-chicken_god',8.4,9.0,1.2,1),('S-chest',9.0,9.6,2.0,1),('T4-train',9.6,10.2,2.1,1),('S-relicB',10.2,10.8,2.3,1),('H-meteor',10.8,11.4,1.1,1),('S-2beam',11.4,12.0,1.2,1),('V-v6',12.0,16.8,.9,.9)],
   CAP=[(.1,2.9,['I filmed this on my','Minecraft server.'],1.1),(3.0,4.75,['It needs an editor.'],.6),(4.85,7.1,['Now make people','stop scrolling.'],1.0),(7.3,9.5,['Like this.'],.4),(9.7,11.9,['Or better.'],.4)]),
 2:dict(T=16.8,END=12.0,CUT=[('S-chest',0,2.4,1.5,1),('H-kraken',2.4,4.8,.55,1),('S-relicB',4.8,7.2,.9,1),('T6',7.2,9.6,0,1),('V-v6',9.6,16.8,0,.78)],
   CAP=[(.1,2.3,['We built this.'],.5),(2.5,4.7,['And this.'],.35),(4.9,7.1,['And this.'],.35),(7.4,9.5,['And nobody sees it','if nobody posts it.'],1.3),(9.7,11.9,['That’s where','you come in.'],.8)]),
 3:dict(T=16.8,END=12.0,CUT=[('V-v1',0,2.4,.6,1),('H-meteor',2.4,4.8,.55,1),('S-1beam',4.8,7.2,.5,1),('S-end',7.2,10.8,0,1),('V-v5',10.8,11.4,1.3,1),('T4-train',11.4,12.0,2.1,1),('V-v1',12.0,16.8,.1,.95)],
   CAP=[(.1,2.3,['3 signs you should','run our TikTok.'],1.0),(2.5,4.7,['1. You stop the game','to save a clip.'],1.0),(4.9,7.1,['2. You noticed the','sound is gone.'],1.0),(7.5,9.3,['3. This shot is','way too long.'],.8),(9.4,10.75,['And it bothers you.'],.5)]),
 4:dict(T=19.2,END=14.4,CUT=[('S-h1',0,2.4,.4,1),('T3-0fireRing',2.4,4.8,.35,1),('H-meteor',4.8,7.2,.65,1),('H-chicken_god',7.2,9.6,.75,1),('S-2beam',9.6,12.0,.6,1),('T5-snow',12.0,14.4,1.2,1),('V-v6',14.4,19.2,.9,.9)],
   CAP=[(.1,2.3,['POV: your first day','running our TikTok'],1.0),(2.5,4.7,['You need a boss.'],.6),(4.9,7.1,['You need a meteor.'],.6),(7.3,9.5,['You need a giant','chicken.'],.7),(9.7,11.9,['You need it on','video.'],.7),(12.1,14.3,['And everyone is in.'],.7)],
   CLOCK=[(2.4,'16:00'),(4.8,'16:05'),(7.2,'16:10'),(9.6,'16:15'),(12.0,'16:20')]),
 5:dict(T=16.8,END=12.0,CUT=[('T1',0,2.4,.2,1),('V-v5',2.4,4.8,.1,1),('T4-train',4.8,7.2,.9,1),('V-v1',7.2,9.6,1.6,1),('S-relicA',9.6,10.8,.3,1),('S-relicB',10.8,12.0,1.6,1),('S-end',12.0,16.8,.6,1)],
   CAP=[(.1,2.3,['We’re hiring a','Social Media Manager.'],1.0),(2.5,4.7,['You make clips','out of this.'],.9),(4.9,7.1,['You post them on','TikTok and YouTube.'],1.0),(7.3,9.5,['You join our','staff team.'],.8),(9.7,11.9,['All we need from you:','one good edit.'],1.1)]),
 6:dict(T=16.8,END=12.0,CUT=[('H-judgement',0,2.4,1.25,1),('H-judgement',2.4,4.8,1.25,1),('H-judgement',4.8,7.2,1.25,1),('S-relicB',7.2,9.6,.9,1),('V-v5',9.6,12.0,.1,1),('V-v6',12.0,16.8,.9,.9)],
   TAG=[(0,2.4,'Caption 1'),(2.4,4.8,'Caption 2'),(4.8,7.2,'Caption 3')],
   CAP=[(.08,2.35,['New update is out!'],.3),(2.48,4.75,['We added kill effects.'],.3),(4.88,7.15,['He joined','4 minutes ago.'],.3),(7.3,9.5,['Same clip. Which one','made you stay?'],1.1),(9.7,11.9,['If you know why,','we need you.'],.9)]),
 7:dict(T=19.2,END=14.4,CUT=[('S-h1',0,2.4,.4,1),('T4-train',2.4,4.8,.8,1),('T4-train',4.8,7.2,1.2,.45),('T6',7.2,9.6,0,1),('CUTS',9.6,12.0,0,1),('H-supernova',12.0,14.4,3.6,1),('S-end',14.4,19.2,.6,1)],
   TAG=[(2.4,7.2,'Question 1'),(7.2,12.0,'Question 2')],
   CAP=[(.1,2.3,['Job interview.','Two questions.'],1.0),(2.5,4.7,['Where do you cut?'],.7),(4.9,7.1,['Right before','it hits.'],.7),(7.3,9.5,['What’s wrong','with this shot?'],.8),(9.7,11.9,['Nothing happens.'],.5),(12.1,14.3,['Got both?','You’re in the','right place.'],1.1)]),
 8:dict(T=19.2,END=14.4,CUT=[('T1',0,2.4,.2,1),('V-v1',2.4,4.8,1.2,1),('T5-snow',4.8,7.2,0,1.1),('H-supernova',7.2,9.6,3.3,1),('T3-0fireRing',9.6,12.0,.35,1),('H-chicken_god',12.0,14.4,.75,1),('V-v6',14.4,19.2,.9,.9)],
   CAP=[(.1,2.3,['This is your','office.'],.7),(2.5,4.7,['Your coworkers.'],.5),(4.9,7.1,['Your meeting room.'],.6),(7.3,9.5,['Your lunch break.'],.6),(9.7,11.9,['And that’s','your boss.'],.7),(12.1,14.3,['Sorry. That’s','your boss.'],.8)]),
 9:dict(T=16.8,END=12.0,CUT=[('H-chicken_god',0,2.4,.75,1),('T4-train',2.4,4.8,.9,1),('H-judgement',4.8,7.2,1.5,1),('T6',7.2,9.6,.4,1),('V-v5',9.6,12.0,.1,1),('V-v1',12.0,16.8,.1,.95)],
   CAP=[(.1,2.3,['Don’t apply if you’re','scared of chickens.'],1.1),(2.5,4.7,['Or trains.'],.4),(4.9,7.1,['Or giant hammers.'],.5),(7.3,9.5,['Or if you post','once a month.'],.9),(9.7,11.9,['Everyone else:'],.5)]),
 10:dict(T=16.8,END=12.0,CUT=[('H-supernova',0,2.4,2.55,1),('REW',2.4,4.8,0,1),('SLOW',4.8,9.6,0,1),('H-supernova',9.6,12.0,3.5,1),('S-end',12.0,16.8,.6,1)],
   CAP=[(2.5,4.7,['Wait. Go back.'],.6),(6.6,9.5,['There.','That’s the clip.'],.9),(9.7,11.9,['Saw it before we did?','Then apply.'],1.1)]),
}
LT={'H-judgement':(lut(1.08,gam=.88),1.12),'H-supernova':(lut(1.08,gam=.86),1.14),'S-1beam':(lut(1.1,gam=.74),1.12),'S-2beam':(lut(1.12,gam=.66),1.12),'V-v1':(lut(1.1,gam=.9),1.14),'V-v4':(lut(1.12,gam=.68),1.12),'V-v5':(lut(1.1,gam=.86),1.12),'V-v6':(lut(1.1,gam=.84),1.1),'T3-0fireRing':(lut(1.14,gam=.66),1.12),'T3-0beam':(lut(1.14,gam=.62),1.12),'T4-train':(lut(1.08,gam=.88),1.1),'T5-snow':(lut(1.12,gam=.92),1.14),'T6':(lut(1.12,gam=.62),1.15),'T1':(lut(1.08,gam=.93),1.08),
 'S-chest':(lut(1.12,gam=.72),1.12),'S-relicA':(lut(1.1,gam=.9),1.12),'S-relicB':(lut(1.1,gam=.9),1.14),'S-end':(lut(1.1,gam=.62),1.1),'S-h1':(lut(1.1,gam=.62),1.1),'H-kraken':(lut(1.08,gam=.88),1.12),'H-meteor':(lut(1.08,gam=.88),1.12),'H-chicken_god':(lut(1.08,gam=.88),1.1)}
TOPM=cv2.merge([np.repeat(scrim(H,W,top=.6,bot=.18),W,1)]*3)
DARK=cv2.merge([np.repeat(scrim(H,W,top=.55,bot=.12),W,1)]*3)
DARK=cv2.multiply(DARK,cv2.merge([np.repeat((255*(1-.5*np.clip(1-np.abs(np.linspace(0,1,H)-.36)/.34,0,1)**.7)).astype(np.uint8)[:,None],W,1)]*3),scale=1/255)
def card(im,t):
    a=eo((t-.1)/.35); blit(im,LP,LA,W/2-lw/2,215+(1-a)*36,a)
    a=eo((t-.6)/.35); put(im,'Social Media Manager',W/2,745+(1-a)*26,70,al=a); put(im,'wanted',W/2,825+(1-a)*26,70,al=a)
    a=eo((t-1.3)/.35); put(im,'Open a ticket and send your best edit:',W/2,945+(1-a)*18,42,al=a,name='mona',wght=650,track=-.01)
    a=eo((t-1.6)/.35); put(im,'store.chickensmp.net',W/2,1032+(1-a)*22,72,al=a,color=OR,shadow=.95,blur=.26)
# ---- video 1: the raw clip in an editing program (own drawing)
BG=(30,24,20); PX,PY,PW,PH=0,560,1080,608; TY=1290
class Edit:
    def __init__(s):
        s.c=Clip('K-chicken_god',0,1); c=Clip('K-chicken_god',0,1); s.n=c.n; s.th=[]
        for i in range(9): s.th.append(cv2.resize(c.at(i*(s.n-2)/9/30)[:, 420:1500],(116,116),interpolation=cv2.INTER_AREA))
        r=np.random.default_rng(4); w=np.abs(np.convolve(r.standard_normal(1044),np.ones(5)/5,'same')); w*=.35+.65*np.clip(np.interp(np.arange(1044),[0,250,380,520,1043],[.2,.25,1,.6,.3]),0,1); s.w=(w/w.max()*52).astype(int)
    def at(s,t):
        im=np.zeros((H,W,3),np.uint8); im[:]=BG
        p=min(1,t/7.0)*.97                              # playhead
        f=cv2.resize(s.c.at(p*(s.n-3)/30),(PW,PH),interpolation=cv2.INTER_AREA); f=cv2.addWeighted(f,.72,np.full_like(f,(98,92,90)),.28,0); im[PY:PY+PH,PX:PX+PW]=f
        put(im,'raw_clip_01.mp4',36,PY-26,34,anchor='l',name='mona',wght=600,track=0,color=(170,180,198),shadow=0)
        put(im,'00:0%d:%02d'%(int(p*3.3),int(p*3.3*30)%30),W-36,PY-26,34,anchor='r',name='mona',wght=600,track=0,color=(170,180,198),shadow=0)
        cuts=[x for x in (.16,.3,.44,.55,.67,.8) ]; k=int(max(0,min(6,(t-4.8)/.3+1))) if t>=4.8 else 0; done=cuts[:k]
        cv2.rectangle(im,(18,TY-14),(W-18,TY+270),(42,34,29),-1)
        for i,th in enumerate(s.th): im[TY:TY+116,18+i*116:18+i*116+116]=th
        for x in range(1044): h=s.w[x]; im[TY+190-h:TY+190+h+1,18+x]=(196,140,40)
        for q in done:
            x=int(18+q*1044); cv2.rectangle(im,(x-7,TY-14),(x+7,TY+246),(42,34,29),-1); cv2.line(im,(x,TY-14),(x,TY+246),(31,107,255),3)
        x=int(18+p*1044); cv2.line(im,(x,TY-34),(x,TY+252),(255,255,255),4,cv2.LINE_AA); cv2.fillPoly(im,[np.array([(x-16,TY-52),(x+16,TY-52),(x+16,TY-36),(x,TY-20),(x-16,TY-36)])],(255,255,255),cv2.LINE_AA)
        if done and (t-4.8)%.3<.07 and t<6.65: q=done[-1]; x=int(18+q*1044); ov=im.copy(); cv2.rectangle(ov,(x-40,TY-14),(x+40,TY+246),(255,255,255),-1); cv2.addWeighted(ov,.35,im,.65,0,im)
        return im
class Mem:
    """supernova: rewind and slow motion need the pictures in both directions"""
    def __init__(s,a,b): c=Clip('H-supernova',a,1); s.a=a; s.f=[c.at(k/30) for k in range(int((b-a)*30))]
    def at(s,t): return s.f[max(0,min(len(s.f)-1,int((t-s.a)*30)))].copy()
CUTS=[('S-chest',2.0),('H-kraken',1.0),('S-relicB',2.3),('H-meteor',1.0)]
def tag(im,s,al):
    w=width(s,44,name='mona',wght=700,track=-.01); x0,x1=int(W/2-w/2-26),int(W/2+w/2+26); o=im[168:234,x0:x1]; o[:]=(o*(1-al)+np.array(OR[::-1])*al).astype(np.uint8); put(im,s,W/2,216,44,al=al,name='mona',wght=700,track=-.01,shadow=0)
def corners(im,al,m=70):
    for cx,cy,dx,dy in((m,560,1,1),(W-m,560,-1,1),(m,1500,1,-1),(W-m,1500,-1,-1)):
        if al>0: cv2.line(im,(cx,cy),(cx+dx*90,cy),(255,255,255),8); cv2.line(im,(cx,cy),(cx,cy+dy*90),(255,255,255),8)
def frame(v,i,cl):
    d=V[v]; t=i/FPS; C=d['CUT']; n,(name,a,b,s,sp)=next((k,c) for k,c in enumerate(C) if c[1]<=t<c[2]-1e-6 or c is C[-1])
    if cl.get('k')!=n: cl.clear(); cl['k']=n; cl['c']=Edit() if name=='EDIT' else Mem(2.55,5.0) if name=='REW' else Mem(3.2,5.6) if name=='SLOW' else [Clip(q,z,1) for q,z in CUTS] if name=='CUTS' else Clip(name,s,sp)
    if name=='EDIT':
        im=cl['c'].at(t)
        if t>7.0: im=scale(im,1+2.2*((t-7.0)/.2)**2,.5,.45)
    elif name=='CUTS':
        k=min(3,int((t-a)/B)); q=t-a-k*B; L,sat=LT[CUTS[k][0]]; im=scale(grade(cl['c'][k].at(q),L,sat),1+.09*(1-eo(q/.2))); im=cv2.multiply(im,TOPM,scale=1/255)
    elif name in('REW','SLOW'):
        q=t-a; L,sat=LT['H-supernova']
        if name=='REW':
            u=0 if q<.45 else min(1,(q-.45)/1.5); im=grade(cl['c'].at(4.95-u*1.75),L,.55 if q<1.95 else sat)
            if .45<=q<1.95:   # tape noise while it runs back
                r=np.random.RandomState(i)
                for _ in range(5): y=r.randint(0,H-60); h=r.randint(6,46); im[y:y+h]=np.roll(im[y:y+h],r.randint(-60,60),1)
                for k in(0,1): x=int(W/2-70+k*74); cv2.fillPoly(im,[np.array([(x+64,860),(x,905),(x+64,950)])],(255,255,255),cv2.LINE_AA)
        else:
            u=3.2+q*.45 if q<1.8 else 4.01+(max(0,q-3.4))*1.0; im=grade(cl['c'].at(min(u,5.5)),L,sat)
            if 1.8<=q<3.4: fl=max(0,1-(q-1.8)/.22); im=cv2.addWeighted(im,1-.75*fl,np.full_like(im,255),.75*fl,0) if fl>0 else im
        im=cv2.multiply(im,TOPM,scale=1/255)
        if name=='SLOW' and 1.8<=q<3.4: corners(im,1 if q>1.95 else 0)
    else:
        q=t-a
        if v==3 and name=='H-meteor' and q>.95: q=.95       # the game stops: freeze frame
        im=cl['c'].at(q); L,sat=LT[name]; im=grade(im,L,sat); fast=b-a<=.61
        if n and t-a<.2: im=scale(im,1+(.09 if fast else .045)*(1-eo((t-a)/.2)))
        if v==3 and name=='S-end': im=scale(im,1+.012*(t-a))
        im=cv2.multiply(im,DARK if t>=d['END'] else TOPM,scale=1/255)
        if v==3 and name=='H-meteor' and t-a>.95:
            u=t-a-.95; im=scale(im,1+.05*eo(u/.25)); fl=max(0,1-u/.22)
            if fl>0: im=cv2.addWeighted(im,1-.75*fl,np.full_like(im,255),.75*fl,0)
            al=eo((u-.15)/.2); m=70
            for cx,cy,dx,dy in((m,560,1,1),(W-m,560,-1,1),(m,1500,1,-1),(W-m,1500,-1,-1)):
                if al>0: cv2.line(im,(cx,cy),(cx+dx*90,cy),(255,255,255),8); cv2.line(im,(cx,cy),(cx,cy+dy*90),(255,255,255),8)
    if t>=d['END']: card(im,t-d['END'])
    for a0,b0,s0 in d.get('TAG',[]):
        if a0<=t<b0: tag(im,s0,eo((t-a0)/.12))
    if 'CLOCK' in d:
        for k,(q,s) in enumerate(d['CLOCK']):
            e=d['CLOCK'][k+1][0] if k+1<len(d['CLOCK']) else d['END']
            if q<=t<e: put(im,s,W/2,232,58,name='digits',wght=700,color=OR,shadow=.9,al=eo((t-q)/.12)) if False else put(im,s,W/2,212,54,color=OR,shadow=.9,al=eo((t-q)/.12))
    for c in d['CAP']:
        size=min(88,int(88*930/max(width(l,88) for l in c[2]))); lines(im,t,c,330 if not(v==1 and t<7.2) else 300,size)
    return im
if __name__=='__main__':
    v=int(sys.argv[1]); OUT=sys.argv[2]; N=int(V[v]['T']*FPS); cl={}
    if '--sheet' in sys.argv:
        ims=[cv2.resize(frame(v,i,cl),(270,480),interpolation=cv2.INTER_AREA) for i in range(16,N,18)]; ims+=[ims[0]*0]*((-len(ims))%10); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+10]) for r in range(0,len(ims),10)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,f'/home/claude/vid/edit/h{v}_mix.wav')
        for i in range(N): p.stdin.write(frame(v,i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok',v)
