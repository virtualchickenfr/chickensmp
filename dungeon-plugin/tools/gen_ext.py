"""Extends a dungeon to ~3x its length: three new themed chambers + tunnels are put in front of
the existing layout (which moves EXT blocks along +z) and joined to its old spawn camp.
Usage: python3 gen_ext.py <hollow_depths|frostfang_caverns> <in .dgn> <in .json> <out dir>
Output: vol.npy, palette.json, markers.json (same format as gen.py)."""
import numpy as np, json, math, sys, gzip, struct, time, os
from scipy import ndimage
from scipy.spatial import cKDTree
from kit import fbm

t0 = time.time()
def log(*a): print(f"[{time.time()-t0:6.1f}s]", *a, flush=True)

DID, DGN, JS, OUT = sys.argv[1:5]
os.makedirs(OUT, exist_ok=True)

# ---------------- read the existing layout ----------------
def varint(b, i):
    r = s = 0
    while True:
        x = b[i]; i += 1
        r |= (x & 0x7F) << s
        if not x & 0x80: return r, i
        s += 7
raw = gzip.open(DGN).read()
assert raw[:4] == b"DGN1"
W, H, L, n = struct.unpack(">iiii", raw[4:20])
i = 20; pal = []
for _ in range(n):
    ln = struct.unpack(">H", raw[i:i + 2])[0]; i += 2
    pal.append(raw[i:i + ln].decode()); i += ln
flat = np.zeros(W * H * L, np.uint16); pos = 0
mv = memoryview(raw)
while pos < len(flat):
    run, i = varint(raw, i); v, i = varint(raw, i)
    flat[pos:pos + run] = v; pos += run
orig = flat.reshape(H, L, W).transpose(2, 0, 1)  # -> x, y, z
M = json.load(open(JS))
log("read", DID, W, H, L, len(pal))

T = {
 "hollow_depths": dict(
    seed=21, y0=58,
    rock=["deepslate", "tuff", "cobbled_deepslate", "stone", "andesite"],
    ch={"camp":   dict(c=(40, 62, 30), r=(13, 8, 12), floor=58),
        "fungal": dict(c=(96, 56, 112), r=(32, 18, 27), floor=50),
        "mine":   dict(c=(176, 54, 214), r=(36, 15, 30), floor=48),
        "bones":  dict(c=(100, 56, 322), r=(27, 16, 24), floor=50)},
    tun={"t5": [(46, 60, 36), (58, 58, 52), (66, 55, 70), (76, 52, 90)],
         "t6": [(122, 51, 128), (138, 50, 150), (152, 49, 172), (164, 49, 192)],
         "t7": [(160, 49, 236), (146, 50, 258), (128, 51, 280), (114, 51, 300)],
         "t8": [(96, 51, 342), (80, 54, 368), (56, 58, 392), (36, 62, 412)]},
 ),
 "frostfang_caverns": dict(
    seed=33, y0=96,
    rock=["packed_ice", "stone", "andesite", "calcite", "diorite"],
    ch={"camp":  dict(c=(36, 99, 30), r=(13, 8, 12), floor=95),
        "drift": dict(c=(92, 93, 112), r=(32, 18, 27), floor=87),
        "fmine": dict(c=(166, 91, 214), r=(34, 15, 30), floor=85),
        "rift":  dict(c=(96, 95, 322), r=(26, 22, 24), floor=86)},
    tun={"t5": [(42, 97, 36), (54, 95, 52), (62, 92, 70), (72, 89, 90)],
         "t6": [(118, 88, 128), (132, 87, 150), (144, 86, 172), (154, 86, 192)],
         "t7": [(150, 86, 236), (138, 87, 258), (122, 88, 280), (110, 88, 300)],
         "t8": [(92, 88, 342), (74, 92, 366), (52, 96, 390), (34, 99, 410)]},
 ),
}[DID]
EXT = 420
L2 = L + EXT
sx0, sy0, sz0 = M["player_spawn"]
# the last tunnel ends inside the old camp
T["tun"]["t8"].append((sx0, sy0 + 2, sz0 + EXT))
rng = np.random.default_rng(T["seed"])
# make every tunnel start/end in the middle of its chambers (floor height + 2) so they always connect
order = list(T["ch"].keys())
for k, tn in enumerate(["t5", "t6", "t7", "t8"]):
    a = T["ch"][order[k]]
    T["tun"][tn].insert(0, (a["c"][0], a["floor"] + 2, a["c"][2]))
    if k < 3:
        b2 = T["ch"][order[k + 1]]
        T["tun"][tn].append((b2["c"][0], b2["floor"] + 2, b2["c"][2]))

