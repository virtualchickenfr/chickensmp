import numpy as np, json, gzip, struct, os
v = np.load('/home/claude/spawn2/out/vol.npy'); p = json.load(open('/home/claude/spawn2/out/pal.json')); assert p[0] == 'minecraft:air'
d = '/home/claude/srv-studio/plugins/SpawnBuild'; os.makedirs(d, exist_ok=True)
with gzip.open(d + '/spawn2.vol.gz', 'wb', 4) as f:
    f.write(struct.pack('>iiii', *v.shape, len(p))); [f.write(struct.pack('>H', len(s.encode())) + s.encode()) for s in p]; f.write(np.ascontiguousarray(v).astype('>u2').tobytes())
print(os.path.getsize(d + '/spawn2.vol.gz'))
