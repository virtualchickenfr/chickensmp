"""ChickenSMP Dungeon 2 – 'Frostfang Caverns'
Eingefrorenes Lager -> Gefrorene Wasserfälle -> Schlucht mit Eisbrücke -> Eissee -> Frost-Thronsaal (Boss).
Ausgabe: out2/frostfang_caverns.schem, out2/markers.json, out2/vol.npy + palette.json"""
import numpy as np, json, math, time, sys, os
from collections import deque
from scipy import ndimage
from scipy.spatial import cKDTree
from kit import fbm, Volume

SEED = int(sys.argv[1]) if len(sys.argv) > 1 else 21
OUT = "../out2"; os.makedirs(OUT, exist_ok=True)
W, H, L = 224, 128, 232
t0 = time.time()
def log(*a): print(f"[{time.time()-t0:6.1f}s]", *a, flush=True)

rng = np.random.default_rng(SEED)
X, Y, Z = np.indices((W, H, L), dtype=np.int16)
N1 = fbm((W, H, L), 16, 3, seed=SEED + 1)
N2 = fbm((W, H, L), 6, 2, seed=SEED + 2)
N3 = fbm((W, H, L), 3, 2, seed=SEED + 5)
NM = fbm((W, H, L), 24, 3, seed=SEED + 3)
NF = fbm((W, L), 9, 3, seed=SEED + 4)
log("noise ok")

air = np.zeros((W, H, L), bool)
best = np.full((W, H, L), np.inf, np.float32)
region = np.full((W, H, L), 255, np.uint8)
REG = {}
def reg_id(n):
    if n not in REG: REG[n] = len(REG)
    return REG[n]
def bbox(lo, hi):
    lo = np.maximum(np.floor(lo).astype(int), 1); hi = np.minimum(np.ceil(hi).astype(int), [W - 1, H - 1, L - 1])
    return tuple(slice(a, b) for a, b in zip(lo, hi))
def claim(sl, s, k):
    upd = s < best[sl]
    best[sl] = np.where(upd, s, best[sl]); region[sl] = np.where(upd, k, region[sl])

# ---------------- Kammern ----------------
CH = {
    "camp":    dict(c=(30, 104, 32),  r=(14, 9, 13),  floor=100, famp=0.0, namp=2.0),
    "icefall": dict(c=(80, 96, 62),   r=(24, 22, 22), floor=82,  famp=1.4, namp=4.0),
    "chasm":   dict(c=(140, 80, 108), r=(30, 34, 26), floor=58,  famp=1.6, namp=5.0),
    "lake":    dict(c=(180, 58, 50),  r=(30, 16, 25), floor=46,  famp=0.0, namp=3.5),
    "boss":    dict(c=(150, 42, 190), r=(35, 24, 33), floor=28,  famp=0.0, namp=3.0),
}
for name, c in CH.items():
    cx, cy, cz = c["c"]; rx, ry, rz = c["r"]
    sl = bbox(np.array([cx - rx - 6, c["floor"] - 1, cz - rz - 6]), np.array([cx + rx + 7, cy + ry + 7, cz + rz + 7]))
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    q = np.sqrt(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2)
    f = (1 - q) * min(rx, ry, rz) + c["namp"] * N1[sl] + 0.45 * c["namp"] * N2[sl] + 0.22 * c["namp"] * N3[sl]
    f = np.where(q < 0.55, np.maximum(f, 0.5), f)
    fl = c["floor"] + np.round(c["famp"] * NF[sl[0], sl[2]])[:, None, :]
    air[sl] |= (f > 0) & (y >= fl)
    claim(sl, q.astype(np.float32), reg_id(name))
log("chambers ok")

# ---------------- Tunnel ----------------
def catmull(pts, step=0.4):
    P = np.array(pts, float); P = np.vstack([P[0], P, P[-1]]); out = []
    for i in range(1, len(P) - 2):
        p0, p1, p2, p3 = P[i - 1], P[i], P[i + 1], P[i + 2]
        n = max(2, int(np.linalg.norm(p2 - p1) / step))
        for t in np.linspace(0, 1, n, endpoint=False):
            t2, t3 = t * t, t * t * t
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    out.append(P[-2]); return np.array(out)