# ---------------- carve the extension ----------------
EL = EXT + 60  # extension work area (overlaps the old layout so the last tunnel reaches the camp)
X, Y, Z = np.indices((W, H, EL), dtype=np.int16)
N1 = fbm((W, H, EL), 14, 3, seed=T["seed"] + 1)
N2 = fbm((W, H, EL), 5, 2, seed=T["seed"] + 2)
NF = fbm((W, EL), 9, 3, seed=T["seed"] + 4)
air = np.zeros((W, H, EL), bool)
region = np.full((W, H, EL), 255, np.uint8)
best = np.full((W, H, EL), np.inf, np.float32)
REG = {}
def reg_id(n):
    REG.setdefault(n, len(REG)); return REG[n]
def bbox(lo, hi):
    lo = np.maximum(np.floor(lo).astype(int), 1); hi = np.minimum(np.ceil(hi).astype(int), [W - 1, H - 1, EL - 1])
    return tuple(slice(a, b) for a, b in zip(lo, hi))
for name, c in T["ch"].items():
    cx, cy, cz = c["c"]; rx, ry, rz = c["r"]
    sl = bbox(np.array([cx - rx - 6, c["floor"] - 1, cz - rz - 6]), np.array([cx + rx + 7, cy + ry + 7, cz + rz + 7]))
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    q = np.sqrt(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2)
    namp = 1.5 if name == "camp" else 4.0
    f = (1 - q) * min(rx, ry, rz) + namp * N1[sl] + 0.45 * namp * N2[sl]
    f = np.where(q < 0.55, np.maximum(f, 0.5), f)
    fl = c["floor"] if name == "camp" else (c["floor"] + np.round(0.7 * NF[sl[0], sl[2]]))[:, None, :]
    a = (f > 0) & (y >= fl)
    air[sl] |= a
    k = reg_id(name); s = q.astype(np.float32); upd = a & (s < best[sl])
    best[sl] = np.where(upd, s, best[sl]); region[sl] = np.where(upd, k, region[sl])
def catmull(pts, step=0.4):
    P = np.array(pts, float); P = np.vstack([P[0], P, P[-1]]); out = []
    for i in range(1, len(P) - 2):
        p0, p1, p2, p3 = P[i - 1], P[i], P[i + 1], P[i + 2]
        n = max(2, int(np.linalg.norm(p2 - p1) / step))
        for t in np.linspace(0, 1, n, endpoint=False):
            t2, t3 = t * t, t * t * t
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    out.append(P[-2]); return np.array(out)
YS = 1.25
for name, pts in T["tun"].items():
    S = catmull(pts); r = 4.6
    sl = bbox(S.min(0) - r - 5, S.max(0) + r + 6)
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    tree = cKDTree(np.c_[S[:, 0], S[:, 1] * YS, S[:, 2]])
    d, ii = tree.query(np.stack([x.ravel(), y.ravel() * YS, z.ravel()], -1), distance_upper_bound=r + 6, workers=2)
    ii = np.minimum(ii, len(S) - 1); d = d.reshape(x.shape).astype(np.float32); ii = ii.reshape(x.shape)
    f = r - d + 1.2 * N1[sl] + 0.6 * N2[sl]
    f = np.where(d < 3.2, np.maximum(f, 0.5), f)
    fl = np.round(S[ii, 1] - 2 + 0.5 * NF[sl[0], sl[2]][:, None, :])
    a = (f > 0) & (y >= fl) & np.isfinite(d)
    air[sl] |= a
    k = reg_id(name); s = np.where(np.isfinite(d), d / r, np.inf).astype(np.float32); upd = a & (s < best[sl])
    best[sl] = np.where(upd, s, best[sl]); region[sl] = np.where(upd, k, region[sl])
