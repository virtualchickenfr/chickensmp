"""ChickenSMP Dungeon 1 – 'The Hollow Depths'
Große Höhle: Eingang -> Moos-Grotte -> Lava-/Dripstone-Halle -> Kristallhalle -> Boss-Arena.
Ausgabe: out/hollow_depths.schem, out/markers.json, out/vol.npy + palette.json (für den Renderer)."""
import numpy as np, json, math, time, sys
from scipy import ndimage
from scipy.spatial import cKDTree
from kit import fbm, Volume

SEED = int(sys.argv[1]) if len(sys.argv) > 1 else 7
W, H, L = 256, 96, 208
t0 = time.time()
def log(*a): print(f"[{time.time()-t0:6.1f}s]", *a, flush=True)

rng = np.random.default_rng(SEED)
X, Y, Z = np.indices((W, H, L), dtype=np.int16)
N1 = fbm((W, H, L), 16, 3, seed=SEED + 1)     # Wandform grob
N2 = fbm((W, H, L), 6, 2, seed=SEED + 2)      # Wanddetail
NM = fbm((W, H, L), 24, 3, seed=SEED + 3)     # Materialverteilung
NF = fbm((W, L), 9, 3, seed=SEED + 4)         # Bodenwellen
N3 = fbm((W, H, L), 3, 2, seed=SEED + 5)      # feine Felsstruktur
log("noise ok")

air = np.zeros((W, H, L), bool)
best = np.full((W, H, L), np.inf, np.float32)
region = np.full((W, H, L), 255, np.uint8)
REG = {}

def reg_id(name):
    if name not in REG: REG[name] = len(REG)
    return REG[name]

def bbox(lo, hi):
    lo = np.maximum(np.floor(lo).astype(int), 1); hi = np.minimum(np.ceil(hi).astype(int), [W - 1, H - 1, L - 1])
    return tuple(slice(a, b) for a, b in zip(lo, hi))

# ---------------- Kammern ----------------
CH = {
    "spawn":   dict(c=(26, 66, 38),  r=(13, 9, 12),  floor=62, famp=0.0, namp=2.0),
    "grotto":  dict(c=(76, 58, 60),  r=(25, 15, 21), floor=50, famp=1.6, namp=4.0),
    "lava":    dict(c=(134, 50, 104), r=(37, 23, 31), floor=36, famp=2.2, namp=5.0, fmin=35),
    "crystal": dict(c=(200, 46, 52), r=(23, 17, 20), floor=34, famp=1.2, namp=3.5),
    "boss":    dict(c=(198, 30, 160), r=(37, 23, 37), floor=18, famp=0.0, namp=3.0),
}
for name, c in CH.items():
    cx, cy, cz = c["c"]; rx, ry, rz = c["r"]
    sl = bbox(np.array([cx - rx - 6, c["floor"] - 1, cz - rz - 6]), np.array([cx + rx + 7, cy + ry + 7, cz + rz + 7]))
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    q = np.sqrt(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2)
    f = (1 - q) * min(rx, ry, rz) + c["namp"] * N1[sl] + 0.45 * c["namp"] * N2[sl] + 0.22 * c["namp"] * N3[sl]
    f = np.where(q < 0.55, np.maximum(f, 0.5), f)
    fl = c["floor"] + np.round(c["famp"] * NF[sl[0], sl[2]])[:, None, :]
    if "fmin" in c: fl = np.maximum(fl, c["fmin"])
    a = (f > 0) & (y >= fl)
    air[sl] |= a
    k = reg_id(name)
    s = q.astype(np.float32)
    upd = s < best[sl]
    best[sl] = np.where(upd, s, best[sl]); region[sl] = np.where(upd, k, region[sl])
log("chambers ok")

# ---------------- Tunnel ----------------
def catmull(pts, step=0.4):
    P = np.array(pts, float); P = np.vstack([P[0], P, P[-1]])
    out = []
    for i in range(1, len(P) - 2):
        p0, p1, p2, p3 = P[i - 1], P[i], P[i + 1], P[i + 2]
        n = max(2, int(np.linalg.norm(p2 - p1) / step))
        for t in np.linspace(0, 1, n, endpoint=False):
            t2, t3 = t * t, t * t * t
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    out.append(P[-2])
    return np.array(out)

