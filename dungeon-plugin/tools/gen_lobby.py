"""Dungeon lobby "The Delvers' Hall": one big cavern with a plaza, the Dungeon Master's dais,
two dungeon gates (Hollow Depths west, Frostfang east) and the return portal (south).
Output: OUT/vol.npy, palette.json, markers.json (coordinates relative to the min corner)."""
import numpy as np, json, math, os, sys
from scipy import ndimage
sys.path.insert(0, os.path.dirname(__file__))
from kit import fbm, Volume

OUT = os.environ.get("OUT", "/tmp/lobby")
os.makedirs(OUT, exist_ok=True)
W, H, L = 112, 64, 112
CX, CZ = 56, 56
FY = 12            # plaza floor block y (players stand at FY+1)
R = np.random.default_rng(42)
V = Volume(W, H, L)

x, y, z = np.meshgrid(np.arange(W), np.arange(H), np.arange(L), indexing="ij")
r2d = np.hypot(np.arange(W)[:, None] - CX, np.arange(L)[None, :] - CZ)
n3 = fbm((W, H, L), 14, 4, seed=3)
n2 = fbm((W, L), 10, 3, seed=5)

# ---------------- cavern shape ----------------
# floor height: flat plaza (r < 26), then a bowl that climbs towards the walls
xs2, zs2 = np.meshgrid(np.arange(W), np.arange(L), indexing="ij")
path = ((np.abs(zs2 - CZ) < 6) & ((xs2 < CX - 20) | (xs2 > CX + 20))) | ((np.abs(xs2 - CX) < 8) & ((zs2 > CZ + 20) | (zs2 < CZ - 20)))
floor = FY + np.clip(r2d - 32, 0, None) * 0.45 + np.where(r2d > 28, n2 * 1.2, 0)
floor = np.where(path, FY, floor)
floor = np.round(floor).astype(int)
# dome: ellipsoid over the plaza, noisy walls
dx, dz = (x - CX) / 50.0, (z - CZ) / 50.0
dy = (y - FY) / 36.0
dome = dx * dx + dz * dz + np.where(y > FY, dy * dy, 0) + n3 * 0.09
air = (dome < 1.0) & (y > floor[:, None, :])
# alcoves for the gates and the portal so the walls don't cut them
def box_air(x0, x1, y0, y1, z0, z1):
    air[x0:x1, y0:y1, z0:z1] = True
box_air(4, 22, FY + 1, FY + 13, CZ - 7, CZ + 8)     # west gate tunnel
box_air(W - 22, W - 4, FY + 1, FY + 13, CZ - 7, CZ + 8)  # east gate tunnel
box_air(CX - 6, CX + 7, FY + 1, FY + 10, L - 20, L - 6)  # south portal niche
box_air(CX - 9, CX + 10, FY + 1, FY + 16, 6, 22)    # north waterfall niche
air[:, :FY + 1, :] = False
# smooth a bit
air = ndimage.binary_opening(air, iterations=1) | (air & (y < FY + 4))
# keep the outside shell solid
shell = ndimage.binary_dilation(air, iterations=3) & ~air
solid = shell.copy()
# floor columns under air
for_floor = air.any(axis=1)
ys = np.arange(H)[None, :, None]
floormask = (ys <= floor[:, None, :]) & (ys >= floor[:, None, :] - 3) & for_floor[:, None, :]
solid |= floormask & ~air
print("air", int(air.sum()), "solid", int(solid.sum()))

# ---------------- materials ----------------
mat = np.full((W, H, L), "", dtype=object)
k = fbm((W, H, L), 6, 3, seed=11)
wall = solid
mat[wall] = "deepslate"
mat[wall & (k > 0.6)] = "cobbled_deepslate"
mat[wall & (k < -0.7)] = "tuff"
mat[wall & (k > 1.3)] = "calcite"
mat[wall & (y > FY + 22) & (k > 0.2)] = "smooth_basalt"
# exposed floor (block with air above)
above_air = np.zeros_like(air); above_air[:, :-1, :] = air[:, 1:, :]
top = wall & above_air
mat[top] = "moss_block"
mat[top & (n3 > 0.55)] = "rooted_dirt"
mat[top & (n3 < -0.6)] = "tuff"
# west half warmer, east half colder
west = x < CX - 24
east = x > CX + 24
mat[top & west & (k > 0.2)] = "blackstone"
mat[top & west & (k > 1.0) & (y < FY + 5)] = "magma_block"
mat[top & east & (k > -0.2)] = "snow_block"
mat[top & east & (k > 0.9)] = "packed_ice"
mat[wall & ~top & west & (k > 0.8)] = "basalt[axis=y]"
mat[wall & ~top & east & (k > 0.6)] = "packed_ice"

for (ix, iy, iz) in zip(*np.nonzero(mat != "")):
    V.put(int(ix), int(iy), int(iz), mat[ix, iy, iz])

def setb(px, py, pz, s): V.put(int(px), int(py), int(pz), s)
def get(px, py, pz): return V.get(int(px), int(py), int(pz)).replace("minecraft:", "")
def is_air(px, py, pz): return 0 <= px < W and 0 <= py < H and 0 <= pz < L and V.v[px, py, pz] == 0

