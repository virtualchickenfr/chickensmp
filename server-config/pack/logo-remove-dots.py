import numpy as np, cv2
from PIL import Image
im=np.array(Image.open('/home/claude/chickensmp-app/assets/logo-old.png').convert('RGBA')).astype(np.float32)
hsv=cv2.cvtColor(im[...,:3].astype(np.uint8),cv2.COLOR_RGB2HSV).astype(np.int32)
H,S,V=hsv[...,0],hsv[...,1],hsv[...,2]
blue=(im[...,3]>200)&(H>85)&(H<115)&(V>120)
cand=blue&(S<158)&(V<250)
dm=cv2.dilate(cand.astype(np.uint8),np.ones((5,5),np.uint8))>0
dm&=blue&(V<250)&~((S<160)&(V>=250))
good=blue&~dm&(S>=160)&(V<240)&(H>=93)
out=im.copy(); h,w=S.shape
for y in range(h):
    row=dm[y]
    if not row.any(): continue
    gx=np.where(good[y])[0]
    if len(gx)<2: continue
    for x in np.where(row)[0]:
        i=np.searchsorted(gx,x)
        if i==0 or i==len(gx): continue
        l,r=gx[i-1],gx[i]
        if r-l>60: continue
        t=(x-l)/(r-l); out[y,x,:3]=im[y,l,:3]*(1-t)+im[y,r,:3]*t
Image.fromarray(out.clip(0,255).astype(np.uint8),'RGBA').save('/tmp/wlogo/old-clean.png')
c=Image.open('/tmp/wlogo/old-clean.png').crop((0,0,520,250)).resize((1040,500),Image.NEAREST)
bg=Image.new('RGBA',c.size,(255,0,255,255)); bg.alpha_composite(c); bg.save('/tmp/wlogo/oldz2.png')
