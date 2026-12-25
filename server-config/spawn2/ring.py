# ================================================================ PvP ring
OUTER = (T.DW > 5) & (T.EDGE > 6) & (T.mt < .05)
loop = [[(0, 98), (6, 112), (30, 122), (62, 124), (92, 112), (110, 92), (112, 74), (102, 60), (99, 30), (98, 14)], [(98, 14), (100, -10), (104, -40), (110, -70), (112, -92)], [(108, -114), (98, -128), (100, -146)], [(-98, 14), (-108, -4), (-116, -34), (-112, -70), (-98, -100), (-66, -116), (-30, -116), (-8, -122)],
        [(-98, 14), (-112, 30), (-122, 50), (-124, 66)], [(-116, 96), (-96, 116), (-66, 126), (-34, 122), (-10, 112), (0, 98)]]
for q in loop: path(q, 2.2, 'wild', 'cobblestone_slab')
arched(112, -110, 112, -94, 2, 2, y=h(112, -90) + 1, cap=None); arched(-126, 68, -112, 92, 2, 2) if False else None
def bridge(p, q, w=2, rise=2.2):
    """slanted red bridge between two free points"""
    n = int(math.hypot(q[0] - p[0], q[1] - p[1]) * 2); ya, yb = h(*p), h(*q); dx, dz = (q[0] - p[0]) / n, (q[1] - p[1]) / n; l = math.hypot(dx, dz)
    for i in range(n + 1):
        t = i / n; Tt = int(round(2 * (ya + 1 + (yb - ya) * t + rise * math.sin(math.pi * t))))
        for o in np.arange(-w, w + .3, .5):
            x, z = round(p[0] + dx * i - dz / l * o), round(p[1] + dz * i + dx / l * o)
            if abs(o) < w - .3: P(x, (Tt - 1) // 2 if Tt % 2 else Tt // 2 - 1, z, 'mangrove_slab[type=bottom]' if Tt % 2 else 'mangrove_planks')
            elif abs(o) > w - .1: P(x, Tt // 2 - 1, z, RED); P(x, Tt // 2, z, RED if i % 10 == 0 else 'mangrove_fence')
bridge((-122, 70), (-108, 92))
# --- west: broken shrine in the wood
def ruin(x, z, r):
    f = Fr(x, h(x, z) + 1, z, r); torii(f, 4, 8, 1, plaque=False)
    for a in range(-9, 10):
        for b in range(0, 4):
            if RN.random() < .3 + b * .1: a_, b_ = f.m(a, b); [P(a_, y, b_, 'air') for y in range(f.y + 4, f.y + 12)] if a > 1 else None
ruin(-132, -12, 1); f = Fr(-142, h(-142, -12), -12, 3)
for a in range(-7, 8):
    for b in range(-6, 7):
        x, z = -142 + a, -12 + b; y = h(-142, -12)
        for q in range(h(x, z), y + 1): P(x, q, z, WALL_M)
        if (abs(a) == 7 or abs(b) == 6) and RN.random() < .75:
            for q in range(1, 2 + int(RN.integers(0, 4))): P(x, y + q, z, 'dark_oak_log[axis=y]' if (a + b) % 5 == 0 else mix('white_concrete', 3, 'mossy_cobblestone', 2, 'cobblestone', 1))
        if abs(a) in (3,) and abs(b) in (3,): F(x, y + 1, z, x, y + 3 + int(RN.integers(0, 4)), z, 'stripped_mangrove_log[axis=y]')
occ(-151, -126, -22, -2)
# --- north-west: lantern graveyard
for i in range(26):
    x, z = -112 + int(RN.integers(-16, 17)), -118 + int(RN.integers(-14, 15))
    if free(x, z, 1): 
        if i % 3: P(x, h(x, z) + 1, z, 'polished_andesite'); P(x, h(x, z) + 2, z, mix('andesite_wall', 2, 'stone_brick_wall', 1)); occ(x, x, z, z)
        else: toro(x, h(x, z) + 1, z, i % 2 == 0); occ(x, x, z, z)
# --- south: army camp with cloth walls and a watch tower
def cloth(x0, z0, x1, z1, col='white'):
    n = int(max(abs(x1 - x0), abs(z1 - z0)))
    for i in range(n + 1):
        x, z = round(x0 + (x1 - x0) * i / n), round(z0 + (z1 - z0) * i / n); y = h(x, z) + 1
        if not on(x, z): continue
        for q in range(4): P(x, y + q, z, 'dark_oak_fence' if i % 6 == 0 else (col + '_wool' if q in (0, 1, 2) and not (q == 1 and i % 6 == 3) else 'blue_wool' if q == 1 else 'air'))
        if i % 6 == 0: P(x, y + 4, z, 'dark_oak_fence')
        elif q: P(x, y + 3, z, 'dark_oak_slab[type=bottom]') if False else None
CXx, CZz = -26, 146
for a in range(7):
    an = math.radians(-60 + a * 40); an2 = math.radians(-60 + (a + 1) * 40)
    if a in (1, 4): continue
    cloth(CXx + 14 * math.cos(an), CZz + 11 * math.sin(an), CXx + 14 * math.cos(an2), CZz + 11 * math.sin(an2))
def tower(x, z, hh_=11):
    y = h(x, z) + 1; occ(x - 4, x + 4, z - 4, z + 4)
    for a in (-2, 2):
        for b in (-2, 2): F(x + a, y - 3, z + b, x + a, y + hh_ + 3, z + b, 'spruce_log[axis=y]')
    for q in (3, 7):
        for a in range(-2, 3): PA(x + a, y + q, z - 2, 'spruce_log[axis=x]'); PA(x + a, y + q, z + 2, 'spruce_log[axis=x]'); PA(x - 2, y + q, z + a, 'spruce_log[axis=z]'); PA(x + 2, y + q, z + a, 'spruce_log[axis=z]')
    F(x - 3, y + hh_, z - 3, x + 3, y + hh_, z + 3, 'spruce_planks'); rail(Fr(x, 0, z), -3, 3, -3, 3, y + hh_ + 1, 'spruce_fence')
    for q in range(0, hh_ + 1): P(x, y + q, z - 1, f'ladder[facing=south]'); P(x, y + q, z - 2, 'spruce_log[axis=y]')
    P(x, y + hh_, z - 1, 'ladder[facing=south]'); roof(x - 4, x + 4, z - 4, z + 4, y + hh_ + 3, THATCH, 'hip', 'x', pk='house', lift=2); lan(x, y + hh_ + 4, z) if Q(x, y + hh_ + 5, z) != 'air' else None
tower(-46, 140); tower(128, 84); tower(-128, -76)
for x, z in ((-20, 142), (-30, 149), (-24, 151)): 
    y = h(x, z) + 1; P(x, y, z, 'campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]'); P(x + 1, y, z, 'spruce_log[axis=z]'); P(x - 1, y, z, 'spruce_log[axis=z]')
occ(CXx - 15, CXx + 15, CZz - 12, CZz + 12)
def nobori(x, z, c):
    y = h(x, z) + 1; F(x, y, z, x, y + 7, z, 'dark_oak_fence'); F(x + 1, y + 3, z, x + 1, y + 6, z, c + '_wool'); P(x + 1, y + 5, z, 'white_wool'); P(x + 1, y + 7, z, 'dark_oak_fence')
for i, (x, z) in enumerate(((-12, 118), (12, 118), (-14, 130), (14, 130), (-108, 10), (-108, 20), (108, 8), (108, 22))): 
    if on(x, z): nobori(x, z, 'red' if i % 2 else 'blue')
# --- south-east: sumo ring and bamboo forest
SX, SZ = 48, 142; y = h(SX, SZ) + 1; occ(SX - 11, SX + 11, SZ - 11, SZ + 11)
for x in range(-10, 11):
    for z in range(-10, 11):
        d = math.hypot(x, z)
        if d < 10.2:
            for q in range(h(SX + x, SZ + z), y): P(SX + x, q, SZ + z, 'packed_mud')
            for q in range(y, y + 12): P(SX + x, q, SZ + z, 'air') if Q(SX + x, q, SZ + z) != 'air' else None
        if d < 8.3: P(SX + x, y, SZ + z, 'packed_mud' if d > 7.2 else 'smooth_sandstone' if d > 6.2 else 'hay_block[axis=x]' if d > 5.3 else 'smooth_sandstone')
        elif d < 9.4: P(SX + x, y, SZ + z, 'mud_brick_slab[type=bottom]')
for a, c in (((-8, -8), 'blue'), ((8, -8), 'red'), ((8, 8), 'white'), ((-8, 8), 'black')): F(SX + a[0], y - 1, SZ + a[1], SX + a[0], y + 7, SZ + a[1], c + '_concrete')
roof(SX - 10, SX + 10, SZ - 10, SZ + 10, y + 7, THATCH, 'irimoya', 'x', gable=5, pk='temple', lift=3, ridge='dark_oak_planks', orn='gold_block', beam='gold_block')
for x in range(-8, 9):
    for z in (-8, 8): PA(SX + x, y + 7, SZ + z, 'mangrove_planks'); PA(SX + z, y + 7, SZ + x, 'mangrove_planks')
bam = OUTER & (np.hypot(T.X - 118, T.Z - 112) < 34 + 5 * T.n2)
for a, b in np.argwhere(bam):
    if RN.random() < .20 and not OCC[a, b]: bamboo(a - C, b - C)
bam2 = T.INN & (np.hypot(T.X - 82, T.Z + 24) < 13)
for a, b in np.argwhere(bam2):
    if RN.random() < .22 and free(a - C, b - C, 1): bamboo(a - C, b - C)
# --- east: farm at the rice terraces
for a, b in np.argwhere(T.RICE):
    x, z = a - C, b - C; y = h(x, z)
    if RN.random() < .16 and Q(x, y, z).startswith('water') and air(x, y + 1, z): f = pick(*DIR); P(x, y - 1, z, 'clay'); P(x, y, z, f'small_dripleaf[facing={f},half=lower,waterlogged=true]'); P(x, y + 1, z, f'small_dripleaf[facing={f},half=upper,waterlogged=false]')
for x, z, r in ((112, 74, 0), (124, 74, 0)):
    y = max(h(x + a, z + b) for a in (-5, 0, 5) for b in (-8, 0)); 
    for a in range(-7, 8):
        for b in range(-11, 4):
            for q in range(h(x + a, z + b), y + 1): P(x + a, q, z + b, 'grass_block' if q == y else 'dirt')
    house(x, y, z, r, 5, 8, 1, 'cyan', THATCH, 1, False)
# --- mountain: shrine on a ledge, crater
a0 = [(100, -146), (84, -168), (56, -184)] if False else None
pts = []; an = .1
for i in range(150):       # path spiralling up
    r = 40 - i * .235; x, z = T.MX + math.cos(an) * r, T.MZ + math.sin(an) * r; an += 1.25 / r
    if on(x, z) and max(abs(x), abs(z)) > 97: pts.append((x, z))
prev = None
for x, z in pts:
    y = h(x, z); y = y if prev is None else max(min(y, prev + 1), prev - 1); prev = y
    for a in range(-1, 2):
        for b in range(-1, 2):
            X_, Z_ = round(x + a), round(z + b)
            if not on(X_, Z_): continue
            for q in range(min(h(X_, Z_), y - 1), y + 1): P(X_, q, Z_, GRAV_M)
            for q in range(y + 1, y + 5): P(X_, q, Z_, 'air')
sx, sz = pts[-1]; sy = prev
for a in range(-6, 7):
    for b in range(-6, 7):
        x, z = round(sx) + a, round(sz) + b
        if math.hypot(a, b) < 6.5:
            for q in range(min(sy, h(x, z)) - 4, sy + 1): P(x, q, z, WALL_M)
            for q in range(sy + 1, sy + 12): P(x, q, z, 'air')
torii(Fr(round(sx), sy + 1, round(sz), 0), 3, 6, 1); toro(round(sx) - 4, sy + 1, round(sz) + 3); toro(round(sx) + 4, sy + 1, round(sz) + 3)
# --- woods
sz_ = lambda: int(RN.choice(4, p=(.22, .38, .28, .12)))
scatter(OUTER & (T.X < -96) & (T.Z < 60), 34, 9, lambda x, z: pine(x, z, 2 if RN.random() < .5 else 1), 3)
scatter(OUTER & (T.X < 30) & (T.Z < -96), 22, 10, lambda x, z: cherry(x, z, sz_()), 3)
scatter(OUTER & (T.X < -96), 10, 12, lambda x, z: cherry(x, z, sz_()), 3)
scatter(OUTER & (T.Z > 96) & (T.X < 80), 14, 12, lambda x, z: cherry(x, z, sz_()), 3); scatter(OUTER & (T.Z > 96) & (T.X < 80), 12, 12, lambda x, z: pine(x, z, 1), 3)
scatter(OUTER & (T.X > 96) & (T.Z < -10), 16, 10, lambda x, z: pine(x, z, 1 + (RN.random() < .5)), 3); scatter(OUTER & (T.X > 96) & (T.Z < 90), 10, 11, lambda x, z: cherry(x, z, sz_()), 3)
scatter(OUTER, 70, 11, lambda x, z: rock(x, z, 1.4 + RN.random() * 2.2), 2); scatter(OUTER, 26, 18, lambda x, z: toro(x, h(x, z) + 1, z), 1)
# trees at the rim
scatter((T.EDGE > 3) & (T.EDGE < 8) & (T.DW > 5) & (T.mt < .05), 26, 16, lambda x, z: pine(x, z, 1), 1)
# rocky lip at the rim, so nobody walks off by accident
nr = fbm((W, L), 7, 2, 44)
for a, b in np.argwhere(T.isl & (T.EDGE <= 1.6) & (T.WAT == -99) & (T.mt < .3)):
    x, z = a - C, b - C; y = h(x, z)
    for q in range(1, 3 + int(nr[a, b] > .7)): PA(x, y + q, z, ROCK_M)
hr = T.isl & (T.EDGE > 1.6) & (T.EDGE <= 3) & (T.WAT == -99) & (T.mt < .1) & (nr > .75)
for a, b in np.argwhere(hr): x, z = a - C, b - C; PA(x, h(x, z) + 1, z, ROCK_M)
green((T.DW > 3) & (T.mt < .25) & ~OCC & (T.WAT == -99), .17, .015)
# --- waterfalls over the rim
for mask in (T.RIVER, T.RIV2):
    e = ndimage.binary_dilation(~T.isl) & mask
    for a, b in np.argwhere(e):
        x, z = a - C, b - C; l = T.WAT[a, b]
        for i, j in DIR.values():
            if not on(x + i, z + j):
                for y in range(l, -86 + 1, -1): P(x + i, y, z + j, 'water[level=8]') if air(x + i, y, z + j) else None
# --- little islands around the big one
def islet(cx, cy, cz, r, what):
    for x in range(-r - 1, r + 2):
        for z in range(-r - 1, r + 2):
            d = math.hypot(x, z) / r + .10 * math.sin(3 * math.atan2(z, x) + r)
            if d > 1: continue
            t = int(round(1.2 * (1 - d))); lo = -int(round((1 - max(d, 0) ** 1.6) * r * 1.35 + 1 + RN.random() * 1.5))
            for y in range(lo, t + 1): P(cx + x, cy + y, cz + z, 'grass_block' if y == t else 'dirt' if y > t - 3 else ROCK_M if y > -r * .6 else 'deepslate')
    y = cy + 2
    if what == 'cherry': cherry(cx, cz, 2, y, False)
    if what == 'pine': pine(cx, cz, 2, y); toro(cx + 4, y, cz + 3)
    if what == 'torii': torii(Fr(cx, y, cz, 1), 3, 6, 1); toro(cx + 3, y - 0, cz + 5); cherry(cx - 6, cz + 5, 1, y - 1, False)
for q in ((168, 6, 158, 15, 'cherry'), (-170, 14, 160, 12, 'pine'), (-166, -8, -164, 14, 'torii'), (176, 22, -172, 13, 'cherry'), (140, -22, 180, 8, 'pine'), (-186, 26, 118, 8, 'cherry')): islet(*q)
log('ring')
