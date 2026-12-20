"""Custom GUI screens for ChickenSMPDungeons in the EconomyCore/ChickenSMP style (same base as chickensmp_ah/*.png).
Needs: base texture (shop_main.png from the live pack) and the vanilla font (ascii.png from the 1.21.11 client jar).
usage: python3 gui_textures.py <shop_main.png> <ascii.png> <out_dir>
Writes <out_dir>/assets/minecraft/textures/font/chickensmp_dungeons/*.png + providers.json (font providers to merge)."""
import sys, os, json, math, random
from PIL import Image

BASE, ASCII, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
F = Image.open(ASCII).convert('RGBA')
DARK, BG, HI = (16, 17, 22, 255), (43, 45, 55, 255), (62, 65, 80, 255)
C_D, C_F, C_L = (20, 21, 26, 255), (31, 33, 40, 255), (69, 73, 89, 255)

TABS = {
    'orange': dict(main=(242, 163, 58), hi=(255, 212, 138), sh=(184, 110, 20), tx=(59, 32, 6), th=(247, 196, 112)),
    'blue':   dict(main=(58, 150, 242), hi=(150, 210, 255), sh=(20, 95, 184), tx=(6, 30, 59), th=(120, 190, 250)),
    'gold':   dict(main=(242, 205, 40), hi=(255, 240, 150), sh=(184, 145, 10), tx=(59, 46, 6), th=(250, 228, 120)),
    'purple': dict(main=(163, 70, 242), hi=(215, 160, 255), sh=(110, 30, 184), tx=(38, 6, 59), th=(200, 140, 250)),
}

