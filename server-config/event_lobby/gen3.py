"""Event lobby v3: the platform becomes a big floating island with a gate, a sky portal and 6 small islands, one per event game.
Reads the current lobby (gen2.py on top of the owner's build), writes lobby3.gz for ChickenSMPEvents (/event lobbybuild):
every changed block with its OLD material, so blocks that staff changed since then are left alone.
The stage (z >= 97) and the gardens are not touched.   python3 gen3.py <out.gz>"""
import sys, os, math, json, gzip, struct
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, '../../dungeon-plugin/tools'))
from kit import fbm
src = open(os.path.join(HERE, 'gen2.py')).read().split('# ---------------- diff -> structure')[0]
g2 = {}; argv, sys.argv = sys.argv, ['gen2.py']; exec(src, g2); sys.argv = argv
def st(n, p): return n + ('[' + ','.join(f'{a}={v}' for a, v in sorted(p.items())) + ']' if p else '')
OLD = {k: st(n, p) for k, (n, p) in g2['T'].items()}
N = dict(OLD); R = np.random.default_rng(33)
FY, G, XA, XB, ZA, ZB, CX, FZ = -44, -43, -41, 3, 78, 105, -18, 87
def P(x, y, z, s): N[(int(x), int(y), int(z))] = s
def A(x, y, z): N.pop((int(x), int(y), int(z)), None)
def at(x, y, z): return N.get((int(x), int(y), int(z)))
def pick(*o): return o[int(R.integers(len(o)))]
def lerp(a, b, t): return a + (b - a) * t

# ------------------------------------------------------------------ the island
X0, X1, Z0, Z1 = -80, 44, 44, 146
n1 = fbm((X1 - X0, Z1 - Z0), 13, 3, seed=5); n2 = fbm((X1 - X0, Z1 - Z0), 22, 3, seed=8); n3 = fbm((X1 - X0, Z1 - Z0), 5, 2, seed=9)
top = {}
for x in range(X0, X1):
    for z in range(Z0, Z1):
        a, b, c = n1[x - X0, z - Z0], n2[x - X0, z - Z0], n3[x - X0, z - Z0]
        dx, dz = max(XA - x, 0, x - XB), max(ZA - z, 0, z - ZB); d = math.hypot(dx, dz)
        ang = math.atan2(z - 91, x - CX); Rm = 17 + 4 * b + 1.6 * a + (3 if z < ZA else 0)
        way = z < ZA and abs(x - CX) <= 5
        plaza = math.hypot(x - CX, z - 61) < 9.5
        if d >= Rm and not (way and z > 58) and not plaza: continue
        t = min(1, d / Rm); e = math.hypot((x - CX) / 44, (z - 91) / 34)
        depth = 3 + 13 * max(0, 1 - min(1, e) ** 2.2) + 1.7 * a + 1.1 * c      # the world ends at y -64
        if d == 0: h = FY - 1
        else:
            hill = (1.4 + 1.9 * b + .8 * a) * min(1, d / 5) * (1 if t < .7 else 1 - ((t - .7) / .3) ** 2)
            h = FY - 1 + int(round(max(-2.4, min(6, hill)) - (3.5 * ((t - .8) / .2) ** 2 if t > .8 else 0)))
            if way or plaza: h = FY
            elif z < ZA and abs(x - CX) <= 8: h = min(h, FY)
        top[(x, z)] = h
        lo = max(-62, int(h - max(2, depth)))
        for y in range(lo, h + 1):
            if d == 0 and y > FY - 1: continue
            if d == 0 and (x, y, z) in OLD and (x in (XA, XB) or z in (ZA, ZB)) and y > FY - 3: continue
            k = h - y; q = c + R.random() * .5
            if d > 0 and k == 0: s = 'grass_block[snowy=false]' if q < 1.15 else 'moss_block'
            elif d > 0 and k < 3: s = 'dirt' if q < .9 else 'coarse_dirt'
            elif y > FY - 7: s = 'stone' if q < .5 else 'andesite' if q < 1.1 else 'mossy_cobblestone'
            elif y > FY - 12: s = 'andesite' if q < .1 else 'tuff' if q < .9 else 'stone'
            else: s = 'deepslate[axis=y]' if q < .7 else 'tuff' if q < 1.1 else 'cobbled_deepslate'
            P(x, y, z, s)
        # hanging things under the island
        r = R.random()
        if r < .05:
            for i in range(1, int(R.integers(2, 6))): P(x, lo - i, z, 'dripstone_block' if i < 2 else 'pointed_dripstone[thickness=%s,vertical_direction=down,waterlogged=false]' % ('tip' if (i == 5) else 'frustum'))
        elif r < .075:
            nn = int(R.integers(3, 11))
            for i in range(1, nn + 1): P(x, lo - i, z, 'cave_vines_plant[berries=%s]' % pick('true', 'false') if i < nn else 'cave_vines[age=25,berries=true]')
        elif r < .083: P(x, lo, z, 'amethyst_block'); P(x, lo - 1, z, 'amethyst_cluster[facing=down,waterlogged=false]')
