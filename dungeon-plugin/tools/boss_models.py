"""Animated boss models + elite mob looks for the dungeon pack (namespace chickensmp).

Every boss is a rig of parts. Each part becomes one item model (assets/chickensmp/models/boss/<boss>_<part>.json,
item id chickensmp:boss/<boss>_<part>) shown on an ItemDisplay at scale 2, pivot = model (8,8,8), 1 model unit = 1/8 block.
The same cubes are exported to the plugin (src/main/resources/bossmodels/<boss>.json) with a vanilla block each,
so players without the pack see a block-display copy of the same model.

usage: python3 boss_models.py <pack_dir> <plugin resources dir> [preview_out_dir]"""
import sys, os, json, math
import numpy as np
from PIL import Image, ImageDraw

out, res = sys.argv[1], sys.argv[2]
prev = sys.argv[3] if len(sys.argv) > 3 else None
A = os.path.join(out, "assets/chickensmp")
def save(path, data):
    p = os.path.join(A, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    if isinstance(data, Image.Image): data.save(p)
    else: open(p, "w").write(json.dumps(data, separators=(",", ":")))

# ------------------------------------------------------------------ textures (32x32)
N = 32
def noise(seed, scale):
    r = np.random.default_rng(seed)
    gh = N // scale + 2
    g = r.random((gh, gh))
    ys, xs = np.mgrid[0:N, 0:N] / scale
    y0, x0 = ys.astype(int), xs.astype(int); fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a = g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx
    b = g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx
    return a * (1 - fy) + b * fy
def mix(c1, c2, t):
    t = np.clip(t, 0, 1)[..., None]
    return np.array(c1, float) * (1 - t) + np.array(c2, float) * t
def cells(seed, n):
    r = np.random.default_rng(seed)
    pts = r.random((n, 2)) * N
    ys, xs = np.mgrid[0:N, 0:N]
    d = []
    for oy in (-N, 0, N):
        for ox in (-N, 0, N):
            d.append(np.sqrt((ys[..., None] - pts[:, 0] - oy) ** 2 + (xs[..., None] - pts[:, 1] - ox) ** 2))
    d = np.concatenate(d, axis=-1); d.sort(axis=-1)
    return d[..., 1] - d[..., 0]
def img(a):
    a = np.clip(a, 0, 255).astype(np.uint8)
    return Image.fromarray(a, "RGB").convert("RGBA")
def frame(a, dark, light, w=1):
    a = a.copy()
    a[:w, :] = light; a[:, :w] = light
    a[-w:, :] = dark; a[:, -w:] = dark
    return a

T = {}
n1, n2, n3 = noise(1, 6), noise(2, 2), noise(3, 11)
# molten
plate = mix((30, 24, 28), (62, 50, 54), n1 * 0.7 + n2 * 0.4)
for k in (10, 21): plate[k, :] *= 0.55; plate[:, k] *= 0.55          # panel seams
plate = frame(plate, (14, 10, 12), (88, 72, 70))
for (y, x) in ((3, 3), (3, 28), (28, 3), (28, 28)):                 # gold rivets
    plate[y - 1:y + 1, x - 1:x + 1] = (232, 176, 60); plate[y - 1, x - 1] = (255, 228, 140)
T["plate"] = plate
cr = cells(4, 9)
crack = np.where((cr < 1.2)[..., None], mix((210, 60, 10), (255, 200, 60), (1.2 - cr) / 1.2 * (0.6 + 0.4 * n2)), mix((28, 22, 26), (56, 44, 48), n1 * 0.8 + n2 * 0.3))
crack = np.where(((cr >= 1.2) & (cr < 2.4))[..., None], mix(crack, (150, 50, 20), 0.35), crack)
T["plate_crack"] = frame(crack, (14, 10, 12), (80, 62, 60))
gold = mix((168, 112, 28), (252, 214, 96), n2 * 0.5 + n1 * 0.6)
gold[::8, :] *= 0.78
T["gold"] = frame(gold, (110, 70, 16), (255, 240, 170))
T["lava"] = mix((230, 70, 0), (255, 236, 120), noise(5, 4) * 0.8 + n2 * 0.4)
horn = mix((34, 28, 26), (150, 132, 116), np.linspace(1, 0, N)[:, None] * 0.9 + n2 * 0.2)
horn[::6, :] *= 0.75
T["horn"] = horn
yy, xx = np.mgrid[0:N, 0:N]
rad = np.sqrt((yy - 15.5) ** 2 + (xx - 15.5) ** 2) / 22
T["eye"] = mix((255, 255, 210), (255, 140, 0), rad)
steel = mix((40, 42, 48), (110, 112, 122), n1 * 0.5 + np.linspace(0, 1, N)[None, :] * 0.4 + n2 * 0.2)
T["steel"] = frame(steel, (20, 20, 24), (150, 152, 160))
T["edge"] = mix((255, 120, 20), (255, 240, 170), np.abs(np.linspace(-1, 1, N))[:, None] * -1 + 1)
lea = mix((54, 30, 18), (96, 58, 34), n2 * 0.6 + n1 * 0.4)
for k in range(0, N, 5): lea[k:k + 1, :] *= 0.6
T["leather"] = lea
# frost
robe = mix((14, 26, 70), (34, 56, 128), n1 * 0.6 + n2 * 0.3)
diam = ((np.abs((xx % 16) - 7.5) + np.abs((yy % 16) - 7.5)) - 6.5)
robe = np.where((np.abs(diam) < 0.7)[..., None], mix((150, 176, 210), (220, 232, 250), n2), robe)
T["robe"] = frame(robe, (8, 14, 40), (60, 86, 160))
silver = mix((120, 132, 150), (236, 242, 252), n2 * 0.5 + n1 * 0.5)
silver[::8, :] *= 0.82
T["silver"] = frame(silver, (70, 80, 100), (255, 255, 255))
T["fur"] = mix((176, 190, 206), (255, 255, 255), noise(6, 3) * 0.7 + n2 * 0.5)
ic = cells(7, 7)
ice = mix((130, 186, 236), (206, 238, 255), n1 * 0.8 + n2 * 0.3)
ice = np.where((ic < 1.0)[..., None], np.array([248, 253, 255.]), ice)
T["ice"] = frame(ice, (90, 140, 200), (250, 254, 255))
T["ice_dark"] = frame(mix((40, 100, 190), (110, 170, 240), n1 * 0.7 + n2 * 0.4), (20, 60, 140), (170, 210, 255))
face = mix((150, 166, 182), (212, 222, 232), n1 * 0.6 + n2 * 0.3 - (yy / N) * 0.3)
T["face"] = frame(face, (110, 124, 140), (226, 234, 242))
T["eye_cyan"] = mix((240, 255, 255), (0, 210, 255), rad)
wood = mix((40, 46, 66), (86, 96, 120), noise(8, 3)[:, :1].repeat(N, 1) * 0.5 + n2 * 0.4)
wood = np.where((noise(9, 4) > 0.72)[..., None], np.array([214, 236, 255.]), wood)   # frost patches
T["wood"] = wood
T["crystal"] = mix((230, 255, 255), (20, 170, 255), np.clip(np.abs(xx - 15.5) / 16 + np.abs(yy - 15.5) / 16, 0, 1))
# void (end)
star = (noise(10, 2) > 1.55)
vp = mix((10, 6, 20), (34, 18, 54), n1 * 0.6 + n2 * 0.3)
vp = np.where(star[..., None], np.array([220, 190, 255.]), vp)
for k in (10, 21): vp[k, :] *= 0.6; vp[:, k] *= 0.6
T["void_plate"] = frame(vp, (4, 2, 8), (70, 40, 100))
pp = mix((140, 96, 140), (196, 150, 196), n2 * 0.5 + n1 * 0.4)
pp[::8, :] *= 0.8; pp[:, ::8] *= 0.85
T["purpur"] = frame(pp, (90, 60, 92), (225, 190, 225))
T["endstone"] = frame(mix((200, 204, 140), (236, 238, 180), n1 * 0.6 + n2 * 0.4), (150, 152, 100), (245, 246, 200))
T["eye_void"] = mix((255, 230, 255), (220, 40, 255), rad)
T["rod"] = mix((250, 248, 240), (205, 190, 225), np.abs(np.linspace(-1, 1, N))[None, :].repeat(N, 0))
swirl = np.sin((xx + yy) * 0.45 + noise(11, 5) * 3.0)
T["void_glow"] = mix((60, 0, 120), (250, 120, 255), (swirl + 1) / 2 * 0.8 + n2 * 0.2)
for k, v in T.items(): save(f"textures/boss/{k}.png", img(v))

FALLBACK = {"plate": "polished_blackstone_bricks", "plate_crack": "gilded_blackstone", "gold": "gold_block",
            "lava": "magma_block", "horn": "polished_basalt", "eye": "shroomlight", "steel": "netherite_block",
            "edge": "orange_concrete", "leather": "dark_oak_planks",
            "void_plate": "black_concrete", "purpur": "purpur_block", "endstone": "end_stone", "eye_void": "magenta_glazed_terracotta",
            "rod": "white_concrete", "void_glow": "crying_obsidian",
            "robe": "blue_concrete", "silver": "iron_block", "fur": "white_wool", "ice": "packed_ice",
            "ice_dark": "blue_ice", "face": "calcite", "eye_cyan": "sea_lantern", "wood": "stripped_dark_oak_wood",
            "crystal": "diamond_block"}

# ------------------------------------------------------------------ rigs (blocks, +z = front, y up)
def C(x0, y0, z0, x1, y1, z1, m): return (x0, y0, z0, x1, y1, z1, m)
def mirror(cubes): return [C(-c[3], c[1], c[2], -c[0], c[4], c[5], c[6]) for c in cubes]

def part(name, parent, pivot, cubes, glow=False, rest=(0, 0, 0)):
    return {"name": name, "parent": parent, "pivot": list(pivot), "cubes": cubes, "glow": glow, "rest": list(rest)}

def molten():
    P = []
    P.append(part("hip", None, (0, 2.3, 0), [
        C(-1.0, -0.28, -0.62, 1.0, 0.08, 0.62, "gold"),
        C(-0.45, -1.15, 0.5, 0.45, -0.25, 0.64, "plate"), C(-0.45, -1.15, -0.64, 0.45, -0.25, -0.5, "plate"),
        C(-0.12, -0.2, 0.6, 0.12, 0.02, 0.7, "lava")]))
    leg = [C(-0.38, -1.1, -0.4, 0.38, 0, 0.4, "plate"), C(-0.42, -1.32, -0.44, 0.42, -0.9, 0.52, "plate_crack"),
           C(-0.34, -2.02, -0.38, 0.34, -1.1, 0.4, "plate"), C(-0.44, -2.3, -0.46, 0.44, -1.9, 0.7, "plate"),
           C(-0.46, -1.2, 0.5, 0.46, -1.02, 0.56, "gold")]
    P.append(part("leg_l", None, (0.52, 2.3, 0), leg))
    P.append(part("leg_r", None, (-0.52, 2.3, 0), mirror(leg)))
    P.append(part("torso", None, (0, 2.3, 0), [
        C(-0.78, 0, -0.52, 0.78, 0.9, 0.52, "plate_crack"),
        C(-1.08, 0.8, -0.68, 1.08, 2.0, 0.72, "plate"),
        C(-1.0, 1.95, -0.62, 1.0, 2.12, 0.66, "gold"),
        C(-1.1, 0.78, -0.7, 1.1, 0.9, 0.74, "gold"),
        C(-0.72, 1.6, -0.95, -0.34, 2.55, -0.6, "plate"), C(0.34, 1.6, -0.95, 0.72, 2.55, -0.6, "plate"),
        C(-0.12, 1.0, -0.88, 0.12, 2.3, -0.66, "horn")]))
    P.append(part("core", "torso", (0, 3.75, 0.72), [C(-0.32, -0.3, -0.04, 0.32, 0.3, 0.08, "lava"),
        C(-0.68, 1.1, -1.62, -0.38, 1.22, -1.4, "lava"), C(0.38, 1.1, -1.62, 0.68, 1.22, -1.4, "lava")], glow=True))
    P.append(part("head", "torso", (0, 4.4, 0.05), [
        C(-0.55, 0, -0.55, 0.55, 1.0, 0.55, "plate"),
        C(-0.5, 0.05, 0.5, 0.5, 0.78, 0.64, "steel"),
        C(-0.42, -0.16, 0.08, 0.42, 0.1, 0.62, "plate_crack"),
        C(-0.5, 0.98, -0.5, 0.5, 1.12, 0.52, "gold"),
        C(-0.09, 1.1, 0.34, 0.09, 1.62, 0.5, "gold"), C(-0.4, 1.1, 0.26, -0.26, 1.42, 0.4, "gold"), C(0.26, 1.1, 0.26, 0.4, 1.42, 0.4, "gold"),
        C(-0.4, 1.1, -0.44, -0.26, 1.36, -0.3, "gold"), C(0.26, 1.1, -0.44, 0.4, 1.36, -0.3, "gold"),
        C(0.55, 0.5, -0.16, 0.96, 0.84, 0.2, "horn"), C(0.84, 0.74, -0.12, 1.12, 1.38, 0.16, "horn"), C(0.94, 1.3, -0.06, 1.1, 1.78, 0.1, "gold"),
        C(-0.96, 0.5, -0.16, -0.55, 0.84, 0.2, "horn"), C(-1.12, 0.74, -0.12, -0.84, 1.38, 0.16, "horn"), C(-1.1, 1.3, -0.06, -0.94, 1.78, 0.1, "gold")]))
    P.append(part("eyes", "head", (0, 4.92, 0.66), [C(-0.4, -0.06, -0.03, -0.1, 0.07, 0.04, "eye"), C(0.1, -0.06, -0.03, 0.4, 0.07, 0.04, "eye"),
        C(-0.1, 0.7, -0.14, 0.1, 0.9, -0.06, "lava")], glow=True))
    arm = [C(-0.55, -0.28, -0.62, 0.62, 0.46, 0.62, "plate"), C(-0.6, -0.36, -0.66, 0.66, -0.22, 0.66, "gold"),
           C(0.1, 0.44, -0.14, 0.38, 0.9, 0.14, "horn"), C(0.16, 0.86, -0.08, 0.32, 1.12, 0.08, "gold"),
           C(-0.3, -1.22, -0.3, 0.3, -0.26, 0.3, "plate_crack"),
           C(-0.37, -2.02, -0.37, 0.37, -1.16, 0.37, "plate"), C(-0.41, -1.32, -0.41, 0.41, -1.16, 0.41, "gold"),
           C(-0.33, -2.42, -0.33, 0.33, -1.98, 0.33, "steel")]
    P.append(part("arm_l", "torso", (1.4, 4.0, 0), arm))
    P.append(part("arm_r", "torso", (-1.4, 4.0, 0), mirror(arm)))
    P.append(part("cleaver", "arm_r", (-1.4, 1.8, 0), [
        C(-0.08, -0.08, -0.55, 0.08, 0.08, 0.6, "leather"), C(-0.1, -0.1, -0.7, 0.1, 0.1, -0.55, "gold"),
        C(-0.13, -0.32, 0.55, 0.13, 0.32, 0.7, "gold"),
        C(-0.06, -0.5, 0.7, 0.06, 0.42, 2.85, "steel"), C(-0.06, -0.3, 2.85, 0.06, 0.42, 3.0, "steel")], rest=(0.8, 0, 0)))
    P.append(part("blade_edge", "cleaver", (-1.4, 1.8, 0), [C(-0.07, -0.66, 0.74, 0.07, -0.5, 2.92, "edge"),
        C(-0.07, -0.02, 1.2, 0.07, 0.12, 2.5, "lava")], glow=True))
    return P

def frost():
    P = []
    P.append(part("robe", None, (0, 1.2, 0), [
        C(-0.98, -1.2, -0.82, 0.98, -0.4, 0.82, "robe"), C(-0.86, -0.42, -0.72, 0.86, 0.4, 0.72, "robe"),
        C(-0.76, 0.38, -0.62, 0.76, 1.12, 0.62, "robe"), C(-1.02, -1.2, -0.86, 1.02, -1.0, 0.86, "silver"),
        C(-0.3, -1.16, 0.7, 0.3, 1.1, 0.84, "silver"), C(-0.18, -1.0, 0.8, 0.18, 0.9, 0.88, "robe"),
        C(-0.9, -1.45, 0.5, -0.7, -1.2, 0.7, "ice"), C(0.7, -1.45, 0.5, 0.9, -1.2, 0.7, "ice"), C(-0.1, -1.5, 0.78, 0.1, -1.2, 0.9, "ice")]))
    P.append(part("torso", None, (0, 2.3, 0), [
        C(-0.86, 0, -0.56, 0.86, 1.6, 0.56, "robe"), C(-0.9, 0, -0.6, 0.9, 0.22, 0.6, "silver"),
        C(-1.06, 1.34, -0.72, 1.06, 1.78, 0.72, "fur"),
        C(-0.98, -2.12, -0.78, 0.98, 1.4, -0.6, "robe"), C(-1.0, -2.3, -0.8, 1.0, -2.1, -0.58, "silver")]))
    P.append(part("gem", "torso", (0, 3.15, 0.6), [C(-0.17, -0.17, -0.04, 0.17, 0.17, 0.08, "crystal")], glow=True))
    P.append(part("head", "torso", (0, 4.05, 0.05), [
        C(-0.48, 0, -0.46, 0.48, 0.96, 0.5, "face"),
        C(-0.5, 0.6, -0.5, 0.5, 1.0, -0.2, "fur"),
        C(-0.42, -0.62, 0.28, 0.42, 0.12, 0.56, "ice"), C(-0.27, -1.02, 0.32, 0.27, -0.6, 0.54, "ice"),
        C(-0.12, -1.34, 0.36, 0.12, -1.0, 0.5, "ice_dark"),
        C(-0.56, 0.86, -0.52, 0.56, 1.06, 0.56, "silver"),
        C(-0.1, 1.0, 0.38, 0.1, 1.95, 0.54, "ice"), C(-0.38, 1.0, 0.32, -0.22, 1.62, 0.48, "ice"), C(0.22, 1.0, 0.32, 0.38, 1.62, 0.48, "ice"),
        C(-0.54, 1.0, -0.12, -0.4, 1.5, 0.04, "ice_dark"), C(0.4, 1.0, -0.12, 0.54, 1.5, 0.04, "ice_dark"),
        C(-0.08, 1.0, -0.54, 0.08, 1.7, -0.4, "ice"), C(-0.34, 1.0, -0.5, -0.2, 1.4, -0.36, "ice_dark"), C(0.2, 1.0, -0.5, 0.34, 1.4, -0.36, "ice_dark")]))
    P.append(part("eyes", "head", (0, 4.56, 0.52), [C(-0.34, -0.06, -0.03, -0.1, 0.06, 0.04, "eye_cyan"), C(0.1, -0.06, -0.03, 0.34, 0.06, 0.04, "eye_cyan"),
        C(-0.08, 0.54, 0.02, 0.08, 0.72, 0.08, "crystal")], glow=True))
    arm = [C(-0.42, -0.22, -0.48, 0.48, 0.32, 0.48, "fur"), C(-0.32, -1.5, -0.32, 0.32, -0.16, 0.32, "robe"),
           C(-0.38, -1.66, -0.38, 0.38, -1.4, 0.38, "silver"), C(-0.22, -1.98, -0.22, 0.22, -1.62, 0.22, "face"),
           C(-0.34, -1.2, -0.36, 0.34, -1.08, 0.36, "silver")]
    P.append(part("arm_l", "torso", (1.06, 3.72, 0), arm))
    P.append(part("arm_r", "torso", (-1.06, 3.72, 0), mirror(arm)))
    P.append(part("staff", "arm_r", (-1.06, 1.9, 0.0), [
        C(-0.08, -1.85, -0.08, 0.08, 2.55, 0.08, "wood"), C(-0.13, 2.25, -0.13, 0.13, 2.42, 0.13, "silver"),
        C(-0.12, -0.12, -0.12, 0.12, 0.12, 0.12, "silver"), C(-0.11, -1.95, -0.11, 0.11, -1.8, 0.11, "silver"),
        C(-0.3, 2.4, -0.05, -0.18, 2.95, 0.05, "ice"), C(0.18, 2.4, -0.05, 0.3, 2.95, 0.05, "ice"),
        C(-0.05, 2.4, -0.3, 0.05, 2.95, -0.18, "ice"), C(-0.05, 2.4, 0.18, 0.05, 2.95, 0.3, "ice")]))
    P.append(part("staff_gem", "staff", (-1.06, 1.9 + 2.75, 0.0), [C(-0.2, -0.28, -0.2, 0.2, 0.3, 0.2, "crystal"), C(-0.1, 0.28, -0.1, 0.1, 0.45, 0.1, "crystal")], glow=True))
    for i in range(3):
        P.append(part(f"shard{i}", None, (0, 4.4, 0), [C(1.5, -0.25, -0.1, 1.74, 0.35, 0.14, "ice_dark"), C(1.55, 0.35, -0.05, 1.69, 0.55, 0.09, "ice"),
            C(1.55, -0.45, -0.05, 1.69, -0.25, 0.09, "ice")], glow=True))
    return P

def void():
    P = []
    leg = [C(-0.3, -1.2, -0.32, 0.3, 0, 0.32, "void_plate"), C(-0.34, -1.4, -0.36, 0.34, -1.1, 0.4, "purpur"),
           C(-0.26, -2.3, -0.28, 0.26, -1.3, 0.3, "void_plate"), C(-0.32, -2.5, -0.34, 0.32, -2.2, 0.55, "void_plate")]
    P.append(part("leg_l", None, (0.42, 2.5, 0), leg))
    P.append(part("leg_r", None, (-0.42, 2.5, 0), mirror(leg)))
    P.append(part("hip", None, (0, 2.5, 0), [C(-0.78, -0.3, -0.5, 0.78, 0.1, 0.5, "purpur"),
        C(-0.5, -1.4, 0.4, 0.5, -0.2, 0.52, "void_plate"), C(-0.5, -1.6, -0.52, 0.5, -0.2, -0.4, "void_plate")]))
    P.append(part("torso", None, (0, 2.5, 0), [
        C(-0.62, 0, -0.42, 0.62, 1.0, 0.42, "void_plate"),
        C(-0.95, 0.9, -0.55, 0.95, 2.1, 0.58, "void_plate"),
        C(-0.7, 1.05, 0.5, 0.7, 1.95, 0.64, "purpur"),
        C(-1.0, 2.0, -0.6, 1.0, 2.2, 0.62, "purpur"),
        C(-0.92, -2.3, -0.72, 0.92, 2.0, -0.56, "void_plate"), C(-0.96, -2.45, -0.74, 0.96, -2.25, -0.54, "purpur")]))
    P.append(part("core", "torso", (0, 4.0, 0.64), [C(-0.22, -0.3, -0.04, 0.22, 0.3, 0.1, "void_glow"), C(-0.1, -0.5, -0.02, 0.1, 0.5, 0.06, "void_glow")], glow=True))
    P.append(part("head", "torso", (0, 4.7, 0.02), [
        C(-0.5, 0, -0.5, 0.5, 1.0, 0.5, "void_plate"),
        C(-0.58, 0.55, -0.58, 0.58, 1.2, 0.4, "void_plate"),
        C(-0.44, 0.05, 0.48, 0.44, 0.5, 0.58, "purpur"),
        C(-0.5, 1.15, -0.5, 0.5, 1.3, 0.5, "purpur"),
        C(-0.07, 1.3, 0.3, 0.07, 2.2, 0.44, "rod"), C(-0.38, 1.3, 0.22, -0.26, 1.9, 0.34, "rod"), C(0.26, 1.3, 0.22, 0.38, 1.9, 0.34, "rod"),
        C(-0.5, 1.3, -0.12, -0.38, 1.75, 0.0, "rod"), C(0.38, 1.3, -0.12, 0.5, 1.75, 0.0, "rod"),
        C(-0.07, 1.3, -0.5, 0.07, 1.85, -0.38, "rod")]))
    P.append(part("eyes", "head", (0, 5.15, 0.56), [C(-0.36, -0.06, -0.03, -0.12, 0.07, 0.05, "eye_void"), C(0.12, -0.06, -0.03, 0.36, 0.07, 0.05, "eye_void"),
        C(-0.07, 0.86, -0.18, 0.07, 1.06, -0.1, "void_glow")], glow=True))
    arm = [C(-0.48, -0.24, -0.55, 0.56, 0.42, 0.55, "purpur"), C(0.06, 0.4, -0.1, 0.24, 1.0, 0.1, "rod"),
           C(-0.24, -1.4, -0.24, 0.24, -0.2, 0.24, "void_plate"), C(-0.3, -1.55, -0.3, 0.3, -1.35, 0.3, "purpur"),
           C(-0.22, -2.45, -0.22, 0.22, -1.5, 0.22, "void_plate"), C(-0.26, -2.75, -0.26, 0.26, -2.4, 0.26, "endstone")]
    P.append(part("arm_l", "torso", (1.25, 4.35, 0), arm))
    P.append(part("arm_r", "torso", (-1.25, 4.35, 0), mirror(arm)))
    P.append(part("scythe", "arm_r", (-1.25, 1.75, 0.0), [
        C(-0.07, -1.9, -0.07, 0.07, 2.7, 0.07, "purpur"), C(-0.11, 2.6, -0.11, 0.11, 2.85, 0.11, "endstone"),
        C(-0.1, -2.0, -0.1, 0.1, -1.85, 0.1, "endstone"),
        C(-0.05, 2.35, 0.05, 0.05, 2.85, 1.6, "void_plate"), C(-0.05, 1.95, 1.3, 0.05, 2.5, 2.1, "void_plate"),
        C(-0.05, 1.55, 1.85, 0.05, 2.0, 2.4, "void_plate")]))
    P.append(part("blade_edge", "scythe", (-1.25, 1.75, 0.0), [C(-0.06, 2.25, 0.4, 0.06, 2.38, 1.55, "void_glow"),
        C(-0.06, 1.85, 1.55, 0.06, 2.0, 2.15, "void_glow"), C(-0.06, 1.45, 2.1, 0.06, 1.6, 2.45, "void_glow")], glow=True))
    for i in range(3):
        P.append(part(f"orb{i}", None, (0, 4.9, 0), [C(1.45, -0.18, -0.18, 1.81, 0.18, 0.18, "void_glow"), C(1.53, -0.3, -0.1, 1.73, 0.3, 0.1, "void_plate"),
            C(1.53, -0.1, -0.3, 1.73, 0.1, 0.3, "void_plate")], glow=True))
    return P

RIGS = {"molten": molten(), "frost": frost(), "void": void()}

def rel_cubes(p):
    return p["cubes"]  # cubes are already relative to the part pivot

# ------------------------------------------------------------------ item models
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
def element(c):
    fr = [8 + c[0] * 8, 8 + c[1] * 8, 8 + c[2] * 8]
    to = [8 + c[3] * 8, 8 + c[4] * 8, 8 + c[5] * 8]
    for v in fr + to:
        assert -16 <= v <= 32, (c, v)
    size = [to[i] - fr[i] for i in range(3)]
    faces = {}
    for f, (a, b) in FACES.items():
        u, v = min(16, size[a]), min(16, size[b])
        faces[f] = {"uv": [0, 0, round(u, 3), round(v, 3)], "texture": "#" + c[6]}
    return {"from": [round(x, 4) for x in fr], "to": [round(x, 4) for x in to], "faces": faces}

os.makedirs(os.path.join(res, "bossmodels"), exist_ok=True)
for boss, parts in RIGS.items():
    exp = []
    for p in parts:
        mats = sorted({c[6] for c in p["cubes"]})
        model = {"textures": {**{m: f"chickensmp:boss/{m}" for m in mats}, "particle": f"chickensmp:boss/{mats[0]}"},
                 "elements": [element(c) for c in p["cubes"]]}
        mid = f"{boss}_{p['name']}"
        save(f"models/boss/{mid}.json", model)
        save(f"items/boss/{mid}.json", {"model": {"type": "minecraft:model", "model": f"chickensmp:boss/{mid}"}})
        exp.append({"name": p["name"], "parent": p["parent"], "pivot": p["pivot"], "glow": p["glow"], "rest": p["rest"], "item": f"chickensmp:boss/{mid}",
                    "cubes": [{"from": list(c[:3]), "to": list(c[3:6]), "block": "minecraft:" + FALLBACK[c[6]]} for c in p["cubes"]]})
    json.dump({"parts": exp}, open(os.path.join(res, "bossmodels", boss + ".json"), "w"), indent=1)

# ------------------------------------------------------------------ elite looks (worn on the head / held)
# head slot: model (8,8,8) = head centre, head spans about 1.6..14.4
def hb(x0, y0, z0, x1, y1, z1, m):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {f: {"uv": [0, 0, min(16, abs([x1 - x0, x1 - x0, z1 - z0, z1 - z0, x1 - x0, x1 - x0][i])), min(16, abs([y1 - y0, y1 - y0, y1 - y0, y1 - y0, z1 - z0, z1 - z0][i]))], "texture": "#" + m}
            for i, f in enumerate(["north", "south", "east", "west", "up", "down"])}}
