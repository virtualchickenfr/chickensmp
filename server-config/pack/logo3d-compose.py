import numpy as np, cv2
from PIL import Image
C=np.array(Image.open('/mnt/user-data/uploads/Downloads/csmp-chicken.png').convert('RGBA'))
a=C[...,3]>128; rgb=C[...,:3].astype(int)
NAVY=np.median(C[a&(rgb[...,2]<90)&(rgb[...,0]<40)][:,:3],axis=0).astype(np.uint8)
al=a.astype(np.uint8)
def fill(alpha,k):
    cl=cv2.morphologyEx(alpha,cv2.MORPH_CLOSE,cv2.getStructuringElement(cv2.MORPH_RECT,(k,k)))
    ff=(cl*255).copy(); m=np.zeros((ff.shape[0]+2,ff.shape[1]+2),np.uint8); cv2.floodFill(ff,m,(0,0),128)
    return (cl>0)|(ff==0)
full=fill(al,71); new=full&~a; C[new,:3]=NAVY; C[new,3]=255
ys,xs=np.where(C[...,3]>0); chick=C[ys.min():ys.max()+1,xs.min():xs.max()+1]
S=np.array(Image.open('/mnt/user-data/uploads/Downloads/csmp-smp-front.png').convert('RGBA'))
ys,xs=np.where(S[...,3]>0); S=S[ys.min():ys.max()+1,xs.min():xs.max()+1].copy()
sa=(S[...,3]>128).astype(np.uint8)
sfull=fill(sa,301); new=sfull&~(sa>0); S[new,:3]=NAVY; S[new,3]=255
H=int(chick.shape[0]*0.62); W=int(S.shape[1]*H/S.shape[0])
sm=Image.fromarray(S,'RGBA').resize((W,H),Image.LANCZOS)
ch=Image.fromarray(chick,'RGBA')
OUT=24
Wt=max(ch.width,W); Ht=ch.height+H-OUT
canvas=Image.new('RGBA',(Wt,Ht),(0,0,0,0))
canvas.alpha_composite(sm,((Wt-W)//2,ch.height-OUT))
canvas.alpha_composite(ch,((Wt-ch.width)//2,0))
canvas.save('/tmp/wlogo/new-logo2.png'); print(canvas.size)
bg=Image.new('RGBA',canvas.size,(17,20,25,255)); bg.alpha_composite(canvas); bg.convert('RGB').resize((canvas.width//2,canvas.height//2)).save('/tmp/wlogo/new2-d.jpg')