# fix dripstone tips
for k, s in list(N.items()):
    if s.startswith('pointed_dripstone') and (k[0], k[1] - 1, k[2]) not in N: N[k] = 'pointed_dripstone[thickness=tip,vertical_direction=down,waterlogged=false]'

# ------------------------------------------------------------------ way + terrace in front of the gate
def floor(x, z, u, edge):
    return 'polished_deepslate' if edge else 'deepslate_tiles' if (x + z) % 2 else 'polished_andesite'
for z in range(58, ZA):
    for x in range(CX - 5, CX + 6):
        u = abs(x - CX)
        for y in range(G, G + 9): A(x, y, z)
        P(x, FY, z, 'purple_concrete' if u == 3 else 'gold_block' if u == 0 and z % 6 == 0 else floor(x, z, u, u == 5))
for x in range(CX - 10, CX + 11):
    for z in range(51, 72):
        d = math.hypot(x - CX, z - 61)
        if d > 9.6: continue
        for y in range(G, G + 9): A(x, y, z)
        a = (math.degrees(math.atan2(z - 61, x - CX)) + 360) % 360
        s = 'gold_block' if d < 1.2 else 'purple_concrete' if d < 3 else 'smooth_quartz' if d < 3.9 else 'polished_deepslate' if d > 8.4 else ('purple_concrete' if (a + 22.5) % 45 < 45 * (8.4 - d) / 6 else 'deepslate_tiles')
        P(x, FY, z, s)
        if d > 8.6 and z < 66 and not (z < 55 and abs(x - CX) < 3): P(x, G, z, 'polished_deepslate_wall[east=low,north=low,south=low,up=true,waterlogged=false,west=low]')
for a in (160, 200, 235, 305, 340, 20):
    x, z = round(CX + 9.1 * math.cos(math.radians(a))), round(61 + 9.1 * math.sin(math.radians(a)))
    for y in range(G, G + 3): P(x, y, z, 'polished_deepslate' if y != G + 1 else 'chiseled_deepslate')
    P(x, G + 3, z, 'pearlescent_froglight[axis=y]'); P(x, G + 4, z, 'polished_deepslate_slab[type=bottom,waterlogged=false]')
def lamp(x, z):
    P(x, G, z, 'chiseled_deepslate')
    for y in range(G + 1, G + 4): P(x, y, z, 'polished_deepslate_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]')
    P(x, G + 4, z, 'polished_deepslate')
    for s in (-1, 1): P(x + s, G + 4, z, 'polished_deepslate_slab[type=top,waterlogged=false]'); P(x + s, G + 3, z, 'lantern[hanging=true,waterlogged=false]')
    P(x, G + 5, z, 'polished_deepslate_slab[type=bottom,waterlogged=false]')
for z in (72,):
    for s in (-6, 6): P(CX + s, FY, z, 'polished_deepslate'); lamp(CX + s, z)

# ------------------------------------------------------------------ gate: two towers and a pointed arch
for (x, y, z) in list(N):
    if ZA - 2 <= z <= ZA + 1 and CX - 7 <= x <= CX + 7 and y >= G: A(x, y, z)
