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

# ---------------- markers ----------------
markers = {"player_spawn": SPAWN, "npc": NPC, "return_portal": RETURN, "gates": GATES,
           "center": [CX + 0.5, FY + 1, CZ + 0.5], "void_y": FY - 6,
           "labels": {"return": [CX + 0.5, FY + 8.2, PZ + 0.5], "hollow_depths": [GX_W + 0.5, FY + 8.2, CZ + 0.5],
                      "frostfang_caverns": [GX_E + 0.5, FY + 8.2, CZ + 0.5], "npc": [NPC[0], NPC[1] + 2.35, NPC[2]],
                      "crystal": [CX + 0.5, FY + 4.0, CZ + 0.5]}}
V.compact()
np.save(f"{OUT}/vol.npy", V.v)
json.dump(V.palette, open(f"{OUT}/palette.json", "w"))
json.dump(markers, open(f"{OUT}/markers.json", "w"), indent=1)
V.save_schem(f"{OUT}/dungeon_lobby.schem")
print("ok", W, H, L, len(V.palette))