helms = {
    "elite_magma_helm": ["plate", "gold", "horn", "lava", "eye"], "elite_frost_hood": ["robe", "fur", "ice", "ice_dark", "eye_cyan", "silver"]}
magma = [hb(1.2, 1.2, 1.2, 14.8, 15.2, 14.8, "plate"), hb(1.0, 6, 14.6, 15.0, 7.4, 15.2, "gold"), hb(3, 8.2, 14.7, 7, 9.4, 15.1, "eye"), hb(9, 8.2, 14.7, 13, 9.4, 15.1, "eye"),
         hb(1.0, 15, 1.0, 15.0, 16.4, 15.0, "gold"), hb(7, 16.2, 2, 9, 21, 14, "lava"),
         hb(-2.5, 10, 6, 1.4, 13, 10, "horn"), hb(-4.5, 12, 6.5, -1.5, 19, 9.5, "horn"), hb(-4.2, 18.5, 7, -2.4, 23, 9, "gold"),
         hb(14.6, 10, 6, 18.5, 13, 10, "horn"), hb(17.5, 12, 6.5, 20.5, 19, 9.5, "horn"), hb(18.4, 18.5, 7, 20.2, 23, 9, "gold")]
hood = [hb(1.1, 1.0, 0.6, 14.9, 15.6, 14.6, "robe"), hb(0.6, 0.6, 13.8, 15.4, 3.0, 15.4, "fur"), hb(0.6, 13.6, 13.8, 15.4, 16.2, 15.4, "fur"),
        hb(0.6, 3.0, 13.8, 2.6, 13.6, 15.4, "fur"), hb(13.4, 3.0, 13.8, 15.4, 13.6, 15.4, "fur"),
        hb(3.6, 7.6, 14.8, 6.6, 8.8, 15.3, "eye_cyan"), hb(9.4, 7.6, 14.8, 12.4, 8.8, 15.3, "eye_cyan"),
        hb(7, 15.6, 6, 9, 24, 8, "ice"), hb(3, 15.6, 7, 5, 21, 9, "ice_dark"), hb(11, 15.6, 7, 13, 21, 9, "ice_dark"), hb(7, 15.6, 11, 9, 20, 13, "ice")]
