"""TikTok 3 (gift hunt). python3 t3.py <out> [--sheet]"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
import tt; from tt import *
UNTIL='3 days only, until December 26'
CUT=[('G-g1',0,4.8,.1),('G-g2',4.8,7.2,0.),('G-g3',7.2,9.6,0.),('G-g4',9.6,12.0,0.),('G-g5',12.0,22.4,0.)]
CAP=[(0.12,2.05,['I hid 20 presents'],1.2),(2.15,4.7,['at the spawn of my','Minecraft server.'],1.5),(4.95,7.1,['Some have $500K.'],.9),(7.35,9.5,['Some have shards.'],.9),(9.75,11.9,['And two of them','have $5 million.'],1.2),(12.2,14.3,['Find all 20','and you get a tag'],1.4),(14.4,16.65,['you can only get','this year.'],1.1)]
LT={'G-g1':(lut(1.08,gam=.86),1.14),'G-g2':(lut(1.09,gam=.76),1.16),'G-g3':(lut(1.09,gam=.76),1.14),'G-g4':(lut(1.1,gam=.76),1.14),'G-g5':(lut(1.12,gam=.60),1.16)}
T=22.4
def card(im,t):
    a=eo((t-.15)/.4); blit(im,LP,LA,W/2-lw/2,380+(1-a)*36,a)
    a=eo((t-.75)/.35); put(im,'chickensmp.net',W/2,955+(1-a)*26,98,al=a)
    a=eo((t-1.15)/.35); put(im,'Free to join on Java and Bedrock',W/2,1030+(1-a)*18,46,al=a,name='mona',wght=650,track=-.01)
    a=eo((t-1.9)/.35); put(im,UNTIL,W/2,1190+(1-a)*22,58,al=a,color=OR)
def frame(i,cl):
    t=i/FPS; n,(name,a,b,s)=next((k,c) for k,c in enumerate(CUT) if c[1]<=t<c[2]+1e-9 and (t<c[2] or c is CUT[-1]))
    if name not in cl: cl.clear(); cl[name]=Clip(name,s)
    im=cl[name].at(t-a); L,sat=LT[name]; z=1+.045*(1-eo((t-a)/.2)) if n and t-a<.2 else 1.
    im=scale(grade(im,L,sat),z); im=cv2.multiply(im,cv2.merge([np.repeat(TOP,W,1)]*3),scale=1/255)
    if t>=16.8: card(im,t-16.8)
    for c in CAP: lines(im,t,c,330)
    return im
if __name__=='__main__':
    N=int(T*FPS); cl={}; OUT=sys.argv[1]
    if '--sheet' in sys.argv:
        ims=[cv2.resize(frame(i,cl),(270,480),interpolation=cv2.INTER_AREA) for i in range(12,N,22)]; ims+=[ims[0]*0]*((-len(ims))%10); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+10]) for r in range(0,len(ims),10)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,'/home/claude/vid/edit/t3_mix.wav')
        for i in range(N): p.stdin.write(frame(i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok')