TUN = {
    "t1": [(28, 64, 40), (42, 64, 46), (50, 61, 40), (58, 57, 48), (68, 52, 58)],
    "t2": [(90, 52, 66), (100, 51, 70), (108, 47, 78), (104, 42, 86), (114, 38, 92)],
    "t3": [(154, 38, 88), (164, 40, 82), (172, 40, 72), (182, 38, 64), (192, 36, 58)],
    "t4": [(208, 36, 64), (215, 34, 78), (212, 30, 92), (204, 25, 102), (199, 21, 110), (198, 20, 120), (198, 20, 132)],
}
SPL = {}
YS = 1.25
for name, pts in TUN.items():
    S = catmull(pts); SPL[name] = S
    r = 5.0
    sl = bbox(S.min(0) - r - 5, S.max(0) + r + 6)
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    Q = np.stack([x.ravel(), y.ravel() * YS, z.ravel()], -1)
    tree = cKDTree(np.c_[S[:, 0], S[:, 1] * YS, S[:, 2]])
    d, i = tree.query(Q, distance_upper_bound=r + 6, workers=2)
    i = np.minimum(i, len(S) - 1)
    d = d.reshape(x.shape).astype(np.float32); i = i.reshape(x.shape)
    f = r - d + 1.4 * N1[sl] + 0.7 * N2[sl] + 0.45 * N3[sl]
    f = np.where(d < 3.2, np.maximum(f, 0.5), f)  # Mindest-Durchgang garantieren
    fl = np.round(S[i, 1] - 2 + 0.6 * NF[sl[0], sl[2]][:, None, :])
    a = (f > 0) & (y >= fl) & np.isfinite(d)
    air[sl] |= a
    k = reg_id(name)
    s = np.where(np.isfinite(d), d / r, np.inf).astype(np.float32)
    upd = s < best[sl]
    best[sl] = np.where(upd, s, best[sl]); region[sl] = np.where(upd, k, region[sl])
log("tunnels ok")

# ---------------- Geheimräume (Secrets) ----------------
SECRETS = []
CRAWL = []
for name, frac, side in [("t2", 0.45, 1), ("t3", 0.5, -1), ("t4", 0.4, 1)]:
    S = SPL[name]; j = int(len(S) * frac)
    p = S[j]; tdir = S[min(j + 3, len(S) - 1)] - S[max(j - 3, 0)]; tdir[1] = 0; tdir /= np.linalg.norm(tdir)
    nrm = np.array([-tdir[2], 0, tdir[0]]) * side
    fy = int(round(p[1] - 2))
    pc = p + nrm * 11
    cx, cz = int(round(pc[0])), int(round(pc[2]))
    sl = bbox(np.array([cx - 5, fy - 1, cz - 5]), np.array([cx + 6, fy + 6, cz + 6]))
    x, y, z = X[sl], Y[sl], Z[sl]
    dd = np.sqrt((x - cx) ** 2 + ((y - fy - 1.5) * 1.3) ** 2 + (z - cz) ** 2)
    air[sl] |= (dd < 3.4 + 0.6 * N2[sl]) & (y >= fy)
    # Kriechgang 1x2
    prev = None
    for t in np.linspace(2.5, 9.5, 40):
        q = p + nrm * t
        qx, qz = int(round(q[0])), int(round(q[2]))
        cells = [(qx, qz)]
        if prev and prev[0] != qx and prev[1] != qz: cells.append((qx, prev[1]))  # 4er-Verbindung
        prev = (qx, qz)
        for cx_, cz_ in cells:
            air[cx_, fy, cz_] = True; air[cx_, fy + 1, cz_] = True
            CRAWL += [(cx_, fy, cz_), (cx_, fy + 1, cz_)]
    SECRETS.append((cx, fy, cz, nrm))
log("secrets ok")

# ---------------- Säulen (natürlich) ----------------
def pillar(cx, cz, r0, ylo, yhi):
    sl = bbox(np.array([cx - 8, ylo, cz - 8]), np.array([cx + 9, yhi, cz + 9]))
    x, y, z = X[sl].astype(np.float32), Y[sl].astype(np.float32), Z[sl].astype(np.float32)
    mid = (ylo + yhi) / 2; h = (yhi - ylo) / 2
    rr = r0 + 2.6 * np.abs((y - mid) / h) ** 2 + 1.0 * N2[sl] + 0.6 * N1[sl]
    air[sl] &= ~(np.hypot(x - cx, z - cz) < rr)

pillar(122, 120, 2.6, 30, 76); pillar(150, 118, 2.2, 30, 76); pillar(126, 80, 2.4, 30, 76)
pillar(84, 48, 2.0, 46, 75)
log("pillars ok")

# ---------------- Lava-See mit Naturbrücke ----------------
lc = (134, 100); lr = (18, 12)
NX2 = NF
lake2d = (((np.arange(W)[:, None] - lc[0]) / lr[0]) ** 2 + ((np.arange(L)[None, :] - lc[1]) / lr[1]) ** 2) < 1 + 0.25 * NX2
# Brücke: Linie zwischen Tunnelenden t2 -> t3, aber über den See gebogen
bpts = catmull([(112, 36, 93), (126, 36, 96), (140, 36, 98), (156, 36, 90)], 0.3)
gx, gz = np.meshgrid(np.arange(W), np.arange(L), indexing="ij")
bt = cKDTree(bpts[:, [0, 2]])
bd, _ = bt.query(np.c_[gx.ravel(), gz.ravel()], distance_upper_bound=6)
bd = bd.reshape(W, L)
bridge2d = bd < (1.9 + 0.5 * NF)
lake = lake2d & ~bridge2d
LAKE_TOP = 33
for y in range(29, 36):
    if y <= LAKE_TOP:
        air[:, y, :] |= lake  # wird unten mit Lava gefüllt
    else:
        air[:, y, :] |= lake
# Brücke: festen Boden bis y=35, Luft ab 36
for y in range(25, 36):
    m = bridge2d & lake2d
    air[:, y, :] &= ~m
for y in range(36, 41):
    air[:, y, :] |= bridge2d & lake2d
