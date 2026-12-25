"""stand.py "<now>" "<log line>" [file=caption …]  – updates live/stand.json and the pictures"""
import sys, json, time, os
from PIL import Image
p = '/home/claude/spawn2/live/stand.json'; d = json.load(open(p)); d['jetzt'] = sys.argv[1]
if sys.argv[2]: d['log'].insert(0, [time.strftime('%H:%M'), sys.argv[2]])
for a in sys.argv[3:]:
    k, c = a.split('=', 1); im = Image.open(f'/tmp/s2/mc_{k}.jpg').convert('RGB'); im.thumbnail((1600, 1000)); f = f'bild-{k}.jpg'; im.save('/home/claude/spawn2/live/' + f, quality=84)
    d['bilder'] = [b for b in d['bilder'] if b[0].split('?')[0] != f]; d['bilder'].append([f, c])
json.dump(d, open(p, 'w'), ensure_ascii=False)
