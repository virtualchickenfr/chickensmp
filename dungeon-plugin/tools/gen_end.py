"""ChickenSMP Dungeon 3 - 'The Void Rift' (End theme).
Outer Landing (spawn) -> Chorus Grove -> Purpur Ruins -> The Rift (void chasm with an obsidian bridge)
-> Obsidian Spires -> The Void Throne (boss).
Output: OUT/end.schem, markers.json, vol.npy, palette.json (same format as gen_frost.py)."""
import numpy as np, json, math, time, sys, os
from collections import deque
from scipy import ndimage
from scipy.spatial import cKDTree
sys.path.insert(0, os.path.dirname(__file__))
from kit import fbm, Volume

SEED = int(sys.argv[1]) if len(sys.argv) > 1 else 33
OUT = os.environ.get("OUT", "/tmp/end"); os.makedirs(OUT, exist_ok=True)
W, H, L = 224, 128, 640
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

# ---------------- chambers ----------------
CH = {
    "camp":    dict(c=(40, 102, 36),   r=(15, 9, 14),  floor=98, famp=0.0, namp=2.0),
    "chorus":  dict(c=(92, 94, 118),   r=(30, 20, 30), floor=82, famp=1.2, namp=4.0),
    "ruins":   dict(c=(150, 86, 222),  r=(34, 22, 30), floor=72, famp=0.8, namp=4.0),
    "rift":    dict(c=(118, 74, 332),  r=(36, 30, 32), floor=56, famp=1.4, namp=5.0),
    "spires":  dict(c=(72, 62, 444),   r=(32, 24, 30), floor=44, famp=1.0, namp=4.0),
    "boss":    dict(c=(120, 42, 568),  r=(36, 24, 34), floor=28, famp=0.0, namp=3.0),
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
    "t1": [(42, 100, 40), (52, 99, 56), (62, 96, 72), (72, 91, 88), (82, 86, 100), (90, 84, 112)],
    "t2": [(104, 84, 132), (116, 82, 150), (128, 80, 170), (138, 77, 188), (146, 75, 204), (150, 74, 214)],
    "t3": [(150, 74, 238), (148, 70, 256), (142, 65, 276), (134, 60, 294), (128, 58, 306)],
    "t4": [(104, 58, 358), (94, 55, 378), (86, 51, 398), (78, 48, 416), (74, 46, 432)],
    "t5": [(74, 46, 458), (84, 43, 478), (98, 39, 498), (110, 35, 516), (118, 31, 528), (120, 30, 540)],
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

# ---------------- secret rooms ----------------
SECRETS, CRAWL = [], []
for name, frac, side in [("t1", 0.55, 1), ("t3", 0.5, -1), ("t5", 0.45, -1)]:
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

# ---------------- the rift: void chasm + obsidian bridge ----------------
gx, gz = np.meshgrid(np.arange(W), np.arange(L), indexing="ij")
RF = CH["rift"]["floor"]
pc_ = (118, 332); pr_ = (24, 19)
pit2d = (((gx - pc_[0]) / pr_[0]) ** 2 + ((gz - pc_[1]) / pr_[1]) ** 2) < 1 + 0.3 * NF
bpts = catmull([(128, RF, 306), (126, RF, 318), (120, RF, 332), (112, RF, 346), (104, RF, 358)], 0.3)
bd, _ = cKDTree(bpts[:, [0, 2]]).query(np.c_[gx.ravel(), gz.ravel()], distance_upper_bound=8)
bd = bd.reshape(W, L)
bridge2d = bd < (1.6 + 0.3 * NF)
PIT_BOTTOM = 4
pit = pit2d & ~bridge2d
for y in range(PIT_BOTTOM, RF + 4): air[:, y, :] |= pit
for y in range(RF - 4, RF): air[:, y, :] &= ~(bridge2d & pit2d)
for y in range(RF, RF + 5): air[:, y, :] |= bridge2d & pit2d
log("rift ok")

# ---------------- throne arena shape ----------------
bx, by, bz = 120, 28, 568
R2 = np.hypot(gx - bx, gz - bz)
arena_in = R2 <= 31.5
for y in range(by, by + 14): air[:, y, :] |= arena_in
for y in range(0, by): air[:, y, :] &= ~arena_in
log("arena shape ok")

# ---------------- cleanup ----------------
air = ndimage.uniform_filter(air.astype(np.float32), 3) > 0.5
for y in range(by, by + 14): air[:, y, :] |= arena_in
for y in range(0, by): air[:, y, :] &= ~arena_in
for y in range(RF - 4, RF): air[:, y, :] &= ~(bridge2d & pit2d)
for y in range(PIT_BOTTOM, RF - 4): air[:, y, :] |= pit
for c in CRAWL: air[c] = True
air[:3] = air[-3:] = False; air[:, :3] = air[:, -3:] = False; air[:, :, :3] = air[:, :, -3:] = False
lab, n = ndimage.label(air)
keep = lab[CH["camp"]["c"][0], CH["camp"]["floor"] + 1, CH["camp"]["c"][2]]; assert keep
air = lab == keep
solid = ~air
log("cleanup ok, air cells:", int(air.sum()))

# ---------------- materials ----------------
V = Volume(W, H, L)
R = rng.random((W, H, L), dtype=np.float32); R2r = rng.random((W, H, L), dtype=np.float32)
V.set(solid, "end_stone")
V.set(solid & (NM > 0.9), "end_stone_bricks")
V.set(solid & (NM < -1.0) & (N1 > 0.2), "obsidian")
V.set(solid & (Y < 40) & (N1 > 0.5), "obsidian")

def nb(a, dx, dy, dz, fill=False):
    out = np.full_like(a, fill)
    xs = slice(max(dx, 0), W + min(dx, 0)); xd = slice(max(-dx, 0), W + min(-dx, 0))
    ys = slice(max(dy, 0), H + min(dy, 0)); yd = slice(max(-dy, 0), H + min(-dy, 0))
    zs = slice(max(dz, 0), L + min(dz, 0)); zd = slice(max(-dz, 0), L + min(-dz, 0))
    out[xd, yd, zd] = a[xs, ys, zs]; return out
airU, airD = nb(air, 0, 1, 0), nb(air, 0, -1, 0)
airN, airS, airE, airW = nb(air, 0, 0, -1), nb(air, 0, 0, 1), nb(air, 1, 0, 0), nb(air, -1, 0, 0)
solU = ~airU
floorS = solid & airU; ceilS = solid & airD & ~floorS
wallS = solid & (airN | airS | airE | airW) & ~floorS & ~ceilS
exposed = floorS | ceilS | wallS
floorA = air & ~airD; ceilA = air & solU
def R_(n): return region == REG[n]
TUNNELS = R_("t1") | R_("t2") | R_("t3") | R_("t4") | R_("t5")
def pick(mask, options, rnd=R):
    acc = 0.0
    for st, p in options:
        V.set(mask & (rnd >= acc) & (rnd < acc + p), st); acc += p
log("surfaces ok")

# walls: crying obsidian veins, purpur streaks in the ruins
V.set(wallS & (N1 + 0.6 * N2 > 1.5), "obsidian")
V.set(wallS & (N1 + 0.6 * N2 > 1.9) & (N3 > 0.4), "crying_obsidian")
pick(exposed & (V.v == V.id("end_stone")), [("end_stone_bricks", .05)], R2r)
# floors per region
V.set(floorS & R_("chorus"), "end_stone")
pick(floorS & R_("chorus") & (N2 > 0.6), [("purpur_block", .15), ("end_stone_bricks", .2)], R2r)
V.set(floorS & R_("ruins") & (N2 > -0.4), "purpur_block")
pick(floorS & R_("ruins"), [("end_stone_bricks", .22), ("purpur_pillar[axis=x]", .06)], R2r)
V.set(wallS & R_("ruins") & (Y < CH["ruins"]["floor"] + 5) & (N2 > 0.2), "purpur_block")
V.set(floorS & R_("spires") & (N2 + 0.5 * N3 > 0.1), "obsidian")
pick(floorS & R_("spires") & (N2 + 0.5 * N3 > 0.1), [("crying_obsidian", .03)], R2r)
V.set(floorS & R_("rift") & (N2 > 0.5), "end_stone_bricks")
pick(floorS & TUNNELS, [("end_stone_bricks", .12), ("obsidian", .05)], R)
# throne walls
V.set(exposed & R_("boss") & (N2 + 0.4 * N3 > 0.3), "obsidian")
pick(exposed & R_("boss") & (N2 + 0.4 * N3 > 0.3), [("crying_obsidian", .06)], R)
# rift: obsidian bridge with purpur edges
V.set(floorS & (bridge2d & pit2d)[:, None, :], "obsidian")
edge = (bridge2d & pit2d) & (bd > 0.9 + 0.3 * NF)
V.set(floorS & edge[:, None, :], "purpur_block")
log("materials ok")

def is_air(x, y, z): return 0 <= x < W and 0 <= y < H and 0 <= z < L and V.v[x, y, z] == 0 and air[x, y, z]
def setb(x, y, z, s): V.put(x, y, z, s)
def ceiling_above(x, y, z, maxd=40):
    for yy in range(y, min(H - 1, y + maxd)):
        if not air[x, yy + 1, z]: return yy
    return None
def ground(x, z, ylo, yhi):
    for y in range(ylo, yhi):
        if 0 < y < H and not air[x, y - 1, z] and air[x, y, z]: return y
    return None
allxz = np.vstack(list(SPL.values()))[:, [0, 2]]
pathd, _ = cKDTree(allxz).query(np.c_[gx.ravel(), gz.ravel()], distance_upper_bound=14)
pathd = pathd.reshape(W, L)

# ---------------- throne ----------------
fy = by - 1
for x in range(bx - 32, bx + 33):
    for z in range(bz - 32, bz + 33):
        r = math.hypot(x - bx, z - bz)
        if r > 27.5: continue
        ang = math.degrees(math.atan2(z - bz, x - bx)) % 360; h = R[x, fy, z]
        spoke = min(ang % 45, 45 - ang % 45) * math.pi / 180 * r < 0.8
        if r < 2.4: s = "crying_obsidian"
        elif r < 3.6: s = "bedrock"
        elif r < 5.5: s = "obsidian"
        elif abs(r - 11) < 0.6 or abs(r - 19) < 0.6: s = "purpur_block"
        elif spoke and r < 25: s = "purpur_pillar[axis=y]"
        elif r >= 25.5: s = "obsidian" if h > .72 else "end_stone_bricks"
        elif r < 11: s = "end_stone_bricks" if h > .15 else "end_stone"
        elif r < 19: s = "obsidian" if h > .82 else ("purpur_block" if h > .74 else "end_stone_bricks")
        else: s = "end_stone_bricks" if h > .2 else "end_stone"
        setb(x, fy, z, s)
# end-rod ring around the bedrock basin
for k in range(8):
    a = math.radians(22.5 + 45 * k)
    setb(int(round(bx + 4.5 * math.cos(a))), by, int(round(bz + 4.5 * math.sin(a))), "end_rod[facing=up]")
def spike(x, z, hgt, rad, mat=("obsidian", "crying_obsidian"), tilt=(0, 0), ylo=0, yhi=128):
    y0 = ground(x, z, ylo, yhi)
    if y0 is None: return
    for i in range(-1, hgt):
        rr = rad * (1 - i / hgt) + 0.3
        cx, cz = x + tilt[0] * i, z + tilt[1] * i
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if math.hypot(dx + (cx - round(cx)), dz + (cz - round(cz))) <= rr:
                    xx, zz = int(round(cx)) + dx, int(round(cz)) + dz
                    if 0 <= xx < W and 0 <= zz < L and 0 <= y0 + i < H and ((air[xx, y0 + i, zz] and V.v[xx, y0 + i, zz] == 0) or i < 0):
                        setb(xx, y0 + i, zz, mat[0] if rng.random() > .2 else mat[1])
for k in range(26):
    ang = 2 * math.pi * k / 26 + rng.uniform(-.05, .05)
    if abs(math.degrees(ang) % 360 - 270) < 15: continue   # entrance (north) free
    rr = rng.uniform(28.5, 31)
    spike(int(bx + rr * math.cos(ang)), int(bz + rr * math.sin(ang)), int(rng.integers(6, 14)), rng.uniform(1.3, 2.3),
          tilt=(math.cos(ang) * .12, math.sin(ang) * .12), ylo=by - 2, yhi=by + 6)
# obsidian towers with iron cages and end rods (like the dragon fight)
def tower(px, pz, y0, hgt, cage=True):
    for y in range(y0, y0 + hgt):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if not (0 <= px + dx < W and 0 <= pz + dz < L) or not air[px + dx, y, pz + dz]: continue
                setb(px + dx, y, pz + dz, "crying_obsidian" if (y - y0) % 7 == 3 and abs(dx) + abs(dz) == 1 else "obsidian")
    top = y0 + hgt
    if cage:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if abs(dx) + abs(dz) == 0: continue
                for y in range(top, top + 3):
                    if is_air(px + dx, y, pz + dz):
                        ew = "true" if dx == 0 else "false"; ns = "true" if dz == 0 else "false"
                        setb(px + dx, y, pz + dz, f"iron_bars[east={ew},west={ew},north={ns},south={ns}]")
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if is_air(px + dx, top + 3, pz + dz): setb(px + dx, top + 3, pz + dz, "iron_bars[east=true,west=true,north=true,south=true]" if abs(dx) + abs(dz) else "obsidian")
    if is_air(px, top, pz): setb(px, top, pz, "end_rod[facing=up]")
    if is_air(px, top + 1, pz): setb(px, top + 1, pz, "light[level=15,waterlogged=false]")
for k in range(8):
    ang = math.radians(22.5 + 45 * k)
    px, pz = int(round(bx + 20 * math.cos(ang))), int(round(bz + 20 * math.sin(ang)))
    if abs(px - bx) <= 6 and pz < bz: continue
    tower(px, pz, by, int(rng.integers(11, 17)))
# throne in the south
tz0 = bz + 21
for dz in range(-2, 4):
    for dx in range(-4, 5):
        h = 1 if dz < 0 else 2
        for y in range(by, by + h): setb(bx + dx, y, tz0 + dz, "purpur_block" if abs(dx) < 4 else "purpur_pillar[axis=y]")
for dx in (-1, 0, 1):
    setb(bx + dx, by + 2, tz0 + 1, "purpur_slab[type=bottom,waterlogged=false]")
    for y in range(by + 2, by + 9): setb(bx + dx, y, tz0 + 2, "crying_obsidian" if dx == 0 else "obsidian")
for dx in (-2, 2):
    for y in range(by + 2, by + 5): setb(bx + dx, y, tz0 + 1, "purpur_pillar[axis=y]")
    setb(bx + dx, by + 5, tz0 + 1, "end_rod[facing=up]")
setb(bx, by + 9, tz0 + 2, "end_rod[facing=up]")
# hanging end rods
for k in range(12):
    ang = rng.uniform(0, 2 * math.pi); rr = rng.uniform(6, 24)
    x, z = int(bx + rr * math.cos(ang)), int(bz + rr * math.sin(ang))
    yc = ceiling_above(x, by + 2, z)
    if yc and yc - by > 12:
        n = int(rng.integers(3, max(4, yc - by - 10)))
        if all(is_air(x, yc - i, z) for i in range(n)):
            for i in range(n - 1): setb(x, yc - i, z, "chain[axis=y]")
            setb(x, yc - n + 1, z, "end_rod[facing=down]")
# gate
gz_ = 538
gate_cells = [(x, y) for x in range(bx - 8, bx + 9) for y in range(by - 1, by + 10) if air[x, y, gz_]]
xs_ = [c[0] for c in gate_cells]; ys_ = [c[1] for c in gate_cells]
gx0, gx1, gy1 = min(xs_), max(xs_), max(ys_)
for x in range(gx0 - 2, gx1 + 3):
    for y in range(by - 1, gy1 + 3):
        for dz in (-1, 0, 1):
            if not air[x, y, gz_ + dz]: setb(x, y, gz_ + dz, "purpur_block" if (x + y) % 6 else "purpur_pillar[axis=y]")
for x, y in gate_cells:
    if abs(x - bx) <= 2 and by <= y < by + 5: setb(x, y, gz_, "iron_bars[east=true,west=true]")
    elif y >= by: setb(x, y, gz_, "obsidian" if y < by + 7 else "purpur_block")
log("throne ok")

# ---------------- camp: the outer landing ----------------
sx, sy, sz = CH["camp"]["c"]; sfl = CH["camp"]["floor"]
for x in range(sx - 13, sx + 14):
    for z in range(sz - 13, sz + 14):
        r = math.hypot(x - sx, z - sz)
        y0 = ground(x, z, sfl - 3, sfl + 4)
        if y0 is None or r > 11 + NF[x, z]: continue
        s = "purpur_block" if r < 3.5 else ("purpur_pillar[axis=y]" if abs(r - 6) < 0.6 else ("end_stone_bricks" if R[x, y0 - 1, z] > .2 else "end_stone"))
        setb(x, y0 - 1, z, s)
setb(sx, sfl, sz, "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
for k in range(4):
    ang = math.pi / 4 + k * math.pi / 2
    x, z = int(round(sx + 7 * math.cos(ang))), int(round(sz + 7 * math.sin(ang)))
    y0 = ground(x, z, sfl - 3, sfl + 4)
    if y0 is None: continue
    for y in range(y0, y0 + 3): setb(x, y, z, "purpur_pillar[axis=y]")
    setb(x, y0 + 3, z, "end_rod[facing=up]")
for (dx, dz) in [(-3, 4), (4, -3), (5, 4)]:
    y0 = ground(sx + dx, sz + dz, sfl - 3, sfl + 4)
    if y0: setb(sx + dx, y0, sz + dz, "barrel[facing=up,open=false]")
log("camp ok")

# ---------------- chorus grove ----------------
chorus_cells = set()
def chorus_tree(x, z, y0, hgt):
    cells = []
    for i in range(hgt): cells.append((x, y0 + i, z))
    for k in range(int(rng.integers(1, 4))):
        by_ = y0 + int(rng.integers(2, max(3, hgt - 1)))
        dx, dz = [(1, 0), (-1, 0), (0, 1), (0, -1)][int(rng.integers(4))]
        ln = int(rng.integers(1, 3))
        for j in range(1, ln + 1): cells.append((x + dx * j, by_, z + dz * j))
        up = int(rng.integers(1, 3))
        for j in range(1, up + 1): cells.append((x + dx * ln, by_ + j, z + dz * ln))
    return cells
c = CH["chorus"]; placed = 0
for _ in range(900):
    if placed >= 34: break
    x = int(c["c"][0] + rng.uniform(-.85, .85) * c["r"][0]); z = int(c["c"][2] + rng.uniform(-.85, .85) * c["r"][2])
    if pathd[x, z] < 6: continue
    y0 = ground(x, z, c["floor"] - 3, c["floor"] + 10)
    if y0 is None or not R_("chorus")[x, y0, z]: continue
    cells = chorus_tree(x, z, y0, int(rng.integers(4, 9)))
    if not all(is_air(*p) and air[p[0], p[1] + 1, p[2]] for p in cells): continue
    for p in cells: chorus_cells.add(p)
    setb(x, y0 - 1, z, "end_stone")
    placed += 1
for (x, y, z) in chorus_cells:
    nb6 = {"up": (x, y + 1, z) in chorus_cells, "down": (x, y - 1, z) in chorus_cells or V.get(x, y - 1, z) == "minecraft:end_stone",
           "north": (x, y, z - 1) in chorus_cells, "south": (x, y, z + 1) in chorus_cells, "east": (x + 1, y, z) in chorus_cells, "west": (x - 1, y, z) in chorus_cells}
    st = ",".join(f"{k}={'true' if v else 'false'}" for k, v in sorted(nb6.items()))
    setb(x, y, z, f"chorus_plant[{st}]")
for (x, y, z) in list(chorus_cells):
    if (x, y + 1, z) not in chorus_cells and is_air(x, y + 1, z) and rng.random() < 0.6:
        setb(x, y + 1, z, "chorus_flower[age=5]")
log("chorus ok", placed)

# ---------------- purpur ruins ----------------
c = CH["ruins"]; placed = 0
for _ in range(400):
    if placed >= 14: break
    x = int(c["c"][0] + rng.uniform(-.8, .8) * c["r"][0]); z = int(c["c"][2] + rng.uniform(-.8, .8) * c["r"][2])
    if pathd[x, z] < 6: continue
    y0 = ground(x, z, c["floor"] - 3, c["floor"] + 8)
    if y0 is None: continue
    hgt = int(rng.integers(3, 12))
    ok = True
    for y in range(y0, y0 + hgt):
        if not is_air(x, y, z): ok = False; break
    if not ok: continue
    big = rng.random() < 0.4
    for y in range(y0, y0 + hgt):
        for dx in ((-1, 0, 1) if big else (0,)):
            for dz in ((-1, 0, 1) if big else (0,)):
                if is_air(x + dx, y, z + dz):
                    corner = abs(dx) + abs(dz) == 2
                    setb(x + dx, y, z + dz, "purpur_pillar[axis=y]" if not corner else ("purpur_block" if rng.random() > .3 else "end_stone_bricks"))
    top = y0 + hgt
    if is_air(x, top, z): setb(x, top, z, "purpur_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]" if rng.random() < .5 else "end_rod[facing=up]")
    placed += 1
# broken arches between pillars + magenta glass shards
for _ in range(10):
    x = int(c["c"][0] + rng.uniform(-.7, .7) * c["r"][0]); z = int(c["c"][2] + rng.uniform(-.7, .7) * c["r"][2])
    if pathd[x, z] < 5: continue
    y0 = ground(x, z, c["floor"] - 3, c["floor"] + 8)
    if y0 is None: continue
    for i in range(int(rng.integers(3, 7))):
        if is_air(x + i, y0 + 5, z): setb(x + i, y0 + 5, z, "purpur_slab[type=top,waterlogged=false]")
    if is_air(x, y0, z + 2): setb(x, y0, z + 2, "magenta_stained_glass")
log("ruins ok")

# ---------------- obsidian spires ----------------
c = CH["spires"]; placed = 0
for _ in range(400):
    if placed >= 9: break
    x = int(c["c"][0] + rng.uniform(-.75, .75) * c["r"][0]); z = int(c["c"][2] + rng.uniform(-.75, .75) * c["r"][2])
    if pathd[x, z] < 7: continue
    y0 = ground(x, z, c["floor"] - 3, c["floor"] + 8)
    if y0 is None: continue
    yc = ceiling_above(x, y0, z)
    if yc is None or yc - y0 < 14: continue
    tower(x, z, y0, int(rng.integers(8, min(20, yc - y0 - 5))), cage=rng.random() < 0.6)
    placed += 1
log("spires ok", placed)

# ---------------- rift decoration ----------------
for x, y, z in np.argwhere(wallS & R_("rift") & (R < 0.012)):
    if is_air(x, y + 1, z): pass
# end rods hanging from all ceilings (not tunnels)
for x, y, z in np.argwhere(ceilA & ~TUNNELS & (V.v == 0) & (R < 0.012)):
    if is_air(x, y - 1, z) and is_air(x, y - 2, z): setb(x, y, z, "end_rod[facing=down]")
# floating end-stone shards over the rift (decor only)
for _ in range(14):
    x = int(pc_[0] + rng.uniform(-.8, .8) * pr_[0]); z = int(pc_[1] + rng.uniform(-.8, .8) * pr_[1])
    if not pit2d[x, z] or bd[x, z] < 6: continue
    y = int(rng.integers(RF - 14, RF - 5)); r = rng.uniform(1.2, 2.4)
    for dx in range(-3, 4):
        for dy in range(-3, 3):
            for dz in range(-3, 4):
                if math.hypot(dx, dy * 1.6, dz) < r and is_air(x + dx, y + dy, z + dz):
                    setb(x + dx, y + dy, z + dz, "end_stone" if dy >= 0 else "obsidian")
# tunnel lights
for name, S in SPL.items():
    for j in range(20, len(S) - 20, 40):
        p = S[j]; x, z = int(round(p[0])), int(round(p[2]))
        yc = ceiling_above(x, int(p[1]), z, 10)
        if yc and yc - (p[1] - 2) >= 5 and is_air(x, yc, z) and is_air(x, yc - 1, z):
            setb(x, yc, z, "chain[axis=y]"); setb(x, yc - 1, z, "soul_lantern[hanging=true]")
log("decor ok")

# ---------------- invisible light ----------------
LIGHT = {"camp": (6, 12), "chorus": (7, 12), "ruins": (7, 12), "rift": (7, 12), "spires": (7, 11), "boss": (6, 13),
         "t1": (7, 10), "t2": (7, 10), "t3": (7, 10), "t4": (7, 10), "t5": (7, 10)}
for name, (sp, lvl) in LIGHT.items():
    pts = np.argwhere(floorA & R_(name)); rng.shuffle(pts); chosen = []
    for p in pts:
        if len(chosen) > 500: break
        if chosen and np.min(np.abs(np.array(chosen) - p).sum(1)) < sp: continue
        x, y, z = p
        if is_air(x, y + 3, z): setb(x, y + 3, z, f"light[level={lvl},waterlogged=false]"); chosen.append(p)
for x in range(pc_[0] - 26, pc_[0] + 27, 7):
    for z in range(pc_[1] - 22, pc_[1] + 23, 7):
        if 0 <= x < W and pit2d[x, z] and is_air(x, RF + 3, z): setb(x, RF + 3, z, "light[level=11,waterlogged=false]")
log("lights ok")

# ---------------- markers + walkability ----------------
PASS = ("air", "light", "iron_bars", "chain", "soul_lantern", "lantern", "end_rod")
pas = np.array([any(n.replace("minecraft:", "").split("[")[0] == p for p in PASS) for n in V.palette])
P = pas[V.v]
P_strict = P.copy()
# end rods / bars on the floor are not walk-through for real; only allow them in the air above
badbelow = np.array([n.split("[")[0].replace("minecraft:", "") in ("water", "lava", "end_rod", "iron_bars") for n in V.palette])[V.v]
stand = np.zeros_like(P); stand[:, 1:-1, :] = P[:, 1:-1, :] & P[:, 2:, :] & ~P[:, :-2, :] & ~badbelow[:, :-2, :]
markers = {"name": "void_rift", "size": [W, H, L], "note": "coordinates relative to the min corner",
           "player_spawn": [sx + 2, sfl, sz + 2], "regions": {}, "chests": [], "secret_chests": [],
           "hazards": {"chasm_pit": {"center": [pc_[0], PIT_BOTTOM, pc_[1]], "reset_below_y": RF - 8, "checkpoint": [127, RF, 305]}},
           "boss": {"spawn": [bx, by, bz], "throne": [bx, by + 2, tz0 + 1], "arena_center": [bx, by, bz], "arena_radius": 27,
                    "gate": {"z": gz_, "x": [bx - 2, bx + 2], "y": [by, by + 4]}, "arena_entry": [bx, by, bz - 24]}}
st = tuple(markers["player_spawn"])
if not stand[st]:
    found = None
    for r_ in range(0, 6):
        for dx in range(-r_, r_ + 1):
            for dz in range(-r_, r_ + 1):
                for dy in range(-3, 4):
                    q = (st[0] + dx, st[1] + dy, st[2] + dz)
                    if stand[q]: found = q; break
                if found: break
            if found: break
        if found: break
    st = found
markers["player_spawn"] = list(map(int, st))
# checkpoint on the bridge start must be standable
cp = markers["hazards"]["chasm_pit"]["checkpoint"]
for dy in range(-3, 4):
    if stand[cp[0], cp[1] + dy, cp[2]]: cp[1] += dy; break
seen = np.zeros_like(P); dq = deque([st]); seen[st] = True
while dq:
    x, y, z = dq.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1, -1, -2, -3):
            nx, ny, nz = x + dx, y + dy, z + dz
            if stand[nx, ny, nz] and not seen[nx, ny, nz]:
                if dy == 1 and not P[x, y + 2, z]: continue
                seen[nx, ny, nz] = True; dq.append((nx, ny, nz)); break
assert seen[bx, by, bz], "boss not reachable!"

def sample_points(mask, n, mind):
    c = np.argwhere(mask & seen); rng.shuffle(c); pts = []
    for p in c:
        if len(pts) >= n: break
        if all(np.linalg.norm(p - q) >= mind for q in pts): pts.append(p)
    return [list(map(int, p)) for p in pts]
for name, cnt, mind in [("chorus", 12, 7), ("ruins", 14, 7), ("rift", 10, 7), ("spires", 12, 7),
                        ("t1", 3, 8), ("t2", 3, 8), ("t3", 3, 8), ("t4", 3, 8), ("t5", 4, 8)]:
    key = name
    markers["regions"].setdefault(key, {"mob_spawns": []})["mob_spawns"] += sample_points(R_(name), cnt, mind)
for name in ["chorus", "ruins", "rift", "spires"]:
    m = R_(name) & (~airN | ~airS) & ~pit2d[:, None, :]
    for p in sample_points(m, 2, 14):
        x, y, z = p
        setb(x, y, z, f"chest[facing={'south' if not air[x, y, z - 1] else 'north'},type=single,waterlogged=false]")
        markers["chests"].append({"pos": p, "region": name})
for (cx, fy_, cz, nrm) in SECRETS:
    fac = "east" if nrm[0] < -0.5 else "west" if nrm[0] > 0.5 else ("south" if nrm[2] < 0 else "north")
    setb(cx, fy_, cz, f"chest[facing={fac},type=single,waterlogged=false]")
    ok = any(seen[cx + dx, fy_ + dy, cz + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1, -1))
    assert ok, ("secret not reachable", cx, fy_, cz)
    markers["secret_chests"].append([int(cx), int(fy_), int(cz)])
log("walk ok: cells", int(seen.sum()), "mob spawns", sum(len(r["mob_spawns"]) for r in markers["regions"].values()))

V.save_schem(f"{OUT}/void_rift.schem")
np.save(f"{OUT}/vol.npy", V.v)
json.dump(V.palette, open(f"{OUT}/palette.json", "w"), indent=0)
json.dump(markers, open(f"{OUT}/markers.json", "w"), indent=2)
log("saved; palette size", len(V.palette))