def glyph(ch):
    c = ord(ch); gx, gy = (c % 16) * 8, (c // 16) * 8
    g = F.crop((gx, gy, gx + 8, gy + 8)); w = 0
    for x in range(8):
        if any(g.getpixel((x, y))[3] for y in range(8)): w = x + 1
    return g, w

def text_pixels(s):
    pts, x = [], 0
    for ch in s:
        if ch == ' ': x += 4; continue
        g, w = glyph(ch)
        pts += [(x + gx, gy) for gx in range(w) for gy in range(8) if g.getpixel((gx, gy))[3]]
        x += w + 1
    return pts, max(0, x - 1)

def put(px, x, y, c):
    px[x, y] = tuple(c) + ((255,) if len(c) == 3 else ())

def draw_text(im, s, cx, y, col, shadow, center=True):
    px = im.load(); pts, w = text_pixels(s)
    x0 = cx - w // 2 if center else cx
    for (x, yy) in pts: put(px, x0 + x + 1, y + yy + 1, shadow)
    for (x, yy) in pts: put(px, x0 + x, y + yy, col)
    return w

def base():
    im = Image.open(BASE).convert('RGBA'); px = im.load()
    W = im.width
    # wipe the old tab and the top container area
    for y in range(0, 16):
        for x in range(W): px[x, y] = (0, 0, 0, 0)
    row16 = [px[2, 16], px[2, 17]]
    for x in range(2, W - 2):
        px[x, 16] = row16[0]; px[x, 17] = row16[1]
    for y in range(18, 96):
        for x in range(2, W - 2): px[x, y] = BG
    return im

def tab(im, label, pal):
    p = TABS[pal]; px = im.load()
    _, tw = text_pixels(label)
    w = tw + 14; x0 = (im.width - w) // 2; x1 = x0 + w - 1
    for x in range(x0 + 1, x1): px[x, 1] = DARK
    for y in range(2, 19):
        px[x0, y] = DARK; px[x1, y] = DARK
        for x in range(x0 + 1, x1): put(px, x, y, p['main'])
        put(px, x0 + 1, y, p['hi']); put(px, x1 - 1, y, p['sh'])
    for x in range(x0 + 1, x1): put(px, x, 2, p['hi'])
    draw_text(im, label, im.width // 2, 6, p['tx'], p['th'])

def cell(im, r, c, frame=None, top=33):
    """Slot frame like the AH textures; frame = accent colour for a 1px coloured ring around it."""
    px = im.load(); x0, y0 = 7 + 18 * c, top + 18 * r
    for y in range(18):
        for x in range(18):
            X, Y = x0 + x, y0 + y
            if x == 0 or y == 0: px[X, Y] = C_D
            elif x == 17 or y == 17: px[X, Y] = C_L
            else: px[X, Y] = C_F
    if frame:
        for i in range(-1, 19):
            for (X, Y) in ((x0 + i, y0 - 1), (x0 + i, y0 + 18), (x0 - 1, y0 + i), (x0 + 18, y0 + i)):
                put(px, X, Y, frame)
        for (X, Y) in ((x0 - 1, y0 - 1), (x0 + 18, y0 - 1), (x0 - 1, y0 + 18), (x0 + 18, y0 + 18)):
            put(px, X, Y, (255, 255, 255))

def lerp(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

def banner(im, theme, x0=7, y0=19, x1=168, y1=89, seed=1):
    """Cave banner: gradient, glow, stalactites/stalagmites, sparkles; theme = list of (x_fraction, palette)."""
    rnd = random.Random(seed); px = im.load()
    W, H = x1 - x0, y1 - y0
    top_h = [3 + int(4 * abs(math.sin(i * 0.37)) + rnd.random() * 9 * (rnd.random() < 0.35)) for i in range(W)]
    bot_h = [2 + int(3 * abs(math.sin(i * 0.23 + 1)) + rnd.random() * 7 * (rnd.random() < 0.3)) for i in range(W)]
    for x in range(W):
        f = x / (W - 1)
        pal = theme[0][1]
        for (fx, p) in theme:
            if f >= fx: pal = p
        # blend across theme boundaries
        for (fx, p) in theme[1:]:
            if abs(f - fx) < 0.06: pal = {k: lerp(theme[[t[0] for t in theme].index(fx) - 1][1][k], p[k], (f - fx + 0.06) / 0.12) for k in p}
        for y in range(H):
            t = y / (H - 1)
            c = lerp(pal['top'], pal['bot'], t)
            glow = max(0, 1 - abs(t - 0.62) * 3.2)
            c = lerp(c, pal['glow'], glow * 0.35)
            if y < top_h[x]: c = lerp(pal['rock'], (0, 0, 0), 0.25)
            elif y == top_h[x]: c = lerp(pal['rock'], pal['glow'], 0.25)
            if y > H - 1 - bot_h[x]: c = pal['rock']
            elif y == H - 1 - bot_h[x]: c = lerp(pal['rock'], pal['glow'], 0.3)
            put(px, x0 + x, y0 + y, c)
    for _ in range(28):
        x = rnd.randrange(4, W - 4); y = rnd.randrange(8, H - 8)
        f = x / (W - 1); pal = theme[0][1]
        for (fx, p) in theme:
            if f >= fx: pal = p
        put(px, x0 + x, y0 + y, pal['spark'])
    # frame
    for x in range(x0 - 1, x1 + 1):
        put(px, x, y0 - 1, DARK[:3]); put(px, x, y1, DARK[:3])
    for y in range(y0 - 1, y1 + 1):
        put(px, x0 - 1, y, DARK[:3]); put(px, x1, y, DARK[:3])

MOSS = dict(top=(14, 22, 14), bot=(40, 58, 26), glow=(120, 180, 60), rock=(24, 28, 22), spark=(190, 240, 120))
LAVA = dict(top=(26, 12, 10), bot=(92, 30, 12), glow=(252, 120, 20), rock=(30, 20, 18), spark=(255, 200, 80))
ICE = dict(top=(10, 18, 34), bot=(40, 80, 120), glow=(120, 200, 255), rock=(22, 30, 44), spark=(220, 245, 255))
AMETHYST = dict(top=(18, 10, 30), bot=(60, 30, 96), glow=(180, 110, 255), rock=(26, 20, 36), spark=(230, 200, 255))
VOID = dict(top=(6, 3, 12), bot=(46, 18, 70), glow=(220, 90, 255), rock=(214, 218, 150), spark=(255, 230, 255))

def save(im, name):
    d = os.path.join(OUT, 'assets/minecraft/textures/font/chickensmp_dungeons'); os.makedirs(d, exist_ok=True)
    im.save(os.path.join(d, name + '.png'))

GREEN, ORANGE, RED, BLUE, YELLOW, GRAY, PURPLE = (0, 252, 0), (249, 118, 3), (252, 0, 0), (0, 164, 252), (252, 227, 0), (170, 170, 170), (163, 3, 249)
LABEL, SHADOW = (235, 235, 235), (30, 30, 36)

# ---- main menu: slots 10 (hollow), 13 (frost), 16 (void), 18 (party), 22 (stats), 26 (close)
im = base(); tab(im, 'DUNGEONS', 'orange')
banner(im, [(0, LAVA), (0.36, ICE), (0.68, VOID)], seed=3)
draw_text(im, 'CHOOSE A DUNGEON', im.width // 2, 22, LABEL, SHADOW)
cell(im, 1, 1, ORANGE); cell(im, 1, 4, (120, 200, 255)); cell(im, 1, 7, PURPLE)
cell(im, 2, 0, BLUE); cell(im, 2, 4, YELLOW); cell(im, 2, 8, RED)
draw_text(im, 'HOLLOW', 34, 39, (255, 190, 120), SHADOW)
draw_text(im, 'FROST', 88, 39, (190, 230, 255), SHADOW)
draw_text(im, 'VOID', 142, 39, (225, 160, 255), SHADOW)
save(im, 'main')

# ---- difficulty: 11/13/15 normal/hard/nightmare, 18 back, 26 party
for name, label, pal, theme, seed in [('diff_hollow', 'THE HOLLOW DEPTHS', 'orange', [(0, MOSS), (0.4, LAVA), (0.75, AMETHYST)], 5),
                                      ('diff_frost', 'FROSTFANG CAVERNS', 'blue', [(0, ICE)], 7),
                                      ('diff_void', 'THE VOID RIFT', 'purple', [(0, VOID)], 9)]:
    im = base(); tab(im, label, pal)
    banner(im, theme, seed=seed)
    draw_text(im, 'CHOOSE A DIFFICULTY', im.width // 2, 22, LABEL, SHADOW)
    cell(im, 1, 1, GREEN); cell(im, 1, 4, ORANGE); cell(im, 1, 7, RED)
    cell(im, 2, 0, GRAY); cell(im, 2, 8, BLUE)
    draw_text(im, 'NORMAL', 34, 39, (120, 255, 120), SHADOW)
    draw_text(im, 'HARD', 88, 39, (255, 170, 80), SHADOW)
    draw_text(im, 'NIGHTMARE', 142, 39, (255, 90, 90), SHADOW)
    save(im, name)

# ---- loot chests: full 3x9 grid
for name, label, pal, ring in [('loot', 'DUNGEON LOOT', 'gold', None), ('secret', 'SECRET LOOT', 'purple', (120, 60, 200))]:
    im = base(); tab(im, label, pal)
    draw_text(im, 'ONLY YOU CAN SEE THIS', im.width // 2, 22, (200, 200, 210), SHADOW)
    for r in range(3):
        for c in range(9): cell(im, r, c, ring)
    save(im, name)

CHARS = {'main': '\ueb80', 'diff_hollow': '\ueb81', 'diff_frost': '\ueb82', 'loot': '\ueb83', 'secret': '\ueb84', 'diff_void': '\ueb85'}
prov = [{"type": "bitmap", "file": f"minecraft:font/chickensmp_dungeons/{n}.png", "height": 184, "ascent": 29, "chars": [c]} for n, c in CHARS.items()]
json.dump(prov, open(os.path.join(OUT, 'providers.json'), 'w'), indent=1)
print('ok', list(CHARS))
