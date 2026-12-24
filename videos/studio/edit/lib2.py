import numpy as np, cv2, subprocess, functools, math
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F='/home/claude/vid/fonts/'; RAW='/home/claude/vid/raw/'
@functools.lru_cache(None)
def font(name,size,wght):
    f=ImageFont.truetype(F+name+'.ttf',size)
    f.set_variation_by_axes([wght]); return f
def adv(f,s,track): 
    x=0; out=[]
    for i,c in enumerate(s): out.append(x); x+=f.getlength(s[i:i+2])-f.getlength(s[i+1:i+2]) if i+1<len(s) else f.getlength(c); x+=track
    return out,x-track
@functools.lru_cache(None)
def text(s,size,name='hubot-x',wght=900,color=(255,255,255),track=-.03,shadow=.55,blur=.16,pad=None):
    """RGBA uint8 (premultiplied later) of one line, with a soft shadow; returns (img, ox, oy, width) - ox/oy = offset of the text origin (left, baseline)"""
    f=font(name,size,wght); xs,w=adv(f,s,track*size); a,d=f.getmetrics(); p=pad or int(size*.45); W=int(w+2*p)+2; H=a+d+2*p
    m=Image.new('L',(W,H),0); dr=ImageDraw.Draw(m)
    for c,x in zip(s,xs): 
        t=Image.new('L',(W,H),0); ImageDraw.Draw(t).text((p+x,p),c,font=f,fill=255); m=Image.fromarray(np.maximum(np.array(m),np.array(t)))
    M=np.array(m,np.float32)/255; S=cv2.GaussianBlur(np.roll(M,int(size*.05),0),(0,0),size*blur)*shadow*1.5; S=np.clip(S,0,shadow)
    A=M+S*(1-M); rgb=np.zeros((H,W,3),np.float32); rgb[:]=np.array(color[::-1],np.float32); prem=rgb*M[...,None]
    return prem,A,p,p+a,w
def blit(im,prem,A,x,y,al=1.):
    x=int(round(x)); y=int(round(y)); H,W=im.shape[:2]; h,w=A.shape; x0,y0=max(0,x),max(0,y); x1,y1=min(W,x+w),min(H,y+h)
    if x1<=x0 or y1<=y0 or al<=0: return
    r=im[y0:y1,x0:x1].astype(np.float32); a=A[y0-y:y1-y,x0-x:x1-x,None]*al; r=r*(1-a)+prem[y0-y:y1-y,x0-x:x1-x]*al; im[y0:y1,x0:x1]=np.clip(r,0,255).astype(np.uint8)
def put(im,s,cx,base,size,al=1.,anchor='c',**k):
    p,A,ox,oy,w=text(s,size,**k); x=cx-(w/2 if anchor=='c' else 0 if anchor=='l' else w)-ox; blit(im,p,A,x,base-oy,al); return w
def width(s,size,name='hubot-x',wght=900,track=-.03): return adv(font(name,size,wght),s,track*size)[1]
def eo(u): u=min(1,max(0,u)); return 1-(1-u)**3
def io(u): u=min(1,max(0,u)); return u*u*(3-2*u)
def words(im,t,lines,cx,base,size,lead=1.02,color=(255,255,255)):
    """lines: [[(word,time)...]...]: every word appears at its time"""
    for i,l in enumerate(lines):
        sp=size*.24; ws=[width(w,size) for w,_ in l]; x=cx-(sum(ws)+sp*(len(l)-1))/2
        for (w,tw),wd in zip(l,ws):
            u=(t-tw)/.16
            if u>0: put(im,w,x,base+i*size*lead+(1-eo(u))*size*.22,size,al=eo(u),anchor='l',color=color)
            x+=wd+sp
def lut(con=1.08,sat=1.1,gam=1.,lift=0): 
    x=np.arange(256)/255; y=np.clip((x**gam-.5)*con+.5+lift,0,1); return (y*255).astype(np.uint8)
def grade(im,L,sat=1.1):
    im=cv2.LUT(im,L)
    if sat!=1: g=cv2.cvtColor(cv2.cvtColor(im,cv2.COLOR_BGR2GRAY),cv2.COLOR_GRAY2BGR); im=cv2.addWeighted(im,sat,g,1-sat,0)
    return im
class Clip:
    """raw film, frame by game time (nearest); speed <1 = slower"""
    def __init__(s,name,start=0.,speed=1.,fps=30): s.v=cv2.VideoCapture(RAW+name+'.mkv'); s.fps=fps; s.i=-1; s.im=None; s.start=start; s.speed=speed; s.n=int(round(s.v.get(7))) 
    def at(s,t):
        k=int((s.start+t*s.speed)*s.fps+1e-6)
        while s.i<k:
            ok,im=s.v.read()
            if not ok: break
            s.im=im; s.i+=1
        return s.im.copy()
def scale(im,z,cx=.5,cy=.5):
    if abs(z-1)<1e-4: return im
    H,W=im.shape[:2]; M=np.float32([[z,0,W*cx*(1-z)],[0,z,H*cy*(1-z)]]); return cv2.warpAffine(im,M,(W,H),flags=cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE)
def scrim(H,W,top=0.,bot=.5,h=.42):
    y=np.linspace(0,1,H)[:,None]; a=np.clip((y-(1-h))/h,0,1); a=a*a*(3-2*a)*bot; b=np.clip((.25-y)/.25,0,1)**1.5*top; return ((1-np.maximum(a,b))*255).astype(np.uint8)
def writer(out,W,H,fps,audio=None):
    c=['ffmpeg','-nostdin','-y','-loglevel','error','-f','rawvideo','-pix_fmt','bgr24','-s',f'{W}x{H}','-r',str(fps),'-i','-']+(['-i',audio,'-c:a','aac','-b:a','256k','-shortest'] if audio else [])+['-c:v','libx264','-preset','medium','-crf','19','-maxrate','20M','-bufsize','40M','-pix_fmt','yuv420p','-color_primaries','bt709','-color_trc','bt709','-colorspace','bt709','-movflags','+faststart',out]
    c.remove('-nostdin'); return subprocess.Popen(c,stdin=subprocess.PIPE)
