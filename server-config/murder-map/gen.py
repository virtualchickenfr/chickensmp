"""Murder Mystery map "Blackwood Manor": a tudor manor in the snow (2 floors, attic, cellar, secret ladder, tunnel to the crypt),
greenhouse, carriage house, graveyard, frozen pond, hedge garden.
python3 gen.py <out.gz>  -> palette, blocks, Christmas extras (tree, wreaths), walkable spots (spawns + gold).
Coordinates = world coordinates of the event world. South (+z) is the front."""
import sys, os, math, json, gzip, struct
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, '../../dungeon-plugin/tools'))
from kit import fbm
N = {}; X = {}; R = np.random.default_rng(1887)
G, F1, F2, F3, FC = 64, 65, 71, 77, 58            # ground, floors of: ground floor, first floor, attic, cellar
BX, BZ = 31, 28                                    # boundary wall
def P(x, y, z, s): N[(int(x), int(y), int(z))] = s
def A(x, y, z): N.pop((int(x), int(y), int(z)), None)
def at(x, y, z): return N.get((int(x), int(y), int(z)))
def base(s): return s.split('[')[0] if s else None
def pick(*o): return o[int(R.integers(len(o)))]
def rng(a, b): return range(min(a, b), max(a, b) + 1)
def box(x0, x1, y0, y1, z0, z1, s):
    for x in rng(x0, x1):
        for y in rng(y0, y1):
            for z in rng(z0, z1): P(x, y, z, s(x, y, z) if callable(s) else s)
def cut(x0, x1, y0, y1, z0, z1):
    for x in rng(x0, x1):
        for y in rng(y0, y1):
            for z in rng(z0, z1): A(x, y, z)
def stair(m, f, half='bottom'): return f'{m}_stairs[facing={f},half={half}]'
def slab(m, t='bottom'): return f'{m}_slab[type={t}]'
def log(m, a='y'): return f'{m}[axis={a}]'
def trap(m, f, open_=True, half='bottom'): return f'{m}_trapdoor[facing={f},half={half},open={str(open_).lower()}]'
LAN, HLAN = 'lantern[hanging=false]', 'lantern[hanging=true]'
CH = 'iron_chain[axis=y]'
def L(x, y, z, lv=9):
    if at(x, y, z) is None: P(x, y, z, f'light[level={lv}]')
STONE = lambda *a: pick('stone_bricks', 'stone_bricks', 'stone_bricks', 'stone_bricks', 'cracked_stone_bricks', 'andesite', 'tuff_bricks')
PLASTER = lambda *a: 'white_terracotta'

# ================================================================== ground
S = 90; n1 = fbm((S, S), 14, 3, seed=4); n2 = fbm((S, S), 5, 2, seed=8)
def nz(x, z): return n1[x + 45, z + 45], n2[x + 45, z + 45]
EDGE = 41
for x in range(-EDGE, EDGE + 1):
    for z in range(-EDGE, EDGE + 1):
        d = max(abs(x) / 41, abs(z) / 39); a, b = nz(x, z)
        if d + a * .05 > 1: continue
        out = abs(x) > BX or abs(z) > BZ
        h = G + (max(0, round((max(abs(x) - BX, abs(z) - BZ) / 4) * (.7 + a))) if out else 0)
        for y in range(h - 3 - int(3 * (1 - d) * (1 + b)), h): P(x, y, z, 'dirt' if y > h - 3 else pick('stone', 'andesite'))
        P(x, h, z, 'grass_block[snowy=true]')
        P(x, h + 1, z, f'snow[layers={1 + (1 if a > .25 else 0) + (1 if b > .5 else 0)}]')
def clear_snow(x, z):
    if base(at(x, G + 1, z)) == 'snow': A(x, G + 1, z)
def path(x, z, wide=False):
    clear_snow(x, z); b = nz(x, z)[1]
    P(x, G, z, 'cobblestone' if b > .55 else 'andesite' if b > .2 else 'gravel' if b < -.55 else 'stone_bricks' if R.random() < .6 else 'polished_andesite')

# ================================================================== boundary wall
for i in list(range(-BX, BX + 1)):
    for z in (-BZ, BZ):
        p = i % 6 == 0
        for y in range(G - 1, G + (6 if p else 4)): P(i, y, z, STONE() if not p else 'polished_andesite' if y == G + 5 else STONE())
        P(i, G + (6 if p else 4), z, 'stone_brick_slab[type=bottom]' if not p else LAN if i % 12 == 0 else 'stone_brick_slab[type=bottom]')
        if not p: P(i, G + 4, z, 'iron_bars'); P(i, G + 5, z, 'iron_bars')
for i in list(range(-BZ + 1, BZ)):
    for x in (-BX, BX):
        p = (i + 4) % 6 == 0
        for y in range(G - 1, G + (6 if p else 4)): P(x, y, i, STONE() if not (p and y == G + 5) else 'polished_andesite')
        P(x, G + (6 if p else 4), i, 'stone_brick_slab[type=bottom]')
        if not p: P(x, G + 4, i, 'iron_bars'); P(x, G + 5, i, 'iron_bars')
        elif (i + 4) % 12 == 0: P(x, G + 6, i, LAN)
# main gate (closed)
for x in range(-5, 6):
    for y in range(G + 1, G + 7): A(x, y, BZ)
for s in (-1, 1):
    for x in (s * 4, s * 5):
        for y in range(G + 1, G + 8): P(x, y, BZ, STONE()); P(x, y, BZ - 1, STONE())
    for z in (BZ, BZ - 1):
        for x in (s * 4, s * 5): P(x, G + 8, z, 'polished_andesite')
    P(s * 4, G + 9, BZ, LAN); P(s * 5, G + 9, BZ, 'stone_brick_wall'); P(s * 4, G + 9, BZ - 1, 'stone_brick_wall'); P(s * 5, G + 9, BZ - 1, LAN)
