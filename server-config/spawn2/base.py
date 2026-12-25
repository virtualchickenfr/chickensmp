"""Engine for the Japanese spawn: volume, terrain helpers, roofs, connections (stairs, walls, fences, panes)."""
import sys, json, math, numpy as np
sys.path.insert(0, '/home/claude/mainwt/dungeon-plugin/tools')
from kit import fbm, Volume
from scipy import ndimage
W = L = 400; H = 224; C = 200; G = 86
V = Volume(W, H, L); R = np.random.default_rng(11)
def P(x, y, z, s):
    X, Y, Z = int(x) + C, int(y) + G, int(z) + C
    if 0 <= X < W and 0 <= Y < H and 0 <= Z < L: V.v[X, Y, Z] = V.id(s)
def Q(x, y, z):
    X, Y, Z = int(x) + C, int(y) + G, int(z) + C
    return V.palette[V.v[X, Y, Z]][10:] if 0 <= X < W and 0 <= Y < H and 0 <= Z < L else 'air'
def base(s): return s.split('[')[0]
def air(x, y, z): return Q(x, y, z) == 'air'
def PA(x, y, z, s):
    if air(x, y, z): P(x, y, z, s)
def F(x0, y0, z0, x1, y1, z1, s):
    a = sorted((x0, x1)); b = sorted((y0, y1)); c = sorted((z0, z1))
    V.v[int(a[0]) + C:int(a[1]) + C + 1, int(b[0]) + G:int(b[1]) + G + 1, int(c[0]) + C:int(c[1]) + C + 1] = V.id(s)
def pick(*o): return o[int(sys.modules['base'].R.integers(len(o)))]
def mix(*o):  # ('stone',5,'andesite',2 …)
    n, w = o[::2], np.array(o[1::2], float); return n[int(np.searchsorted(np.cumsum(w), sys.modules['base'].R.random() * w.sum()))]
DIR = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
OPP = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}
CCW = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}
CW = {v: k for k, v in CCW.items()}

class Mat:
    """block family: full, slab, stairs, wall"""
    def __init__(s, full, slab=None, stairs=None, wall=None, rim=None, ridge=None): s.full, s.slab, s.stairs, s.wall, s.rim, s.ridge = full, slab, stairs, wall, rim, ridge
def fam(n, full=None): return Mat(full or n, n + '_slab', n + '_stairs', n + '_wall')
# roofs: the edge and the ridge are another material than the surface
COPPER = Mat('waxed_oxidized_cut_copper', 'waxed_oxidized_cut_copper_slab', 'waxed_oxidized_cut_copper_stairs', 'waxed_oxidized_cut_copper', fam('dark_prismarine'), 'dark_prismarine')
TILE = Mat('deepslate_tiles', 'deepslate_tile_slab', 'deepslate_tile_stairs', 'deepslate_tile_wall', fam('polished_deepslate'), 'polished_andesite')
THATCH = Mat('mud_bricks', 'mud_brick_slab', 'mud_brick_stairs', 'mud_brick_wall', fam('spruce', 'spruce_planks'), 'dark_oak_planks')
BLACK = Mat('polished_blackstone', 'polished_blackstone_slab', 'polished_blackstone_stairs', 'polished_blackstone_wall')
DARK = Mat('dark_oak_planks', 'dark_oak_slab', 'dark_oak_stairs', 'dark_oak_fence')

def prof(n, kind='temple'):
    """height (half blocks) over the distance from the eave: flat at the eave, steep at the ridge"""
    st = {'temple': [1, 1, 1, 2, 1, 2, 2, 2, 2, 3, 2, 3, 3], 'castle': [1, 1, 2, 1, 2, 2, 2, 2, 2, 3, 3], 'house': [1, 1, 2, 1, 2, 2, 1, 2, 2, 2], 'flat': [1, 0, 1, 1, 1, 1, 1, 1], 'steep': [1, 2, 2, 2, 2, 3, 3, 3]}[kind]
    o = [0]
    for i in range(n + 2): o.append(o[-1] + (st[i] if i < len(st) else st[-1]))
    return o

