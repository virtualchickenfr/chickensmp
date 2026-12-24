"""Trailer edit (16:9, 24 fps). python3 tr.py <out> [--sheet] [--at t,t,t]"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
from lib2 import *
W,H,FPS=1920,1080,24; B=8/3; OR=(255,107,31); G=lut
#  name, from, to, start in the raw film, raw fps, (lut,sat)
D=(lut(1.08,gam=.9),1.1); C_=(lut(1.14,gam=.66),1.12); N=(lut(1.12,gam=.70),1.15); K=(lut(1.08,gam=.88),1.1); C2=(lut(1.16,gam=.56),1.12)
CUT=[('L1',0,2*B,0,24,D),('farm',2*B,3*B,.2,24,D),('auction',3*B,4*B,0,24,D),('share',4*B,6*B,0,24,D),
 ('cave1',6*B,7*B,.16,24,C_),('cave2',7*B,8*B,0,24,C_),
 ('B-0fireRing',8*B,8*B+2*B/3,.75,30,C_),('B-1beam',8*B+2*B/3,8*B+4*B/3,1.35,30,C_),('B-2beam',8*B+4*B/3,10*B,1.35,30,C2),
 ('R_emberreaper',10*B,11*B,0,24,K),('R_riftblade',11*B,11.6*B,0,24,K),('R_blizzard_staff',11.6*B,12.35*B,0,24,K),('R_singularity',12.35*B,14*B,.1,24,K),
 ('D-savanna',14*B,16*B,0,30,D),
 ('K-meteor',16*B,16*B+2*B/3,1.3,30,K),('K-chicken_god',16*B+2*B/3,16*B+4*B/3,1.3,30,K),('K-kraken',16*B+4*B/3,18*B,.9,30,K),
 ('ev_arena',18*B,19*B,.2,24,D),('ev_spleef',19*B,19.5*B,0,24,D),('ev_murder',19.5*B,20*B,.42,24,N),
 ('crowd',20*B,21*B,0,24,K),('sale',21*B,23*B,0,24,N),('end',23*B,23*B+8,0,24,N)]
T=CUT[-1][2]
TX=[(2*B+.15,3*B,'Sell what you farm.'),(3*B+.1,4*B,'Trade at the auction house.'),(4*B+.1,5*B-.1,'Buy a share in the server.'),(5*B,6*B,'Every player makes it rise.'),
 (6*B+.25,8*B-.1,'Then go underground.'),(8*B+.05,9*B,'3 dungeons.'),(9*B,10*B,'3 bosses.'),(10*B+.1,11*B,'13 relics.'),(11*B+.05,14*B-.1,'Each with its own power.'),
 (14*B+.3,15*B,'Settle it in a duel.'),(15*B+.05,16*B,'The loser drops everything.'),(16*B+.05,18*B,'51 kill effects.'),(18*B+.05,20*B,'Host your own events.'),(20*B+.05,21*B,'Free on Java and Bedrock.'),(21*B+.2,23*B-.05,'Every rank and key: 30% off')]
SCR=scrim(H,W,top=.12,bot=.42,h=.45); UP=scrim(H,W,top=.42,bot=.1,h=.4); TOPT=('Trade','Buy a','Every player'); END=scrim(H,W,top=.35,bot=.35,h=.6)
logo=cv2.imread('/home/claude/mainwt/assets/logo.png',-1)
def lg(w): l=cv2.resize(logo,(w,round(logo.shape[0]*w/logo.shape[1])),interpolation=cv2.INTER_AREA).astype(np.float32); return l[...,:3]*(l[...,3:]/255),l[...,3]/255
L1,L2=lg(900),lg(980); BAR=int(H*.0) 
def frame(i,cl):
    t=i/FPS; n,c=next((k,c) for k,c in enumerate(CUT) if t<c[2]-1e-9 or c is CUT[-1]); name,a,b,s,rf,(L,sat)=c
    if name not in cl: cl.clear(); cl[name]=Clip(name,s,fps=rf)
    im=grade(cl[name].at(t-a),L,sat); fast=n and b-a<2
    if n and t-a<.22: im=scale(im,1+.05*(1-eo((t-a)/.22)))
    im=cv2.multiply(im,cv2.merge([np.repeat(END if name=='end' else UP if name in('auction','share') else SCR,W,1)]*3),scale=1/255)
    if name=='L1' and t>1.2:
        u=eo((t-1.2)/.8)*(1-io((t-4.5)/.6)); P,A=L1; blit(im,P,A,W/2-450,H/2-230+(1-eo((t-1.2)/.8))*30,u)
        v=eo((t-2.0)/.6)*(1-io((t-4.5)/.6)); put(im,'A survival server with its own economy',W/2,H/2+235,50,al=v,name='mona',wght=700,track=-.01)
    if name=='end':
        q=t-a; P,A=L2; u=eo((q-.3)/.7); blit(im,P,A,W/2-490,150+(1-u)*30,u)
        v=eo((q-1.1)/.5); put(im,'chickensmp.net',W/2,735+(1-v)*24,124,al=v); v=eo((q-1.7)/.5); put(im,'Java 1.21.11 and Bedrock, free to join',W/2,812+(1-v)*16,46,al=v,name='mona',wght=650,track=-.01)
        v=eo((q-2.6)/.5); put(im,'30% off until January 12',W/2,930+(1-v)*16,56,al=v,color=OR)
        if q>6.6: im=cv2.convertScaleAbs(im,alpha=max(0,1-(q-6.6)/1.2))
    for t0,t1,x in TX:
        if t0<=t<t1:
            u=eo((t-t0)/.3)*(eo((t1-t)/.14)); put(im,x,110,(186 if x.startswith(TOPT) else H-134)+(1-eo((t-t0)/.3))*26,92,al=u,anchor='l')
            if x.startswith('Every rank'): put(im,'until January 12',112,H-52,56,al=eo((t-t0-.5)/.3)*eo((t1-t)/.14),anchor='l',name='mona',wght=700,track=-.01,color=OR)
    if t<.6: im=cv2.convertScaleAbs(im,alpha=io(t/.6))
    return im
if __name__=='__main__':
    N_=int(T*FPS); cl={}; OUT=sys.argv[1]
    if '--sheet' in sys.argv or '--at' in sys.argv:
        ts=[float(x) for x in sys.argv[sys.argv.index('--at')+1].split(',')] if '--at' in sys.argv else [q/FPS for q in range(14,N_,32)]
        ims=[]
        for t in ts:
            try: ims.append(cv2.resize(frame(int(t*FPS),cl),(480,270),interpolation=cv2.INTER_AREA))
            except Exception as e: ims.append(np.zeros((270,480,3),np.uint8))
        ims+=[ims[0]*0]*((-len(ims))%5); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+5]) for r in range(0,len(ims),5)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,'/home/claude/vid/edit/tr_mix.wav')
        for i in range(N_): p.stdin.write(frame(i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok')
