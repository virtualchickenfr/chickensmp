from terra import *
from mat import *
RED = 'red_concrete'
class Fr:
    """local frame: front looks south for r=0, then west, north, east (clockwise)"""
    def __init__(s, x, y, z, r=0): s.x, s.y, s.z, s.r = x, y, z, r % 4
    def m(s, x, z):
        for _ in range(s.r): x, z = -z, x
        return x + s.x, z + s.z
    def st(s, q):
        if '[' not in q or not s.r: return q
        b, p = q[:-1].split('['); o = []
        for kv in p.split(','):
            k, v = kv.split('=')
            if k == 'facing' and v in CW:
                for _ in range(s.r): v = CW[v]
            if k == 'axis' and s.r % 2: v = {'x': 'z', 'z': 'x'}.get(v, v)
            if k == 'rotation': v = str((int(v) + 4 * s.r) % 16)
            o.append(f'{k}={v}')
        return f'{b}[{",".join(o)}]'
    def p(s, x, y, z, q): a, b = s.m(x, z); P(a, s.y + y, b, s.st(q))
    def pa(s, x, y, z, q):
        a, b = s.m(x, z)
        if air(a, s.y + y, b): P(a, s.y + y, b, s.st(q))
    def q(s, x, y, z): a, b = s.m(x, z); return Q(a, s.y + y, b)
    def f(s, x0, y0, z0, x1, y1, z1, q): a, b = s.m(x0, z0); c, d = s.m(x1, z1); F(a, s.y + y0, b, c, s.y + y1, d, s.st(q))
    def d(s, f):
        for _ in range(s.r): f = CW[f]
        return f
    def roof(s, x0, x1, z0, z1, y, m, kind='hip', axis='x', **k):
        a, b = s.m(x0, z0); c, d = s.m(x1, z1); ax = axis if s.r % 2 == 0 else {'x': 'z', 'z': 'x'}[axis]
        return roof(min(a, c), max(a, c), min(b, d), max(b, d), s.y + y, m, kind, ax, **k) - s.y
    def occ(s, x0, x1, z0, z1): a, b = s.m(x0, z0); c, d = s.m(x1, z1); occ(min(a, c), max(a, c), min(b, d), max(b, d))
STONE = ('cobblestone', 4, 'andesite', 4, 'stone', 3, 'mossy_cobblestone', 2, 'tuff', 2, 'stone_bricks', 2)
def ishigaki(x0, x1, z0, z1, y0, hgt, bat, top=True):
    """dry stone base with a concave slope"""
    for y in range(hgt):
        t = 1 - y / max(hgt - 1, 1); i = int(round(bat * t ** 1.7))
        a, b, c, d = x0 - i, x1 + i, z0 - i, z1 + i
        for x in range(a, b + 1):
            for z in range(c, d + 1):
                e = x in (a, b) or z in (c, d)
                if e: P(x, y0 + y, z, ('polished_andesite' if y % 4 < 2 else 'stone_bricks') if (x in (a, b, a + 1, b - 1) and z in (c, d, c + 1, d - 1)) else WALL_M)
                else: P(x, y0 + y, z, 'stone')
def toro(x, y, z, big=False):
    """stone lantern"""
    P(x, y, z, 'polished_andesite'); P(x, y + 1, z, 'andesite_wall')
    if big: P(x, y + 2, z, 'andesite_wall')
    q = y + 2 + big; P(x, q, z, 'ochre_froglight'); P(x, q + 1, z, 'stone_brick_slab[type=bottom]')
def andon(x, y, z):
    P(x, y, z, 'dark_oak_fence'); P(x, y + 1, z, 'dark_oak_fence'); P(x, y + 2, z, 'shroomlight'); P(x, y + 3, z, 'dark_oak_slab[type=bottom]')
def lan(x, y, z, ch=0, s='lantern'):
    for i in range(ch): P(x, y - i, z, 'iron_chain[axis=y]')
    P(x, y - ch, z, s + '[hanging=true]')
def lanu(x, y, z, n=7):
    """lantern directly under the next block above"""
    for q in range(y, y + n):
        if air(x, q, z) and not air(x, q + 1, z):
            u = Q(x, q + 1, z)
            if ('stairs' in u and 'half=top' in u or 'type=top' in u) and air(x, q - 1, z): P(x, q, z, 'iron_chain[axis=y]'); q -= 1
            P(x, q, z, 'lantern[hanging=true]'); return
def torii(fr, w=3, hgt=7, th=1, plaque=True, col=RED):
    for s in (-1, 1):
        for i in range(th):
            for j in range(th):
                x = s * (w + i); z = j
                fr.f(x, 0, z, x, hgt - 1, z, col); fr.p(x, 0, z, 'polished_blackstone'); 
                if th > 1: fr.p(x, 1, z, 'polished_blackstone')
        if th == 1: fr.p(s * w, 0, 0, 'polished_blackstone')
    e = w + th - 1
    for z in range(th):
        fr.f(-e - 1, hgt - 2 - th, z, e + 1, hgt - 2 - th, z, col)                       # nuki
        fr.f(-e - 1, hgt, z, e + 1, hgt, z, col)                                    # shimaki
    if plaque: fr.f(0, hgt - 1 - th, 0, 0, hgt - 1, 0, 'black_concrete'); fr.p(0, hgt - 1, th - 1, 'gold_block')
    for x in range(-e - 3, e + 4):
        for z in range(-(th > 1), th + (th > 1)):
            lift = abs(x) - e - 1
            if lift >= 2: fr.p(x, hgt + 1, z, 'polished_blackstone'); fr.p(x, hgt + 2, z, 'polished_blackstone_slab[type=bottom]') if lift == 2 else None
            elif lift == 1: fr.p(x, hgt + 1, z, 'polished_blackstone')
            else: fr.p(x, hgt + 1, z, 'polished_blackstone_slab[type=bottom]')
            if lift == 1: fr.p(x, hgt, z, 'polished_blackstone_slab[type=top]') if fr.q(x, hgt, z) == 'air' else None
def wmid(o, step, n):
    """distance to the middle of the bay"""
    k = (o - (step / 2 if n % 2 else 0)) % step; return abs(k - step / 2)
def walls(fr, x0, x1, z0, z1, y0, hgt, post='dark_oak_log[axis=y]', pan='white_concrete', beam='dark_oak_planks', step=3, win=None, winh=(1, 2), low=None, skip=(), winw=9, deep=None, shut=None, thin=1, glow=None):
    """timber frame: posts, panels, beam on top; win = window block in the middle of every bay"""
    for (ax, c, lo, hi, f) in (('x', z1, x0, x1, 'south'), ('x', z0, x0, x1, 'north'), ('z', x0, z0, z1, 'west'), ('z', x1, z0, z1, 'east')):
        n = hi - lo; mid = (lo + hi) / 2
        for i in range(lo, hi + 1):
            o = abs(i - mid); isp = i in (lo, hi) or (o - (step / 2 if n % 2 else 0)) % step == 0
            for y in range(y0, y0 + hgt):
                if (f, y) in skip: continue
                s = post if isp else beam if y == y0 + hgt - 1 else pan
                if low and y == y0 and not isp: s = low
                if win and not isp and y0 + winh[0] <= y <= y0 + winh[1] and (o + (step / 2 if n % 2 == 0 else 0)) % step <= winw / 2 - .0 + (0 if winw > 5 else -0) if False else win and not isp and y0 + winh[0] <= y <= y0 + winh[1] and wmid(o, step, n) < winw / 2: s = win
                x, z = (i, c) if ax == 'x' else (c, i); fr.p(x, y, z, s)
                if glow and s == win: o_ = 1 if c == min(z0, z1) and ax == 'x' or c == min(x0, x1) and ax == 'z' else -1; fr.p(*((i, y, c + o_) if ax == 'x' else (c + o_, y, i)), glow)
                if deep and f in deep:          # second layer in front: posts, window sills, shutters, cornice
                    o_ = -1 if c == min(z0, z1) and ax == 'x' or c == min(x0, x1) and ax == 'z' else 1; X_, Z_ = (i, c + o_) if ax == 'x' else (c + o_, i); wo = post.split('_log')[0].replace('stripped_', '') if '_log' in post else 'dark_oak'
                    if isp and (i in (lo, hi) or round(o / step) % thin == 0): fr.pa(X_, y, Z_, post)
                    elif y == y0 + hgt - 1: fr.pa(X_, y, Z_, f'{wo}_stairs[facing={OPP[f]},half=top]')
                    elif s == win and y == y0 + winh[0]: fr.pa(X_, y - 1, Z_, f'{wo}_trapdoor[facing={f},half=top,open=false]')
                    if shut and s == pan and win and y0 + winh[0] <= y <= y0 + winh[1] and wmid(o, step, n) < winw / 2 + 1: fr.pa(X_, y, Z_, f'{shut}_trapdoor[facing={f},half=bottom,open=true]')
def rail(fr, x0, x1, z0, z1, y, s='mangrove_fence', skip=None):
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            if not (skip and skip(x, z)): fr.pa(x, y, z, s)
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            if not (skip and skip(x, z)): fr.pa(x, y, z, s)

# -------------------------------------------------------------------------------- castle
LATE = []        # lanterns that wait for the roof above them
def keep(cx, cz, y, tiers, big=True):
    """stacked storeys with skirt roofs; tiers = (half width, half depth, height, overhang)"""
    fr = Fr(cx, y, cz); yy = 1
    for i, (a, b, hh_, ov) in enumerate(tiers):
        last = i == len(tiers) - 1; pan = 'white_concrete' if not last else 'black_concrete'
        F(cx - a, y + yy - 1, cz - b, cx + a, y + yy - 1, cz + b, 'dark_oak_planks')
        fr2 = Fr(cx, y + yy, cz); walls(fr2, -a, a, -b, b, 0, hh_, step=4, winw=1.5 if not last else 9, pan=pan, glow='ochre_froglight' if 0 < i and not last else None, win=('black_stained_glass_pane' if i == 0 else 'brown_stained_glass_pane') if not last else 'gold_block', winh=((3, 4) if i == 0 else (2, 3) if i == 1 else (1, 2)) if not last else (3, 3), low='dark_oak_planks' if i < 2 else None, beam='dark_oak_planks' if last else 'white_concrete', post='dark_oak_log[axis=y]' if not last else 'polished_blackstone', deep=('south', 'north', 'east', 'west') if i < 2 and not last else None, thin=2)
        # two lower rows: dark boards
        if i < 2:
            for x in range(-a, a + 1):
                for z in (-b, b):
                    if 'log' not in fr2.q(x, 1, z): fr2.p(x, 1, z, 'dark_oak_planks')
            for z in range(-b, b + 1):
                for x in (-a, a):
                    if 'log' not in fr2.q(x, 1, z): fr2.p(x, 1, z, 'dark_oak_planks')
        if last: # balcony + open view
            for x in range(-a, a + 1):
                for z in (-b, b):
                    if abs(x) < a and x % 2 == 0: fr2.f(x, 1, z, x, 2, z, 'air')
            for z in range(-b, b + 1):
                for x in (-a, a):
                    if abs(z) < b and z % 2 == 0: fr2.f(x, 1, z, x, 2, z, 'air')
            fr2.f(-a - 1, -1, -b - 1, a + 1, -1, b + 1, 'dark_oak_planks'); F(cx - a, y + yy, cz - b, cx + a, y + yy, cz + b, 'air') if False else None
            rail(fr2, -a - 1, a + 1, -b - 1, b + 1, 0, 'mangrove_fence')
            for sx in (-1, 1):
                for sz in (-1, 1): LATE.append((cx + sx * (a + 1), y + yy + 2, cz + sz * (b + 1)))
        ry = yy + hh_ - 1
        if not last:
            na, nb = tiers[i + 1][0], tiers[i + 1][1]; hole = ov + (a - na) + 1
            t = roof(cx - a - ov, cx + a + ov, cz - b - ov, cz + b + ov, y + ry - 1, COPPER, 'hip', 'x', pk='castle', hole=hole, lift=4)
            for sx in (-1, 1):
                for sz in (-1, 1): LATE.append((cx + sx * (a + ov - 1), y + yy + 2, cz + sz * (b + ov - 1)))
            # white plaster under the eaves
            for x in range(-a - ov + 1, a + ov):
                for z in range(-b - ov + 1, b + ov):
                    if (abs(x) > a or abs(z) > b): fr2.pa(x, hh_ - 2, z, 'dark_oak_slab[type=top]')
            if i in (0, 2) and (big or i == 0):
                w = (6 if i == 0 else 4) if big else 3
                for f, zz in (('south', cz + b + ov - 1), ('north', cz - b - ov + 1)): dormer(cx, zz, w, y + ry, COPPER, f, ov + (b - nb) + 1)
            if i in (1, 3) and big:
                w = 4 if i == 1 else 3
                for f, xx in (('east', cx + a + ov - 1), ('west', cx - a - ov + 1)): dormer(cz, xx, w, y + ry, COPPER, f, ov + (a - na) + 1)
                if i == 1:
                    for ox in (-6, 6): dormer(cx + ox, cz + b + ov - 1, 3, y + ry, COPPER, 'south', ov + (b - nb) + 1); dormer(cx + ox, cz - b - ov + 1, 3, y + ry, COPPER, 'north', ov + (b - nb) + 1)
            yy = t - y + 0
        else:
            t = roof(cx - a - ov, cx + a + ov, cz - b - ov, cz + b + ov, y + ry, COPPER, 'irimoya', 'x', gable=4, pk='castle', lift=4, beam='gold_block', ridge='waxed_oxidized_copper', orn='gold_block', cap='gold_block')
            for s in (-1, 1): P(cx + s * (a + ov - 4 + 1), t + 2, cz, 'gold_block'); P(cx + s * (a + ov - 3), t + 3, cz, 'lightning_rod[facing=up]')