TUN = {
    "t1": [(34, 102, 36), (46, 101, 44), (56, 97, 40), (63, 91, 52), (72, 84, 60)],
    "t2": [(96, 84, 70), (106, 80, 80), (112, 74, 90), (118, 67, 96), (123, 61, 100), (131, 60, 102)],
    "t3": [(150, 60, 103), (158, 60, 98), (167, 58, 86), (171, 53, 74), (174, 48, 62)],
    "t4": [(186, 48, 70), (194, 46, 86), (196, 42, 106), (190, 38, 126), (174, 34, 140), (160, 31, 150), (151, 30, 158), (150, 30, 166)],
}
SPL = {}; YS = 1.25
for name, pts in TUN.items():
    S = catmull(pts); SPL[name] = S; r = 5.0
    sl = bbox(S.min(0) - r - 5, S.max(0) + r + 6)
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    tree = cKDTree(np.c_[S[:, 0], S[:, 1] * YS, S[:, 2]])
    d, i = tree.query(np.stack([x.ravel(), y.ravel() * YS, z.ravel()], -1), distance_upper_bound=r + 6, workers=2)
    i = np.minimum(i, len(S) - 1).reshape(x.shape); d = d.reshape(x.shape).astype(np.float32)
    f = r - d + 1.4 * N1[sl] + 0.7 * N2[sl] + 0.45 * N3[sl]
    f = np.where(d < 3.2, np.maximum(f, 0.5), f)
    fl = np.round(S[i, 1] - 2 + 0.6 * NF[sl[0], sl[2]][:, None, :])
    air[sl] |= (f > 0) & (y >= fl) & np.isfinite(d)
    claim(sl, np.where(np.isfinite(d), d / r, np.inf).astype(np.float32), reg_id(name))
log("tunnels ok")

# ---------------- Geheimräume ----------------
SECRETS, CRAWL = [], []
for name, frac, side in [("t1", 0.55, -1), ("t2", 0.5, 1), ("t4", 0.55, -1)]:
    S = SPL[name]; j = int(len(S) * frac); p = S[j]
    tdir = S[min(j + 3, len(S) - 1)] - S[max(j - 3, 0)]; tdir[1] = 0; tdir /= np.linalg.norm(tdir)
    nrm = np.array([-tdir[2], 0, tdir[0]]) * side
    fy = int(round(p[1] - 2)); pc = p + nrm * 11; cx, cz = int(round(pc[0])), int(round(pc[2]))
    sl = bbox(np.array([cx - 5, fy - 1, cz - 5]), np.array([cx + 6, fy + 6, cz + 6]))
    dd = np.sqrt((X[sl] - cx) ** 2 + ((Y[sl] - fy - 1.5) * 1.3) ** 2 + (Z[sl] - cz) ** 2)
    air[sl] |= (dd < 3.4 + 0.6 * N2[sl]) & (Y[sl] >= fy)
    prev = None
    for t in np.linspace(2.5, 9.5, 40):
        q = p + nrm * t; qx, qz = int(round(q[0])), int(round(q[2]))
        cells = [(qx, qz)]
        if prev and prev[0] != qx and prev[1] != qz: cells.append((qx, prev[1]))
        prev = (qx, qz)
        for a_, b_ in cells: CRAWL += [(a_, fy, b_), (a_, fy + 1, b_)]
    SECRETS.append((cx, fy, cz, nrm))
for c in CRAWL: air[c] = True
log("secrets ok")

# ---------------- Schlucht: Abgrund + Eisbrücke ----------------
gx, gz = np.meshgrid(np.arange(W), np.arange(L), indexing="ij")
pc_ = (140, 104); pr_ = (13, 10)
pit2d = (((gx - pc_[0]) / pr_[0]) ** 2 + ((gz - pc_[1]) / pr_[1]) ** 2) < 1 + 0.3 * NF
bpts = catmull([(120, 58, 100), (132, 58, 102), (146, 58, 103), (160, 58, 99)], 0.3)
bd, _ = cKDTree(bpts[:, [0, 2]]).query(np.c_[gx.ravel(), gz.ravel()], distance_upper_bound=8)
bd = bd.reshape(W, L)
bridge2d = bd < (1.7 + 0.35 * NF)
PIT_BOTTOM = 34
pit = pit2d & ~bridge2d
for y in range(PIT_BOTTOM, 62): air[:, y, :] |= pit
for y in range(54, 58): air[:, y, :] &= ~(bridge2d & pit2d)          # Brückenkörper (4 dick)
for y in range(58, 63): air[:, y, :] |= bridge2d & pit2d
log("chasm ok")

