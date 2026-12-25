"""Materials: markers in the volume become real blocks here. One main block with soft patches of nearly the same colour, walls get cleaner and lighter towards the top (no per-block confetti)."""
import sys, numpy as np
from scipy import ndimage
from base import *
WALL_M, PAVE_M, ROCK_M, MTN_M, GRAV_M, WILD_M, EDGE_M, FLOOR_M, SIDE_M = 'stone_mk_wall', 'stone_mk_pave', 'stone_mk_rock', 'stone_mk_mtn', 'gravel_mk', 'dirt_mk_wild', 'dirt_mk_edge', 'stone_mk_plaza', 'stone_mk_side'
MKP = {'stone': PAVE_M, 'gravel': GRAV_M, 'wild': WILD_M}
def noise(p, g, seed):
    """soft value noise 0..1 at the points p (n,3)"""
    r = np.random.default_rng(seed); s = [int(n / g) + 4 for n in (W, H, L)]; q = p / g; i = q.astype(int); f = q - i; f = f * f * (3 - 2 * f); a = r.random(s, np.float32); o = 0
    for c in range(8):
        d = [(c >> k) & 1 for k in range(3)]; w = 1
        for k in range(3): w = w * (f[:, k] if d[k] else 1 - f[:, k])
        o = o + w * a[i[:, 0] + d[0], i[:, 1] + d[1], i[:, 2] + d[2]]
    return np.clip((o - .5) * 1.7 + .5, 0, 1)
def resolve(T):
    v = V.v; ids = {q: V.index.get('minecraft:' + q) for q in (WALL_M, PAVE_M, ROCK_M, MTN_M, GRAV_M, WILD_M, EDGE_M, FLOOR_M, SIDE_M)}
    gm = ndimage.minimum_filter(np.where(T.isl, T.HT, 99), 9); 
    def put(name, fn):
        i = ids[name]
        if i is None: return
        c = np.argwhere(v == i)
        if not len(c): return
        p = c.astype(np.float32); n1, n2 = noise(p, 5.5, 3) * .7 + noise(p, 2.4, 4) * .3, noise(p, 4.0, 9)
        up = v[c[:, 0], np.minimum(c[:, 1] + 1, H - 1), c[:, 2]]; y = c[:, 1] - G; o = fn(c, y, n1, n2, up == 0); s = np.empty(len(c), np.uint16)
        for q in set(o.tolist()): s[o == q] = V.id(q)
        v[c[:, 0], c[:, 1], c[:, 2]] = s
    def pickw(conds, default):
        o = np.full(len(conds[0][0]), default, object)
        for m, q in reversed(conds): o[m] = q
        return o
    def wall(c, y, a, b, up):
        g = gm[c[:, 0], c[:, 2]]; t = y - np.where(g > 90, 0, g) + (a - .5) * 5
        return pickw([(t < .6, 'mossy_cobblestone'), ((t < 3.2) & (b > .74), 'mossy_cobblestone'), (t < 3.2, 'cobblestone'), ((t < 6) & (b > .72), 'cobblestone'), ((t < 6) & (b < .2), 'mossy_stone_bricks'), (b > .78, 'polished_andesite')], 'stone_bricks')
    def pave(c, y, a, b, up): return pickw([(a > .66, 'andesite'), (b > .86, 'stone_bricks')], 'polished_andesite')
    def rock(c, y, a, b, up): return pickw([(up & (b > .55), 'moss_block'), (b > .74, 'mossy_cobblestone'), (a > .64, 'andesite'), (a < .2, 'tuff')], 'stone')
    def mtn(c, y, a, b, up):
        k = np.floor((y + 7 * a + 2.5 * b) / 4.5).astype(int) % 4; return pickw([((b < .16), 'cobbled_deepslate'), (k == 0, 'tuff'), (k == 1, 'andesite'), (k == 2, 'stone')], 'tuff')
    def grav(c, y, a, b, up): return pickw([(a > .7, 'andesite'), (b < .16, 'coarse_dirt')], 'gravel')
    def wild(c, y, a, b, up): return pickw([(a > .62, 'coarse_dirt'), (b > .84, 'gravel'), (~up, 'dirt')], 'dirt_path')
    def edge(c, y, a, b, up): return pickw([(~up, 'dirt'), (a > .55, 'coarse_dirt')], 'gravel')
    def plaza(c, y, a, b, up): return pickw([(a > .68, 'andesite')], 'polished_andesite')
    def side(c, y, a, b, up): return pickw([(a > .62, 'cobblestone'), (b > .78, 'andesite')], 'stone_bricks')
    for n, f in ((WALL_M, wall), (PAVE_M, pave), (ROCK_M, rock), (MTN_M, mtn), (GRAV_M, grav), (WILD_M, wild), (EDGE_M, edge), (FLOOR_M, plaza), (SIDE_M, side)): put(n, f)