def tower(cx, cz):
    for y in range(FY - 3, G + 16):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                m = max(abs(dx), abs(dz)); c = abs(dx) == abs(dz) == m
                r = 3 if y < G + 2 or y >= G + 13 else 2
                if m > r or (r == 3 and c and m == 3 and y >= G + 2): continue
                if m < r and y >= G: continue
                if y < G: s = 'deepslate_bricks'
                elif y < G + 2: s = 'polished_deepslate' if y == G + 1 else 'deepslate_bricks'
                elif y in (G + 2, G + 12): s = 'gold_block' if c else 'polished_deepslate'
                elif y >= G + 13: s = 'deepslate_tiles' if y == G + 13 else ('deepslate_bricks' if y == G + 14 else ('polished_deepslate' if (dx + dz) % 2 == 0 else None))
                elif c: s = 'polished_deepslate'
                elif (dx == 0 or dz == 0) and G + 4 <= y <= G + 10: s = 'pearlescent_froglight[axis=y]' if y in (G + 4, G + 10) else 'purple_stained_glass'
                else: s = 'deepslate_bricks' if R.random() > .15 else 'cracked_deepslate_bricks'
                if s: P(cx + dx, y, cz + dz, s)
                else: A(cx + dx, y, cz + dz)
        if G + 5 <= y <= G + 9: P(cx, y, cz, 'sea_lantern')
    for i in range(7):      # spire
        r = 2.4 - i * .4; y = G + 14 + i * 1
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if abs(dx) + abs(dz) <= r * 1.35 and max(abs(dx), abs(dz)) <= r: P(cx + dx, y, cz + dz, 'purpur_block' if i % 3 else 'gold_block')
    P(cx, G + 21, cz, 'gold_block'); P(cx, G + 22, cz, 'lightning_rod[facing=up,powered=false,waterlogged=false]')
TX = 9
for s in (-1, 1): tower(CX + s * TX, ZA - 1)
for x in range(CX - 7, CX + 8):       # wall with pointed arch
    u = abs(x - CX); ah = 9.4 - (u / 5.2) ** 2 * 5.2 if u < 5.2 else -1
    for y in range(G, G + 13):
        for z in (ZA - 2, ZA - 1, ZA):
            v = y - G
            if v < ah: continue
            near_ = v - ah < 1.3 and u < 5.3 or 5 <= u < 6 and v < 6
            s = 'gold_block' if near_ and (u + v) % 4 == 0 and z != ZA - 1 else 'polished_deepslate' if near_ else 'deepslate_tiles' if v >= 11 else 'deepslate_bricks'
            if v == 12: s = 'polished_deepslate' if x % 2 == 0 else None
            if s: P(x, y, z, s)
for u, v, s in ((0, 10, 'purple_stained_glass'), (0, 11, 'gold_block'), (-1, 10, 'gold_block'), (1, 10, 'gold_block')):
    for z in (ZA - 2, ZA): P(CX + u, G + v, z, s)
P(CX, G + 10, ZA - 1, 'sea_lantern')
for u in (-3, 3):
    y = int(G + 9.4 - (3 / 5.2) ** 2 * 5.2)
    for i in range(1): P(CX + u, y - i, ZA - 1, 'iron_chain[axis=y,waterlogged=false]')
    P(CX + u, y - 1, ZA - 1, 'lantern[hanging=true,waterlogged=false]')
for x in range(CX - 5, CX + 6):
    for z in (ZA - 2, ZA - 1, ZA): P(x, FY, z, 'polished_deepslate' if abs(x - CX) > 3 else 'purple_concrete' if z == ZA - 1 else 'smooth_quartz')
for s in (-1, 1):                     # banners beside the arch, both sides
    for z, f in ((ZA + 1, 'south'), (ZA - 3, 'north')): P(CX + s * 6, G + 8, z, 'purple_wall_banner[facing=%s]' % f)

