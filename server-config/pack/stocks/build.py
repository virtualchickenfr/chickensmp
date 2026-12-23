"""Panels of the /stocks screens (ChickenSMPStocks 4). python3 build.py <pack in.zip> <pack out.zip>
Minecraft can't show glyphs wider than 256 px, so the wide panels are two halves."""
import io, json, sys, zipfile
from PIL import Image
BLUE, YELLOW = (0, 164, 252), (252, 227, 0)
def panel(w, h, edge, lines=()):
    im = Image.new('RGBA', (w, h))
    for y in range(h):
        k = y/(h-1); c = tuple(round(a+(b-a)*k) for a, b in zip((30, 37, 50), (17, 20, 28)))
        if y < 9: t = (1-y/9)*.22; c = tuple(round(a+(b-a)*t) for a, b in zip(c, edge))   # soft light below the edge
        for x in range(w): im.putpixel((x, y), c+(242,))
    for y in lines:
        for x in range(6, w-6): im.putpixel((x, y), (48, 58, 76, 255))
    for x in range(w): im.putpixel((x, 0), edge+(255,)); im.putpixel((x, h-1), (44, 54, 71, 255))
    for y in range(1, h-1): im.putpixel((0, y), (44, 54, 71, 255)); im.putpixel((w-1, y), (44, 54, 71, 255))
    for x, y in ((0, 0), (w-1, 0), (0, h-1), (w-1, h-1)): im.putpixel((x, y), (0, 0, 0, 0))
    return im
W = 320
art = [('box', 0xE400, panel(104, 30, BLUE), 6), ('chart', 0xE402, panel(W, 62, BLUE, (15, 29, 43, 57)), 8), ('panel', 0xE404, panel(W, 40, YELLOW), 6), ('row', 0xE406, panel(W, 17, (44, 54, 71)), 4), ('head', 0xE408, panel(W, 30, YELLOW), 8)]
zi = zipfile.ZipFile(sys.argv[1]); F = 'assets/chickensmp/font/stocks.json'; T = 'assets/chickensmp/textures/font/stocks/v4_'
font = json.loads(zi.read(F)); font['providers'] = [p for p in font['providers'] if 'v4_' not in p.get('file', '')]; out = {}
def add(name, code, im, asc):
    b = io.BytesIO(); im.save(b, 'PNG'); out[f'{T}{name}.png'] = b.getvalue()
    font['providers'].append({'type': 'bitmap', 'file': f'chickensmp:font/stocks/v4_{name}.png', 'height': im.height, 'ascent': asc, 'chars': [chr(code)]})
for name, code, im, asc in art:
    if im.width <= 256: add(name, code, im, asc)
    else: add(name+'_l', code, im.crop((0, 0, W//2, im.height)), asc); add(name+'_r', code+1, im.crop((W//2, 0, W, im.height)), asc)
out[F] = json.dumps(font).encode()
with zipfile.ZipFile(sys.argv[2], 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as zo:
    for i in zi.infolist():
        if i.filename not in out and not i.filename.startswith(T): zo.writestr(i, zi.read(i.filename), compress_type=i.compress_type)
    for n, b in out.items():
        z = zipfile.ZipInfo(n, (2026, 12, 23, 12, 0, 0)); z.compress_type = zipfile.ZIP_DEFLATED; z.external_attr = 0o644 << 16; zo.writestr(z, b)