log("lake ok")

# ---------------- Boss-Arena (Form) ----------------
bx, by, bz = 198, 18, 160
R2 = np.hypot(np.arange(W)[:, None] - bx, np.arange(L)[None, :] - bz)
arena_in = R2 <= 31.5
for y in range(by, by + 12):
    air[:, y, :] |= arena_in
for y in range(0, by):
    air[:, y, :] &= ~arena_in
moat2d = (R2 >= 27) & (R2 < 30.2)
bridge_arena = (np.abs(np.arange(W)[:, None] - bx) <= 2) & (np.arange(L)[None, :] < bz)
moat2d &= ~bridge_arena
for y in (15, 16, 17):
    air[:, y, :] |= moat2d
log("arena shape ok")


# ---------------- Felsbrocken ----------------
allspl = np.vstack(list(SPL.values()))
spl_tree = cKDTree(allspl)
for name, cnt in [("grotto", 9), ("lava", 12), ("crystal", 6), ("spawn", 3)]:
    c = CH[name]; cx, cy, cz = c["c"]; rx, ry, rz = c["r"]
    placed = 0
    for _ in range(200):
        if placed >= cnt: break
        x = int(cx + rng.uniform(-0.8, 0.8) * rx); z = int(cz + rng.uniform(-0.8, 0.8) * rz)
        col = air[x, :, z]
        if not col.any(): continue
        y0 = int(np.argmax(col))
        if spl_tree.query([x, y0, z])[0] < 9: continue
        if name == "lava" and (lake2d[x, z] or bd[x, z] < 6): continue
        r = rng.uniform(1.6, 3.4)
        sl = bbox(np.array([x - 5, y0 - 3, z - 5]), np.array([x + 6, y0 + 6, z + 6]))
        xx, yy, zz = X[sl], Y[sl], Z[sl]
        dd = np.sqrt((xx - x) ** 2 + ((yy - y0 + r * 0.35) * 1.15) ** 2 + (zz - z) ** 2) + 0.9 * N2[sl] + 0.5 * N3[sl]
        air[sl] &= ~(dd < r)
        placed += 1
log("boulders ok")

# ---------------- Aufräumen ----------------
air = ndimage.uniform_filter(air.astype(np.float32), 3) > 0.5
# Arena + Brücken nach Filter erneut erzwingen
for y in range(by, by + 12): air[:, y, :] |= arena_in
for y in range(0, by): air[:, y, :] &= ~arena_in
for y in (15, 16, 17): air[:, y, :] |= moat2d
for y in range(25, 36): air[:, y, :] &= ~(bridge2d & lake2d)
for c in CRAWL: air[c] = True
# Rand muss fest sein
air[:3] = air[-3:] = False; air[:, :3] = air[:, -3:] = False; air[:, :, :3] = air[:, :, -3:] = False
# nur das mit dem Spawn verbundene Höhlensystem behalten
lab, n = ndimage.label(air)
keep = lab[CH["spawn"]["c"][0], CH["spawn"]["floor"] + 1, CH["spawn"]["c"][2]]
assert keep != 0
air = lab == keep
log("cleanup ok, air cells:", int(air.sum()))
solid = ~air

# ---------------- Materialien ----------------
V = Volume(W, H, L)
R = rng.random((W, H, L), dtype=np.float32)
R2r = rng.random((W, H, L), dtype=np.float32)
ytt = Y + 5 * NM
V.set(solid, "stone")
V.set(solid & (NM > 0.45) & (ytt >= 56), "andesite")
V.set(solid & (ytt < 56) & (ytt >= 41) & (N1 > 0.0), "tuff")
V.set(solid & (ytt < 41), "deepslate")
V.set(solid & (ytt < 41) & (NM > 0.9), "tuff")
V.set(solid & (ytt >= 41) & (ytt < 47) & (N2 > 1.2), "calcite")

def nb(a, dx, dy, dz, fill=False):
    out = np.full_like(a, fill)
    xs = slice(max(dx, 0), W + min(dx, 0)); xd = slice(max(-dx, 0), W + min(-dx, 0))
    ys = slice(max(dy, 0), H + min(dy, 0)); yd = slice(max(-dy, 0), H + min(-dy, 0))
    zs = slice(max(dz, 0), L + min(dz, 0)); zd = slice(max(-dz, 0), L + min(-dz, 0))
    out[xd, yd, zd] = a[xs, ys, zs]
    return out

airU, airD = nb(air, 0, 1, 0), nb(air, 0, -1, 0)
airN, airS, airE, airW = nb(air, 0, 0, -1), nb(air, 0, 0, 1), nb(air, 1, 0, 0), nb(air, -1, 0, 0)
solU, solD = ~airU & True, ~airD
solN, solS, solE, solW = ~airN, ~airS, ~airE, ~airW
floorS = solid & airU
ceilS = solid & airD & ~floorS
wallS = solid & (airN | airS | airE | airW) & ~floorS & ~ceilS
exposed = floorS | ceilS | wallS
depth2 = solid & ndimage.binary_dilation(air, iterations=2) & ~exposed
depth3 = solid & ndimage.binary_dilation(air, iterations=3) & ~exposed & ~depth2
floorA = air & solD          # Luft direkt über Boden
ceilA = air & solU           # Luft direkt unter Decke
log("surfaces ok")