for x in range(-3, 4):
    for y in range(G + 1, G + 6 + (2 - abs(x) // 2)): P(x, y, BZ, 'iron_bars')
    P(x, G + 6 + (2 - abs(x) // 2), BZ, 'iron_bars' if x % 2 else 'polished_blackstone_button[face=floor,facing=north]')
P(0, G + 3, BZ, 'gold_block')

# ================================================================== manor: shell
WX, Z0, Z1 = 19, -12, 10
def beam_x(x): return x in (-19, -13, -7, 7, 13, 19) or abs(x) == 2
def beam_z(z): return z in (Z0, -7, -1, 5, Z1)
FL = {}
for x in rng(-WX, WX):
    for z in rng(Z0, Z1):
        for y in range(G - 1, F3 + 1): A(x, y, z)
        P(x, G - 1, z, 'stone_bricks'); P(x, G, z, 'stone_bricks')
        edge = abs(x) == WX or z in (Z0, Z1); lin = not edge and (abs(x) == WX - 1 or z in (Z0 + 1, Z1 - 1))
        if edge:
            cor = abs(x) == WX and z in (Z0, Z1); bm = (abs(x) == WX and beam_z(z)) or (z in (Z0, Z1) and beam_x(x))
            P(x, F1, z, 'polished_andesite')
            for y in range(F1 + 1, F2): P(x, y, z, 'polished_andesite' if cor or (bm and y % 2) else STONE())
            P(x, F2, z, log('stripped_dark_oak_log', 'z' if abs(x) == WX else 'x'))
            for y in range(F2 + 1, F3): P(x, y, z, log('dark_oak_log') if bm or cor else PLASTER())
            P(x, F3, z, log('stripped_dark_oak_log', 'z' if abs(x) == WX else 'x'))
        elif lin:
            for y in range(F1, F3 + 1): P(x, y, z, 'dark_oak_planks')
# floors, ceilings
def floor(x0, x1, z0, z1, y, f):
    for x in rng(x0, x1):
        for z in rng(z0, z1): P(x, y, z, f(x, z))
def herring(a, b): return lambda x, z: log(a, 'x') if ((x + z) // 2) % 2 else log(b, 'z')
def check(a, b): return lambda x, z: a if (x + z) % 2 else b
floor(-17, 17, -10, 8, F1, lambda x, z: 'dark_oak_planks')
floor(-17, 17, -10, 8, F2, lambda x, z: 'spruce_planks')
floor(-17, 17, -10, 8, F3, lambda x, z: 'spruce_planks')
floor(-6, 6, -10, 8, F1, lambda x, z: 'polished_deepslate' if abs(x) == 6 or z in (-10, 8) else ('polished_diorite' if (x + z) % 2 else 'polished_blackstone'))
floor(-17, -9, 0, 8, F1, herring('stripped_dark_oak_log', 'stripped_spruce_log'))
floor(-17, -9, -10, -3, F1, herring('stripped_spruce_log', 'stripped_spruce_log'))
floor(9, 17, 0, 8, F1, herring('stripped_oak_log', 'stripped_spruce_log'))
floor(9, 17, -10, -3, F1, check('deepslate_tiles', 'polished_andesite'))
floor(-17, -9, -10, -3, F2, check('polished_diorite', 'white_terracotta'))
# interior walls: (hall side, room side) for each floor
WALLP = {('w', 1, 'f'): 'dark_oak_planks', ('w', 1, 'r'): 'spruce_planks', ('e', 1, 'f'): 'red_terracotta', ('e', 1, 'r'): 'bricks',
         ('w', 2, 'f'): 'blue_terracotta', ('w', 2, 'r'): 'calcite', ('e', 2, 'f'): 'green_terracotta', ('e', 2, 'r'): 'purple_terracotta'}
for fl, y0 in ((1, F1), (2, F2)):
    for s, w in ((-1, 'w'), (1, 'e')):
        for z in rng(-10, 8):
            for y in range(y0 + 1, y0 + 6):
                P(s * 7, y, z, 'stripped_dark_oak_log[axis=y]' if z in (-10, -6, -1, 2, 5, 8) else 'dark_oak_planks' if y < y0 + 3 else 'white_terracotta')
        for kind, zr in (('f', rng(-1, 9)), ('r', rng(-11, -2))):
            m = WALLP[(w, fl, kind)]
            def lining(x, y, z):
                P(x, y, z, 'dark_oak_planks' if y == y0 + 1 and m not in ('bricks', 'calcite', 'dark_oak_planks') else 'stripped_dark_oak_log[axis=%s]' % ('z' if abs(x) in (8, 18) else 'x') if y == y0 + 5 else m)
            for y in range(y0 + 1, y0 + 6):
                for z in zr:
                    lining(s * 8, y, z); lining(s * 18, y, z)
                for x in rng(s * 8, s * 18):
                    lining(x, y, -1 if kind == 'f' else -2); lining(x, y, 9 if kind == 'f' else -11)
        # hall lining front / back
    for x in rng(-6, 6):
        for y in range(y0 + 1, y0 + 6):
            for z in (9, -11): P(x, y, z, 'dark_oak_planks' if y < y0 + 3 else 'stripped_dark_oak_log[axis=y]' if x in (-6, -2, 2, 6) else 'white_terracotta')
def door(x0, x1, z0, z1, y0, h=3, frame='x'):
    cut(x0, x1, y0 + 1, y0 + h, z0, z1)
for y0 in (F1, F2):
    for s in (-1, 1):
        door(s * 7, s * 8, 3, 4, y0); door(s * 7, s * 8, -8, -7, y0); door(s * 14, s * 13, -2, -1, y0)
        for z0, z1 in ((3, 4), (-8, -7)):                                  # arch
            P(s * 7, y0 + 3, z0, stair('dark_oak', 'north', 'top')); P(s * 7, y0 + 3, z1, stair('dark_oak', 'south', 'top'))
            P(s * 8, y0 + 3, z0, stair('dark_oak', 'north', 'top')); P(s * 8, y0 + 3, z1, stair('dark_oak', 'south', 'top'))
        a, b = sorted((s * 14, s * 13))
        for z in (-1, -2): P(a, y0 + 3, z, stair('dark_oak', 'west', 'top')); P(b, y0 + 3, z, stair('dark_oak', 'east', 'top'))
# great hall is two floors high
cut(-3, 3, F2, F2, -5, 6)
for y in range(F2 + 1, F2 + 2):
    for z in rng(-5, 7): P(-4, y, z, 'dark_oak_fence'); P(4, y, z, 'dark_oak_fence')
    for x in rng(-4, 4): P(x, y, 7, 'dark_oak_fence')
    for x in (-4, -3, -2, 2, 3, 4): P(x, y, -6, 'dark_oak_fence')
for x, z in ((-4, 7), (4, 7), (-4, -6), (4, -6), (-4, 1), (4, 1), (-2, -6), (2, -6)):
    P(x, F2 + 1, z, log('dark_oak_log')); P(x, F2 + 2, z, LAN if (x, z) in ((-2, -6), (2, -6), (-4, 7), (4, 7)) else 'dark_oak_slab[type=bottom]')
for z in rng(-5, 6): P(-4, F2, z, log('stripped_dark_oak_log', 'z')); P(4, F2, z, log('stripped_dark_oak_log', 'z'))
for x in rng(-4, 4): P(x, F2, 7, log('stripped_dark_oak_log', 'x'))
for x in (-4, 4):                                                        # columns under the gallery
    for z in (7, 1, -5):
        for y in range(F1 + 1, F2): P(x, y, z, 'polished_deepslate' if y == F1 + 1 else log('stripped_dark_oak_log'))
# grand staircase
for i in range(6):
    z, y = 0 - i, F1 + 1 + i
    for x in rng(-1, 1): P(x, y, z, stair('polished_deepslate', 'north'))
    for x in (-2, 2):
        P(x, y, z, log('dark_oak_log') if i == 0 else 'dark_oak_planks')
        P(x, y + 1, z, 'dark_oak_fence' if i else LAN)
    for x in rng(-2, 2):
        for yy in range(F1 + 1, y): P(x, yy, z, 'dark_oak_planks')
    P(0, y + 0, z, stair('polished_deepslate', 'north'))
for z in rng(1, 8): P(0, F1, z, 'red_concrete'); [P(x, F1, z, 'gray_concrete') for x in (-1, 1)]
# chandelier
for y in range(F2 + 2, F3): P(0, y, 2, CH)
P(0, F2 + 1, 2, 'dark_oak_fence'); P(0, F2, 2, HLAN)
for dx, dz in ((1, 0), (2, 0), (-1, 0), (-2, 0), (0, 1), (0, 2), (0, -1), (0, -2)):
    P(dx, F2 + 1, 2 + dz, 'dark_oak_fence')
    if abs(dx) + abs(dz) == 2: P(dx, F2, 2 + dz, HLAN); P(dx, F2 + 2, 2 + dz, 'white_candle[candles=3,lit=true]')

# ================================================================== windows
def window(x0, x1, y0, y1, z, side):       # side: +1 south wall, -1 north wall
    inner = z - side
    for x in rng(x0, x1):
        for y in rng(y0, y1): P(x, y, z, 'glass_pane'); A(x, y, inner)
        P(x, y0 - 1, z + side, stair('dark_oak', 'north' if side > 0 else 'south', 'top')); P(x, y0 - 1, inner, 'dark_oak_planks')
    f = 'south' if side > 0 else 'north'
    for x in (min(x0, x1) - 1, max(x0, x1) + 1):
        for y in rng(y0, y1):
            if at(x, y, z + side) is None: P(x, y, z + side, trap('spruce', f))
def windowx(x, z0, z1, y0, y1, side):
    inner = x - side
    for z in rng(z0, z1):
        for y in rng(y0, y1): P(x, y, z, 'glass_pane'); A(inner, y, z)
        P(x + side, y0 - 1, z, stair('dark_oak', 'west' if side > 0 else 'east', 'top')); P(inner, y0 - 1, z, 'dark_oak_planks')
    f = 'east' if side > 0 else 'west'
    for z in (min(z0, z1) - 1, max(z0, z1) + 1):
        for y in rng(y0, y1):
            if at(x + side, y, z) is None: P(x + side, y, z, trap('spruce', f))
for y0 in (F1 + 2, F2 + 2):
    for s in (-1, 1):
        for a, b in ((16, 15), (11, 10)): window(s * a, s * b, y0, y0 + 2, Z1, 1); window(s * a, s * b, y0, y0 + 2, Z0, -1)
        windowx(s * WX, -6, -5, y0, y0 + 2, s)
        if not (s < 0 and y0 == F1 + 2): windowx(s * WX, 2, 3, y0, y0 + 2, s)
for s in (-1, 1):
    window(s * 5, s * 4, F1 + 2, F1 + 4, Z1, 1); window(s * 5, s * 4, F2 + 2, F2 + 4, Z1, 1)
    window(s * 5, s * 4, F2 + 2, F2 + 4, Z0, -1); window(s * 5, s * 4, F1 + 2, F1 + 4, Z0, -1)
window(-1, 1, F2 + 2, F2 + 4, Z0, -1)
# doors to the outside: front, back, greenhouse, kitchen, balcony
def gate(x0, x1, y0, z, side):
    for zz in (z, z - side):
        cut(x0, x1, y0 + 1, y0 + 3, zz, zz)
        for x in rng(x0 - 1, x1 + 1): P(x, y0 + 4, zz, log('dark_oak_log', 'x'))
        for y in range(y0 + 1, y0 + 4): P(x0 - 1, y, zz, log('dark_oak_log')); P(x1 + 1, y, zz, log('dark_oak_log'))
        P(x0, y0 + 3, zz, stair('dark_oak', 'west', 'top')); P(x1, y0 + 3, zz, stair('dark_oak', 'east', 'top'))
gate(-1, 1, F1, Z1, 1); gate(-1, 1, F1, Z0, -1); gate(-1, 1, F2, Z1, 1)
for s, z0, z1 in ((-1, 3, 4), (1, -8, -7)):
    for x in (s * 19, s * 18):
        cut(x, x, F1 + 1, F1 + 3, z0, z1)
        for z in rng(z0 - 1, z1 + 1): P(x, F1 + 4, z, log('dark_oak_log', 'z'))
        for y in range(F1 + 1, F1 + 4): P(x, y, z0 - 1, log('dark_oak_log')); P(x, y, z1 + 1, log('dark_oak_log'))
        P(x, F1 + 3, z0, stair('dark_oak', 'north', 'top')); P(x, F1 + 3, z1, stair('dark_oak', 'south', 'top'))

# ================================================================== porch + balcony + steps
for x in rng(-5, 5):
    for z in rng(11, 14):
        clear_snow(x, z); P(x, G, z, 'stone_bricks'); P(x, F1, z, 'polished_andesite' if (x + z) % 2 else 'polished_deepslate')
        P(x, F2, z, 'dark_oak_planks')
for x in rng(-3, 3): P(x, F1, 15, stair('polished_andesite', 'north')); clear_snow(x, 15)
for x in (-5, -4, 4, 5): P(x, F1, 15, 'polished_andesite'); clear_snow(x, 15)
for x in (-5, 5):
    P(x, F1 + 1, 15, 'stone_brick_wall'); P(x, F1 + 2, 15, LAN)
for x in (-5, -2, 2, 5):
    for y in range(F1 + 1, F2): P(x, y, 14, 'polished_andesite' if y in (F1 + 1,) else 'stripped_dark_oak_log[axis=y]')
    if abs(x) == 5:
        P(x, F2 - 1, 13, stair('dark_oak', 'south', 'top')); P(x, F1 + 1, 12, 'dark_oak_fence'); P(x, F1 + 1, 13, 'dark_oak_fence'); P(x, F1 + 1, 11, 'dark_oak_fence')
for x in (-4, -3, 3, 4): P(x, F1 + 1, 14, 'dark_oak_fence')
for x in (-3, -4, 3, 4, -1, 0, 1): P(x, F2 - 1, 14, slab('dark_oak', 'top'))
P(0, F2 - 1, 12, HLAN); P(-4, F2 - 1, 12, HLAN); P(4, F2 - 1, 12, HLAN)
for x in rng(-5, 5):
    P(x, F2, 15, stair('dark_oak', 'north', 'top'))
    for z in rng(11, 14):
        if abs(x) == 5 or z == 14: P(x, F2 + 1, z, 'dark_oak_fence')
        elif R.random() < .55: P(x, F2 + 1, z, 'snow[layers=1]')
for x in (-5, 5): P(x, F2 + 1, 14, log('dark_oak_log')); P(x, F2 + 2, 14, LAN)
for x in rng(-2, 2):                                                      # back steps
    P(x, F1, -13, 'polished_andesite'); clear_snow(x, -13); P(x, F1, -14, stair('polished_andesite', 'south')); clear_snow(x, -14)
for x in (-3, 3): P(x, F1, -13, 'stone_bricks'); P(x, F1 + 1, -13, 'stone_brick_wall'); P(x, F1 + 2, -13, LAN); clear_snow(x, -13)
for z in rng(-9, -6): P(20, F1, z, stair('polished_andesite', 'west') if z in (-8, -7) else 'polished_andesite'); clear_snow(20, z)
P(20, F1 + 1, -9, LAN); P(20, F1 + 1, -6, 'barrel[facing=up]')

# ================================================================== roof
def rf(x, z, y):                                                          # snow patches on the tiles
    a, b = nz(x, z); return 'smooth_quartz' if a * .8 + b * .5 + abs(y - F3 - 6) * .03 > .1 else 'deepslate_tile'
CZ = -1
for x in rng(-WX - 1, WX + 1):
    for z in rng(Z0 - 1, Z1 + 1):
        k = 12 - abs(z - CZ); y = F3 + k
        end = abs(x) == WX + 1
        if z == CZ: P(x, y, z, 'dark_oak_planks' if end else 'deepslate_tiles'); P(x, y + 1, z, slab('smooth_quartz' if R.random() < .6 else 'deepslate_tile'))
        else:
            f = 'south' if z < CZ else 'north'
            P(x, y, z, stair('dark_oak' if end else rf(x, z, y), f))
            if not end and k > 0: P(x, y - 1, z, 'dark_oak_planks') if (x % 5 == 0) else None
            if end: P(x, y - 1, z, stair('dark_oak', 'north' if z < CZ else 'south', 'top')) if k > 0 else None
for s in (-1, 1):                                                         # gable ends
    for z in rng(Z0, Z1):
        for y in range(F3 + 1, F3 + 12 - abs(z - CZ)): P(s * WX, y, z, log('dark_oak_log') if z in (-7, -1, 5) else log('stripped_dark_oak_log', 'z') if y == F3 + 6 else PLASTER())
    for y in range(F3 + 2, F3 + 5): P(s * WX, y, -2, 'glass_pane'); P(s * WX, y, -1, 'glass_pane'); P(s * WX, y, 0, 'glass_pane')
# front cross gable
for z in rng(-1, Z1 + 1):
    for x in rng(-8, 8):
        k = 8 - abs(x); y = F3 + k; main = F3 + 12 - abs(z - CZ)
        if y <= main and not (y == main and z == Z1 + 1): continue
        for yy in range(main, y): A(x, yy, z) if z < Z1 and abs(x) < 7 and False else None
        if x == 0: P(x, y, z, 'dark_oak_planks' if z == Z1 + 1 else 'deepslate_tiles'); P(x, y + 1, z, slab('smooth_quartz' if R.random() < .6 else 'deepslate_tile'))
        else: P(x, y, z, stair('dark_oak' if z == Z1 + 1 else rf(x, z, y), 'east' if x < 0 else 'west'))
for x in rng(-7, 7):
    for y in range(F3, F3 + 8 - abs(x)):
        P(x, y, Z1, log('dark_oak_log') if abs(x) in (4, 0) else log('stripped_dark_oak_log', 'x') if y in (F3, F3 + 4) else PLASTER())
for x in (-1, 0, 1):
    for y in (F3 + 2, F3 + 3): P(x, y, Z1, 'glass_pane')
# open the attic into the cross gable: remove the main roof under it
for z in rng(0, Z1 - 1):
    for x in rng(-6, 6):
        main = F3 + 12 - abs(z - CZ)
        if F3 + 8 - abs(x) > main and main > F3:
            for y in (main, main - 1):
                if y > F3: A(x, y, z)
# dormers left and right
for s in (-1, 1):
    cx = s * 13
    for z in rng(4, 9):
        main = F3 + 12 - abs(z - CZ)
        for dx in rng(-3, 3):
            y = F3 + 9 - abs(dx)
            if y <= main: continue
            P(cx + dx, y, z, 'deepslate_tiles' if dx == 0 else stair('dark_oak' if z == 9 else rf(cx + dx, z, y), 'east' if dx < 0 else 'west'))
            if dx == 0: P(cx, y + 1, z, slab('smooth_quartz'))
        if z < 8:
            for dx in rng(-1, 1): [A(cx + dx, y, z) for y in range(main - 1, F3 + 8 - abs(dx)) if y > F3 + 3]
    for dx in rng(-2, 2):
        for y in range(F3 + 4, F3 + 9 - abs(dx)): P(cx + dx, y, 8, log('dark_oak_log') if abs(dx) == 2 else 'glass_pane' if abs(dx) < 2 and y in (F3 + 5, F3 + 6) and dx != 0 or (dx == 0 and y in (F3 + 5, F3 + 6)) else PLASTER())
# chimneys
for s in (-1, 1):
    for x in rng(s * 11, s * 10):
        for y in range(F3 + 1, F3 + 17):
            for z in (-2, -1): P(x, y, z, pick('bricks', 'bricks', 'bricks', 'granite') if y < F3 + 15 else 'polished_andesite')
        for z in (-2, -1): P(x, F3 + 17, z, 'campfire[lit=true,signal_fire=false,facing=north]' if z == -1 and x == s * 10 else 'stone_brick_slab[type=bottom]')

# ================================================================== rooms: ground floor
def fire(x0, x1, z, y0, front='south', m='bricks'):                       # fireplace in the wall z (opening towards south)
    a, b = sorted((x0, x1))
    for x in rng(a - 1, b + 1):
        for y in range(y0 + 1, y0 + 6): P(x, y, z, m); P(x, y, z - 1, m); P(x, y, z + 1, m) if y < y0 + 4 or a <= x <= b else None
    for x in rng(a, b):
        for y in (y0 + 1, y0 + 2): A(x, y, z + 1); A(x, y, z)
        P(x, y0 + 1, z, 'campfire[lit=true,signal_fire=false,facing=south]'); P(x, y0 + 1, z + 1, 'polished_deepslate_slab[type=bottom]')
    for x in rng(a - 1, b + 1): P(x, y0 + 3, z + 2, stair('dark_oak', 'north', 'top'))
    P(a - 1, y0 + 4, z + 1, 'red_candle[candles=2,lit=true]'); P(b + 1, y0 + 4, z + 1, 'red_candle[candles=3,lit=true]')
# --- great hall
for x, z in ((-6, 8), (6, 8), (-6, -2), (6, -2)): P(x, F1 + 1, z, 'potted_azalea_bush'), P(x, F1 + 1, z, 'decorated_pot[facing=south]')
for s in (-1, 1):
    P(s * 6, F1 + 1, 0, stair('dark_oak', 'east' if s > 0 else 'west')); P(s * 6, F1 + 1, 1, stair('dark_oak', 'east' if s > 0 else 'west'))
    P(s * 6, F1 + 3, 6, f'red_wall_banner[facing={"west" if s > 0 else "east"}]'); P(s * 6, F1 + 3, -4, f'red_wall_banner[facing={"west" if s > 0 else "east"}]')
P(-5, F1 + 1, -10, 'grandfather') if False else None
# back hall: coat rack, boxes, clock
for x, y in ((-5, 1), (-5, 2)): P(x, F1 + y, -10, log('dark_oak_log'))
P(-5, F1 + 3, -10, 'gold_block'); P(-5, F1 + 4, -10, 'dark_oak_slab[type=bottom]')
P(5, F1 + 1, -10, 'barrel[facing=up]'); P(5, F1 + 2, -10, LAN); P(4, F1 + 1, -10, 'chest[facing=south]')
P(0, F2 - 1, -8, HLAN); P(-4, F2 - 1, -7, HLAN); P(4, F2 - 1, -7, HLAN)
for x in (-5, 5): L(x, F1 + 3, 4, 8)
# --- library
def shelf(x0, x1, z0, z1, y0, h): box(x0, x1, y0 + 1, y0 + h, z0, z1, lambda x, y, z: 'bookshelf' if R.random() > .1 else 'chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=true,slot_3_occupied=true]')
fire(-11, -10, -1, F1)
shelf(-17, -17, 0, 0, F1, 4); shelf(-16, -15, 0, 0, F1, 4); P(-17, F1 + 5, 0, 'dark_oak_planks')
shelf(-9, -9, 6, 8, F1, 4)
for x in (-15, -12): shelf(x, x, 4, 6, F1, 3); P(x, F1 + 4, 5, LAN); P(x, F1 + 4, 4, slab('dark_oak')); P(x, F1 + 4, 6, slab('dark_oak'))
P(-17, F1 + 1, 8, 'lectern[facing=north]'); P(-17, F1 + 1, 6, 'decorated_pot'); P(-9, F1 + 1, 1, stair('dark_oak', 'east')); P(-10, F1 + 1, 2, 'spruce_fence') if False else None
for x in rng(-12, -9): P(x, F1 + 1, 2, 'red_carpet') if at(x, F1 + 1, 2) is None else None
P(-13, F1 + 5, 2, HLAN); P(-10, F1 + 5, 5, HLAN); P(-16, F1 + 5, 3, HLAN)
# --- study: desk, globe, secret ladder behind the bookcase
box(-17, -14, F1 + 1, F1 + 4, -10, -10, 'bookshelf'); box(-16, -16, F1 + 1, F1 + 4, -9, -8, 'bookshelf'); box(-17, -17, F1 + 1, F1 + 5, -9, -8, 'bookshelf')
for x in rng(-17, -14): P(x, F1 + 5, -10, 'dark_oak_planks')
P(-16, F1 + 5, -9, 'dark_oak_planks'); P(-16, F1 + 5, -8, 'dark_oak_planks')
P(-12, F1 + 1, -6, 'dark_oak_planks'); P(-11, F1 + 1, -6, slab('dark_oak', 'top')); P(-13, F1 + 1, -6, slab('dark_oak', 'top')); P(-13, F1 + 2, -6, 'white_candle[candles=1,lit=true]'); P(-11, F1 + 2, -6, 'player_head[rotation=0]') if False else None
P(-12, F1 + 1, -7, stair('dark_oak', 'north')); P(-12, F1 + 2, -6, 'green_carpet')
for x in rng(-14, -10):
    for z in rng(-8, -4):
        if at(x, F1 + 1, z) is None: P(x, F1 + 1, z, 'green_carpet' if x in (-14, -10) or z in (-8, -4) else 'lime_carpet' if False else 'gray_carpet')
P(-17, F1 + 1, -3, 'cartography_table'); P(-9, F1 + 1, -10, 'decorated_pot'); P(-9, F1 + 1, -4, 'chest[facing=west]'); P(-12, F1 + 5, -6, HLAN)
box(-9, -9, F1 + 1, F1 + 3, -3, -3, 'bookshelf')
# --- dining room
fire(10, 11, -1, F1)
for x in rng(11, 15):
    P(x, F1 + 1, 4, slab('dark_oak', 'top')); P(x, F1 + 1, 5, slab('dark_oak', 'top'))
    P(x, F1 + 1, 3, stair('spruce', 'south')) if x % 2 else None; P(x, F1 + 1, 6, stair('spruce', 'north')) if x % 2 else None
P(16, F1 + 1, 4, stair('spruce', 'west')) if False else None
for x, z, s in ((11, 4, 'white_candle[candles=3,lit=true]'), (13, 5, 'cake[bites=2]'), (15, 4, 'white_candle[candles=2,lit=true]'), (12, 5, 'flower_pot'), (14, 4, 'white_candle[candles=4,lit=true]')): P(x, F1 + 2, z, s)
P(13, F1 + 5, 4, CH); P(13, F1 + 4, 4, HLAN); P(16, F1 + 5, 7, HLAN); P(10, F1 + 5, 7, HLAN)
for z in (0, 1): P(17, F1 + 1, z, 'barrel[facing=west]'); P(17, F1 + 2, z, 'potted_red_tulip' if z else LAN)
P(9, F1 + 1, 8, 'decorated_pot'); P(17, F1 + 1, 8, 'decorated_pot'); P(9, F1 + 1, 6, 'smooth_quartz_slab[type=top]'); P(9, F1 + 1, 7, 'smooth_quartz_slab[type=top]'); P(9, F1 + 2, 7, 'yellow_candle[candles=2,lit=true]')
# --- kitchen: stairs down to the cellar along the north wall
for x in rng(9, 12): P(x, F1 + 1, -3, 'smooth_stone' if x != 10 else 'smoker[facing=north,lit=true]'); P(x, F1 + 3, -3, slab('spruce', 'top')) if x != 10 else None
P(11, F1 + 1, -3, 'water_cauldron[level=3]'); P(12, F1 + 2, -3, 'potted_dandelion'); P(9, F1 + 2, -3, 'lantern[hanging=false]')
P(16, F1 + 1, -3, 'furnace[facing=north,lit=true]'); P(17, F1 + 1, -3, 'crafting_table'); P(16, F1 + 2, -3, 'iron_trapdoor[facing=north,half=bottom,open=false]')
for x in (12, 13): P(x, F1 + 1, -6, 'smooth_quartz'); P(x, F1 + 1, -7, 'smooth_quartz') if False else None
P(14, F1 + 1, -6, 'smooth_quartz'); P(12, F1 + 2, -6, 'cake[bites=0]'); P(14, F1 + 2, -6, 'melon')
P(13, F1 + 5, -6, HLAN); P(16, F1 + 5, -5, HLAN); P(10, F1 + 5, -7, HLAN)
P(17, F1 + 1, -5, 'barrel[facing=up]'); P(17, F1 + 1, -4, 'composter[level=4]')

# ================================================================== rooms: first floor
Y = F2
# --- bedroom (west front)
fire(-11, -10, -1, Y)
box(-17, -16, Y + 1, Y + 1, 5, 8, 'dark_oak_planks')
for x, z, p in ((-15, 6, 'foot'), (-16, 6, 'head')):
    P(x, Y + 1, z, f'red_bed[facing=west,part={p}]'); P(x, Y + 1, z + 1, f'red_bed[facing=west,part={p}]')
box(-17, -17, Y + 1, Y + 2, 5, 8, 'dark_oak_planks'); P(-16, Y + 1, 5, 'barrel[facing=up]'); P(-16, Y + 1, 8, 'barrel[facing=up]'); P(-16, Y + 2, 5, LAN); P(-16, Y + 2, 8, 'white_candle[candles=2,lit=true]')
for x, z in ((-14, 5), (-14, 8)):
    for y in range(Y + 1, Y + 5): P(x, y, z, 'dark_oak_fence')
for x in rng(-17, -14):
    for z in rng(5, 8): P(x, Y + 5, z, 'red_wool')
P(-14, Y + 4, 6, 'red_wool') if False else None
box(-9, -9, Y + 1, Y + 3, 6, 8, 'spruce_planks'); P(-10, Y + 1, 7, trap('spruce', 'west')); P(-10, Y + 2, 7, trap('spruce', 'west')); P(-10, Y + 1, 8, trap('spruce', 'west')); P(-10, Y + 2, 8, trap('spruce', 'west'))
for x in rng(-13, -10):
    for z in rng(3, 6): P(x, Y + 1, z, 'red_carpet' if x in (-13, -10) or z in (3, 6) else 'white_carpet')
P(-17, Y + 1, 0, 'dark_oak_planks'); P(-17, Y + 2, 0, 'potted_lily_of_the_valley'); P(-16, Y + 1, 0, stair('dark_oak', 'west')); P(-12, Y + 5, 4, HLAN); P(-16, Y + 5, 2, HLAN)
# --- bathroom (west rear) + ladder to the attic
box(-17, -17, Y + 1, Y + 1, -10, -8, 'smooth_quartz'); box(-15, -15, Y + 1, Y + 1, -10, -8, 'quartz_stairs[facing=west,half=bottom]'); P(-16, Y + 1, -10, 'smooth_quartz'); P(-16, Y + 1, -7, 'quartz_stairs[facing=north,half=bottom]'); P(-17, Y + 1, -7, 'smooth_quartz'); P(-15, Y + 1, -7, 'quartz_stairs[facing=north,half=bottom]')
for z in (-9, -8): P(-16, Y + 1, z, 'water_cauldron[level=3]')
P(-17, Y + 2, -10, 'potted_fern'); P(-12, Y + 1, -10, 'water_cauldron[level=2]'); P(-11, Y + 1, -10, 'smooth_quartz'); P(-11, Y + 2, -10, 'white_candle[candles=3,lit=true]'); P(-13, Y + 1, -10, 'smooth_quartz'); P(-9, Y + 1, -10, 'white_wool'); P(-9, Y + 2, -10, 'light_blue_wool')
P(-13, Y + 5, -6, HLAN); P(-10, Y + 5, -8, HLAN)
# --- music room (east front)
fire(10, 11, -1, Y)
box(14, 16, Y + 1, Y + 1, 6, 7, 'dark_oak_planks'); P(14, Y + 1, 6, slab('dark_oak', 'top')); P(15, Y + 2, 7, trap('dark_oak', 'south')); P(16, Y + 2, 7, trap('dark_oak', 'south')); P(14, Y + 2, 7, trap('dark_oak', 'south'))
P(15, Y + 1, 5, 'black_carpet') if False else None
for x in (14, 15, 16): P(x, Y + 1, 5, 'smooth_quartz_slab[type=top]')
P(15, Y + 1, 4, stair('dark_oak', 'north')); P(17, Y + 1, 8, 'jukebox'); P(17, Y + 1, 0, 'note_block'); P(16, Y + 1, 0, 'jukebox'); P(17, Y + 2, 0, 'potted_blue_orchid')
P(9, Y + 1, 7, stair('green_nether_brick', 'east')) if False else P(9, Y + 1, 7, stair('dark_prismarine', 'east')); P(9, Y + 1, 6, stair('dark_prismarine', 'east')); P(9, Y + 1, 8, 'decorated_pot')
for x in rng(11, 14):
    for z in rng(2, 4):
        if at(x, Y + 1, z) is None: P(x, Y + 1, z, 'green_carpet')
P(13, Y + 5, 4, HLAN); P(16, Y + 5, 2, HLAN); P(10, Y + 5, 7, HLAN)
# --- nursery / guest room (east rear) + ladder to the attic
P(16, Y + 1, -10, 'purple_bed[facing=east,part=foot]'); P(17, Y + 1, -10, 'purple_bed[facing=east,part=head]'); P(17, Y + 1, -9, 'barrel[facing=up]'); P(17, Y + 2, -9, LAN)
P(16, Y + 1, -8, 'purple_bed[facing=east,part=foot]'); P(17, Y + 1, -8, 'purple_bed[facing=east,part=head]')
box(12, 13, Y + 1, Y + 1, -10, -10, 'spruce_planks'); P(12, Y + 2, -10, 'potted_oxeye_daisy'); P(13, Y + 2, -10, 'white_candle[candles=1,lit=true]'); box(9, 9, Y + 1, Y + 3, -10, -10, 'bookshelf'); P(17, Y + 1, -3, 'chest[facing=west]'); P(17, Y + 1, -4, 'chest[facing=west]')
for x in rng(11, 14):
    for z in rng(-7, -5): P(x, Y + 1, z, 'magenta_carpet' if (x + z) % 2 else 'purple_carpet')
P(13, Y + 5, -6, HLAN); P(10, Y + 5, -8, HLAN)
# --- trophy gallery (landing)
for x in (-6, 6):
    P(x, Y + 1, -10, 'polished_deepslate'); P(x, Y + 2, -10, 'skeleton_skull[rotation=0]')
P(-3, Y + 1, -10, 'chiseled_deepslate'); P(-3, Y + 2, -10, 'decorated_pot'); P(3, Y + 1, -10, 'chiseled_deepslate'); P(3, Y + 2, -10, 'gold_block')
P(0, Y + 5, -8, HLAN); P(-5, Y + 5, 4, HLAN); P(5, Y + 5, 4, HLAN); P(-5, Y + 5, -3, HLAN); P(5, Y + 5, -3, HLAN)
for x in rng(-5, 5):
    if at(x, Y + 1, -8) is None: P(x, Y + 1, -8, 'red_carpet')

# ================================================================== attic
Y = F3
for s in (-1, 1):                                                         # ladders (wall side x = +-8)
    x = s * 9
    for y in range(F2 + 1, F3 + 1): P(x, y, -4, f'ladder[facing={"east" if s > 0 else "west"}]')
    P(x, F3 + 1, -5, 'dark_oak_fence'); P(x + s, F3 + 1, -5, 'dark_oak_fence'); P(x + s, F3 + 1, -4, 'dark_oak_fence')
def pile(x, z, *st):
    for i, q in enumerate(st): P(x, Y + 1 + i, z, q)
for x, z, st in ((-16, -5, ('barrel[facing=up]', 'barrel[facing=up]')), (-15, -5, ('barrel[facing=up]',)), (-16, 3, ('hay_block[axis=y]',)), (-13, -6, ('spruce_planks', 'cobweb')), (-12, 2, ('bookshelf', 'bookshelf')), (-11, 2, ('bookshelf',)),
                 (12, 2, ('chest[facing=north]',)), (13, 2, ('barrel[facing=up]', LAN)), (16, -5, ('spruce_planks', 'spruce_planks')), (15, -6, ('spruce_planks',)), (16, 2, ('white_wool', 'white_wool')), (14, -6, ('cobweb',)),
                 (-5, -7, ('dark_oak_planks', LAN)), (5, -7, ('barrel[facing=north]',)), (-3, 5, ('chest[facing=south]',)), (4, 4, ('hay_block[axis=x]',)), (6, -6, ('decorated_pot',)), (0, 6, ('dark_oak_planks', 'white_candle[candles=2,lit=true]')), (-6, 3, ('spruce_planks', LAN))): pile(x, z, *st)
for x in (-14, -7, 0, 7, 14):
    P(x, Y + 11, -1, 'dark_oak_planks') if False else None
    for y in (Y + 10, Y + 9, Y + 8): P(x, y, -1, CH)
    P(x, Y + 7, -1, HLAN)
for x in (-16, -6, 6, 16):
    for y in range(Y + 1, Y + 11):
        if at(x, y, -1) is None: P(x, y, -1, log('dark_oak_log'))

# ================================================================== cellar, tunnel, crypt
def cave_wall(*a): return pick('stone_bricks', 'cobblestone', 'mossy_stone_bricks', 'cracked_stone_bricks', 'mossy_cobblestone', 'stone_bricks')
def room(x0, x1, z0, z1, h=5, fl=None, wall=cave_wall):
    for x in rng(x0 - 1, x1 + 1):
        for z in rng(z0 - 1, z1 + 1):
            for y in range(FC, FC + h + 2):
                ins = x0 <= x <= x1 and z0 <= z <= z1 and FC < y <= FC + h
                key = (x, y, z)
                if ins: AIR.add(key)
                elif key not in AIR: WALL.setdefault(key, (fl(x, z) if fl and y == FC else wall()))
AIR, WALL = set(), {}
room(9, 17, -10, -1, fl=lambda x, z: 'packed_mud' if R.random() < .5 else 'mud_bricks')       # wine cellar
room(-5, 6, -8, 2, fl=lambda x, z: pick('deepslate_tiles', 'cobbled_deepslate', 'deepslate_tiles'))   # boiler room
room(7, 8, -5, -4, 3); room(-14, -6, -6, -5, 3); room(-17, -15, -10, -4, 4)                        # passages, secret room
room(0, 1, -20, -9, 3, fl=lambda x, z: pick('gravel', 'cobblestone', 'dirt'))                         # tunnel
room(-4, 5, -26, -21, 4, fl=lambda x, z: pick('polished_blackstone_bricks', 'cracked_polished_blackstone_bricks'))  # crypt
for k, s in WALL.items():
    if k not in AIR and (k[1] < G - 1 or at(*k) is None or base(at(*k)) in ('dirt', 'stone', 'andesite')): N[k] = s
for k in AIR: N.pop(k, None)
# stairs kitchen -> cellar (x 15 -> 9 going down, z -10..-9)
for i in range(7):
    x, y = 16 - i, F1 - i
    for z in (-10, -9):
        for yy in range(y + 1, y + 5): A(x, yy, z) if yy <= F1 + 3 else None
        P(x, y, z, stair('stone_brick', 'east'))
        for yy in range(FC + 1, y): P(x, yy, z, cave_wall())
for x in rng(9, 16):
    for z in (-10, -9):
        if F1 - (16 - x) + 1 <= F1: A(x, F1, z) if x < 16 else None
        for yy in range(max(FC + 1, F1 - (16 - x) + 1), F1 + 1): A(x, yy, z)
for x in rng(9, 15): P(x, F1 + 1, -8, 'dark_oak_fence')
for z in (-10, -9): P(9, F1 + 1, z, 'dark_oak_fence') if False else None
box(9, 10, F1, F1, -10, -9, 'polished_andesite'); box(9, 9, F1 + 1, F1 + 2, -10, -9, 'barrel[facing=east]'); P(10, F1 + 1, -10, 'dark_oak_fence'); P(10, F1 + 1, -9, 'dark_oak_fence')
# wine cellar
for z in (-7, -5, -2):
    for x in rng(11, 16):
        if x == 13: continue
        for y in (1, 2, 3): P(x, FC + y, z, 'barrel[facing=south]' if (x + y) % 3 else 'bookshelf' if False else 'barrel[facing=north]')
P(9, FC + 1, -1, 'cauldron'); P(17, FC + 1, -4, 'hay_block[axis=y]'); P(12, FC + 5, -4, HLAN); P(15, FC + 5, -8, HLAN) if at(15, FC + 5, -8) is None else None; P(10, FC + 5, -8, HLAN); P(10, FC + 5, -2, HLAN); P(16, FC + 5, -3, HLAN)
# boiler room
box(-5, -4, FC + 1, FC + 3, -1, 1, 'bricks'); P(-3, FC + 1, 0, 'blast_furnace[facing=east,lit=true]'); P(-4, FC + 1, 0, 'bricks'); P(-4, FC + 4, 0, 'iron_chain[axis=y]'); P(-4, FC + 5, 0, 'iron_chain[axis=y]')
box(3, 5, FC + 1, FC + 1, 2, 2, 'coal_block'); P(4, FC + 2, 2, 'coal_block'); P(6, FC + 1, 1, 'barrel[facing=up]'); P(6, FC + 1, 2, 'coal_block'); P(-5, FC + 1, -8, 'spruce_planks'); P(-5, FC + 2, -8, LAN); P(-2, FC + 5, -5, HLAN); P(3, FC + 5, -1, HLAN); P(5, FC + 1, -8, 'cobweb'); P(4, FC + 5, -7, HLAN)
for x, z in ((0, -2), (3, -5)):
    for y in range(1, 6): P(x, FC + y, z, log('dark_oak_log'))
P(-10, FC + 3, -5, HLAN); P(8, FC + 3, -5, 'lantern[hanging=true]')
# secret room under the study: ladder up behind the bookcase
for y in range(FC + 1, F1 + 1): P(-17, y, -10, 'ladder[facing=south]') if False else None
for y in range(FC + 1, F1 + 4): A(-15, y, -8)
box(-17, -17, FC + 1, FC + 1, -6, -5, 'gold_block') if False else None
P(-17, FC + 1, -10, 'chest[facing=south]'); P(-16, FC + 1, -10, 'gold_block'); P(-15, FC + 1, -10, 'red_candle[candles=4,lit=true]'); P(-17, FC + 1, -4, 'skeleton_skull[rotation=4]'); P(-17, FC + 4, -7, HLAN)
# ladder column at x=-17, z=-7 (study west wall): door in the bookcase hides it
box(-17, -17, F1 + 1, F1 + 4, -7, -7, 'bookshelf')
for y in range(FC + 1, F1 + 1): P(-17, y, -8, 'ladder[facing=east]')
for y in range(F1 + 1, F1 + 4): A(-17, y, -8)
P(-17, F1 + 4, -8, 'dark_oak_planks'); P(-17, F1 + 5, -8, 'dark_oak_planks'); P(-17, F1 + 1, -9, 'bookshelf')
P(-16, F1 + 1, -8, 'dark_oak_door[facing=east,half=lower,hinge=left,open=false]'); P(-16, F1 + 2, -8, 'dark_oak_door[facing=east,half=upper,hinge=left,open=false]'); P(-16, F1 + 3, -8, 'bookshelf')
P(-16, F1 + 1, -7, 'bookshelf'); P(-16, F1 + 2, -7, 'bookshelf'); P(-16, F1 + 3, -7, 'bookshelf'); P(-16, F1 + 4, -7, 'bookshelf')
P(-18, FC + 1, -8, 'stone_bricks'); [P(-18, y, -8, 'stone_bricks') for y in range(FC + 1, F1 + 1)]
# tunnel
for z in (-11, -15, -19):
    for x in (-1, 2):
        pass
    P(0, FC + 3, z, 'spruce_slab[type=top]'); P(1, FC + 3, z, 'spruce_slab[type=top]')
P(0, FC + 3, -13, HLAN); P(1, FC + 3, -17, HLAN); P(1, FC + 1, -12, 'cobweb')
# crypt: coffins, candles, stairs up to the mausoleum
for x in (-4, -2):
    P(x, FC + 1, -26, 'polished_blackstone_brick_slab[type=top]'); P(x, FC + 1, -25, 'polished_blackstone_brick_slab[type=top]'); P(x, FC + 2, -26, 'skeleton_skull[rotation=0]')
P(-4, FC + 1, -21, 'soul_lantern[hanging=false]'); P(-4, FC + 1, -23, 'black_candle[candles=3,lit=true]'); P(1, FC + 4, -24, 'soul_lantern[hanging=true]'); P(-1, FC + 4, -22, 'soul_lantern[hanging=true]'); P(4, FC + 4, -22, 'soul_lantern[hanging=true]'); P(5, FC + 1, -21, 'bone_block[axis=y]'); P(5, FC + 2, -21, 'candle[candles=2,lit=true]')
# stairs: x 5 -> -1 along z -26..-25? going up west->east at z -24..-23
for i in range(6):
    x, y = 0 + i, FC + 1 + i
    for z in (-26, -25):
        P(x, y, z, stair('polished_blackstone_brick', 'east'))
        for yy in range(FC + 1, y): P(x, yy, z, 'polished_blackstone_bricks')
        for yy in range(y + 1, y + 4): A(x, yy, z)

# ================================================================== greenhouse (west)
GX0, GX1, GZ0, GZ1 = -29, -20, -1, 9
COP = 'waxed_oxidized_cut_copper'
for x in rng(GX0, GX1):
    for z in rng(GZ0, GZ1):
        clear_snow(x, z); e = x in (GX0,) or z in (GZ0, GZ1)
        P(x, G, z, 'mossy_stone_bricks' if e else pick('moss_block', 'mossy_cobblestone', 'cobblestone') if x not in (-25, -24) and z not in (3, 4) else 'bricks')
        top = G + 4 + min(x - GX0, 9 - (x - GX0) + 1 if False else GX1 - x) if True else 0
        fr = (z - GZ0) % 5 == 0
        if e:
            P(x, G + 1, z, 'mossy_stone_bricks')
            for y in range(G + 2, top + 1): P(x, y, z, COP if (x == GX0 and fr) or (z in (GZ0, GZ1) and (x - GX0) % 3 == 0) or y == G + 4 else 'glass')
        P(x, top + 1, z, COP if fr or x == GX0 else 'glass')
for z in rng(GZ0, GZ1):
    for x in (-25, -24): P(x, G + 9, z, 'waxed_oxidized_cut_copper_slab[type=bottom]')
for z in (GZ0, GZ1):
    cut(-25, -24, G + 1, G + 3, z, z); P(-26, G + 1, z, COP); P(-23, G + 1, z, COP)
    for y in (G + 2, G + 3): P(-26, y, z, COP); P(-23, y, z, COP)
for z in (3, 4): P(-20, F1, z, stair('stone_brick', 'east'))
for z in (2, 5): P(-20, F1, z, 'mossy_stone_bricks'); P(-20, F1 + 1, z, 'potted_fern')
for x, z, s in ((-28, 0, 'azalea'), (-28, 1, 'flowering_azalea'), (-28, 6, 'flowering_azalea'), (-28, 7, 'azalea'), (-27, 8, 'large'), (-27, 0, 'large'), (-22, 0, 'azalea'), (-21, 0, 'large'), (-21, 8, 'flowering_azalea'), (-22, 8, 'large'), (-28, 8, 'jungle'), (-21, 7, 'azalea')):
    P(x, G, z, 'rooted_dirt')
    if s == 'large': P(x, G + 1, z, 'large_fern[half=lower]'); P(x, G + 2, z, 'large_fern[half=upper]')
    elif s == 'jungle': [P(x, y, z, log('jungle_log')) for y in (G + 1, G + 2)]; P(x, G + 3, z, 'jungle_leaves[persistent=true]'); P(x + 1, G + 3, z, 'jungle_leaves[persistent=true]')
    else: P(x, G + 1, z, s)
for z in (1, 2, 5, 6):
    for x in (-27, -22): P(x, G + 1, z, 'mossy_stone_brick_slab[type=top]'); P(x, G + 2, z, pick('potted_blue_orchid', 'potted_allium', 'potted_cactus', 'potted_red_tulip', 'potted_azalea_bush', 'potted_bamboo'))
for x in (-28, -27):
    P(x, G, 3, 'water'); P(x, G, 4, 'water'); P(x, G - 1, 3, 'clay'); P(x, G - 1, 4, 'clay')
P(-28, G + 1, 3, 'lily_pad'); P(-27, G + 1, 4, 'lily_pad')
for z in (1, 6): P(-25, G + 8, z, HLAN); P(-24, G + 8, z, HLAN); P(-25, G + 9, z, 'waxed_oxidized_cut_copper_slab[type=top]'); P(-24, G + 9, z, 'waxed_oxidized_cut_copper_slab[type=top]')
for z in (0, 8): P(-23, G + 5, z, 'waxed_oxidized_copper_bulb[lit=true]') if False else None

# ================================================================== paths
def lamp(x, z):
    clear_snow(x, z); P(x, G + 1, z, 'polished_andesite'); P(x, G + 2, z, 'spruce_fence'); P(x, G + 3, z, 'spruce_fence'); P(x, G + 4, z, 'spruce_fence'); P(x, G + 5, z, 'spruce_planks')
    for dx, dz in ((1, 0), (-1, 0)): P(x + dx, G + 5, z + dz, 'spruce_slab[type=top]'); P(x + dx, G + 4, z + dz, HLAN)
    P(x, G + 6, z, 'snow[layers=2]')
def line(x0, z0, x1, z1, w=1):
    n = max(abs(x1 - x0), abs(z1 - z0), 1)
    for i in range(n + 1):
        cx, cz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
        for dx in range(-w, w + 1):
            for dz in range(-w, w + 1):
                x, z = round(cx + dx), round(cz + dz)
                if base(at(x, G, z)) in ('grass_block',) and (abs(dx) + abs(dz) < 2 * w or R.random() < .5): path(x, z)
line(0, 16, 0, 27, 2); line(0, 20, -24, 20, 1); line(0, 20, 24, 20, 1); line(-24, 10, -24, 20, 1); line(-24, -2, -24, -12, 1); line(-24, -12, 0, -16, 1); line(0, -15, 0, -20, 1); line(0, -16, 23, -16, 1)
line(23, -16, 23, -13, 1); line(21, -7, 22, -8, 1); line(24, 1, 24, 20, 1); line(0, -20, 7, -21, 1); line(7, -22, 7, -21, 1)
for x, z in ((-4, 17), (4, 17), (-4, 25), (4, 25), (-13, 18), (13, 18), (-22, 13), (26, 11), (-13, -16), (12, -18), (-26, -8)): lamp(x, z)

# ================================================================== frozen fountain
for x in rng(-5, 5):
    for z in rng(15, 26):
        d = math.hypot(x, z - 21)
        if d < 5.4: path(x, z) if d > 3.4 else clear_snow(x, z)
        if d < 3.4: P(x, G, z, 'packed_ice' if d < 2.5 else 'polished_andesite'); P(x, G + 1, z, 'polished_andesite_slab[type=bottom]' if False else 'stone_brick_slab[type=bottom]') if 2.5 <= d < 3.4 else None
P(0, G + 1, 21, 'polished_andesite'); P(0, G + 2, 21, 'stone_brick_wall'); P(0, G + 3, 21, 'polished_andesite'); P(0, G + 4, 21, 'blue_ice'); P(0, G + 5, 21, 'light_blue_stained_glass_pane')
for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)): P(dx, G + 3, 21 + dz, 'stone_brick_stairs[facing=%s,half=top]' % ({(1, 0): 'west', (-1, 0): 'east', (0, 1): 'north', (0, -1): 'south'}[(dx, dz)])); P(dx, G + 2, 21 + dz, 'light_blue_stained_glass_pane')

# ================================================================== hedge garden (south west), gazebo (south east)
HEDGE = """
#####.#######
#...#...#...#
#.#.###.#.#.#
#.#.....#.#.#
#.#######.#..
#.....#...#.#
###.#.#.###.#
#...#...#...#
#.#####.#.###
..#.....#....
#####.#######
"""
rows = HEDGE.strip().split('\n')
HX, HZ = -29, 11
rows = rows[:]                                                            # 13 x 11 -> placed south of the greenhouse, 1 block = 1 cell, corridors 1 wide are too tight -> scale by hand
cells = {(c, r) for r, row in enumerate(rows) for c, ch in enumerate(row) if ch == '#'}
for x in rng(-28, -7):
    for z in rng(22, 27):
        pass
def hedge(x, z, h=2):
    if base(at(x, G, z)) != 'grass_block': return
    clear_snow(x, z)
    for y in range(1, h + 1): P(x, G + y, z, 'spruce_leaves[persistent=true]')
    P(x, G + h + 1, z, f'snow[layers={int(R.integers(1, 3))}]')
for x in rng(-29, -6):                                                    # maze: rows z = 13, 16 and 23, 26 with gaps
    if x not in (-24, -23, -25, -16, -10) and x < -7: hedge(x, 13) if x > -22 else None
    if x not in (-18, -12) and -21 < x < -7: hedge(x, 16)
    if x not in (-24, -14, -8): hedge(x, 23)
    if x not in (-27, -19, -11) : hedge(x, 26)
for z in (14, 15): hedge(-21, z); hedge(-14, z) if z == 15 else None; hedge(-7, z)
for z in (24, 25): hedge(-22, z) if z == 24 else None; hedge(-16, z); hedge(-6, z)
for z in rng(12, 19): hedge(-29, z)
# gazebo
gx, gz = 17, 14
for x in rng(gx - 4, gx + 4):
    for z in rng(gz - 3, gz + 3):
        a = abs(x - gx) + abs(z - gz)
        if abs(x - gx) > 3 or a > 5: continue
        clear_snow(x, z); P(x, G, z, 'spruce_planks')
        P(x, G + 5, z, slab('dark_oak', 'top') if a > 3 else 'dark_oak_planks'); P(x, G + 6, z, 'dark_oak_slab[type=bottom]' if 1 < a <= 3 else 'dark_oak_planks' if a <= 1 else 'snow[layers=2]')
        if a <= 1: P(x, G + 7, z, 'smooth_quartz_slab[type=bottom]')
for x, z in ((gx - 3, gz - 2), (gx - 3, gz + 2), (gx + 3, gz - 2), (gx + 3, gz + 2), (gx - 2, gz - 3), (gx + 2, gz - 3), (gx - 2, gz + 3), (gx + 2, gz + 3)):
    for y in range(1, 5): P(x, G + y, z, 'dark_oak_fence')
P(gx, G + 4, gz, HLAN); P(gx, G + 1, gz, 'dark_oak_slab[type=top]'); P(gx, G + 2, gz, 'white_candle[candles=3,lit=true]'); P(gx + 2, G + 1, gz, stair('spruce', 'east')); P(gx - 2, G + 1, gz, stair('spruce', 'west'))
line(17, 18, 17, 19, 1)
for x, z in ((9, 23), (12, 25), (20, 24), (26, 25)):                       # benches, bushes, snowman
    clear_snow(x, z); P(x, G + 1, z, stair('spruce', 'south')); clear_snow(x + 1, z); P(x + 1, G + 1, z, stair('spruce', 'south'))
clear_snow(9, 17); P(9, G + 1, 17, 'snow_block'); P(9, G + 2, 17, 'snow_block'); P(9, G + 3, 17, 'carved_pumpkin[facing=south]')
def bush(x, z):
    if base(at(x, G, z)) != 'grass_block' or base(at(x, G + 1, z)) not in ('snow', None): return
    clear_snow(x, z); P(x, G + 1, z, 'spruce_leaves[persistent=true]'); P(x, G + 2, z, 'snow[layers=1]')
for x in (-17, -13, -12, -9, 9, 12, 13, 16, 18, -18): bush(x, 11)
for x in (-17, -13, -9, 9, 13, 17): bush(x, -13)
for x, z in ((22, 23), (28, 22), (15, 26), (8, 27), (28, 15), (29, 9), (21, 9), (27, 4), (21, 3)): bush(x, z); bush(x + 1, z)

# ================================================================== carriage house (east)
CX0, CX1, CZ0, CZ1 = 22, 29, -12, 0
for x in rng(CX0, CX1):
    for z in rng(CZ0, CZ1):
        clear_snow(x, z); P(x, G, z, pick('cobblestone', 'coarse_dirt', 'gravel', 'cobblestone'))
        e = x in (CX0, CX1) or z in (CZ0, CZ1); c = x in (CX0, CX1) and z in (CZ0, -8, -4, CZ1)
        if e:
            for y in range(G + 1, G + 6): P(x, y, z, log('spruce_log') if c else STONE() if y == G + 1 else log('spruce_log', 'z' if x in (CX0, CX1) else 'x') if y == G + 5 else 'white_terracotta' if y > G + 1 else 'spruce_planks')
        k = min(x - CX0, CX1 - x)
        for y in range(G + 6, G + 6 + k): P(x, y, z, log('spruce_log', 'x') if y == G + 6 else log('spruce_log') if x in (25, 26) else 'white_terracotta') if z in (CZ0, CZ1) else None
        P(x, G + 6 + k, z, stair('smooth_quartz' if nz(x, z)[0] > -.1 else 'deepslate_tile', 'east' if x - CX0 < 4 else 'west'))
for z in rng(CZ0 - 1, CZ1 + 1):
    for x, f in ((CX0 - 1, 'east'), (CX1 + 1, 'west')): P(x, G + 5, z, stair('spruce', f)) if abs(x) < BX else None
cut(24, 27, G + 1, G + 4, CZ0, CZ0); cut(24, 27, G + 1, G + 4, CZ1, CZ1); cut(CX0, CX0, G + 1, G + 3, -8 + 1, -6)
for z in (CZ0, CZ1): P(24, G + 4, z, stair('spruce', 'west', 'top')); P(27, G + 4, z, stair('spruce', 'east', 'top'))
for z in (-10, -2): P(CX0, G + 3, z, 'glass_pane'); P(CX1, G + 3, z, 'glass_pane'); P(CX0, G + 3, z - 1 if z < -5 else z + 1, 'spruce_planks')
for x, z, h in ((28, -11, 3), (28, -10, 2), (27, -11, 1), (28, -9, 1), (23, -1, 2), (23, -2, 1)):
    for y in range(h): P(x, G + 1 + y, z, 'hay_block[axis=%s]' % pick('x', 'y', 'z'))
for z in (-5, -4, -3):                                                    # carriage
    for x in (26, 27): P(x, G + 2, z, 'dark_oak_planks' if z != -4 else 'red_wool')
    for x in (25, 28): P(x, G + 1, z, 'dark_oak_trapdoor[facing=%s,half=bottom,open=true]' % ('east' if x == 25 else 'west')) if z != -4 else None
P(26, G + 1, -4, 'dark_oak_fence'); P(27, G + 1, -4, 'dark_oak_fence'); P(26, G + 3, -5, 'dark_oak_trapdoor[facing=south,half=bottom,open=true]'); P(27, G + 3, -5, 'dark_oak_trapdoor[facing=south,half=bottom,open=true]'); P(26, G + 3, -3, LAN)
P(26, G + 5, -8, HLAN); P(25, G + 5, -3, HLAN)
for x in rng(CX0 + 1, CX1 - 1): P(x, G + 6, -8, log('spruce_log', 'x')); P(x, G + 6, -3, log('spruce_log', 'x'))
# well
for dx in rng(-1, 1):
    for dz in rng(-1, 1): x, z = 24 + dx, 6 + dz; clear_snow(x, z); P(x, G, z, 'stone_bricks'); P(x, G + 1, z, 'stone_bricks' if (dx or dz) else 'water_cauldron[level=3]')
for dx in (-1, 1): P(24 + dx, G + 2, 6, 'spruce_fence'); P(24 + dx, G + 3, 6, 'spruce_fence')
for dx in rng(-1, 1): P(24 + dx, G + 4, 6, 'spruce_slab[type=bottom]')
P(24, G + 3, 6, 'iron_chain[axis=y]')

# ================================================================== graveyard + mausoleum (north)
def grave(x, z, k):
    if base(at(x, G, z)) != 'grass_block': return
    clear_snow(x, z)
    if k == 0: P(x, G + 1, z, 'stone_bricks'); P(x, G + 2, z, 'stone_brick_slab[type=bottom]')
    elif k == 1: P(x, G + 1, z, 'cobblestone_wall'); P(x, G + 2, z, 'cobblestone_wall')
    elif k == 2: P(x, G + 1, z, 'mossy_stone_brick_stairs[facing=north,half=bottom]')
    else: P(x, G + 1, z, 'polished_andesite'); P(x, G + 2, z, 'chiseled_stone_bricks')
    clear_snow(x, z + 1); P(x, G, z + 1, 'podzol[snowy=false]')
    if k == 3: P(x, G + 1, z + 1, 'white_candle[candles=2,lit=true]')
for i, x in enumerate((-17, -14, -11, -8, -5)):
    for j, z in enumerate((-26, -23, -20)): grave(x, z, (i * 2 + j) % 4)
for i, x in enumerate((13, 16, 19)):
    for j, z in enumerate((-26, -23, -20)): grave(x, z, (i + j * 3) % 4)
M0, M1, N0, N1 = -1, 10, -27, -22
for x in rng(M0, M1):
    for z in rng(N0, N1):
        clear_snow(x, z); e = x in (M0, M1) or z in (N0, N1); c = x in (M0, 3, 6, M1) and z in (N0, N1) or (x in (M0, M1) and z in (N0, N1))
        hole = 0 <= x <= 5 and z in (-26, -25)
        if not hole: P(x, G, z, 'polished_andesite' if (x + z) % 2 else 'polished_deepslate'); P(x, G - 1, z, 'stone_bricks')
        else: A(x, G, z) if x < 5 else None; A(x, G - 1, z) if x < 4 else None
        if e:
            for y in range(G + 1, G + 6): P(x, y, z, 'polished_andesite' if c else STONE() if y < G + 5 else 'chiseled_stone_bricks')
        k = min(z - N0, N1 - z)
        P(x, G + 6 + k, z, stair('stone_brick' if nz(x, z)[0] < .1 else 'smooth_quartz', 'south' if z - N0 < 3 else 'north'))
        if x in (M0, M1):
            for y in range(G + 6, G + 6 + k): P(x, y, z, STONE())
for i in range(6):
    x, y = i, FC + 1 + i
    for z in (-26, -25):
        P(x, y, z, stair('polished_blackstone_brick', 'east'))
        for yy in range(y + 1, y + 5): A(x, yy, z)
for x in rng(0, 4): P(x, G + 1, -24, 'iron_bars')
P(-0, G + 1, -24, 'iron_bars'); cut(7, 8, G + 1, G + 3, N1, N1); P(7, G + 4, N1, 'chiseled_stone_bricks'); P(8, G + 4, N1, 'chiseled_stone_bricks')
P(9, G + 1, -26, 'polished_blackstone_brick_slab[type=top]'); P(9, G + 1, -25, 'polished_blackstone_brick_slab[type=top]'); P(9, G + 2, -26, 'skeleton_skull[rotation=12]'); P(9, G + 1, -23, 'soul_lantern[hanging=false]'); P(7, G + 5, -25, 'soul_lantern[hanging=true]'); P(2, G + 5, -24, 'soul_lantern[hanging=true]')
for x in (6, 9): clear_snow(x, -21); P(x, G + 1, -21, 'stone_brick_wall'); P(x, G + 2, -21, 'soul_lantern[hanging=false]')
def dead(x, z, h):
    clear_snow(x, z)
    for y in range(1, h + 1): P(x, G + y, z, log('dark_oak_wood'))
    for dx, dz, y in ((1, 0, h - 1), (2, 0, h), (-1, 0, h - 2), (-2, 0, h - 1), (0, 1, h), (0, 2, h + 1), (0, -1, h - 1), (1, 1, h + 1)): P(x + dx, G + y, z + dz, 'dark_oak_fence')
dead(-20, -23, 6); dead(22, -23, 7); dead(-9, -17, 5)

# ================================================================== frozen pond (north west)
for x in rng(-30, -17):
    for z in rng(-26, -12):
        d = math.hypot((x + 24.5) / 5.2, (z + 20) / 4.4) + nz(x, z)[1] * .12
        if d < 1: clear_snow(x, z); P(x, G, z, 'packed_ice' if R.random() < .25 else 'ice'); P(x, G - 1, z, 'packed_ice')
        elif d < 1.25 and base(at(x, G, z)) == 'grass_block': P(x, G, z, pick('gravel', 'snow_block', 'stone')); clear_snow(x, z)
for z in rng(-17, -15):
    for x in (-25, -24): clear_snow(x, z); P(x, G + 1, z, 'spruce_slab[type=bottom]')
clear_snow(-29, -14); P(-29, G + 1, -14, 'spruce_log[axis=x]'); clear_snow(-28, -14); P(-28, G + 1, -14, 'campfire[lit=true,signal_fire=false,facing=north]')

# ================================================================== trees
def spruce(x, z, h, y0=None):
    y0 = G if y0 is None else y0
    if base(at(x, y0 + 1, z)) == 'snow': A(x, y0 + 1, z)
    for y in range(1, h): P(x, y0 + y, z, log('spruce_log'))
    r = 1.0; top = y0 + h
    P(x, top, z, 'spruce_leaves[persistent=true]'); P(x, top + 1, z, 'spruce_leaves[persistent=true]')
    rad = [1, 2, 1, 2, 3, 2, 3, 4, 3, 4]
    for i, rr in enumerate(rad):
        y = top - i
        if y < y0 + 2 + (h > 9): break
        for dx in range(-rr, rr + 1):
            for dz in range(-rr, rr + 1):
                d = math.hypot(dx, dz)
                if (dx or dz) and d <= rr + .15 and at(x + dx, y, z + dz) is None and not (d > rr - .5 and R.random() < .18):
                    P(x + dx, y, z + dz, 'spruce_leaves[persistent=true]')
def cover_leaves():
    for (x, y, z), s in list(N.items()):
        if base(s) == 'spruce_leaves' and (x, y + 1, z) not in N and R.random() < .8 and y > G + 2: P(x, y + 1, z, f'snow[layers={int(R.integers(1, 4))}]')
def ground(x, z):
    for y in range(G + 8, G - 1, -1):
        if base(at(x, y, z)) in ('grass_block', 'snow_block'): return y
    return None
for x, z, h in ((-27, 15, 11), (28, 26, 12), (-28, -26, 12), (28, -25, 13), (25, -20, 10), (10, 27, 9), (27, 18, 10), (-17, -25 + 9, 9), (-22, 25, 9)):
    if base(at(x, G, z)) in ('grass_block', 'gravel', 'snow_block', 'stone') and base(at(x, G + 1, z)) in ('snow', None, 'spruce_leaves'): spruce(x, z, h)
pts = []
for t in range(4000):
    x, z = int(R.integers(-39, 40)), int(R.integers(-37, 38))
    if abs(x) <= BX + 2 and abs(z) <= BZ + 2: continue
    if any(math.hypot(x - a, z - b) < 4.2 for a, b in pts): continue
    y = ground(x, z)
    if y is None: continue
    pts.append((x, z)); spruce(x, z, int(R.integers(9, 17)), y)
cover_leaves()

# ================================================================== hidden light so nobody runs around in black rooms
for y0 in (F1, F2):
    for x in (-15, -11, 11, 15):
        for z in (-8, -4, 2, 7): L(x, y0 + 4, z, 9)
    for x in (-5, 0, 5):
        for z in (-8, 0, 6): L(x, y0 + 4, z, 9)
for x in (-15, -9, -3, 3, 9, 15):
    for z in (-5, 3): L(x, F3 + 3, z, 7)
for x in (-16, -10, -4, 1, 5, 9, 16):
    for z in (-7, -5, 0): L(x, FC + 3, z, 6) if (x, FC + 3, z) in AIR else None
for z in (-11, -15, -18): L(1, FC + 2, z, 7)
for x, z in ((-3, -23), (0, -22), (4, -23), (-1, -24)): L(x, FC + 3, z, 9)
for x, z in ((7, -24), (3, -23), (8, -26)): L(x, G + 3, z, 8)
for x in rng(-28, 28):
    for z in rng(-26, 26):
        if x % 7 == 0 and z % 7 == 0 and base(at(x, G, z)) and not (-20 <= x <= 20 and -13 <= z <= 15): L(x, G + 4, z, 5)

# ================================================================== block states (fences, panes, walls)
NOTFULL = ('stairs', 'slab', 'fence', 'wall', 'pane', 'bars', 'lantern', 'carpet', 'snow', 'torch', 'potted', 'candle', 'door', 'leaves', 'button', 'chain', 'campfire', 'bed', 'banner', 'light', 'ladder', 'cobweb', 'pot', 'cake',
           'skull', 'cauldron', 'lectern', 'azalea', 'fern', 'lily', 'water', 'pumpkin', 'melon', 'chest', 'composter', 'ice')
def full(s): b = base(s); return b is not None and (b in ('snow_block', 'packed_ice', 'blue_ice', 'melon', 'glass') or not any(q in b for q in NOTFULL))
DIR = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
def fam(b): return 'fence' if b.endswith('_fence') else 'pane' if b.endswith('_pane') or b == 'iron_bars' else 'wall' if b.endswith('_wall') else None
def finish(D):
    for (x, y, z), s in list(D.items()):
        b = base(s); f = fam(b)
        if not f: continue
        c = {}
        for d, (dx, dz) in DIR.items():
            q = N.get((x + dx, y, z + dz)); qb = base(q)
            c[d] = q is not None and (full(q) or fam(qb) == f or (f in ('pane', 'wall') and fam(qb) in ('pane', 'wall')))
        if f == 'wall':
            up = N.get((x, y + 1, z)); line_ = (c['north'] and c['south'] and not c['east'] and not c['west']) or (c['east'] and c['west'] and not c['north'] and not c['south'])
            D[(x, y, z)] = b + '[' + ','.join(f'{d}={"low" if v else "none"}' for d, v in c.items()) + f',up={"false" if line_ and up is None else "true"}]'
        else: D[(x, y, z)] = b + '[' + ','.join(f'{d}={str(v).lower()}' for d, v in c.items()) + ']'
    for (x, y, z), s in list(D.items()):                                  # snowy grass only under snow
        if base(s) == 'grass_block': D[(x, y, z)] = 'grass_block[snowy=%s]' % ('true' if base(N.get((x, y + 1, z))) in ('snow', 'snow_block') else 'false')
        if base(s) == 'snow' and base(N.get((x, y - 1, z))) in (None, 'ice', 'light') or (base(s) == 'snow' and any(q in base(N[(x, y - 1, z)]) for q in ('stairs', 'slab', 'fence', 'carpet', 'lantern', 'path'))): D.pop((x, y, z))
finish(N)

# ================================================================== Christmas extras (only placed from 1 December to 6 January)
def T(x, y, z, s): X[(x, y, z)] = s
tx, tz, ty = -5, 5, F1
tx, tz = 0, 24
def xtree(cx, cz, y0, h, rad):
    T(cx, y0 + 1, cz, 'spruce_log[axis=y]')
    for i in range(h):
        r = rad * (1 - i / h) + .35
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                d = math.hypot(dx, dz)
                if d <= r and not (i % 2 and d > r - .6):
                    q = R.random(); e = d > r - 1.1
                    T(cx + dx, y0 + 2 + i, cz + dz, 'spruce_leaves[persistent=true]' if not e or q < .72 else 'red_concrete' if q < .82 else 'gold_block' if q < .87 else 'glowstone')
    T(cx, y0 + 2 + h, cz, 'ochre_froglight[axis=y]')
xtree(-5, 6, F1, 0, 0) if False else None
xtree(12, 22, G, 10, 3.6)
for x, z, s in ((9, 21, 'red_wool'), (15, 22, 'green_wool'), (11, 19, 'white_wool'), (14, 25, 'red_wool')): T(x, G + 1, z, s); T(x, G + 2, z, 'red_carpet' if s != 'red_wool' else 'white_carpet')
for x in (-2, 2): T(x, F1 + 3, 15 - 0, 'spruce_leaves[persistent=true]') if False else None
for x in (-6, -3, 3, 6): T(x, F2 - 1 if abs(x) < 6 else F2, 16 if False else 15, 'spruce_leaves[persistent=true]') if False else None
for x in rng(-4, 4): T(x, F2 + 1, 14, 'spruce_leaves[persistent=true]') if x % 2 == 0 else T(x, F2 + 1, 14, 'red_wool') if False else None
for s in (-1, 1): T(s * 6, F1 + 1, 7, 'spruce_leaves[persistent=true]'); T(s * 6, F1 + 2, 7, 'spruce_leaves[persistent=true]'); T(s * 6, F1 + 3, 7, 'ochre_froglight[axis=y]')

# ================================================================== where can you walk? (spawns + gold)
SOFT = ('light', 'snow', 'ladder', 'cobweb', 'door', 'carpet', 'button', 'lily', 'large_fern')
def passable(k):
    s = N.get(k); b = base(s)
    if k in X: return False
    if s is None: return True
    if b == 'snow': return int(s.split('layers=')[1][0]) <= 3
    return b in ('light', 'ladder', 'cobweb', 'large_fern', 'dark_oak_door', 'lily_pad') or b.endswith('_carpet') or (b.endswith('_trapdoor') and 'open=true' in s)
def stand(x, y, z):                                                       # y = block the feet are in
    q = (x, y, z); b = base(N.get(q)); half = b and ('slab' in b and 'bottom' in N[q] or 'stairs' in b and 'half=bottom' in N[q])
    if not passable(q) and not half: return False
    if not passable((x, y + 1, z)): return False
    if half: return passable((x, y + 2, z))
    u = N.get((x, y - 1, z)); ub = base(u)
    return u is not None and not passable((x, y - 1, z)) and not any(w in ub for w in ('fence', 'wall', 'pane', 'bars', 'campfire', 'lantern', 'chain', 'candle', 'potted'))
from collections import deque
start = (0, F1 + 1, 4); seen = {start}; Q = deque([start])
while Q:
    x, y, z = Q.popleft()
    for dx, dz in DIR.values():
        for dy in (1, 0, -1, -2, -3):
            k = (x + dx, y + dy, z + dz)
            if k in seen or abs(k[0]) >= BX or abs(k[2]) >= BZ: continue
            if stand(*k) and (dy <= 0 or passable((x, y + 2, z))) and all(passable((k[0], yy, k[2])) for yy in range(k[1] + 1, y + 2)): seen.add(k); Q.append(k); break
    for dy in (1, -1):                                                    # ladders
        k = (x, y + dy, z)
        if k not in seen and (base(N.get(k)) == 'ladder' or base(N.get((x, y, z))) == 'ladder') and passable(k): seen.add(k); Q.append(k)
def flat(k):
    x, y, z = k; u = base(N.get((x, y - 1, z))); s = base(N.get(k))
    return s in (None, 'light', 'snow') or (s or '').endswith('_carpet')
OKF = {F1 + 1, F2 + 1, F3 + 1, FC + 1, G + 1}
spots = [k for k in sorted(seen) if k[1] in OKF and flat(k) and base(N.get((k[0], k[1] - 1, k[2]))) not in ('ice', 'packed_ice', 'spruce_leaves') and full(N.get((k[0], k[1] - 1, k[2])))
         and sum((k[0] + a, k[1], k[2] + b) in seen for a, b in DIR.values()) >= 2]
def zone(k):
    x, y, z = k
    if y == FC + 1: return 'cellar'
    if y == F3 + 1: return 'attic'
    if y == F2 + 1: return 'first'
    return 'ground' if abs(x) < 19 and -12 < z < 10 else 'outside'
from collections import Counter
ZC = Counter(zone(k) for k in spots)
PROBE = {'library': (-13, F1 + 1, 7), 'study': (-11, F1 + 1, -8), 'dining': (13, F1 + 1, 8), 'kitchen': (13, F1 + 1, -5), 'back hall': (0, F1 + 1, -8), 'landing': (0, F2 + 1, -9), 'bedroom': (-12, F2 + 1, 8), 'bath': (-11, F2 + 1, -5),
         'music': (12, F2 + 1, 7), 'guest': (11, F2 + 1, -4), 'balcony': (0, F2 + 1, 13), 'attic': (0, F3 + 1, 2), 'attic w': (-12, F3 + 1, -2), 'wine': (10, FC + 1, -4), 'boiler': (0, FC + 1, 1), 'secret': (-16, FC + 1, -6), 'nook': (-17, F1 + 1, -8),
         'tunnel': (0, FC + 1, -14), 'crypt': (3, FC + 1, -22), 'mausoleum': (8, G + 1, -24), 'greenhouse': (-24, G + 1, 2), 'carriage': (24, G + 1, -9), 'gazebo': (16, G + 1, 12), 'pond': (-25, G + 1, -19), 'gate': (0, G + 1, 26), 'graves': (-12, G + 1, -22), 'hedge': (-18, G + 1, 15)}
if __name__ == '__main__':
    print('blocks', len(N), 'extras', len(X), 'spots', len(spots), dict(ZC))
    print('not reachable:', [n for n, k in PROBE.items() if not any((k[0], k[1] + d, k[2]) in seen for d in (0, 1, -1))])
    ch = sorted(N.items(), key=lambda c: (c[0][1], c[0][0], c[0][2]))
    pal = {}; pid = lambda s: pal.setdefault(s, len(pal)); body = bytearray(); ext = bytearray(); sp = bytearray()
    for (x, y, z), s in ch: body += struct.pack('>hhhH', x, y, z, pid(s))
    for (x, y, z), s in sorted(X.items(), key=lambda c: c[0][1]): ext += struct.pack('>hhhH', x, y, z, pid(s))
    for k in spots: sp += struct.pack('>hhh', *k)
    head = bytearray(struct.pack('>iiii', len(pal), len(ch), len(X), len(spots)))
    for s in pal: head += struct.pack('>H', len(s)) + s.encode()
    with gzip.open(sys.argv[1], 'wb', 9) as f: f.write(bytes(head + body + ext + sp))
    json.dump({'pal': list(pal)}, open('/tmp/murder_pal.json', 'w'))
    print('palette', len(pal), 'file', os.path.getsize(sys.argv[1]))
