"""who can be reached on foot from the spawn point (steps, jumps of one block, no ladders)"""
import json, numpy as np, table, collections
C, G = 200, 86; v = np.load('out/vol.npy'); pal = json.load(open('out/pal.json')); W, H, L = v.shape
NO = ('grass', 'fern', 'petals', 'tulip', 'bluet', 'daisy', 'lily_of', 'allium', 'lantern', 'chain', 'portal', 'bush', 'dripleaf', 'ladder', 'seagrass', 'candle', 'air', 'light', 'rod')
top = np.zeros(len(pal)); wat = np.zeros(len(pal), bool)
for i, p in enumerate(pal):
    n = p[10:].split('[')[0]
    if n == 'water' or 'waterlogged=true' in p and 'slab' not in n: wat[i] = n == 'water'; top[i] = 0; continue
    if any(k in n for k in NO) and n not in ('grass_block', 'orange_stained_glass'): continue
    b = table.boxes(p) or [[0, 0, 0, 1, 1, 1]]; top[i] = max(q[4] for q in b); 
    if n.endswith('_fence') or n.endswith('_wall') or n.endswith('fence_gate'): top[i] = 1.5
    if n.endswith('stairs'): top[i] = 1
bot = np.array([.5 if 'type=top' in p else 0 for p in pal])
def floors(x, z):
    """standing heights in a column"""
    out = []; col = v[x, :, z]; t = top[col]
    for y in range(H - 3):
        if t[y] > 0:
            s = y + t[y]
            if s > y + 1.2: continue
            c = int(np.ceil(s)); ok = all(t[q] == 0 or q + bot[col[q]] >= s + 1.8 for q in range(c if s > y + .99 else y + 1, min(H, int(s + 1.8) + 1)))
            if ok: out.append(s)
        elif wat[col[y]] and not wat[col[y + 1]] and t[y + 1] == 0: out.append(y + .9)
    return out
FL = {}
def fl(x, z):
    if (x, z) not in FL: FL[(x, z)] = floors(x, z) if 0 <= x < W and 0 <= z < L else []
    return FL[(x, z)]
st = (C, C + 14, min(fl(C, C + 14), key=lambda q: abs(q - G - 1))); seen = {st}; dq = collections.deque([st])
while dq:
    x, z, y = dq.popleft()
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for s in fl(x + a, z + b):
            if s - y <= 1.05 and y - s <= 3.5:
                k = (x + a, z + b, s)
                if k not in seen: seen.add(k); dq.append(k)
R = np.full((W, L), -1.)
for x, z, y in seen: R[x, z] = max(R[x, z], y)
np.save('out/reach.npy', R)
def near(x, z, y, r=2): return any(abs(a - C - x) <= r and abs(b - C - z) <= r and abs(s - G - y) < 1.6 for a, b, s in S2.get((int(x) // 8, int(z) // 8), []))
S2 = collections.defaultdict(list)
for a, b, s in seen:
    for i in (-1, 0, 1):
        for j in (-1, 0, 1): S2[((a - C) // 8 + i, (b - C) // 8 + j)].append((a, b, s))
import sys
TG = {'camp': (-24, 142, -1), 'temple': (-137, -12, 9), 'graves': (-112, -112, 4), 'arena': (138, -50, -5), 'grove': (124, 118, -4), 'mill': (-117, 129, 0), 'view': (-56, -157, -1), 'command tent': (-24, 157, -1), 'castle hall': (0, -66, 17), 'castle yard': (20, -44, 7), 'garden pavilion': (33, -83, 7), 'kura': (-32, -50, 8), 'mountain shrine': (41, -120, 47), 'fall bridge': (76, -137, 27), 'dungeon portal': (-26, -43, 1), 'event portal': (26, -43, 1), 'pagoda': (-64, -34, 12), 'rtp': (0, 62, 3), 'crates hall': (53, 60, 3), 'shop 1': (33, 5, 1), 'shop 8': (78, 23, 1), 'pier': (-38, 52, 1), 'teahouse': (-42, 74, 2), 'old cherry': (-60, 62, 1), 'onsen': (66, -65, 1), 'gate south out': (0, 104, 2), 'gate west out': (-104, 14, 2), 'gate east out': (100, 14, 2), 'sumo': (48, 142, 3), 'bamboo': (118, 112, 2), 'north bridge': (112, -102, 3), 'river bridge': (-115, 81, 2)}
hs = {k: near(*v_) or [round(R[int(v_[0]) + C, int(v_[1]) + C] - G, 1)] for k, v_ in TG.items()}
print({k: v_ for k, v_ in hs.items()}); print('reached columns', int((R >= 0).sum()), 'top', max(s for _, _, s in seen) - G)
mt = [(a - C, b - C, s - G) for a, b, s in seen if s - G > 45 and abs(a - C - 46) < 20]; print('mountain top reached', len(mt))