# ---------------- Eissee ----------------
lc = (180, 50); lr = (19, 15)
lake2d = (((gx - lc[0]) / lr[0]) ** 2 + ((gz - lc[1]) / lr[1]) ** 2) < 1 + 0.25 * NF
LF = CH["lake"]["floor"]
for y in range(LF - 4, LF): air[:, y, :] |= lake2d    # Wasser + Eisdecke kommen später
log("lake ok")

# ---------------- Thronsaal-Form ----------------
bx, by, bz = 150, 28, 190
R2 = np.hypot(gx - bx, gz - bz)
arena_in = R2 <= 31.5
for y in range(by, by + 13): air[:, y, :] |= arena_in
for y in range(0, by): air[:, y, :] &= ~arena_in
log("arena shape ok")

# ---------------- Felsbrocken ----------------
spl_tree = cKDTree(np.vstack(list(SPL.values())))
for name, cnt in [("icefall", 8), ("chasm", 8), ("camp", 2)]:
    c = CH[name]; cx, cy, cz = c["c"]; rx, ry, rz = c["r"]; placed = 0
    for _ in range(200):
        if placed >= cnt: break
        x = int(cx + rng.uniform(-0.8, 0.8) * rx); z = int(cz + rng.uniform(-0.8, 0.8) * rz)
        col = air[x, :, z]
        if not col.any(): continue
        y0 = int(np.argmax(col))
        if spl_tree.query([x, y0, z])[0] < 9 or pit2d[x, z] or bd[x, z] < 7: continue
        r = rng.uniform(1.6, 3.2)
        sl = bbox(np.array([x - 5, y0 - 3, z - 5]), np.array([x + 6, y0 + 6, z + 6]))
        dd = np.sqrt((X[sl] - x) ** 2 + ((Y[sl] - y0 + r * 0.35) * 1.15) ** 2 + (Z[sl] - z) ** 2) + 0.9 * N2[sl] + 0.5 * N3[sl]
        air[sl] &= ~(dd < r); placed += 1

# ---------------- Aufräumen ----------------
air = ndimage.uniform_filter(air.astype(np.float32), 3) > 0.5
for y in range(by, by + 13): air[:, y, :] |= arena_in
for y in range(0, by): air[:, y, :] &= ~arena_in
for y in range(54, 58): air[:, y, :] &= ~(bridge2d & pit2d)
for y in range(LF - 4, LF): air[:, y, :] |= lake2d
for y in range(PIT_BOTTOM, 54): air[:, y, :] |= pit
for c in CRAWL: air[c] = True
air[:3] = air[-3:] = False; air[:, :3] = air[:, -3:] = False; air[:, :, :3] = air[:, :, -3:] = False
lab, n = ndimage.label(air)
keep = lab[CH["camp"]["c"][0], CH["camp"]["floor"] + 1, CH["camp"]["c"][2]]; assert keep
air = lab == keep
solid = ~air
log("cleanup ok, air cells:", int(air.sum()))

# ---------------- Materialien ----------------
V = Volume(W, H, L)
R = rng.random((W, H, L), dtype=np.float32); R2r = rng.random((W, H, L), dtype=np.float32)
ytt = Y + 5 * NM
V.set(solid, "stone")
V.set(solid & (NM > 0.4) & (ytt >= 72), "diorite")
V.set(solid & (NM < -0.6) & (ytt >= 72), "andesite")
V.set(solid & (ytt < 72) & (ytt >= 48) & (N1 > 0.1), "tuff")
V.set(solid & (ytt < 64) & (ytt >= 52) & (N2 > 1.1), "calcite")
V.set(solid & (ytt < 48), "deepslate")

def nb(a, dx, dy, dz, fill=False):
    out = np.full_like(a, fill)
    xs = slice(max(dx, 0), W + min(dx, 0)); xd = slice(max(-dx, 0), W + min(-dx, 0))
    ys = slice(max(dy, 0), H + min(dy, 0)); yd = slice(max(-dy, 0), H + min(-dy, 0))
    zs = slice(max(dz, 0), L + min(dz, 0)); zd = slice(max(-dz, 0), L + min(-dz, 0))
    out[xd, yd, zd] = a[xs, ys, zs]; return out