voidhelm = [hb(1.1, 1.0, 1.0, 14.9, 15.4, 14.9, "void_plate"), hb(1.0, 6.5, 14.7, 15.0, 7.6, 15.3, "purpur"),
            hb(3.4, 8.2, 14.8, 6.8, 9.3, 15.3, "eye_void"), hb(9.2, 8.2, 14.8, 12.6, 9.3, 15.3, "eye_void"),
            hb(1.0, 15.2, 1.0, 15.0, 16.4, 15.0, "purpur"), hb(7.2, 16.2, 7.2, 8.8, 25, 8.8, "rod"),
            hb(3, 16.2, 7.3, 4.4, 22, 8.7, "rod"), hb(11.6, 16.2, 7.3, 13, 22, 8.7, "rod")]
for mid, els in (("elite_magma_helm", magma), ("elite_frost_hood", hood), ("elite_void_helm", voidhelm)):
    mats = sorted({f["texture"][1:] for e in els for f in e["faces"].values()})
    save(f"models/item/{mid}.json", {"textures": {**{m: f"chickensmp:boss/{m}" for m in mats}, "particle": f"chickensmp:boss/{mats[0]}"}, "elements": els,
                                     "display": {"head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}})
    save(f"items/{mid}.json", {"model": {"type": "minecraft:model", "model": f"chickensmp:item/{mid}"}})

def sprite(kind):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if kind == "axe":
        for i in range(24):  # handle diagonal bottom-left -> top-right
            x, y = 4 + i, 27 - i
            d.rectangle([x, y, x + 1, y + 1], fill=(70, 42, 24) if i % 4 else (120, 80, 40))
        d.polygon([(17, 3), (29, 8), (30, 18), (23, 15), (19, 11)], fill=(40, 34, 38), outline=(16, 12, 14))
        d.line([(29, 8), (30, 18)], fill=(255, 150, 30), width=2)
        d.line([(28, 10), (28, 16)], fill=(255, 230, 120), width=1)
        d.polygon([(14, 10), (17, 7), (20, 12), (17, 14)], fill=(214, 160, 50))
    elif kind == "scythe":
        for i in range(26):
            x, y = 3 + i, 28 - i
            d.rectangle([x, y, x + 1, y + 1], fill=(160, 110, 165) if i % 3 else (220, 180, 225))
        d.polygon([(24, 6), (30, 2), (20, 1), (10, 3), (6, 8), (14, 5), (22, 5)], fill=(30, 18, 46), outline=(8, 4, 14))
        d.line([(8, 7), (14, 4), (22, 3), (29, 2)], fill=(230, 110, 255), width=1)
    else:
        for i in range(26):
            x, y = 3 + i, 28 - i
            d.rectangle([x, y, x + 1, y + 1], fill=(150, 165, 190) if i % 3 else (230, 238, 250))
        d.polygon([(22, 9), (30, 1), (27, 11)], fill=(150, 210, 255), outline=(60, 120, 200))
        d.polygon([(22, 9), (30, 1), (24, 4)], fill=(235, 250, 255))
        d.rectangle([19, 11, 23, 13], fill=(220, 232, 248))
    return im
for mid, kind in (("elite_ember_axe", "axe"), ("elite_ice_spear", "spear"), ("elite_void_scythe", "scythe")):
    save(f"textures/item/{mid}.png", sprite(kind))
    save(f"models/item/{mid}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"chickensmp:item/{mid}"},
                                     "display": {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [1.1, 1.1, 0.55]}}})
    save(f"items/{mid}.json", {"model": {"type": "minecraft:model", "model": f"chickensmp:item/{mid}"}})
print("models ok:", {b: len(p) for b, p in RIGS.items()})

# ------------------------------------------------------------------ preview (painter, textured faces)
if prev:
    import cv2
    os.makedirs(prev, exist_ok=True)
    def rot(axis, a):
        c, s = math.cos(a), math.sin(a)
        if axis == "x": return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]])
        if axis == "y": return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]])
        return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]])
    def tr(x, y, z): m = np.eye(4); m[:3, 3] = (x, y, z); return m
    def render(parts, pose, name, yaw=0.5, pitch=0.25, fall=False):
        by = {p["name"]: p for p in parts}
        mats = {}
        def M(p):
            if p["name"] in mats: return mats[p["name"]]
            par = by[p["parent"]] if p["parent"] else None
            base = M(par) if par else np.eye(4)
            ppiv = np.array(par["pivot"]) if par else np.zeros(3)
            rel = np.array(p["pivot"]) - ppiv
            r = rot("x", p["rest"][0]) @ rot("y", p["rest"][1]) @ rot("z", p["rest"][2])
            for ax, a in pose.get(p["name"], []): r = r @ rot(ax, a)
            mats[p["name"]] = base @ tr(*rel) @ r
            return mats[p["name"]]
        S = 90; W, H = 900, 820
        cam = rot("x", pitch) @ rot("y", yaw)
        polys = []
        for p in parts:
            m = cam @ M(p)
            for c in p["cubes"]:
                x0, y0, z0, x1, y1, z1, mat = c
                v = np.array([[x, y, z, 1] for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]) @ m.T
                fs = {"north": (0, 2, 6, 4), "south": (5, 7, 3, 1), "east": (4, 6, 7, 5), "west": (1, 3, 2, 0), "up": (2, 3, 7, 6), "down": (0, 4, 5, 1)}
                shade = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}
                for f, idx in fs.items():
                    q = v[list(idx)]
                    n = np.cross(q[1, :3] - q[0, :3], q[2, :3] - q[0, :3])
                    if n[2] >= 0: continue  # facing away (camera looks down -z ... front = +z towards viewer)
                    polys.append((q[:, 2].mean(), q, mat, shade[f] if not p["glow"] else 1.15))
        polys.sort(key=lambda t: t[0])
        canvas = np.full((H, W, 3), (34, 30, 38), np.uint8)
        for _, q, mat, sh in polys:
            tex = np.clip(T[mat] * sh, 0, 255).astype(np.uint8)[..., ::-1].copy()
            dst = np.float32([[W / 2 + p[0] * S, H - 60 - p[1] * S] for p in q])
            src = np.float32([[0, 31], [0, 0], [31, 0], [31, 31]])
            h = cv2.getPerspectiveTransform(src, dst)
            warped = cv2.warpPerspective(tex, h, (W, H), flags=cv2.INTER_NEAREST)
            mask = np.zeros((H, W), np.uint8); cv2.fillConvexPoly(mask, dst.astype(np.int32), 255)
            canvas[mask > 0] = warped[mask > 0]
        cv2.imwrite(os.path.join(prev, name + ".png"), canvas)
    for b, parts in RIGS.items():
        if len(sys.argv) > 4 and b != sys.argv[4]: continue
        render(parts, {}, f"{b}_idle")
        render(parts, {}, f"{b}_front", yaw=0.0, pitch=0.08)
        render(parts, {}, f"{b}_back", yaw=math.pi + 0.4, pitch=0.2)
        render(parts, {"arm_r": [("x", -2.4)], "arm_l": [("x", -0.6)], "leg_l": [("x", 0.5)], "leg_r": [("x", -0.5)], "head": [("y", 0.4)]}, f"{b}_attack", yaw=0.9)