def castle(cx, cz, y):
    ishigaki(cx - 15, cx + 15, cz - 13, cz + 13, y, 9, 5); y += 9
    F(cx - 15, y, cz - 13, cx + 15, y, cz + 13, 'polished_andesite'); fr = Fr(cx, y, cz)
    occ(cx - 21, cx + 21, cz - 19, cz + 19)
    # stairs up the front of the stone base
    for i in range(9):
        z = cz + 13 + 9 - i
        for x in range(cx - 3, cx + 4):
            for q in range(i): P(x, y - 9 + q, z, WALL_M)
            P(x, y - 9 + i, z, 'stone_brick_stairs[facing=north,half=bottom]')
            for q in range(1, 6): 
                if y - 9 + i + q <= y + 5: P(x, y - 9 + i + q, z, 'air')
        for s in (-1, 1):
            for q in range(i + 1): P(cx + s * 4, y - 9 + q, z, WALL_M)
            P(cx + s * 4, y - 9 + i + 1, z, 'polished_andesite_stairs[facing=north,half=bottom]')
    keep(cx, cz, y, [(13, 11, 7, 4), (11, 9, 6, 4), (9, 7, 5, 4), (7, 5, 5, 3), (5, 4, 5, 4)]); yy = 1
    # bays for dropping stones at the corners of the first floor
    for sx in (-1, 1):
        for sz in (-1, 1):
            for k in range(10, 14):
                for q in range(2, 5): fr.p(sx * k, q + 1, sz * 12, 'white_concrete' if k not in (10, 13) else 'dark_oak_log[axis=y]'); fr.p(sx * 14, q + 1, sz * (k - 2), 'white_concrete' if k not in (10, 13) else 'dark_oak_log[axis=y]')
                fr.p(sx * k, 2, sz * 12, 'dark_oak_stairs[facing=%s,half=top]' % ('north' if sz > 0 else 'south')); fr.p(sx * 14, 2, sz * (k - 2), 'dark_oak_stairs[facing=%s,half=top]' % ('west' if sx > 0 else 'east'))
            fr.p(sx * 11, 4, sz * 12, 'black_stained_glass_pane'); fr.p(sx * 12, 4, sz * 12, 'black_stained_glass_pane')
    # small keep in the west, joined by a gallery: the outline is no longer mirrored
    kx, kz = cx - 31, cz - 5; ishigaki(kx - 7, kx + 7, kz - 6, kz + 6, y - 9, 5, 2); F(kx - 7, y - 4, kz - 6, kx + 7, y - 4, kz + 6, 'polished_andesite'); occ(kx - 10, kx + 10, kz - 9, kz + 9)
    F(cx - 25, y - 9, cz - 9, cx - 15, y - 5, cz - 1, WALL_M); F(cx - 25, y - 4, cz - 9, cx - 15, y - 4, cz - 1, 'dark_oak_planks'); gl = Fr(cx - 20, y - 4, cz - 5); walls(gl, -6, 6, -3, 3, 1, 5, step=4, winw=1.5, win='black_stained_glass_pane', winh=(2, 3), low='dark_oak_planks', deep=('south', 'north')); gl.f(-5, 1, -2, 5, 4, 2, 'air'); gl.f(-5, 5, -2, 5, 5, 2, 'dark_oak_planks'); gl.roof(-8, 8, -6, 6, 5, COPPER, 'gable', 'x', pk='house', lift=0); lan(cx - 22, y, cz - 5); lan(cx - 18, y, cz - 5); gl.f(5, 1, -1, 6, 3, 1, 'air')
    keep(kx, kz, y - 4, [(6, 5, 6, 3), (4, 3, 5, 3)], False)
    k2 = Fr(kx, y - 4, kz); k2.f(-5, 1, -4, 5, 5, 4, 'air'); k2.f(-5, 0, -4, 5, 0, 4, 'spruce_planks'); k2.f(-5, 6, -4, 5, 6, 4, 'dark_oak_planks'); k2.f(-1, 1, 5, 1, 3, 6, 'air'); k2.f(5, 1, -1, 7, 3, 1, 'air'); lan(kx - 2, y + 1, kz); lan(kx + 2, y + 1, kz)
    for q in range(4):
        for x in range(-1, 2): P(kx + x, y - 5 - q, kz + 7 + q, 'stone_brick_stairs[facing=north,half=bottom]'); [P(kx + x, y - 5 - q - k - 1, kz + 7 + q, WALL_M) for k in range(5) if y - 6 - q - k >= y - 9]; [P(kx + x, y - 4 - q + k, kz + 7 + q, 'air') for k in range(3)]
    for x, st in ((-4, 'barrel[facing=up]'), (-3, 'barrel[facing=south]'), (3, 'bookshelf'), (4, 'bookshelf')): k2.p(x, 1, -4, st); k2.p(x, 2, -4, st)
    for q in LATE: lanu(*q)
    # great hall on the ground floor
    g = Fr(cx, y + 1, cz); g.f(-12, 0, -10, 12, 4, 10, 'air'); g.f(-12, -1, -10, 12, -1, 10, 'spruce_planks')
    for x in range(-12, 13):
        for z in range(-10, 11):
            if abs(x) <= 2: g.p(x, -1, z, 'red_wool' if abs(x) < 2 else 'gold_block')
            elif (x % 4 == 0) or (z % 4 == 2): g.p(x, -1, z, 'dark_oak_planks')
    for x in (-8, -4, 4, 8):
        for z in (-6, 0, 6): g.f(x, 0, z, x, 4, z, 'dark_oak_log[axis=y]'); lan(cx + x + (1 if x < 0 else -1), y + 4 + 1, cz + z, 1)
    for s in (-1, 1):
        for zz, kind_ in ((-3, 0), (3, 1)):          # side bays: mats with a table, screens and barrels
            for x in range(6, 12):
                for z in range(-2, 3): g.p(s * x, -1, zz + z, 'dark_oak_planks' if x in (6, 11) or abs(z) == 2 else 'bamboo_mosaic')
            if kind_: g.f(s * 8, 0, zz, s * 9, 0, zz, 'spruce_slab[type=top]'); g.p(s * 8, 1, zz, 'candle[candles=3,lit=true]'); g.p(s * 9, 1, zz, 'potted_cherry_sapling'); [g.p(s * x, 0, zz + b, 'red_carpet') for x in (8, 9) for b in (-1, 1)]
            else: g.p(s * 8, 0, zz, 'cartography_table'); g.p(s * 9, 0, zz, 'lectern[facing=%s]' % ('west' if s > 0 else 'east')); g.p(s * 10, 0, zz + 1, 'bookshelf'); g.p(s * 10, 1, zz + 1, 'lantern[hanging=false]')
        for z in (-8, -7, 7, 8): g.f(s * 12, 0, z, s * 12, 1 if z % 2 else 2, z, 'barrel[facing=up]')
        for z in (-3, 3): g.f(s * 12, 0, z - 1, s * 12, 0, z + 1, 'dark_oak_planks'); g.p(s * 12, 1, z, 'decorated_pot[facing=%s]' % ('west' if s > 0 else 'east'))
        for k in (5, 6, 7): g.f(s * k, 0, -10, s * k, 2, -10, 'white_terracotta' if k != 6 else 'cherry_planks'); g.p(s * k, 3, -10, 'dark_oak_slab[type=bottom]')
        g.p(s * 5, 0, -8, 'polished_blackstone'); g.p(s * 5, 1, -8, 'decorated_pot[facing=south]')
    g.f(-3, 0, -10, 3, 1, -8, 'polished_blackstone'); g.f(-3, 0, -7, 3, 0, -7, 'polished_blackstone_stairs[facing=north,half=bottom]'); g.f(-3, 2, -10, 3, 4, -10, 'gold_block'); [g.f(k, 2, -10, k, 4, -10, 'dark_oak_log[axis=y]') for k in (-3, 3)]; g.f(-2, 2, -10, 2, 2, -10, 'cherry_planks'); [g.p(k, q, -10, 'pink_concrete') for k, q in ((-1, 3), (1, 3), (0, 4), (0, 3))]; [g.p(k, 2, -9, 'candle[candles=4,lit=true]') for k in (-2, 2)]; g.p(0, 2, -9, 'dark_oak_stairs[facing=north,half=bottom]')
    g.f(-12, 5, -10, 12, 5, 10, 'spruce_planks')
    for x in range(-12, 13, 4): g.f(x, 5, -10, x, 5, 10, 'dark_oak_planks'); [g.pa(x, 4, z, 'dark_oak_log[axis=z]') for z in range(-10, 11)]
    for z in (-6, 0, 6): [g.pa(x, 4, z, 'dark_oak_log[axis=x]') for x in range(-12, 13)]
    for x in (-10, -6, 0, 6, 10):
        for z in (-8, -3, 3, 8): g.pa(x, 3, z, 'light[level=13]')
    # door
    g.f(-2, 0, 11, 2, 3, 13, 'air'); g.f(-3, 0, 11, -3, 4, 11, 'dark_oak_log[axis=y]'); g.f(3, 0, 11, 3, 4, 11, 'dark_oak_log[axis=y]'); g.f(-2, 4, 11, 2, 4, 11, 'gold_block')
    for s in (-1, 1): lan(cx + s * 3, y + 5, cz + 12, 1)

