"""Custom boss looks for the dungeon GUI pack (namespace chickensmp):
armour (equipment assets, 128x64 = 2x vanilla), 3D crowns (item models worn on the head) and
32x32 weapon sprites. Writes into <pack_dir>/assets/chickensmp/...
usage: python3 boss_textures.py <pack_dir> <vanilla client jar>"""
import sys, os, json, zipfile, io
import numpy as np
from PIL import Image, ImageDraw

out, jar = sys.argv[1], sys.argv[2]
A = os.path.join(out, "assets/chickensmp")
def save(path, data):
    p = os.path.join(A, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    if isinstance(data, Image.Image): data.save(p)
    else: open(p, "w").write(json.dumps(data, indent=1))
z = zipfile.ZipFile(jar)
def vimg(p): return Image.open(io.BytesIO(z.read(p))).convert("RGBA")
rng = np.random.default_rng(5)

def noise(h, w, scale, seed):
    r = np.random.default_rng(seed)
    gh, gw = h // scale + 2, w // scale + 2
    g = r.random((gh, gw))
    ys, xs = np.mgrid[0:h, 0:w] / scale
    y0, x0 = ys.astype(int), xs.astype(int); fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a = g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx
    b = g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx
    return a * (1 - fy) + b * fy

def voronoi_edge(h, w, n, seed):
    r = np.random.default_rng(seed)
    pts = r.random((n, 2)) * [h, w]
    ys, xs = np.mgrid[0:h, 0:w]
    d = np.sqrt((ys[..., None] - pts[:, 0]) ** 2 + (xs[..., None] - pts[:, 1]) ** 2)
    d.sort(axis=-1)
    return d[..., 1] - d[..., 0]  # small near cell borders

def lerp(c1, c2, t):
    t = np.clip(t, 0, 1)[..., None]
    return np.array(c1, float) * (1 - t) + np.array(c2, float) * t

def armour(layer, style):
    van = vimg(f"assets/minecraft/textures/entity/equipment/{layer}/netherite.png").resize((128, 64), Image.NEAREST)
    m = np.array(van)[..., 3] > 0
    h, w = m.shape
    # distance from the region border (inside), for bevel + trim
    from scipy import ndimage
    dist = ndimage.distance_transform_edt(m)
    n1 = noise(h, w, 6, 1 if style == "molten" else 11)
    n2 = noise(h, w, 2, 2 if style == "molten" else 12)
    edge = voronoi_edge(h, w, 70, 3 if style == "molten" else 13)
    if style == "molten":
        base = lerp((24, 18, 22), (52, 40, 44), n1 * 0.8 + n2 * 0.3)
        crack = (edge < 1.3) & (dist > 2.5)
        glow = np.clip(1 - edge / 1.3, 0, 1)
        lava = lerp((200, 40, 10), (255, 190, 40), glow * (0.6 + 0.4 * n2))
        img = np.where(crack[..., None], lava, base)
        halo = (edge < 2.6) & ~crack & (dist > 2.5)
        img = np.where(halo[..., None], lerp(img, (150, 50, 20), 0.35 + 0.0 * n1), img)
        trim = (dist > 0.9) & (dist <= 2.0)
        img = np.where(trim[..., None], lerp((150, 105, 30), (250, 200, 80), n2), img)
        rim = dist <= 0.9
        img = np.where(rim[..., None], lerp((10, 8, 10), (30, 22, 26), n2), img)
    elif style == "void":
        base = lerp((12, 6, 22), (40, 22, 62), n1 * 0.8 + n2 * 0.3)
        crack = (edge < 1.2) & (dist > 2.5)
        glow = np.clip(1 - edge / 1.2, 0, 1)
        img = np.where(crack[..., None], lerp((150, 30, 220), (250, 150, 255), glow * (0.6 + 0.4 * n2)), base)
        star = (n2 > 0.95) & (dist > 2)
        img = np.where(star[..., None], np.array([230, 210, 255.]), img)
        trim = (dist > 0.9) & (dist <= 2.0)
        img = np.where(trim[..., None], lerp((140, 96, 140), (205, 160, 205), n2), img)
        rim = dist <= 0.9
        img = np.where(rim[..., None], lerp((6, 3, 10), (24, 14, 34), n2), img)
    else:
        base = lerp((120, 175, 225), (205, 238, 255), n1 * 0.85 + n2 * 0.25)
        facet = edge < 1.1
        img = np.where(facet[..., None], lerp((235, 250, 255), (255, 255, 255), n2), base)
        shade = (edge > 1.1) & (edge < 2.4)
        img = np.where(shade[..., None], lerp(img, (70, 120, 190), 0.35), img)
        sparkle = (n2 > 0.93) & (dist > 2)
        img = np.where(sparkle[..., None], np.array([255, 255, 255.]), img)
        trim = (dist > 0.9) & (dist <= 2.0)
        img = np.where(trim[..., None], lerp((150, 165, 185), (230, 238, 250), n2), img)
        rim = dist <= 0.9
        img = np.where(rim[..., None], lerp((30, 60, 110), (60, 95, 150), n2), img)
    # bevel: lighter towards the top-left of every region
    gy, gx = np.gradient(dist)
    bev = np.clip((-gy - gx) * 0.25, -0.3, 0.3)
    img = np.clip(img * (1 + bev[..., None] * (dist[..., None] < 4)), 0, 255)
    rgba = np.zeros((h, w, 4), np.uint8)
    rgba[..., :3] = img.astype(np.uint8); rgba[..., 3] = np.where(m, 255, 0)
    im = Image.fromarray(rgba)
    if layer == "humanoid":
        d = ImageDraw.Draw(im)
        cx, cy = 48, 50  # body front (vanilla 20..28 x 20..32, doubled)
        if style == "void":
            d.ellipse([cx - 5, cy - 5, cx + 5, cy + 5], outline=(230, 120, 255, 255))
            d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=(250, 200, 255, 255))
        elif style == "molten":
            d.polygon([(cx, cy - 7), (cx + 4, cy), (cx, cy + 7), (cx - 4, cy)], fill=(255, 160, 30, 255), outline=(120, 40, 10, 255))
            d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=(255, 240, 150, 255))
        else:
            for a in range(0, 180, 30):
                v = np.array([np.cos(np.radians(a)), np.sin(np.radians(a))]) * 7
                d.line([(cx - v[0], cy - v[1]), (cx + v[0], cy + v[1])], fill=(255, 255, 255, 255), width=1)
            d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=(150, 220, 255, 255))
    return im

