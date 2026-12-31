#!/bin/bash
# sheet.sh view view ... -> /tmp/s2/m.png
cd "$(dirname "$0")" && python3 look.py "$@" >/dev/null && python3 - "$@" <<'P'
import sys
from PIL import Image
n=sys.argv[1:];r=(len(n)+1)//2;c=Image.new('RGB',(1680,473*r))
for i,k in enumerate(n):
    m=Image.open(f'/tmp/s2/{k}.jpg');m.thumbnail((840,473));c.paste(m,((i%2)*840,(i//2)*473))
c.save('/tmp/s2/m.png')
P