airU, airD = nb(air, 0, 1, 0), nb(air, 0, -1, 0)
airN, airS, airE, airW = nb(air, 0, 0, -1), nb(air, 0, 0, 1), nb(air, 1, 0, 0), nb(air, -1, 0, 0)
solU, solD, solN, solS, solE, solW = ~airU, ~airD, ~airN, ~airS, ~airE, ~airW
floorS = solid & airU; ceilS = solid & airD & ~floorS
wallS = solid & (airN | airS | airE | airW) & ~floorS & ~ceilS
exposed = floorS | ceilS | wallS
floorA = air & solD; ceilA = air & solU
def R_(n): return region == REG[n]
TUNNELS = R_("t1") | R_("t2") | R_("t3") | R_("t4")
ICY = R_("icefall") | R_("chasm") | R_("lake") | TUNNELS
def pick(mask, options, rnd=R):
    acc = 0.0
    for st, p in options:
        V.set(mask & (rnd >= acc) & (rnd < acc + p), st); acc += p
log("surfaces ok")

deep = V.v == V.id("deepslate")
pick(exposed & deep, [("cobbled_deepslate", 0.05)], R2r)
pick(exposed & (V.v == V.id("stone")), [("cobblestone", 0.04)], R2r)
ore_m = (wallS | ceilS) & ~R_("boss") & (R2r < 0.01)
pick(ore_m & deep, [("deepslate_coal_ore", .3), ("deepslate_iron_ore", .3), ("deepslate_lapis_ore", .2), ("deepslate_redstone_ore", .2)], R)
pick(ore_m & ~deep, [("coal_ore", .45), ("iron_ore", .35), ("lapis_ore", .2)], R)

# Eis- und Schneeflächen
V.set(floorS & ICY, "snow_block")
pick(floorS & ICY & (N2 > 0.9), [("packed_ice", 1.0)])
pick(floorS & TUNNELS, [("gravel", .12), ("packed_ice", .08)], R)
V.set(wallS & ICY & (N1 + 0.6 * N2 > 0.35), "packed_ice")
V.set(wallS & ICY & (N1 + 0.6 * N2 > 1.2), "blue_ice")
V.set(ceilS & ICY & (N2 > 0.2), "packed_ice")
V.set(ceilS & ICY & (N2 > 1.0), "ice")
pick(wallS & ICY & (V.v == V.id("packed_ice")), [("ice", .12)], R2r)
# Pulverschnee-Fallen (abseits der Wege)
pfall = floorS & (R_("icefall") | R_("lake")) & (N3 > 1.6)
allxz = np.vstack(list(SPL.values()))[:, [0, 2]]
pathd, _ = cKDTree(allxz).query(np.c_[gx.ravel(), gz.ravel()], distance_upper_bound=12)
pathd = pathd.reshape(W, L)
pfall &= (pathd > 7)[:, None, :]
V.set(pfall, "powder_snow")

# Lager (Spawn)
sx, sy, sz = CH["camp"]["c"]; sfl = CH["camp"]["floor"]
Rs = np.hypot(X - sx, Z - sz)
V.set(floorS & R_("camp"), "snow_block")
pick(floorS & R_("camp") & (Rs < 9.5 + N2), [("stone_bricks", .35), ("cracked_stone_bricks", .15), ("mossy_stone_bricks", .05), ("cobblestone", .1), ("snow_block", .35)])
V.set(floorS & R_("camp") & (Rs < 4.6), "spruce_planks")
pick(wallS & R_("camp") & (Y < sfl + 3), [("stone_bricks", .3), ("cracked_stone_bricks", .1)], R2r)

# Schlucht-Grund: Pulverschnee
pitbot = np.zeros_like(air)
for y in range(PIT_BOTTOM, PIT_BOTTOM + 2): pitbot[:, y, :] = pit & air[:, y, :]
V.set(pitbot, "powder_snow")
V.set(floorS & (bridge2d & pit2d)[:, None, :], "packed_ice")
pick(floorS & (bridge2d & pit2d)[:, None, :], [("blue_ice", .25), ("snow_block", .25)], R2r)

# Eissee: Wasser unter Eisdecke, ein paar Eislöcher
lakeA = lake2d[:, None, :] & air
for y in range(LF - 4, LF - 1): V.set(lakeA & (Y == y), "water[level=0]")
top = lakeA & (Y == LF - 1)
V.set(top, "ice")
pick(top, [("packed_ice", .25), ("blue_ice", .1)], R2r)
holes = top & (N3 > 1.75) & (np.hypot(X - lc[0], Z - lc[1]) > 4)
V.set(holes, "water[level=0]")
V.set(floorS & R_("lake") & ~lake2d[:, None, :] & (N2 > 0.3), "packed_ice")

