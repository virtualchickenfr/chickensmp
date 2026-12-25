from base import *
from scipy.interpolate import splprep, splev
AREA = 35721 * 3
X, Z = np.meshgrid(np.arange(W) - C, np.arange(L) - C, indexing='ij'); X = X.astype(float); Z = Z.astype(float)
RR = np.hypot(X, Z); TH = np.arctan2(Z, X)
n1 = fbm((W, L), 60, 3, 3); n2 = fbm((W, L), 14, 3, 4); n3 = fbm((W, L), 5, 2, 5); n4 = fbm((W, L), 34, 3, 9)
rim = 1 + .045 * np.sin(3 * TH + 1.1) + .035 * np.sin(5 * TH + 2.4) + .02 * np.sin(9 * TH) + .022 * n1 + .010 * n2
k = 184.0
for _ in range(20):
    isl = RR < k * rim; k *= math.sqrt(AREA / isl.sum())
isl = RR < k * rim; lab, nn = ndimage.label(isl); isl = lab == lab[C, C]; isl = ndimage.binary_fill_holes(isl)
EDGE = ndimage.distance_transform_edt(isl)
WALL = 92
INN = (np.abs(X) <= WALL) & (np.abs(Z) <= WALL)
DW = np.maximum(np.maximum(np.abs(X), np.abs(Z)) - WALL, 0)       # distance outside the wall
def sm(a, b, v): t = np.clip((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def bump(cx, cz, r0, r1): return 1 - sm(r0, r1, np.hypot(X - cx, Z - cz))
hh = np.zeros((W, L))
# PvP ring: rolling hills, sinking at the rim
ring = sm(5, 20, DW); hh += ring * (2.2 + 3.4 * n1 + 1.6 * n4 + .7 * n2)
# the mountain in the north
MX, MZ, MR = 46, -137, 53
dm = np.hypot(X - MX, Z - MZ) + 2.6 * n2 + 1.0 * n3; mt = np.clip(1 - dm / MR, 0, 1); mount = np.minimum(68 * mt ** 1.33, 53 + .6 * n2)
hh = np.maximum(hh * (1 - sm(0, .35, mt)), 0) * (mt > 0) + hh * (mt <= 0) + mount * sm(0, 6, DW)
mount0 = np.hypot(X - MX, Z - MZ); hh -= np.where((mt > 0) & (mount0 < 6.5), np.minimum(6.5 - mount0, 4), 0)
# hills inside
PAG = (-64, -34); hh += INN * 9 * bump(*PAG, 13, 27)
hh += INN * 1.0 * sm(.3, 1.2, n4) * (1 - bump(0, 14, 24, 34)) * (np.abs(Z - 14) > 9) * (np.abs(X) > 9)
hh -= np.where(DW > 0, 5 * (1 - sm(0, 12, EDGE)) , 0)
HT = np.round(hh).astype(int)
# castle terrace: flat, with retaining walls
TX, TZ0, TZ1, TH_ = 41, -89, -39, 6
ter = (np.abs(X) <= TX) & (Z >= TZ0) & (Z <= TZ1); HT[ter] = TH_
near = (~ter) & INN & (np.abs(X) <= TX + 5) & (Z <= TZ1 + 14); HT[near & (Z > TZ1)] = 0
FLAT = np.zeros((W, L), bool)
def flat(x0, x1, z0, z1, h=0):
    s = (slice(x0 + C, x1 + C + 1), slice(z0 + C, z1 + C + 1)); HT[s] = h; FLAT[s] = True
def disc(cx, cz, r, h=0): m = np.hypot(X - cx, Z - cz) <= r; HT[m] = h; FLAT[m] = True; return m
disc(0, 14, 25); flat(23, 91, -1, 31); flat(-92, -23, 8, 20); flat(-7, 7, 36, 92); disc(0, 62, 14); flat(33, 73, 36, 82)
for a in (-1, 1): flat(*(sorted((a * 86, a * 98))), -98, 98); flat(-98, 98, *(sorted((a * 86, a * 98)))) if a > 0 else None
flat(-98, 98, -98, -90)
HT[(np.hypot(X - PAG[0], Z - PAG[1]) <= 12)] = 9
# water -------------------------------------------------------------------------------------------
WAT = np.full((W, L), -99); DEP = np.zeros((W, L), int)
def pool(mask, level, depth):
    """depth grows with the distance to the shore"""
    d = ndimage.distance_transform_edt(mask); WAT[mask] = level; DEP[mask] = np.minimum(np.ceil(d[mask] / 1.6).astype(int), depth)
    sh = ndimage.binary_dilation(mask, iterations=2) & ~mask & ~FLAT; HT[sh] = np.clip(HT[sh], level, level + 1)
w_ = 2.2 * n2 + 1.0 * n3
LAKE = ((X + 53) / 31) ** 2 + ((Z - 57) / 25) ** 2 + .05 * w_ < 1; LAKE &= ~((np.hypot(X + 66, Z - 62) + w_ * .5) < 9.5)   # island for the old cherry tree
MOAT = (np.abs(X) + w_ * .6 < 46) & (Z + w_ * .35 > -26) & (Z + w_ * .35 < -14 + 0 * X); MOAT &= np.hypot(X, Z - 14) > 26
def spline(pts, n=600):
    p = np.array(pts, float).T; t, _ = splprep(p, s=0, k=min(3, len(pts) - 1)); return np.array(splev(np.linspace(0, 1, n), t)).T
def ribbon(pts, w):
    c = spline(pts); d = np.full((W, L), 1e9)
    for x, z in c: 
        a, b = int(x) + C, int(z) + C; r = int(w) + 6; s = (slice(max(a - r, 0), a + r), slice(max(b - r, 0), b + r)); d[s] = np.minimum(d[s], np.hypot(X[s] - x, Z[s] - z))
    return d
BROOK = ribbon([(-42, -19), (-50, -10), (-44, 2), (-47, 14), (-41, 26), (-46, 40)], 3) + .35 * n3 < 2.6
RIV = ribbon([(-78, 66), (-92, 70), (-106, 76), (-122, 92), (-133, 116), (-140, 150)], 5)
RIVER = (RIV + .5 * n3 < 4.6 + .02 * np.maximum(0, -X - 90)) & isl & (X < -72)
ONSEN = ((X - 66) / 10.5) ** 2 + ((Z + 56) / 8) ** 2 + .05 * w_ < 1
PADDY = []
pool(MOAT & INN, -1, 3); pool(BROOK, -1, 1); pool(LAKE, -1, 7); pool(ONSEN, 0, 2)
bank = ndimage.distance_transform_edt(~RIVER); m = (bank > 0) & (bank < 9) & (X < -93); HT[m] = np.minimum(HT[m], np.round(-1 + bank[m] * .55).astype(int)); pool(RIVER, -1, 2)
# second waterfall: spring at the foot of the mountain, east side
R2 = ribbon([(70, -112), (92, -112), (118, -104), (138, -100), (156, -96), (190, -92)], 4); RIV2 = (R2 + .5 * n3 < 3.4) & isl & (X > 74)
bank = ndimage.distance_transform_edt(~RIV2); m = (bank > 0) & (bank < 10) & (DW > 3); HT[m] = np.minimum(HT[m], np.round(1 + bank[m] * .7).astype(int)); pool(RIV2, 0, 2)
# rice terraces in the east of the ring -------------------------------------------------------------
TER = (((X - 134) / 31) ** 2 + ((Z - 28) / 40) ** 2 + .10 * n4 + .05 * n2 < 1) & (EDGE > 10) & (DW > 7); tv = (X - 104) / 9 + .55 * n4 + .012 * (Z - 27) ** 2 / 9
TL = np.clip(np.floor(tv), 0, 6).astype(int); HT[TER] = TL[TER] + 1
bd, (bi, bj) = ndimage.distance_transform_edt(~TER, return_indices=True); m = (bd > 0) & (bd < 12) & (DW > 1); HT[m] = np.round(HT[bi, bj][m] + (hh[m] - HT[bi, bj][m]) * sm(0, 12, bd[m])).astype(int)
teredge = np.zeros_like(TER)
for ax in (0, 1):
    for s in (1, -1): teredge |= np.roll(TL, s, ax) != TL
teredge = ndimage.binary_dilation(teredge); RICE = TER & ~teredge & ndimage.binary_erosion(TER, iterations=2)
WAT[RICE] = HT[RICE]; DEP[RICE] = 1
# ---------------------------------------------------------------------------- fill
HT = np.where(isl, np.clip(HT, -30, 74), -99)
und = 1 - np.clip(RR / (k * rim), 0, 1); ridge = np.abs(fbm((W, L), 26, 3, 21))
low = 5 + 58 * und ** .62 * (.62 + .30 * ridge) + 5 * n2 * (und > .06) + 2.5 * np.maximum(n3, 0); low = np.maximum(low, 4 + 2 * (EDGE > 3))
low = np.minimum(low, 80); BOT = np.where(isl, np.round(HT * 0 - low).astype(int), 0)
Y = (np.arange(H) - G)[None, :, None]; top = HT[:, None, :]; bot = BOT[:, None, :]
body = isl[:, None, :] & (Y <= top) & (Y >= bot)
nz = fbm((W, H, L), 18, 2, 31); n5 = np.random.default_rng(5).random((W, H, L), np.float32)
V.set(body, 'stone')
V.set(body & (nz > .7), 'andesite'); V.set(body & (nz < -.9), 'tuff'); dpt = Y + 6 * nz
V.set(body & (dpt < -26), 'deepslate'); V.set(body & (dpt < -26) & (nz > .9), 'tuff'); V.set(body & (dpt < -44) & (nz < -.5), 'cobbled_deepslate')
V.set(body & (n5 > .985) & (dpt < -30), 'amethyst_block')
rough = (EDGE < 5) | (mt > .02)
gy, gx = np.gradient(HT.astype(float)); steep = np.hypot(gx, gy) > 1.3
soil = isl & ~rough; 
V.set(body & soil[:, None, :] & (Y > top - 4), 'dirt')
grass = isl & (WAT == -99) & ((EDGE > 2) & (mt < .30) & ~(steep & ~INN) | INN)
idx = np.argwhere(grass)
rn = np.random.default_rng(8).random((W, L))
for a, b in idx:
    h = HT[a, b] + G; g = n2[a, b] + .6 * n4[a, b]
    s = 'grass_block' if g < 1.5 or rn[a, b] < .3 or INN[a, b] else 'podzol' if g < 2.1 else 'coarse_dirt'
    V.v[a, h, b] = V.id(s); V.v[a, h - 1, b] = V.id('dirt')
# mountain skin: rock, scree, snow
for a, b in np.argwhere(isl & (mt >= .02) & (DW > 1)):
    h = HT[a, b]; q = h + 4 * n2[a, b] + 2 * n3[a, b]; lo = min(h, *(HT[a + i, b + j] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if HT[a + i, b + j] > -90))
    for y in range(max(lo - 1, h - 14), h + 1):
        st_ = q + 5 * math.sin(math.atan2(b - C - MZ, a - C - MX) * 9 + 2 * n4[a, b]) + 3 * n3[a, b]          # snow runs down in streaks
        if st_ > 37 or q > 45: s = 'snow_block' if rn[a, b] > .05 else 'packed_ice'
        elif st_ > 33: s = mix('snow_block', 1, 'andesite', 2, 'tuff', 1)
        elif q > 22: s = mix('cobbled_deepslate', 4, 'tuff', 4, 'deepslate', 3, 'andesite', 1)
        elif q > 13: s = mix('tuff', 4, 'andesite', 3, 'cobbled_deepslate', 2, 'stone', 2)
        elif q > 8: s = 'grass_block' if y == h and rn[a, b] < .5 else mix('stone', 3, 'andesite', 2, 'mossy_cobblestone', 2)
        else: s = 'grass_block' if y == h else mix('mossy_cobblestone', 2, 'stone', 2, 'andesite', 1)
        V.v[a, y + G, b] = V.id(s)
# rock at steep places and at the rim
for a, b in np.argwhere(isl & (steep | (EDGE <= 2)) & ~INN & (mt < .02) & (WAT == -99)):
    if rn[a, b] < .72: V.v[a, HT[a, b] + G, b] = V.id(mix('stone', 3, 'andesite', 2, 'mossy_cobblestone', 2, 'moss_block', 2))
# exposed soil on steps of two and more becomes rock
for a, b in np.argwhere(isl & (mt < .02)):
    lo = min((HT[a + i, b + j] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + i < W and 0 <= b + j < L), default=0); lo = max(lo, HT[a, b] - 9)
    for y in range(lo + 1, HT[a, b]): V.v[a, y + G, b] = V.id(mix('stone', 3, 'andesite', 2, 'mossy_cobblestone', 3, 'moss_block', 1))
# water
for a, b in np.argwhere((WAT > -90) & isl):
    l, d = WAT[a, b], max(1, DEP[a, b]); sh = d <= 1
    for y in range(l - d + 1, l + 1): V.v[a, y + G, b] = V.id('water[level=0]')
    for y in range(l + 1, l + 12): 
        if V.v[a, y + G, b]: V.v[a, y + G, b] = 0
    V.v[a, l - d + G, b] = V.id('mud' if RICE[a, b] else mix('gravel', 4, 'sand', 3, 'clay', 1, 'stone', 1) if not ONSEN[a, b] else mix('andesite', 2, 'stone', 2, 'tuff', 1)); V.v[a, l - d - 1 + G, b] = V.id('stone')
HT = np.where(WAT > -90, WAT, HT)
if __name__ == '__main__':
    print('area', isl.sum(), 'needed', AREA, 'k', k, 'x', np.where(isl.any(1))[0][[0, -1]] - C, 'z', np.where(isl.any(0))[0][[0, -1]] - C, 'top', HT.max(), 'low', BOT.min())
    save(); import shot; from PIL import Image
    shot.shot('t1', (170, 120, 210), (0, -10, 0), 70); shot.shot('t2', (0, 200, 0.1), (0, 0, 0), 70, 900, 900, ortho=400)