def R_(name): return region == REG[name]
TUNNELS = R_("t1") | R_("t2") | R_("t3") | R_("t4")

def pick(mask, options, rnd=R):
    """options: [(state, prob)], kumulativ über rnd verteilt"""
    acc = 0.0
    for st, p in options:
        m = mask & (rnd >= acc) & (rnd < acc + p)
        V.set(m, st); acc += p

# --- Allgemeine Oberflächen-Variation ---
deep = V.v == V.id("deepslate")
pick(exposed & deep & ~R_("boss"), [("cobbled_deepslate", 0.05)], R2r)
pick(exposed & (V.v == V.id("stone")), [("cobblestone", 0.04), ("mossy_cobblestone", 0.02)], R2r)

# --- Erze an sichtbaren Wänden ---
ore_m = (wallS | ceilS) & ~R_("boss") & ~R_("crystal") & (R2r < 0.012)
pick(ore_m & deep, [("deepslate_coal_ore", .25), ("deepslate_iron_ore", .25), ("deepslate_copper_ore", .2), ("deepslate_redstone_ore", .12), ("deepslate_gold_ore", .08), ("deepslate_lapis_ore", .06), ("deepslate_diamond_ore", .04)], R)
pick(ore_m & ~deep, [("coal_ore", .4), ("iron_ore", .3), ("copper_ore", .3)], R)

# ===== SPAWN: zerfallener Steinziegel-Platz =====
sx, sy, sz = CH["spawn"]["c"]; sfl = CH["spawn"]["floor"]
Rs = np.hypot(X - sx, Z - sz)
plaza = floorS & R_("spawn") & (Rs < 10.5 + 1.2 * N2)
pick(plaza, [("stone_bricks", .45), ("mossy_stone_bricks", .22), ("cracked_stone_bricks", .2), ("cobblestone", .08), ("mossy_cobblestone", .05)])
pick(floorA & R_("spawn") & (Rs >= 9) & (R2r < 0.25), [("moss_carpet", 1.0)])
pick(floorS & R_("spawn") & (Rs >= 9), [("moss_block", .5)], R2r)

# ===== GROTTE: Moos, Azaleen, Glow Berries =====
g = R_("grotto")
V.set(floorS & g, "moss_block")
pick(floorS & g & (N2 > 1.1), [("rooted_dirt", 1.0)])
pick(floorS & g & (N2 < -1.3), [("clay", 1.0)])
V.set(wallS & g & (N1 + 0.5 * N2 > 0.2) & (Y < CH["grotto"]["floor"] + 7), "moss_block")
V.set(ceilS & g & (N2 > 0.3), "moss_block")
gA = floorA & g & (V.v[..., :] == 0)
below_moss = nb(V.v == V.id("moss_block"), 0, -1, 0)
pick(floorA & g & below_moss, [("moss_carpet", .34), ("short_grass", .2), ("azalea", .025), ("flowering_azalea", .02), ("brown_mushroom", .01), ("red_mushroom", .006)], R)

# ===== LAVA-HALLE =====
lv = R_("lava")
lavacells = np.zeros_like(air)
for y in range(29, LAKE_TOP + 1):
    lavacells[:, y, :] = lake & air[:, y, :]
V.set(lavacells, "lava")
near_lava2d = ndimage.binary_dilation(lake, iterations=3)
nl = near_lava2d[:, None, :] & ~lavacells
pick((floorS | wallS) & lv & nl, [("magma_block", .1), ("basalt[axis=y]", .3), ("blackstone", .3), ("obsidian", .03)], R)
pick(floorS & lv & ~nl, [("dripstone_block", .0)], R)
V.set(floorS & lv & ~nl & (N2 > 0.6), "dripstone_block")
V.set(ceilS & lv & (N2 > -0.2), "dripstone_block")
V.set(floorS & bridge2d[:, None, :] & lake2d[:, None, :], "blackstone")
pick(floorS & bridge2d[:, None, :] & lake2d[:, None, :], [("basalt[axis=y]", .3), ("magma_block", .08)], R2r)

# ===== KRISTALLHALLE (Geode) =====
cr = R_("crystal")
V.set(depth3 & cr, "smooth_basalt")
V.set(depth2 & cr, "calcite")
V.set((wallS | ceilS) & cr, "amethyst_block")
pick((wallS | ceilS) & cr, [("budding_amethyst", .1)], R2r)
pick(floorS & cr, [("calcite", .55), ("amethyst_block", .35), ("smooth_basalt", .1)], R)

# ===== TUNNEL =====
pick(floorS & TUNNELS, [("gravel", .18), ("coarse_dirt", .06), ("tuff", .14)], R)
pick(floorS & TUNNELS & deep, [("cobbled_deepslate", .2)], R2r)

# ===== BOSS-ARENA =====
bs = R_("boss")
pick(exposed & bs, [("blackstone", .38), ("basalt[axis=y]", .17), ("polished_basalt[axis=y]", .04), ("crying_obsidian", .015)], R)
V.set(ceilS & bs & (N2 > 0.2), "dripstone_block")
log("materials ok")

