import sys,json,zipfile,shutil
from PIL import Image,ImageDraw
K1=int(sys.argv[1]) if len(sys.argv)>1 else 132   # board inner width (title width)
LINES=15
F=K1+12; H=LINES*9+17
im=Image.new('RGBA',(F,H),(0,0,0,0)); d=ImageDraw.Draw(im)
BLUE=(0,164,252,255); LIGHT=(127,211,254,255); DARK=(6,40,70,255); OUT=(8,12,20,255)
FILL=(12,16,26,120)
# interior tint
d.rectangle([3,3,F-4,H-4],fill=FILL)
# outer dark line, blue 2px border, inner dark line
d.rectangle([0,0,F-1,H-1],outline=OUT)
d.rectangle([1,1,F-2,H-2],outline=BLUE)
d.rectangle([2,2,F-3,H-3],outline=BLUE)
d.line([1,1,F-2,1],fill=LIGHT); d.line([1,1,1,H-2],fill=LIGHT)   # top-left light
d.line([2,H-2,F-2,H-2],fill=DARK); d.line([F-2,2,F-2,H-2],fill=DARK) # bottom-right shade
d.rectangle([3,3,F-4,H-4],outline=(0,0,0,0))
# corner studs
for (x,y) in [(0,0),(F-5,0),(0,H-5),(F-5,H-5)]:
    d.rectangle([x,y,x+4,y+4],fill=OUT); d.rectangle([x+1,y+1,x+3,y+3],fill=LIGHT); d.point((x+2,y+2),fill=BLUE)
im.save('sb_frame.png')
json.dump({'F':F,'H':H,'K1':K1},open('dims.json','w'))
print(F,H)
