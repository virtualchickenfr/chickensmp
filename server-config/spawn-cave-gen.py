import pickle, math, json, random
random.seed(3)
B = pickle.load(open('/tmp/cave2/new.pkl', 'rb')); O = pickle.load(open('/tmp/cave/blocks.pkl', 'rb'))
def orig(x, y, z):
    if (x, y, z) in B:
        n = B[(x, y, z)]
        o = O.get((x, y, z))
        if o and o[0] == n and o[1]: return n + '[' + ','.join(f'{k}={v}' for k, v in o[1].items()) + ']'
        return n
    o = O.get((x, y, z))
    if o is None: return 'air'
    return o[0] + ('[' + ','.join(f'{k}={v}' for k, v in o[1].items()) + ']' if o[1] else '')
# area must be covered by loaded data
for x in range(-150, -128):
    for z in range(430, 445):
        assert (x, -55, z) in B or (x, -55, z) in O, (x, z)

CXc, CZc, RX, RZ = -140.0, 437.0, 3.6, 4.4
FLOOR = -60
def in_ch(x, z, pad=0.0):
    return ((x + 0.5 - CXc) / (RX + pad)) ** 2 + ((z + 0.5 - CZc) / (RZ + pad)) ** 2 <= 1.0
STAIR_TOP = {-147: -54, -146: -55, -145: -56, -144: -57, -143: -58, -142: -59}
air = set()
for x in range(-144, -130):
    for z in range(431, 444):
        if in_ch(x, z) and x <= -138:
            for y in range(-59, -55): air.add((x, y, z))
for x, st in STAIR_TOP.items():
    for z in range(436, 439):
        for y in range(st + 1, -52): air.add((x, y, z))
# landing between stairs and chamber
for x in (-142, -141):
    for z in range(436, 439):
        for y in range(-59, -55): air.add((x, y, z))
place = {}
foot = {(x, z) for (x, y, z) in air}
fp = set()
for (x, z) in foot:
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1): fp.add((x + dx, z + dz))
for (x, z) in fp:
    for y in range(-63, -52):
        if (x, y, z) in air: continue
        cur = orig(x, y, z)
        if y >= -56:
            if y <= -54 and (cur == 'air' or cur in ('bedrock', 'stone')):
                r = random.random()
                place[(x, y, z)] = 'deepslate' if r < 0.45 else 'cobbled_deepslate' if r < 0.7 else 'tuff' if r < 0.88 else 'smooth_basalt'
            continue
        # below the island: shell + floor + belly
        d = math.hypot((x + 0.5 - CXc) / (RX + 1.5), (z + 0.5 - CZc) / (RZ + 1.5))
        bottom = -61 - (2 if d < 0.55 else 1 if d < 0.85 else 0)
        if (x, z) in {(xx, zz) for xx in STAIR_TOP for zz in range(435, 440)} and x < -143: bottom = -60
        if y < bottom: continue
        if cur != 'air': continue
        r = random.random()
        place[(x, y, z)] = 'deepslate' if r < 0.5 else 'cobbled_deepslate' if r < 0.75 else 'tuff' if r < 0.9 else 'smooth_basalt'
# stairs + under-stairs fill
for x, st in STAIR_TOP.items():
    for z in range(436, 439):
        place[(x, st, z)] = 'deepslate_brick_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]'
        for y in range(-60, st):
            if orig(x, y, z) == 'air' or y <= -54: place[(x, y, z)] = 'deepslate_bricks'
# floor
for (x, z) in foot:
    if (x, -59, z) in air:
        d = math.hypot(x + 0.5 - CXc, z + 0.5 - CZc)
        s = 'deepslate_tiles' if (x + z) % 2 else 'polished_deepslate'
        if z == 437 and x >= -141: s = 'polished_blackstone_bricks'
        if abs(z - 437) == 1 and x >= -141: s = 'chiseled_polished_blackstone' if x % 3 == 0 else 'polished_blackstone'
        place[(x, FLOOR, z)] = s
