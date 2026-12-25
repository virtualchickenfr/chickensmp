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
MX, MZ, MR = 46, -137, 56
mdx, mdz = X - MX, Z - MZ; mr0 = np.hypot(mdx, mdz); mth = np.arctan2(mdz, mdx)
rib = 1 - np.abs(np.sin(4.5 * mth + .75 * n4 + .30 * n2 + .5 * np.sin(2 * mth)))                      # sharp ridges, round gullies running down from the top
mt = np.clip(1 - (mr0 + 1.8 * n2 + .8 * n3) / MR, 0, 1); bell = (4 * mt * (1 - mt)) ** .8
PRO = lambda t: 68 * t ** 1.25
mount = PRO(mt) + bell * (15 * rib - 5.6) * (1 - .55 * sm(.30, .10, mt))
t2 = np.clip(1 - (np.hypot(X - 17, Z + 153) + 2.2 * n2) / 27, 0, 1); mount = np.maximum(mount, 37 * t2 ** 1.15 + 5 * (4 * t2 * (1 - t2)) * (np.abs(n3) - .4)); mt = np.maximum(mt, .62 * t2)       # second, lower peak
mount += (1.9 * np.sin(mount * 2 * math.pi / 8.5 + 1.2 * n4) + 1.5 * np.maximum(n3, -.6)) * sm(.04, .16, mt)                          # ledges and cliffs
# the way up: from the west around the mountain to a ledge that looks at the spawn
def mpath():
    out = []; th = 3.62; end = 1.87 - 2 * math.pi; tot = th - end
    while th > end:
        u = 3.62 - th; q = 3 + 13 * min(u / 1.45, 1) + 30 * min(1, max(u - 1.45, 0) / (tot - 2.15)); r = MR * (1 - (q / 68) ** .8); 
        if u < 3.3: r = min(r, 36 + 22 * max(0, 1 - u / .95) ** 1.2 + 6 * max(0, u - 2.7))
        out.append((MX + r * math.cos(th), MZ + r * math.sin(th), q)); th -= .7 / r
    return np.array(out)
MP = mpath(); mpd = np.full((W, L), 1e9); mph = np.zeros((W, L))
for x, z, q in MP:
    a, b = int(x) + C, int(z) + C; s = (slice(a - 9, a + 10), slice(b - 9, b + 10)); d = np.hypot(X[s] - x, Z[s] - z); c = d < mpd[s]; mpd[s] = np.where(c, d, mpd[s]); mph[s] = np.where(c, q, mph[s])
LX, LZ, LH = MP[-1]; LH = int(round(LH)); led = np.hypot(X - LX, Z - LZ)
hh = np.maximum(hh * (1 - sm(0, .30, mt)), 0) * (mt > 0) + hh * (mt <= 0) + mount * sm(0, 6, DW)
m = mpd < 9; o_ = np.maximum(mpd - 1.9, 0); lo_, hi_ = mph - 1.25 * o_, mph + 2.0 * o_; hh = np.where(m, np.where(mpd <= 1.9, np.round(mph), np.clip(hh, lo_, np.maximum(hi_, lo_))), hh)
o_ = np.maximum(led - 6.3, 0); hh = np.where(led < 12, np.where(led <= 6.3, LH, np.clip(hh, LH - 2.2 * o_, LH + 4.5 * o_)), hh)
# waterfall on the east side: a stream crosses under the path and drops into a pool
k_ = np.argmin(np.abs(MP[:, 1] - MZ) + 99 * (MP[:, 0] < MX + 20)); FX, FH = int(round(MP[k_, 0])), int(round(MP[k_, 2])); fb_ = np.abs(Z - MZ)
SPR = (X >= FX - 6) & (X <= FX + 2) & (fb_ <= 1.5 + .4 * (X < FX - 3)); hh = np.where(SPR, FH, hh)
gor = (X >= FX + 3) & (X <= FX + 16) & (fb_ <= 4.2 + .5 * n3 + .25 * (X - FX - 3)) & (mpd > 2.4); hh = np.where(gor, 1, hh)
lipw = (X >= FX + 1) & (X <= FX + 2) & (fb_ > 1.5) & (fb_ <= 4); hh = np.where(lipw, FH + 1 + (fb_ > 2.5), hh)          # rocks left and right of the lip
# hills inside
PAG = (-64, -34); hh += INN * 9 * bump(*PAG, 13, 27)
hh += INN * 1.0 * sm(.3, 1.2, n4) * (1 - bump(0, 14, 24, 34)) * (np.abs(Z - 14) > 9) * (np.abs(X) > 9)
hh -= np.where(DW > 0, 5 * (1 - sm(0, 12, EDGE)) , 0)
# level ground for the places outside the wall
SITES = dict(camp=(-24, 147, 17, 9), temple=(-140, -12, 14, 9), graves=(-112, -120, 17, 8), arena=(138, -50, 21, 8), grove=(124, 116, 7, 6), farm=(122, 78, 13, 6), view=(-56, -158, 6, 7), mill=(-121, 128, 8, 6)); SY = {}
for n_, (a, b, r, w) in SITES.items():
    d = np.hypot(X - a, Z - b); v_ = round(float(hh[(d < r) & isl].mean())); SY[n_] = v_; w_ = 1 - sm(r, r + w, d); hh = np.where(isl & (DW > 2), hh * (1 - w_) + v_ * w_, hh)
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
# river from the plunge pool of the mountain waterfall
R2 = ribbon([(FX + 7, MZ), (FX + 15, MZ + 6), (98, -116), (118, -104), (138, -100), (156, -96), (190, -92)], 4); RIV2 = ((R2 + .5 * n3 < 3.4) | (np.hypot(X - FX - 7.5, (Z - MZ) * 1.0) + .4 * n3 < 5) & (X > FX + 2)) & isl & (X > FX + 2)
bank = ndimage.distance_transform_edt(~RIV2); m = (bank > 0) & (bank < 10) & (DW > 3) & (X > FX + 3) & (mpd > 2.4); HT[m] = np.minimum(HT[m], np.round(1 + bank[m] * (.7 + 1.6 * sm(.12, .35, mt[m]))).astype(int)); pool(RIV2, 0, 3)
HT[SPR] = FH; WAT[SPR] = FH - 1; DEP[SPR] = 1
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
    s = 'grass_block' if g < 2.0 or INN[a, b] else 'moss_block'
    V.v[a, h, b] = V.id(s); V.v[a, h - 1, b] = V.id('dirt')
