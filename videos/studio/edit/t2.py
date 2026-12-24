"""TikTok 2 (what lies under the spawn). python3 t2.py <out> [--sheet]"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
import tt; from tt import *
CUT=[('S-h1',0,4.8,.1),('S-h2',4.8,7.2,.05),('S-1beam',7.2,9.6,.8),('S-2beam',9.6,12.0,.98),('S-chest',12.0,14.4,1.9),('S-relicA',14.4,15.75,.2),('S-relicB',15.75,19.2,.45),('S-end',19.2,25.0,0.)]
CAP=[(0.15,2.05,['I own a','Minecraft server,'],1.5),(2.05,4.7,['and I dug this','under the spawn.'],1.5),(4.95,7.1,['Every gate leads','to a boss.'],1.3),(7.35,9.5,['This one','freezes you.'],1.0),(9.75,11.9,['This one','has a laser.'],1.0),(12.15,14.3,['Beat them and','they drop weapons'],1.3),(14.5,16.9,['that throw','black holes.'],1.1)]
LT={'S-h1':(lut(1.14,gam=.64),1.14),'S-h2':(lut(1.12,gam=.74),1.12),'S-1beam':(lut(1.14,gam=.68),1.14),'S-2beam':(lut(1.16,gam=.50),1.14),'S-chest':(lut(1.14,gam=.58),1.14),'S-relicA':(lut(1.09,gam=.86),1.12),'S-relicB':(lut(1.09,gam=.86),1.14),'S-end':(lut(1.14,gam=.62),1.15)}
T=CUT[-1][2]; Y={'S-1beam':1420,'S-2beam':1420}
def frame(i,cl):
    t=i/FPS; n,(name,a,b,s)=next((k,c) for k,c in enumerate(CUT) if c[1]<=t<c[2]+1e-9 and (t<c[2] or c is CUT[-1]))
    if name not in cl: cl.clear(); cl[name]=Clip(name,s)
    im=cl[name].at(t-a); L,sat=LT[name]; z=1+.045*(1-eo((t-a)/.2)) if n and t-a<.2 else 1.
    im=scale(grade(im,L,sat),z); im=cv2.multiply(im,cv2.merge([np.repeat(END if name=='S-end' else TOP,W,1)]*3),scale=1/255)
    if name=='S-end': im=cv2.convertScaleAbs(im,alpha=1-.34*min(1,(t-a)/.5)); endcard(im,t-a)
    for c in CAP: lines(im,t,c,Y.get(name,330))
    if name in('S-1beam','S-2beam','S-relicA') and t-a<.1: im=cv2.addWeighted(im,1,np.full_like(im,255),.35*(1-(t-a)/.1),0)
    return im
if __name__=='__main__':
    N=int(T*FPS); cl={}; OUT=sys.argv[1]
    if '--sheet' in sys.argv:
        ims=[cv2.resize(frame(i,cl),(270,480),interpolation=cv2.INTER_AREA) for i in range(6,N,20)]; ims+=[ims[0]*0]*((-len(ims))%10); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+10]) for r in range(0,len(ims),10)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,'/home/claude/vid/edit/t2_mix.wav')
        for i in range(N): p.stdin.write(frame(i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok')
