import cv2, numpy as np
def load(p): 
    a=cv2.imread(p,-1).astype(np.float32); return a/(65535 if a.max()>255 else 255)
def bloom(a,th=.75,amt=.5,s=(.006,.02,.06)):
    h,w=a.shape[:2]; b=np.clip(a[...,:3]-th,0,1)/(1-th)*a[...,:3]; sm=cv2.resize(b,(w//4,h//4),interpolation=cv2.INTER_AREA); o=0
    for k in s: o=o+cv2.GaussianBlur(sm,(0,0),max(.6,k*w/4))
    o=cv2.resize(o,(w,h))*amt/len(s)*2; return 1-(1-a[...,:3])*(1-np.clip(o,0,1))
def fog(a,z,near,far,col,amt=1,power=1.4):
    k=np.clip((z-near)/(far-near),0,1)**power*amt; return a[...,:3]*(1-k[...,None])+np.array(col[::-1],np.float32)*k[...,None]
def grade(a,contrast=1.08,sat=1.08,gamma=1.0,vig=.25):
    a=np.clip(a,0,1)**gamma; g=a.mean(-1,keepdims=True); a=g+(a-g)*sat; a=np.clip(a,0,1); a=a+(contrast-1)*4*a*(1-a)*(a-.5); h,w=a.shape[:2]
    y,x=np.mgrid[0:h,0:w].astype(np.float32); r=((x/w-.5)**2+(y/h-.5)**2)*2; return np.clip(a*(1-vig*r[...,None]),0,1)
def save(p,a): cv2.imwrite(p,np.clip(a*255+.5,0,255).astype(np.uint8),[cv2.IMWRITE_JPEG_QUALITY,93])
