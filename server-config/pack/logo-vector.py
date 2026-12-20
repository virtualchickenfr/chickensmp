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

import cairocffi as cairo
from scipy import ndimage as _nd
_l,_n=_nd.label(C==0)
_edge=set(_l[0])|set(_l[-1])|set(_l[:,0])|set(_l[:,-1])
for _i in range(1,_n+1):
    if _i not in _edge: C[_l==_i]=1
SC=24; U=8
W2,H2=w*SC,h*SC
surf=cairo.ImageSurface(cairo.FORMAT_ARGB32,W2,H2); cr=cairo.Context(surf)
svg=[f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}">','<defs>']
def rowcol(k):
    cols=np.zeros((h,3)); have=np.zeros(h,bool)
    for y in range(h):
        m=C[y]==k
        if m.sum(): cols[y]=np.median(a[y,m,:3],axis=0); have[y]=True
    ys=np.arange(h)
    for i in range(3): cols[:,i]=np.interp(ys,ys[have],cols[have,i])
    return cv2.GaussianBlur(cols.astype(np.float32).reshape(h,1,3),(1,0),sigmaX=0.1,sigmaY=1.5).reshape(h,3)
def polys(mask):
    m=cv2.resize(mask.astype(np.uint8)*255,(w*U,h*U),interpolation=cv2.INTER_NEAREST)
    m=(m>127).astype(np.uint8)
    cs,_=cv2.findContours(m,cv2.RETR_CCOMP,cv2.CHAIN_APPROX_NONE)
    return [(cv2.approxPolyDP(c,U*1.05,True)[:,0,:]+0.5)/U for c in cs if len(c)>=3]
paths=[]
order=[(1,(C>0)),(3,(C==3)|(C==2)),(2,C==2),(5,(C==5)|(C==4)),(4,C==4)]
for gi,(k,mask) in enumerate(order):
    rc=rowcol(k); ys=np.where(mask.any(1))[0]; y0,y1=ys.min(),ys.max()+1
    g=cairo.LinearGradient(0,y0*SC,0,y1*SC)
    svg.append(f'<linearGradient id="g{gi}" x1="0" y1="{y0}" x2="0" y2="{y1}" gradientUnits="userSpaceOnUse">')
    for y in range(y0,y1):
        t=(y+0.5-y0)/(y1-y0); c=rc[y]/255
        g.add_color_stop_rgb(t,*c); svg.append(f'<stop offset="{t:.4f}" stop-color="rgb({int(rc[y][0])},{int(rc[y][1])},{int(rc[y][2])})"/>')
    svg.append('</linearGradient>')
    d=''
    cr.new_path(); cr.set_fill_rule(cairo.FILL_RULE_EVEN_ODD)
    for p in polys(mask):
        cr.move_to(*(p[0]*SC))
        for q in p[1:]: cr.line_to(*(q*SC))
        cr.close_path()
        d+='M'+' L'.join(f'{x:.3f},{y:.3f}' for x,y in p)+'Z'
    cr.set_source(g); cr.fill()
    paths.append(f'<path fill-rule="evenodd" fill="url(#g{gi})" d="{d}"/>')
svg.append('</defs>'); svg+=paths; svg.append('</svg>')
surf.write_to_png('/tmp/wlogo/mid2.png'); open('/tmp/wlogo/mid2.svg','w').write('\n'.join(svg))
from PIL import Image
im=Image.open('/tmp/wlogo/mid2.png'); bg=Image.new('RGBA',im.size,(30,30,40,255)); bg.alpha_composite(im)
bg.convert('RGB').resize((im.width//4,im.height//4),Image.LANCZOS).save('/tmp/wlogo/mid2-prev.jpg')
bg.convert('RGB').crop((0,0,1600,900)).save('/tmp/wlogo/mid2-zoom.jpg'); print(im.size)
