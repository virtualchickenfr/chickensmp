from terra import *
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
                if e: P(x, y0 + y, z, ('polished_andesite' if y % 4 < 2 else 'stone_bricks') if (x in (a, b, a + 1, b - 1) and z in (c, d, c + 1, d - 1)) else mix(*STONE))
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
def walls(fr, x0, x1, z0, z1, y0, hgt, post='dark_oak_log[axis=y]', pan='white_concrete', beam='dark_oak_planks', step=3, win=None, winh=(1, 2), low=None, skip=(), winw=9):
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
def rail(fr, x0, x1, z0, z1, y, s='mangrove_fence', skip=None):
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            if not (skip and skip(x, z)): fr.pa(x, y, z, s)
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            if not (skip and skip(x, z)): fr.pa(x, y, z, s)

# -------------------------------------------------------------------------------- castle
def castle(cx, cz, y):
    ishigaki(cx - 15, cx + 15, cz - 13, cz + 13, y, 9, 5); y += 9
    F(cx - 15, y, cz - 13, cx + 15, y, cz + 13, 'polished_andesite'); fr = Fr(cx, y, cz)
    occ(cx - 21, cx + 21, cz - 19, cz + 19)
    # stairs up the front of the stone base
    for i in range(9):
        z = cz + 13 + 9 - i
        for x in range(cx - 3, cx + 4):
            for q in range(i): P(x, y - 9 + q, z, mix(*STONE))
            P(x, y - 9 + i, z, 'stone_brick_stairs[facing=north,half=bottom]')
            for q in range(1, 6): 
                if y - 9 + i + q <= y + 5: P(x, y - 9 + i + q, z, 'air')
        for s in (-1, 1):
            for q in range(i + 1): P(cx + s * 4, y - 9 + q, z, mix(*STONE))
            P(cx + s * 4, y - 9 + i + 1, z, 'polished_andesite_stairs[facing=north,half=bottom]')
    tiers = [(13, 11, 7, 4), (11, 9, 6, 4), (9, 7, 5, 4), (7, 5, 5, 3), (5, 4, 5, 4)]; yy = 1
    for i, (a, b, hh_, ov) in enumerate(tiers):
        last = i == len(tiers) - 1; pan = 'white_concrete' if not last else 'black_concrete'
        F(cx - a, y + yy - 1, cz - b, cx + a, y + yy - 1, cz + b, 'dark_oak_planks')
        fr2 = Fr(cx, y + yy, cz); walls(fr2, -a, a, -b, b, 0, hh_, step=4, winw=1.5 if not last else 9, pan=pan, win='black_stained_glass_pane' if not last else 'gold_block', winh=((3, 4) if i == 0 else (2, 3) if i == 1 else (1, 2)) if not last else (3, 3), low='dark_oak_planks' if i < 2 else None, beam='dark_oak_planks' if last else 'white_concrete', post='dark_oak_log[axis=y]' if not last else 'polished_blackstone')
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
                for sz in (-1, 1): lan(cx + sx * (a + 1), y + yy + 3, cz + sz * (b + 1))
        ry = yy + hh_ - 1
        if not last:
            na, nb = tiers[i + 1][0], tiers[i + 1][1]; hole = ov + (a - na) + 1
            t = roof(cx - a - ov, cx + a + ov, cz - b - ov, cz + b + ov, y + ry - 1, COPPER, 'hip', 'x', pk='castle', hole=hole, lift=4)
            # white plaster under the eaves
            for x in range(-a - ov + 1, a + ov):
                for z in range(-b - ov + 1, b + ov):
                    if (abs(x) > a or abs(z) > b): fr2.pa(x, hh_ - 2, z, 'dark_oak_slab[type=top]')
            if i in (0, 2):
                w = 6 if i == 0 else 4
                for f, zz in (('south', cz + b + ov - 1), ('north', cz - b - ov + 1)): dormer(cx, zz, w, y + ry, COPPER, f, ov + (b - nb) + 1)
            if i in (1, 3):
                w = 4 if i == 1 else 3
                for f, xx in (('east', cx + a + ov - 1), ('west', cx - a - ov + 1)): dormer(cz, xx, w, y + ry, COPPER, f, ov + (a - na) + 1)
                if i == 1:
                    for ox in (-6, 6): dormer(cx + ox, cz + b + ov - 1, 3, y + ry, COPPER, 'south', ov + (b - nb) + 1); dormer(cx + ox, cz - b - ov + 1, 3, y + ry, COPPER, 'north', ov + (b - nb) + 1)
            yy = t - y + 0
        else:
            t = roof(cx - a - ov, cx + a + ov, cz - b - ov, cz + b + ov, y + ry, COPPER, 'irimoya', 'x', gable=4, pk='castle', lift=4, beam='gold_block', ridge='waxed_oxidized_copper', orn='gold_block', cap='gold_block')
            for s in (-1, 1): P(cx + s * (a + ov - 4 + 1), t + 2, cz, 'gold_block'); P(cx + s * (a + ov - 3), t + 3, cz, 'lightning_rod[facing=up]')
    # great hall on the ground floor
    g = Fr(cx, y + 1, cz); g.f(-12, 0, -10, 12, 4, 10, 'air'); g.f(-12, -1, -10, 12, -1, 10, 'spruce_planks')
    for x in range(-12, 13):
        for z in range(-10, 11):
            if abs(x) <= 2: g.p(x, -1, z, 'red_wool' if abs(x) < 2 else 'gold_block')
            elif (x % 4 == 0) or (z % 4 == 2): g.p(x, -1, z, 'dark_oak_planks')
    for x in (-8, -4, 4, 8):
        for z in (-6, 0, 6): g.f(x, 0, z, x, 4, z, 'dark_oak_log[axis=y]'); lan(cx + x + (1 if x < 0 else -1), y + 4 + 1, cz + z, 1)
    g.f(-3, 0, -10, 3, 1, -8, 'polished_blackstone'); g.f(-3, 0, -7, 3, 0, -7, 'polished_blackstone_stairs[facing=north,half=bottom]'); g.f(-2, 2, -10, 2, 4, -10, 'gold_block'); g.f(-1, 2, -10, 1, 4, -10, 'blue_concrete'); g.p(0, 2, -9, 'dark_oak_stairs[facing=north,half=bottom]')
    g.f(-12, 5, -10, 12, 5, 10, 'spruce_planks')
    for x in range(-12, 13, 4): g.f(x, 5, -10, x, 5, 10, 'dark_oak_planks')
    # door
    g.f(-2, 0, 11, 2, 3, 11, 'air'); g.f(-3, 0, 11, -3, 4, 11, 'dark_oak_log[axis=y]'); g.f(3, 0, 11, 3, 4, 11, 'dark_oak_log[axis=y]'); g.f(-2, 4, 11, 2, 4, 11, 'gold_block')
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
        walls(fr, -s, s, -s, s, 0, hh_, post='stripped_mangrove_log[axis=y]', beam=RED, step=s if s < 6 else 3, pan='white_concrete', win='mangrove_fence' if i else 'mangrove_trapdoor[facing=south,open=true]' if False else 'white_stained_glass_pane', winh=(1, 1) if i else (1, 2))
        if i == 0:
            for r in range(4): f = Fr(cx, yy, cz, r); f.f(-1, 0, s, 1, 2, s, 'air')
            fr.f(-s + 1, 0, -s + 1, s - 1, hh_ - 1, s - 1, 'air'); fr.p(0, hh_ - 1, 0, 'iron_chain[axis=y]'); fr.p(0, hh_ - 2, 0, 'lantern[hanging=true]')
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
def board(x, z, r, w, y0, y1, div=(), head=False, y=0, post='dark_oak_log[axis=y]'):
    """free standing notice board (kosatsu): panel -w..w, y0..y1, tiled roof; div = divider columns"""
    fr = Fr(x, y, z, r); fr.occ(-w - 3, w + 3, -3, 5)
    for a in range(-w - 2, w + 3):
        for b in range(-2, 2):
            if fr.q(a, 0, b).split('[')[0] in ('grass_block', 'dirt', 'moss_block', 'air', 'short_grass'): fr.p(a, 0, b, 'polished_andesite')
            for q in range(1, y1 + 5): fr.p(a, q, b, 'air')
    fr.f(-w - 1, 1, -1, w + 1, 1, 0, 'polished_blackstone_bricks')
    if y0 > 2: fr.f(-w, 2, 0, w, y0 - 1, 0, 'dark_oak_planks')
    fr.f(-w, 2, -1, w, y1, -1, 'dark_oak_planks'); fr.f(-w, y0, 0, w, y1, 0, PANEL)
    for d in div: fr.f(d, 2, 0, d, y1 - (1 if head else 0), 0, post)
    for s in (-1, 1): fr.f(s * (w + 1), 1, 0, s * (w + 1), y1 + 1, 0, post); fr.f(s * (w + 1), 1, -1, s * (w + 1), y1 + 1, -1, post); fr.p(s * (w + 1), 1, 0, 'polished_blackstone'); fr.p(s * (w + 1), 1, -1, 'polished_blackstone')
    fr.f(-w - 1, y1 + 1, -1, w + 1, y1 + 1, 0, 'dark_oak_planks')
    for a in range(-w - 2, w + 3):
        e = abs(a) == w + 2
        fr.p(a, y1 + 1, 1, 'deepslate_tile_slab[type=top]'); fr.p(a, y1 + 2, 1, 'air'); fr.p(a, y1 + 2, 0, 'deepslate_tile_stairs[facing=north,half=bottom]'); fr.p(a, y1 + 2, -1, 'deepslate_tile_stairs[facing=south,half=bottom]'); fr.p(a, y1 + 1, -2, 'deepslate_tile_slab[type=top]')
        fr.p(a, y1 + 3, 0, 'polished_blackstone_slab[type=bottom]'); fr.p(a, y1 + 3, -1, 'polished_blackstone_slab[type=bottom]')
        if e: fr.p(a, y1 + 3, 0, 'polished_blackstone'); fr.p(a, y1 + 3, -1, 'polished_blackstone')
    for s in (-1, 1): fr.p(s * (w + 2), y1, 1, 'lantern[hanging=true]')
    return fr