air[:, :2, :] = False; air[:, -2:, :] = False; air[:2] = False; air[-2:] = False; air[:, :, :2] = False
air = ndimage.binary_opening(air, iterations=1) | (air & (region == REG["camp"]))
air[:, :sy0, EXT:] &= False  # never dig below the old camp floor
log("carved", int(air.sum()))

# ---------------- combine ----------------
P = list(pal); PI = {s: i for i, s in enumerate(P)}
def pid(s):
    s = s if s.startswith("minecraft:") else "minecraft:" + s
    if s not in PI: PI[s] = len(P); P.append(s)
    return PI[s]
V = np.zeros((W, H, L2), np.uint16)
V[:, :, EXT:] = orig
AIR = pid("air")
sub = V[:, :, :EL]  # view
# rock shell around the new air (only where nothing is yet)
shell = ndimage.binary_dilation(air, iterations=3) & ~air
NM = fbm((W, H, EL), 7, 2, seed=T["seed"] + 9)
rock = T["rock"]
rid = [pid(s) for s in rock]
q = np.clip(((NM + 2.2) / 4.4 * len(rock)).astype(int), 0, len(rock) - 1)
rockmap = np.array(rid, np.uint16)[q]
# air of the old layout that is open void (connected to the volume border) may be filled, its caves may not
oa = orig == pal.index("minecraft:air")
lbl, nl = ndimage.label(oa)
border = np.unique(np.concatenate([lbl[0].ravel(), lbl[-1].ravel(), lbl[:, 0].ravel(), lbl[:, -1].ravel(), lbl[:, :, 0].ravel(), lbl[:, :, -1].ravel()]))
voidm = np.isin(lbl, border[border > 0])
fillable = np.ones((W, H, EL), bool)
ov = EL - EXT
fillable[:, :, EXT:] = voidm[:, :, :ov]
empty = (sub == AIR) & fillable
sub[shell & empty] = rockmap[shell & empty]
# old blocks where the new tunnel passes are dug out (only inside the overlap)
sub[air] = AIR
log("combined")

def solid(x, y, z): return 0 <= x < W and 0 <= y < H and 0 <= z < L2 and V[x, y, z] != AIR
def isair(x, y, z): return 0 <= x < W and 0 <= y < H and 0 <= z < L2 and V[x, y, z] == AIR
def setb(x, y, z, s):
    if 0 <= x < W and 0 <= y < H and 0 <= z < L2: V[x, y, z] = pid(s)
def getb(x, y, z): return P[V[x, y, z]].replace("minecraft:", "")

# ---------------- themed surfaces ----------------
above = np.zeros_like(air); above[:, :-1] = air[:, 1:]
below = np.zeros_like(air); below[:, 1:] = air[:, :-1]
newsolid = ~air & (ndimage.binary_dilation(air, iterations=1))
floor = newsolid & above
ceil = newsolid & below
wall = newsolid & ~floor & ~ceil
R = rng.random((W, H, EL))
reg_of = ndimage.grey_dilation(np.where(air, region, 0).astype(np.uint8), size=3) if False else None
# region of a surface block = region of the nearest air cell (use dilated labels)
lab = np.where(air, region.astype(np.int16), -1)
for _ in range(2):
    m = lab < 0
    for ax in range(3):
        for sh in (1, -1):
            nb = np.roll(lab, sh, axis=ax)
            lab = np.where(m & (nb >= 0), nb, lab)
def R_(n): return lab == REG[n]
def paint(mask, opts):
    idx = np.argwhere(mask & (sub != AIR))
    if not len(idx): return
    ch = rng.choice(len(opts), size=len(idx), p=[o[1] for o in opts])
    ids = np.array([pid(o[0]) for o in opts], np.uint16)
    sub[idx[:, 0], idx[:, 1], idx[:, 2]] = ids[ch]