for style in ("molten", "frost", "void"):
    save(f"textures/entity/equipment/humanoid/{style}.png", armour("humanoid", style))
    save(f"textures/entity/equipment/humanoid_leggings/{style}.png", armour("humanoid_leggings", style))
    save(f"equipment/{style}.json", {"layers": {"humanoid": [{"texture": f"chickensmp:{style}"}],
                                                "humanoid_leggings": [{"texture": f"chickensmp:{style}"}]}})

# ---------------- crowns (3D, worn on the head; head = 1.6..14.4 in model units) ----------------
def box(fr, to, tex, rot=None):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot: e["rotation"] = rot
    return e
def crown(style):
    els = []
    if style == "molten":
        band, spike, gem, tip = "#band", "#spike", "#gem", "#tip"
        tex = {"band": "minecraft:block/polished_blackstone_bricks", "spike": "minecraft:block/blackstone", "gem": "minecraft:block/magma",
               "tip": "minecraft:block/gold_block", "particle": "minecraft:block/blackstone"}
    else:
        band, spike, gem, tip = "#band", "#spike", "#gem", "#tip"
        tex = {"band": "minecraft:block/packed_ice", "spike": "minecraft:block/blue_ice", "gem": "minecraft:block/diamond_block",
               "tip": "minecraft:block/snow", "particle": "minecraft:block/packed_ice"}
    lo, hi, y0, y1 = 0.8, 15.2, 13.0, 16.4
    els += [box([lo, y0, lo], [hi, y1, lo + 1.2], band), box([lo, y0, hi - 1.2], [hi, y1, hi], band),
            box([lo, y0, lo + 1.2], [lo + 1.2, y1, hi - 1.2], band), box([hi - 1.2, y0, lo + 1.2], [hi, y1, hi - 1.2], band)]
    # spikes on the band: tall in front, smaller round the back
    spots = [(8, lo, 7.5), (3.5, lo, 4.5), (12.5, lo, 4.5), (lo, 8, 4.0), (hi, 8, 4.0), (8, hi, 4.5), (3.5, hi, 3.0), (12.5, hi, 3.0)]
    if style == "frost":
        spots = [(8, lo, 9.5), (4.5, lo, 6.0), (11.5, lo, 6.0), (lo, 5, 5.0), (lo, 11, 5.0), (hi, 5, 5.0), (hi, 11, 5.0), (8, hi, 6.5), (4.5, hi, 4.0), (11.5, hi, 4.0)]
    for (x, zz, hgt) in spots:
        hgt *= 1.25
        wdt = 2.0 if style == "molten" else 1.6
        yb = y1
        for frac, wf in ((0.45, 1.0), (0.35, 0.65), (0.2, 0.35)):
            ww = wdt * wf; hh = hgt * frac
            x0 = min(max(x - ww / 2, lo), hi - ww); z0 = min(max(zz - ww / 2, lo), hi - ww)
            els.append(box([x0, yb, z0], [x0 + ww, yb + hh, z0 + ww], spike if wf > 0.4 else tip))
            yb += hh
    # gem in the front
    els.append(box([6.8, y0 + 0.6, lo - 0.6], [9.2, y1 - 0.4, lo + 0.2], gem))
    return {"textures": tex, "elements": els, "display": {
        "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "gui": {"rotation": [30, 225, 0], "scale": [0.6, 0.6, 0.6]},
        "ground": {"translation": [0, 3, 0], "scale": [0.3, 0.3, 0.3]},
        "fixed": {"scale": [0.6, 0.6, 0.6]}}}
