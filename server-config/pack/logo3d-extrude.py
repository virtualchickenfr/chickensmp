import numpy as np, cv2
from PIL import Image
L=np.array(Image.open('/tmp/wlogo/new-logo2.png').convert('RGBA'))
h,w=L.shape[:2]; D=70; P=D+30
A=np.zeros((h+2*P,w+2*P),np.float32); A[P:P+h,P:P+w]=L[...,3]/255
out=np.zeros((h+2*P,w+2*P,4),np.float32)
top=np.array([22,58,128.]); bot=np.array([4,12,34.])
for k in range(D,0,-1):
    dx=int(round(k*0.25)); dy=k
    m=np.zeros_like(A); m[dy:,dx:]=A[:-dy,:A.shape[1]-dx] if dx else A[:-dy]
    t=k/D; col=top*(1-t)+bot*t
    # side shading stripe every few px for depth feel
    if k%14==0: col=col*0.8
    sel=m>0.5
    out[sel,:3]=col; out[sel,3]=255
# dark rim around extrusion
ext=(out[...,3]>0).astype(np.uint8)
rim=cv2.dilate(ext,np.ones((7,7),np.uint8))>0
rim&=~(ext>0)
out[rim,:3]=[3,8,22]; out[rim,3]=255
# soft shadow
sh=cv2.GaussianBlur(((out[...,3]>0)).astype(np.float32),(0,0),18)
sh=np.vstack([np.zeros((18,sh.shape[1]),np.float32),sh[:-18]])
base=np.zeros_like(out); base[...,3]=sh*140
img=Image.fromarray(base.astype(np.uint8),'RGBA')
img.alpha_composite(Image.fromarray(out.astype(np.uint8),'RGBA'))
img.alpha_composite(Image.fromarray(L,'RGBA'),(P,P))
img=img.crop(img.getbbox()); img.save('/tmp/wlogo/logo3d.png'); print(img.size)
for n,c in [('d',(17,20,25)),('l',(235,238,245))]:
    bg=Image.new('RGBA',img.size,c+(255,)); bg.alpha_composite(img); bg.convert('RGB').resize((img.width//2,img.height//2)).save(f'/tmp/wlogo/logo3d-{n}.jpg')
