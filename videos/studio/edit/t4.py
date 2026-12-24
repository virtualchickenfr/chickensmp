"""TikTok 4 (play with friends, premium or cracked). python3 t4.py <out> [--sheet]"""
import sys; sys.path.insert(0,'/home/claude/vid/edit')
import tt; from tt import *
CUT=[('V-v1',0,4.8,0.),('V-v2',4.8,9.6,0.),('V-v3',9.6,12.0,0.),('V-v4',12.0,14.4,0.),('V-v5',14.4,16.8,0.),('V-v6',16.8,22.4,0.)]
CAP=[(0.12,4.7,['You can now play','Minecraft with your','friends for free.'],1.9),(4.95,7.1,['Premium','or cracked,'],2.0),(7.2,9.5,['on my server','everyone gets in.'],1.2),(9.7,11.9,['Just set a','password once.'],.9),(12.1,14.3,['Then fight bosses','together.'],1.0),(14.5,16.7,['Or fight','each other.'],.8)]
LT={'V-v1':(lut(1.1,gam=.9),1.14),'V-v2':(lut(1.1,gam=.78),1.14),'V-v3':(lut(1.1,gam=1.12),1.14),'V-v4':(lut(1.12,gam=.68),1.12),'V-v5':(lut(1.1,gam=.86),1.12),'V-v6':(lut(1.1,gam=.84),1.1)}
T=22.4
DARK=cv2.merge([np.repeat(scrim(H,W,top=.55,bot=.12),W,1)]*3)
DARK=cv2.multiply(DARK,cv2.merge([np.repeat((255*(1-.44*np.clip(1-np.abs(np.linspace(0,1,H)-.38)/.3,0,1)**.7)).astype(np.uint8)[:,None],W,1)]*3),scale=1/255)
# Minecraft chat: the pixel font of the game (chat of the real login)
A=cv2.imread('/home/claude/vid/edit/ascii.png',-1); A=(A[...,3] if A.ndim==3 and A.shape[2]==4 else A); A=(A>0).astype(np.uint8)*255
def glyph(c):
    g=A[ord(c)//16*8:ord(c)//16*8+8,ord(c)%16*8:ord(c)%16*8+8]; w=4 if c==' ' else int(np.max(np.where(g.any(0))[0]))+2; return g[:,:w]
def mctext(im,s,x,y,px,col,al=1.):
    for c in s:
        g=cv2.resize(glyph(c),None,fx=px,fy=px,interpolation=cv2.INTER_NEAREST); h,w=g.shape
        for d,q in((px,tuple(v//4 for v in col)),(0,col)):
            r=im[y+d:y+d+h,x+d:x+d+w]; m=(g[:r.shape[0],:r.shape[1]]>0); r[m]=(r[m]*(1-al)+np.array(q[::-1])*al).astype(np.uint8)
        x+=w
    return x
def box(im,x0,y0,x1,y1,a): r=im[y0:y1,x0:x1]; r[:]=(r*(1-a)).astype(np.uint8)
def chat(im,t):
    """types /register, then the answer of the server"""
    a=eo((t-.04)/.12)
    if a<=0: return
    s='/register '; full=s+'******** ********'; n=int(max(0,min(1,(t-.12)/.62))*len(full)); y=1420; done=t>.86
    if not done:
        box(im,60,y,W-60,y+76,.68*a); x=mctext(im,full[:n],84,y+16,5,(255,255,255),a)
        if int(t*4)%2==0: mctext(im,'_',x,y+16,5,(255,255,255),a)
    else:
        box(im,60,y-100,W-60,y-24,.72); mctext(im,'Account created - have fun on ChickenSMP!',78,y-78,4,(0,252,0))
def card(im,t):
    a=eo((t-.15)/.4); blit(im,LP,LA,W/2-lw/2,235+(1-a)*36,a)
    a=eo((t-.75)/.35); put(im,'chickensmp.net',W/2,800+(1-a)*26,98,al=a)
    a=eo((t-1.15)/.35); put(im,'Free to join on Java and Bedrock',W/2,875+(1-a)*18,46,al=a,name='mona',wght=650,track=-.01)
    a=eo((t-1.9)/.35); put(im,'Bring your friends',W/2,1010+(1-a)*22,72,al=a,color=OR,shadow=.95,blur=.26)
def frame(i,cl):
    t=i/FPS; n,(name,a,b,s)=next((k,c) for k,c in enumerate(CUT) if c[1]<=t<c[2]+1e-9 and (t<c[2] or c is CUT[-1]))
    if name not in cl: cl.clear(); cl[name]=Clip(name,s)
    im=cl[name].at(t-a); L,sat=LT[name]; z=1+.045*(1-eo((t-a)/.2)) if n and t-a<.2 else 1.
    im=scale(grade(im,L,sat),z); im=cv2.multiply(im,DARK if name=='V-v6' else cv2.merge([np.repeat(TOP,W,1)]*3),scale=1/255)
    if name=='V-v3': chat(im,t-a)
    if t>=16.8: card(im,t-16.8)
    for c in CAP: lines(im,t,c,330)
    return im
if __name__=='__main__':
    N=int(T*FPS); cl={}; OUT=sys.argv[1]
    if '--sheet' in sys.argv:
        ims=[cv2.resize(frame(i,cl),(270,480),interpolation=cv2.INTER_AREA) for i in range(12,N,22)]; ims+=[ims[0]*0]*((-len(ims))%10); cv2.imwrite(OUT,np.vstack([np.hstack(ims[r:r+10]) for r in range(0,len(ims),10)]),[1,88])
    else:
        p=writer(OUT,W,H,FPS,'/home/claude/vid/edit/t4_mix.wav')
        for i in range(N): p.stdin.write(frame(i,cl).tobytes())
        p.stdin.close(); p.wait(); print('ok')