# ---------------- plaza ----------------
for ix in range(W):
    for iz in range(L):
        d = math.hypot(ix - CX + 0.5, iz - CZ + 0.5)
        if d > 24.5: continue
        ang = (math.degrees(math.atan2(iz - CZ + 0.5, ix - CX + 0.5)) + 360) % 360
        if d < 2.2: s = "crying_obsidian"
        elif d < 3.4: s = "gilded_blackstone"
        elif d < 7.5: s = "polished_blackstone_bricks" if int(ang // 22.5) % 2 else "polished_deepslate"
        elif d < 8.6: s = "gold_block" if int(ang // 11.25) % 4 == 0 else "polished_blackstone"
        elif d < 16.5:
            s = "deepslate_tiles" if (ix + iz) % 2 else "polished_deepslate"
            if int(ang) % 45 < 3: s = "chiseled_polished_blackstone"
        elif d < 17.6: s = "polished_blackstone"
        elif d < 23.5: s = "deepslate_bricks" if R.random() > 0.15 else "cracked_deepslate_bricks"
        else: s = "polished_blackstone_brick_wall" if False else "polished_blackstone"
        setb(ix, FY, iz, s)
        for yy in range(FY + 1, FY + 4):
            if not is_air(ix, yy, iz) and d < 23.5: setb(ix, yy, iz, "air")
# outer low wall around the plaza with gaps for the 4 paths
for a10 in range(0, 3600, 9):
    a = math.radians(a10 / 10)
    deg = a10 / 10
    if any(abs(((deg - g + 180) % 360) - 180) < 9 for g in (0, 90, 180, 270)): continue
    ix, iz = int(round(CX - 0.5 + 24 * math.cos(a))), int(round(CZ - 0.5 + 24 * math.sin(a)))
    setb(ix, FY + 1, iz, "polished_blackstone_brick_wall")
# lantern posts at the gaps
for g in (0, 90, 180, 270):
    for s in (-11, 11):
        a = math.radians(g + s)
        ix, iz = int(round(CX - 0.5 + 24 * math.cos(a))), int(round(CZ - 0.5 + 24 * math.sin(a)))
        for yy in range(FY + 1, FY + 4): setb(ix, yy, iz, "polished_blackstone_wall")
        setb(ix, FY + 4, iz, "soul_lantern[hanging=false]")

# centre: rune circle + floating crystal pedestal (crystal itself is a display spawned by the plugin)
for (ox, oz) in [(0, 0)]:
    setb(CX, FY + 1, CZ, "lodestone")
    for ddx, ddz in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
        setb(CX + ddx, FY + 1, CZ + ddz, "polished_blackstone_stairs[facing=%s,half=bottom]" % {(-1, 0): "east", (1, 0): "west", (0, -1): "south", (0, 1): "north"}[(ddx, ddz)])
    for ddx, ddz in [(-1, -1), (1, -1), (-1, 1), (1, 1)]:
        setb(CX + ddx, FY + 1, CZ + ddz, "polished_blackstone_slab[type=bottom]")
# braziers around the centre
for a in range(45, 360, 90):
    ix, iz = int(round(CX - 0.5 + 12.5 * math.cos(math.radians(a)))), int(round(CZ - 0.5 + 12.5 * math.sin(math.radians(a))))
    setb(ix, FY + 1, iz, "polished_blackstone_bricks")
    setb(ix, FY + 2, iz, "soul_campfire[lit=true,facing=north,signal_fire=false]")

# ---------------- north: Dungeon Master dais + waterfall ----------------
NZ = 26  # dais centre z
for ix in range(CX - 7, CX + 8):
    for iz in range(NZ - 6, NZ + 6):
        d = math.hypot((ix - CX) / 7.2, (iz - NZ) / 5.6)
        if d > 1: continue
        lvl = 1 if d > 0.62 else 2
        for yy in range(FY + 1, FY + 1 + lvl): setb(ix, yy, iz, "polished_deepslate" if yy == FY + lvl else "deepslate_bricks")
        if lvl == 2 and d > 0.5: setb(ix, FY + 2, iz, "polished_blackstone_bricks")
# steps facing south
for ix in range(CX - 2, CX + 3):
    setb(ix, FY + 1, NZ + 5, "polished_deepslate_stairs[facing=north,half=bottom]")
    setb(ix, FY + 2, NZ + 3, "polished_deepslate_stairs[facing=north,half=bottom]")
NPC = [CX + 0.5, FY + 3, NZ + 0.5, 0.0]   # yaw 0 = facing south
# lectern-ish banner posts left/right of the NPC
for sx in (-4, 4):
    for yy in range(FY + 3, FY + 7): setb(CX + sx, yy, NZ - 2, "polished_blackstone_wall")
    setb(CX + sx, FY + 7, NZ - 2, "lantern[hanging=false]")
# waterfall north wall: source column from the ceiling into a basin
WZ = 12
top_y = FY + 16
for ix in range(CX - 4, CX + 5):
    for iz in range(WZ - 2, WZ + 3):
        setb(ix, FY, iz, "polished_deepslate" if abs(ix - CX) == 4 or abs(iz - WZ) == 2 else "water[level=0]")
        if abs(ix - CX) == 4 or abs(iz - WZ) == 2: setb(ix, FY + 1, iz, "polished_blackstone_brick_wall")
for ix in range(CX - 2, CX + 3):
    for yy in range(FY + 1, top_y + 1):
        setb(ix, yy, WZ - 1, "water[level=0]")
    for yy in range(top_y + 1, top_y + 4):
        if is_air(ix, yy, WZ - 1): setb(ix, yy, WZ - 1, "deepslate")
# keep a rock back wall behind the waterfall
for ix in range(CX - 4, CX + 5):
    for yy in range(FY + 1, top_y + 4):
        if is_air(ix, yy, WZ - 2): setb(ix, yy, WZ - 2, "mossy_cobblestone" if R.random() < 0.4 else "deepslate")

# ---------------- portal frame helper ----------------
def portal(cx, cz, fy, axis, style):
    """3 wide x 4 high opening; axis 'x' = opening spans x (players walk along z)."""
    outer = {"void": ("polished_blackstone_bricks", "crying_obsidian", "chiseled_polished_blackstone", "amethyst_block"),
             "fire": ("blackstone", "magma_block", "gilded_blackstone", "shroomlight"),
             "ice": ("packed_ice", "blue_ice", "chiseled_quartz_block", "sea_lantern")}[style]
    body, rim, corner, gem = outer
    cells = []
    for u in range(-3, 4):
        for v in range(0, 7):
            inside = abs(u) <= 1 and 1 <= v <= 4
            if inside: continue
            if abs(u) == 3 and v == 6: continue
            s = rim if (abs(u) == 2 and 1 <= v <= 5) or (v == 5 and abs(u) <= 2) else body
            if (abs(u) == 2 and v == 0) or (abs(u) == 3 and v in (0, 5)): s = corner
            if u == 0 and v == 6: s = gem
            if abs(u) == 3 and v == 0: s = corner
            cells.append((u, v, s))
    for u, v, s in cells:
        px, pz = (cx + u, cz) if axis == "x" else (cx, cz + u)
        setb(px, fy + v, pz, s)
    # thin back plate so you can't see through into the rock
    return [cx, fy + 1, cz]

# return portal (south), opening spans x, players walk south into it
PZ = L - 12
for ix in range(CX - 5, CX + 6):
    for iz in range(PZ - 3, PZ + 3):
        setb(ix, FY, iz, "polished_blackstone_bricks" if (ix + iz) % 3 else "polished_deepslate")
portal(CX, PZ, FY, "x", "void")
for ix in range(CX - 1, CX + 2):
    for yy in range(FY + 1, FY + 5): setb(ix, yy, PZ + 1, "black_concrete")
RETURN = {"min": [CX - 1, FY + 1, PZ], "max": [CX + 2, FY + 5, PZ + 1], "axis": "x", "facing": "north", "style": "void"}
SPAWN = [CX + 0.5, FY + 1, PZ - 4 + 0.5, 180.0]   # yaw 180 = facing north

# west gate (Hollow Depths): opening spans z, at x = 8
GX_W, GX_E = 9, W - 10
def gate_floor(gx, style):
    rng = range(gx, CX - 23) if gx < CX else range(CX + 23, gx + 1)
    for ix in rng:
        for iz in range(CZ - 2, CZ + 3):
            s = ("polished_blackstone_bricks" if style == "fire" else "polished_diorite") if abs(iz - CZ) < 2 else ("blackstone" if style == "fire" else "packed_ice")
            setb(ix, FY, iz, s)
            for yy in range(FY + 1, FY + 6):
                if not is_air(ix, yy, iz) and get(ix, yy, iz) not in ("water",): setb(ix, yy, iz, "air")
gate_floor(GX_W, "fire")
gate_floor(GX_E, "ice")
portal(GX_W, CZ, FY, "z", "fire")
portal(GX_E, CZ, FY, "z", "ice")
for iz in range(CZ - 1, CZ + 2):
    for yy in range(FY + 1, FY + 5):
        setb(GX_W - 1, yy, iz, "black_concrete")
        setb(GX_E + 1, yy, iz, "black_concrete")
GATES = {
    "hollow_depths": {"min": [GX_W, FY + 1, CZ - 1], "max": [GX_W + 1, FY + 5, CZ + 2], "axis": "z", "facing": "east", "style": "fire"},
    "frostfang_caverns": {"min": [GX_E, FY + 1, CZ - 1], "max": [GX_E + 1, FY + 5, CZ + 2], "axis": "z", "facing": "west", "style": "ice"},
}
# lava falls flanking the west gate, ice spikes flanking the east gate
for sz in (-6, 6):
    for yy in range(FY + 1, FY + 12):
        if is_air(GX_W + 2, yy, CZ + sz) or True: setb(GX_W + 1, yy, CZ + sz, "lava[level=0]")
    setb(GX_W + 2, FY, CZ + sz, "magma_block")
    setb(GX_W + 2, FY + 1, CZ + sz, "polished_blackstone_brick_wall")
    for yy in range(FY + 1, FY + 6 + (2 if sz > 0 else 0)):
        setb(GX_E - 1, yy, CZ + sz, "blue_ice" if yy % 3 else "packed_ice")
    setb(GX_E - 1, FY + 7 + (2 if sz > 0 else 0), CZ + sz, "sea_lantern")

# ---------------- decoration ----------------
def ceiling_above(px, py, pz, maxd=50):
    for d in range(1, maxd):
        if py + d >= H: return None
        if not is_air(px, py + d, pz): return py + d
    return None
def ground(px, pz):
    for yy in range(H - 2, 0, -1):
        if not is_air(px, yy, pz) and is_air(px, yy + 1, pz): return yy
    return None
airpts = np.argwhere(air)
# stalactites
for _ in range(260):
    ix, iz = int(R.integers(4, W - 4)), int(R.integers(4, L - 4))
    if math.hypot(ix - CX, iz - CZ) < 6: continue
    g = ground(ix, iz)
    if g is None: continue
    c = ceiling_above(ix, g + 1, iz)
    if c is None or c - g < 8: continue
    ln = int(R.integers(2, 7))
    for i in range(1, ln):
        if is_air(ix, c - i, iz): setb(ix, c - i, iz, "dripstone_block" if i < ln - 2 else "pointed_dripstone[vertical_direction=down,thickness=%s]" % ("frustum" if i < ln - 1 else "tip"))
# stalagmites outside the plaza
for _ in range(90):
    ix, iz = int(R.integers(4, W - 4)), int(R.integers(4, L - 4))
    d = math.hypot(ix - CX, iz - CZ)
    if d < 27: continue
    if abs(iz - CZ) < 5 and (ix < 26 or ix > W - 26): continue
    if abs(ix - CX) < 7 and iz > L - 26: continue
    g = ground(ix, iz)
    if g is None or g < FY: continue
    ln = int(R.integers(2, 6))
    for i in range(1, ln + 1):
        if is_air(ix, g + i, iz): setb(ix, g + i, iz, "dripstone_block" if i < ln - 1 else "pointed_dripstone[vertical_direction=up,thickness=%s]" % ("frustum" if i < ln else "tip"))
# amethyst geodes in the walls + glow berries + glow lichen + plants
for _ in range(1400):
    p = airpts[int(R.integers(len(airpts)))]
    px, py, pz = map(int, p)
    if math.hypot(px - CX, pz - CZ) < 25 and py < FY + 6: continue
    for (ddx, ddy, ddz, face) in [(1, 0, 0, "east"), (-1, 0, 0, "west"), (0, 0, 1, "south"), (0, 0, -1, "north"), (0, 1, 0, "up"), (0, -1, 0, "down")]:
        q = get(px + ddx, py + ddy, pz + ddz)
        if q in ("deepslate", "cobbled_deepslate", "tuff", "calcite", "smooth_basalt"):
            rr = R.random()
            if rr < 0.08:
                setb(px + ddx, py + ddy, pz + ddz, "amethyst_block")
                setb(px, py, pz, "amethyst_cluster[facing=%s]" % {"east": "west", "west": "east", "south": "north", "north": "south", "up": "down", "down": "up"}[face])
            elif rr < 0.20 and face in ("east", "west", "south", "north", "up"):
                setb(px, py, pz, "glow_lichen[%s=true]" % face)
            elif rr < 0.26 and face == "up":
                ln = int(R.integers(2, 9))
                for i in range(ln):
                    if is_air(px, py - i, pz):
                        setb(px, py - i, pz, ("cave_vines_plant[berries=%s]" if i < ln - 1 else "cave_vines[berries=%s,age=25]") % ("true" if R.random() < 0.5 else "false"))
                    else: break
            elif rr < 0.34 and face == "down" and get(px, py - 1, pz) == "moss_block":
                setb(px, py, pz, R.choice(["moss_carpet", "short_grass", "fern", "azalea", "flowering_azalea", "brown_mushroom", "red_mushroom"]))
            break
# hanging soul lanterns on chains above the plaza
for a in range(0, 360, 40):
    for rad in (10, 19):
        ix, iz = int(round(CX - 0.5 + rad * math.cos(math.radians(a + rad)))), int(round(CZ - 0.5 + rad * math.sin(math.radians(a + rad))))
        c = ceiling_above(ix, FY + 1, iz)
        if c is None: continue
        bottom = FY + 9 + (a // 40) % 3
        if bottom >= c: continue
        for yy in range(bottom + 1, c): setb(ix, yy, iz, "chain[axis=y]")
        setb(ix, bottom, iz, "soul_lantern[hanging=true]")
# invisible light so the hall is readable
for _ in range(500):
    p = airpts[int(R.integers(len(airpts)))]
    px, py, pz = map(int, p)
    if is_air(px, py, pz) and not is_air(px, py - 3, pz) is False:
        pass
for ix in range(2, W - 2, 6):
    for iz in range(2, L - 2, 6):
        g = ground(ix, iz)
        if g is None: continue
        for yy in (g + 4, g + 12, g + 20):
            if is_air(ix, yy, iz) and air[ix, yy, iz]: setb(ix, yy, iz, "light[level=%d,waterlogged=false]" % (15 if yy < g + 10 else 12))

# ================= 1.7: rotunda, moat, gate facades, relic pedestals, crystals, trees =================
# Everything above stays exactly as it was (the staff's hall edits are stored relative to it), and the north side
# (own portal of the owner) is left alone.
R2 = np.random.default_rng(1700)
# The staff built their own Frostfang gate of ice and glass (live lobby-edits.txt, x 86..105, z 47..70): nothing of 1.7
# goes in there, only the invisible light.
_put = setb
def staff_gate(px, pz, m=0): return px >= 86 - m and 44 - m <= pz <= 73 + m
def setb(px, py, pz, s):
    if staff_gate(int(px), int(pz)) and not s.startswith("light["): return
    _put(px, py, pz, s)
SOFT = ("air", "light", "short_grass", "fern", "moss_carpet", "azalea", "flowering_azalea", "brown_mushroom", "red_mushroom", "glow_lichen", "snow")
def base(px, py, pz): return get(px, py, pz).split("[")[0]
def soft(px, py, pz): return base(px, py, pz) in SOFT
def polar(a, r): return CX - 0.5 + r * math.cos(math.radians(a)), CZ - 0.5 + r * math.sin(math.radians(a))
def pick(*o): return o[int(R2.integers(len(o)))]
def angle(ix, iz): return (math.degrees(math.atan2(iz - CZ + 0.5, ix - CX + 0.5)) + 360) % 360
def adiff(a, b): return abs((a - b + 180) % 360 - 180)
def north(ix, iz): return adiff(angle(ix, iz), 270) < 30
def clear(px, y0, y1, pz):
    for yy in range(y0, y1 + 1):
        if base(px, yy, pz) not in ("air",): setb(px, yy, pz, "air")
def element(a): return "fire" if adiff(a, 180) < 72 else "ice" if adiff(a, 0) < 72 else "void"
PAL = {"fire": dict(body="polished_blackstone_bricks", alt="polished_blackstone", dark="blackstone", trim="gilded_blackstone", chis="chiseled_polished_blackstone", rich="gold_block", glow="shroomlight", stair="polished_blackstone_brick_stairs", slab="polished_blackstone_brick_slab", wall="polished_blackstone_brick_wall", lantern="lantern", shaft="polished_basalt[axis=y]", hot="magma_block"),
       "ice": dict(body="quartz_bricks", alt="packed_ice", dark="blue_ice", trim="chiseled_quartz_block", chis="chiseled_quartz_block", rich="diamond_block", glow="sea_lantern", stair="quartz_stairs", slab="quartz_slab", wall="diorite_wall", lantern="soul_lantern", shaft="quartz_pillar[axis=y]", hot="blue_ice"),
       "void": dict(body="deepslate_tiles", alt="purpur_block", dark="obsidian", trim="crying_obsidian", chis="chiseled_deepslate", rich="amethyst_block", glow="pearlescent_froglight[axis=y]", stair="purpur_stairs", slab="purpur_slab", wall="deepslate_tile_wall", lantern="soul_lantern", shaft="purpur_pillar[axis=y]", hot="crying_obsidian")}

# ---- moat: lava in the west, icy water in the east, obsidian where they meet
for ix in range(W):
    for iz in range(L):
        d = math.hypot(ix - CX + 0.5, iz - CZ + 0.5)
        if d < 24.6 or d > 30.2 or north(ix, iz): continue
        if abs(ix - CX) <= 4 or abs(iz - CZ) <= 4: continue      # bridges
        a = angle(ix, iz); el = element(a)
        for yy in range(FY + 1, FY + 6):
            if not is_air(ix, yy, iz) and d < 29.6: setb(ix, yy, iz, "air")
        if d < 25.6 or d > 29.2: s = PAL[el]["alt"] if (ix + iz) % 3 else PAL[el]["body"]
        elif el == "fire": s = "lava[level=0]" if R2.random() > .07 else pick("magma_block", "blackstone")
        elif el == "ice": s = "water[level=0]" if R2.random() > .1 else pick("packed_ice", "blue_ice")
        else: s = pick("obsidian", "obsidian", "crying_obsidian", "black_stained_glass")
        setb(ix, FY, iz, s)
        setb(ix, FY - 1, iz, "sea_lantern" if el == "ice" and R2.random() < .12 else "deepslate_tiles"); setb(ix, FY - 2, iz, "deepslate")
        if d > 29.2 and (ix * 7 + iz * 3) % 5 == 0: setb(ix, FY + 1, iz, PAL[el]["wall"])
# bridge rails with lamps
for g in (0, 90, 180):
    el = {0: "ice", 90: "void", 180: "fire"}[g]; p = PAL[el]
    for r in range(25, 31):
        for sd in (-4, 4):
            ix, iz = (CX + (r if g == 0 else -r) - (0 if g == 0 else 1) + (0), CZ + sd) if g != 90 else (CX + sd, CZ + r)
            clear(ix, FY + 1, FY + 4, iz); setb(ix, FY, iz, p["body"]); setb(ix, FY + 1, iz, p["wall"])
            if r in (25, 30): setb(ix, FY + 1, iz, p["chis"]); setb(ix, FY + 2, iz, p["wall"]); setb(ix, FY + 3, iz, p["lantern"] + "[hanging=false]")

# ---- rotunda: 8 pillars, ring beam, ribs that meet in a crown above the middle
RY = FY + 14
for k in range(8):
    a = 22.5 + 45 * k; el = "fire" if k in (3, 4) else "ice" if k in (0, 7) else "void"; p = PAL[el]
    fx, fz = polar(a, 21.4); px, pz = int(round(fx)), int(round(fz))
    for ddx in range(-1, 2):
        for ddz in range(-1, 2):
            corner = abs(ddx) + abs(ddz) == 2; mid = ddx == 0 and ddz == 0
            clear(px + ddx, FY + 1, RY - 1, pz + ddz)
            setb(px + ddx, FY + 1, pz + ddz, p["body"])
            if not corner: setb(px + ddx, FY + 2, pz + ddz, p["chis"] if not mid else p["body"])
            elif True: setb(px + ddx, FY + 2, pz + ddz, p["slab"] + "[type=bottom]")
            for yy in range(FY + 3, RY - 2):
                if mid: setb(px, yy, pz, p["shaft"])
                elif not corner and yy < RY - 3 and yy % 4 != 3: setb(px + ddx, yy, pz + ddz, p["wall"])
                elif not corner and yy < RY - 3: setb(px + ddx, yy, pz + ddz, p["glow"] if yy == FY + 7 else p["chis"])
            setb(px + ddx, RY - 2, pz + ddz, p["body"])
            if not mid and not corner: setb(px + ddx, RY - 3, pz + ddz, p["stair"] + "[half=top,facing=%s]" % {(-1, 0): "east", (1, 0): "west", (0, -1): "south", (0, 1): "north"}[(ddx, ddz)])
    for ddx in range(-2, 3):
        for ddz in range(-2, 3):
            if abs(ddx) + abs(ddz) < 4: setb(px + ddx, RY - 1, pz + ddz, p["trim"] if abs(ddx) + abs(ddz) in (2, 3) and (ddx + ddz) % 2 else p["body"])
# ring beam
for ix in range(W):
    for iz in range(L):
        d = math.hypot(ix - CX + 0.5, iz - CZ + 0.5)
        if not 19.6 < d < 23.2: continue
        a = angle(ix, iz); el = element(a); p = PAL[el]
        if 20.3 < d < 22.5: setb(ix, RY, iz, p["body"]); setb(ix, RY + 1, iz, p["alt"] if int(a // 3.75) % 3 else p["rich"])
        if 20.3 < d < 22.5: setb(ix, RY + 2, iz, p["slab"] + "[type=bottom]")
        if d <= 20.3 or d >= 22.5: setb(ix, RY + 1, iz, p["slab"] + "[type=bottom]"); setb(ix, RY, iz, p["slab"] + "[type=top]")
# lamps under the beam
for k in range(24):
    a = 7.5 + 15 * k
    if min(adiff(a, 22.5 + 45 * j) for j in range(8)) < 8: continue
    fx, fz = polar(a, 21.4); px, pz = int(round(fx)), int(round(fz)); n = 1 + k % 3; p = PAL[element(a)]
    for i in range(1, n + 1): setb(px, RY - i, pz, "chain[axis=y]")
    setb(px, RY - n - 1, pz, p["lantern"] + "[hanging=true]")
# ribs + crown
CYR, RT = RY + 13, 4.6
for k in range(8):
    a = 22.5 + 45 * k; el = "fire" if k in (3, 4) else "ice" if k in (0, 7) else "void"; p = PAL[el]
    for t in np.linspace(0, math.pi / 2, 90):
        r = RT + (21.4 - RT) * math.cos(t) ** .9; yy = RY + 2 + (CYR - RY - 2) * math.sin(t); fx, fz = polar(a, r); q = (int(round(fx)), int(round(yy)), int(round(fz)))
        setb(*q, p["rich"] if int(t * 28) % 9 == 0 else p["body"]); 
        if int(t * 28) % 9 != 0: setb(q[0], q[1] - 1, q[2], p["alt"])
for ix in range(CX - 8, CX + 8):
    for iz in range(CZ - 8, CZ + 8):
        d = math.hypot(ix - CX + 0.5, iz - CZ + 0.5)
        if 3.4 < d < 5.6:
            p = PAL[element(angle(ix, iz))]
            for yy in range(CYR - 1, CYR + 2): setb(ix, yy, iz, p["body"] if yy != CYR else p["glow"] if (ix + iz) % 2 else p["trim"])
        elif d <= 3.4:
            h = int(5 - d); setb(ix, CYR + 1, iz, "crying_obsidian")
            for i in range(h): setb(ix, CYR - i, iz, "amethyst_block" if i < h - 1 else pick("amethyst_cluster[facing=down]", "large_amethyst_bud[facing=down]", "pearlescent_froglight[axis=y]"))
for a in range(0, 360, 60):
    fx, fz = polar(a, 4.6); px, pz = int(round(fx)), int(round(fz)); n = 3 + (a // 60) % 3
    for i in range(2, 2 + n): setb(px, CYR - i, pz, "chain[axis=y]")
    setb(px, CYR - 2 - n, pz, "soul_lantern[hanging=true]")
# chains from the crown up to the ceiling
for a in (30, 150, 270):
    fx, fz = polar(a, 4.6); px, pz = int(round(fx)), int(round(fz))
    for yy in range(CYR + 2, H):
        if not soft(px, yy, pz) and base(px, yy, pz) not in ("chain",): break
        setb(px, yy, pz, "chain[axis=y]")

# ---- centre: stone for the sword
for ddx in range(-2, 3):
    for ddz in range(-2, 3):
        d = abs(ddx) + abs(ddz)
        if d == 0: setb(CX, FY + 1, CZ, "chiseled_polished_blackstone"); setb(CX, FY + 2, CZ, "lodestone")
        elif max(abs(ddx), abs(ddz)) == 1: setb(CX + ddx, FY + 1, CZ + ddz, "polished_blackstone_bricks"); setb(CX + ddx, FY + 2, CZ + ddz, "polished_blackstone_brick_stairs[facing=%s,half=bottom]" % {(-1, 0): "east", (1, 0): "west", (0, -1): "south", (0, 1): "north"}[(ddx, ddz)] if d == 1 else "polished_blackstone_brick_slab[type=bottom]")
        elif d < 4: setb(CX + ddx, FY + 1, CZ + ddz, "polished_blackstone_brick_slab[type=bottom]" if d == 3 else "polished_blackstone_brick_stairs[facing=%s,half=bottom]" % ("east" if ddx == -2 else "west" if ddx == 2 else "south" if ddz == -2 else "north"))

# ---- compass star in the floor: one two-tone point for every pillar, coloured by its element
STAR = {"fire": ("orange_terracotta", "red_nether_bricks", "gold_block"), "ice": ("smooth_quartz", "light_blue_concrete", "diamond_block"), "void": ("purpur_block", "purple_concrete", "amethyst_block")}
for ix in range(CX - 21, CX + 21):
    for iz in range(CZ - 21, CZ + 21):
        d = math.hypot(ix - CX + 0.5, iz - CZ + 0.5)
        if not 3.4 < d < 20: continue
        a = angle(ix, iz)
        for k in range(8):
            c_ = 22.5 + 45 * k; off = (a - c_ + 180) % 360 - 180
            if abs(off) > 40: continue
            side = d * math.sin(math.radians(off)); along_ = d * math.cos(math.radians(off)); el = "fire" if k in (3, 4) else "ice" if k in (0, 7) else "void"
            hw = (19.4 - along_) * .3 if along_ > 9.5 else (along_ - 3) * .46
            if abs(side) < hw: setb(ix, FY, iz, STAR[el][2] if abs(side) < .5 and int(along_) % 4 == 0 else STAR[el][0] if side < 0 else STAR[el][1])
        if 8.0 < d < 8.9: setb(ix, FY, iz, "gold_block" if int(a // 7.5) % 2 else "gilded_blackstone")
        if 19.0 < d < 19.9: setb(ix, FY, iz, "ochre_froglight[axis=y]" if element(a) == "fire" and int(a // 5) % 3 == 0 else "sea_lantern" if element(a) == "ice" and int(a // 5) % 3 == 0 else "pearlescent_froglight[axis=y]" if int(a // 5) % 3 == 0 else "polished_blackstone")

# ---- 12 pedestals for the relics (models are displays spawned by the plugin)
ORDER = {135: "emberreaper", 165: "wardenbreaker", 195: "cinder_fang", 225: "warden_horns", 45: "winterpiercer", 15: "icebreaker", 345: "blizzard_staff", 315: "frostfang_crown", 105: "voidreaper", 75: "riftblade", 255: "singularity", 285: "voidstring"}
PEDESTALS = {}
for a, rid in ORDER.items():
    el = "fire" if 120 < a < 240 else "ice" if a < 60 or a > 300 else "void"; p = PAL[el]
    fx, fz = polar(a, 16.6); px, pz = int(round(fx)), int(round(fz))
    clear(px, FY + 1, FY + 6, pz); setb(px, FY, pz, p["rich"]); setb(px, FY + 1, pz, p["chis"]); setb(px, FY + 2, pz, p["slab"] + "[type=bottom]")
    for ddx, ddz, fc in ((-1, 0, "east"), (1, 0, "west"), (0, -1, "south"), (0, 1, "north")): setb(px + ddx, FY + 1, pz + ddz, p["stair"] + "[facing=%s,half=bottom]" % fc)
    PEDESTALS[rid] = [px, FY + 1, pz]

# ---- gates: facade behind the portal, colonnade with fire bowls / ice crowns, channels beside the way
def facade(gx, el, inward):
    p = PAL[el]
    for iz in range(CZ - 8, CZ + 9):
        for yy in range(FY + 1, FY + 14):
            u, v2 = iz - CZ, yy - (FY + 3)
            if abs(u) <= 3 and yy <= FY + 6: continue        # the portal itself
            d = math.hypot(u, v2 * .92)
            if d > 10.6: continue
            if 4.6 <= d < 5.6: s = p["rich"] if (u + yy) % 3 == 0 else p["trim"]
            elif 7.4 <= d < 8.4: s = p["glow"] if (abs(u) * 2 + yy) % 5 == 0 else p["trim"]
            elif 9.4 <= d: s = p["dark"]
            else: s = p["body"] if (u + yy) % 2 else p["alt"]
            if v2 >= 0 and d > 4.6 and abs((math.degrees(math.atan2(v2, u)) % 22.5) - 11.25) < 2.2: s = p["rich"]   # rays
            setb(gx - inward, yy, iz, s)
            if 4.6 <= d < 5.6 or 9.4 <= d < 10.6 and yy > FY + 1: setb(gx, yy, iz, p["body"] if d > 6 else p["trim"])
def bowl(ix, iy, iz, el):
    if el == "fire": setb(ix, iy, iz, "netherrack"); setb(ix, iy + 1, iz, "fire[age=0,east=false,north=false,south=false,up=false,west=false]")
    else: setb(ix, iy, iz, "blue_ice"); setb(ix, iy + 1, iz, "sea_lantern"); setb(ix, iy + 2, iz, "packed_ice")
def colonnade(gx, el, dr):
    p = PAL[el]
    for n, off in enumerate((4, 9, 14)):
        ix = gx + dr * off
        for sd in (-6, 6):
            iz = CZ + sd
            for ddx in (-1, 0, 1):
                for ddz in (-1, 0, 1):
                    clear(ix + ddx, FY + 1, FY + 10, iz + ddz); setb(ix + ddx, FY, iz + ddz, p["body"]); setb(ix + ddx, FY + 1, iz + ddz, p["body"] if abs(ddx) + abs(ddz) < 2 else p["slab"] + "[type=bottom]")
            for yy in range(FY + 2, FY + 9): setb(ix, yy, iz, p["shaft"] if yy != FY + 5 else p["trim"])
            for ddx, ddz, fc in ((-1, 0, "east"), (1, 0, "west"), (0, -1, "south"), (0, 1, "north")): setb(ix + ddx, FY + 8, iz + ddz, p["stair"] + "[half=top,facing=%s]" % fc)
            for ddx in (-1, 0, 1):
                for ddz in (-1, 0, 1): setb(ix + ddx, FY + 9, iz + ddz, p["body"] if abs(ddx) + abs(ddz) < 2 else p["slab"] + "[type=bottom]")
            bowl(ix, FY + 10, iz, el)
        # arch over the way
        for t in np.linspace(0, math.pi, 60):
            iz = int(round(CZ + 5.4 * math.cos(t))); yy = int(round(FY + 8.4 + 3.6 * math.sin(t))); setb(ix, yy, iz, p["trim"] if abs(math.cos(t)) < .12 else p["body"])
            if abs(math.cos(t)) < .08: setb(ix, yy - 1, iz, "chain[axis=y]"); setb(ix, yy - 2, iz, p["lantern"] + "[hanging=true]")
    for off in range(2, 17):
        ix = gx + dr * off
        for sd in (-4, 4):
            iz = CZ + sd
            if get(ix, FY + 1, iz) and True: clear(ix, FY + 1, FY + 4, iz)
            setb(ix, FY, iz, ("lava[level=0]" if el == "fire" else "water[level=0]")); setb(ix, FY - 1, iz, p["dark"])
        for sd in (-3, 3): clear(ix, FY + 1, FY + 4, CZ + sd); setb(ix, FY, CZ + sd, p["trim"] if off % 3 == 0 else p["body"])
facade(GX_W, "fire", 1)
colonnade(GX_W, "fire", 1)

# south: arch of the way home
for iz in (PZ - 7, PZ - 13):
    p = PAL["void"]
    for sd in (-6, 6):
        ix = CX + sd
        for yy in range(FY + 1, FY + 8): clear(ix, yy, yy, iz); setb(ix, yy, iz, p["shaft"] if yy not in (FY + 1, FY + 7) else p["chis"])
        setb(ix, FY + 8, iz, p["glow"])
    for t in np.linspace(0, math.pi, 60):
        ix = int(round(CX + 6 * math.cos(t))); yy = int(round(FY + 8.6 + 3.2 * math.sin(t))); setb(ix, yy, iz, p["trim"] if int(t * 9) % 4 == 0 else p["alt"])
for ix in range(CX - 7, CX + 8):
    for yy in range(FY + 1, FY + 12):
        u, v2 = ix - CX, yy - FY - 3
        if abs(u) <= 3 and yy <= FY + 6: continue
        d = math.hypot(u, v2)
        if d < 8.4 and base(ix, yy, PZ + 1) not in ("black_concrete",): setb(ix, yy, PZ + 1, "amethyst_block" if 4.6 < d < 5.5 else "crying_obsidian" if 7.2 < d else "deepslate_tiles" if (u + yy) % 2 else "purpur_block")

# paved way from the return portal to the hall
for iz in range(CZ + 24, PZ):
    for ix in range(CX - 4, CX + 5):
        u = abs(ix - CX)
        for yy in range(FY + 1, FY + 5):
            if u <= 3 and not is_air(ix, yy, iz) and base(ix, yy, iz) != "light": setb(ix, yy, iz, "air")
        if u == 4 and iz < CZ + 31: continue
        setb(ix, FY, iz, "purpur_block" if u == 3 else "amethyst_block" if u == 0 and iz % 4 == 0 else "polished_deepslate" if u == 4 else "deepslate_tiles" if (ix + iz) % 2 else "deepslate_bricks")

# ---- landscape
def free_spot(ix, iz, rad):
    d = math.hypot(ix - CX, iz - CZ)
    if d < 33 or north(ix, iz) or adiff(angle(ix, iz), 270) < 40: return None
    if abs(iz - CZ) < 11 + rad or (abs(ix - CX) < 9 + rad and iz > CZ): return None
    g = gnd(ix, iz)
    if g is None or g < FY or g > FY + 14 or head(ix, iz) < 9: return None
    return g
def gnd(ix, iz):
    """cave floor of this column (the air mask of the cavern tells floor from ceiling)"""
    ys = np.nonzero(air[ix, :, iz])[0]
    if not len(ys): return None
    yy = int(ys.min())
    while yy > 1 and soft(ix, yy - 1, iz): yy -= 1
    while yy < H - 2 and not soft(ix, yy, iz): yy += 1
    return yy - 1
def head(ix, iz):
    ys = np.nonzero(air[ix, :, iz])[0]; return int(ys.max() - ys.min()) if len(ys) else 0
def spire(ix, g, iz, h, r, lean, mats):
    """leaning crystal prism"""
    skip = staff_gate(ix, iz, 4)
    for t in range(-2, h):
        k = 1 - max(0, t) / h; rr = r * k ** .75
        cx_, cz_ = ix + lean[0] * t, iz + lean[1] * t
        for ax in range(int(cx_ - r - 1), int(cx_ + r + 2)):
            for az in range(int(cz_ - r - 1), int(cz_ + r + 2)):
                if abs(ax - cx_) + abs(az - cz_) <= rr * 1.35 + .35:
                    m_ = mats[int(R2.integers(len(mats)))]
                    if not skip: setb(ax, g + t, az, m_)
placed = []
def spots(cond, n, gap, rad=2):
    out = []
    for _ in range(4000):
        if len(out) >= n: break
        ix, iz = int(R2.integers(8, W - 8)), int(R2.integers(8, L - 8))
        if not cond(ix, iz) or any(math.hypot(ix - q[0], iz - q[1]) < gap for q in placed): continue
        if free_spot(ix, iz, rad) is None: continue
        g = gnd(ix, iz)
        if g is None: continue
        placed.append((ix, iz)); out.append((ix, g, iz))
    print('spots', len(out), 'of', n); return out
for ix, g, iz in spots(lambda x_, z_: x_ > CX + 14, 9, 7):      # ice crystals
    for j in range(4): a = R2.random() * 6.28; spire(ix + round(math.cos(a) * 1.5), g, iz + round(math.sin(a) * 1.5), int(R2.integers(5, 13)) - j, 1.7 - j * .3, (math.cos(a) * .22, math.sin(a) * .22), ["packed_ice", "blue_ice", "packed_ice", "light_blue_stained_glass", "sea_lantern"] if j else ["blue_ice", "packed_ice", "packed_ice"])
for ix, g, iz in spots(lambda x_, z_: x_ < CX - 14, 9, 7):      # basalt organ pipes with lava on top
    for ddx in range(-2, 3):
        for ddz in range(-2, 3):
            if abs(ddx) + abs(ddz) > 3: continue
            h = max(1, int(8 - (abs(ddx) + abs(ddz)) * 1.6 + R2.integers(-1, 3))); gg = gnd(ix + ddx, iz + ddz) or g
            for i in range(-1, h): setb(ix + ddx, gg + i, iz + ddz, "polished_basalt[axis=y]" if (ddx + ddz) % 2 else "basalt[axis=y]")
            setb(ix + ddx, gg + h, iz + ddz, pick("magma_block", "magma_block", "shroomlight", "blackstone"))
def tree(ix, g, iz):
    h = int(R2.integers(5, 8)); lx, lz = R2.random() * .5 - .25, R2.random() * .5 - .25
    for i in range(1, h + 1): setb(int(round(ix + lx * i)), g + i, int(round(iz + lz * i)), "oak_log[axis=y]" if i % 3 else "stripped_oak_log[axis=y]")
    tx, tz = ix + lx * h, iz + lz * h
    for ax in range(int(tx) - 4, int(tx) + 5):
        for ay in range(g + h - 2, g + h + 4):
            for az in range(int(tz) - 4, int(tz) + 5):
                d = math.hypot((ax - tx) / 3.7, (ay - g - h - .4) / 2.3, (az - tz) / 3.7)
                if d < 1 - R2.random() * .22 and soft(ax, ay, az): setb(ax, ay, az, "flowering_azalea_leaves[persistent=true,distance=7]" if R2.random() < .42 else "azalea_leaves[persistent=true,distance=7]")
    for _ in range(9):
        ax, az = int(tx + R2.integers(-3, 4)), int(tz + R2.integers(-3, 4)); ay = next((yy for yy in range(g + h - 3, g + h + 3) if "leaves" in base(ax, yy, az)), None)
        if ay is None: continue
        n = int(R2.integers(1, 5))
        for i in range(1, n + 1):
            if soft(ax, ay - i, az): setb(ax, ay - i, az, ("cave_vines_plant[berries=true]" if i < n else "cave_vines[berries=true,age=25]"))
def glowcap(ix, g, iz):
    h = int(R2.integers(4, 9)); r = 2 + (h > 6)
    for i in range(1, h + 1): setb(ix, g + i, iz, "mushroom_stem")
    blk = pick("warped_wart_block", "purple_terracotta", "brown_mushroom_block")
    for ax in range(-r, r + 1):
        for az in range(-r, r + 1):
            d = math.hypot(ax, az)
            if d > r + .4: continue
            rim = d > r - .7; setb(ix + ax, g + h + (0 if rim else 1), iz + az, blk)
            if rim and R2.random() < .5: setb(ix + ax, g + h - 1, iz + az, blk)
            if not rim and d > 0: setb(ix + ax, g + h, iz + az, "shroomlight" if (ax + az) % 2 else "air")
south = lambda x_, z_: z_ > CZ + 14 and abs(x_ - CX) < 34
for q in spots(south, 7, 8): tree(*q)
for q in spots(south, 9, 5): glowcap(*q)
for ix, g, iz in spots(lambda x_, z_: z_ > CZ, 5, 6):            # amethyst
    for j in range(3): a = R2.random() * 6.28; spire(ix + round(math.cos(a)), g, iz + round(math.sin(a)), int(R2.integers(4, 10)) - j, 1.4 - j * .25, (math.cos(a) * .25, math.sin(a) * .25), ["amethyst_block", "amethyst_block", "purple_stained_glass", "budding_amethyst"])
# ground cover
for ix in range(4, W - 4):
    for iz in range(4, L - 4):
        d = math.hypot(ix - CX, iz - CZ)
        if d < 31 or north(ix, iz) or adiff(angle(ix, iz), 270) < 40: continue
        g = gnd(ix, iz)
        if g is None or not soft(ix, g + 1, iz) or base(ix, g + 1, iz) not in ("air", "light"): continue
        b, rr = base(ix, g, iz), R2.random()
        if b == "moss_block" and rr < .3: setb(ix, g + 1, iz, pick("short_grass", "fern", "moss_carpet", "azalea", "flowering_azalea", "pink_petals[facing=north,flower_amount=4]", "short_grass"))
        elif b == "snow_block" and rr < .3: setb(ix, g + 1, iz, "snow[layers=%d]" % int(R2.integers(1, 4)))
        elif b in ("blackstone", "magma_block") and rr < .05: setb(ix, g + 1, iz, "crimson_roots")
# real light inside the cavern (the grid above ended up on the outer shell): invisible light blocks
for ix in range(3, W - 3, 4):
    for iz in range(3, L - 3, 4):
        for yy, lv in ((FY + 3, 15), (FY + 8, 14), (FY + 13, 14), (FY + 19, 13), (FY + 25, 13), (FY + 31, 12)):
            if air[ix, yy, iz] and base(ix, yy, iz) in ("air", "light"): setb(ix, yy, iz, "light[level=%d,waterlogged=false]" % lv)
markers_extra = {"pedestals": PEDESTALS}

# ---------------- markers ----------------
markers = {"player_spawn": SPAWN, "npc": NPC, "return_portal": RETURN, "gates": GATES,
           "center": [CX + 0.5, FY + 1, CZ + 0.5], "void_y": FY - 6,
           "labels": {"return": [CX + 0.5, FY + 8.2, PZ + 0.5], "hollow_depths": [GX_W + 0.5, FY + 8.2, CZ + 0.5],
                      "frostfang_caverns": [GX_E + 0.5, FY + 8.2, CZ + 0.5], "npc": [NPC[0], NPC[1] + 2.35, NPC[2]],
                      "crystal": [CX + 0.5, FY + 5.3, CZ + 0.5]}}
markers.update(markers_extra)
V.compact()
np.save(f"{OUT}/vol.npy", V.v)
json.dump(V.palette, open(f"{OUT}/palette.json", "w"))
json.dump(markers, open(f"{OUT}/markers.json", "w"), indent=1)
V.save_schem(f"{OUT}/dungeon_lobby.schem")
print("ok", W, H, L, len(V.palette))
