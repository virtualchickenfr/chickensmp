from flora import *
import sys, time
t0 = time.time()
def log(*a): print(f'{time.time() - t0:5.1f}', *a, flush=True)
# ================================================================ castle grounds (north)
TX, Z0, Z1, TH_ = 41, -89, -39, 6
for x in range(-TX - 2, TX + 3):
    for z in list(range(Z1, Z1 + 3)) + list(range(Z0 - 2, Z0 + 1)): 
        for y in range(-1, TH_ + 1):
            i = z - Z1 if z >= Z1 else Z0 - z; lim = 2 if y < 2 else 1 if y < 4 else 0
            if i <= lim: P(x, y, z, WALL_M)
for z in range(Z0 - 2, Z1 + 3):
    for s in (-1, 1):
        for i in range(3):
            for y in range(-1, TH_ + 1):
                if i <= (2 if y < 2 else 1 if y < 4 else 0): P(s * (TX + i), y, z, WALL_M)
def lowwall(x0, z0, x1, z1, y, skip=lambda x, z: False):
    """white garden wall with a tile roof"""
    ax = z0 == z1
    for t in range(min(x0, x1) if ax else min(z0, z1), (max(x0, x1) if ax else max(z0, z1)) + 1):
        x, z = (t, z0) if ax else (x0, t)
        if skip(x, z): continue
        P(x, y, z, 'stone_bricks'); po = t % 6 == 0
        for q in (1, 2): P(x, y + q, z, 'dark_oak_log[axis=y]' if po else 'white_concrete')
        P(x, y + 3, z, 'polished_andesite')
        for s in (-1, 1):
            a, b = (0, s) if ax else (s, 0); f_ = {(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]
            if po: PA(x + a, y + 2, z + b, 'dark_oak_log[axis=y]'); PA(x + a, y + 1, z + b, 'dark_oak_log[axis=y]'); PA(x + a, y, z + b, 'polished_andesite')
            elif air(x + a, y, z + b): P(x + a, y, z + b, f'stone_brick_stairs[facing={f_},half=bottom]')
        for s in (-1, 1): a, b = (0, s) if ax else (s, 0); PA(x + a, y + 3, z + b, 'deepslate_tile_stairs[facing=%s,half=bottom]' % ({(0, 1): 'north', (0, -1): 'south', (1, 0): 'west', (-1, 0): 'east'}[(a, b)]))
        P(x, y + 4, z, 'polished_andesite_slab[type=bottom]')
lowwall(-TX, Z1, TX, Z1, 7, lambda x, z: abs(x) <= 7); lowwall(-TX, Z0 + 1, -TX, Z1, 7); lowwall(TX, Z0 + 1, TX, Z1, 7); occ(-TX - 3, TX + 3, Z0 - 3, Z0 + 1); occ(-TX - 3, TX + 3, Z1 - 1, Z1 + 4); occ(-TX - 3, -TX + 1, Z0, Z1); occ(TX - 1, TX + 3, Z0, Z1)
for x in (13, 18, 34, 39):
    for s in (-1, 1):
        for zz, y1 in ((Z1 + 3, 4), (Z1 + 4, 2)):
            for y in range(0, y1 + 1): P(s * x, y, zz, WALL_M)
            P(s * x, y1 + 1, zz, 'stone_brick_stairs[facing=north,half=bottom]')
        F(s * x, 7, Z1 + 1, s * x, 10, Z1 + 1, 'dark_oak_log[axis=y]')
# front stairs, 11 wide
for i in range(6):
    z = Z1 + 6 - i
    for x in range(-5, 6):
        for y in range(0, i + 1): P(x, y, z, WALL_M)
        P(x, i + 1, z, 'stone_brick_stairs[facing=north,half=bottom]')
    for s in (-1, 1):
        for y in range(0, i + 2): P(s * 6, y, z, WALL_M); P(s * 7, y, z, WALL_M)
        P(s * 6, i + 2, z, 'polished_andesite_stairs[facing=north,half=bottom]'); P(s * 7, i + 2, z, 'polished_andesite_stairs[facing=north,half=bottom]')
occ(-8, 8, -40, -30)
for x in range(-5, 6): P(x, 6, Z1, 'polished_andesite')
# castle gate on top of the stairs
g = Fr(0, 6, Z1 - 2)
for s in (-1, 1):
    for zz in (-1, 1): g.f(s * 6, 1, zz, s * 6, 6, zz, 'dark_oak_log[axis=y]')
    g.f(s * 6, 1, 0, s * 6, 6, 0, 'dark_oak_planks'); g.f(s * 7, 1, 0, s * 7, 3, 0, 'white_concrete'); lan(s * 4, 11, Z1 - 2, 1)
g.f(-7, 6, 0, 7, 6, 0, 'dark_oak_log[axis=x]'); g.f(-6, 5, 0, 6, 5, 0, 'dark_oak_planks'); g.f(-1, 5, 1, 1, 6, 1, 'black_concrete'); g.p(0, 5, 1, 'gold_block'); g.p(0, 6, 1, 'gold_block')
g.roof(-9, 9, -4, 4, 6, COPPER, 'irimoya', 'x', gable=3, pk='castle', lift=3, orn='gold_block', beam='gold_block')
castle(0, -66, 7)
path([(0, -43), (0, -47)], 5, 'stone'); 
for z in range(-46, -40):
    for x in range(-5, 6): P(x, 6, z, PAVE_M)
for s in (-1, 1):
    for z in (-44, -50): toro(s * 9, 7, z, True)
path([(8, -44), (20, -44), (25, -49), (24, -58), (24, -72), (27, -79)], 1.6, 'gravel'); path([(-8, -44), (-22, -44), (-29, -50), (-31, -58)], 1.6, 'gravel'); path([(24, -48), (32, -48), (37, -54), (38, -64), (37, -74), (33, -80)], 1.3, 'gravel')
# --- pond garden east of the keep
for x in range(24, 40):
    for z in range(-80, -48):
        e = ((x - 31) / 4.6) ** 2 + ((z + 63) / 9.5) ** 2 + .22 * math.sin(z * .55 + 1) + .12 * math.sin(x * 1.3 + z * .4)
        if e < 1: P(x, 6, z, 'water[level=0]'); P(x, 5, z, 'gravel' if e > .55 else 'water[level=0]'); P(x, 4, z, 'gravel'); OCC[x + C, z + C] = True; [P(x, 7 + q, z, 'air') for q in range(3)]; P(x, 7, z, 'lily_pad') if RN.random() < .07 else None
        elif e < 1.5:
            OCC[x + C, z + C] = True
            if RN.random() < .5: P(x, 6, z, ROCK_M); P(x, 7, z, pick('andesite_slab[type=bottom]', 'cobblestone_slab[type=bottom]', 'stone_slab[type=bottom]', 'mossy_cobblestone_slab[type=bottom]')) if RN.random() < .45 and not Q(x, 6, z).startswith('gravel') else None
arched(25, -62, 37, -62, 2, 1, 7, 'spruce_planks', 'spruce_slab', 'spruce_fence', 'stripped_spruce_log[axis=y]', None); rock(29, -72, 2.2, 6); rock(34, -55, 1.8, 6); azumaya(33, -83, 6)
toro(27, 7, -55, True); toro(35, 7, -70, True); toro(22, 7, -80, True)
pine(37, -49, 0, 7); pine(25, -75, 0, 7); cherry(36, -76, 0, 7); occ(22, 41, -88, -78)
# --- storehouse, well and flags in the west
kura(-36, -50, 7, 3); well(-24, -51, 6); occ(-41, -40, -88, -40)
for x in (-13, -18): F(x, 7, -48, x, 13, -48, 'dark_oak_fence'); F(x + 1, 9, -48, x + 1, 12, -48, 'blue_wool'); P(x + 1, 11, -48, 'white_wool'); P(x + 1, 13, -48, 'dark_oak_fence'); occ(x - 1, x + 2, -49, -47)
cherry(-24, -58, 1, 7) if False else None; pine(-14, -43, 0, 7); pine(14, -43, 0, 7); toro(-20, 7, -47)
# archery targets behind the small keep
for x in (-37, -33, -29): F(x, 7, -86, x + 1, 8, -86, 'hay_block[axis=x]'); P(x, 9, -86, 'target'); P(x + 1, 9, -86, 'hay_block[axis=x]')
occ(-39, -27, -88, -84)
log('castle')
# ================================================================ dungeon and event portal in the terrace wall
def portal(cx, blk, lamp, col, nm, title, sub):
    for x in range(cx - 3, cx + 4):
        for y in range(1, 6):
            for z in range(Z1 - 7, Z1 + 3):
                if abs(x - cx) <= 2 and y <= 5 - (abs(x - cx) == 2): P(x, y, z, 'air')
                elif Q(x, y, z) != 'air': P(x, y, z, 'polished_blackstone_bricks')
    F(cx - 2, 0, Z1 - 7, cx + 2, 0, Z1 + 2, 'polished_deepslate'); F(cx - 3, 0, Z1 - 8, cx + 3, 5, Z1 - 8, col); [P(x, 6, Z1 - 8, 'polished_andesite') for x in range(cx - 3, cx + 4) if Q(x, 6, Z1 - 8) != 'grass_block']; F(cx - 2, 1, Z1 - 7, cx + 2, 5, Z1 - 7, 'crying_obsidian' if col == 'obsidian' else col)
    F(cx - 2, 1, Z1 - 6, cx + 2, 5, Z1 - 6, blk)
    if 'portal' in blk: F(cx - 2, 1, Z1 - 5, cx + 2, 5, Z1 - 5, 'barrier')      # nobody touches the real portal blocks; the trigger is in front
    for x in range(cx - 3, cx + 4):
        for s in (0, 1, 2): PA(x, 7 + 0, Z1 - s - 1, 'air')
    lan(cx - 2, 4, Z1 - 1, 0, lamp); lan(cx + 2, 4, Z1 - 1, 0, lamp)
    for x in range(cx - 3, cx + 4):
        for z in range(Z1 - 8, Z1 + 1):
            if Q(x, 6, z).startswith(('gravel', 'dirt_mk')): P(x, 6, z, 'polished_andesite')          # gravel would fall into the tunnel
    ft = Fr(cx, 1, Z1 + 5); torii(ft, 4, 7, 1, plaque=False); plate(ft, 3, 5, 6); occ(cx - 8, cx + 8, Z1, Z1 + 7)
    label(*sg, s=2.9, s2=1.1) if (sg := (nm, ft, 0, 5, 0, title, sub)) else None
    for s in (-1, 1): toro(cx + s * 3, 1, Z1 + 8)
portal(-26, 'nether_portal[axis=x]', 'soul_lantern', 'obsidian', 'dungeons', '&#A303F9&lDUNGEONS', '&fWalk in or type &#FCE300/dungeon'); portal(26, 'orange_stained_glass', 'lantern', 'red_concrete', 'events', '&#FCE300&lEVENTS', '&fWalk in or type &#FCE300/event')
path([(-26, -34), (-26, -30), (-14, -29.5), (0, -30)], 2.2, 'stone'); path([(26, -34), (26, -30), (14, -29.5), (0, -30)], 2.2, 'stone')
arched(0, -29, 0, -11, 4, 3)
# ================================================================ main square
def sakura(x, z):
    """cherry blossom, five notched petals"""
    d = math.hypot(x, z); an = math.degrees(math.atan2(x, -z)) % 72; q = math.radians(min(an, 72 - an)); u, w = d * math.cos(q), d * math.sin(q)
    if d < .8: return 'gold_block'
    if d < 2.3: return 'smooth_quartz'
    e = ((u - 4.1) / 3.1) ** 2 + (w / 2.15) ** 2
    return 'polished_blackstone' if e > 1 or u > 6.1 and w < .8 else 'cherry_planks' if e < .55 else 'pink_concrete'
for x in range(-25, 26):
    for z in range(-25, 26):
        d = math.hypot(x, z)
        if d > 24.4: continue
        a = math.degrees(math.atan2(z, x)) % 30; s = PAVE_M
        if d < 7.3: s = sakura(x, z)
        elif d < 8.4: s = 'smooth_quartz'
        elif d < 9.4: s = 'polished_blackstone'
        elif d < 10.4 or 17 < d < 18.2: s = 'polished_deepslate' if d < 11 else 'stone_bricks'
        elif d > 23.3: s = 'polished_blackstone' if int(a // 5) % 2 else 'polished_andesite'
        elif d < 17 and (a < 2.4 or a > 27.6): s = 'polished_deepslate'
        elif 18.2 <= d: s = 'polished_andesite' if (x + z) % 2 else 'andesite'
        else: s = 'polished_diorite' if (int(d) % 2) else FLOOR_M
        P(x, 0, z + 14, s)
occ(-25, 25, -11, 39)
for i in range(12):
    if i in (0, 1, 2, 3, 4, 5, 6, 7, 10, 11): continue        # the notice boards and the beds stand there
    an = math.radians(i * 30 + 15); toro(round(math.cos(an) * 21.5), 1, 14 + round(math.sin(an) * 21.5), True)
ft = Fr(0, 1, -8); torii(ft, 6, 12, 2, plaque=False); plate(ft, 4, 9, 11, 1); plate(ft, 4, 9, 11, 0); label('main', ft, 0, 9, 1, '&#0B1E4B&lCHICKENSMP', '&#0B1E4Bchickensmp.net', 4.1, 1.7, 3)
def lblines(k, c):
    """from ChickenRankExpansion, which keeps the last state while EconomyCore collects its lists again: the clickable boards of ChickenSMPBoards have no kills board and change their category per player"""
    ph = '%chickenrank_lb_' + k; medal = ['&f\ueb10', '&f\ueb11', '&f\ueb12']; own = {'balance': '%economy_money%'}.get(k, f'%economy_{k}%')
    return [f"{medal[r - 1] if r < 4 else '&8#&7' + str(r)} {c}{ph}_{r}_name% &8» &f{ph}_{r}_value%" for r in range(1, 11)] + ['&f\ueb13', f'&7You &8» {c}#{ph}_position% &8┃ &f{own}']


# notice boards: leaderboards north, ranks and info south
LB = [('balance', '&#00FC00&lTOP MONEY'), ('playtime', '&#FCE300&lTOP PLAYTIME'), ('shards', '&#A303F9&lTOP SHARDS'), ('kills', '&#FC0000&lTOP KILLS')]
for bx, pair in ((-15, LB[:2]), (15, LB[2:])):
    fb = board(bx, -4, 0, 5, 2, 6, (0,))
    for lx, (k_, t_) in zip((-3, 3), pair):
        text('top_' + k_, fb, lx, 6.12, 0, t_, 2.1); text('top_' + k_ + '_list', fb, lx, 2.14, 0, lblines(k_, t_[:9]), 1.24, 5000)
# tier list (2 Jan 2027, built live with tier.py) next to the market gate; its roof is one block shorter there
TC = '&#00A4FC'; fb = board(22, 24, 1, 3, 2, 6, over=2); text('top_tier', fb, 0, 6.12, 0, TC + '&lTOP TIERS', 2.1)
text('top_tier_list', fb, 0, 2.14, 0, [f"{['&f\ueb10', '&f\ueb11', '&f\ueb12'][r - 1] if r < 4 else '&8#&7' + str(r)} {TC}%chickenrank_top_{r}_name% &8» %chickenrank_top_{r}_tier% &8┃ &f%chickenrank_top_{r}_points%" for r in range(1, 11)] + ['&f\ueb13', f'&7You &8» {TC}#%chickenrank_position% &8┃ %chickenrank_name% &8┃ &f%chickenrank_points%'], 1.24, 5000)
fb = board(-15, 33, 2, 7, 3, 6, (-4, 0, 4), True); text('ranks', fb, 0, 6.2, 0, '&7Your rank &8» %luckperms_meta_npcrank%&f%player_name%', 2.1, 5000)
for lx, (nm, col, t_, cmd) in zip((-6, -2, 2, 6), (('rank_plus', '00A4FC', 'PLUS ✦', 'rankplus'), ('rank_core', '00FC00', 'TITAN ❖', 'rankelite'), ('rank_supreme', 'A303F9', 'MYTHIC ✺', 'ranksupreme'), ('rank_prestige', 'F97603', 'IMMORTAL ♛', 'rankprestige'))):
    label(nm, fb, lx, 3, 0, f'&#{col}&l{t_}', f'&#{col}&l▶ &fClick for perks', 1.6, .95, 3); npc(nm, fb, lx, 1, 2, cmd=cmd, like=nm)
fb = board(15, 33, 2, 7, 3, 6, (-4, 0, 4), True); text('info', fb, 0, 6.2, 0, '&fWelcome to &#00A4FC&lChickenSMP', 2.1)
for lx, (nm, col, t_, s_) in zip((-6, -2, 2, 6), (('help', '00A4FC', 'HELP', '/help'), ('settings', '00A4FC', 'SETTINGS', '/settings'), ('discord', '5865F2', 'DISCORD', '/discord'), ('media', 'FC00E3', 'MEDIA', '/media'))):
    label(nm, fb, lx, 3, 0, f'&#{col}&l{t_}', f'&fClick or type &#FCE300{s_}', 2.1, .95, 3); npc(nm, fb, lx, 1, 2, cmd=s_[1:], like=nm)
def koi(x, z, cols, r):
    """pole with carp streamers"""
    y = h(x, z) + 1; F(x, y, z, x, y + 13, z, 'stripped_spruce_log[axis=y]'); P(x, y - 1, z, 'polished_andesite'); P(x, y + 14, z, 'gold_block'); dx, dz = [(1, 0), (0, 1), (-1, 0), (0, -1)][r]
    for i, c in enumerate(cols):
        yy = y + 12 - i * 4
        for k in range(1, 7):
            for q in (0, 1):
                s = 'white_wool' if k == 2 or (k + q) % 3 == 0 and k > 2 else c + '_wool'
                if not (k == 6 and q == 0): P(x + dx * k, yy + q - (k > 3), z + dz * k, s)
        P(x + dx, yy + 1, z + dz, 'black_wool')
for x, z, k in ((23, 28, 1), (-24, 26, 0), (-24, 1, 1), (24, 0, 0)): planter(x, z, (lambda a, b: cherry(a, b, 0, 2, False)) if k else (lambda a, b: pine(a, b, 1, 2)))
for x, z, r in ((-29, 5, 2), (-29, 23, 2)): koi(x, z, ('blue', 'red', 'orange'), r); occ(x - 2, x + 2, z - 2, z + 2)
log('square')
# ================================================================ market street (east)
def paved(x0, x1, z0, z1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            o = abs(z - (z0 + z1) / 2); band = min(abs(x - q) for q in (40, 55, 70, 86)) <= 1
            P(x, 0, z, 'polished_andesite' if o >= 8 else 'polished_deepslate' if o == 4 or band and o < 4 and min(abs(x - q) for q in (40, 55, 70, 86)) == 1 else 'smooth_stone' if o < 4 and band else PAVE_M if o < 4 else SIDE_M)
    occ(x0, x1, z0, z1)
paved(23, 92, 6, 22)
for x in range(23, 87):
    for z in list(range(-6, 6)) + list(range(23, 35)):
        if Q(x, 0, z) == 'grass_block' and RN.random() < .8: P(x, 0, z, GRAV_M)
row = [(33, 2, 'blue', TILE, 0), (48, 1, 'red', THATCH, 1), (63, 2, 'cyan', TILE, 0), (78, 2, 'red', COPPER, 1)]; row2 = [(33, 1, 'red', THATCH, 1), (48, 2, 'blue', TILE, 0), (63, 1, 'orange', COPPER, 2), (78, 2, 'blue', TILE, 0)]
SH = [('shop', '00FC00', 'SHOP', '/shop'), ('orders', '00A4FC', 'ORDERS', '/orders'), ('quests', '00A4FC', 'QUESTS', '/quests'), ('killeffects', 'FC0000', 'KILL EFFECTS', '/ke')]
SH2 = [('ah', '00A4FC', 'AUCTION HOUSE', '/ah'), ('daily', 'FCE300', 'DAILY REWARDS', '/daily'), ('store', '00FC00', 'STORE', '/store'), ('stocks', '00FC00', 'STOCKS', '/stocks')]
for (x, f, c, m, k_), sg, zz, r_ in [(a, b, 5, 0) for a, b in zip(row, SH)] + [(a, b, 23, 2) for a, b in zip(row2, SH2)]:
    fh = house(x, 0, zz, r_, 5, 9 if f == 2 else 8, f, c, m, k_, theme=sg[0]); label(sg[0], fh, 0, 4, 0, f'&#{sg[1]}&l{sg[2]}', f'&fClick or type &#FCE300{sg[3]}', 3.1 if len(sg[2]) < 13 else 2.9, 1.2); npc(sg[0], fh, 0, 1, -1, cmd=sg[3][1:], like=sg[0]); [fh.pa(a, 4, 1, 'light[level=12]') for a in (-3, 3)]
for x in (40, 41, 55, 56, 70, 71):       # alleys: barrels, bamboo, lanterns
    for z in range(-3, 6):
        if RN.random() < .25: P(x, 1, z, pick('barrel[facing=up]', 'spruce_slab[type=bottom]', 'composter[level=0]', 'potted_bamboo', 'potted_cherry_sapling'))
    for z in range(23, 32):
        if RN.random() < .25: P(x, 1, z, pick('barrel[facing=up]', 'spruce_slab[type=bottom]', 'potted_azalea_bush', 'potted_bamboo', 'potted_cherry_sapling'))
for x in (40, 55, 70, 86):
    for z in (7, 21): F(x, 1, z, x, 7, z, 'dark_oak_log[axis=y]'); P(x, 1, z, 'polished_andesite'); P(x, 8, z, 'dark_oak_slab[type=bottom]')
    for z in range(8, 21): P(x, 7, z, 'dark_oak_fence')
    for z in (9, 11, 13, 15, 17, 19): lan(x, 6, z)
for x in range(29, 84, 15):
    for z, f in ((7, 'north'), (21, 'south')): andon(x - 2, 1, z)
ft = Fr(25, 1, 14, 1); torii(ft, 5, 9, 1, plaque=False); plate(ft, 4, 7, 8); label('market', ft, 0, 7, 0, '&#0B1E4B&lMARKET', '&#0B1E4BShop, auctions, orders and more', 3.1, 1.25)
stall(-10, 1, 44, 3, 'red'); stall(10, 1, 44, 1, 'blue')
# ================================================================ west: brook bridge, torii path, pagoda hill with the rank shrine
for x in range(-92, -24):
    for z in range(11, 18):
        if not wet(x, z): P(x, 0, z, 'polished_andesite' if z in (11, 17) else PAVE_M)
occ(-92, -24, 10, 18); arched(-52, 14, -41, 14, 4, 2)
pa = [(-31, 8), (-33, -2), (-36, -8), (-48, -12), (-60, -10), (-64, -16), (-64, -22)]
pg = pagoda(PAG[0], PAG[1], 9)
pts = [(-60, 9), (-66, 3), (-64, -5), (-64, -13), (-64, -23)]; path(pts, 2.2, 'stone'); c = spline(pts, 200); last = None
for x, z in c:
    if last and math.hypot(x - last[0], z - last[1]) < 3.1: continue
    if z < -20 or z > 9: continue
    last = (x, z); torii(Fr(round(x), h(x, z) + 1, round(z), 0), 3, 6, 1, plaque=False)
for s in (-1, 1): toro(PAG[0] + s * 5, h(PAG[0] + s * 5, PAG[1] + 12) + 1, PAG[1] + 12, True)
log('west')
# ================================================================ south: RTP terrace on the way to the gate
for x in range(-5, 6):
    for z in range(37, 93): P(x, 0, z, 'polished_andesite' if abs(x) == 5 else PAVE_M)
occ(-6, 6, 37, 92)
for x in range(-13, 14):
    for z in range(-13, 14):
        d = math.hypot(x, z)
        if d < 12.5: P(x, 0, z + 62, PAVE_M)
        if d < 9.4: P(x, 1, z + 62, 'polished_andesite_slab[type=bottom]' if d > 8.4 else 'polished_andesite')
        if d < 7.4: P(x, 1, z + 62, 'polished_andesite'); P(x, 2, z + 62, 'polished_blackstone_slab[type=bottom]' if d > 6.4 else 'polished_blackstone')
        if d < 5.4: P(x, 2, z + 62, 'smooth_quartz' if d > 4.4 else 'blue_concrete' if int(d + math.degrees(math.atan2(z, x)) / 30) % 2 else 'light_blue_concrete')
        if d < 2.3: P(x, 2, z + 62, 'sea_lantern')
occ(-13, 13, 49, 75)
for a in (2, 3):
    an = a * 90 + 45; x, z = round(math.cos(math.radians(an)) * 10), 62 + round(math.sin(math.radians(an)) * 10); F(x, 1, z, x, 6, z, RED); P(x, 1, z, 'polished_blackstone'); P(x, 7, z, 'polished_blackstone'); P(x, 8, z, 'lantern[hanging=false]')
for bx, nm, t_, s_ in ((-11, 'rtp', '&#00A4FC&lRANDOM TELEPORT', '&fClick the globe or type &#FCE300/rtp'), (11, 'duel', '&#FC0000&lDUELS', '&fClick or type &#FCE300/duel')):
    fb = board(bx, 73, 2, 4, 3, 5); label(nm, fb, 0, 3, 0, t_, s_, 3.0 if nm == 'rtp' else 3.6, 1.35, 3)
    if nm == 'duel': npc('duel', fb, 0, 1, 2, cmd='duel', like='mirror')
NPCS.append(dict(name='rtp', x=.5, y=68.3, z=62.5, yaw=0, cmd='rtp', like='rtp'))        # click box around the globe
# ================================================================ south-east: crates hall in a zen garden
hall(53, 60, 0, 1, ('lime', 'light_blue', 'cyan', 'yellow', 'red', 'pink')); fh = Fr(53, 0, 60, 1)
for a in range(-10, 11, 5):
    for b in (-7, -2, 3, 8): fh.pa(a, 8, b, 'light[level=14]')          # invisible lamps
for lx, (k_, c_, t_) in zip((-10, -6, -2, 2, 6, 10), (('basic', '00FC00', 'BASIC'), ('Plus', '00A4FC', 'PLUS'), ('core', '00FC99', 'ELITE'), ('Supreme', 'FCE300', 'SUPREME'), ('crimson', 'FC0000', 'CRIMSON'), ('cherry', 'FC00E3', 'CHERRY'))):
    fh.p(lx, 4, -5, {'basic': 'lime', 'Plus': 'light_blue', 'core': 'cyan', 'Supreme': 'yellow', 'crimson': 'red', 'cherry': 'pink'}[k_] + '_shulker_box[facing=up]'); label('crate_' + k_.lower(), fh, lx, 6, -9, f'&#{c_}&l{t_}', f'&fYour keys &8» &#FCE300%crate_keys_{k_}%', 2.2, 1.15, 3, 1000)
ZX0, ZX1, ZZ0, ZZ1 = 32, 74, 37, 83
for x in range(ZX0, ZX1 + 1):
    for z in range(ZZ0, ZZ1 + 1):
        if x in (ZX0, ZX1) or z in (ZZ0, ZZ1): continue
        q = Q(x, 0, z)
        if air(x, 1, z) and q in ('grass_block',): P(x, 0, z, 'white_concrete_powder' if (z % 3) else 'light_gray_concrete_powder'); P(x, -1, z, 'stone')
rocks = [(40, 43, 2), (66, 42, 2.6), (68, 78, 2.4), (38, 78, 2)]
for a, b, r in rocks:
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z)
            if r + .5 < d < r + 5 and Q(a + x, 0, b + z).endswith('powder'): P(a + x, 0, b + z, 'white_concrete_powder' if int(d) % 2 else 'light_gray_concrete_powder')
            if d <= r + .5: P(a + x, 0, b + z, 'moss_block')
    rock(a, b, r, 0)
for x in range(32, 40):
    for z in range(56, 65): P(x, 0, z, PAVE_M); 
for z in range(56, 65):
    for x in range(12, 33): P(x, 0, z, PAVE_M) if Q(x, 0, z) == 'grass_block' else None
occ(12, 40, 55, 65)
sk = lambda x, z: x == ZX0 and 56 <= z <= 64
lowwall(ZX0, ZZ0, ZX1, ZZ0, 1); lowwall(ZX0, ZZ1, ZX1, ZZ1, 1); lowwall(ZX0, ZZ0, ZX0, ZZ1, 1, sk); lowwall(ZX1, ZZ0, ZX1, ZZ1, 1); occ(ZX0 - 2, ZX1 + 2, ZZ0 - 2, ZZ1 + 2); ft = Fr(ZX0, 1, 60, 1); torii(ft, 5, 8, 1, plaque=False); plate(ft, 4, 6, 7); label('crates', ft, 0, 6, 0, '&#FCE300&lCRATES', '&fRight click a crate with your key', 3.1, 1.2)
for x, z in ((36, 50), (36, 71)): P(x, 0, z, 'grass_block'); pine(x, z, 1, 1)
for z in (51, 69): F(57, 3, z, 57, 9, z, 'air')       # the owners took these two pillars out, they hid the crates
log('hall')
# ================================================================ south-west: fishing lake
teahouse(-42, 74, 1, 1);
fb = board(-18, 57, 2, 4, 2, 5); label('fishing', fb, 0, 3.55, 0, '&#00A4FC&lFISHING', None, 3.3, 1, 1.5); text('fishing_sub', fb, 0, 2.3, 0, ['&fCatch fish in the lake', '&fand sell them for &#00FC00money', '&fClick or type &#FCE300/fish'], 1.35); npc('fish', fb, 3, 1, 2, cmd='fish', like='fisherman')
pier(-24, 52, -38, 52); pier(-38, 48, -38, 56); pier(-60, 82, -60, 74); boat(-52, 45, 1); boat(-46, 60, 0)
path([(-6, 50), (-14, 50), (-23, 52)], 2, 'gravel', 'spruce_slab'); path([(-6, 80), (-20, 84), (-33, 77)], 2, 'gravel', 'spruce_slab'); arched(-88, 60, -75, 60, 2, 2, cap=None); path([(-78, 18), (-86, 34), (-89, 50), (-89, 60)], 1.8, 'gravel', 'spruce_slab')
for x in range(-38, -34): P(x, 1, 74, 'spruce_planks') if Q(x, 1, 74) == 'air' and wet(x, 74) else None
oldcherry(-66, 62); toro(-71, h(-71, 58) + 1, 58); toro(-61, h(-61, 66) + 1, 66)
for a, b in np.argwhere(T.LAKE | T.MOAT):
    x, z = a - C, b - C
    if RN.random() < .035 and Q(x, -1, z) == 'water[level=0]' and air(x, 0, z): P(x, 0, z, 'lily_pad')
    elif RN.random() < .12:
        y = -1
        while Q(x, y, z).startswith('water'): y -= 1
        if y < -2: P(x, y + 1, z, 'seagrass')
log('lake')
# ================================================================ north-east: onsen (AFK)
house(66, 0, -72, 0, 6, 10, 2, 'cyan', TILE, 0, False); path([(66, -70), (66, -66)], 2, 'stone'); path([(66, -47), (62, -34), (44, -30), (30, -30)], 1.8, 'gravel')
rim_ = ndimage.binary_dilation(T.ONSEN, iterations=1) & ~T.ONSEN
for a, b in np.argwhere(rim_):
    x, z = a - C, b - C; P(x, 0, z, ROCK_M); 
    if RN.random() < .5 and not (abs(x - 66) < 3): P(x, 1, z, mix('andesite_slab[type=bottom]', 2, 'cobblestone_slab[type=bottom]', 1, 'stone', 1))
for x, z in ((60, -58), (70, -53), (66, -60)): P(x, -2, z, 'campfire[lit=false]') if False else None
lowwall(52, -78, 52, -42, 1); lowwall(80, -78, 80, -42, 1); lowwall(52, -42, 80, -42, 1, lambda x, z: 63 <= x <= 69); occ(50, 82, -84, -40); ft = Fr(66, 1, -42); torii(ft, 3, 6, 1, plaque=False); plate(ft, 2, 4, 5); label('onsen', ft, 0, 4, 0, '&#00FC99&lONSEN', '&fTake a break', 2.4, 1.1)
for x, z in ((56, -49), (76, -64)): cherry(x, z, 1)
toro(56, 1, -62); toro(76, 1, -48)
log('onsen')
# ================================================================ walls, gates, towers
bigwall()
for a in (-1, 1):
    for b in (-1, 1): yagura(a * 92, b * 92)
gate(0, 92, 0); gate(-92, 14, 1); gate(92, 14, 3)
for nm, gx, gz, gr in (('s', 0, 92, 0), ('w', -92, 14, 1), ('e', 92, 14, 3)):
    label('gate_' + nm + '_in', Fr(gx, 0, gz, gr + 2), 0, 7, 5, '&#FC0000&lPVP AREA', '&fPlayers can fight you behind this gate', 3.1, 1.2); label('gate_' + nm + '_out', Fr(gx, 0, gz, gr), 0, 7, 5, '&#00FC00&lSPAWN', '&fSafe zone', 3.1, 1.2)
hedge(-39, Z1 + 5, -33, Z1 + 5); hedge(33, Z1 + 5, 39, Z1 + 5); hedge(-20, Z1 + 5, -12, Z1 + 5); hedge(12, Z1 + 5, 20, Z1 + 5)
for q in (-1, 1):
    for ta, tb in ((-84, -54), (-44, -12), (12, 42), (54, 84)): hedge(ta, q * 89, tb, q * 89) if q > 0 else None
    for ta, tb in ((-84, -50), (-34, 2), (26, 50), (66, 84)): hedge(q * 89, ta, q * 89, tb)
log('walls')
exec(open('/home/claude/spawn2/ring.py').read())
# ================================================================ green inside
I2 = T.INN & (T.EDGE > 3)
sz_ = lambda: int(RN.choice(4, p=(.2, .4, .3, .1)))
def hanami(x, z):
    """cherry tree with paper lanterns on short chains"""
    s = sz_(); cherry(x, z, s); n = 0
    for k in range(12):
        an = k * 2.4; r = 1.5 + s * .8 + (k % 3) * .7; a, b = round(x + math.cos(an) * r), round(z + math.sin(an) * r); g_ = h(a, b) + 1
        for q in range(g_ + 3, g_ + 8):
            if air(a, q, b) and air(a, q - 1, b) and 'leaves' in Q(a, q + 1, b): P(a, q, b, 'iron_chain[axis=y]'); P(a, q - 1, b, 'lantern[hanging=true]'); n += 1; break
        if n > s: break
scatter(I2 & (T.X < 0), 14, 12, hanami, 4); scatter(I2 & (T.X > 0), 12, 12, hanami, 4)
scatter(I2, 14, 11, lambda x, z: pine(x, z, 1), 3); scatter(I2, 16, 12, lambda x, z: rock(x, z, 1.3 + RN.random()), 2); scatter(I2, 22, 12, lambda x, z: toro(x, h(x, z) + 1, z), 1)
green(I2 & ~OCC, .10, .02)
# nothing grows in front of the boards
for bx, bz, r_, w_b in ((-15, -4, 0, 5), (15, -4, 0, 5), (-15, 33, 2, 7), (15, 33, 2, 7), (-11, 73, 2, 4), (11, 73, 2, 4), (-18, 57, 2, 4)):
    fb = Fr(bx, 0, bz, r_)
    for a in range(-w_b - 1, w_b + 2):
        for b in range(1, 11):
            for q in range(1, 9):
                if 'leaves' in fb.q(a, q, b): fb.p(a, q, b, 'air')
log('green')
resolve(T)
# soften the steps of the mountain: slabs on rock, layers on snow
for a, b in np.argwhere(T.isl & (T.mt >= .02) & (T.DW > 1) & (T.mpd > 2.2) & (T.led > 7.5)):
    x, z = a - C, b - C; y = int(T.HT[a, b]); fr_ = float(T.hf[a, b]) - y + .5
    if T.WAT[a, b] > -90 or not air(x, y + 1, z) or not any(T.HT[a + i, b + j] > y for i, j in DIR.values()): continue
    q = Q(x, y, z)
    if q == 'snow_block' and fr_ > .12: P(x, y + 1, z, f'snow[layers={max(1, min(7, round(fr_ * 8)))}]')
    elif q in ('stone', 'andesite', 'tuff', 'cobbled_deepslate') and fr_ > .5: P(x, y + 1, z, q + '_slab[type=bottom]')
finish()
# hand-made changes of the builders (Globetroper42 on the test server, 25 Dec: main torii and market torii)
bad_ = 0
for x, y, z, old_, new_ in json.load(open('/home/claude/spawn2/builder.json')):
    if base(Q(x, y, z)) != base(old_): bad_ += 1
    P(x, y, z, new_)
log('builders', bad_, 'blocks were different before')
save(); json.dump(dict(signs=SIGNS, npcs=NPCS), open('/home/claude/spawn2/out/setup.json', 'w'), ensure_ascii=False, indent=0); log('saved', len(V.palette), int((V.v > 0).sum()))