# ---------------- Konstruktionen (Python-Schleifen) ----------------
def is_air(x, y, z): return 0 <= x < W and 0 <= y < H and 0 <= z < L and V.v[x, y, z] == 0 and air[x, y, z]
def setb(x, y, z, s): V.put(x, y, z, s)

# Arena-Boden
fy = by - 1
for x in range(bx - 32, bx + 33):
    for z in range(bz - 32, bz + 33):
        r = math.hypot(x - bx, z - bz)
        if r > 26.5: continue
        ang = math.degrees(math.atan2(z - bz, x - bx)) % 360
        h = R[x, fy, z]
        if r < 2.2: s = "chiseled_deepslate"
        elif r < 3.3: s = "crying_obsidian" if (int(ang) // 30) % 2 == 0 else "polished_blackstone"
        elif r < 4.5: s = "polished_blackstone_bricks"
        elif abs(r - 12) < 0.55: s = "chiseled_polished_blackstone"
        elif abs(r - 18.5) < 0.55: s = "polished_blackstone_bricks"
        elif min(ang % 45, 45 - ang % 45) * math.pi / 180 * r < 0.8 and r < 24: s = "deepslate_bricks" if h > 0.2 else "cracked_deepslate_bricks"
        elif r >= 25.2: s = "polished_blackstone_bricks"
        elif r < 12: s = "deepslate_tiles" if h > 0.18 else "cracked_deepslate_tiles"
        else: s = "polished_deepslate" if h > 0.25 else ("cracked_deepslate_tiles" if h > 0.1 else "cobbled_deepslate")
        setb(x, fy, z, s)
# Lava-Graben
for x in range(bx - 32, bx + 33):
    for z in range(bz - 32, bz + 33):
        if moat2d[x, z]:
            setb(x, 15, z, "lava"); setb(x, 16, z, "lava")
            setb(x, 14, z, "magma_block")
# Brücke über den Graben + Geländerkanten
for z in range(bz - 32, bz - 24):
    for x in range(bx - 2, bx + 3):
        setb(x, fy, z, "polished_blackstone_bricks" if abs(x - bx) == 2 else ("polished_deepslate" if R[x, 5, z] > .2 else "cracked_deepslate_tiles"))
        for yy in (14, 15, 16):
            setb(x, yy, z, "polished_blackstone_bricks")

# Ruinen-Säulen
pillars = []
for k in range(8):
    ang = math.radians(22.5 + 45 * k)
    px, pz = int(round(bx + 20 * math.cos(ang))), int(round(bz + 20 * math.sin(ang)))
    if abs(px - bx) <= 6 and pz < bz: continue  # Eingang frei lassen
    hgt = int(rng.integers(8, 22))
    pillars.append((px, pz, hgt))
    for y in range(by, by + hgt):
        top = y >= by + hgt - 3
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if top and rng.random() < 0.35 + 0.15 * (y - (by + hgt - 3)): continue
                if not air[px + dx, y, pz + dz]: continue
                corner = abs(dx) + abs(dz) == 2
                if y == by: s = "chiseled_polished_blackstone" if corner else "polished_blackstone_bricks"
                elif corner: s = "polished_deepslate"
                else: s = "deepslate_bricks" if rng.random() > 0.25 else "cracked_deepslate_bricks"
                setb(px + dx, y, pz + dz, s)
    # Seelenlaterne oben drauf
    ty = by + hgt
    if is_air(px, ty, pz) and V.v[px, ty - 1, pz] != 0:
        setb(px, ty, pz, "soul_lantern[hanging=false]")

# Seelen-Feuerschalen am Rand
for k in range(6):
    ang = math.radians(60 * k + 30)
    px, pz = int(round(bx + 24 * math.cos(ang))), int(round(bz + 24 * math.sin(ang)))
    if abs(px - bx) <= 4 and pz < bz: continue
    setb(px, by, pz, "soul_campfire[lit=true,facing=north,signal_fire=false,waterlogged=false]")

def hang(x, z, ytop, length, lamp):
    """Kette von der Decke mit Laterne. ytop = erste Luft unter Decke"""
    for i in range(length):
        if not is_air(x, ytop - i, z): return False
    for i in range(length - 1):
        setb(x, ytop - i, z, "chain[axis=y]")
    setb(x, ytop - length + 1, z, f"{lamp}[hanging=true]")
    return True

def ceiling_above(x, y, z, maxd=40):
    for yy in range(y, min(H - 1, y + maxd)):
        if not air[x, yy + 1, z]: return yy
    return None

# Hängende Seelenlaternen über der Arena
for k in range(10):
    ang = rng.uniform(0, 2 * math.pi); rr = rng.uniform(6, 23)
    x, z = int(bx + rr * math.cos(ang)), int(bz + rr * math.sin(ang))
    yc = ceiling_above(x, by + 2, z)
    if yc and yc - by > 10:
        hang(x, z, yc, int(rng.integers(4, max(5, yc - by - 7))), "soul_lantern")

# Tor vor der Arena (Fallgitter aus Eisenstangen, Plugin öffnet es)
gz_ = 121
gate_cells = [(x, y) for x in range(bx - 7, bx + 8) for y in range(by - 1, by + 10) if air[x, y, gz_]]
xs_ = [c[0] for c in gate_cells]; ys_ = [c[1] for c in gate_cells]
gx0, gx1, gy1 = min(xs_), max(xs_), max(ys_)
for x in range(gx0 - 2, gx1 + 3):
    for y in range(by - 1, gy1 + 3):
        for dz in (-1, 0, 1):
            if not air[x, y, gz_ + dz]:
                setb(x, y, gz_ + dz, "polished_blackstone_bricks" if (x + y) % 5 else "chiseled_polished_blackstone")
for x in range(bx - 2, bx + 3):
    for y in range(by, by + 5):
        if air[x, y, gz_]: setb(x, y, gz_, "iron_bars[east=true,west=true]")
for x in range(bx - 3, bx + 4):
    for y in range(by, gy1 + 1):
        if air[x, y, gz_] and V.v[x, y, gz_] == 0 and y >= by + 5:
            setb(x, y, gz_, "polished_blackstone_bricks")
for x, y in gate_cells:
    if V.v[x, y, gz_] == 0 and abs(x - bx) > 2:
        setb(x, y, gz_, "polished_blackstone_bricks")
setb(bx - 3, by + 2, gz_ - 1, "soul_lantern[hanging=false]") if is_air(bx - 3, by + 2, gz_ - 1) else None
log("arena build ok")

# Spawn: Ketten-Laternen
for k in range(5):
    ang = 2 * math.pi * k / 5
    x, z = int(sx + 7 * math.cos(ang)), int(sz + 7 * math.sin(ang))
    yc = ceiling_above(x, sfl + 1, z)
    if yc: hang(x, z, yc, max(2, yc - sfl - 5), "lantern")

# Tunnel-Laternen
for name, S in SPL.items():
    for j in range(20, len(S) - 20, 40):
        p = S[j]
        x, z = int(round(p[0])), int(round(p[2]))
        yc = ceiling_above(x, int(p[1]), z, 10)
        if yc and yc - (p[1] - 2) >= 5:
            hang(x, z, yc, 2, "soul_lantern" if p[1] < 45 else "lantern")

# Riesenpilze in der Grotte
def giant_mushroom(x, z, kind):
    y0 = None
    for y in range(40, 75):
        if not air[x, y - 1, z] and air[x, y, z]: y0 = y; break
    if y0 is None: return
    hgt = int(rng.integers(6, 10))
    for y in range(y0, y0 + hgt):
        if not is_air(x, y, z): return
    for y in range(y0, y0 + hgt): setb(x, y, z, "mushroom_stem")
    top = y0 + hgt
    if kind == "brown":
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if abs(dx) == 3 and abs(dz) == 3: continue
                if is_air(x + dx, top, z + dz): setb(x + dx, top, z + dz, "brown_mushroom_block")
    else:
        for dy, rad in ((0, 2), (1, 2), (2, 1)):
            for dx in range(-rad, rad + 1):
                for dz in range(-rad, rad + 1):
                    edge = max(abs(dx), abs(dz)) == rad
                    if dy < 2 and not edge: continue
                    if is_air(x + dx, top - 1 + dy, z + dz): setb(x + dx, top - 1 + dy, z + dz, "red_mushroom_block")

giant_mushroom(66, 70, "brown"); giant_mushroom(90, 56, "red"); giant_mushroom(72, 48, "brown"); giant_mushroom(94, 72, "red")

# Glow Berries (Cave Vines) von der Grottendecke
gc = np.argwhere(ceilA & g & (R2r < 0.05))
for x, y, z in gc:
    n = int(rng.integers(2, 7))
    if all(is_air(x, y - i, z) for i in range(n + 2)):
        for i in range(n - 1):
            setb(x, y - i, z, "cave_vines_plant[berries=%s]" % ("true" if rng.random() < .35 else "false"))
        setb(x, y - n + 1, z, "cave_vines[age=25,berries=true]")

# Tropfsteine
def dripstone(x, y, z, n, down):
    d = -1 if down else 1
    cells = [(x, y + d * i, z) for i in range(n)]
    if not all(is_air(*c) for c in cells): return
    if not is_air(x, y + d * (n + 2), z): return  # Platz lassen
    names = ["tip"] if n == 1 else (["frustum", "tip"] if n == 2 else ["base"] + ["middle"] * (n - 3) + ["frustum", "tip"])
    for c, th in zip(cells, names):
        setb(*c, f"pointed_dripstone[thickness={th},vertical_direction={'down' if down else 'up'},waterlogged=false]")

drip_ceil = np.argwhere(ceilA & (lv | bs | cr & False | TUNNELS & (R2r > 0.6)) & (nb(V.v == V.id("dripstone_block"), 0, 1, 0)) & (R < 0.09))
for x, y, z in drip_ceil:
    dripstone(x, y, z, int(rng.integers(1, 8)), True)
drip_floor = np.argwhere(floorA & lv & ~nl & (R < 0.012))
for x, y, z in drip_floor:
    if bd[x, z] > 4: dripstone(x, y, z, int(rng.integers(1, 6)), False)

# Kristalle
def cluster_state(face):
    return {"up": "up", "down": "down", "north": "south", "south": "north", "east": "west", "west": "east"}[face]
CL = ["amethyst_cluster", "large_amethyst_bud", "medium_amethyst_bud", "small_amethyst_bud"]
cand = air & cr & (V.v == 0) & (solD | solU | solN | solS | solE | solW)
for x, y, z in np.argwhere(cand & (R < 0.16)):
    if not air[x, y - 1, z]: face = "down"; prob = 0.25
    elif not air[x, y + 1, z]: face = "up"; prob = 1.0
    elif not air[x, y, z - 1]: face = "north"; prob = 1.0
    elif not air[x, y, z + 1]: face = "south"; prob = 1.0
    elif not air[x + 1, y, z]: face = "east"; prob = 1.0
    else: face = "west"; prob = 1.0
    if rng.random() > prob: continue
    # nur auf Amethyst
    sup = {"down": (x, y - 1, z), "up": (x, y + 1, z), "north": (x, y, z - 1), "south": (x, y, z + 1), "east": (x + 1, y, z), "west": (x - 1, y, z)}[face]
    if "amethyst" not in V.get(*sup): continue
    setb(x, y, z, f"{CL[int(rng.integers(0, 4))]}[facing={cluster_state(face)},waterlogged=false]")

# Riesige Kristall-Spitzen in der Kristallhalle
for (kx, kz, kh, kr, tx, tz) in [(194, 42, 15, 2.6, 0.18, -0.12), (206, 40, 11, 2.0, -0.2, -0.1), (188, 50, 8, 1.6, -0.25, 0.1), (212, 48, 9, 1.8, 0.2, 0.05)]:
    y0 = None
    for y in range(28, 60):
        if not air[kx, y - 1, kz] and air[kx, y, kz]: y0 = y; break
    if y0 is None: continue
    for i in range(-1, kh):
        rad = kr * (1 - i / kh) + 0.3
        cx, cz = kx + tx * i, kz + tz * i
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if math.hypot(dx + (cx - round(cx)), dz + (cz - round(cz))) <= rad:
                    xx, zz = int(round(cx)) + dx, int(round(cz)) + dz
                    if air[xx, y0 + i, zz] or i < 0:
                        setb(xx, y0 + i, zz, "amethyst_block" if rng.random() > 0.15 else "budding_amethyst")

# Leuchtflechten (Glow Lichen)
lich = air & (V.v == 0) & ~bs & (solN | solS | solE | solW | solU)
lich &= (R2r < np.where(g, 0.03, np.where(cr, 0.008, 0.02))) & ~floorA
for x, y, z in np.argwhere(lich):
    if not air[x, y, z - 1]: f = "north"
    elif not air[x, y, z + 1]: f = "south"
    elif not air[x + 1, y, z]: f = "east"
    elif not air[x - 1, y, z]: f = "west"
    else: f = "up"
    setb(x, y, z, f"glow_lichen[{f}=true,waterlogged=false]")

# Spinnweben in Tunnelecken
for x, y, z in np.argwhere(air & TUNNELS & solU & (solN | solS | solE | solW) & (V.v == 0) & (R < 0.03)):
    setb(x, y, z, "cobweb")
log("decor ok")


# Üppige Grotte: Azaleenlaub, Sporenblüten, hängende Wurzeln
for _ in range(26):
    pts = np.argwhere(wallS & g & (Y < CH["grotto"]["floor"] + 9))
    x, y, z = pts[rng.integers(len(pts))]
    rr = rng.uniform(1.5, 2.8)
    for dx in range(-3, 4):
        for dy in range(-2, 3):
            for dz in range(-3, 4):
                if dx * dx + dy * dy * 1.6 + dz * dz <= rr * rr and is_air(x + dx, y + dy, z + dz):
                    setb(x + dx, y + dy, z + dz, "flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]" if rng.random() < .3 else "azalea_leaves[persistent=true,distance=1,waterlogged=false]")
for x, y, z in np.argwhere(ceilA & g & (V.v == 0) & (R < 0.012)):
    setb(x, y, z, "spore_blossom")
V.set(ceilS & g & (N2 < -0.9), "rooted_dirt")
for x, y, z in np.argwhere(ceilA & g & (V.v == 0) & nb(V.v == V.id("rooted_dirt"), 0, 1, 0) & (R2r < 0.4)):
    setb(x, y, z, "hanging_roots[waterlogged=false]")

# Unsichtbare Lichtblöcke (minecraft:light) – gleichmäßig spielbare Helligkeit ohne sichtbare Lampen
LIGHT = {"spawn": (6, 11), "grotto": (7, 11), "lava": (8, 11), "crystal": (7, 10), "boss": (6, 14), "t1": (8, 9), "t2": (8, 9), "t3": (8, 9), "t4": (8, 8)}
for name, (sp, lvl) in LIGHT.items():
    m = floorA & R_(name)
    pts = np.argwhere(m)
    rng.shuffle(pts)
    chosen = []
    tree_pts = []
    for p in pts:
        if len(chosen) > 400: break
        if chosen and min(abs(p[0] - q[0]) + abs(p[2] - q[2]) + abs(p[1] - q[1]) for q in chosen[-60:]) < sp: continue
        if chosen and np.min(np.abs(np.array(chosen) - p).sum(1)) < sp: continue
        x, y, z = p
        yy = y + 3
        if is_air(x, yy, z): setb(x, yy, z, f"light[level={lvl},waterlogged=false]"); chosen.append(p)
log("lights ok")

# ---------------- Marker ----------------
def standable(x, y, z):
    return air[x, y, z] and air[x, y + 1, z] and not air[x, y - 1, z] and V.v[x, y, z] in (0, V.id("moss_carpet"), V.id("short_grass")) and V.v[x, y - 1, z] != V.id("lava") and V.v[x, y + 1, z] in (0, V.id("short_grass"))

def sample_points(mask, n, mind):
    c = np.argwhere(mask)
    rng.shuffle(c)
    pts = []
    for p in c:
        if len(pts) >= n: break
        if not standable(*p): continue
        if all(np.linalg.norm(p - q) >= mind for q in pts): pts.append(p)
    return [list(map(int, p)) for p in pts]

markers = {"name": "hollow_depths", "size": [W, H, L], "note": "Koordinaten relativ zur Schematic-Ecke (min x,y,z)",
           "player_spawn": [sx, sfl, sz], "regions": {}, "chests": [], "secret_chests": [],
           "boss": {"spawn": [bx, by, bz], "arena_center": [bx, by, bz], "arena_radius": 26, "gate": {"z": gz_, "x": [bx - 2, bx + 2], "y": [by, by + 4]},
                    "arena_entry": [bx, by, bz - 24]}}
for name, cnt, mind in [("grotto", 10, 7), ("lava", 14, 7), ("crystal", 10, 6), ("t1", 2, 8), ("t2", 3, 8), ("t3", 3, 8), ("t4", 3, 8)]:
    markers["regions"][name] = {"mob_spawns": sample_points(floorA & R_(name), cnt, mind)}
# Truhen: je Kammer 2, nahe der Wand
for name in ["grotto", "lava", "crystal"]:
    c = CH[name]["c"]
    m = floorA & R_(name) & (nb(air, 1, 0, 0) & nb(air, -1, 0, 0)) & (~airN | ~airS)
    placed = 0
    for p in sample_points(m, 8, 12):
        if placed >= 2: break
        x, y, z = p
        fac = "south" if not air[x, y, z - 1] else "north"
        setb(x, y, z, f"chest[facing={fac},type=single,waterlogged=false]")
        markers["chests"].append({"pos": p, "region": name}); placed += 1
for (cx, fy, cz, nrm) in SECRETS:
    fac = "east" if nrm[0] < -0.5 else "west" if nrm[0] > 0.5 else ("south" if nrm[2] < 0 else "north")
    setb(cx, fy, cz, f"chest[facing={fac},type=single,waterlogged=false]")
    markers["secret_chests"].append([int(cx), int(fy), int(cz)])
log("markers ok")


# ---------------- Begehbarkeit prüfen ----------------
from collections import deque
PASS = ("air", "light", "glow_lichen", "moss_carpet", "short_grass", "cave_vines", "hanging_roots", "spore_blossom", "iron_bars", "cobweb", "chain", "soul_lantern", "lantern")
pas = np.array([any(n.replace("minecraft:", "").startswith(p) for p in PASS) for n in V.palette])
P = pas[V.v]; lavam = np.array(["lava" in n for n in V.palette])[V.v]
stand = np.zeros_like(P); stand[:, 1:-1, :] = P[:, 1:-1, :] & P[:, 2:, :] & ~P[:, :-2, :] & ~lavam[:, :-2, :]
seen = np.zeros_like(P); st = tuple(markers["player_spawn"]); assert stand[st]
dq = deque([st]); seen[st] = True
while dq:
    x, y, z = dq.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1, -1, -2, -3):
            nx, ny, nz = x + dx, y + dy, z + dz
            if stand[nx, ny, nz] and not seen[nx, ny, nz]:
                if dy == 1 and not P[x, y + 2, z]: continue
                seen[nx, ny, nz] = True; dq.append((nx, ny, nz)); break
assert seen[tuple(markers["boss"]["spawn"])], "Boss nicht erreichbar!"
for k, r in markers["regions"].items():
    r["mob_spawns"] = [p for p in r["mob_spawns"] if seen[tuple(p)]]
def reach_adj(p):
    x, y, z = p
    return any(seen[x + dx, y + dy, z + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1, -1))
markers["chests"] = [c for c in markers["chests"] if reach_adj(c["pos"]) or V.put(*c["pos"], "air")]
for c in markers["secret_chests"]: assert reach_adj(c), ("Secret nicht erreichbar", c)
log("walk ok: Zellen", int(seen.sum()), "Truhen", len(markers["chests"]), "Mobspawns", sum(len(r["mob_spawns"]) for r in markers["regions"].values()))

# ---------------- Speichern ----------------
V.save_schem("../out/hollow_depths.schem")
np.save("../out/vol.npy", V.v)
json.dump(V.palette, open("../out/palette.json", "w"), indent=0)
json.dump(markers, open("../out/markers.json", "w"), indent=2)
log("saved; palette size", len(V.palette))
