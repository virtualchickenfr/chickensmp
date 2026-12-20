"""Block-Tabelle für den Renderer: Farbe, Muster, Box, Leuchtkraft, Lichtfarbe."""

C = {  # base color, pattern, secondary color
 "stone": ((125,125,125),0), "andesite": ((136,136,137),0), "tuff": ((108,109,102),0), "deepslate": ((80,80,84),0),
 "cobbled_deepslate": ((77,77,80),6), "calcite": ((223,224,220),0), "cobblestone": ((128,127,128),6), "mossy_cobblestone": ((105,118,88),6),
 "gravel": ((131,127,126),6), "coarse_dirt": ((119,85,59),0), "rooted_dirt": ((144,104,77),0), "clay": ((160,166,179),0),
 "moss_block": ((89,112,44),0), "moss_carpet": ((89,112,44),0), "short_grass": ((96,150,52),0), "azalea": ((96,124,48),0),
 "flowering_azalea": ((120,118,80),5,(200,110,190)), "brown_mushroom": ((153,116,92),0), "red_mushroom": ((217,75,68),0),
 "mushroom_stem": ((203,196,185),0), "brown_mushroom_block": ((149,111,81),0), "red_mushroom_block": ((200,46,45),5,(235,225,215)),
 "lava": ((214,98,22),0), "magma_block": ((142,63,31),5,(230,120,30)), "basalt": ((80,81,86),0), "polished_basalt": ((98,98,100),3),
 "blackstone": ((42,36,41),0), "obsidian": ((15,10,24),0), "crying_obsidian": ((32,10,60),5,(150,60,230)),
 "dripstone_block": ((134,107,92),0), "pointed_dripstone": ((134,107,92),0), "amethyst_block": ((133,97,191),0),
 "budding_amethyst": ((132,96,186),5,(190,150,240)), "amethyst_cluster": ((163,126,207),0), "large_amethyst_bud": ((163,126,207),0),
 "medium_amethyst_bud": ((163,126,207),0), "small_amethyst_bud": ((163,126,207),0), "smooth_basalt": ((72,72,78),0),
 "stone_bricks": ((122,121,122),1), "mossy_stone_bricks": ((112,121,98),1), "cracked_stone_bricks": ((118,117,118),1),
 "polished_blackstone": ((53,48,56),3), "polished_blackstone_bricks": ((48,42,49),1), "chiseled_polished_blackstone": ((53,48,56),4),
 "deepslate_bricks": ((70,70,71),1), "cracked_deepslate_bricks": ((64,64,65),1), "deepslate_tiles": ((54,54,55),2),
 "cracked_deepslate_tiles": ((52,52,52),2), "polished_deepslate": ((72,72,73),3), "chiseled_deepslate": ((54,54,54),4),
 "coal_ore": ((125,125,125),5,(35,35,35)), "iron_ore": ((125,125,125),5,(216,175,147)), "copper_ore": ((125,125,125),5,(200,110,70)),
 "deepslate_coal_ore": ((80,80,84),5,(35,35,35)), "deepslate_iron_ore": ((80,80,84),5,(216,175,147)), "deepslate_copper_ore": ((80,80,84),5,(200,110,70)),
 "deepslate_redstone_ore": ((80,80,84),5,(200,20,20)), "deepslate_gold_ore": ((80,80,84),5,(250,220,60)), "deepslate_lapis_ore": ((80,80,84),5,(40,70,180)),
 "deepslate_diamond_ore": ((80,80,84),5,(100,230,220)),
 "chain": ((60,64,75),0), "lantern": ((230,170,90),0), "soul_lantern": ((90,190,210),0), "soul_campfire": ((70,170,200),5,(60,40,30)),
 "iron_bars": ((120,120,120),0), "chest": ((160,110,40),0), "glow_lichen": ((95,120,105),5,(170,215,185)), "cave_vines": ((230,150,50),0),
 "cave_vines_plant": ((70,110,40),0), "cobweb": ((225,225,225),0),
 "azalea_leaves": ((90,118,44),0), "flowering_azalea_leaves": ((92,116,48),5,(205,120,200)), "spore_blossom": ((205,98,163),0),
 "hanging_roots": ((161,115,91),0), "light": ((0,0,0),0),
 "snow": ((240,248,250),0), "snow_block": ((240,248,250),0), "powder_snow": ((246,252,252),0), "ice": ((150,186,250),0),
 "packed_ice": ((141,180,250),0), "blue_ice": ((116,167,253),0), "diorite": ((188,188,188),0), "polished_diorite": ((193,193,195),3),
 "spruce_planks": ((114,84,48),2), "spruce_log": ((58,37,16),0), "white_wool": ((233,236,236),0), "barrel": ((125,92,55),3),
 "campfire": ((180,120,50),5,(255,190,80)), "sea_lantern": ((190,215,205),4), "quartz_bricks": ((234,229,221),1),
 "chiseled_quartz_block": ((231,226,218),4), "quartz_pillar": ((235,230,224),3), "smooth_quartz": ((236,230,223),0),
 "lapis_ore": ((125,125,125),5,(40,70,180)), "water": ((50,95,200),0),
 "gold_block": ((246,208,61),0), "gilded_blackstone": ((56,43,38),5,(230,180,50)), "polished_blackstone_brick_wall": ((48,42,49),1),
 "polished_blackstone_wall": ((53,48,56),3), "lodestone": ((147,149,152),4), "polished_blackstone_stairs": ((53,48,56),3),
 "polished_blackstone_slab": ((53,48,56),3), "polished_deepslate_stairs": ((72,72,73),3), "black_concrete": ((8,10,15),0),
 "shroomlight": ((240,146,70),0), "fern": ((96,150,52),0),
 "mycelium": ((111,99,105),0), "podzol": ((91,63,24),0), "soul_soil": ((76,58,47),0), "bone_block": ((229,225,207),0),
 "stripped_spruce_log": ((115,89,52),0), "spruce_fence": ((114,84,48),0), "spruce_slab": ((114,84,48),2), "rail": ((120,110,90),0),
 "end_stone": ((219,222,158),0), "end_stone_bricks": ((218,224,162),1), "purpur_block": ((169,125,169),1),
 "purpur_pillar": ((171,129,171),3), "purpur_slab": ((169,125,169),1), "purpur_stairs": ((169,125,169),1), "bedrock": ((85,85,85),6),
 "end_rod": ((240,235,230),0), "chorus_plant": ((93,57,93),0), "chorus_flower": ((151,120,151),0), "magenta_stained_glass": ((178,76,216),0),
 "soul_fire": ((80,200,220),0), "skeleton_skull": ((200,200,200),0), "iron_chain": ((60,64,75),0), "mushroom_stem": ((203,196,185),0),
 "snow": ((240,248,250),0),
}
# Licht: (Stufe, Farbklasse 0=warm 1=Seele/kalt 2=lila 3=grün)
EMIT = {"soul_fire": (10,1), "campfire": (15,0), "sea_lantern": (15,1), "lava": (15,0), "lantern": (15,0), "soul_lantern": (10,1), "soul_campfire": (10,1), "glow_lichen": (7,3),
        "crying_obsidian": (10,2), "magma_block": (3,0), "amethyst_cluster": (5,2), "large_amethyst_bud": (4,2),
        "medium_amethyst_bud": (2,2), "small_amethyst_bud": (1,2), "shroomlight": (15,0), "end_rod": (14,2)}

