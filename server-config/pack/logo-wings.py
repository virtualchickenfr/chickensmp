import cairocffi as cairo, math, random
from PIL import Image
W,H=1800,1000
surf=cairo.ImageSurface(cairo.FORMAT_ARGB32,W,H); c=cairo.Context(surf)
random.seed(7)
def feather(cx,cy,ang,L,wid,cols,outline=(0.03,0.08,0.18)):
    # leaf-shaped feather from root (cx,cy) along angle ang (rad), length L
    ca,sa=math.cos(ang),math.sin(ang)
    def P(u,v): return (cx+ca*u-sa*v, cy+sa*u+ca*v)
    c.new_path()
    c.move_to(*P(0,0))
    c.curve_to(*P(L*0.25,-wid),*P(L*0.75,-wid*1.05),*P(L,-wid*0.15))
    c.curve_to(*P(L*1.03,0),*P(L*1.03,0),*P(L,wid*0.15))
    c.curve_to(*P(L*0.75,wid*1.05),*P(L*0.25,wid),*P(0,0))
    c.close_path()
    g=cairo.LinearGradient(*P(0,0),*P(L,0))
    for i,col in enumerate(cols): g.add_color_stop_rgb(i/(len(cols)-1),*col)
    c.set_source(g); c.fill_preserve()
    c.set_source_rgb(*outline); c.set_line_width(5); c.set_line_join(cairo.LINE_JOIN_ROUND); c.stroke()
    # quill + barbs
    c.set_source_rgba(1,1,1,0.35); c.set_line_width(2.5)
    c.move_to(*P(L*0.08,0)); c.line_to(*P(L*0.9,0)); c.stroke()
    for k in range(5):
        u=L*(0.3+0.12*k); c.move_to(*P(u,0)); c.line_to(*P(u+L*0.06,-wid*0.6)); c.stroke()
def hexc(h): return tuple(int(h[i:i+2],16)/255 for i in (1,3,5))
DEEP,BLUE,MID,LIGHT,ICE=hexc('#123E9C'),hexc('#0A6FE0'),hexc('#00A4FC'),hexc('#7FD3FE'),hexc('#E6F7FF')
def wing(side):
    # side=1 right, -1 left; root near the logo top corner
    rx=W/2+side*330; ry=470
    layers=[ # (count, angle from (deg, above horizontal), to, length range, width, colours)
      (9, -8, 62, (430,560), 44, [BLUE,MID,LIGHT]),
      (8, -4, 55, (330,430), 40, [MID,LIGHT,ICE]),
      (7, 0, 48, (220,300), 36, [LIGHT,ICE,(1,1,1)]),
    ]
    for li,(n,a0,a1,(l0,l1),wd,cols) in enumerate(layers):
        for i in range(n):
            t=i/(n-1)
            a=math.radians(a0+(a1-a0)*t)
            L=l0+(l1-l0)*math.sin(t*math.pi*0.85)
            ang=-a if side==1 else math.pi+a
            jitter=random.uniform(-6,6)
            feather(rx+side*li*-25, ry+li*35+jitter, ang, L, wd, cols)
c.set_line_cap(cairo.LINE_CAP_ROUND)
for s in (1,-1): wing(s)
# sparkles
for _ in range(40):
    x=random.choice([random.uniform(80,640),random.uniform(1160,1720)]); y=random.uniform(120,560)
    r=random.uniform(2,6); c.set_source_rgba(1,1,1,random.uniform(.5,.95))
    c.move_to(x-r*2,y); c.line_to(x,y-r*0.4); c.line_to(x+r*2,y); c.line_to(x,y+r*0.4); c.close_path(); c.fill()
    c.move_to(x,y-r*2); c.line_to(x+r*0.4,y); c.line_to(x,y+r*2); c.line_to(x-r*0.4,y); c.close_path(); c.fill()
surf.write_to_png('wings.png')
im=Image.open('wings.png').convert('RGBA')
logo=Image.open('/home/claude/chickensmp-app/assets/logo.png').convert('RGBA')
logo=logo.resize((int(logo.width*1.05),int(logo.height*1.05)),Image.LANCZOS)
im.alpha_composite(logo,((W-logo.width)//2,430))
bbox=im.getbbox(); im=im.crop((bbox[0]-20,bbox[1]-20,bbox[2]+20,bbox[3]+20))
im.save('chickensmp-wings.png')
bg=Image.new('RGBA',im.size,(30,34,44,255)); bg.alpha_composite(im); bg.convert('RGB').resize((im.width//2,im.height//2)).save('preview.jpg')
print(im.size)
