# pv.py <raw name> <out jpg> [n cols w]  (low memory: only the needed frames, already small)
import sys,subprocess,numpy as np,cv2
a=sys.argv; f='/home/claude/vid/raw/'+a[1]+'.mkv'; n,c,w=(int(x) for x in (a[3:6] if len(a)>5 else (8,8,300)))
v=cv2.VideoCapture(f); L=[]
while True:
    ok,im=v.read()
    if not ok: break
    L.append(cv2.resize(im,(w,round(im.shape[0]*w/im.shape[1])),interpolation=cv2.INTER_AREA))
ims=[L[round(i*(len(L)-1)/(n-1))] for i in range(n)]; ims+=[ims[0]*0]*((-n)%c); cv2.imwrite(a[2],np.vstack([np.hstack(ims[r:r+c]) for r in range(0,len(ims),c)]),[1,88]); print(len(L),'frames')
