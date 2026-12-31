import sys
from PIL import Image
n=sys.argv[1:];c=Image.new('RGB',(1600,450*((len(n)+1)//2)))
for i,k in enumerate(n): c.paste(Image.open(f'/tmp/s2/r_{k}.png').convert('RGB').resize((800,450)),((i%2)*800,(i//2)*450))
c.save('/tmp/s2/r.png')
