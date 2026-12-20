import numpy as np, cv2
from PIL import Image, ImageFilter, ImageChops
a=np.array(Image.open('/tmp/wlogo/old-clean2.png').convert('RGBA')).astype(np.int32)
r,g,b,al=[a[...,i] for i in range(4)]
mx=np.maximum(np.maximum(r,g),b); mn=np.minimum(np.minimum(r,g),b)
sat=(mx-mn)/np.maximum(mx,1)
gray=(al>128)&(sat<0.2)&(mx>45)
blue=(al>128)&(b>120)&(sat>0.35)
navy=(al>0)&~gray&~blue
def disk(rr): return cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(2*rr+1,2*rr+1))
# keep gray letters as one solid shape (fill small holes like the P counter? keep holes)
g8=gray.astype(np.uint8)
g8=cv2.morphologyEx(g8,cv2.MORPH_CLOSE,disk(2))
R=10
ring=cv2.dilate(g8,disk(R))>0
nc=cv2.dilate(blue.astype(np.uint8),disk(14))
ff=nc.copy()*255; m=np.zeros((ff.shape[0]+2,ff.shape[1]+2),np.uint8); cv2.floodFill(ff,m,(0,0),128)
nearC=(nc>0)|(ff==0)
ys=np.where(gray.any(1))[0]; top=ys.min()
out=a.copy()
# remove old navy around SMP (not near CHICKEN)
rm=navy&~nearC&(np.arange(a.shape[0])[:,None]>=top-20)
out[rm]=0
# paint clean outline
paint=ring&(out[...,3]<128)
out[paint]=[29,14,70,255]
# smooth outline edge alpha with antialias: soft ring edge
soft=cv2.GaussianBlur(cv2.dilate(g8,disk(R)).astype(np.float32)*255,(0,0),0.8)
edge=(soft>0)&(soft<255)&(out[...,3]==0)&~nearC
out[edge,:3]=[29,14,70]; out[edge,3]=soft[edge].astype(int)
im=Image.fromarray(out.clip(0,255).astype(np.uint8),'RGBA'); im.save('/tmp/wlogo/smpbg.png')
P=40; W,H=im.width+2*P,im.height+2*P
A=Image.new('L',(W,H),0); A.paste(im.split()[3],(P,P))
def sh(dx,dy,bl,op): return A.transform(A.size,Image.AFFINE,(1,0,-dx,0,1,-dy)).filter(ImageFilter.GaussianBlur(bl)).point(lambda v:int(v*op))
o=Image.new('RGBA',(W,H),(8,4,22,0)); o.putalpha(ImageChops.lighter(sh(6,10,1.5,0.55),sh(6,18,14,0.6))); o.alpha_composite(im,(P,P)); o.save('/tmp/wlogo/logo-final.png')
bg=Image.new('RGBA',(W,H),(235,238,245,255)); bg.alpha_composite(o); bg.convert('RGB').save('/tmp/wlogo/final-l.jpg')