# Thronsaal-Wände
bs = R_("boss")
pick(exposed & bs, [("packed_ice", .45), ("blue_ice", .15), ("snow_block", .12), ("calcite", .1)], R)
log("materials ok")

def is_air(x, y, z): return 0 <= x < W and 0 <= y < H and 0 <= z < L and V.v[x, y, z] == 0 and air[x, y, z]
def setb(x, y, z, s): V.put(x, y, z, s)
def ceiling_above(x, y, z, maxd=40):
    for yy in range(y, min(H - 1, y + maxd)):
        if not air[x, yy + 1, z]: return yy
    return None
def ground(x, z, ylo, yhi):
    for y in range(ylo, yhi):
        if not air[x, y - 1, z] and air[x, y, z]: return y
    return None

# ---------------- Thronsaal bauen ----------------
fy = by - 1
for x in range(bx - 32, bx + 33):
    for z in range(bz - 32, bz + 33):
        r = math.hypot(x - bx, z - bz)
        if r > 27.5: continue
        ang = math.degrees(math.atan2(z - bz, x - bx)) % 360; h = R[x, fy, z]
        spoke = min(ang % 30, 30 - ang % 30) * math.pi / 180 * r < 0.75
        if r < 2.4: s = "chiseled_quartz_block"
        elif r < 3.5: s = "blue_ice"
        elif r < 5: s = "quartz_bricks"
        elif abs(r - 10) < 0.55 or abs(r - 17) < 0.55: s = "blue_ice"
        elif spoke and r < 25: s = "packed_ice"
        elif r >= 25.5: s = "snow_block" if h > .4 else "packed_ice"
        elif r < 10: s = "polished_diorite" if h > .12 else "quartz_bricks"
        elif r < 17: s = "quartz_bricks" if h > .15 else "smooth_quartz"
        else: s = "polished_diorite" if h > .2 else ("snow_block" if h > .08 else "calcite")
        setb(x, fy, z, s)
# Eisstacheln-Ring
def spike(x, z, hgt, rad, mat=("packed_ice", "blue_ice"), tilt=(0, 0), ylo=0, yhi=128):
    y0 = ground(x, z, ylo, yhi)
    if y0 is None: return
    for i in range(-1, hgt):
        rr = rad * (1 - i / hgt) + 0.3
        cx, cz = x + tilt[0] * i, z + tilt[1] * i
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if math.hypot(dx + (cx - round(cx)), dz + (cz - round(cz))) <= rr:
                    xx, zz = int(round(cx)) + dx, int(round(cz)) + dz
                    if (air[xx, y0 + i, zz] and V.v[xx, y0 + i, zz] in (0,)) or i < 0:
                        setb(xx, y0 + i, zz, mat[0] if rng.random() > .25 else mat[1])
for k in range(28):
    ang = 2 * math.pi * k / 28 + rng.uniform(-.05, .05)
    if abs(math.degrees(ang) % 360 - 270) < 14: continue   # Eingang (Norden) frei
    rr = rng.uniform(28.5, 31)
    spike(int(bx + rr * math.cos(ang)), int(bz + rr * math.sin(ang)), int(rng.integers(5, 13)), rng.uniform(1.2, 2.2),
          tilt=(math.cos(ang) * .15, math.sin(ang) * .15), ylo=by - 2, yhi=by + 6)
# Quarz-Säulen mit Eis-Kapitell und Seelaterne
for k in range(8):
    ang = math.radians(22.5 + 45 * k)
    px, pz = int(round(bx + 20 * math.cos(ang))), int(round(bz + 20 * math.sin(ang)))
    if abs(px - bx) <= 6 and pz < bz: continue
    hgt = int(rng.integers(13, 19))
    for y in range(by, by + hgt):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if not air[px + dx, y, pz + dz]: continue
                corner = abs(dx) + abs(dz) == 2
                if y == by: s = "chiseled_quartz_block"
                elif y >= by + hgt - 2: s = "blue_ice" if not corner else "packed_ice"
                else: s = "quartz_pillar[axis=y]" if not corner else "smooth_quartz"
                setb(px + dx, y, pz + dz, s)
    if is_air(px, by + hgt, pz): setb(px, by + hgt, pz, "sea_lantern")