# mountain skin: the rock follows the shape (dark gullies, light ridges), grass on the low shoulders, snow on flat places high up
hf = np.where(isl, hh, 0)
for a, b in np.argwhere(isl & (mt >= .02) & (DW > 1)):
    h = HT[a, b]; nb_ = [HT[a + i, b + j] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if HT[a + i, b + j] > -90]; lo = min(h, *nb_); dr = h - lo; hiN = max(nb_)
    g = rib[a, b] + .10 * n3[a, b]; sl = 43 + 14 * (g - .36) + 2.5 * n2[a, b]; grassy = h < 20 + 6 * n4[a, b] + 3 * n2[a, b] and dr <= 1 + (h < 8)
    for y in range(max(lo - 1, h - 26), h + 1):
        t_ = y + 2.5 * n4[a, b]
        if g < .13: s = 'cobbled_deepslate' if n3[a, b] > .8 else 'tuff'
        elif g > .66 or n2[a, b] > 1.3: s = 'andesite'
        else: s = 'andesite' if t_ % 13 < 2 else 'stone'
        if y == h and grassy: s = 'grass_block' if n2[a, b] > -1.1 else 'moss_block'
        elif y >= h - 1 and grassy: s = 'dirt'
        elif y == h and h > sl and dr < 5 or y > sl + 9 and h - y < 2 and dr < 5: s = 'snow_block'
        V.v[a, y + G, b] = V.id(s)
# rock at steep places and at the rim
for a, b in np.argwhere(isl & (steep | (EDGE <= 2)) & ~INN & (mt < .02) & (WAT == -99)):
    if rn[a, b] < .72: V.v[a, HT[a, b] + G, b] = V.id('stone_mk_rock')
# exposed soil on steps of two and more becomes rock
for a, b in np.argwhere(isl & (mt < .02)):
    lo = min((HT[a + i, b + j] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + i < W and 0 <= b + j < L), default=0); lo = max(lo, HT[a, b] - 9)
    for y in range(lo + 1, HT[a, b]): V.v[a, y + G, b] = V.id('stone_mk_rock')
# water
for a, b in np.argwhere((WAT > -90) & isl):
    l, d = WAT[a, b], max(1, DEP[a, b]); sh = d <= 1
    for y in range(l - d + 1, l + 1): V.v[a, y + G, b] = V.id('water[level=0]')
    for y in range(l + 1, l + 32): 
        if V.v[a, y + G, b]: V.v[a, y + G, b] = 0
    V.v[a, l - d + G, b] = V.id('mud' if RICE[a, b] else ('sand' if n2[a, b] > .3 else 'gravel') if not ONSEN[a, b] else 'andesite'); V.v[a, l - d - 1 + G, b] = V.id('stone')
HT = np.where(WAT > -90, WAT, HT)
if __name__ == '__main__':
    print('area', isl.sum(), 'needed', AREA, 'k', k, 'x', np.where(isl.any(1))[0][[0, -1]] - C, 'z', np.where(isl.any(0))[0][[0, -1]] - C, 'top', HT.max(), 'low', BOT.min())
    save(); import shot; from PIL import Image
    shot.shot('t1', (170, 120, 210), (0, -10, 0), 70); shot.shot('t2', (0, 200, 0.1), (0, 0, 0), 70, 900, 900, ortho=400)
