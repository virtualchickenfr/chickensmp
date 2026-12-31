"""Shard Hollow: the AFK world. A sinkhole with a glowing lake, giant amethyst crystals, an old cherry on an island, open to the night sky.
Uses the building kit of the new spawn (../spawn2, working copy /home/claude/spawn2). Design coordinates: centre 0/0, ground 0 = world y 64, east = +x.
Everybody arrives on the west deck and looks east: moon over the waterfall."""
import sys, types, math, numpy as np
sys.path.insert(0, '/home/claude/spawn2')
import base; from base import *
from scipy import ndimage
rng = np.random.default_rng(42)
def sm(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def n2d(g, seed):
    r = np.random.default_rng(seed); a = ndimage.zoom(r.random((W // g + 4, L // g + 4)), g, order=3)[:W, :L]; return (a - a.mean()) / a.std() * .5
X, Z = np.meshgrid(np.arange(W) - C, np.arange(L) - C, indexing='ij'); RR = np.hypot(X, Z); TH = np.arctan2(Z, X)          # 0 = east
nA, nB, nC = n2d(22, 1), n2d(9, 2), n2d(4, 3)
def ang(t0, w): d = np.angle(np.exp(1j * (TH - t0))); return np.exp(-(d / w) ** 2)
EAST = ang(.0, .32)
WR = 46 + 3.2 * nA + 1.2 * nB + 3 * ang(math.pi, .5)                                      # wall radius at the ground
RL = 29.5 + 2.4 * nA + 1.0 * nB + 15 * ang(.06, .36) - 2 * ang(math.pi, .6)              # lake radius
HT = np.round(np.where(RR < RL, -2 - np.clip((RL - RR) * .42, 0, 5), 3.4 * sm(33, 46, RR) + .8 * nB * sm(31, 38, RR))).astype(int)
WAT = np.where(RR < RL, -1, -99); isl = RR < 68
T = types.ModuleType('terra'); T.HT, T.WAT, T.isl, T.n3 = HT, WAT, isl, np.clip(nB * .5 + .5, 0, 1); T.X, T.Z = X, Z
for k in dir(base):
    if not k.startswith('__'): setattr(T, k, getattr(base, k))
sys.modules['terra'] = T
import terrain_fn
for k in dir(terrain_fn):
    if not k.startswith('__'): setattr(T, k, getattr(terrain_fn, k))
import arch; from arch import *; from flora import *; import flora
AM = 'amethyst_block'
# ------------------------------------------------------------------ rock: floor, wall, lip, notch in the east
TOP = 45 + 4 * nA + 1.6 * nB - 23 * ang(.0, .27); OUT = 61 + 3 * nA
v = V.v; ids = {k: V.id(k) for k in (ROCK_M, MTN_M, AM, 'calcite', 'smooth_basalt', 'water[level=0]', 'grass_block[snowy=false]', 'dirt', 'moss_block', 'gravel', 'sand', 'clay')}
g3 = np.random.default_rng(9).random((W // 7 + 4, H // 5 + 4, L // 7 + 4)); veins = np.random.default_rng(5).random((W // 11 + 4, H // 11 + 4, L // 11 + 4))
g4 = np.random.default_rng(19).random((W // 3 + 4, H // 3 + 4, L // 3 + 4)); N3 = (ndimage.zoom(g3, (7, 5, 7), order=3)[:W, :H, :L] - .5) + .34 * (ndimage.zoom(g4, 3, order=1)[:W, :H, :L] - .5)
VN = ndimage.zoom(veins, (11, 11, 11), order=2)[:W, :H, :L] - .5
INNER = np.zeros((W, H, L), bool)
for y in range(-16, 60):
    Y = y + G; led = 1.6 * math.sin(y * .55) + 1.1 * math.sin(y * .21 + 1)
    ri = WR + led * .8 + 5 * N3[:, Y, :] - 13 * sm(16, 44, y) - (9 * EAST) * sm(9, 22, y)
    wall = (RR > ri) & (RR < OUT - max(0, -y) * .8) & (y <= TOP) if y > 0 else np.zeros_like(isl)
    floor = (y <= HT) & (RR < OUT)
    rk = wall | (floor & (y > -14)); INNER[:, Y, :] = wall
    m = np.where(rk, np.where(wall, ids[MTN_M], ids[ROCK_M]), 0)
    m = np.where(rk & (VN[:, Y, :] > .235), ids['smooth_basalt'], m); m = np.where(rk & (VN[:, Y, :] > .262), ids['calcite'], m); m = np.where(rk & (VN[:, Y, :] > .285), ids[AM], m)
    lake = (RR < RL) & (y > HT) & (y <= -1) & ~rk; m = np.where(lake, ids['water[level=0]'], m); v[:, Y, :] = m
# ground cover
for a, b in np.argwhere((RR < 58)):
    x, z = a - C, b - C; y = HT[a, b]
    if v[a, y + 1 + G, b] and WAT[a, b] < -90: continue
    if WAT[a, b] > -90: P(x, y, z, 'clay' if nB[a, b] > .55 else 'sand' if nB[a, b] > -.1 else 'gravel'); continue
    P(x, y, z, 'moss_block' if nB[a, b] + .5 * nC[a, b] > .1 else 'grass_block[snowy=false]'); P(x, y - 1, z, ROCK_M)
# top of the rim: moss and grass
for a, b in np.argwhere((RR > 28) & (RR < 62)):
    col = np.nonzero(INNER[a, :, b])[0]
    if len(col): y = col[-1] - G; P(a - C, y, b - C, 'moss_block' if nC[a, b] > 0 else 'grass_block[snowy=false]')
def ceil_y(x, z, y0=6):
    for y in range(y0, 56):
        if not air(x, y, z): return y
    return None
def ry(x, z):
    """top of the rim"""
    c = np.nonzero(INNER[x + C, :, z + C])[0]; return c[-1] - G if len(c) else None
# ------------------------------------------------------------------ the way behind the waterfall (east)
for t in np.linspace(-.62, .74, 300):
    for r in np.arange(40.5, 47.6, .5):
        x, z = round(r * math.cos(t)), round(r * math.sin(t)); e = r < 41.4
        P(x, 0, z, 'spruce_planks' if not e else 'dark_oak_planks')
        for q in range(-1, -7, -1):
            if not Q(x, q, z).startswith('water') or (e and round(t * 40) % 9 == 0): break
        for q in range(1, 6): P(x, q, z, 'air')
        HT[x + C, z + C] = 0; WAT[x + C, z + C] = -99; OCC[x + C, z + C] = True
for k, t in enumerate(np.linspace(-.6, .72, 16)):
    x, z = round(41 * math.cos(t)), round(41 * math.sin(t)); y = -1
    while Q(x, y, z).startswith('water'): P(x, y, z, 'dark_oak_log[axis=y]'); y -= 1
    P(x, 1, z, 'dark_oak_fence')
    if k % 2 == 0: P(x, 2, z, 'lantern[hanging=false]')
# ------------------------------------------------------------------ crystals
def crystal(x, y, z, dx, dz, n, r, glow=True):
    """hexagonal prism, leaning by dx/dz over its length, pointed"""
    ph = rng.random() * 1.05
    for i in range(int(n)):
        t = i / n; rr = r * (1 if t < .62 else max(0, (1 - t) / .38)) * (1 - .12 * t); cx, cz = x + dx * i, z + dz * i; k = int(rr + 2)
        for a in range(-k, k + 1):
            for b in range(-k, k + 1):
                px, pz = round(cx) + a, round(cz) + b; u, w = px - cx, pz - cz; h6 = max(abs(u * math.cos(ph + j * math.pi / 3) + w * math.sin(ph + j * math.pi / 3)) for j in range(3))
                if h6 > max(rr, .45): continue
                e = h6 > rr - 1.15; face = int((math.atan2(w, u) - ph) / (math.pi / 3)) % 6
                if not e and glow and rr > 1.4: q = 'pearlescent_froglight' if rng.random() < .3 else 'purple_stained_glass' if rng.random() < .5 else AM
                elif e and (face in (0, 3) and t > .12 or t > .8) and rr > .9: q = 'purple_stained_glass' if t < .72 else 'magenta_stained_glass'
                elif t > .93: q = 'magenta_stained_glass'
                else: q = AM
                P(px, y + i, pz, q)
def cluster(x, z, y, s, n=6, lean=.3, seed=0):
    a0 = seed * 1.3
    for i in range(n):
        an = a0 + i * 6.283 / n + rng.random() * .4; l = s * (.32 + .3 * rng.random()); crystal(x + math.cos(an) * s * .17, y, z + math.sin(an) * s * .17, math.cos(an) * lean * (1 + .5 * rng.random()), math.sin(an) * lean * (1 + .5 * rng.random()), l, max(1.1, s * .075))
    crystal(x, y, z, .06 * math.cos(a0), .06 * math.sin(a0), s, max(1.4, s * .13))
cluster(23, 17, -6, 34, 8, .32, 1)            # the big one, right of the waterfall
cluster(31, -17, -5, 24, 7, .30, 2); cluster(5, 28, -4, 11, 5, .34, 3); cluster(-19, -23, -4, 9, 5, .32, 4); cluster(9, -37, 0, 9, 5, .3, 5)
for x, z, s in ((36, 25, 9), (-38, 20, 7), (-39, -18, 8), (2, 41, 8), (30, -33, 10), (-22, 36, 6), (17, 39, 6)): cluster(x, z, h(x, z) - 1, s, 5, .32, x)
# ------------------------------------------------------------------ island with the old cherry
IX, IZ = 5, -17
for a in range(-12, 13):
    for b in range(-12, 13):
        d = math.hypot(a, b) + 1.4 * float(nC[IX + a + C, IZ + b + C])
        if d < 10.5:
            t = 1 if d < 8.6 else 0; t += d < 5
            for y in range(-9, t + 1):
                if Q(IX + a, y, IZ + b).startswith(('water', 'air', 'sand', 'clay', 'gravel')): P(IX + a, y, IZ + b, ROCK_M if y < t or d > 9.4 else 'moss_block' if nB[IX + a + C, IZ + b + C] > 0 else 'grass_block[snowy=false]')
            HT[IX + a + C, IZ + b + C] = t; WAT[IX + a + C, IZ + b + C] = -99
oldcherry(IX, IZ)
# ------------------------------------------------------------------ arrival deck in the west
DX, DZ = -27, 0
def deckplate(cx, cz, r, x0, y=0, w=13):
    for a in range(-20, r + 2):
        for b in range(-r - 1, r + 2):
            x, z = cx + a, cz + b; d = math.hypot(a, b) if a > 0 else abs(b) * r / w
            if d > r + .3 or x < x0: continue
            e = d > r - .8 and a > -1; P(x, y, z, 'dark_oak_planks' if e else 'stripped_spruce_log[axis=x]' if (z % 5) == 0 else 'spruce_planks')
            for q in range(1, 9): P(x, y + q, z, 'air')
            OCC[x + C, z + C] = True; HT[x + C, z + C] = y; WAT[x + C, z + C] = -99
            if e and (abs(b) % 5 == 0 or abs(a) % 6 == 5) :
                q = -1
                while Q(x, q, z).startswith('water'): P(x, q, z, 'dark_oak_log[axis=y]'); q -= 1
def ringpts(cx, cz, r, t0, t1, n=200): return list(dict.fromkeys((round(cx + r * math.cos(t)), round(cz + r * math.sin(t))) for t in np.linspace(t0, t1, n)))
deckplate(DX, DZ, 13, -44)
# rail: low, open towards the bridge in the middle
for i, (x, z) in enumerate(ringpts(DX, DZ, 13, -1.5, 1.5)):
    if -9 <= z <= -5 and x < -12 or not air(x, 1, z): continue
    P(x, 0, z, 'dark_oak_planks'); P(x, 1, z, 'dark_oak_fence')
for s in (-1, 1):
    for t in (.24, .62, 1.0, 1.38):
        x, z = round(DX + 13 * math.cos(t)), s * round(13 * math.sin(t)); P(x, 0, z, 'dark_oak_planks'); F(x, 1, z, x, 2, z, 'dark_oak_log[axis=y]'); P(x, 3, z, 'lantern[hanging=false]')
# inlay in the deck: a big shard star
for a in range(-9, 10):
    for b in range(-9, 10):
        d = math.hypot(a, b); an = math.atan2(b, a); s = 8.2 / (1 + 1.5 * abs(math.sin(4 * an))) if True else 0
        if d < 9 and d > 8: P(DX - 5 + a, 0, DZ + b, 'dark_oak_planks')
        elif d < s: P(DX - 5 + a, 0, DZ + b, 'purpur_block' if d > s - 1.2 else AM)
        if a == b == 0: P(DX - 5, 0, DZ, 'pearlescent_froglight')
# wall behind the deck: a round stone gate as frame (closed, amethyst inside)
for a in range(-8, 9):
    for y in range(0, 12):
        d = math.hypot(a, y - 4)
        if y == 0 or d > 8.4: continue
        for x in range(-52, -40):
            if d < 6.4 and x > -46: P(x, y, a, 'air')
            elif d < 6.4 and x == -46: P(x, y, a, AM if (a * 7 + y * 3) % 5 else 'budding_amethyst')
            elif 6.4 <= d < 7.6 and -46 <= x <= -43: P(x, y, a, 'chiseled_stone_bricks' if x == -43 and (a * 5 + y) % 9 == 0 else 'polished_andesite' if x == -43 else 'stone_bricks')
for a in range(-5, 6):
    for x in (-45, -44, -43, -42): P(x, 0, a, 'polished_andesite' if x < -42 else 'dark_oak_planks')
for a, y, n in ((-4, 1, 3), (4, 1, 4), (-2, 1, 2), (3, 1, 2), (0, 8, 1)):
    for k in range(n): P(-45, y + k, a, AM if k < n - 1 else 'amethyst_cluster[facing=up,waterlogged=false]')
P(-45, 1, 0, 'pearlescent_froglight'); P(-45, 2, 0, 'purple_stained_glass'); P(-45, 3, 0, 'amethyst_cluster[facing=up,waterlogged=false]')
# benches and tables on the deck
def bench(x, z, f, n=3):
    dx, dz = DIR[f]
    for k in range(n): P(x + (k if dz else 0), 1, z + (k if dx else 0), f'spruce_stairs[facing={OPP[f]},half=bottom]')
bench(-25, -9, 'south'); bench(-25, 9, 'north'); bench(-33, -11, 'south'); bench(-33, 11, 'north')
for z in (-7, 7): P(-24, 1, z, 'spruce_slab[type=top]'); P(-24, 2, z, 'candle[candles=3,lit=true]')
# place for Shardy: a round amethyst base on the right side
SX, SZ = -20, 7
for a in range(-2, 3):
    for b in range(-2, 3):
        if abs(a) + abs(b) < 4: P(SX + a, 0, SZ + b, 'polished_deepslate' if max(abs(a), abs(b)) == 2 else AM)
# ------------------------------------------------------------------ bridges: deck - island - north shore
def bridge(p, q, w=1, rise=1.6):
    """curved foot bridge between any two points"""
    p, q = np.array(p, float), np.array(q, float); L_ = np.hypot(*(q - p)); d = (q - p) / L_; o = np.array([-d[1], d[0]]); cells = {}
    for i in np.arange(0, L_ + .01, .25):
        t = i / L_; top = int(round(2 * rise * math.sin(math.pi * t)))          # half blocks above 1
        for s in np.arange(-w - .8, w + .81, .25):
            c = p + d * i + o * s; k = (round(c[0]), round(c[1])); e = abs(s) > w + .3
            if k not in cells or (cells[k][1] and not e): cells[k] = (top, e, i)
    for (x, z), (top, e, i) in cells.items():
        y = top // 2
        if Q(x, y, z) in ('spruce_planks', 'dark_oak_planks') or (Q(x, 0, z) != 'air' and not Q(x, 0, z).startswith('water') and top == 0 and not e): continue
        if e:
            P(x, y, z, 'dark_oak_planks'); 
            if air(x, y + 1, z): P(x, y + 1, z, 'dark_oak_fence')
            if top % 2: P(x, y + 1, z, 'dark_oak_planks'); P(x, y + 2, z, 'dark_oak_fence')
        else:
            P(x, y, z, 'spruce_planks' if top % 2 == 0 else 'spruce_planks'); P(x, y + 1, z, 'spruce_slab[type=bottom]' if top % 2 else 'air'); P(x, y + 2, z, 'air')
        OCC[x + C, z + C] = True
bridge((-16, -7), (-3, -14), rise=1.2); bridge((13, -12), (40, -4), rise=2.0)
# ------------------------------------------------------------------ hot springs in the north
def pool(cx, cz, r, y):
    for a in range(-r - 2, r + 3):
        for b in range(-r - 2, r + 3):
            x, z = cx + a, cz + b; d = math.hypot(a, b * 1.15) + .9 * float(nC[x + C, z + C])
            if d > r + 1.3 or INNER[x + C, y + 3 + G, z + C] and d > r: continue
            for q in range(-3, y): P(x, q, z, ROCK_M)
            for q in range(y + 1, y + 6): P(x, q, z, 'air')
            P(x, y, z, 'water[level=0]' if d < r else ROCK_M if (x * 3 + z * 5) % 4 else 'smooth_basalt')
            if d < r: P(x, y - 1, z, 'calcite' if (x + z) % 3 else 'pearlescent_froglight' if (x - z) % 5 == 0 else 'calcite')
            elif rng.random() < .16: P(x, y + 1, z, 'stone_button[face=floor,facing=north,powered=false]' if rng.random() < .4 else 'moss_carpet')
            OCC[x + C, z + C] = True; HT[x + C, z + C] = y; WAT[x + C, z + C] = y if d < r else -99
pool(-16, -37, 5, 1); pool(-26, -31, 4, 2); pool(-9, -42, 4, 3)
for x, z in ((-21, -34), (-12, -39)): P(x, 2, z, 'water[level=0]')
# ------------------------------------------------------------------ tea house in the south, boats
def skiff(cx, cz, an):
    """small rowing boat with a lantern at the bow"""
    c0, s0 = math.cos(an), math.sin(an)
    for a in range(-6, 7):
        for b in range(-6, 7):
            u, w = a * c0 + b * s0, -a * s0 + b * c0; k = 1.9 * (1 - (abs(u) / 4.6) ** 2.4) if abs(u) < 4.6 else -1
            if abs(w) > k: continue
            e = abs(w) > k - .95; P(cx + a, -1, cz + b, 'dark_oak_planks'); 
            if e: P(cx + a, 0, cz + b, 'dark_oak_slab[type=bottom]')
            OCC[cx + a + C, cz + b + C] = True
    x, z = cx + round(3.6 * c0), cz + round(3.6 * s0); P(x, 0, z, 'dark_oak_planks'); P(x, 1, z, 'lantern[hanging=false]')
    P(cx, 0, cz, 'spruce_slab[type=bottom]')
teahouse(-13, 33, 0, 2)
skiff(-1, 15, .5); skiff(13, 27, 2.2)
# ------------------------------------------------------------------ path around the lake
c = [(-41, -9), (-37, -19), (-32, -27)], [(-20, -30), (-8, -33), (3, -33), (14, -37), (25, -35), (33, -27)], [(33, 28), (25, 35), (14, 36), (5, 38), (-4, 37)], [(-22, 32), (-31, 27), (-37, 19), (-41, 9)]
for q in c: path(q, 1.5, 'gravel')
for x, z in ((-39, -14), (-35, -23), (-5, -31), (10, -33), (22, -33), (30, -29), (31, 31), (20, 33), (10, 35), (-27, 27), (-34, 22), (-40, 13), (-3, 34)):
    if air(x, h(x, z) + 1, z) and not wet(x, z): toro(x, h(x, z) + 1, z, (x + z) % 2 == 0); OCC[x + C, z + C] = True
# ------------------------------------------------------------------ waterfalls
def fall(t, w, y1=None, r0=None):
    """from the rim straight into the lake"""
    for o in np.arange(-w, w + .1, .5):
        c0 = np.array([math.cos(t), math.sin(t)]); q0 = np.array([-c0[1], c0[0]]); r = 58.
        lip = None
        while r > 26:
            p = c0 * r + q0 * o; x, z = round(p[0]), round(p[1]); y = ry(x, z)
            if y is None: break
            lip = (x, y, z, r); P(x, y, z, 'water[level=0]'); P(x, y - 1, z, 'gravel'); r -= .5
        if not lip: continue
        for k in (0, 1):
            p = c0 * (lip[3] - .8 - k * .7) + q0 * o; x, z = round(p[0]), round(p[1])
            if not air(x, lip[1], z): continue
            y = lip[1]
            while y > -12 and (air(x, y, z)): P(x, y, z, 'water[level=8]'); y -= 1
            if not Q(x, y, z).startswith('water'): LAND.append((x, y, z))
LAND = []
fall(.03, 4); fall(-1.05, .5)
for x, y, z in LAND:                                  # basins where water meets the ground
    for a in range(-3, 4):
        for b in range(-3, 4):
            d = math.hypot(a, b); q = Q(x + a, y, z + b)
            if d < 2.4 and not q.startswith(('water', 'spruce', 'dark_oak')) and Q(x + a, y + 1, z + b).startswith(('air', 'water', 'short', 'fern', 'moss_c')): P(x + a, y, z + b, 'water[level=0]'); P(x + a, y - 1, z + b, 'gravel'); WAT[x + a + C, z + b + C] = y
            elif d < 3.3 and q.startswith(('grass', 'moss')): P(x + a, y, z + b, ROCK_M)
# ------------------------------------------------------------------ plants
for x, z, s in ((-30, -22, 1), (34, -27, 0), (-28, 33, 1), (27, 31, 2), (-37, 25, 0), (18, -41, 1), (-44, -13, 0)): cherry(x, z, s) if free(x, z, 1) else None
def rimtree(x, z, s):
    y = ry(x, z)
    if y: (pine if (x + z) % 3 else cherry)(x, z, s, y=y + 1, **({} if (x + z) % 3 else {'pet': False}))
for i in range(30):
    t = i * .2094 + .1 * rng.random(); r = 40 + 9 * rng.random()
    if abs(np.angle(np.exp(1j * t))) > .42: rimtree(round(r * math.cos(t)), round(r * math.sin(t)), int(rng.integers(1, 4)))
shore = (RR > 30) & (RR < 47) & ~OCC & (WAT < -90)
scatter(shore, 16, 6, lambda x, z: rock(x, z, 1.2 + rng.random() * 1.3), clear=1)
scatter(shore, 22, 4, lambda x, z: P(x, h(x, z) + 1, z, 'big_dripleaf[facing=west,tilt=none,waterlogged=false]' if rng.random() < .35 else 'flowering_azalea' if rng.random() < .5 else 'azalea'), clear=1)
green((RR < 48) & (WAT < -90) & ~OCC, .34, .03)
# hanging things under the lip: glow berries, roots, lanterns on long chains
und = [(a - C, b - C) for a, b in np.argwhere((RR > 24) & (RR < 45))]
for x, z in und:
    y = ceil_y(x, z, 8)
    if y is None or y < 12 or not INNER[x + C, y + G, z + C]: continue
    k = rng.random()
    if k < .07:
        n = int(rng.integers(3, 13)); n = min(n, y - 7)
        for i in range(n): P(x, y - 1 - i, z, f'cave_vines{"" if i == n - 1 else "_plant"}[{"age=25," if i == n - 1 else ""}berries={"true" if rng.random() < .4 else "false"}]')
    elif k < .10: P(x, y - 1, z, 'hanging_roots[waterlogged=false]')
    elif k < .115: P(x, y - 1, z, 'spore_blossom')
    elif k < .125 and y > 20: lan(x, y - 1, z, int(rng.integers(5, y - 12)))
# moss, lichen and small crystals on the wall
for x, z in ((a - C, b - C) for a, b in np.argwhere((RR > 28) & (RR < 54))):
    for y in range(1, 40):
        if not air(x, y, z) or rng.random() > .10: continue
        for d, (dx, dz) in DIR.items():
            q = Q(x + dx, y, z + dz)
            if q == AM and rng.random() < .8: P(x, y, z, f'{pick("amethyst_cluster", "large_amethyst_bud", "medium_amethyst_bud")}[facing={OPP[d]},waterlogged=false]'); break
            if q in (MTN_M, ROCK_M) and math.hypot(x + dx, z + dz) > math.hypot(x, z) and rng.random() < .35:
                P(x, y, z, 'glow_lichen[' + ','.join(f'{e}={"true" if e == d else "false"}' for e in ('down', 'east', 'north', 'south', 'up', 'west')) + ',waterlogged=false]'); break
# ------------------------------------------------------------------ lake: pickles, sea grass, lily pads, hidden light
for a, b in np.argwhere((WAT == -1) & (RR < 44)):
    x, z = a - C, b - C; y = h(x, z)
    if not Q(x, y + 1, z).startswith('water') : continue
    k = rng.random(); solid = not Q(x, y, z).startswith(('water', 'air'))
    if solid and k < .05: P(x, y + 1, z, f'sea_pickle[pickles={int(rng.integers(2, 5))},waterlogged=true]')
    elif solid and k < .16: P(x, y + 1, z, 'seagrass')
    elif solid and k < .18 and y < -4: P(x, y + 1, z, 'amethyst_cluster[facing=up,waterlogged=true]')
    if (x % 6 == 0 and z % 6 == 0): P(x, max(y + 2, -2), z, 'light[level=11,waterlogged=true]') if Q(x, max(y + 2, -2), z).startswith('water') else None
    if air(x, 0, z) and Q(x, -1, z) == 'water[level=0]' and nB[a, b] > .75 and k > .72: P(x, 0, z, 'lily_pad')
# soft light in the air so nobody stands in the dark (invisible)
def glow(x, y, z, l):
    x, y, z = round(x), round(y), round(z)
    for q in (0, 1, -1, 2):
        s = Q(x, y + q, z)
        if s == 'air': P(x, y + q, z, f'light[level={l},waterlogged=false]'); return
for x in range(-48, 49, 6):
    for z in range(-48, 49, 6):
        for y in (3, 10, 18, 27, 36):
            if math.hypot(x, z) < 47: glow(x, y, z, 11 if y < 12 else 10 if y < 30 else 7)
for k in range(72):                                   # washes the wall
    t = k * .08727
    for y in (4, 10, 17, 24, 31):
        for q in np.arange(30, 56, .5):
            if not air(q * math.cos(t), y, q * math.sin(t)) and not Q(q * math.cos(t), y, q * math.sin(t)).startswith('light'): glow((q - 2) * math.cos(t), y, (q - 2) * math.sin(t), 14 if y < 20 else 12); break
for cx, cz, s in ((23, 17, 34), (31, -17, 24)):       # big crystals
    for y in range(1, s, 4):
        for a in range(6): glow(cx + math.cos(a * 1.05) * (s * .34 * (1 - y / s) + 2.5), y, cz + math.sin(a * 1.05) * (s * .34 * (1 - y / s) + 2.5), 14)
for a in range(12):                                   # under and in the crown of the old cherry
    for q, y in ((5, 5), (10, 7), (13, 10), (8, 17), (14, 16)): glow(IX + math.cos(a * .5236) * q, y, IZ + math.sin(a * .5236) * q, 14)
# ledges of the wall: moss, ferns, small plants
for x, z in ((a - C, b - C) for a, b in np.argwhere((RR > 30) & (RR < 56))):
    for y in range(2, 46):
        if Q(x, y, z) == MTN_M and air(x, y + 1, z) and nC[x + C, z + C] + .4 * math.sin(y) > -.35:
            P(x, y, z, 'moss_block'); k = rng.random()
            if k < .16: P(x, y + 1, z, 'moss_carpet')
            elif k < .34: P(x, y + 1, z, 'fern' if k < .24 else 'short_grass')
            elif k < .37: P(x, y + 1, z, 'azalea')
finish(); resolve(T)
# invisible wall on top of the rim and across the notch
for a, b in np.argwhere((RR > 47) & (RR < 48.5)):
    y0 = ry(a - C, b - C)
    for y in range(14 if y0 is None else y0 - 2, 75):
        s = Q(a - C, y, b - C)
        if s == 'air' or s.startswith(('water', 'short', 'fern', 'light', 'pink', 'moss_c', 'azalea', 'tall')): P(a - C, y, b - C, 'barrier[waterlogged=%s]' % ('true' if s.startswith('water') else 'false'))
        elif s.endswith('leaves') or 'leaves[' in s: P(a - C, y, b - C, s)
save(); print('blocks', int((V.v > 0).sum()), 'palette', len(V.palette))