# Thron im Süden
tz0 = bz + 21
for dz in range(-2, 4):
    for dx in range(-4, 5):
        h = 1 if dz < 0 else 2
        for y in range(by, by + h): setb(bx + dx, y, tz0 + dz, "quartz_bricks" if abs(dx) < 4 else "chiseled_quartz_block")
for dx in (-1, 0, 1):
    setb(bx + dx, by + 2, tz0 + 1, "smooth_quartz")
    for y in range(by + 2, by + 8): setb(bx + dx, y, tz0 + 2, "blue_ice" if dx == 0 else "packed_ice")
    setb(bx + dx, by + 8, tz0 + 2, "packed_ice")
for dx in (-2, 2):
    for y in range(by + 2, by + 4): setb(bx + dx, y, tz0 + 1, "packed_ice")
    setb(bx + dx, by + 4, tz0 + 1, "sea_lantern")
setb(bx, by + 9, tz0 + 2, "blue_ice")
# Hängende Seelaternen an Ketten
for k in range(10):
    ang = rng.uniform(0, 2 * math.pi); rr = rng.uniform(6, 22)
    x, z = int(bx + rr * math.cos(ang)), int(bz + rr * math.sin(ang))
    yc = ceiling_above(x, by + 2, z)
    if yc and yc - by > 12:
        n = int(rng.integers(4, max(5, yc - by - 9)))
        if all(is_air(x, yc - i, z) for i in range(n)):
            for i in range(n - 1): setb(x, yc - i, z, "chain[axis=y]")
            setb(x, yc - n + 1, z, "sea_lantern")
# Tor
gz_ = 160
gate_cells = [(x, y) for x in range(bx - 8, bx + 9) for y in range(by - 1, by + 10) if air[x, y, gz_]]
xs_ = [c[0] for c in gate_cells]; ys_ = [c[1] for c in gate_cells]
gx0, gx1, gy1 = min(xs_), max(xs_), max(ys_)
for x in range(gx0 - 2, gx1 + 3):
    for y in range(by - 1, gy1 + 3):
        for dz in (-1, 0, 1):
            if not air[x, y, gz_ + dz]: setb(x, y, gz_ + dz, "quartz_bricks" if (x + y) % 6 else "chiseled_quartz_block")
for x, y in gate_cells:
    if abs(x - bx) <= 2 and by <= y < by + 5: setb(x, y, gz_, "iron_bars[east=true,west=true]")
    elif y >= by: setb(x, y, gz_, "packed_ice" if y < by + 7 else "quartz_bricks")
log("throne ok")