# portal frame at x=-131, axis z, centre z 437
PX, PC = -137, 437
body, rim, corner, gem = 'polished_blackstone_bricks', 'crying_obsidian', 'chiseled_polished_blackstone', 'amethyst_block'
for u in range(-3, 4):
    for v in range(0, 7):
        if abs(u) <= 1 and 1 <= v <= 4:
            place[(PX + 1, FLOOR + v, PC + u)] = 'black_concrete'
            air.discard((PX, FLOOR + v, PC + u))
            place.pop((PX, FLOOR + v, PC + u), None)
            continue
        if abs(u) == 3 and v == 6: continue
        s = rim if (abs(u) == 2 and 1 <= v <= 5) or (v == 5 and abs(u) <= 2) else body
        if (abs(u) >= 2 and v == 0) or (abs(u) == 3 and v == 5): s = corner
        if u == 0 and v == 6: s = gem
        place[(PX, FLOOR + v, PC + u)] = s
# the opening cells are air (portal membrane is a display)
for u in (-1, 0, 1):
    for v in range(1, 5): place[(PX, FLOOR + v, PC + u)] = 'air'
# shell behind frame
for u in range(-4, 5):
    for v in range(0, 7):
        if orig(PX + 1, FLOOR + v, PC + u) == 'air' and (PX + 1, FLOOR + v, PC + u) not in place: place[(PX + 1, FLOOR + v, PC + u)] = 'deepslate'
        if orig(PX + 2, FLOOR + v, PC + u) == 'air': place[(PX + 2, FLOOR + v, PC + u)] = 'deepslate'
# lantern posts next to the portal
for zz in (434, 440):
    if True:
        for y in (-59, -58): place[(-139, y, zz)] = 'polished_blackstone_wall'
        place[(-139, -57, zz)] = 'soul_lantern[hanging=false,waterlogged=false]'
# hanging soul lanterns + glow lichen + amethyst + lights
for (x, z) in [(-141, 435), (-141, 439)]:
    place[(x, -56, z)] = 'soul_lantern[hanging=true,waterlogged=false]'
for (x, y, z) in list(air):
    if y != -57: continue
    for dx, dz, face in [(1, 0, 'east'), (-1, 0, 'west'), (0, 1, 'south'), (0, -1, 'north')]:
        n = (x + dx, y, z + dz)
        if n not in air and (place.get(n) or orig(*n)) not in ('air',) and random.random() < 0.3 and x < -138:
            place[(x, y, z)] = f'glow_lichen[{face}=true,waterlogged=false]'
            break
for (x, z) in [(-142, 434), (-138, 433), (-142, 440), (-138, 441)]:
    if (x, -59, z) in air: place[(x, -59, z)] = 'amethyst_cluster[facing=up,waterlogged=false]'
for (x, z) in [(-140, 435), (-140, 439), (-144, 437)]:
    if (x, -57, z) in air or x == -144: place[(x, -57 if x != -144 else -54, z)] = 'light[level=12,waterlogged=false]'
# belly underside decoration: pointed dripstone hanging
for (x, z) in fp:
    d = math.hypot((x + 0.5 - CXc) / (RX + 1.5), (z + 0.5 - CZc) / (RZ + 1.5))
    if d < 0.7 and random.random() < 0.12:
        b = -61 - (2 if d < 0.55 else 1)
        if (x, b - 1, z) not in place and b - 1 >= -64:
            place[(x, b - 1, z)] = 'pointed_dripstone[vertical_direction=down,thickness=tip,waterlogged=false]'
# clear air cells that currently hold blocks
for p in air:
    if p not in place and orig(*p) != 'air': place[p] = 'air'
# never touch the owner's arch
for p in [(-147, -52, 439), (-146, -52, 439), (-146, -51, 439), (-146, -50, 438), (-146, -50, 439), (-146, -49, 438), (-145, -50, 436), (-145, -50, 437), (-145, -50, 438), (-145, -49, 436), (-145, -49, 437), (-145, -49, 438)]:
    place.pop(p, None)
cmds = []; undo = []
order = sorted(place.items(), key=lambda kv: (kv[1].startswith(('soul_lantern', 'glow', 'amethyst_cluster', 'pointed', 'light')), kv[0][1]))
for (x, y, z), s in order:
    o = orig(x, y, z)
    if o == s: continue
    cmds.append(f'{x} {y} {z} {s}')
    undo.append(f'{x} {y} {z} {o}')
json.dump({'cmds': cmds, 'undo': undo[::-1]}, open('cave2.json', 'w'))
pickle.dump(place, open('place2.pkl','wb'))
print(len(cmds), 'arrival', -134.5, -59, 437.5)
xs=[c[0] for c in place]; print(min(xs), max(xs), min(c[1] for c in place), max(c[1] for c in place))