# ------------------------------------------------------------------ floor of the plaza + fountain
for x in range(XA + 1, XB):
    for z in range(ZA + 1, 97):
        d = math.hypot(x - CX, z - FZ); a = (math.degrees(math.atan2(z - FZ, x - CX)) + 360) % 360
        ow = at(x, FY, z) or ''
        if 'polished_andesite' in ow and (abs(x + 32) <= 3 or abs(x + 4) <= 3) and abs(z - FZ) <= 3: s = 'polished_deepslate'
        elif x in (XA + 1, XB - 1) or z in (ZA + 1, 96): s = 'polished_deepslate'
        elif d < 9.6:
            off = (a + 22.5) % 45 - 22.5; hw = (9.6 - d) * 3.4 if d > 5 else 22.5
            s = ('purple_concrete' if off < 0 else 'magenta_terracotta') if abs(off) < hw else 'smooth_quartz' if d < 8.7 else 'polished_deepslate'
        elif d < 10.5: s = 'pearlescent_froglight[axis=y]' if int(a // 7.5) % 6 == 0 else 'polished_deepslate'
        elif abs(x - CX) <= 3: s = 'purple_concrete' if abs(x - CX) == 3 else 'polished_andesite' if (x + z) % 2 else 'deepslate_tiles'
        elif abs(z - FZ) <= 1: s = 'polished_andesite'
        else: s = ('stone_bricks' if (x // 2 + z // 2) % 2 else 'deepslate_bricks')
        P(x, FY, z, s)
for (x, y, z) in list(N):             # old fountain away
    if abs(x - CX) <= 5 and abs(z - FZ) <= 5 and y >= G: A(x, y, z)
for dx in range(-5, 6):
    for dz in range(-5, 6):
        d = math.hypot(dx, dz); x, z = CX + dx, FZ + dz
        if d < 3.8: P(x, FY, z, 'sea_lantern' if (dx + dz) % 3 == 0 else 'dark_prismarine'); P(x, G, z, 'water[level=0]')
        elif d < 5: P(x, FY, z, 'polished_deepslate'); P(x, G, z, 'polished_deepslate' if (dx * 3 + dz) % 4 else 'chiseled_deepslate'); P(x, G + 1, z, 'smooth_quartz_slab[type=bottom,waterlogged=false]' if (dx * 3 + dz) % 4 else 'polished_deepslate_slab[type=bottom,waterlogged=false]')
for y, r, s in ((G, 1.5, 'polished_deepslate'), (G + 1, 1.1, 'deepslate_bricks'), (G + 2, 2.3, 'polished_deepslate'), (G + 3, 1.1, 'chiseled_deepslate')):
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            d = math.hypot(dx, dz)
            if d <= r: P(CX + dx, y, FZ + dz, s)
for dx in range(-3, 4):
    for dz in range(-3, 4):
        d = math.hypot(dx, dz)
        if 1.2 < d <= 2.3: P(CX + dx, G + 3, FZ + dz, 'smooth_quartz_slab[type=bottom,waterlogged=false]' if d > 1.9 else 'water[level=0]')
        if (abs(dx), abs(dz)) in ((3, 0), (0, 3)):
            for y in (G + 1, G + 2, G + 3): P(CX + dx, y, FZ + dz, 'water[level=8]')
P(CX, G + 4, FZ, 'gold_block')

# ------------------------------------------------------------------ nature
def soft(s): return s is None or s.split('[')[0] in ('short_grass', 'fern', 'poppy', 'allium', 'cornflower', 'pink_petals', 'azure_bluet', 'oxeye_daisy', 'moss_carpet')
def cherry(x, z, h, spread=5.2):
    y0 = top.get((x, z));
    if y0 is None: return
    bx, bz = R.random() * 6.28, R.random() * 6.28; px, pz = float(x), float(z); lean = .16
    for i in range(1, h + 1):
        px += math.cos(bx) * lean; pz += math.sin(bx) * lean; P(round(px), y0 + i, round(pz), 'cherry_log[axis=y]')
        if i == 1:
            for ddx, ddz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if R.random() < .6: P(round(px) + ddx, y0 + 1, round(pz) + ddz, 'cherry_wood[axis=y]')
    ends = [(px, y0 + h, pz)]
    for k in range(3):
        a = bz + k * 2.1 + R.random() * .5; l = spread * .75; q = [px, y0 + h - 1.0, pz]
        for i in range(int(l)): q[0] += math.cos(a); q[2] += math.sin(a); q[1] += .45; P(round(q[0]), round(q[1]), round(q[2]), 'cherry_log[axis=%s]' % ('x' if abs(math.cos(a)) > .7 else 'z'))
        ends.append(tuple(q))
    for ex, ey, ez in ends:
        r = spread * (.62 + R.random() * .2)
        for ax in range(int(ex - r - 1), int(ex + r + 2)):
            for ay in range(int(ey - 1), int(ey + 4)):
                for az in range(int(ez - r - 1), int(ez + r + 2)):
                    d = math.hypot((ax - ex) / r, (ay - ey - .6) / 2.4, (az - ez) / r)
                    if d < 1 - R.random() * .16 and at(ax, ay, az) is None: P(ax, ay, az, 'cherry_leaves[distance=1,persistent=true,waterlogged=false]')
        for _ in range(int(r * 3)):
            ax, az = round(ex + (R.random() - .5) * 2 * r), round(ez + (R.random() - .5) * 2 * r)
            ay = next((y for y in range(int(ey) - 2, int(ey) + 3) if (at(ax, y, az) or '').startswith('cherry_leaves')), None)
            if ay is not None and at(ax, ay - 1, az) is None: P(ax, ay - 1, az, 'cherry_leaves[distance=1,persistent=true,waterlogged=false]')
used = []
def spot(n, gap, cond):
    out = []; keys = [k for k in top if max(XA - k[0], 0, k[0] - XB) + max(ZA - k[1], 0, k[1] - ZB) >= 5 and cond(*k)]
    for _ in range(3000):
        if len(out) >= n or not keys: break
        k = keys[int(R.integers(len(keys)))]
        if any(math.hypot(k[0] - q[0], k[1] - q[1]) < gap for q in used): continue
        if any((k[0] + a, k[1] + b) not in top for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))): continue
        used.append(k); out.append(k)
    return out
clearway = lambda x, z: not (abs(x - CX) < 14 and z < ZA)
for x, z in spot(15, 9, clearway): cherry(x, z, int(R.integers(6, 10)), 4.6 + R.random() * 1.6)
for x, z in spot(12, 6, clearway):      # mossy boulders
    r = 1.4 + R.random() * 1.6; y0 = top[(x, z)]
    for ax in range(-3, 4):
        for ay in range(-1, 4):
            for az in range(-3, 4):
                if math.hypot(ax, ay * 1.25, az) < r + R.random() * .4: P(x + ax, y0 + ay, z + az, pick('mossy_cobblestone', 'cobblestone', 'andesite', 'moss_block', 'stone'))
for (x, z), y in top.items():           # flowers
    if max(XA - x, 0, x - XB, ZA - z, z - ZB) <= 0 or at(x, y + 1, z) is not None or not (at(x, y, z) or '').startswith(('grass_block', 'moss_block')): continue
    r = R.random(); f = n1[x - X0, z - Z0]
    if r < .30: P(x, y + 1, z, 'pink_petals[facing=%s,flower_amount=%d]' % (pick('north', 'east', 'south', 'west'), R.integers(1, 5)) if f > .4 else pick('short_grass', 'short_grass', 'fern', 'allium', 'azure_bluet', 'cornflower', 'oxeye_daisy'))
    elif r < .312: P(x, y + 1, z, pick('azalea', 'flowering_azalea'))
# lanterns in the grass
for x, z in spot(12, 5, clearway):
    y = top[(x, z)]
    if at(x, y + 1, z) is None or soft(at(x, y + 1, z)): P(x, y + 1, z, 'cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]'); P(x, y + 2, z, 'lantern[hanging=false,waterlogged=false]')
# waterfalls over the edge
for x, z, dx, dz in ((XB + 12, 92, 1, 0), (XA - 12, 96, -1, 0), (-2, ZB + 11, 0, 1)):
    q = [x, z]; prev = top.get((x, z), FY - 1); path = []
    while tuple(q) in top: path.append(tuple(q)); q = [q[0] + dx, q[1] + dz]
    if not path: continue
    lvl = min(top[p] for p in path)
    for p in path:
        for w in (-1, 0, 1):
            ax, az = p[0] + (w if dz else 0), p[1] + (w if dx else 0)
            for y in range(lvl, lvl + 8): A(ax, y, az)
            P(ax, lvl - 1, az, 'stone'); P(ax, lvl, az, 'water[level=0]')
            for w2 in (-2, 2):
                bx, bz = p[0] + (w2 if dz else 0), p[1] + (w2 if dx else 0)
                if (bx, bz) in top and top[(bx, bz)] < lvl + 1:
                    for y in range(top[(bx, bz)], lvl + 1): P(bx, y, bz, pick('stone', 'mossy_cobblestone'))
    for w in (-1, 0, 1):
        ax, az = q[0] + (w if dz else 0), q[1] + (w if dx else 0)
        for y in range(lvl, lvl - 34, -1): 
            if at(ax, y, az) is None: P(ax, y, az, 'water[level=8]')

# ------------------------------------------------------------------ small islands
def rock(cx, cy, cz, r, topb, deep=None, seed=0, squash=1.0):
    """floating rock with a flat round top at cy"""
    nn = fbm((2 * r + 9, 2 * r + 9), 6, 2, seed=100 + seed); deep = deep or r * 1.35; cells = []
    for dx in range(-r - 3, r + 4):
        for dz in range(-r - 3, r + 4):
            f = nn[dx + r + 4, dz + r + 4]; d = math.hypot(dx, dz) - f * .9
            if d > r: continue
            low = int(deep * (1 - (max(0, d) / r) ** 1.4) + 1.5 + f)
            for i in range(0, max(1, low) + 1):
                s = topb(dx, dz, d) if i == 0 else 'stone' if i < 3 else pick('andesite', 'tuff', 'stone') if i < deep * .6 else pick('tuff', 'deepslate[axis=y]', 'cobbled_deepslate')
                P(cx + dx, cy - i, cz + dz, s)
            if R.random() < .05:
                nl = int(R.integers(2, 7))
                for i in range(1, nl + 1): P(cx + dx, cy - low - i, cz + dz, 'cave_vines_plant[berries=true]' if i < nl else 'cave_vines[age=25,berries=true]')
            cells.append((dx, dz, d))
    return cells
SAT = {}
def grass(dx, dz, d): return 'grass_block[snowy=false]'
def ring_post(cx, cy, cz, r, n, body, light):
    for k in range(n):
        x, z = round(cx + r * math.cos(6.283 * k / n)), round(cz + r * math.sin(6.283 * k / n))
        for i in range(1, 4): P(x, cy + i, z, body)
        P(x, cy + 4, z, light)
# 1 PvP: sand arena with broken columns
c = (-66, -41, 60); SAT['pvp'] = c
rock(*c, 10, lambda dx, dz, d: 'gold_block' if d < 1 else 'smooth_sandstone' if d < 4 else 'red_sandstone' if int(d) == 5 else 'sand' if d < 8 else 'cut_sandstone', seed=1)
for k in range(8):
    x, z = round(c[0] + 8 * math.cos(k * .785)), round(c[2] + 8 * math.sin(k * .785)); h = (6, 3, 5, 2, 6, 4, 6, 2)[k]
    for i in range(1, h + 1): P(x, c[1] + i, z, 'quartz_pillar[axis=y]')
    if h > 4: P(x, c[1] + h + 1, z, 'chiseled_quartz_block')
# 2 Spleef: three snow floors
c = (-56, -36, 32); SAT['spleef'] = c
rock(*c, 9, lambda dx, dz, d: 'snow_block' if d < 8 else 'packed_ice', seed=2)
for lv, rr in ((3, 7), (7, 5)):
    for dx in range(-rr, rr + 1):
        for dz in range(-rr, rr + 1):
            d = math.hypot(dx, dz)
            if d <= rr and (R.random() > .16 or d > rr - 1): P(c[0] + dx, c[1] + lv, c[2] + dz, 'blue_ice' if d > rr - 1 else 'snow_block')
    for k in range(4):
        x, z = round(c[0] + rr * math.cos(.785 + k * 1.571)), round(c[2] + rr * math.sin(.785 + k * 1.571))
        for y in range(c[1] + 1, c[1] + lv): P(x, y, z, 'packed_ice')
# 3 TNT Run: sandstone tower with TNT
c = (-38, -43, 14); SAT['tntrun'] = c
rock(*c, 8, lambda dx, dz, d: 'gravel' if (dx + dz) % 2 else 'sandstone', seed=3)
for lv in (3, 6, 9):
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            d = math.hypot(dx, dz)
            if d < 5.4 and R.random() > .12 * lv / 3: P(c[0] + dx, c[1] + lv - 1, c[2] + dz, 'tnt[unstable=false]' if (dx * dz) % 3 == 0 else 'red_sandstone'); P(c[0] + dx, c[1] + lv, c[2] + dz, 'red_sand' if R.random() < .5 else 'sand') if False else None
for dx, dz in ((4, 4), (-4, 4), (4, -4), (-4, -4)):
    for y in range(1, 10): P(c[0] + dx * .75, c[1] + y, c[2] + dz * .75, 'cut_red_sandstone')
# 4 Parkour: rising colour steps
c = (2, -43, 14); SAT['parkour'] = c
rock(*c, 8, grass, seed=4); COL = ['red', 'orange', 'yellow', 'lime', 'light_blue', 'blue', 'purple', 'magenta']
for i in range(16):
    a = i * .62; rr = 6.2 - i * .12; x, z, y = round(c[0] + rr * math.cos(a)), round(c[2] + rr * math.sin(a)), c[1] + 1 + i
    for dx in (0, 1):
        for dz in (0, 1): P(x + dx, y, z + dz, COL[i % 8] + '_concrete')
for dx in range(-1, 2):
    for dz in range(-1, 2): P(c[0] + dx, c[1] + 18, c[2] + dz, 'gold_block')
for y in range(1, 18, 1): P(c[0], c[1] + y, c[2], 'iron_chain[axis=y,waterlogged=false]' if y > 1 else 'emerald_block')
P(c[0], c[1] + 19, c[2], 'light_weighted_pressure_plate[power=0]')
# 5 Pillars of Fortune
c = (20, -36, 32); SAT['pillars'] = c
rock(*c, 9, lambda dx, dz, d: 'obsidian' if d < 3 else 'crying_obsidian' if int(d) == 3 else 'end_stone' if d < 7 else 'end_stone_bricks', seed=5)
for k in range(8):
    x, z = round(c[0] + 6.4 * math.cos(k * .785)), round(c[2] + 6.4 * math.sin(k * .785)); h = (9, 6, 11, 7, 10, 6, 12, 8)[k]
    for i in range(1, h + 1): P(x, c[1] + i, z, 'bedrock')
    P(x, c[1] + h + 1, z, pick('chest[facing=north,type=single,waterlogged=false]', 'gold_block', 'diamond_block', 'emerald_block', 'crafting_table', 'melon'))
# 6 Murder Mystery: crooked house
c = (30, -41, 60); SAT['murder'] = c
rock(*c, 10, lambda dx, dz, d: 'podzol[snowy=false]' if (dx * 7 + dz * 3) % 5 else 'coarse_dirt', seed=6)
hx, hy, hz = c
for dx in range(-4, 5):
    for dz in range(-3, 4):
        for y in range(1, 7):
            e = abs(dx) == 4 or abs(dz) == 3; co = abs(dx) == 4 and abs(dz) == 3
            if y == 1 or y == 4: P(hx + dx, hy + y - 0, hz + dz, 'dark_oak_planks') if not e or y == 4 else P(hx + dx, hy + y, hz + dz, 'cobbled_deepslate')
            if e and y not in (1, 4): P(hx + dx, hy + y, hz + dz, 'dark_oak_log[axis=y]' if co or dx == 0 and dz else 'red_stained_glass' if (dx + dz) % 3 == 0 and y in (2, 5) else 'mushroom_stem' if False else 'gray_concrete')
for i in range(5):
    for dx in range(-5, 6):
        for s in (-1, 1):
            z = 4 - i
            if z >= 0: P(hx + dx, hy + 6 + i, hz + s * z, 'dark_oak_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]' % ('north' if s > 0 else 'south') if z else 'dark_oak_planks')
            if abs(dx) == 4 and i < 4:
                for zz in range(-3 + i, 4 - i): P(hx + dx, hy + 7 + i - 0, hz + zz, 'gray_concrete') if abs(zz) < 4 - i - 0 else None
for y in (2, 3): A(hx - 4, hy + y, hz); 
for y in range(6, 13): P(hx + 3, hy + y, hz + 2, 'bricks')
for dx, dz in ((-7, 4), (-7, -4), (6, 6), (7, -5)):
    for i in range(1, 6): P(hx + dx, hy + i, hz + dz, 'pale_oak_log[axis=y]')
    for a in range(-2, 3):
        for b in range(-2, 3):
            for y in (5, 6, 7):
                if math.hypot(a, b, (y - 6) * 1.4) < 2.4 - R.random() * .5 and at(hx + dx + a, hy + y, hz + dz + b) is None: P(hx + dx + a, hy + y, hz + dz + b, 'pale_oak_leaves[distance=1,persistent=true,waterlogged=false]')
for dx, dz in ((-6, 0), (-8, 1)): P(hx + dx, hy + 1, hz + dz, 'soul_lantern[hanging=false,waterlogged=false]')

# ------------------------------------------------------------------ the sky portal
PX, PY, PZ, PR = CX, -25, 2, 15
rock(PX, PY - PR - 3, PZ, 13, lambda dx, dz, d: 'deepslate_tiles' if (dx + dz) % 2 else 'polished_deepslate' if d < 9 else 'moss_block', deep=20, seed=7)
for dx in range(-PR - 2, PR + 3):
    for dy in range(-PR - 2, PR + 3):
        d = math.hypot(dx, dy); a = (math.degrees(math.atan2(dy, dx)) + 360) % 360; sect = a % 22.5
        for dz in range(-2, 3):
            if d < PR - 2.4:
                if dz == 0: P(PX + dx, PY + dy, PZ, 'nether_portal[axis=x]')
            elif d < PR + .5 and abs(dz) <= 1:
                s = 'gold_block' if (sect < 3 or sect > 19.5) and d > PR - 1.4 else 'crying_obsidian' if d < PR - 1.4 else 'obsidian' if (dx + dy) % 3 else 'deepslate_tiles'
                P(PX + dx, PY + dy, PZ + dz, s)
            elif d < PR + 1.6 and dz == 0: P(PX + dx, PY + dy, PZ, 'amethyst_block' if sect < 5 or sect > 17.5 else 'polished_deepslate')
            elif PR - 1.4 < d < PR + .5 and abs(dz) == 2 and (sect < 2.4 or sect > 20): P(PX + dx, PY + dy, PZ + dz, 'pearlescent_froglight[axis=z]')
for k in range(8):                    # crystal spikes around the ring
    a = math.radians(k * 45 + 22.5)
    for i in range(6): 
        for w in range(-1, 2):
            if abs(w) * 2 + i < 6: P(PX + round((PR + 1.5 + i) * math.cos(a) - w * math.sin(a)), PY + round((PR + 1.5 + i) * math.sin(a) + w * math.cos(a)), PZ, 'amethyst_block' if i < 4 else 'purple_stained_glass')
# steps up to the portal and a broken bridge towards the terrace
for i in range(6):
    for x in range(PX - 5 + i // 2, PX + 6 - i // 2): P(x, PY - PR - 2 + i, PZ + 9 - i, 'polished_deepslate_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]'); [P(x, y, PZ + 9 - i, 'deepslate_bricks') for y in range(PY - PR - 2, PY - PR - 2 + i)]
def bridge(z0, z1, y0, y1):
    for z in range(z0, z1 + 1):
        t = (z - z0) / max(1, z1 - z0); y = round(lerp(y0, y1, t)); end = min(z - z0, z1 - z)
        for x in range(CX - 3, CX + 4):
            u = abs(x - CX)
            if end < 2 and R.random() < .55 - .2 * end: continue
            P(x, y, z, 'purple_concrete' if u == 2 else 'polished_deepslate' if u == 3 else 'deepslate_tiles' if R.random() > .15 else 'cracked_deepslate_tiles')
            if R.random() < .7 and u < 3: P(x, y - 1, z, 'deepslate_bricks')
            if u == 3 and z % 4 != 0 and end >= 2: P(x, y + 1, z, 'polished_deepslate_wall[east=none,north=low,south=low,up=false,waterlogged=false,west=none]')
            if u == 3 and z % 4 == 0 and end >= 2: P(x, y + 1, z, 'chiseled_deepslate'); P(x, y + 2, z, 'lantern[hanging=false,waterlogged=false]')
bridge(45, 52, FY, FY); bridge(31, 38, FY + 1, FY + 1); bridge(17, 24, FY, FY + 0)
# loose rocks with crystals
for k in range(26):
    a = R.random() * 6.283; d = 34 + R.random() * 42; x, z = int(CX + math.cos(a) * d * 1.15), int(66 + math.sin(a) * d); y = int(-54 + R.random() * 38); r = int(R.integers(1, 4))
    if (x, z) in top or any(math.hypot(x - q[0], z - q[2]) < 15 for q in SAT.values()) or math.hypot(x - PX, z - PZ) < 21 or abs(x - CX) < 8 and z < 78: continue
    for dx in range(-r - 1, r + 2):
        for dy in range(-r * 2, r + 1):
            for dz in range(-r - 1, r + 2):
                if math.hypot(dx, dy * (.55 if dy < 0 else 1.6), dz) < r + R.random() * .5: P(x + dx, y + dy, z + dz, ('grass_block[snowy=false]' if dy == 0 else pick('stone', 'andesite', 'tuff')))
    if r > 1: P(x, y + 1, z, 'amethyst_block'); P(x, y + 2, z, 'amethyst_cluster[facing=up,waterlogged=false]')

# ------------------------------------------------------------------ write
for D in (N, OLD):                    # 1.21.9+ name
    for k in list(D):
        if D[k].split('[')[0] == 'chain': D[k] = D[k].replace('chain', 'iron_chain', 1)
N = {k: s for k, s in N.items() if k[1] >= -64}
ch = [(k, OLD.get(k), N.get(k)) for k in set(N) | set(OLD) if OLD.get(k) != N.get(k)]
ch.sort(key=lambda c: (c[0][1], c[0][0], c[0][2]))
pal = {}; pid = lambda s: pal.setdefault(s or 'air', len(pal)); body = bytearray()
for (x, y, z), o, n in ch: body += struct.pack('>hhhHH', x, y, z, pid((o or 'air').split('[')[0]), pid(n))
head = bytearray(struct.pack('>ii', len(pal), len(ch)))
for s in pal: head += struct.pack('>H', len(s)) + s.encode()
with gzip.open(argv[1], 'wb', 9) as f: f.write(bytes(head + body))
print('changed blocks', len(ch), 'palette', len(pal), 'x', min(c[0][0] for c in ch), max(c[0][0] for c in ch), 'y', min(c[0][1] for c in ch), max(c[0][1] for c in ch), 'z', min(c[0][2] for c in ch), max(c[0][2] for c in ch), 'removed', sum(1 for c in ch if c[2] is None))
print(json.dumps(SAT))