TH = {
 "hollow_depths": {
   "camp":   {"floor": [("coarse_dirt", .4), ("rooted_dirt", .3), ("moss_block", .3)], "wall": [("tuff", .5), ("deepslate", .5)]},
   "fungal": {"floor": [("mycelium", .45), ("podzol", .3), ("moss_block", .25)], "wall": [("tuff", .4), ("deepslate", .35), ("mossy_cobblestone", .25)]},
   "mine":   {"floor": [("gravel", .3), ("cobbled_deepslate", .4), ("coarse_dirt", .3)], "wall": [("deepslate", .55), ("cobbled_deepslate", .25), ("deepslate_iron_ore", .08), ("deepslate_coal_ore", .08), ("deepslate_gold_ore", .04)]},
   "bones":  {"floor": [("soul_soil", .45), ("bone_block[axis=y]", .2), ("coarse_dirt", .35)], "wall": [("blackstone", .35), ("deepslate", .35), ("basalt[axis=y]", .3)]},
   "tunnels": {"floor": [("cobbled_deepslate", .5), ("gravel", .2), ("tuff", .3)], "wall": [("deepslate", .6), ("tuff", .4)]}},
 "frostfang_caverns": {
   "camp":  {"floor": [("snow_block", .6), ("packed_ice", .2), ("stone", .2)], "wall": [("stone", .5), ("packed_ice", .5)]},
   "drift": {"floor": [("snow_block", .75), ("powder_snow", 0.0), ("packed_ice", .25)], "wall": [("packed_ice", .5), ("snow_block", .2), ("calcite", .3)]},
   "fmine": {"floor": [("gravel", .3), ("packed_ice", .35), ("snow_block", .35)], "wall": [("stone", .5), ("packed_ice", .25), ("iron_ore", .1), ("coal_ore", .1), ("lapis_ore", .05)]},
   "rift":  {"floor": [("blue_ice", .3), ("packed_ice", .4), ("snow_block", .3)], "wall": [("blue_ice", .45), ("packed_ice", .45), ("calcite", .1)]},
   "tunnels": {"floor": [("packed_ice", .4), ("snow_block", .4), ("stone", .2)], "wall": [("packed_ice", .5), ("stone", .5)]}},
}[DID]
for name in REG:
    th = TH.get(name, TH["tunnels"])
    rm = R_(name)
    paint(floor & rm, [o for o in th["floor"] if o[1] > 0])
    paint((wall | ceil) & rm, th["wall"])
log("painted")

def floors_in(name):
    m = air & R_(name) & np.roll(floor, 1, axis=1)
    m &= np.roll(air, -1, axis=1)
    return np.argwhere(m)
def standable(x, y, z):
    return isair(x, y, z) and isair(x, y + 1, z) and solid(x, y - 1, z)
def sample(name, n, mind):
    c = floors_in(name); rng.shuffle(c); pts = []
    for p in c:
        if len(pts) >= n: break
        x, y, z = map(int, p)
        if not standable(x, y, z): continue
        if all(math.dist(p, q) >= mind for q in pts): pts.append((x, y, z))
    return [list(p) for p in pts]

# ---------------- decoration per theme ----------------
def ceil_above(x, y, z, maxd=30):
    for d in range(1, maxd):
        if not isair(x, y + d, z): return y + d
    return None
def mushroom(x, y, z, red, h):
    stem = "mushroom_stem"
    for i in range(h): setb(x, y + i, z, stem)
    cap = "red_mushroom_block" if red else "brown_mushroom_block"
    r = 2 if red else 3
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            if abs(dx) == r and abs(dz) == r: continue
            if isair(x + dx, y + h, z + dz): setb(x + dx, y + h, z + dz, cap)
            if red and (abs(dx) == r or abs(dz) == r):
                for k in (1, 2):
                    if isair(x + dx, y + h - k, z + dz): setb(x + dx, y + h - k, z + dz, cap)
    setb(x, y + h - 1, z, "shroomlight")
