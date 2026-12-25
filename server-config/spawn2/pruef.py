"""cuts parts out of the spawn, saves them as .schem and runs the checker of the minecraft-bauen skill on each"""
import sys, json, subprocess, numpy as np
sys.path.insert(0, '/home/claude/mainwt/dungeon-plugin/tools')
from kit import Volume
SK = open('/tmp/s2/skilldir').read().strip() + '/minecraft-bauen/scripts/pruef.js'; v = np.load('out/vol.npy', mmap_mode='r'); pal = json.load(open('out/pal.json')); C, G = 200, 86
PARTS = {'burg': (-42, 42, 0, 95, -91, -36), 'markt': (22, 90, 0, 26, -9, 37), 'halle': (31, 75, 0, 40, 36, 84), 'suedtor': (-14, 14, 0, 30, 82, 104), 'pagode': (-78, -50, 6, 70, -48, -18), 'teehaus': (-52, -32, -7, 22, 64, 84), 'platz': (-30, 30, 0, 24, -14, 42), 'rtp': (-16, 16, 0, 16, 40, 80), 'onsen': (50, 82, -3, 20, -86, -40), 'mauer': (-70, -20, 0, 26, 84, 100), 'lager': (-46, -2, 0, 24, 124, 168), 'tempel': (-158, -122, 0, 34, -30, 6), 'friedhof': (-128, -96, 0, 22, -140, -100), 'arena': (114, 162, -8, 20, -74, -26), 'muehle': (-140, -106, -4, 24, 116, 140), 'hain': (112, 136, -2, 16, 104, 126), 'berg': (-12, 100, -2, 80, -194, -99)}
for n in sys.argv[1:] or PARTS:
    a, b, c, d, e, f = PARTS[n]; s = np.array(v[a + C:b + C + 1, c + G:d + G + 1, e + C:f + C + 1]); q = Volume(*s.shape); q.v = s.astype(np.uint16); q.palette = list(pal); q.index = {p: i for i, p in enumerate(pal)}; q.compact(); q.save_schem(f'/tmp/s2/{n}.schem', 4671)
    r = subprocess.run(['node', '--max-old-space-size=3000', SK, f'/tmp/s2/{n}.schem'], capture_output=True, text=True); print('==', n, (a, c, e)); print('\n'.join(l[:330] for l in (r.stdout + r.stderr).splitlines() if not l.startswith('Material')))