# -------------------------------------------------------------------------------- pagoda
def pagoda(cx, cz, y):
    F(cx - 10, y, cz - 10, cx + 10, y, cz + 10, 'polished_andesite'); ishigaki(cx - 8, cx + 8, cz - 8, cz + 8, y + 1, 2, 1); occ(cx - 12, cx + 12, cz - 12, cz + 12)
    for s, d in ((1, 'north'), (-1, 'south')):
        for i in range(3):
            for x in range(-2, 3): P(cx + x, y + 1 + i if i < 2 else y + 2, cz + s * (10 - i), f'stone_brick_stairs[facing={d},half=bottom]' if i < 2 else 'polished_andesite'); 
            if i == 1: [P(cx + x, y + 1, cz + s * 9, 'stone_bricks') for x in range(-2, 3)]
    yy = y + 3; S = [6, 5, 5, 4, 4]
    for i, s in enumerate(S):
        hh_ = 5 if i == 0 else 4; F(cx - s, yy - 1, cz - s, cx + s, yy - 1, cz + s, 'dark_oak_planks'); fr = Fr(cx, yy, cz)
        walls(fr, -s, s, -s, s, 0, hh_, post='stripped_mangrove_log[axis=y]', beam=RED, step=s if s < 6 else 3, pan='white_concrete', win='mangrove_fence' if i else 'mangrove_trapdoor[facing=south,open=true]' if False else 'white_stained_glass_pane', winh=(1, 1) if i else (1, 2), glow='ochre_froglight' if i else None)
        if i == 0:
            for r in range(4): f = Fr(cx, yy, cz, r); f.f(-1, 0, s, 1, 2, s, 'air')
            fr.f(-s + 1, 0, -s + 1, s - 1, hh_ - 1, s - 1, 'air'); fr.f(-s + 1, -1, -s + 1, s - 1, -1, s - 1, 'spruce_planks'); fr.f(-1, -1, -s, 1, -1, s, 'red_wool'); fr.f(-s, -1, -1, s, -1, 1, 'red_wool')
            fr.f(-1, 0, -1, 1, 0, 1, 'polished_blackstone'); fr.p(0, 1, 0, 'gold_block'); fr.p(0, 2, 0, 'bell[facing=south,attachment=floor]'); [fr.p(a_, 1, b_, 'candle[candles=4,lit=true]') for a_ in (-1, 1) for b_ in (-1, 1)]
            [fr.pa(a_, 3, b_, 'light[level=13]') for a_ in (-3, 0, 3) for b_ in (-4, 4)]
            for a_ in (-1, 1):
                for b_ in (-1, 1): fr.f(a_ * 4, 0, b_ * 5, a_ * 5, 1, b_ * 5, 'bookshelf'); fr.p(a_ * 5, 0, b_ * 4, 'barrel[facing=up]'); fr.p(a_ * 5, 1, b_ * 4, 'potted_cherry_sapling'); fr.f(a_ * 3, 0, b_ * 3, a_ * 3, 4, b_ * 3, 'stripped_mangrove_log[axis=y]'); fr.p(a_ * 3, 3, b_ * 2, 'lantern[hanging=true]') if fr.q(a_ * 3, 4, b_ * 2) != 'air' else None
        else: rail(fr, -s - 1, s + 1, -s - 1, s + 1, 0, 'mangrove_fence')
        ov = 4; last = i == 4
        # brackets
        for r in range(4):
            f = Fr(cx, yy, cz, r)
            for x in range(-s, s + 1): f.pa(x, hh_ - 1, s + 1, 'mangrove_stairs[facing=north,half=top]' if x % 2 == 0 else 'dark_oak_slab[type=top]')
        if not last:
            t = roof(cx - s - ov, cx + s + ov, cz - s - ov, cz + s + ov, yy + hh_ - 1, TILE, 'hip', 'x', pk='flat', hole=ov + 1 + (s - S[i + 1]), lift=3)
        else: t = roof(cx - s - ov, cx + s + ov, cz - s - ov, cz + s + ov, yy + hh_ - 1, TILE, 'hip', 'x', pk='temple', lift=3)
        for a in (-1, 1):
            for b in (-1, 1): 
                q = yy + hh_
                while Q(cx + a * (s + ov), q, cz + b * (s + ov)) == 'air' and q < yy + hh_ + 4: q += 1
                PA(cx + a * (s + ov), q - 1, cz + b * (s + ov), 'lantern[hanging=true]')
        yy = t + 1
    yy = t + 1; P(cx, yy, cz, 'gold_block')
    for i in range(1, 9): P(cx, yy + i, cz, 'gold_block' if i in (1, 8) else 'polished_blackstone_wall' if i % 2 else 'waxed_copper_block' if False else 'gold_block')
    P(cx, yy + 9, cz, 'lightning_rod[facing=up]')
    return yy + 9


# -------------------------------------------------------------------------------- display boards: black panel in the blocks, text = fixed holograms 0.04 in front of it
SIGNS, NPCS = [], []; PANEL = 'black_concrete'; YAW = {0: 0, 1: 90, 2: 180, 3: -90}
def text(name, fr, x, y, z, lines, scale=1., every=-1, shadow=False):
    """fixed text on the front face of the block row z (y = lower edge of the text)"""
    a, b = fr.m(x, z + .54); SIGNS.append(dict(name=name, x=round(a + .5, 3), y=round(fr.y + y + 64, 3), z=round(b + .5, 3), yaw=YAW[fr.r], lines=[lines] if isinstance(lines, str) else lines, scale=scale, every=every, shadow=shadow))
def npc(name, fr, x, y, z, **k):
    a, b = fr.m(x, z); NPCS.append(dict(name=name, x=a + .5, y=fr.y + y + 64, z=b + .5, yaw=YAW[fr.r], **k))
def label(name, fr, x, y, z, title, sub=None, s=3.2, s2=1.15, h_=2, every=-1):
    """title and one small line, centred in a panel of h_ blocks that starts at y"""
    hh = .25 * s + (.25 * s2 + .12 if sub else 0); y0 = y + (h_ - hh) / 2 + (.02 if sub else .03 * s)
    if sub: text(name + '_sub', fr, x, y0, z, sub, s2, every)
    text(name, fr, x, y0 + (.25 * s2 + .12 if sub else 0), z, title, s, every)
def board(x, z, r, w, y0, y1, div=(), head=False, y=0, post='dark_oak_log[axis=y]', over=3):
    """free standing notice board (kosatsu): panel -w..w, y0..y1 set back behind posts, tiled roof with lifted ends, garden wall as its back; div = divider columns"""
    fr = Fr(x, y, z, r); fr.occ(-w - 4, w + 4, -5, 5); B = 'polished_blackstone_bricks'
    for a in range(-w - 2, w + 3):
        for b in range(-2, 2):
            if fr.q(a, 0, b).split('[')[0] in ('grass_block', 'dirt', 'moss_block', 'air', 'short_grass'): fr.p(a, 0, b, 'polished_andesite')
            for q in range(1, y1 + 6): fr.p(a, q, b, 'air')
    fr.f(-w - 1, 1, -1, w + 1, 1, 0, 'polished_andesite'); fr.f(-w - 1, 1, 1, w + 1, 1, 1, 'polished_andesite_slab[type=bottom]')
    if y0 > 2: fr.f(-w, 2, 0, w, y0 - 1, 0, 'dark_oak_planks')
    fr.f(-w, y0, 0, w, y1, 0, PANEL)
    # back: white plaster between posts
    for a in range(-w - 1, w + 2):
        po = abs(a) == w + 1 or a % 4 == 0
        for q in range(2, y1 + 1): fr.p(a, q, -1, post if po else 'dark_oak_planks' if q in (2, y1) else 'white_concrete')
        if po: fr.f(a, 1, -2, a, y1, -2, post); fr.p(a, 1, -2, 'polished_andesite')
        else: fr.p(a, y1, -2, 'dark_oak_stairs[facing=south,half=top]')
    for d in div: fr.f(d, 2, 0, d, y1 - (1 if head else 0), 0, post)
    for s in (-1, 1): fr.f(s * (w + 1), 1, 0, s * (w + 1), y1 + 1, 0, post); fr.f(s * (w + 1), 1, 1, s * (w + 1), y1, 1, post); fr.p(s * (w + 1), 1, 1, 'polished_andesite'); fr.p(s * (w + 1), 1, 0, 'polished_andesite')
    fr.f(-w - 1, y1 + 1, -1, w + 1, y1 + 1, 0, 'dark_oak_planks')
    for a in range(-w, w + 1): fr.p(a, y1 + 1, 1, 'dark_oak_stairs[facing=north,half=top]')
    W2 = w + over
    for a in range(-W2, W2 + 1):
        e = W2 - abs(a); q = 1 if e == 0 else 0; m = TILE.rim if e < 2 else TILE; y_ = y1 + 2 + q
        fr.p(a, y_ - 1 if not q else y_, 2, f'{TILE.rim.slab}[type=%s]' % ('top' if not q else 'bottom')); fr.p(a, y_, 1, f'{m.stairs}[facing=north,half=bottom]'); fr.p(a, y_, 0, m.full); fr.p(a, y_, -1, m.full); fr.p(a, y_, -2, f'{m.stairs}[facing=south,half=bottom]'); fr.p(a, y_ - 1 if not q else y_, -3, f'{TILE.rim.slab}[type=%s]' % ('top' if not q else 'bottom'))
        for b in (0, -1): fr.p(a, y_ + 1, b, 'polished_andesite_slab[type=bottom]' if e > 1 else 'polished_andesite')
    for s in (-1, 1): fr.p(s * (w + 2), y1 + 1, 1, 'dark_oak_planks'); fr.p(s * (w + 2), y1, 1, 'lantern[hanging=true]')
    return fr
def plate(fr, w, y0, y1, z=0, back=True):
    """sign plate between the beams of a torii"""
    fr.f(-w, y0, z, w, y1, z, PANEL)
# -------------------------------------------------------------------------------- town houses, stalls, gates, walls
# goods on the back wall of a shop: three rows of nine, top row first; six things on the two counters
LEG = {'.': 'air', 'b': 'barrel[facing=south]', 'B': 'barrel[facing=up]', 'h': 'hay_block[axis=y]', 'p': 'pumpkin', 'j': 'jack_o_lantern[facing=south]', 'm': 'melon', 'k': 'bookshelf', 'c': 'chest[facing=south]', 'v': 'decorated_pot[facing=south]', 'T': 'target', 't': 'cartography_table', 'w': 'loom[facing=south]', 'l': 'lantern[hanging=false]',
       'x': 'chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]', 'n': 'red_nether_bricks', 's': 'skeleton_skull[rotation=0]', 'S': 'wither_skeleton_skull[rotation=0]', 'a': 'anvil[facing=east]', 'N': 'tnt', 'G': 'gold_block', 'E': 'emerald_block', 'D': 'diamond_block', 'L': 'lapis_block', 'A': 'amethyst_block', 'C': 'waxed_copper_block', 'q': 'quartz_pillar[axis=y]', 'o': 'sea_lantern', 'K': 'black_concrete', 'g': 'lime_concrete', 'r': 'red_concrete',
       '1': 'red_wool', '2': 'yellow_wool', '3': 'light_blue_wool', '4': 'lime_wool', '5': 'magenta_wool', '0': 'white_wool', 'P': 'spruce_planks', 'F': 'potted_cherry_sapling', 'f': 'potted_azalea_bush', 'y': 'potted_bamboo', 'd': 'potted_red_tulip', 'e': 'ender_chest[facing=south]', 'u': 'cake[bites=0]', 'i': 'candle[candles=3,lit=true]', 'H': 'bell[facing=south,attachment=floor]', 'I': 'brewing_stand', 'R': 'red_nether_brick_wall', 'J': 'lectern[facing=south]'}
GOODS = {'shop': (('b.p.l.m.b', 'hhmpbpmhh', 'bhhbBbhhb'), 'fpl.mF'), 'orders': (('kk.k.k.kk', 'xkxkxkxkx', 'kttktkttk'), 'yJl.Hk'), 'quests': (('kF.TTT.Fk', 'xkkTrTkkx', 'ktkTTTktk'), 'Jyl.tf'), 'killeffects': (('n.s.S.s.n', 'nNaNaNaNn', 'nnnnnnnnn'), 's.l.Na'),
         'ah': (('v.G.E.G.v', 'cGcGeGcGc', 'bbbGGGbbb'), 'vcl.Hv'), 'daily': (('1.2.3.4.5', '101202303', '040505101'), 'ui1.4u'), 'store': (('L.D.E.A.C', 'q.q.q.q.q', 'oqoqoqoqo'), 'DEo.AG'), 'stocks': (('KKKKKKKgK', 'KKgKrKggK', 'grgrgrggK'), 'Gkl.kD')}
def vent(fr, zc, y, m):
    """small raised smoke roof on the ridge"""
    fr.f(-2, y, zc - 1, 2, y + 1, zc + 1, 'spruce_planks')
    for x in (-1, 0, 1): fr.p(x, y + 1, zc + 1, 'spruce_fence'); fr.p(x, y + 1, zc - 1, 'spruce_fence')
    fr.roof(-3, 3, zc - 2, zc + 2, y + 1, m, 'gable', 'x', pk='house', lift=0)