def support(x, y, z, axis, wood):
    """mine timber frame across a tunnel/chamber: two posts + beam."""
    top = ceil_above(x, y, z)
    if top is None or top - y > 7: return
    for side in (-2, 2):
        px, pz = (x + side, z) if axis == "x" else (x, z + side)
        if not isair(px, y, pz): continue
        for yy in range(y, top):
            if isair(px, yy, pz): setb(px, yy, pz, f"{wood}_log[axis=y]")
    for k in range(-2, 3):
        px, pz = (x + k, z) if axis == "x" else (x, z + k)
        if isair(px, top - 1, pz): setb(px, top - 1, pz, f"stripped_{wood}_log[axis={axis}]")
    if isair(x, top - 2, z): setb(x, top - 2, z, "lantern[hanging=true,waterlogged=false]")
def spike(x, y, z, h, mat, down=False):
    for i in range(h):
        yy = y - i if down else y + i
        w = max(0, (h - i) // 3)
        for dx in range(-w, w + 1):
            for dz in range(-w, w + 1):
                if abs(dx) + abs(dz) <= w and isair(x + dx, yy, z + dz): setb(x + dx, yy, z + dz, mat)

if DID == "hollow_depths":
    for p in sample("fungal", 14, 9):
        x, y, z = p; h = int(rng.integers(5, 10))
        c = ceil_above(x, y, z)
        if c and c - y > h + 3: mushroom(x, y, z, bool(rng.integers(2)), h)
    for p in sample("fungal", 60, 2):
        if isair(*p): setb(*p, str(rng.choice(["brown_mushroom", "red_mushroom", "short_grass", "fern"])))
    for p in sample("mine", 10, 8) + sample("t6", 4, 8) + sample("t7", 4, 8):
        support(*p, "x" if rng.random() < .5 else "z", "spruce" if DID else "oak")
    for p in sample("mine", 30, 3):
        if isair(*p): setb(*p, str(rng.choice(["rail[shape=north_south,waterlogged=false]", "cobweb", "barrel[facing=up,open=false]"], p=[.6, .3, .1])))
    for p in sample("bones", 16, 6):
        x, y, z = p
        for i in range(int(rng.integers(2, 5))): setb(x, y + i, z, "bone_block[axis=y]")
    for p in sample("bones", 30, 3):
        if isair(*p): setb(*p, str(rng.choice(["soul_fire", "skeleton_skull[rotation=%d]" % rng.integers(16), "soul_lantern[hanging=false,waterlogged=false]"], p=[.35, .4, .25])))
else:
    for p in sample("drift", 18, 8):
        x, y, z = p; c = ceil_above(x, y, z)
        if c: spike(x, c - 1, z, int(rng.integers(3, 8)), "packed_ice", down=True)
    for p in sample("drift", 50, 2):
        if isair(*p): setb(*p, "snow[layers=%d]" % rng.integers(1, 4))
    for p in sample("fmine", 10, 8) + sample("t6", 4, 8) + sample("t7", 4, 8):
        support(*p, "x" if rng.random() < .5 else "z", "spruce")
    for p in sample("fmine", 24, 3):
        if isair(*p): setb(*p, str(rng.choice(["rail[shape=north_south,waterlogged=false]", "cobweb", "snow[layers=1]"], p=[.5, .2, .3])))
    for p in sample("rift", 22, 7):
        spike(*p, int(rng.integers(4, 11)), str(rng.choice(["blue_ice", "packed_ice"])))
    for p in sample("rift", 10, 9):
        x, y, z = p; c = ceil_above(x, y, z)
        if c: spike(x, c - 1, z, int(rng.integers(4, 9)), "blue_ice", down=True)
# camp: campfire, tents, barrels
cx, cy, cz = T["ch"]["camp"]["c"]; cfl = T["ch"]["camp"]["floor"]
setb(cx, cfl, cz, "soul_campfire[lit=true,facing=north,signal_fire=false,waterlogged=false]" if DID == "frostfang_caverns" else "campfire[lit=true,facing=north,signal_fire=false,waterlogged=false]")
for dx, dz in [(-3, 0), (3, 0), (0, -3), (0, 3)]:
    if isair(cx + dx, cfl, cz + dz): setb(cx + dx, cfl, cz + dz, "spruce_slab[type=bottom,waterlogged=false]")
for dx, dz in [(-6, -5), (6, 5)]:
    for yy in range(cfl, cfl + 3):
        if isair(cx + dx, yy, cz + dz): setb(cx + dx, yy, cz + dz, "spruce_fence[east=false,north=false,south=false,west=false,waterlogged=false]")
    if isair(cx + dx, cfl + 3, cz + dz): setb(cx + dx, cfl + 3, cz + dz, "lantern[hanging=false,waterlogged=false]")

# ---------------- lights ----------------
LV = {"camp": 13, "fungal": 11, "mine": 10, "bones": 10, "drift": 12, "fmine": 10, "rift": 12}
for name in REG:
    for p in sample(name, 400, 7):
        x, y, z = p
        for yy in (y + 3, y + 8):
            if z < EL and isair(x, yy, z) and air[x, yy, z]: setb(x, yy, z, "light[level=%d,waterlogged=false]" % LV.get(name, 9))

# ---------------- chests + secret alcoves ----------------
chests, secrets = [], []
def wall_dir(x, y, z):
    for dx, dz, fac in [(1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")]:
        if solid(x + dx, y, z + dz) and solid(x + dx, y + 1, z + dz): return dx, dz, fac
    return None
newch = [k for k in T["ch"] if k != "camp"]
for name in newch:
    placed = 0
    for p in sample(name, 40, 6):
        if placed >= 2: break
        w = wall_dir(*p)
        if not w: continue
        x, y, z = p
        setb(x, y, z, f"chest[facing={w[2]},type=single,waterlogged=false]")
        chests.append({"pos": [x, y, z], "region": name}); placed += 1
    # secret alcove: dig 7 blocks into a wall, 1x2 entrance, little room with the chest
    for p in sample(name, 60, 5):
        w = wall_dir(*p)
        if not w: continue
        x, y, z = p; dx, dz, fac = w
        ok = all(not isair(x + dx * k, y + yy, z + dz * k) for k in range(1, 10) for yy in (0, 1)) and \
             all(0 < x + dx * k < W - 1 and 0 < z + dz * k < EL - 1 for k in range(1, 12))
        if not ok: continue
        for k in range(1, 6):
            for yy in (0, 1): setb(x + dx * k, y + yy, z + dz * k, "air")
        rx, rz = x + dx * 7, z + dz * 7
        for ax in range(-2, 3):
            for az in range(-2, 3):
                for yy in range(0, 3):
                    setb(rx + ax, y + yy, rz + az, "air")
                setb(rx + ax, y - 1, rz + az, "mossy_cobblestone" if DID == "hollow_depths" else "packed_ice")
                setb(rx + ax, y + 3, rz + az, "deepslate" if DID == "hollow_depths" else "packed_ice")
        for ax in (-3, 3):
            for az in range(-3, 4):
                for yy in range(-1, 4):
                    if isair(rx + ax, y + yy, rz + az): setb(rx + ax, y + yy, rz + az, "deepslate")
                    if isair(rx + az, y + yy, rz + ax): setb(rx + az, y + yy, rz + ax, "deepslate")
        setb(rx, y, rz, f"chest[facing={fac},type=single,waterlogged=false]")
        setb(rx, y + 2, rz, "light[level=12,waterlogged=false]")
        secrets.append([rx, y, rz])
        break
log("chests", len(chests), "secrets", len(secrets))

# ---------------- markers ----------------
def sh(p): return [p[0], p[1], p[2] + EXT] + list(p[3:])
NM_ = dict(M)
NM_["size"] = [W, H, L2]
NM_["player_spawn"] = [cx + 2, cfl, cz + 2]
regs = {}
for name in newch:
    regs[name] = {"mob_spawns": sample(name, 12, 7)}
for name in T["tun"]:
    regs[name] = {"mob_spawns": sample(name, 3, 9)}
for k, v in M["regions"].items():
    regs[k] = {"mob_spawns": [sh(p) for p in v["mob_spawns"]]}
NM_["regions"] = regs
NM_["chests"] = chests + [{"pos": sh(c["pos"]), "region": c["region"]} for c in M["chests"]]
NM_["secret_chests"] = secrets + [sh(c) for c in M["secret_chests"]]
b = dict(M["boss"])
for k in ("spawn", "arena_center", "arena_entry", "throne"):
    if k in b: b[k] = sh(b[k])
g = dict(b["gate"]); g["z"] = g["z"] + EXT; b["gate"] = g
NM_["boss"] = b
if "hazards" in M and "chasm_pit" in M["hazards"]:
    hz = json.loads(json.dumps(M["hazards"]))
    hz["chasm_pit"]["center"] = sh(hz["chasm_pit"]["center"]); hz["chasm_pit"]["checkpoint"] = sh(hz["chasm_pit"]["checkpoint"])
    NM_["hazards"] = hz
NM_["note"] = "extended x3 (2026-12-14): new chambers in z 0..%d, old layout shifted +%d" % (EXT, EXT)

# walkability check (same rules as gen.py): flood fill over standable cells from the spawn
log("walk check")
from collections import deque
PASS = ("air", "light", "glow_lichen", "moss_carpet", "short_grass", "fern", "cave_vines", "hanging_roots", "spore_blossom", "iron_bars",
        "cobweb", "chain", "iron_chain", "soul_lantern", "lantern", "rail", "snow[", "brown_mushroom", "red_mushroom", "soul_fire")
pas = np.array([any(n.replace("minecraft:", "").startswith(p) for p in PASS) for n in P])
PP = pas[V]; lavam = np.array(["lava" in n for n in P])[V]
stand_ = np.zeros_like(PP); stand_[:, 1:-1, :] = PP[:, 1:-1, :] & PP[:, 2:, :] & ~PP[:, :-2, :] & ~lavam[:, :-2, :]
st = tuple(NM_["player_spawn"])
if not stand_[st]:
    cand = [(abs(dx) + abs(dz) + abs(dy), (st[0] + dx, st[1] + dy, st[2] + dz)) for dx in range(-5, 6) for dz in range(-5, 6) for dy in range(-2, 3)]
    cand = [c for c in sorted(cand) if stand_[c[1]] and PP[c[1][0], c[1][1] + 2, c[1][2]]]
    st = cand[0][1]; NM_["player_spawn"] = list(st); log("spawn moved to", st)
seen = np.zeros_like(PP)
dq = deque([st]); seen[st] = True
while dq:
    x, y, z = dq.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1, -1, -2, -3):
            nx, ny, nz = x + dx, y + dy, z + dz
            if 0 <= nx < W and 0 < ny < H - 1 and 0 <= nz < L2 and stand_[nx, ny, nz] and not seen[nx, ny, nz]:
                if dy == 1 and not PP[x, min(y + 2, H - 1), z]: continue
                seen[nx, ny, nz] = True; dq.append((nx, ny, nz)); break
reach = lambda p: bool(seen[tuple(p)])
log("cells", int(seen.sum()), "old spawn", reach(sh(M["player_spawn"])), "boss", reach(b["spawn"]))
if not reach(b["spawn"]): log("WARNING boss not reachable"); np.save(f"{OUT}/seen.npy", seen)
for name, r in regs.items():
    before = len(r["mob_spawns"]); r["mob_spawns"] = [p for p in r["mob_spawns"] if reach(p)]
    if before != len(r["mob_spawns"]): log("region", name, before, "->", len(r["mob_spawns"]))
def reach_adj(p):
    x, y, z = p
    return any(seen[x + dx, y + dy, z + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1, -1))
NM_["chests"] = [c for c in NM_["chests"] if reach_adj(c["pos"])]
NM_["secret_chests"] = [c for c in NM_["secret_chests"] if reach_adj(c)]
log("chests", len(NM_["chests"]), "secrets", len(NM_["secret_chests"]), "mob spawns", sum(len(r["mob_spawns"]) for r in regs.values()))

np.save(f"{OUT}/vol.npy", V)
json.dump(P, open(f"{OUT}/palette.json", "w"))
json.dump(NM_, open(f"{OUT}/markers.json", "w"), indent=1)
log("done", W, H, L2, len(P))
