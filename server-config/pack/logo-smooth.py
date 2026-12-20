import cv2, numpy as np, colorsys
from PIL import Image
im=Image.open('/home/claude/chickensmp-app/server-config/pack/logo-large-clean.png').convert('RGBA')
im=im.crop(im.getbbox()); a=np.array(im).astype(np.float32)
pad=4; a=np.pad(a,((pad,pad),(pad,pad),(0,0))); h,w=a.shape[:2]
r,g,b,al=[a[...,i]/255 for i in range(4)]
mx=np.maximum(np.maximum(r,g),b); mn=np.minimum(np.minimum(r,g),b); sat=np.where(mx>0,(mx-mn)/np.maximum(mx,1e-6),0)
C=np.zeros((h,w),np.int32)  # 0 transparent
vis=al>0.5
dark=vis&((mx<0.18)|((mx<0.33)&(sat>0.4)))
blue=vis&~dark&(sat>0.35)&(b>=g)
gray=vis&~dark&~blue
C[dark]=1
C[blue&(b*255>=172)]=2; C[blue&(b*255<172)]=3
C[gray&(mx>=0.32)]=4; C[gray&(mx<0.32)]=5
from scipy import ndimage
for it in range(2):
  for k in range(6):
    lab,n=ndimage.label(C==k)
    sz=ndimage.sum(np.ones_like(lab),lab,range(1,n+1))
    for i,z in enumerate(sz):
      if z<8:
        m=lab==i+1; d=ndimage.binary_dilation(m)&~m
        v=np.bincount(C[d],minlength=6); C[m]=v.argmax()
for k in range(6): print(k,(C==k).sum())
S=12; T=S*2
# per-class colour by row
def rowcol(k):
    cols=np.zeros((h,3)); have=np.zeros(h,bool)
    for y in range(h):
        m=C[y]==k
        if m.sum(): cols[y]=np.median(a[y,m,:3],axis=0); have[y]=True
    ys=np.arange(h)
    if have.sum()==0: return cols
    for i in range(3): cols[:,i]=np.interp(ys,ys[have],cols[have,i])
    cols=cv2.GaussianBlur(cols.astype(np.float32).reshape(h,1,3),(1,0),sigmaX=0.1,sigmaY=1.2).reshape(h,3)
    return cols
best=None
for k in range(6):
    m=(C==k).astype(np.float32)
    u=cv2.resize(m,(w*T,h*T),interpolation=cv2.INTER_CUBIC)
    u=cv2.GaussianBlur(u,(0,0),T*0.6)
    if best is None: best=u.copy(); arg=np.zeros(u.shape,np.int32)
    else: sel=u>best; best[sel]=u[sel]; arg[sel]=k
out=np.zeros((h*T,w*T,4),np.float32)
yy=(np.arange(h*T)+0.5)/T-0.5
for k in range(1,6):
    rc=rowcol(k)
    colk=np.stack([np.interp(yy,np.arange(h),rc[:,i]) for i in range(3)],1)
    m=arg==k
    out[m,:3]=np.broadcast_to(colk[:,None,:],(h*T,w*T,3))[m]
    out[m,3]=255
out[...,:3]*=out[...,3:4]/255
sm=cv2.resize(out,(w*S,h*S),interpolation=cv2.INTER_AREA)
aa=sm[...,3:4]; sm[...,:3]=np.where(aa>0,sm[...,:3]*255/np.maximum(aa,1e-3),0)
Image.fromarray(np.clip(sm,0,255).astype(np.uint8),'RGBA').save('/tmp/wlogo/smooth.png')
bg=Image.new('RGBA',(w*S,h*S),(30,30,40,255)); bg.alpha_composite(Image.open('/tmp/wlogo/smooth.png'))
bg.convert('RGB').resize((w*S//2,h*S//2)).save('/tmp/wlogo/sm-prev.jpg')
