"""mesh for the live page: every visible face with baked sun and sky light -> live/spawn.bin (gzip)"""
import numpy as np, json, subprocess, gzip, os, table
from PIL import Image
v = np.load('out/vol.npy'); pal = json.load(open('out/pal.json')); np.ascontiguousarray(v).tofile('/tmp/s2.bin'); table.write(pal, '/tmp/s2.txt')
L = [(table.boxes(p) or ([] if 'air' in p else [[0, 0, 0, 1, 1, 1, 200, 200, 200, 200, 200, 200, 1, 0]]))[:12] for p in pal]
cols = []
for p, b in zip(pal, L):
    for q in b:
        for c in (q[6:9], q[9:12]): cols.append((*[int(min(255, z)) for z in c], 255 if q[12] > .99 or 'water' in p else int(q[12] * 200), int(q[13] * 255)))
a = np.array(cols, float); w = a * np.array([1, 1, 1, .7, .7]); uq, inv = np.unique(np.round(a / 4), axis=0, return_inverse=True); inv = inv.ravel()
cen = np.array([a[inv == i].mean(0) for i in range(len(uq))]); idx = np.arange(len(uq))
while len(cen) > 255:      # merge the closest pair
    d = ((cen[:, None] - cen[None]) ** 2 * np.array([1, 1, 1, 4, 4])).sum(-1); d[np.arange(len(cen)), np.arange(len(cen))] = 1e9; i, j = np.unravel_index(d.argmin(), d.shape); i, j = min(i, j), max(i, j); cen[i] = (cen[i] + cen[j]) / 2; cen = np.delete(cen, j, 0); idx = np.where(idx == j, i, np.where(idx > j, idx - 1, idx))
ci = idx[inv].astype(np.uint8); ci.tofile('/tmp/s2.ci')
np.array([1 if 'leaves' in p and 'bamboo' not in p else 2 if p.startswith('minecraft:water[') else 0 for p in pal], np.uint8).tofile('/tmp/s2.kind')
print(len(cen), 'colours', subprocess.check_output(['./bake', '/tmp/s2.bin', *map(str, v.shape), '/tmp/s2.txt', '/tmp/s2.ci', '/tmp/s2.kind', '215', '38', '/tmp/s2.mesh']).decode())
t = np.zeros((256, 5), np.uint8); t[:len(cen)] = np.clip(cen, 0, 255); raw = t.tobytes() + open('/tmp/s2.mesh', 'rb').read()
# split the 8 byte records into byte planes: much smaller after gzip
h = 256 * 5 + 16; n = np.frombuffer(raw[256 * 5:h], '<i4')[3]; cnt = np.frombuffer(raw[h:h + 4 * n], '<i4'); rec = np.frombuffer(raw[h + 4 * n:], '<u4').reshape(-1, 2)
tile = np.repeat(np.arange(n), cnt); d = (rec[:, 0] >> 26) & 7; o = np.lexsort((rec[:, 0] & 0x1fff, rec[:, 1] & 0xfff, d, tile)); rec = rec[o]; c6 = np.zeros((n, 6), '<i4'); np.add.at(c6, (tile, d), 1)
out = gzip.compress(raw[:h] + c6.tobytes() + rec.astype('<u4').view(np.uint8).reshape(-1, 8).T.tobytes(), 9); open('live/spawn.bin', 'wb').write(out); print(len(rec), 'faces', len(out) / 1e6, 'MB')
