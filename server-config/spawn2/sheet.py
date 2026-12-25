import sys
from PIL import Image
n=sys.argv[2:]; k=2 if len(n)>1 else 1; r=(len(n)+k-1)//k; c=Image.new('RGB',(1280*k,720*r))
for i,q in enumerate(n): im=Image.open(f'/tmp/s2/{q}.jpg'); im.thumbnail((1280,720)); c.paste(im,((i%k)*1280,(i//k)*720))
c.thumbnail((2000,2000)); c.save(f'/tmp/s2/{sys.argv[1]}.jpg',quality=88)