# ---------------- Lager-Deko ----------------
setb(sx, sfl, sz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
for k in range(4):
    ang = math.pi / 4 + k * math.pi / 2
    x, z = int(round(sx + 6 * math.cos(ang))), int(round(sz + 6 * math.sin(ang)))
    y0 = ground(x, z, sfl - 2, sfl + 4)
    if y0 is None: continue
    for y in range(y0, y0 + 3): setb(x, y, z, "spruce_log[axis=y]")
    setb(x, y0 + 3, z, "lantern[hanging=false]")
for (dx, dz) in [(-3, 4), (4, -3)]:
    y0 = ground(sx + dx, sz + dz, sfl - 2, sfl + 4)
    if y0: setb(sx + dx, y0, sz + dz, "barrel[facing=up,open=false]")
# Zelt (Fichtenholz-Gerüst mit weißer Wolle)
tx, tz = sx - 7, sz - 2
for dz in range(0, 5):
    for i, (dx, dy) in enumerate([(-2, 0), (-1, 1), (0, 2), (1, 1), (2, 0)]):
        if is_air(tx + dx, sfl + dy, tz + dz):
            setb(tx + dx, sfl + dy, tz + dz, "spruce_planks" if dz in (0, 4) and dx == 0 else "white_wool")
log("camp ok")

# ---------------- Gefrorene Wasserfälle ----------------
ifl = CH["icefall"]["floor"]
walls = np.argwhere(wallS & R_("icefall") & (Y > ifl + 8) & (Y < ifl + 14))
rng.shuffle(walls)
falls = []
for p in walls:
    if len(falls) >= 6: break
    if any(math.hypot(p[0] - q[0], p[2] - q[2]) < 14 for q in falls): continue
    falls.append(p)
for (fx_, fy_, fz_) in falls:
    rw = rng.uniform(2.2, 3.6)
    sl = bbox(np.array([fx_ - 6, ifl - 2, fz_ - 6]), np.array([fx_ + 7, H - 4, fz_ + 7]))
    xx, yy, zz = X[sl], Y[sl], Z[sl]
    dist = np.hypot(xx - fx_, zz - fz_)
    near_wall = (solN | solS | solE | solW | solU)[sl]
    m = air[sl] & (V.v[sl] == 0) & near_wall & (dist < rw + 0.8 * N2[sl])
    pool = floorS[sl] & (dist < rw + 3 + N2[sl])
    sub = V.v[sl]
    r_ = R[sl]
    sub[m] = np.where(dist[m] < rw * 0.45, V.id("blue_ice"), np.where(r_[m] < 0.5, V.id("packed_ice"), V.id("ice")))
    sub[pool] = np.where(r_[pool] < 0.5, V.id("blue_ice"), V.id("packed_ice"))
    V.v[sl] = sub
# Eiszapfen von der Decke + Eisspitzen vom Boden
for x, y, z in np.argwhere(ceilA & ICY & ~TUNNELS & (V.v == 0) & (R < 0.035)):
    n = int(rng.integers(1, 5))
    if all(is_air(x, y - i, z) for i in range(n + 3)):
        for i in range(n): setb(x, y - i, z, "packed_ice" if i < n - 1 else "ice")
for name, cnt in [("icefall", 7), ("chasm", 6), ("lake", 5)]:
    c = CH[name]; placed = 0
    for _ in range(300):
        if placed >= cnt: break
        x = int(c["c"][0] + rng.uniform(-.75, .75) * c["r"][0]); z = int(c["c"][2] + rng.uniform(-.75, .75) * c["r"][2])
        if pit2d[x, z] or bd[x, z] < 6 or lake2d[x, z] or spl_tree.query([x, c["floor"] + 1, z])[0] < 8: continue
        spike(x, z, int(rng.integers(6, 16)), rng.uniform(1.4, 2.6), tilt=(rng.uniform(-.2, .2), rng.uniform(-.2, .2)), ylo=c["floor"] - 3, yhi=c["floor"] + 8)
        placed += 1
# Schneeschichten auf Böden
cand = floorA & (V.v == 0) & (ICY | R_("camp")) & nb(np.isin(V.v, [V.id("snow_block"), V.id("stone_bricks"), V.id("cobblestone")]), 0, -1, 0)
for st, lo, hi in [("snow[layers=1]", 0, .22), ("snow[layers=2]", .22, .3), ("snow[layers=3]", .3, .33)]:
    V.set(cand & (R2r >= lo) & (R2r < hi), st)
# Tunnel-Laternen
for name, S in SPL.items():
    for j in range(20, len(S) - 20, 40):
        p = S[j]; x, z = int(round(p[0])), int(round(p[2]))
        yc = ceiling_above(x, int(p[1]), z, 10)
        if yc and yc - (p[1] - 2) >= 5 and is_air(x, yc, z) and is_air(x, yc - 1, z):
            setb(x, yc, z, "chain[axis=y]"); setb(x, yc - 1, z, "soul_lantern[hanging=true]")
log("decor ok")

# ---------------- Unsichtbares Licht ----------------
LIGHT = {"camp": (6, 12), "icefall": (7, 13), "chasm": (7, 13), "lake": (7, 13), "boss": (6, 14), "t1": (7, 11), "t2": (7, 11), "t3": (7, 11), "t4": (7, 11)}
for name, (sp, lvl) in LIGHT.items():
    pts = np.argwhere(floorA & R_(name)); rng.shuffle(pts); chosen = []
    for p in pts:
        if len(chosen) > 400: break
        if chosen and np.min(np.abs(np.array(chosen) - p).sum(1)) < sp: continue
        x, y, z = p
        if is_air(x, y + 3, z): setb(x, y + 3, z, f"light[level={lvl},waterlogged=false]"); chosen.append(p)
# Licht über dem Abgrund und See (dort gibt es keinen Boden-Luftblock im Raster)
for x in range(110, 172, 7):
    for z in range(80, 130, 7):
        if pit2d[x, z] and is_air(x, 60, z): setb(x, 60, z, "light[level=12,waterlogged=false]")
for x in range(160, 202, 7):
    for z in range(34, 68, 7):
        if lake2d[x, z] and is_air(x, LF + 3, z): setb(x, LF + 3, z, "light[level=12,waterlogged=false]")
log("lights ok")

# ---------------- Marker + Begehbarkeit ----------------
PASS = ("air", "light", "snow", "iron_bars", "chain", "soul_lantern", "lantern")
pas = np.array([any(n.replace("minecraft:", "").split("[")[0] == p for p in PASS) for n in V.palette])
P = pas[V.v]
badbelow = np.array([n.split("[")[0].replace("minecraft:", "") in ("water", "powder_snow", "lava") for n in V.palette])[V.v]
stand = np.zeros_like(P); stand[:, 1:-1, :] = P[:, 1:-1, :] & P[:, 2:, :] & ~P[:, :-2, :] & ~badbelow[:, :-2, :]
markers = {"name": "frostfang_caverns", "size": [W, H, L], "note": "Koordinaten relativ zur Schematic-Ecke (min x,y,z)",
           "player_spawn": [sx + 2, sfl, sz + 2], "regions": {}, "chests": [], "secret_chests": [],
           "hazards": {"chasm_pit": {"center": [pc_[0], PIT_BOTTOM, pc_[1]], "reset_below_y": PIT_BOTTOM + 6, "checkpoint": [122, 59, 100]},
                       "powder_snow": "Pulverschnee-Fallen im Wasserfall-Saal und am See"},
           "boss": {"spawn": [bx, by, bz], "throne": [bx, by + 2, tz0 + 1], "arena_center": [bx, by, bz], "arena_radius": 27,
                    "gate": {"z": gz_, "x": [bx - 2, bx + 2], "y": [by, by + 4]}, "arena_entry": [bx, by, bz - 24]}}
st = tuple(markers["player_spawn"])
if not stand[st]:
    for dy in range(-2, 4):
        if stand[st[0], st[1] + dy, st[2]]: st = (st[0], st[1] + dy, st[2]); break
markers["player_spawn"] = list(map(int, st))
seen = np.zeros_like(P); dq = deque([st]); seen[st] = True
while dq:
    x, y, z = dq.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1, -1, -2, -3):
            nx, ny, nz = x + dx, y + dy, z + dz
            if stand[nx, ny, nz] and not seen[nx, ny, nz]:
                if dy == 1 and not P[x, y + 2, z]: continue
                seen[nx, ny, nz] = True; dq.append((nx, ny, nz)); break