def plate(fr, w, y0, y1, z=0, back=True):
    """sign plate between the beams of a torii"""
    fr.f(-w, y0, z, w, y1, z, PANEL)
# -------------------------------------------------------------------------------- town houses, stalls, gates, walls
def house(x, y, z, r, w=5, d=9, floors=2, cloth='blue', roofm=TILE, kind=0, shop=True):
    """machiya: front at local z=0 looking to +z; half width w; body behind the front"""
    fr = Fr(x, y, z, r); fr.occ(-w - 1, w + 1, -d - 1, 2)
    fr.f(-w, 0, -d, w, 0, 0, 'polished_andesite'); fr.f(-w + 1, 0, -d + 1, w - 1, 0, -1, 'spruce_planks')
    hgt = 6 if shop else 5; wood = ('dark_oak_log[axis=y]', 'dark_oak_planks') if kind != 1 else ('spruce_log[axis=y]', 'spruce_planks')
    walls(fr, -w, w, -d, 0, 1, hgt, post=wood[0], beam=wood[1], step=max(2, w // 2 + 1) if w % 2 else 3, win='white_stained_glass_pane', winh=(2, 3), low=wood[1], winw=3 if w % 2 else 9)
    fr.f(-w + 1, 1, -d + 1, w - 1, hgt, -1, 'air')
    if shop:
        fr.f(-w + 1, 1, 0, w - 1, 3, 0, 'air'); fr.f(-w + 1, 4, 0, w - 1, 5, 0, PANEL); fr.f(-w + 1, 4, -1, w - 1, 5, -1, wood[1])
        fr.f(-w + 1, 1, -3, w - 3, 1, -3, wood[1].replace('planks', 'slab') + '[type=top]')
        for x_ in range(-w + 1, w):
            fr.p(x_, 1, -d + 1, pick('barrel[facing=south]', 'barrel[facing=up]', 'chiseled_bookshelf[facing=south]' if False else 'bookshelf', 'barrel[facing=south]')); 
            fr.p(x_, 2, -d + 1, pick('decorated_pot[facing=south]', 'air', 'barrel[facing=south]', 'lantern[hanging=false]', 'air')); fr.p(x_, 3, -d + 1, wood[1].replace('planks', 'slab') + '[type=bottom]')
    else: fr.f(-1, 1, 0, 1, 3, 0, 'air'); fr.f(-1, 4, 0, 1, 4, 0, f'{cloth}_wool')
    lan(*fr.m(0, -d // 2)[:1], fr.y + hgt, fr.m(0, -d // 2)[1], 1); lan(fr.m(-w + 2, -2)[0], fr.y + hgt, fr.m(-w + 2, -2)[1]); lan(fr.m(w - 2, -2)[0], fr.y + hgt, fr.m(w - 2, -2)[1])
    if floors == 2:
        # pent roof over the shop front, then the upper floor set back by two
        for x_ in range(-w - 1, w + 2):
            for i, q in enumerate(('stairs', 'slab', 'stairs')):
                pass
            fr.p(x_, hgt, 3, f'{roofm.slab}[type=top]'); fr.p(x_, hgt + 1, 2, f'{roofm.slab}[type=bottom]'); fr.p(x_, hgt + 1, 1, f'{roofm.stairs}[facing=north,half=bottom]'); fr.p(x_, hgt + 1, 0, roofm.full); fr.p(x_, hgt + 2, 0, f'{roofm.slab}[type=bottom]'); fr.pa(x_, hgt + 2, -1, f'{roofm.stairs}[facing=north,half=bottom]')
        fr.f(-w, hgt + 1, -d, w, hgt + 1, -2, wood[1]); u = 4
        walls(fr, -w, w, -d, -2, hgt + 2, u, post=wood[0], beam=wood[1], step=max(2, w // 2 + 1) if w % 2 else 3, win=wood[1].replace('planks', 'fence'), winh=(1, 2), winw=3)
        for x_ in range(-w + 1, w):
            for zz in (-3,): fr.f(x_, hgt + 3, zz, x_, hgt + 4, zz, 'white_stained_glass') if 'fence' in fr.q(x_, hgt + 3, -2) else None
        top = fr.roof(-w - 2, w + 2, -d - 2, 0, hgt + u + 1, roofm, 'gable', 'x', pk='house', lift=0, ridge=roofm.full, orn=roofm.slab + '[type=bottom]')
        gab(fr, -w, w, -d, -2, hgt + u + 2, wood[1])
    else:
        top = fr.roof(-w - 2, w + 2, -d - 2, 2, hgt, roofm, 'gable' if kind != 2 else 'irimoya', 'x', pk='house', lift=0 if kind != 2 else 2, gable=3, ridge=roofm.full, orn=roofm.slab + '[type=bottom]'); 
        if kind != 2: gab(fr, -w, w, -d, 0, hgt + 1, wood[1])
    for s in (-1, 1): lan(fr.m(s * (w + 1), 2)[0], fr.y + hgt - 1 + (floors == 2) * 0, fr.m(s * (w + 1), 2)[1]) if fr.q(s * (w + 1), hgt, 2) != 'air' else None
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
                if not (wl and y < 2): P(x, y, z, mix(*STONE))
            if not wl:
                for s in (-1, 1):
                    a, b = (0, s) if ax == 'x' else (s, 0)
                    if not wet(x + a, z + b):
                        for y in range(h(x + a, z + b), 2): P(x + a, y, z + b, mix(*STONE))
                        P(x + a, 2, z + b, 'stone_brick_stairs[facing=%s,half=bottom]' % ({(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]))
            po = t % 8 == 0; hole = t % 8 == 4
            for y in range(4, 8): P(x, y, z, 'dark_oak_log[axis=y]' if po else 'dark_oak_planks' if y == 7 else 'white_concrete')
            if hole: P(x, 5, z, 'black_stained_glass_pane')
            for s in (-1, 1):
                a, b = (0, s) if ax == 'x' else (s, 0); f = {(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]
                P(x + a, 8, z + b, f'deepslate_tile_stairs[facing={f},half=bottom]'); P(x + 2 * a, 7, z + 2 * b, 'deepslate_tile_slab[type=top]')
            P(x, 8, z, 'deepslate_tiles'); P(x, 9, z, 'deepslate_tile_slab[type=bottom]')
    for a in (-1, 1): occ(a * W_ - 3, a * W_ + 3, -W_ - 3, W_ + 3); occ(-W_ - 3, W_ + 3, a * W_ - 3, a * W_ + 3)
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
def hall(cx, cz, y, r=0):
    """crates hall: temple on a stone platform"""
    fr = Fr(cx, y, cz, r); fr.occ(-19, 19, -16, 20); fr.f(-16, 1, -12, 16, 1, 12, 'stone_bricks'); fr.f(-15, 2, -11, 15, 2, 11, 'polished_andesite'); fr.f(-16, 1, 12, 16, 1, 12, 'polished_andesite')
    for i, zz in ((0, 14), (1, 13), (2, 12)):
        fr.f(-5, 1 + min(i, 1), zz, 5, 1 + min(i, 1), zz, 'polished_andesite_stairs[facing=north,half=bottom]') if i < 2 else None
    fr.f(-5, 1, 13, 5, 1, 13, 'polished_andesite'); fr.f(-5, 1, 14, 5, 1, 14, 'polished_andesite_stairs[facing=north,half=bottom]'); fr.f(-5, 2, 12, 5, 2, 12, 'polished_andesite'); fr.f(-5, 2, 13, 5, 2, 13, 'polished_andesite_stairs[facing=north,half=bottom]')
    fr.f(-13, 2, -9, 13, 2, 9, 'spruce_planks')
    for x in (-13, -9, -4, 4, 9, 13):
        for zz in (-9, -4, 4, 9):
            if abs(x) in (13, 9) or abs(zz) == 9: fr.f(x, 3, zz, x, 9, zz, RED); fr.p(x, 3, zz, 'polished_blackstone'); fr.p(x, 9, zz, 'gold_block')
    fr.f(-13, 3, -9, 13, 8, -9, 'white_concrete'); fr.f(-13, 5, -9, 13, 5, -9, RED)
    for s in (-1, 1): fr.f(s * 13, 3, -9, s * 13, 8, -4, 'white_concrete'); fr.f(s * 13, 3, -4, s * 13, 9, -4, RED)
    for x in (-13, -9, -4, 4, 9, 13): fr.f(x, 3, -9, x, 9, -9, RED)
    for zz in (-9, 9): fr.f(-14, 9, zz, 14, 9, zz, RED); 
    for x in (-13, 13): fr.f(x, 9, -10, x, 9, 10, RED)
    fr.f(-14, 10, -10, 14, 10, 10, 'dark_oak_planks')
    for q in range(-14, 15):
        for zz in (-10, 10): fr.pa(q, 9, zz, 'dark_oak_stairs[facing=%s,half=top]' % ('north' if zz > 0 else 'south'))
    rail(fr, -15, 15, -11, 11, 3, skip=lambda x, z: z == 11 and abs(x) <= 5)
    fr.roof(-18, 18, -14, 14, 9, TILE, 'irimoya', 'x', gable=6, pk='temple', lift=5, ridge='polished_deepslate', orn='gold_block', cap='deepslate_tile_wall', beam=RED)
    for x in (-9, 0, 9):
        for zz in (-5, 5): lan(*(lambda q: (q[0], fr.y + 9, q[1]))(fr.m(x, zz)), 2)
    fr.f(-12, 6, -9, 12, 8, -9, PANEL)
    for x in range(-12, 13, 4): fr.f(x, 6, -9, x, 8, -9, RED)
    # crate plinths
    for i, x in enumerate((-10, -6, -2, 2, 6, 10)): fr.p(x, 3, -5, 'polished_blackstone')
    fr.f(-1, 3, -8, 1, 3, -8, 'gold_block'); fr.f(-2, 3, -8, -2, 5, -8, RED); fr.f(2, 3, -8, 2, 5, -8, RED); fr.p(0, 4, -8, 'lantern[hanging=false]')
def teahouse(cx, cz, y, r=0):
    """on stilts over the water, thatched"""
    fr = Fr(cx, y, cz, r); fr.occ(-8, 8, -7, 7); fr.f(-7, 0, -6, 7, 0, 6, 'spruce_planks')
    for x in (-7, 0, 7):
        for zz in (-6, 6): fr.f(x, -7, zz, x, -1, zz, 'dark_oak_log[axis=y]')
    rail(fr, -7, 7, -6, 6, 1, 'spruce_fence', skip=lambda x, z: abs(z) <= 1 and x == 7 or abs(x) <= 1 and z == 6)
    walls(fr, -5, 5, -4, 4, 1, 4, post='spruce_log[axis=y]', beam='spruce_planks', step=5, win='white_stained_glass_pane', winh=(1, 2), low='spruce_planks'); fr.f(-4, 1, -3, 4, 4, 3, 'air')
    fr.f(-1, 1, 4, 1, 3, 4, 'air'); fr.f(5, 1, -1, 5, 3, 1, 'air'); fr.f(-4, 0, -3, 4, 0, 3, 'birch_planks'); fr.p(0, 1, 0, 'spruce_slab[type=bottom]'); lan(fr.m(0, 0)[0], fr.y + 4, fr.m(0, 0)[1])
    fr.roof(-8, 8, -7, 7, 4, THATCH, 'irimoya', 'x', gable=4, pk='temple', lift=3, ridge='dark_oak_planks', orn='dark_oak_planks', cap=None, beam='spruce_planks', wallm='birch_planks')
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
