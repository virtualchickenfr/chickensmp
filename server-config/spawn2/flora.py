from arch import *
RN = np.random.default_rng(123)
def leafblob(cx, cy, cz, rx, ry, s, dens=.86, hang=.0):
    for x in range(int(-rx - 1), int(rx + 2)):
        for z in range(int(-rx - 1), int(rx + 2)):
            q = (x / rx) ** 2 + (z / rx) ** 2
            if q > 1.1: continue
            for y in range(int(-ry - 1), int(ry + 2)):
                e = q + (y / (ry if y > 0 else ry * .7)) ** 2
                if e < .72 or (e < 1.05 and RN.random() < dens * (1.25 - e) * 2): PA(cx + x, cy + y, cz + z, s)
            if hang and .3 < q < 1 and RN.random() < hang:
                y = int(-ry * .7 * math.sqrt(max(0, 1 - q))) - 1
                for k in range(1 + int(RN.random() * 2.2)): PA(cx + x, cy + y - k, cz + z, s)
def limb(p, q, wood, r=0):
    p, q = np.array(p, float), np.array(q, float); n = int(max(abs(q - p)) * 1.5) + 1
    for i in range(n + 1):
        c = p + (q - p) * i / n; rr = r * (1 - .5 * i / n)
        for x in range(-int(rr + .5), int(rr + .5) + 1):
            for z in range(-int(rr + .5), int(rr + .5) + 1):
                if x * x + z * z <= rr * rr + .3: P(round(c[0]) + x, round(c[1]), round(c[2]) + z, wood)
CH = 'cherry_leaves[distance=1,persistent=true,waterlogged=false]'; SP = 'spruce_leaves[distance=1,persistent=true,waterlogged=false]'
def petals(x, z, r, d=.55):
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            q = math.hypot(a, b) / r
            if q < 1 and RN.random() < d * (1 - q * .8):
                y = h(x + a, z + b)
                if y > -90 and Q(x + a, y, z + b).startswith(('grass_block', 'moss')) and air(x + a, y + 1, z + b): P(x + a, y + 1, z + b, f'pink_petals[facing={pick(*DIR)},flower_amount={int(RN.integers(1, 5))}]')