def parse(state):
    s = state.replace("minecraft:", "")
    base, props = s, {}
    if "[" in s:
        base, p = s[:-1].split("[")
        props = dict(kv.split("=") for kv in p.split(","))
    return base, props

def info(state):
    base, p = parse(state)
    col, pat, *rest = C.get(base, ((255, 0, 255), 0))
    col2 = rest[0] if rest else col
    box = (0, 0, 0, 1, 1, 1); alpha = 1.0
    emit, lcol = EMIT.get(base, (0, 0))
    if base == "cave_vines" and p.get("berries") == "true": emit, lcol = 14, 0
    if base == "cave_vines_plant" and p.get("berries") == "true": emit, lcol, col = 14, 0, (200, 150, 60)
    if base == "moss_carpet": box = (0, 0, 0, 1, 1/16, 1)
    elif base == "short_grass": box = (.1, 0, .1, .9, .75, .9); alpha = .35
    elif base in ("azalea", "flowering_azalea"): alpha = .8
    elif base in ("brown_mushroom", "red_mushroom"): box = (.31, 0, .31, .69, .4, .69)
    elif base == "glow_lichen":
        t = .07
        f = [k for k, v in p.items() if v == "true" and k != "waterlogged"][0]
        box = {"north": (0, 0, 0, 1, 1, t), "south": (0, 0, 1 - t, 1, 1, 1), "east": (1 - t, 0, 0, 1, 1, 1), "west": (0, 0, 0, t, 1, 1),
               "up": (0, 1 - t, 0, 1, 1, 1), "down": (0, 0, 0, 1, t, 1)}[f]; alpha = .5
    elif base.startswith("cave_vines"): box = (.2, 0, .2, .8, 1, .8); alpha = .5
    elif base == "pointed_dripstone":
        w = {"tip": .22, "frustum": .4, "middle": .55, "base": .7}[p["thickness"]] / 2
        box = (.5 - w, 0, .5 - w, .5 + w, 1, .5 + w)
    elif base.endswith("_wall") and base!="polished_blackstone_bricks": box = (.25, 0, .25, .75, 1, .75)
    elif base.endswith("_slab"): box = (0, 0, 0, 1, .5, 1)
    elif base == "fern": box = (.1, 0, .1, .9, .75, .9); alpha = .35
    elif base in ("rail",): box = (0, 0, 0, 1, 1/16, 1)
    elif base == "soul_fire": box = (.1, 0, .1, .9, .9, .9); alpha = .6
    elif base == "skeleton_skull": box = (.25, 0, .25, .75, .5, .75)
    elif base in ("iron_chain",): box = (.44, 0, .44, .56, 1, .56)
    elif base == "spruce_fence": box = (.375, 0, .375, .625, 1, .625)
    elif base == "chain": box = (.44, 0, .44, .56, 1, .56)
    elif base in ("lantern", "soul_lantern"):
        box = (.31, .06, .31, .69, .56, .69) if p.get("hanging") == "true" else (.31, 0, .31, .69, .5, .69)
    elif base == "soul_campfire": box = (0, 0, 0, 1, .44, 1)
    elif base == "iron_bars": box = (0, 0, .44, 1, 1, .56); alpha = .99; pat = 7
    elif base == "chest": box = (.06, 0, .06, .94, .875, .94)
    elif base == "cobweb": alpha = .22
    elif base == "snow": box = (0, 0, 0, 1, int(p.get("layers", 1)) / 8, 1)
    elif base == "ice": alpha = .8
    elif base == "water": alpha = .9
    elif base in ("azalea_leaves", "flowering_azalea_leaves"): alpha = .88
    elif base == "spore_blossom": box = (.1, .85, .1, .9, 1, .9); alpha = .8
    elif base == "hanging_roots": box = (.25, .1, .25, .75, 1, .75); alpha = .4
    elif base == "light": box = (0, 0, 0, 0, 0, 0); alpha = 0.0; emit = int(p.get("level", 15)); lcol = 0
    elif base.endswith("amethyst_cluster") or base.endswith("amethyst_bud"):
        sz = {"amethyst_cluster": .7, "large_amethyst_bud": .55, "medium_amethyst_bud": .42, "small_amethyst_bud": .3}[base]
        w = sz * .45
        fc = p.get("facing", "up")
        box = {"up": (.5 - w, 0, .5 - w, .5 + w, sz, .5 + w), "down": (.5 - w, 1 - sz, .5 - w, .5 + w, 1, .5 + w),
               "north": (.5 - w, .5 - w, 1 - sz, .5 + w, .5 + w, 1), "south": (.5 - w, .5 - w, 0, .5 + w, .5 + w, sz),
               "east": (0, .5 - w, .5 - w, sz, .5 + w, .5 + w), "west": (1 - sz, .5 - w, .5 - w, 1, .5 + w, .5 + w)}[fc]
    full = box == (0, 0, 0, 1, 1, 1) and alpha == 1.0
    opaque = 1 if (full and base not in ("lava", "ice", "water")) else 0
    selflit = 1 if base in ("sea_lantern", "campfire", "lava", "lantern", "soul_lantern", "magma_block", "crying_obsidian", "soul_campfire", "shroomlight", "cave_vines") or (base == "cave_vines_plant" and emit) else 0
    return dict(col=col, col2=col2, pat=pat, box=box, alpha=alpha, emit=emit, lcol=lcol, opaque=opaque, selflit=selflit, known=base in C)

def write_table(palette, path):
    unknown = []
    with open(path, "w") as f:
        f.write(f"{len(palette)}\n")
        for st in palette:
            if st == "minecraft:air":
                f.write("0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n"); continue
            i = info(st)
            if not i["known"]: unknown.append(st)
            c, c2, b = i["col"], i["col2"], i["box"]
            f.write(f"{c[0]} {c[1]} {c[2]} {c2[0]} {c2[1]} {c2[2]} {i['pat']} {b[0]} {b[1]} {b[2]} {b[3]} {b[4]} {b[5]} {i['alpha']} {i['emit']} {i['lcol']} {i['opaque']} {i['selflit']} 1\n")
    return unknown