def house(x, y, z, r, w=5, d=9, floors=2, cloth='blue', roofm=TILE, kind=0, shop=True, theme=None):
    """machiya: front at local z=0 looking to +z; half width w; body behind the front"""
    fr = Fr(x, y, z, r); fr.occ(-w - 1, w + 1, -d - 1, 2); base = 'spruce' if kind == 1 else 'dark_oak'
    fr.f(-w, 0, -d, w, 0, 0, 'polished_andesite'); fr.f(-w + 1, 0, -d + 1, w - 1, 0, -1, 'spruce_planks')
    hgt = 6 if shop else 5; wood = (f'{base}_log[axis=y]', f'{base}_planks'); st_ = max(2, w // 2 + 1) if w % 2 else 3
    walls(fr, -w, w, -d, 0, 1, hgt, post=wood[0], beam=wood[1], step=st_, win='white_stained_glass_pane', winh=(2, 3), low=wood[1], winw=3 if w % 2 else 9, deep=('north', 'east', 'west'))
    for s in (-1, 1): fr.f(s * w, 1, 1, s * w, hgt - 1, 1, wood[0]); fr.p(s * w, 1, 1, 'polished_andesite')
    for z_ in range(-d, 1):          # stone foot, one step wider than the wall
        for s in (-1, 1): fr.pa(s * (w + 1), 1, z_, 'stone_brick_stairs[facing=%s,half=bottom]' % ('west' if s > 0 else 'east')) if not fr.q(s * (w + 1), 1, z_).endswith('axis=y]') else None
    fr.f(-w + 1, 1, -d + 1, w - 1, hgt, -1, 'air')
    if shop:
        fr.f(-w + 1, 1, 0, w - 1, 3, 0, 'air'); fr.f(-w + 1, 4, 0, w - 1, 5, 0, PANEL); fr.f(-w + 1, 4, -1, w - 1, 5, -1, wood[1])
        for x_ in range(-w + 1, w): fr.p(x_, hgt, 1, f'{base}_stairs[facing=north,half=top]') if floors == 1 else None
        # floor with a border, back wall with the goods, two counters, the middle stays open for the shopkeeper
        fr.f(-w + 1, 0, -3, w - 1, 0, 0, 'dark_oak_planks'); fr.f(-w + 2, 0, -2, w - 2, 0, 0, 'birch_planks'); fr.f(-1, 0, -2, 1, 0, 0, f'{cloth}_wool')
        fr.f(-w + 1, 1, -5, w - 1, hgt - 1, -5, 'spruce_planks'); fr.f(-w + 1, 4, -4, w - 1, 4, -4, wood[1]); fr.f(-w + 1, 5, -4, w - 1, 5, -4, 'spruce_planks'); G_ = GOODS[theme or 'shop']
        for q, row in enumerate(G_[0]):
            for k, ch in enumerate(row): fr.p(k - 4, 3 - q, -4, LEG[ch])
        for k, ch in zip((-4, -3, -2, 2, 3, 4), G_[1]):
            fr.p(k, 1, 0, f'stripped_{base}_log[axis=x]'); fr.p(k, 2, 0, LEG[ch])
        for s in (-1, 1): fr.p(s * (w - 1), 1, -1, f'stripped_{base}_log[axis=z]'); fr.p(s * w, 5, 2, f'{cloth}_wall_banner[facing=south]') if False else fr.pa(s * w, 5, 2, f'{cloth}_wall_banner[facing=south]')
        for k in (-3, 0, 3): fr.p(k, 5, -2, 'lantern[hanging=true]') if fr.q(k, hgt, -2) != 'air' else None
        fr.f(-w + 1, hgt, -4, w - 1, hgt, -1, wood[1]); [fr.p(k, 5, -2, 'lantern[hanging=true]') for k in (-3, 0, 3)]
        # storage behind the wall
        for x_ in range(-w + 1, w): fr.p(x_, 1, -d + 1, 'barrel[facing=south]' if x_ % 2 else 'barrel[facing=up]')
        fr.pa(0, hgt, -d + 2, wood[1]); fr.pa(0, hgt - 1, -d + 2, 'lantern[hanging=true]')
    else:
        fr.f(-1, 1, 0, 1, 3, 0, 'air'); fr.f(-1, 4, 0, 1, 4, 0, f'{cloth}_wool'); lan(fr.m(0, -d // 2)[0], fr.y + hgt, fr.m(0, -d // 2)[1], 1)
        fr.f(-w + 1, 1, -d + 1, -w + 2, 1, -d + 3, 'birch_slab[type=bottom]'); fr.p(w - 1, 1, -d + 1, 'barrel[facing=up]'); fr.p(w - 1, 2, -d + 1, 'potted_bamboo'); fr.p(w - 2, 1, -d + 1, 'bookshelf'); fr.p(0, 1, -d // 2, 'spruce_slab[type=top]')
    if floors == 2:
        # pent roof over the shop front, then the upper floor set back by two
        rm = roofm.rim or roofm
        for x_ in range(-w - 1, w + 2):
            e = abs(x_) == w + 1; q_ = rm if e else roofm
            fr.p(x_, hgt, 3, f'{rm.slab}[type=top]'); fr.p(x_, hgt + 1, 2, f'{q_.slab}[type=bottom]'); fr.p(x_, hgt + 1, 1, f'{q_.stairs}[facing=north,half=bottom]'); fr.p(x_, hgt + 1, 0, q_.full); fr.p(x_, hgt + 2, 0, f'{q_.slab}[type=bottom]'); fr.pa(x_, hgt + 2, -1, f'{q_.stairs}[facing=north,half=bottom]')
        for s in (-1, 1): fr.p(s * w, hgt, 1, wood[0]); fr.p(s * w, hgt, 2, f'{base}_stairs[facing=north,half=top]')
        fr.f(-w, hgt + 1, -d, w, hgt + 1, -2, wood[1]); u = 4
        walls(fr, -w, w, -d, -2, hgt + 2, u, post=wood[0], beam=wood[1], step=st_, win=f'{base}_fence', winh=(1, 2), winw=3, deep=('south', 'north', 'east', 'west'))
        for x_ in range(-w + 1, w): fr.f(x_, hgt + 3, -3, x_, hgt + 4, -3, 'white_stained_glass') if 'fence' in fr.q(x_, hgt + 3, -2) else None
        top = fr.roof(-w - 2, w + 2, -d - 2, 0, hgt + u + 1, roofm, 'gable', 'x', pk='house', lift=0, orn=roofm.slab + '[type=bottom]')
        gab(fr, -w, w, -d, -2, hgt + u + 2, wood[1]); vent(fr, (-d - 2) // 2, top, roofm) if kind == 0 else None
    else:
        top = fr.roof(-w - 2, w + 2, -d - 2, 2, hgt, roofm, 'gable' if kind != 2 else 'irimoya', 'x', pk='house', lift=0 if kind != 2 else 2, gable=3, orn=roofm.slab + '[type=bottom]')
        if kind != 2: gab(fr, -w, w, -d, 0, hgt + 1, wood[1]); vent(fr, -d // 2, top, roofm)
    for s in (-1, 1): lan(fr.m(s * (w + 1), 2)[0], fr.y + hgt - 1, fr.m(s * (w + 1), 2)[1]) if fr.q(s * (w + 1), hgt, 2) != 'air' else None
    return fr
def gab(fr, x0, x1, z0, z1, y, beam, wall='white_concrete'):
    """fill the gable triangles under a finished roof"""
    for x in (x0, x1):
        for z in range(z0, z1 + 1):
            q = y; col = []
            while fr.q(x, q, z) == 'air' and q < y + 14: col.append(q); q += 1
            if q < y + 14:
                for v in col: fr.p(x, v, z, beam if z == (z0 + z1) // 2 or v == y else wall)
def stall(x, y, z, r, cloth='red'):
    """yatai: small food stall"""
    fr = Fr(x, y, z, r); fr.occ(-3, 3, -2, 2)
    for a in (-2, 2):
        for b in (-1, 1): fr.f(a, 1, b, a, 3, b, 'spruce_fence')
    fr.f(-2, 1, 1, 2, 1, 1, 'spruce_slab[type=top]'); fr.f(-1, 1, -1, 1, 1, -1, 'barrel[facing=up]')
    for a in range(-3, 4):
        c = f'{cloth}_wool' if a % 2 else 'white_wool'
        fr.p(a, 4, 0, c); fr.p(a, 4, -1, c); fr.p(a, 4, 1, c); fr.p(a, 3, 2, f'{cloth}_carpet' if False else c) if a % 2 == 0 else None
    fr.p(0, 3, 0, 'lantern[hanging=true]')
def gate(cx, cz, r, y=0):
    """romon: two storey gate; passage along local z"""
    fr = Fr(cx, y, cz, r); fr.occ(-12, 12, -8, 8); fr.f(-9, 0, -5, 9, 0, 5, 'polished_andesite')
    for s in (-1, 1):
        for zz in (-3, 0, 3):
            for xx in (4, 8): fr.f(s * xx, 1, zz, s * xx, 7, zz, RED); fr.p(s * xx, 1, zz, 'polished_blackstone')
        fr.f(s * 4, 1, -2, s * 4, 5, 2, 'white_concrete'); fr.f(s * 4, 1, 0, s * 4, 6, 0, RED); fr.f(s * 5, 1, 0, s * 7, 6, 0, 'white_concrete'); fr.f(s * 5, 4, 0, s * 7, 4, 0, RED)
        # guardian lanterns in the side bays
        for zz in (-2, 2): fr.p(s * 6, 1, zz, 'polished_andesite'); fr.p(s * 6, 2, zz, 'andesite_wall'); fr.p(s * 6, 3, zz, 'ochre_froglight'); fr.p(s * 6, 4, zz, 'polished_blackstone_slab[type=bottom]')
        for zz in (-3, 3): fr.f(s * 5, 1, zz, s * 7, 1, zz, 'mangrove_fence')
    fr.f(-9, 7, -4, 9, 7, 4, RED); fr.f(-10, 8, -5, 10, 8, 5, 'dark_oak_planks'); rail(fr, -10, 10, -5, 5, 9)
    fr.f(-3, 6, -3, 3, 6, -3, RED); fr.f(-3, 6, 3, 3, 6, 3, RED); fr.f(-4, 7, 5, 4, 8, 5, PANEL); fr.f(-4, 7, -5, 4, 8, -5, PANEL)
    walls(fr, -8, 8, -3, 3, 9, 5, post=RED, beam=RED, step=4, win='white_stained_glass_pane', winh=(1, 2))
    for q in range(-9, 10):
        for zz in (-4, 4): fr.pa(q, 13, zz, 'dark_oak_stairs[facing=%s,half=top]' % ('north' if zz > 0 else 'south'))
    fr.roof(-12, 12, -7, 7, 13, TILE, 'irimoya', 'x', gable=4, pk='temple', lift=4, ridge='deepslate_tiles', orn='polished_deepslate', cap='deepslate_tile_wall')
    for s in (-1, 1):
        for zz in (-4, 4): lan(*[fr.m(s * 2, zz)[0], fr.y + 6 + 1, fr.m(s * 2, zz)[1]], 1) if False else None
        lan(fr.m(s * 2, 0)[0], fr.y + 6, fr.m(s * 2, 0)[1], 1)
        fr.f(s * 9, 1, 0, s * 9, 7, 0, 'white_concrete')
def bigwall():
    """wall around the safe zone, ±92"""
    W_ = WALL
    for t in range(-W_, W_ + 1):
        for (x, z, ax, o) in ((t, -W_, 'x', 1), (t, W_, 'x', 1), (-W_, t, 'z', 1), (W_, t, 'z', 1)):
            g = 14 if ax == 'z' else 0
            if (ax == 'z' or z > 0) and abs(t - g) <= 8: continue
            wl = wet(x, z); y0 = min(h(x + a, z + b) for a in (-1, 0, 1) for b in (-1, 0, 1)) if not wl else -1
            if wl:
                for y in range(-4, 2): P(x, y, z, 'iron_bars[waterlogged=true]' if y <= -1 else 'iron_bars')
                y0 = 1
            y1 = 3
            for y in range(y0 - (0 if wl else 1), y1 + 1):
                if not (wl and y < 2): P(x, y, z, WALL_M)
            if not wl:
                for s in (-1, 1):
                    a, b = (0, s) if ax == 'x' else (s, 0)
                    if not wet(x + a, z + b):
                        for y in range(h(x + a, z + b), 2): P(x + a, y, z + b, WALL_M)
                        P(x + a, 2, z + b, 'stone_brick_stairs[facing=%s,half=bottom]' % ({(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]))
            po = t % 8 == 0; hole = t % 8 == 4
            for y in range(4, 8): P(x, y, z, 'dark_oak_log[axis=y]' if po else 'dark_oak_planks' if y == 7 else 'white_concrete')
            if hole: P(x, 5, z, 'black_stained_glass_pane')
            for s in (-1, 1):
                a, b = (0, s) if ax == 'x' else (s, 0); f = {(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]
                P(x + a, 8, z + b, f'deepslate_tile_stairs[facing={f},half=bottom]'); P(x + 2 * a, 7, z + 2 * b, 'deepslate_tile_slab[type=top]')
            P(x, 8, z, 'polished_andesite'); P(x, 9, z, 'polished_andesite_slab[type=bottom]')
            for s in (-1, 1):
                a, b = (0, s) if ax == 'x' else (s, 0); f = {(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]
                if wet(x + a, z + b): continue
                if po:
                    F(x + a, 3, z + b, x + a, 7, z + b, 'dark_oak_log[axis=y]'); P(x + a, 2, z + b, 'polished_andesite'); g_ = h(x + 2 * a, z + 2 * b)
                    for y in range(g_, 1): P(x + 2 * a, y, z + 2 * b, WALL_M)
                    P(x + 2 * a, 1, z + 2 * b, f'stone_brick_stairs[facing={f},half=bottom]')
                else: P(x + a, 7, z + b, f'dark_oak_stairs[facing={f},half=top]'); P(x + a, 3, z + b, 'dark_oak_slab[type=bottom]')
    for x, z in ((-48, 92), (48, 92), (-52, -92), (52, -92), (-92, -44), (92, -40), (92, 58)): turret(x, z)
    for a in (-1, 1): occ(a * W_ - 3, a * W_ + 3, -W_ - 3, W_ + 3); occ(-W_ - 3, W_ + 3, a * W_ - 3, a * W_ + 3)
def turret(cx, cz):
    """small watch tower in the middle of a wall"""
    ishigaki(cx - 4, cx + 4, cz - 4, cz + 4, -2, 9, 2); occ(cx - 7, cx + 7, cz - 7, cz + 7); F(cx - 4, 6, cz - 4, cx + 4, 6, cz + 4, 'polished_andesite'); fr = Fr(cx, 7, cz)
    walls(fr, -3, 3, -3, 3, 0, 5, step=3, win='black_stained_glass_pane', winh=(2, 3), winw=2, low='dark_oak_planks', deep=('south', 'north', 'east', 'west'))
    roof(cx - 6, cx + 6, cz - 6, cz + 6, 11, TILE, 'irimoya', 'x' if abs(cz) > abs(cx) else 'z', gable=4, pk='castle', lift=3, orn='polished_deepslate')
def hedge(x0, z0, x1, z1, y=None, gap=.42, tall=2):
    """loose row of azalea bushes along a line, broken by gaps"""
    n = max(abs(x1 - x0), abs(z1 - z0)); s = R.integers(1000)
    for i in range(n + 1):
        x, z = round(x0 + (x1 - x0) * i / max(n, 1)), round(z0 + (z1 - z0) * i / max(n, 1)); k = .5 + .5 * math.sin(i * .9 + s) * math.sin(i * .37 + s * 2)
        if k < gap: continue
        g = h(x, z) + 1 if y is None else y
        for q in range(1 + int(k > .72) * (tall - 1)):
            if air(x, g + q, z) and Q(x, g - 1, z) not in ('air',) and not Q(x, g - 1, z).startswith('water'): P(x, g + q, z, ('flowering_azalea_leaves' if (i + q) % 4 == 0 else 'azalea_leaves') + '[distance=1,persistent=true,waterlogged=false]')
def planter(cx, cz, tree):
    """raised bed with a small tree and benches on all sides"""
    occ(cx - 3, cx + 3, cz - 3, cz + 3)
    for x in range(-2, 3):
        for z in range(-2, 3):
            e = max(abs(x), abs(z)) == 2; c = abs(x) == 2 and abs(z) == 2
            P(cx + x, 1, cz + z, 'chiseled_stone_bricks' if c else 'polished_andesite' if e else 'moss_block')
            if c: P(cx + x, 2, cz + z, 'polished_andesite_slab[type=bottom]')
            elif not e and (x or z): P(cx + x, 2, cz + z, pick('pink_petals[facing=north,flower_amount=4]', 'fern', 'azalea', 'white_tulip', 'pink_petals[facing=south,flower_amount=3]'))
    for d, (a, b) in DIR.items():
        for k in (-1, 0, 1): P(cx + 3 * a + (k if b else 0), 1, cz + 3 * b + (k if a else 0), f'spruce_stairs[facing={OPP[d]},half=bottom]')
    tree(cx, cz)
def yagura(cx, cz):
    """corner tower"""
    ishigaki(cx - 6, cx + 6, cz - 6, cz + 6, -2, 7, 2); y = 5; occ(cx - 10, cx + 10, cz - 10, cz + 10); F(cx - 6, y - 1, cz - 6, cx + 6, y - 1, cz + 6, 'polished_andesite')
    fr = Fr(cx, y, cz); walls(fr, -5, 5, -5, 5, 0, 6, step=5, win='black_stained_glass_pane', winh=(3, 3), low='dark_oak_planks')
    roof(cx - 8, cx + 8, cz - 8, cz + 8, y + 5, TILE, 'hip', 'x', pk='castle', hole=5, lift=3); fr = Fr(cx, y + 8, cz)
    F(cx - 4, y + 7, cz - 4, cx + 4, y + 8, cz + 4, 'dark_oak_planks'); walls(fr, -4, 4, -4, 4, 0, 6, step=4, win='black_stained_glass_pane', winh=(3, 3), low='dark_oak_planks')
    roof(cx - 7, cx + 7, cz - 7, cz + 7, y + 13, TILE, 'irimoya', 'x', gable=4, pk='castle', lift=3, orn='polished_deepslate', cap='deepslate_tile_wall')
# -------------------------------------------------------------------------------- bridges
def arched(x0, z0, x1, z1, w, rise, y=1, plank='mangrove_planks', slab='mangrove_slab', fence='mangrove_fence', post=RED, cap='gold_block'):
    """arched bridge between two points on one axis"""
    ax = 'x' if z0 == z1 else 'z'; a, b = (x0, x1) if ax == 'x' else (z0, z1); n = b - a; c = z0 if ax == 'x' else x0
    for i in range(n + 1):
        t = i / n; T = int(round(2 * rise * math.sin(math.pi * t) ** .8)) + 2 * y - 1
        for o in range(-w, w + 1):
            x, z = (a + i, c + o) if ax == 'x' else (c + o, a + i); e = abs(o) == w; yy = (T - 1) // 2 if T % 2 else T // 2 - 1
            if e:
                top = T // 2 + (T % 2); P(x, top - 1, z, post); P(x, top, z, post if i % 5 == 0 or i == n else fence)
                if T > 3: P(x, top - 2, z, post)
                if i % 5 == 0 or i == n: P(x, top + 1, z, cap if cap else fence)
            else: P(x, yy, z, slab + '[type=bottom]' if T % 2 else plank)
    if ax == 'z': occ(c - w, c + w, a, b)
    else: occ(a, b, c - w, c + w)
# -------------------------------------------------------------------------------- halls
def hall(cx, cz, y, r=0, colours=()):
    """crates hall: temple on a stone platform with a porch"""
    fr = Fr(cx, y, cz, r); fr.occ(-19, 19, -16, 21); fr.f(-16, 1, -12, 16, 1, 12, WALL_M); fr.f(-15, 2, -11, 15, 2, 11, 'polished_andesite')
    for x in range(-16, 17):          # foot of the platform: stairs with a stone every four blocks
        for zz, f in ((12, 'north'), (-12, 'south')): fr.p(x, 2, zz, f'stone_brick_stairs[facing={f},half=bottom]' if x % 4 else 'chiseled_stone_bricks')
    for z in range(-11, 12):
        for xx, f in ((16, 'west'), (-16, 'east')): fr.p(xx, 2, z, f'stone_brick_stairs[facing={f},half=bottom]' if z % 4 else 'chiseled_stone_bricks')
    fr.f(-5, 1, 13, 5, 1, 13, 'polished_andesite'); fr.f(-5, 1, 14, 5, 1, 14, 'polished_andesite_stairs[facing=north,half=bottom]'); fr.f(-5, 2, 12, 5, 2, 12, 'polished_andesite'); fr.f(-5, 2, 13, 5, 2, 13, 'polished_andesite_stairs[facing=north,half=bottom]')
    for s in (-1, 1): fr.f(s * 6, 1, 12, s * 6, 2, 14, 'polished_andesite'); fr.p(s * 6, 3, 14, 'andesite_wall'); fr.p(s * 6, 4, 14, 'ochre_froglight'); fr.p(s * 6, 5, 14, 'stone_brick_slab[type=bottom]')
    # floor: tatami mats with dark edges, red carpet to the altar
    for x in range(-13, 14):
        for z in range(-9, 10): fr.p(x, 2, z, 'red_wool' if abs(x) <= 1 and z > -8 else 'dark_oak_planks' if (x - 2) % 5 == 0 or (z + 9) % 6 == 0 or abs(x) == 2 else 'bamboo_mosaic' if ((x - 2) // 5 + (z + 9) // 6) % 2 else 'birch_planks')
    for x in (-13, -9, -4, 4, 9, 13):
        for zz in (-9, -4, 4, 9):
            if abs(x) in (13, 9) or abs(zz) == 9: fr.f(x, 3, zz, x, 9, zz, RED); fr.p(x, 3, zz, 'polished_blackstone'); fr.p(x, 9, zz, 'gold_block')
    fr.f(-13, 3, -9, 13, 8, -9, 'white_concrete'); fr.f(-13, 5, -9, 13, 5, -9, RED)
    for s in (-1, 1):
        fr.f(s * 13, 3, -9, s * 13, 8, -4, 'white_concrete'); fr.f(s * 13, 3, -4, s * 13, 9, -4, RED); fr.f(s * 13, 5, -8, s * 13, 5, -5, RED); fr.f(s * 13, 6, -7, s * 13, 7, -6, 'white_stained_glass_pane')
        # outside: posts and a cornice, inside a shelf with sake barrels
        for z in (-9, -4): fr.f(s * 14, 3, z, s * 14, 9, z, RED)
        for z, h_ in ((2, 1), (3, 2), (4, 1)): fr.f(s * 12, 3, z, s * 12, 2 + h_, z, 'barrel[facing=up]')
        fr.p(s * 12, 4, 2, 'potted_cherry_sapling'); fr.p(s * 12, 4, 4, 'candle[candles=3,lit=true]')
    for x in (-13, -9, -4, 4, 9, 13): fr.f(x, 3, -9, x, 9, -9, RED); fr.f(x, 3, -10, x, 9, -10, RED)
    for x in range(-12, 13):
        if x % 13 and fr.q(x, 5, -10) == 'air': fr.p(x, 5, -10, 'mangrove_slab[type=top]')
    for zz in (-9, 9): fr.f(-14, 9, zz, 14, 9, zz, RED)
    for x in (-13, 13): fr.f(x, 9, -10, x, 9, 10, RED)
    fr.f(-14, 10, -10, 14, 10, 10, 'spruce_planks')
    for x in range(-12, 13, 4): fr.f(x, 9, -8, x, 9, 8, 'dark_oak_log[axis=z]')        # ceiling beams
    for q in range(-14, 15):
        for zz in (-10, 10): fr.pa(q, 9, zz, 'dark_oak_stairs[facing=%s,half=top]' % ('north' if zz > 0 else 'south'))
    rail(fr, -15, 15, -11, 11, 3, skip=lambda x, z: z == 11 and abs(x) <= 5)
    top = fr.roof(-18, 18, -14, 14, 9, TILE, 'irimoya', 'x', gable=6, pk='temple', lift=5, orn='gold_block', cap='gold_block', beam=RED)
    # porch: gable towards the stairs
    for s in (-1, 1): fr.f(s * 6, 3, 13, s * 6, 7, 13, RED); fr.p(s * 6, 3, 13, 'polished_blackstone')
    fr.f(-7, 8, 13, 7, 8, 13, RED)
    P1 = prof(9, 'temple')
    for z in range(8, 17):
        for x in range(-8, 9):
            t = 2 * 8 + 1 + P1[8 - abs(x)] + (1 if z == 16 else 0) + (1 if abs(x) == 8 else 0); yy = (t - 1) // 2 if t % 2 else t // 2 - 1; m = TILE.rim if z == 16 or abs(x) == 8 else TILE; cur = max([q for q in range(9, 26) if fr.q(x, q, z).startswith(('deepslate_tile', 'polished_deepslate', 'polished_andesite'))] or [0])
            if cur > yy: continue
            fr.p(x, yy, z, m.full if x == 0 else m.slab + '[type=bottom]' if t % 2 else f'{m.stairs}[facing={"east" if x < 0 else "west"},half=bottom]'); fr.p(x, yy + 1, z, 'polished_andesite_slab[type=bottom]') if x == 0 else None
            t_ = 2 * 8 + 1 + P1[max(8 - abs(x) - 1, 0)] + (1 if z == 16 else 0); yo = (t_ - 1) // 2 if t_ % 2 else t_ // 2 - 1          # close the step to the next row and the joint with the main roof
            for q in range(min(yo, yy - 1) + (abs(x) == 8), yy): fr.pa(x, q, z, m.full)
            if z < 13 and abs(x) < 8: fr.pa(x, yy - 1, z, TILE.full); fr.pa(x, yy - 2, z, TILE.full) if yy > 11 else None
            if z == 14 and abs(x) < 7:
                for q in range(9, yo if x else yy): fr.p(x, q, z, RED if x == 0 or q == 9 else 'white_concrete')
    fr.p(0, 9, 15, 'gold_block')
    for x in range(-9, 10):          # nothing but tiles may look out of the valley between the two roofs
        for z in range(6, 16):
            for q in range(26, 8, -1):
                s_ = fr.q(x, q, z); part = 'slab' in s_ or 'stairs' in s_; bad = ('spruce', 'dark_oak', 'red_', 'white', 'mangrove')
                if s_.startswith(bad): fr.p(x, q, z, TILE.full)
                if s_ == 'air' or part:
                    for i, j in ((1, 0), (-1, 0), (0, -1)):
                        if q > 9 and fr.q(x + i, q, z + j).startswith(bad): fr.p(x + i, q, z + j, TILE.full)
                    if part and q > 9 and fr.q(x, q - 1, z).startswith(bad): fr.p(x, q - 1, z, TILE.full)
                if s_ != 'air': break
    for x in (-8, 0, 8):
        for zz in (0, 6): lan(*(lambda q: (q[0], fr.y + 8, q[1]))(fr.m(x, zz)), 1)
    lan(fr.m(-3, 13)[0], fr.y + 7, fr.m(-3, 13)[1]); lan(fr.m(3, 13)[0], fr.y + 7, fr.m(3, 13)[1])
    fr.f(-12, 6, -9, 12, 8, -9, PANEL)
    for x in range(-12, 13, 4): fr.f(x, 6, -9, x, 8, -9, RED)
    # crate plinths: 3x3 field and glass in the colour of the crate, light from below
    for i, x in enumerate((-10, -6, -2, 2, 6, 10)):
        c = colours[i]
        for a in (-1, 0, 1):
            for b in (-1, 0, 1): fr.p(x + a, 2, -5 + b, c + ('_terracotta' if a and b else '_concrete'))
        fr.p(x, 2, -5, 'ochre_froglight'); fr.p(x, 3, -5, c + '_stained_glass')
    fr.f(-1, 3, -8, 1, 3, -8, 'gold_block'); fr.p(0, 4, -8, 'lantern[hanging=false]'); fr.p(-1, 4, -8, 'candle[candles=4,lit=true]'); fr.p(1, 4, -8, 'candle[candles=4,lit=true]')
def teahouse(cx, cz, y, r=0):
    """on stilts over the water, thatched"""
    fr = Fr(cx, y, cz, r); fr.occ(-8, 8, -7, 7); fr.f(-7, 0, -6, 7, 0, 6, 'spruce_planks')
    for x in (-7, 0, 7):
        for zz in (-6, 6): fr.f(x, -7, zz, x, -1, zz, 'dark_oak_log[axis=y]')
    rail(fr, -7, 7, -6, 6, 1, 'spruce_fence', skip=lambda x, z: abs(z) <= 1 and x == 7 or abs(x) <= 1 and z == 6)
    walls(fr, -5, 5, -4, 4, 1, 4, post='spruce_log[axis=y]', beam='spruce_planks', step=5, win='white_stained_glass_pane', winh=(1, 2), low='spruce_planks'); fr.f(-4, 1, -3, 4, 4, 3, 'air')
    fr.f(-1, 1, 4, 1, 3, 4, 'air'); fr.f(5, 1, -1, 5, 3, 1, 'air'); fr.f(-4, 0, -3, 4, 0, 3, 'birch_planks'); fr.p(0, 1, 0, 'spruce_slab[type=bottom]'); lan(fr.m(0, 0)[0], fr.y + 4, fr.m(0, 0)[1])
    for a in range(-4, 5):
        for b in range(-3, 4): fr.p(a, 0, b, 'dark_oak_planks' if a in (-4, 0, 4) or abs(b) == 3 else 'bamboo_mosaic')
    for a in (-2, 2): fr.f(a, 1, -1, a, 1, 0, 'spruce_slab[type=top]'); fr.p(a, 2, -1, 'potted_cherry_sapling' if a < 0 else 'candle[candles=2,lit=true]'); [fr.p(a + c, 1, b, 'red_carpet') for c in (-1, 1) for b in (-1, 0)]
    fr.p(0, 1, 0, 'air'); fr.f(-4, 1, -3, -2, 1, -3, 'barrel[facing=south]'); fr.p(-4, 2, -3, 'decorated_pot[facing=south]'); fr.p(-2, 2, -3, 'potted_bamboo'); fr.p(4, 1, -3, 'smoker[facing=south,lit=true]'); fr.p(3, 1, -3, 'water_cauldron[level=3]'); fr.p(0, 3, -3, 'white_wall_banner[facing=south]'); fr.f(-4, 5, -3, 4, 5, 3, 'spruce_planks'); lan(fr.m(-2, 0)[0], fr.y + 4, fr.m(-2, 0)[1]); lan(fr.m(2, 0)[0], fr.y + 4, fr.m(2, 0)[1]); [fr.pa(a, 3, b, 'light[level=13]') for a in (-3, 0, 3) for b in (-2, 2)]
    fr.roof(-8, 8, -7, 7, 4, THATCH, 'irimoya', 'x', gable=4, pk='temple', lift=3, ridge='dark_oak_planks', orn='dark_oak_planks', cap=None, beam='spruce_planks', wallm='birch_planks'); [lan(fr.m(a, 6)[0], fr.y + 4, fr.m(a, 6)[1]) for a in (-7, 0, 7) if fr.q(a, 5, 6) != 'air']
def boat(x, z, r, y=-1):
    fr = Fr(x, y, z, r)
    for i in range(-5, 6):
        w = 2 if abs(i) < 4 else 1
        for o in range(-w, w + 1): fr.p(o, 0, i, 'dark_oak_planks'); fr.p(o, 1, i, 'dark_oak_slab[type=bottom]' if abs(o) == w or abs(i) == 5 else 'air')
    for a in (-2, 2):
        for b in (-2, 2): fr.f(a, 1, b, a, 3, b, 'dark_oak_fence')
    for a in range(-3, 4):
        for b in range(-3, 4): fr.p(a, 4, b, 'mangrove_slab[type=bottom]' if abs(a) < 3 else 'mangrove_slab[type=bottom]')
    for b in range(-4, 5): fr.p(0, 5, b, 'mangrove_slab[type=bottom]'); 
    fr.p(0, 3, 0, 'lantern[hanging=true]'); fr.p(0, 1, 4, 'lantern[hanging=false]')
def pier(x0, z0, x1, z1, w=1, y=0):
    ax = z0 == z1; a, b = sorted((x0, x1)) if ax else sorted((z0, z1))
    for i in range(a, b + 1):
        for o in range(-w, w + 1):
            x, z = (i, z0 + o) if ax else (x0 + o, i); P(x, y, z, pick('spruce_planks', 'spruce_planks', 'stripped_spruce_wood[axis=%s]' % ('z' if ax else 'x')))
            if abs(o) == w and (i - a) % 4 == 0:
                q = y - 1
                while Q(x, q, z).startswith('water'): P(x, q, z, 'spruce_fence[waterlogged=true]'); q -= 1
                P(x, y + 1, z, 'spruce_fence'); 
                if (i - a) % 8 == 0: P(x, y + 2, z, 'lantern[hanging=false]')

def kura(cx, cz, y, r=0):
    """storehouse: white plaster, dark board base, thick gable roof"""
    fr = Fr(cx, y, cz, r); fr.occ(-5, 5, -6, 7); fr.f(-4, -1, -5, 4, -1, 5, 'polished_andesite'); fr.f(-3, 0, -4, 3, 0, 4, 'spruce_planks')
    walls(fr, -3, 3, -4, 4, 0, 6, post='white_concrete', beam='white_concrete', step=6, pan='white_concrete')
    for x in range(-4, 5):
        for z in (-5, 5):
            if abs(x) <= 3: [fr.p(x, q, z, 'polished_blackstone_bricks' if (x + q) % 2 else 'polished_andesite') for q in (0, 1)]; fr.p(x, 2, z, 'polished_andesite_slab[type=bottom]')
    for z in range(-4, 5):
        for x in (-4, 4): [fr.p(x, q, z, 'polished_blackstone_bricks' if (z + q) % 2 else 'polished_andesite') for q in (0, 1)]; fr.p(x, 2, z, 'polished_andesite_slab[type=bottom]')
    fr.f(-2, 1, -3, 2, 5, 3, 'air'); fr.f(-1, 0, 4, 1, 3, 5, 'air'); fr.f(-1, 0, 4, 1, 0, 5, 'polished_andesite'); fr.f(-1, 1, 3, -1, 3, 3, 'air')
    for s in (-1, 1): fr.f(s * 2, 0, 5, s * 2, 3, 5, 'dark_oak_log[axis=y]'); fr.p(s * 3, 1, 6, 'barrel[facing=up]') if s > 0 else fr.f(-3, 0, 6, -4, 0, 6, 'hay_block[axis=x]')
    fr.f(-2, 4, 5, 2, 4, 5, 'dark_oak_log[axis=x]'); fr.f(-1, 4, 6, 1, 4, 6, 'dark_oak_stairs[facing=north,half=bottom]'); fr.p(3, 0, 6, 'barrel[facing=south]')
    for z in (-3, -1, 1): fr.p(-2, 1, z, 'barrel[facing=east]'); fr.p(-2, 2, z, 'barrel[facing=up]') if z else None; fr.p(2, 1, z, 'decorated_pot[facing=west]')
    fr.p(0, 1, -3, 'hay_block[axis=x]'); fr.p(1, 1, -3, 'hay_block[axis=x]'); fr.p(0, 2, -3, 'hay_block[axis=z]')
    fr.p(0, 4, -4, 'black_stained_glass_pane')
    fr.roof(-6, 6, -6, 6, 5, TILE, 'gable', 'z', pk='house', lift=0); gab(fr, -3, 3, 0, 0, 6, 'white_concrete') if False else None
    lanu(*[int(q) for q in (cx, y + 3, cz)], 5)
def azumaya(cx, cz, y):
    """open garden pavilion with benches"""
    fr = Fr(cx, y, cz); occ(cx - 5, cx + 5, cz - 5, cz + 5); fr.f(-3, 0, -3, 3, 0, 3, 'polished_andesite'); fr.f(-2, 0, -2, 2, 0, 2, 'spruce_planks')
    for a in (-3, 3):
        for b in (-3, 3): fr.f(a, 1, b, a, 4, b, 'dark_oak_log[axis=y]')
    for k in range(-2, 3): fr.p(k, 1, -3, 'dark_oak_stairs[facing=north,half=bottom]'); fr.p(-3 if False else 3, 1, k, 'dark_oak_stairs[facing=east,half=bottom]')
    for k in range(-2, 3): [fr.p(k, 4, b, 'dark_oak_log[axis=x]') for b in (-3, 3)]; [fr.p(a, 4, k, 'dark_oak_log[axis=z]') for a in (-3, 3)]
    fr.p(0, 1, 0, 'spruce_slab[type=top]'); fr.p(0, 2, 0, 'potted_cherry_sapling'); roof(cx - 5, cx + 5, cz - 5, cz + 5, y + 4, THATCH, 'hip', 'x', pk='temple', lift=2); lanu(cx + 1, y + 3, cz + 1, 6); lanu(cx - 1, y + 3, cz - 1, 6)
def well(cx, cz, y):
    fr = Fr(cx, y, cz); occ(cx - 2, cx + 2, cz - 2, cz + 2)
    for a in (-1, 0, 1):
        for b in (-1, 0, 1): fr.p(a, 0, b, 'cobblestone' if a or b else 'water[level=0]'); fr.p(a, 1, b, 'cobblestone_wall' if a or b else 'air')
    for a in (-1, 1): fr.f(a, 1, 0, a, 3, 0, 'dark_oak_log[axis=y]')
    fr.f(-2, 4, 0, 2, 4, 0, 'dark_oak_slab[type=bottom]'); fr.f(-1, 4, -1, 1, 4, -1, 'dark_oak_stairs[facing=south,half=bottom]'); fr.f(-1, 4, 1, 1, 4, 1, 'dark_oak_stairs[facing=north,half=bottom]'); fr.p(0, 3, 0, 'iron_chain[axis=y]'); fr.p(0, 4, 0, 'dark_oak_planks')

# -------------------------------------------------------------------------------- places outside the wall
def hokora(cx, cz, y, r=0):
    """small shrine on a platform"""
    sh = Fr(cx, y, cz, r); sh.f(-3, 0, -3, 3, 0, 2, 'polished_andesite'); sh.f(-1, 0, 3, 1, 0, 3, 'stone_brick_stairs[facing=north,half=bottom]')
    for a in (-2, 2):
        for b in (-2, 1): sh.f(a, 1, b, a, 4, b, RED)
    sh.f(-1, 1, -2, 1, 3, -2, 'white_concrete'); [sh.f(a, 1, -1, a, 3, 0, 'white_concrete') for a in (-2, 2)]; sh.f(-2, 4, -2, 2, 4, 1, 'dark_oak_planks'); sh.f(0, 1, -1, 0, 1, -1, 'gold_block'); sh.p(0, 2, -1, 'bell[facing=south,attachment=floor]'); [sh.p(a, 1, -1, 'candle[candles=3,lit=true]') for a in (-1, 1)]; sh.p(0, 3, 1, 'lantern[hanging=true]')
    sh.roof(-5, 5, -5, 4, 4, TILE, 'irimoya', 'x', gable=2, pk='house', lift=2, orn='gold_block')
def flag(x, y, z, c, n=8):
    """tall banner on a pole"""
    F(x, y, z, x, y + n, z, 'dark_oak_fence'); F(x + 1, y + 2, z, x + 1, y + n - 1, z, c + '_wool'); P(x + 1, y + n - 2, z, 'white_wool'); P(x + 1, y + n - 4, z, 'white_wool'); P(x + 1, y + n, z, 'dark_oak_fence')
def arena(cx, cz, y):
    """sunken ring with three rows of seats, two gates and flags"""
    occ(cx - 21, cx + 21, cz - 21, cz + 21)
    for a in range(-20, 21):
        for b in range(-20, 21):
            d = math.hypot(a, b); x, z = cx + a, cz + b
            if d > 19.4: continue
            for q in range(1, 9): P(x, y + q, z, 'air')
            gate_ = abs(b) <= 2
            lv = 0 if d >= 17 else -1 if d >= 15.2 else -2 if d >= 13.4 else -3 if d >= 11.6 else -4
            if gate_ and d > 11: lv = max(-4, min(0, -4 + int(max(0, (d - 11.4)) // 1.6)))
            for q in range(lv + 1, 1): P(x, y + q, z, 'air')
            for q in range(-6, lv): P(x, y + q, z, 'stone')
            if gate_ and d > 11: s = 'polished_andesite' if abs(b) == 2 else PAVE_M
            elif lv == -4: s = 'polished_deepslate' if 10.4 < d else 'packed_mud' if d > 9.4 else 'smooth_sandstone' if 6 < d < 7 or d < 1.5 else WILD_M if d < 9.4 and (T.n3[x + C, z + C] > .7) else 'packed_mud'
            elif lv == 0: s = 'polished_andesite' if d > 18.4 else PAVE_M
            else: s = WALL_M
            P(x, y + lv, z, s)
            if -4 < lv < 0 and not gate_: P(x, y + lv + 1, z, 'spruce_slab[type=bottom]') if (int(math.degrees(math.atan2(b, a)) + 360) % 30) > 3 else None
            if gate_ and d > 11 and lv < 0 and max(-4, min(0, -4 + int(max(0, (d + 1 - 11.4)) // 1.6))) > lv: P(x, y + lv + 1, z, 'stone_brick_slab[type=bottom]')
            if 18.4 < d and not gate_: P(x, y + 1, z, WALL_M); P(x, y + 2, z, 'polished_andesite_slab[type=bottom]')
    for k in range(12):
        an = math.radians(k * 30 + 15); x, z = round(cx + math.cos(an) * 18.8), round(cz + math.sin(an) * 18.8); P(x, y + 1, z, WALL_M); P(x, y + 2, z, 'polished_andesite')
        if k % 3 == 1: toro(x, y + 2, z, True)
        else: flag(x, y + 3, z, 'red' if math.cos(an) < 0 else 'blue')
    for s in (-1, 1): torii(Fr(cx + s * 19, y + 1, cz, 1), 4, 7, 1, plaque=False)
    for a, b in ((-7, -7), (7, 7), (-7, 7), (7, -7)): P(cx + a, y - 3, cz + b, 'polished_andesite'); P(cx + a, y - 2, cz + b, 'campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]')
def curtain(x0, z0, x1, z1, y, c='blue'):
    """camp curtain: cloth between posts"""
    n = max(abs(x1 - x0), abs(z1 - z0))
    for i in range(n + 1):
        x, z = round(x0 + (x1 - x0) * i / n), round(z0 + (z1 - z0) * i / n); po = i % 6 == 0 or i == n
        if po: F(x, y, z, x, y + 4, z, 'dark_oak_log[axis=y]') if i in (0, n) else F(x, y, z, x, y + 3, z, 'dark_oak_fence')
        else: F(x, y, z, x, y + 1, z, 'white_wool'); P(x, y + 2, z, c + '_wool'); P(x, y + 1, z, 'black_wool') if i % 6 == 3 else None; P(x, y + 3, z, 'dark_oak_slab[type=bottom]')
def tent(cx, cz, y, r, c='white', n=3):
    """ridge tent, open in front"""
    fr = Fr(cx, y, cz, r)
    for z in range(-n, n + 1):
        for i in range(4):
            for s in (-1, 1): fr.p(s * (3 - i), i, z, (c if (z + n) % 3 else 'white' if c != 'white' else 'light_gray') + '_wool')
        fr.p(0, 4, z, 'dark_oak_slab[type=bottom]')
    fr.f(-2, 0, -n, 2, 0, -n, c + '_wool'); fr.f(-1, 1, -n, 1, 1, -n, c + '_wool'); fr.p(0, 2, -n, c + '_wool'); fr.f(0, 0, n, 0, 2, n, 'dark_oak_fence') if False else None
    fr.f(-2, -1, -n + 1, 2, -1, n, 'spruce_planks'); fr.f(-1, 0, -n + 1, -1, 0, -n + 2, 'red_carpet'); fr.p(1, 0, -n + 1, 'barrel[facing=up]'); fr.p(1, 1, -n + 1, 'lantern[hanging=false]'); fr.p(0, 2, 0, 'lantern[hanging=true]'); fr.p(1, 0, 0, 'hay_block[axis=x]')
def dummy(x, y, z):
    P(x, y, z, 'dark_oak_fence'); P(x, y + 1, z, 'hay_block[axis=y]'); P(x, y + 2, z, 'carved_pumpkin[facing=north]')
    for s in (-1, 1): P(x + s, y + 1, z, 'dark_oak_fence')
def cart(x, y, z, r, load=('hay_block[axis=x]', 'barrel[facing=up]')):
    fr = Fr(x, y, z, r)
    for a in range(-2, 3):
        for b in (-1, 0, 1): fr.p(a, 1, b, 'spruce_slab[type=bottom]' if False else 'spruce_planks')
    for a in (-1, 1):
        for b in (-2, 2): fr.p(a, 1, b, 'dark_oak_trapdoor[facing=%s,half=bottom,open=true]' % ('north' if b < 0 else 'south'))
        for b in (-1, 1): fr.p(a, 0, b, 'dark_oak_fence')
    for a in (-1, 0, 1):
        for b in (-1, 0, 1): fr.p(a, 2, b, load[(a + b) % len(load)])
    fr.p(0, 3, 0, load[0]); fr.p(3, 1, 0, 'spruce_fence'); fr.p(4, 1, 0, 'spruce_fence'); fr.p(4, 0, 0, 'spruce_fence')
def drum(x, y, z, r):
    """war drum on a frame"""
    fr = Fr(x, y, z, r); fr.f(-3, 0, -1, 3, 0, 1, 'dark_oak_planks')
    for a in (-3, 3): fr.f(a, 1, 0, a, 5, 0, 'dark_oak_log[axis=y]')
    fr.f(-4, 6, 0, 4, 6, 0, 'dark_oak_log[axis=x]')
    for a in range(-2, 3):
        for q in range(1, 6):
            if abs(a) == 2 and q in (1, 5): continue
            e = abs(a) == 2 or q in (1, 5); fr.p(a, q, 0, RED); [fr.p(a, q, b, RED if e else 'white_wool') for b in (-1, 1)]
    for b in (-1, 1): fr.p(0, 3, b, 'black_wool')
def camp(cx, cz, y):
    """army camp: curtains around a yard, tents, command tent, drum, fire"""
    occ(cx - 18, cx + 18, cz - 18, cz + 18)
    for a in range(-17, 18):
        for b in range(-17, 18):
            d = math.hypot(a, b) + 1.2 * float(T.n3[cx + a + C, cz + b + C])
            if d < 15.5:
                P(cx + a, y, cz + b, WILD_M if d < 9 or abs(a) < 3 and b < 0 else Q(cx + a, y, cz + b)); [P(cx + a, y + q, cz + b, 'air') for q in range(1, 7)]
    y += 1; K = [(-7, -16), (7, -16), (16, -7), (16, 7), (7, 16), (-7, 16), (-16, 7), (-16, -7)]
    for i in range(8):
        p, q = K[i], K[(i + 1) % 8]
        if i in (0, 3): continue
        curtain(cx + p[0], cz + p[1], cx + q[0], cz + q[1], y)
    for i, (a, b) in enumerate(K): flag(cx + a, y + 5, cz + b, 'blue', 6) if i % 2 else None
    for s in (-1, 1): F(cx + s * 4, y, cz - 16, cx + s * 4, y + 5, cz - 16, 'dark_oak_log[axis=y]'); lan(cx + s * 3, y + 5, cz - 16, 0)
    F(cx - 5, y + 6, cz - 16, cx + 5, y + 6, cz - 16, 'dark_oak_log[axis=x]'); F(cx - 3, y + 7, cz - 16, cx + 3, y + 7, cz - 16, 'blue_wool')
    tent(cx - 11, cz - 4, y, 3); tent(cx - 11, cz + 5, y, 3, 'blue'); tent(cx + 11, cz - 5, y, 1)
    # command tent in the south
    c = Fr(cx, y, cz + 11, 2); c.f(-5, -1, -3, 5, -1, 3, 'spruce_planks'); c.f(-3, -1, -2, 3, -1, 2, 'red_wool')
    for a in (-5, 5):
        for b in (-3, 3): c.f(a, 0, b, a, 4, b, 'dark_oak_log[axis=y]')
    for a in range(-6, 7):
        for b in range(-4, 5):
            k = max(abs(b), 0); c.p(a, 5 + (4 - k) // 2, b, 'blue_wool' if a % 4 == 0 else 'white_wool')
            if abs(b) == 4 and a % 2 == 0: c.p(a, 4, b, 'blue_wool')
    c.f(-5, 0, -3, 5, 3, -3, 'white_wool'); c.f(-5, 3, -3, 5, 3, -3, 'blue_wool'); c.p(0, 1, -3, 'black_wool'); c.p(0, 2, -3, 'black_wool')
    c.p(0, 0, 0, 'cartography_table'); c.p(-1, 0, 0, 'spruce_slab[type=top]'); c.p(1, 0, 0, 'spruce_slab[type=top]'); c.p(1, 1, 0, 'candle[candles=3,lit=true]'); c.p(0, 0, -2, 'dark_oak_stairs[facing=north,half=bottom]'); c.p(-4, 0, -2, 'barrel[facing=up]'); c.p(4, 0, -2, 'barrel[facing=up]'); c.p(4, 1, -2, 'lantern[hanging=false]'); c.p(-4, 1, -2, 'decorated_pot[facing=south]')
    drum(cx + 11, y, cz + 6, 3 if False else 1)
    # fire with benches
    P(cx, y - 1, cz, 'cobblestone'); P(cx, y, cz, 'campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]')
    for a, b in DIR.values(): P(cx + a, y, cz + b, 'cobblestone_slab[type=bottom]'); F(cx + 3 * a - b, y, cz + 3 * b - a, cx + 3 * a + b, y, cz + 3 * b + a, 'spruce_log[axis=%s]' % ('z' if a else 'x'))
    for k in (-2, 0, 2): dummy(cx + 6 + k, y, cz - 12)
    P(cx - 6, y, cz - 12, 'smithing_table'); P(cx - 5, y, cz - 12, 'anvil[facing=west]'); P(cx - 7, y, cz - 12, 'grindstone[face=floor,facing=north]'); P(cx - 4, y, cz - 12, 'barrel[facing=up]')
    cart(cx + 5, y, cz - 21, 0)
def settle(x0, x1, y0, y1, z0, z1):
    """drops everything that no longer hangs on the ground"""
    s = (slice(x0 + C, x1 + C + 1), slice(y0 + G, y1 + G + 1), slice(z0 + C, z1 + C + 1)); a = V.v[s]; lab, n = ndimage.label(a > 0, np.ones((3, 3, 3))); k = set(np.unique(lab[:, 0, :]).tolist()) - {0}; V.v[s] = np.where((a > 0) & ~np.isin(lab, list(k)), 0, a)
def temple(cx, cz, y, r):
    """burnt temple: one half still stands"""
    fr = Fr(cx, y, cz, r); fr.occ(-13, 13, -12, 14)
    fr.f(-10, 1, -7, 10, 2, 7, 'stone'); [fr.f(-10, q, b, 10, q, b, WALL_M) for q in (1, 2) for b in (-7, 7)]; [fr.f(a, q, -7, a, q, 7, WALL_M) for q in (1, 2) for a in (-10, 10)]
    for a in range(-10, 11):
        for b in range(-7, 8): fr.p(a, 2, b, 'polished_andesite' if abs(a) == 10 or abs(b) == 7 else 'spruce_planks' if (a % 4) else 'dark_oak_planks')
    for i in range(2): fr.f(-3, 2 - i, 8 + i, 3, 2 - i, 8 + i, 'stone_brick_stairs[facing=north,half=bottom]'); fr.f(-3, 0, 8 + i, 3, 1 - i, 8 + i, WALL_M) if i == 0 else None
    for a in (-8, -4, 4, 8):
        for b in (-5, 0, 5): fr.f(a, 3, b, a, 8, b, 'stripped_mangrove_log[axis=y]') if (b or abs(a) > 4) else None
    walls(Fr(fr.x, fr.y, fr.z, r), -8, 8, -5, 5, 3, 6, post='stripped_mangrove_log[axis=y]', beam=RED, step=4, win='dark_oak_fence', winh=(2, 3), winw=2)
    fr.f(-7, 3, -4, 7, 8, 4, 'air'); fr.f(-3, 3, 5, 3, 7, 5, 'air'); fr.roof(-11, 11, -8, 8, 8, TILE, 'irimoya', 'x', gable=4, pk='temple', lift=3, orn='gold_block')
    fr.f(-2, 3, -4, 2, 3, -3, 'polished_blackstone'); fr.p(0, 4, -4, 'gold_block'); fr.p(0, 5, -4, 'bell[facing=south,attachment=floor]'); [fr.p(k, 4, -3, 'candle[candles=3,lit=true]') for k in (-2, 2)]
    # the east half fell down
    rn = np.random.default_rng(5); nz = lambda a, b, q: 2.0 * math.sin(a * .9 + b * .5) + 1.6 * math.cos(b * .8 + q * .7) + rn.random() * 1.2
    for a in range(-12, 13):
        for b in range(-9, 10):
            for q in range(3, 24):
                k = a + .34 * q + .25 * b + nz(a, b, q)
                if k > 3.6 and 'log' not in fr.q(a, q, b) or k > 8.5 and q > 4: fr.p(a, q, b, 'air')
            k = a + nz(a, b, 2)
            if abs(a) < 10 and abs(b) < 7 and k > 3 and rn.random() < .4: fr.p(a, 2, b, 'moss_block')
    settle(cx - 14, cx + 14, y, y + 26, cz - 14, cz + 14)
    for _ in range(46):       # rubble
        a, b = int(rn.integers(2, 13)), int(rn.integers(-10, 11)); q = 7
        while q > 0 and fr.q(a, q - 1, b) == 'air': q -= 1
        if fr.q(a, q, b) == 'air' and fr.q(a, q - 1, b) != 'air' and not (abs(a) < 4 and b > 6): fr.p(a, q, b, ['deepslate_tile_slab[type=bottom]', 'deepslate_tiles', 'deepslate_tile_stairs[facing=west,half=bottom]', 'stripped_mangrove_log[axis=x]', 'cobblestone', 'mossy_cobblestone_slab[type=bottom]'][int(rn.integers(6))])
    a, b = fr.m(6, -1); cherry_ = sys.modules['__main__'].cherry; cherry_(a, b, 1, y + 3, False); [P(a, y + q, b, 'cherry_wood[axis=y]') for q in (1, 2, 3)]
def graves(cx, cz, y):
    """old graveyard with a path, rows of stones and a small tomb house"""
    occ(cx - 13, cx + 13, cz - 17, cz + 18); rn = np.random.default_rng(9)
    for a in range(-12, 13):
        for b in range(-16, 17):
            q = Q(cx + a, y, cz + b)
            for k in range(1, 6): P(cx + a, y + k, cz + b, 'air')
            P(cx + a, y, cz + b, PAVE_M if abs(a) <= 1 and b > -10 else 'moss_block' if T.n3[cx + a + C, cz + b + C] > .1 else 'grass_block'); P(cx + a, y - 1, cz + b, 'dirt')
            e = abs(a) == 12 or abs(b) == 16
            if e and not (b == 16 and abs(a) <= 2) and rn.random() > .09: P(cx + a, y + 1, cz + b, WALL_M); P(cx + a, y + 2, cz + b, 'stone_brick_slab[type=bottom]' if rn.random() < .85 else 'mossy_stone_brick_slab[type=bottom]')
    torii(Fr(cx, y + 1, cz + 16), 3, 7, 1, plaque=False)
    for b in range(-8, 14, 4):
        for a in (-9, -6, -3, 3, 6, 9):
            if rn.random() < .1: continue
            x, z = cx + a, cz + b; k = int(rn.integers(4)); P(x, y + 1, z, 'polished_andesite'); P(x, y + 2, z, ['andesite_wall', 'polished_andesite', 'stone_brick_wall', 'chiseled_stone_bricks'][k])
            if k == 1: P(x, y + 3, z, 'polished_andesite_slab[type=bottom]')
            if k == 3 and rn.random() < .6: P(x, y + 3, z, 'mossy_stone_brick_slab[type=bottom]')
            P(x, y + 1, z + 1, ['potted_azure_bluet', 'candle[candles=2,lit=true]', 'stone_brick_slab[type=bottom]', 'air', 'potted_fern'][int(rn.integers(5))])
    for b in (-6, 2, 10):
        for s in (-1, 1): x, z = cx + s * 2, cz + b; P(x, y + 1, z, 'polished_andesite'); P(x, y + 2, z, 'stone_brick_wall'); P(x, y + 3, z, 'soul_lantern[hanging=false]')
    t = Fr(cx, y, cz - 12); t.f(-3, 1, -3, 3, 1, 2, 'polished_andesite'); t.f(-1, 1, 3, 1, 1, 3, 'stone_brick_stairs[facing=north,half=bottom]'); walls(Fr(cx, y + 2, cz - 12), -2, 2, -2, 1, 0, 3, post='polished_blackstone', pan='stone_bricks', beam='polished_andesite', step=4)
    t.f(-1, 2, -1, 1, 3, 0, 'air'); t.f(0, 2, 1, 0, 3, 1, 'air'); t.p(0, 2, -1, 'soul_lantern[hanging=false]'); t.roof(-4, 4, -4, 3, 4, TILE, 'hip', 'x', pk='temple', lift=2)
def mill(z, y):
    """water mill at the river mouth; the wheel hangs in the current"""
    row = [x for x in range(-150, -112) if wet(x, z)]; e = max(row); wx = e - 1; bx = e + 7; occ(e - 4, bx + 7, z - 8, z + 8)
    for a in range(e + 1, bx + 6):
        for b in range(-6, 7):
            for q in range(h(a, z + b) - 1, y + 1): P(a, q, z + b, 'grass_block' if q == y else 'stone')
            for q in range(y + 1, y + 12): P(a, q, z + b, 'air')
    fr = Fr(bx, y, z); fr.f(-5, 0, -4, 4, 0, 4, 'cobblestone'); [fr.f(-5, q, b, 4, q, b, WALL_M) for q in (1,) for b in (-4, 4)]; [fr.f(a, 1, -4, a, 1, 4, WALL_M) for a in (-5, 4)]; fr.f(-4, 0, -3, 3, 0, 3, 'spruce_planks')
    walls(Fr(bx, y + 1, z), -5, 4, -4, 4, 1, 5, step=3, win='black_stained_glass_pane', winh=(2, 2), winw=2, low='dark_oak_planks'); fr.f(-4, 1, -3, 3, 5, 3, 'air'); fr.f(4, 1, -1, 4, 3, 1, 'air'); fr.p(5, 1, 0, 'air')
    fr.roof(-6, 6, -7, 7, 6, THATCH, 'irimoya', 'z', gable=3, pk='house', lift=0)
    fr.f(-3, 1, -2, -2, 2, -1, 'barrel[facing=up]'); fr.p(-3, 1, 2, 'hay_block[axis=x]'); fr.p(-2, 1, 2, 'hay_block[axis=x]'); fr.f(1, 1, 0, 1, 1, 0, 'smooth_stone_slab[type=bottom]'); fr.p(0, 1, 0, 'grindstone[face=floor,facing=east]'); lanu(bx, y + 4, z, 9)
    cy = 3; R_ = 4.6
    for a in range(-5, 6):
        for q in range(-5, 6):
            d = math.hypot(a, q)
            if d > 5.2 or cy + q < -1: continue
            s = 'spruce_planks' if d > 4.3 else 'stripped_spruce_log[axis=x]' if d < 1 else 'spruce_fence' if min(abs(a), abs(q)) == 0 or abs(a) == abs(q) else None
            if s: [P(wx + o, cy + q, z + a, s) for o in (0, 1)] if d > 4.3 or d < 1 else P(wx, cy + q, z + a, s)
    for k in range(8):
        an = k * math.pi / 4 + .39; a, q = round(math.cos(an) * 5.6), round(math.sin(an) * 5.6)
        if cy + q > -1: P(wx, cy + q, z + a, 'dark_oak_slab[type=bottom]'); P(wx + 1, cy + q, z + a, 'dark_oak_slab[type=bottom]')
    F(wx + 1, cy, z, bx - 5, cy, z, 'stripped_spruce_log[axis=x]')