for style in ("molten", "frost"):
    save(f"models/item/{style}_crown.json", crown(style))
    save(f"items/{style}_crown.json", {"model": {"type": "minecraft:model", "model": f"chickensmp:item/{style}_crown"}})

# ---------------- weapons (32x32 sprites, held like a sword) ----------------
def sprite(style):
    S = 32
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if style == "molten":
        # great cleaver: dark blade with a glowing core, gold guard, wrapped grip (diagonal like vanilla swords)
        blade = [(13, 18), (27, 4), (30, 2), (29, 6), (15, 20)]
        d.polygon([(11, 17), (24, 3), (31, 1), (30, 8), (16, 22)], fill=(40, 30, 34, 255), outline=(12, 8, 10, 255))
        d.line([(15, 18), (28, 4)], fill=(255, 120, 20, 255), width=2)
        d.line([(16, 18), (28, 5)], fill=(255, 220, 90, 255), width=1)
        d.line([(9, 15), (17, 23)], fill=(200, 150, 40, 255), width=3)
        d.line([(9, 15), (17, 23)], fill=(250, 210, 90, 255), width=1)
        d.line([(3, 29), (12, 20)], fill=(60, 35, 25, 255), width=3)
        for i in range(4, 12, 2): d.point((i, 32 - i - 4), fill=(150, 90, 50, 255))
        d.ellipse([1, 27, 5, 31], fill=(255, 140, 30, 255), outline=(90, 30, 10, 255))
    else:
        # ice staff with a big crystal
        d.line([(3, 29), (21, 11)], fill=(150, 170, 190, 255), width=3)
        d.line([(3, 29), (21, 11)], fill=(220, 235, 250, 255), width=1)
        for t in range(6, 20, 4): d.line([(t - 1, 32 - t - 2), (t + 1, 32 - t)], fill=(100, 150, 210, 255), width=1)
        d.polygon([(19, 15), (24, 6), (31, 0), (29, 8), (22, 17)], fill=(140, 210, 255, 255), outline=(60, 120, 200, 255))
        d.polygon([(21, 14), (25, 7), (30, 1), (26, 9)], fill=(230, 250, 255, 255))
        d.line([(17, 13), (23, 19)], fill=(200, 225, 245, 255), width=2)
        for (x, y) in [(17, 9), (25, 15), (30, 11), (20, 3)]: d.point((x, y), fill=(255, 255, 255, 255))
    return im
for style, name in (("molten", "molten_cleaver"), ("frost", "frost_staff")):
    save(f"textures/item/{name}.png", sprite(style))
    save(f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"chickensmp:item/{name}"},
                                      "display": {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 6, 0.5], "scale": [1.3, 1.3, 1.3]}}})
    save(f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"chickensmp:item/{name}"}})
print("boss assets written to", A)