def cherry(x, z, size=1, y=None, pet=True):
    """size 0..3; the crown is built from clouds at different heights, one in four trees weeps"""
    y = h(x, z) + 1 if y is None else y; W_ = 'cherry_wood[axis=y]'; th = 4 + round(size * 1.7) + int(RN.integers(0, 2)); a0 = RN.random() * 6.3; weep = RN.random() < .25; hg = .5 if weep else .13
    top = (x + round(math.cos(a0) * size * .8), y + th, z + round(math.sin(a0) * size * .8)); mid = (x - round(math.cos(a0) * size * .5), y + th // 2, z - round(math.sin(a0) * size * .5)); r0 = 0 if size < 2 else .9
    limb((x, y - 1, z), mid, W_, r0); limb(mid, top, W_, r0 * .8)
    if size > 1:
        for a in range(4): P(x + round(math.cos(a0 + a * 1.57) * 1.4), y, z + round(math.sin(a0 + a * 1.57) * 1.4), W_)
    leafblob(top[0], top[1] + 2 + size // 2, top[2], 2.3 + size * .75, 2.0 + size * .45, CH, hang=.1)
    n = 3 + size + int(RN.integers(0, 2))
    for i in range(n):
        an = a0 + 6.283 * i / n + RN.random() * .5; le = 2.2 + size * 1.35 + RN.random() * 1.4; dy = [-.32, .02, -.14, .1][i % 4] * th + RN.random(); e = (top[0] + math.cos(an) * le, max(top[1] + dy, y + 4.2 + size * .5), top[2] + math.sin(an) * le)
        limb((top[0], top[1] - 1 + min(dy, 0) * .6, top[2]), e, W_); r = 1.9 + size * .5 + RN.random() * .8; leafblob(round(e[0]), round(e[1]) + 1, round(e[2]), r, r * .72, CH, hang=hg)
        if weep:
            for _ in range(3 + size * 2):
                u = RN.random() * 6.3; q = RN.random() * r; bx, bz = round(e[0] + math.cos(u) * q), round(e[2] + math.sin(u) * q); b0 = round(e[1])
                for k in range(2 + int(RN.random() * (2 + size))): PA(bx, b0 - k, bz, CH) if b0 - k > y + 2 and RN.random() < .8 else None
    if pet: petals(x, z, 5 + size * 2)
def oldcherry(x, z):
    """the big one on the lake island"""
    y = h(x, z) + 1; W_ = 'cherry_wood[axis=y]'
    for a in range(9):
        an = a * .7; limb((x, y + 2, z), (x + math.cos(an) * 6, y - 1, z + math.sin(an) * 6), W_, .8)
    limb((x, y - 1, z), (x + 1, y + 8, z), W_, 2.4); limb((x + 1, y + 8, z), (x - 1, y + 15, z + 1), W_, 1.6)
    for i in range(9):
        an = i * .698 + RN.random() * .3; le = 10 + RN.random() * 5; b = y + 7 + (i % 3) * 3; m = (x + math.cos(an) * le * .55, b + 3, z + math.sin(an) * le * .55); e = (x + math.cos(an) * le, b + 3 + RN.random() * 2, z + math.sin(an) * le)
        limb((x, b, z), m, W_, 1); limb(m, e, W_, .4)
        for p, r in ((m, 4.2), (e, 5.0)): leafblob(round(p[0]), round(p[1]) + 2, round(p[2]), r + RN.random(), 2.4, CH, hang=.22)
        for j in (-1, 1):
            q = (e[0] + math.cos(an + j * 1.1) * 4, e[1] + 1, e[2] + math.sin(an + j * 1.1) * 4); limb(e, q, W_); leafblob(round(q[0]), round(q[1]) + 1, round(q[2]), 3.6, 2, CH, hang=.25)
    leafblob(x - 1, y + 19, z + 1, 7, 3.4, CH, hang=.1); leafblob(x + 2, y + 16, z - 2, 8, 3, CH, hang=.1); petals(x, z, 11, .9)
    for i in range(6): an = i * 1.05 + .4; lan(round(x + math.cos(an) * 7), y + 9 + i % 2, round(z + math.sin(an) * 7), 2 + i % 3) if not air(round(x + math.cos(an) * 7), y + 10 + i % 2, round(z + math.sin(an) * 7)) else None
def pine(x, z, size=1, y=None):
    y = h(x, z) + 1 if y is None else y; a = RN.random() * 6.3; W_ = 'spruce_wood[axis=y]'; ht_ = 6 + size * 3; p = [x, y - 1, z]
    pts = [(x + math.sin(i / ht_ * 3.4) * 1.6 * math.cos(a), y - 1 + i, z + math.sin(i / ht_ * 3.4) * 1.6 * math.sin(a)) for i in range(ht_ + 1)]
    for i in range(ht_): limb(pts[i], pts[i + 1], W_, .8 if size > 1 and i < ht_ // 3 else 0)
    k = 2 + size
    for i in range(k):
        t = .42 + .5 * i / k; q = pts[int(ht_ * t)]; an = a + i * 2.4; le = (2.6 + size) * (1.15 - t * .6); e = (q[0] + math.cos(an) * le, q[1] + .6, q[2] + math.sin(an) * le); limb(q, e, W_)
        r = (2.2 + size * .7) * (1.2 - t * .4); leafblob(round(e[0]), round(e[1]) + 1, round(e[2]), r, 1.1, SP, .8)
    e = pts[-1]; leafblob(round(e[0]), round(e[1]) + 1, round(e[2]), 2.4 + size * .6, 1.5, SP, .8)
def bamboo(x, z):
    y = h(x, z) + 1; n = int(RN.integers(9, 16))
    if not air(x, y, z) or not on(x, z) or wet(x, z): return
    P(x, y - 1, z, 'podzol')
    for i in range(n):
        lv = 'large' if i >= n - 3 else 'small' if i >= n - 5 else 'none'; PA(x, y + i, z, f'bamboo[age=1,leaves={lv},stage=1]')
def rock(x, z, r, y=None, moss=True):
    y = h(x, z) if y is None else y; ph = RN.random() * 6
    for a in range(-int(r) - 1, int(r) + 2):
        for b in range(-int(r) - 1, int(r) + 2):
            for c in range(-1, int(r * .9) + 2):
                e = (a / r) ** 2 + (b / (r * .8)) ** 2 + (c / (r * .8)) ** 2 + .22 * math.sin(a * 1.7 + ph) + .18 * math.cos(b * 2.1 + c + ph)
                if e < .95: P(x + a, y + c, z + b, ROCK_M)
def green(mask, d=.2, flowers=.02):
    """grass, ferns, bushes and flowers on free grass blocks"""
    for a, b in np.argwhere(mask):
        x, z = a - C, b - C; r = RN.random()
        if r > d + flowers: continue
        y = h(x, z)
        if not Q(x, y, z).startswith(('grass_block', 'moss', 'podzol')) or not air(x, y + 1, z): continue
        if r < d:
            k = RN.random()
            if k < .68: P(x, y + 1, z, 'short_grass')
            elif k < .82: P(x, y + 1, z, 'fern')
            elif k < .92 and air(x, y + 2, z): P(x, y + 1, z, 'tall_grass[half=lower]'); P(x, y + 2, z, 'tall_grass[half=upper]')
            else: P(x, y + 1, z, 'bush')
        else: P(x, y + 1, z, pick('azure_bluet', 'white_tulip', 'pink_tulip', 'oxeye_daisy', 'lily_of_the_valley', 'azalea', 'flowering_azalea', 'pink_tulip', 'allium'))
SETS = {'stone': ('stone_bricks', 5, 'polished_andesite', 4, 'andesite', 3, 'cobblestone', 2, 'mossy_stone_bricks', 1, 'gravel', 1), 'gravel': ('gravel', 5, 'dirt_path', 3, 'andesite', 1, 'coarse_dirt', 2), 'wild': ('dirt_path', 5, 'coarse_dirt', 3, 'gravel', 2, 'rooted_dirt', 1)}
def path(pts, w, kind='gravel', step='stone_brick_slab', o=True):
    c = spline(pts, 900) if len(pts) > 2 else np.linspace(pts[0], pts[1], 400); done = {}
    for x, z in c:
        for a in range(int(x - w - 2), int(x + w + 3)):
            for b in range(int(z - w - 2), int(z + w + 3)):
                d = math.hypot(a - x, b - z)
                if d <= w + 1.5: done[(a, b)] = min(d, done.get((a, b), 9))
    P_ = set()
    for (a, b), d in done.items():
        if not on(a, b) or wet(a, b): continue
        lim = w + .9 * float(T.n3[a + C, b + C]) * .6
        if d > lim: continue
        y = h(a, b)
        if not Q(a, y, b).startswith(('grass', 'dirt', 'moss', 'podzol', 'coarse', 'stone', 'andesite', 'mossy_cobble')) : continue
        if d > lim - 1 and RN.random() < .4: continue
        P(a, y, b, EDGE_M if d > lim - .9 and kind != 'stone' else MKP[kind]); P_.add((a, b))
        for q in range(1, 4):
            if any(k in Q(a, y + q, b) for k in ('grass', 'petals', 'fern', 'tulip', 'bush', 'azalea', 'daisy', 'leaves')): P(a, y + q, b, 'air')
        if o: OCC[a + C, b + C] = True
    for a, b in P_:
        y = h(a, b)
        if any((a + i, b + j) in P_ and h(a + i, b + j) == y + 1 for i, j in DIR.values()) and air(a, y + 1, b): P(a, y + 1, b, step + '[type=bottom]')
    return P_
import sys; T = sys.modules['terra']
def free(x, z, r):
    if not on(x, z): return False
    a, b = int(x) + C, int(z) + C; r = int(r); s = (slice(max(a - r, 0), a + r + 1), slice(max(b - r, 0), b + r + 1)); return not OCC[s].any() and T.isl[s].all() and not (T.WAT[s] > -90).any()
def scatter(mask, n, gap, fn, clear=2, tries=60):
    """n things at least `gap` apart on free ground"""
    c = np.argwhere(mask); done = []
    for _ in range(n * tries):
        if len(done) >= n or not len(c): break
        a, b = c[int(RN.integers(len(c)))] - C
        if any((a - p) ** 2 + (b - q) ** 2 < gap * gap for p, q in done) or not free(a, b, clear): continue
        done.append((a, b)); fn(int(a), int(b))
    return done
