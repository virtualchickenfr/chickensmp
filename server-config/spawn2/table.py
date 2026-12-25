"""Block table for the preview renderer: boxes + mean colours straight from the vanilla block models."""
import json, os, functools, numpy as np
from PIL import Image
A = '/home/claude/art/mc/assets/minecraft'
GRASS = (136, 187, 103); FOL = (107, 169, 65); WATER = (63, 118, 228)
def rl(s): return s.split(':')[-1]
@functools.lru_cache(None)
def model(n):
    p = f'{A}/models/{rl(n)}.json'
    if not os.path.exists(p): return {}, []
    j = json.load(open(p)); t, e = ({}, []) if 'parent' not in j or 'builtin' in j['parent'] else model(j['parent'])
    t = dict(t); t.update({k: (v if isinstance(v, str) else v.get('sprite', '')) for k, v in j.get('textures', {}).items()}); return t, j.get('elements', e)
@functools.lru_cache(None)
def mean(t):
    p = f'{A}/textures/{rl(t)}.png'
    if not os.path.exists(p): return (200, 0, 200, 1)
    a = np.asarray(Image.open(p).convert('RGBA'), float); a = a[:a.shape[1]]; al = a[..., 3:] / 255
    s = al.sum(); return (*(((a[..., :3] / 255) ** 2.2 * al).sum((0, 1)) / max(s, 1e-6)) ** (1 / 2.2) * 255, s / al.size)
def parse(s):
    s = s.replace('minecraft:', ''); b, p = (s[:-1].split('[') if '[' in s else (s, '')); return b, dict(k.split('=') for k in p.split(',') if k)
def match(w, p):
    if 'OR' in w: return any(match(x, p) for x in w['OR'])
    if 'AND' in w: return all(match(x, p) for x in w['AND'])
    return all(p.get(k, 'false' if v in ('true', 'false', 'none|low') else '') in str(v).lower().split('|') for k, v in w.items())