def lay(T, x0, z0, M_, rim=None):
    """T[x,z] = top surface in half blocks (−1 = nothing). Places slabs, stairs and full blocks without holes."""
    n, k = T.shape
    for i in range(n):
        for j in range(k):
            t = T[i, j]
            if t < -900: continue
            m = M_.rim if rim is not None and M_.rim and rim[i, j] else M_
            nb = {}
            for d, (dx, dz) in DIR.items():
                a, b = i + dx, j + dz
                nb[d] = T[a, b] if 0 <= a < n and 0 <= b < k and T[a, b] > -900 else None
            low = min([q for q in nb.values() if q is not None and q < t] or [t - 1])
            x, z = x0 + i, z0 + j
            up = max((q, d) for d, q in nb.items() if q is not None) if any(q is not None for q in nb.values()) else (t, 'north')
            down = [d for d, q in nb.items() if q is None or q <= t - 2]
            if t % 2: top = (t - 1) // 2; P(x, top, z, m.slab + '[type=bottom]')
            else:
                top = t // 2 - 1
                if down and up[0] >= t and up[0] > t - 1 and nb.get(OPP[up[1]], None) in (None,) or (down and up[0] > t):
                    P(x, top, z, f'{m.stairs}[facing={up[1]},half=bottom]')
                elif down and all(q is not None and q < t for q in [nb[d] for d in down]) and len(down) == 1 and up[0] >= t:
                    P(x, top, z, f'{m.stairs}[facing={OPP[down[0]]},half=bottom]')
                else: P(x, top, z, m.full)
            for y in range(low // 2, top): P(x, y, z, m.full)

def roof(x0, x1, z0, z1, y, m, kind='hip', axis='x', gable=None, pk='temple', lift=3, wallm='white_concrete', beam='dark_oak_planks', ridge=None, orn=None, cap=None, hole=None, hipline=True):
    """footprint incl. overhang; y = level of the eave (block y). kinds: hip, irimoya, gable. hole = keep only `hole` rows from the eave (skirt roof)."""
    n, k = x1 - x0 + 1, z1 - z0 + 1; nn = max(n, k); pf = prof(nn, pk); T = np.full((n, k), -999)
    I, J = np.meshgrid(np.arange(n), np.arange(k), indexing='ij'); dx = np.minimum(I, n - 1 - I); dz = np.minimum(J, k - 1 - J)
    a, b = (dx, dz) if axis == 'x' else (dz, dx)     # a along the ridge, b across
    pfa = np.array(pf)
    hip = pfa[np.minimum(a, b)] + 1 + 2 * y
    if lift: hip = hip + np.where(np.minimum(a, b) <= 1, np.maximum(0, lift - (a + b) // 1), 0)
    if hipline and kind != 'gable': hip = hip + ((a == b) & (a > 1) & (a < (gable if kind == 'irimoya' else min(n, k) // 2)))
    if kind == 'gable': T = pfa[b] + 1 + 2 * y; T = T + np.where(a == 0, 1, 0)
    else: T = hip.copy()
    if kind == 'irimoya': T = np.where((a > gable) & (b >= gable), -999, T)
    if hole is not None: T = np.where(np.minimum(a, b) < hole, T, -999)
    out = (I == 0) | (I == n - 1) | (J == 0) | (J == k - 1); lay(T, x0, z0, m, out)
    top = T.max()
    if kind == 'irimoya':
        g = gable; U = np.where((a >= g - 1) & (b >= g - 1), pfa[b] + 1 + 2 * y, -999); U = np.where((a == g - 1) & (U > -900), U + 1, U)
        # gable walls first, then the upper roof
        for i in range(n):
            for j in range(k):
                if a[i, j] == g and U[i, j] > -900:
                    lo = (hip[i, j]) // 2
                    for yy in range(lo, U[i, j] // 2):
                        mid = b[i, j] == b.max(); P(x0 + i, yy, z0 + j, beam if mid or yy == lo else wallm)
        lay(np.where(U > -900, U, -999), x0, z0, m, a == g - 1); top = U.max()
    if kind != 'gable' and kind != 'irimoya' or hole is not None:
        if hole is not None: return top // 2
    # ridge
    rid = (T if kind != 'irimoya' else U); mx = b.max(); cells = [(i, j) for i in range(n) for j in range(k) if b[i, j] == mx and rid[i, j] > -900 and (kind != 'hip' or a[i, j] >= mx)]
    amin = min(a[i, j] for i, j in cells); ridge = ridge or m.ridge or m.full; yb = 0
    for i, j in cells:
        yy = (int(rid[i, j]) + 1) // 2; yb = max(yb, yy)
        if rid[i, j] % 2: P(x0 + i, yy - 1, z0 + j, m.full)
        P(x0 + i, yy, z0 + j, ridge)
        if a[i, j] == amin:
            P(x0 + i, yy + 1, z0 + j, orn or ridge)
            if cap: P(x0 + i, yy + 2, z0 + j, cap)
    return yb

def dormer(cx, z, half, y, m, face, depth, pk='steep', wallm='white_concrete', beam='dark_oak_planks'):
    """chidori gable: triangle on a skirt roof. face = direction it looks to, z = outer line."""
    pf = prof(half + 1, pk); dx, dz = DIR[face]
    for d in range(depth):
        for o in range(-half, half + 1):
            t = 2 * y + 1 + pf[half - abs(o)] + (1 if d == 0 else 0); ox, oz = (cx + o, z - dz * d) if dz else (z - dx * d, cx + o)
            yy = (t - 1) // 2 if t % 2 else t // 2 - 1; up = ('east' if o < 0 else 'west') if dz else ('south' if o < 0 else 'north')
            if d == 1 and o not in (-half, half):
                for q in range(y, yy): P(ox, q, oz, beam if o == 0 or q == y else wallm)
            if d > 1:
                for q in range(yy - 1, yy): PA(ox, q, oz, m.full)
            P(ox, yy, oz, m.full if o == 0 else (m.slab + '[type=bottom]' if t % 2 else f'{m.stairs}[facing={up},half=bottom]'))
            if o == 0: P(ox, yy + 1, oz, m.slab + '[type=bottom]')

def finish():
    """stairs shapes, fence / wall / pane / bars connections, double plants stay as they are"""
    pal = [p[10:] for p in V.palette]; b = [base(p) for p in pal]
    solid = np.array([not any(k in q for k in ('air', 'slab', 'stairs', 'fence', 'wall', 'pane', 'bars', 'lantern', 'chain', 'leaves', 'petals', 'grass', 'fern', 'water', 'bamboo', 'carpet', 'trapdoor', 'door', 'banner', 'rod', 'candle', 'button', 'sign', 'azalea', 'lily', 'vine', 'flower', 'bush', 'tulip', 'litter', 'campfire', 'snow', 'portal', 'torch', 'lava', 'bell', 'shroom_', 'dripleaf', 'rail', 'ladder', 'scaffold', 'pot', 'seagrass', 'kelp', 'sugar', 'wheat', 'chest', 'anvil', 'lectern', 'grindstone', 'stonecutter')) or q in ('grass_block', 'snow_block', 'red_nether_bricks') for q in b])
    def more():
        for p in V.palette[len(pal):]: pal.append(p[10:]); b.append(base(p[10:])); so_.append(b[-1] == 'x')
    so_ = list(solid)
    def st(x, y, z):
        i = V.v[x, y, z] if 0 <= x < W and 0 <= y < H and 0 <= z < L else 0; return pal[i], b[i], so_[i]
    def pr(s): return dict(k.split('=') for k in s[:-1].split('[')[1].split(',')) if '[' in s else {}
    cs = np.isin(V.v, [i for i, q in enumerate(b) if q.endswith('_stairs')]); out = []
    for x, y, z in np.argwhere(cs):
        s, n, _ = st(x, y, z); p = pr(s); f, h = p['facing'], p['half']
        def sta(d):
            q, m, _ = st(x + DIR[d][0], y, z + DIR[d][1]); return pr(q) if m.endswith('_stairs') else None
        def can(d): q = sta(d); return q is None or q['facing'] != f or q['half'] != h
        sh = 'straight'; q = sta(f); r = sta(OPP[f]); ax = lambda d: d in ('north', 'south')
        if q and q['half'] == h and ax(q['facing']) != ax(f) and can(OPP[q['facing']]): sh = 'outer_left' if q['facing'] == CCW[f] else 'outer_right'
        elif r and r['half'] == h and ax(r['facing']) != ax(f) and can(r['facing']): sh = 'inner_left' if r['facing'] == CCW[f] else 'inner_right'
        out.append((x, y, z, f'{n}[facing={f},half={h},shape={sh},waterlogged={p.get("waterlogged", "false")}]'))
    for x, y, z, s in out: V.v[x, y, z] = V.id(s)
    more()
    fen = [i for i, q in enumerate(b) if q.endswith('_fence') or q.endswith('_pane') or q == 'iron_bars' or q.endswith('_bars') or (q.endswith('_wall') and 'banner' not in q)]; out = []
    for x, y, z in np.argwhere(np.isin(V.v, fen)):
        s, n, _ = st(x, y, z); p = pr(s); c = {}
        kind = 'fence' if n.endswith('_fence') else 'wall' if n.endswith('_wall') else 'pane'
        for d, (dx, dz) in DIR.items():
            q, m, so = st(x + dx, y, z + dz)
            if kind == 'fence': k = so or m.endswith('_fence') or (m.endswith('_fence_gate') and (pr(q)['facing'] in ('north', 'south')) != (d in ('north', 'south')))
            elif kind == 'pane': k = so or m.endswith('_pane') or m.endswith('_bars') or m.endswith('_wall')
            else: k = so or (m.endswith('_wall') and 'banner' not in m) or m.endswith('_pane') or m == 'iron_bars'
            if m.endswith('_stairs'): k = pr(q)['facing'] == OPP[d] or k if False else (pr(q)['facing'] == OPP[d])
            c[d] = k
        wl = p.get('waterlogged', 'false')
        if kind == 'wall':
            au, ab, aso = st(x, y + 1, z); up = not ((c['north'] and c['south'] and not c['east'] and not c['west']) or (c['east'] and c['west'] and not c['north'] and not c['south'])) or (au != 'air' and not aso and not ab.endswith('_slab') and not ab.endswith('stairs')) 
            tall = aso or ab.endswith('_wall') and False or ab.endswith('stairs') or ab.endswith('_slab')
            s = f'{n}[' + ','.join(f'{d}={("tall" if tall else "low") if c[d] else "none"}' for d in ('east', 'north', 'south', 'west')) + f',up={str(bool(up)).lower()},waterlogged={wl}]'
        else: s = f'{n}[' + ','.join(f'{d}={str(bool(c[d])).lower()}' for d in ('east', 'north', 'south', 'west')) + f',waterlogged={wl}]'
        out.append((x, y, z, s))
    for x, y, z, s in out: V.v[x, y, z] = V.id(s)

def save():
    V.compact(); np.save('/home/claude/spawn2/out/vol.npy', V.v); json.dump(V.palette, open('/home/claude/spawn2/out/pal.json', 'w'))