assert seen[bx, by, bz], "Boss nicht erreichbar!"

def sample_points(mask, n, mind):
    c = np.argwhere(mask & seen); rng.shuffle(c); pts = []
    for p in c:
        if len(pts) >= n: break
        if all(np.linalg.norm(p - q) >= mind for q in pts): pts.append(p)
    return [list(map(int, p)) for p in pts]
for name, cnt, mind in [("icefall", 10, 7), ("chasm", 10, 7), ("lake", 12, 7), ("t1", 2, 8), ("t2", 3, 8), ("t3", 2, 8), ("t4", 4, 8)]:
    markers["regions"][name] = {"mob_spawns": sample_points(R_(name), cnt, mind)}
for name in ["icefall", "chasm", "lake"]:
    m = R_(name) & (~airN | ~airS)
    for p in sample_points(m, 2, 14):
        x, y, z = p
        setb(x, y, z, f"chest[facing={'south' if not air[x, y, z - 1] else 'north'},type=single,waterlogged=false]")
        markers["chests"].append({"pos": p, "region": name})
for (cx, fy_, cz, nrm) in SECRETS:
    fac = "east" if nrm[0] < -0.5 else "west" if nrm[0] > 0.5 else ("south" if nrm[2] < 0 else "north")
    setb(cx, fy_, cz, f"chest[facing={fac},type=single,waterlogged=false]")
    ok = any(seen[cx + dx, fy_ + dy, cz + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1, -1))
    assert ok, ("Secret nicht erreichbar", cx, fy_, cz)
    markers["secret_chests"].append([int(cx), int(fy_), int(cz)])
log("walk ok: Zellen", int(seen.sum()), "Mobspawns", sum(len(r["mob_spawns"]) for r in markers["regions"].values()))

V.save_schem(f"{OUT}/frostfang_caverns.schem")
np.save(f"{OUT}/vol.npy", V.v)
json.dump(V.palette, open(f"{OUT}/palette.json", "w"), indent=0)
json.dump(markers, open(f"{OUT}/markers.json", "w"), indent=2)
log("saved; palette size", len(V.palette))