def rot(b, x, y):
    lo, hi = np.array(b[:3], float) - 8, np.array(b[3:], float) - 8
    for _ in range((x // 90) % 4): lo, hi = np.array([lo[0], lo[2], -lo[1]]), np.array([hi[0], hi[2], -hi[1]])   # y->z ...
    for _ in range((y // 90) % 4): lo, hi = np.array([-lo[2], lo[1], lo[0]]), np.array([-hi[2], hi[1], hi[0]])
    l, h = np.minimum(lo, hi) + 8, np.maximum(lo, hi) + 8; return [*(l / 16), *(h / 16)]
GLOW = {'lantern': 1, 'soul_lantern': 1, 'shroomlight': 1, 'ochre_froglight': 1, 'pearlescent_froglight': 1, 'verdant_froglight': 1, 'sea_lantern': 1, 'glowstone': 1, 'campfire': 1, 'nether_portal': 1, 'jack_o_lantern': 1, 'end_rod': 1, 'candle': 1, 'copper_lantern': 1}
def boxes(state):
    b, p = parse(state)
    if b in ('air', 'barrier', 'light', 'cave_air'): return []
    if b == 'water': return [[0, 0, 0, 1, .89 if p.get('level', '0') == '0' else 1, 1, *WATER, *WATER, .72, 0]]
    if b == 'lava': return [[0, 0, 0, 1, .9, 1, 230, 110, 20, 230, 110, 20, 1, 1]]
    if b.endswith('_banner'):
        c = mean('block/' + b.replace('_wall', '').replace('_banner', '_wool'))[:3]
        return [[.4, 0, .4, .6, 1, .6, *c, *c, 1, 0]] if '_wall' not in b else [[.05, 0, .4, .95, 1, .6, *c, *c, 1, 0]]
    if b.endswith('shulker_box'): c = mean('block/' + b.replace('_shulker_box', '_concrete'))[:3]; return [[0, 0, 0, 1, 1, 1, *c, *c, 1, 0]]
    if b == 'decorated_pot': return [[.1, 0, .1, .9, 1, .9, 150, 85, 60, 140, 80, 56, 1, 0]]
    if b in ('chest', 'trapped_chest', 'ender_chest'): c = (165, 118, 50) if b != 'ender_chest' else (25, 50, 50); return [[.06, 0, .06, .94, .88, .94, *c, *c, 1, 0]]
    if b.endswith('_skull') or b.endswith('_head'): c = (60, 60, 60) if 'wither' in b else (205, 205, 200); return [[.25, 0, .25, .75, .5, .75, *c, *c, 1, 0]]
    f = f'{A}/blockstates/{b}.json'
    if not os.path.exists(f): return None
    j = json.load(open(f)); V = []
    if 'variants' in j:
        for k, v in j['variants'].items():
            if all(p.get(x.split('=')[0], None) == x.split('=')[1] for x in k.split(',') if x): V.append(v); break
        else: V.append(next(iter(j['variants'].values())))
    else: V = [m['apply'] for m in j['multipart'] if 'when' not in m or match(m['when'], p)]
    out = []
    for v in V:
        v = v[0] if isinstance(v, list) else v; t, el = model(v['model'])
        def tx(r):
            n = 0
            while r.startswith('#') and n < 9: r = t.get(r[1:], ''); n += 1
            return r
        for e in el:
            fc = e.get('faces', {}); tint = any('tintindex' in q for q in fc.values())
            def col(names):
                for n in names:
                    if n in fc:
                        c = list(mean(tx(fc[n]['texture'])))
                        if 'tintindex' in fc[n] and b not in ('cherry_leaves',):
                            g = (97, 153, 97) if b == 'spruce_leaves' else GRASS
                            c[:3] = [c[i] * g[i] / 255 for i in range(3)]
                        return c
                return None
            up = col(['up', 'north', 'south', 'east', 'west', 'down']) or [200, 0, 200, 1]; sd = col(['north', 'east', 'south', 'west', 'up']) or up
            if b == 'grass_block' and v['model'].endswith('grass_block') and not tint: pass
            cross = 'rotation' in e and e['rotation'].get('angle', 0) not in (0,)
            x = rot([*e['from'], *e['to']], v.get('x', 0), v.get('y', 0))
            al = min(up[3], sd[3])
            if cross: x = [.15, x[1], .15, .85, x[4], .85]; al = .35 if al < .9 else al
            elif min(x[3] - x[0], x[4] - x[1], x[5] - x[2]) < .01 and al < .9: al = al * .8
            for i in range(3):
                if x[i + 3] - x[i] < .02: x[i] = max(0, x[i] - .01); x[i + 3] = min(1, x[i + 3] + .01)
            out.append([*x, *up[:3], *sd[:3], min(1, al if al < .97 else 1), GLOW.get(b, 0)])
            if cross: return out
    if b == 'grass_block': out = [o for o in out[:1]]; out[0][6:9] = [c * 1 for c in np.array(mean('block/grass_block_top')[:3]) * np.array(GRASS) / 255]
    if b in ('lantern', 'soul_lantern', 'copper_lantern'):
        y = .06 if p.get('hanging') == 'true' else 0; c = (255, 190, 90) if b != 'soul_lantern' else (110, 220, 235); return [[.31, y, .31, .69, y + .5, .69, *c, *c, 1, 1]]
    return out
def write(pal, path):
    bad = []; L = [boxes(s) for s in pal]
    with open(path, 'w') as f:
        f.write(f'{len(pal)}\n')
        for s, b in zip(pal, L):
            if b is None or (not b and 'air' not in s and 'light' not in s): bad.append(s); b = [[0, 0, 0, 1, 1, 1, 255, 0, 255, 255, 0, 255, 1, 0]]
            b = b[:12]; full = int(len(b) == 1 and b[0][:6] == [0, 0, 0, 1, 1, 1] and b[0][12] == 1)
            f.write(f'{len(b)} {full}\n')
            for q in b: f.write(' '.join(f'{float(z):.4f}' for z in q) + '\n')
    return bad
