"""Minecraft scenes for Blender/Cycles: dungeon volumes, region files, item/boss models, posable players.
World coordinates are Minecraft ones (x east, y up, z south); Blender gets (x, -z, y)."""
import bpy, numpy as np, json, gzip, struct, os, math, zlib, functools
from mathutils import Matrix, Vector, Euler, Quaternion
from PIL import Image

ROOT = '/home/claude/art'
NS = {'minecraft': f'{ROOT}/mc/assets/minecraft', 'chickensmp': f'{ROOT}/pack/assets/chickensmp'}
MC2BL = Matrix(((1, 0, 0, 0), (0, 0, -1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))


# ---------------------------------------------------------------- volumes
def load_dgn(name, box=None):
    raw = gzip.open(f'/home/claude/mainwt/dungeon-plugin/src/main/resources/dungeons/{name}.dgn').read()
    W, H, L, n = struct.unpack('>iiii', raw[4:20]); p = 20; pal = []
    for _ in range(n):
        ln = struct.unpack('>H', raw[p:p + 2])[0]; pal.append(raw[p + 2:p + 2 + ln].decode()); p += 2 + ln
    out = np.empty(W * H * L, np.int32); o = 0; N = len(raw)
    def vi(p):
        r = s = 0
        while True:
            b = raw[p]; p += 1; r |= (b & 127) << s; s += 7
            if b < 128: return r, p
    while p < N:
        run, p = vi(p); idx, p = vi(p); out[o:o + run] = idx; o += run
    v = out.reshape(H, L, W).transpose(2, 0, 1)  # x,y,z
    return crop(v, pal, box, (0, 0, 0))


def crop(v, pal, box, origin):
    if box:
        x0, y0, z0, x1, y1, z1 = box; ox, oy, oz = origin
        v = v[x0 - ox:x1 - ox, y0 - oy:y1 - oy, z0 - oz:z1 - oz]; origin = (x0, y0, z0)
    return v.copy(), pal, origin


def _nbt(b):
    p = 0
    def s():
        nonlocal p
        n = struct.unpack_from('>H', b, p)[0]; p += 2; r = b[p:p + n].decode('utf8', 'replace'); p += n; return r
    def rd(t):
        nonlocal p
        if t == 1: r = b[p]; p += 1; return r
        if t == 2: r = struct.unpack_from('>h', b, p)[0]; p += 2; return r
        if t == 3: r = struct.unpack_from('>i', b, p)[0]; p += 4; return r
        if t == 4: r = struct.unpack_from('>q', b, p)[0]; p += 8; return r
        if t == 5: r = struct.unpack_from('>f', b, p)[0]; p += 4; return r
        if t == 6: r = struct.unpack_from('>d', b, p)[0]; p += 8; return r
        if t == 7: n = struct.unpack_from('>i', b, p)[0]; p += 4; r = b[p:p + n]; p += n; return r
        if t == 8: return s()
        if t == 9:
            k = b[p]; p += 1; n = struct.unpack_from('>i', b, p)[0]; p += 4; return [rd(k) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                k = b[p]; p += 1
                if k == 0: return d
                n = s(); d[n] = rd(k)
        if t == 11: n = struct.unpack_from('>i', b, p)[0]; p += 4; r = np.frombuffer(b, '>i4', n, p); p += 4 * n; return r
        if t == 12: n = struct.unpack_from('>i', b, p)[0]; p += 4; r = np.frombuffer(b, '>i8', n, p); p += 8 * n; return r
    p = 1; s(); return rd(10)


def load_region(regdir, box):
    x0, y0, z0, x1, y1, z1 = box; pal = ['minecraft:air']; idx = {'minecraft:air': 0}
    v = np.zeros((x1 - x0, y1 - y0, z1 - z0), np.int32)
    for cx in range(x0 >> 4, (x1 - 1 >> 4) + 1):
        for cz in range(z0 >> 4, (z1 - 1 >> 4) + 1):
            f = f'{regdir}/r.{cx >> 5}.{cz >> 5}.mca'
            if not os.path.exists(f): continue
            with open(f, 'rb') as fh:
                fh.seek(4 * ((cx & 31) + (cz & 31) * 32)); e = struct.unpack('>I', fh.read(4))[0]
                if not e: continue
                fh.seek((e >> 8) * 4096); n, c = struct.unpack('>IB', fh.read(5)); d = fh.read(n - 1)
            d = zlib.decompress(d) if c == 2 else gzip.decompress(d) if c == 1 else d
            for sec in _nbt(d).get('sections', []):
                bs = sec.get('block_states'); sy = sec['Y']; sy = sy - 256 if sy > 127 else sy
                if not bs or sy * 16 + 16 <= y0 or sy * 16 >= y1: continue
                ids = []
                for q in bs['palette']:
                    st = q['Name'] + ('[' + ','.join(f'{a}={b}' for a, b in sorted(q['Properties'].items())) + ']' if 'Properties' in q else '')
                    if st not in idx: idx[st] = len(pal); pal.append(st)
                    ids.append(idx[st])
                ids = np.array(ids, np.int32)
                if len(ids) == 1 or 'data' not in bs: a = np.full(4096, ids[0], np.int32)
                else:
                    bits = max(4, (len(ids) - 1).bit_length()); per = 64 // bits; w = bs['data'].astype(np.uint64)
                    sh = (np.arange(per) * bits).astype(np.uint64)
                    a = ids[((w[:, None] >> sh) & np.uint64((1 << bits) - 1)).ravel()[:4096].astype(np.int64)]
                a = a.reshape(16, 16, 16).transpose(2, 0, 1)  # y,z,x -> x,y,z
                X, Y, Z = cx * 16, sy * 16, cz * 16
                ax0, ax1, ay0, ay1, az0, az1 = max(X, x0), min(X + 16, x1), max(Y, y0), min(Y + 16, y1), max(Z, z0), min(Z + 16, z1)
                if ax0 < ax1 and ay0 < ay1 and az0 < az1:
                    v[ax0 - x0:ax1 - x0, ay0 - y0:ay1 - y0, az0 - z0:az1 - z0] = a[ax0 - X:ax1 - X, ay0 - Y:ay1 - Y, az0 - Z:az1 - Z]
    return v, pal, (x0, y0, z0)


# ---------------------------------------------------------------- models
def rl(s, d='minecraft'):
    return s.split(':', 1) if ':' in s else (d, s)


@functools.lru_cache(None)
def model(name):
    ns, p = rl(name); d = json.load(open(f'{NS[ns]}/models/{p}.json')); tex = {}; el = None
    if d.get('parent') and not d['parent'].startswith('builtin') and 'builtin' not in d['parent']:
        q = model(d['parent']); tex.update(q[0]); el = q[1]
    for k, t in d.get('textures', {}).items(): tex[k] = t if isinstance(t, str) else t.get('sprite', '')
    if 'elements' in d: el = d['elements']
    return tex, el


def texref(tex, t):
    n = 0
    while t.startswith('#') and n < 9: t = tex.get(t[1:], ''); n += 1
    return t


DIR = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}


def corners(d, f, t):
    x0, y0, z0 = f; x1, y1, z1 = t
    # order: top-left, bottom-left, bottom-right, top-right seen from outside
    return {'north': [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], 'south': [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
            'west': [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)], 'east': [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
            'up': [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], 'down': [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)]}[d]


def defuv(d, f, t):
    x0, y0, z0 = f; x1, y1, z1 = t
    return {'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': (x0, 16 - y1, x1, 16 - y0), 'west': (z0, 16 - y1, z1, 16 - y0),
            'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0), 'up': (x0, z0, x1, z1), 'down': (x0, 16 - z1, x1, 16 - z0)}[d]


def rotm(axis, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return np.array({'x': ((1, 0, 0), (0, c, -s), (0, s, c)), 'y': ((c, 0, s), (0, 1, 0), (-s, 0, c)), 'z': ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis])


def faces_of(name):
    """-> list of (verts 4x3 in 0..16, uv 4x2 in 0..1, texture, tint, cullface)"""
    tex, el = model(name); out = []
    for e in el or []:
        f, t = e['from'], e['to']
        for d, fc in e.get('faces', {}).items():
            tx = texref(tex, fc['texture'])
            if not tx: continue
            uv = fc.get('uv') or defuv(d, f, t); r = fc.get('rotation', 0) // 90
            q = [(uv[0], uv[1]), (uv[0], uv[3]), (uv[2], uv[3]), (uv[2], uv[1])]; q = q[r:] + q[:r]
            v = np.array(corners(d, f, t), float)
            R = e.get('rotation')
            if R:
                o = np.array(R['origin'], float)
                if 'axis' in R:
                    m = rotm(R['axis'], R['angle']); w = (v - o)
                    if R.get('rescale'):
                        k = 1 / math.cos(math.radians(abs(R['angle']))); s = np.array([k, k, k]); s['xyz'.index(R['axis'])] = 1; w = w * s
                    v = w @ m.T + o
                else:
                    m = rotm('z', R.get('z', 0)) @ rotm('y', R.get('y', 0)) @ rotm('x', R.get('x', 0)); v = (v - o) @ m.T + o
            out.append((v, np.array(q) / 16, tx, fc.get('tintindex', -1), fc.get('cullface')))
    return out


def rotdir(d, x, y):
    v = np.array(DIR[d], float); v = rotm('x', -x) @ v; v = rotm('y', -y) @ v; v = np.round(v).astype(int)
    return next(k for k, q in DIR.items() if tuple(v) == q)


@functools.lru_cache(None)
def block(state):
    """state -> (faces, opaque_full)"""
    name, _, pr = state.partition('['); ns, b = rl(name); props = dict(p.split('=') for p in pr.rstrip(']').split(',') if p)
    if b in ('air', 'cave_air', 'void_air', 'barrier', 'light', 'structure_void', 'moving_piston'): return [], False
    if b in ('lava', 'water'):
        h = 14.2 if props.get('level', '0') == '0' else 10; f = []
        for d in DIR: f.append((np.array(corners(d, (0, 0, 0), (16, h, 16)), float), np.array([(0, 0), (0, 1), (1, 1), (1, 0)], float), f'minecraft:block/{b}_still', 9 if b == 'water' else -1, d))
        return f, False
    p = f'{NS[ns]}/blockstates/{b}.json'
    if not os.path.exists(p): print('no state', b); return [], False
    bs = json.load(open(p)); use = []
    def ok(cond, pr):
        return all(str(pr.get(k, None)) in str(v).split('|') if k in pr else v in ('false', 'none', '0', False) for k, v in cond.items())
    if 'variants' in bs:
        best, bn = None, -1
        for k, v in bs['variants'].items():
            c = dict(q.split('=') for q in k.split(',') if q)
            if any(q in props and props[q] != w for q, w in c.items()): continue
            n = sum(q in props for q in c) + sum(w in ('false', 'straight', 'bottom', 'y') for q, w in c.items() if q not in props) * .1
            if n > bn: best, bn = v, n
        if best is not None: use.append(best)
    else:
        for q in bs['multipart']:
            w = q.get('when')
            if not w or ('OR' in w and any(ok(c, props) for c in w['OR'])) or ('AND' in w and all(ok(c, props) for c in w['AND'])) or ('OR' not in w and 'AND' not in w and ok(w, props)): use.append(q['apply'])
    out = []; full = False
    for u in use:
        if isinstance(u, list): u = u[0]
        x, y = u.get('x', 0), u.get('y', 0)
        try: fs = faces_of(u['model'])
        except FileNotFoundError: continue
        if len(fs) >= 6 and all(f[4] for f in fs[:6]) and all((f[0].min(), f[0].max()) == (0, 16) for f in fs[:6]) and not any(has_alpha(f[2]) for f in fs[:6]): full = True
        m = rotm('y', -y) @ rotm('x', -x)
        for v, uv, tx, ti, cu in fs: out.append(((v - 8) @ m.T + 8 if x or y else v, uv, tx, ti, rotdir(cu, x, y) if cu and (x or y) else cu))
    return out, full


@functools.lru_cache(None)
def texfile(t):
    """crops animated textures to the first square frame, returns a file path"""
    ns, p = rl(t); f = f'{NS[ns]}/textures/{p}.png'
    if not os.path.exists(f): print('no texture', t); return None
    im = Image.open(f)
    o = f'{ROOT}/tex/{ns}_{p.replace("/", "_")}.png'
    im = im.convert('RGBA')
    if im.size[1] > im.size[0] and im.size[1] % im.size[0] == 0 and os.path.exists(f + '.mcmeta'): im = im.crop((0, 0, im.size[0], im.size[0]))
    im.save(o); return o


@functools.lru_cache(None)
def has_alpha(t):
    f = texfile(t)
    return f is None or np.array(Image.open(f))[..., 3].min() < 250


# ---------------------------------------------------------------- materials
GLOW = {'lava_still': 9, 'magma': 2.5, 'shroomlight': 5, 'glowstone': 6, 'sea_lantern': 4, 'verdant_froglight_side': 4, 'ochre_froglight_side': 5, 'pearlescent_froglight_side': 4,
        'ochre_froglight_top': 5, 'pearlescent_froglight_top': 4, 'verdant_froglight_top': 4, 'end_rod': 6, 'crying_obsidian': 1.6, 'soul_fire_0': 6, 'fire_0': 10, 'fire_1': 10, 'soul_fire_1': 6, 'lantern': 5,
        'soul_lantern': 4, 'redstone_lamp_on': 5, 'beacon': 5, 'amethyst_cluster': 1.2, 'large_amethyst_bud': 1, 'glow_lichen': .5, 'torch': 6, 'campfire_fire': 10, 'soul_campfire_fire': 7, 'cave_vines_lit': 2, 'cave_vines_plant_lit': 2, 'nether_portal': 3, 'respawn_anchor_top': 3}
SHINY = {'ice': (.12, 0), 'packed_ice': (.16, 0), 'blue_ice': (.1, 0), 'gold_block': (.28, 1), 'iron_block': (.3, 1), 'obsidian': (.15, 0), 'crying_obsidian': (.2, 0), 'diamond_block': (.15, .2), 'polished_blackstone': (.35, 0),
         'gilded_blackstone': (.5, .2), 'quartz_block_side': (.25, 0), 'quartz_block_top': (.25, 0), 'smooth_quartz': (.2, 0), 'purpur_block': (.35, 0), 'purpur_pillar': (.35, 0), 'amethyst_block': (.25, 0), 'water_still': (.03, 0), 'iron_chain': (.35, 1)}
_mats = {}
MATCFG = {'bump': .35, 'glow': 1.0}


def material(t, tint=None, glowmap=None, rough=None, metal=None, sss=0):
    key = (t, tint, glowmap, rough, metal)
    if key in _mats: return _mats[key]
    f = t if t.startswith('/') else texfile(t); m = bpy.data.materials.new(os.path.basename(t)[:40]); m.use_nodes = True; nt = m.node_tree; N = nt.nodes; Lk = nt.links; bsdf = N['Principled BSDF']
    b = t.split('/')[-1]
    img = N.new('ShaderNodeTexImage'); img.interpolation = 'Closest'; img.extension = 'EXTEND'
    if f: img.image = bpy.data.images.load(f, check_existing=True)
    col = img.outputs['Color']
    if tint:
        mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = 1; Lk.new(col, mx.inputs['A']); mx.inputs['B'].default_value = (*tint, 1); col = mx.outputs['Result']
    Lk.new(col, bsdf.inputs['Base Color'])
    r, me = SHINY.get(b, (.78, 0)); bsdf.inputs['Roughness'].default_value = r if rough is None else rough; bsdf.inputs['Metallic'].default_value = me if metal is None else metal
    if 'leaves' not in b and (f and np.array(Image.open(f))[..., 3].min() < 250) or b == 'water_still':
        if b == 'water_still': bsdf.inputs['Alpha'].default_value = .75
        else: Lk.new(img.outputs['Alpha'], bsdf.inputs['Alpha'])
    if MATCFG['bump'] and not (b in GLOW):
        bw = N.new('ShaderNodeRGBToBW'); bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = MATCFG['bump']; bp.inputs['Distance'].default_value = .05
        Lk.new(col, bw.inputs[0]); Lk.new(bw.outputs[0], bp.inputs['Height']); Lk.new(bp.outputs[0], bsdf.inputs['Normal'])
    g = GLOW.get(b, 0) * MATCFG['glow']
    if glowmap:  # (image path, strength)
        gi = N.new('ShaderNodeTexImage'); gi.interpolation = 'Closest'; gi.image = bpy.data.images.load(glowmap[0], check_existing=True); Lk.new(gi.outputs['Color'], bsdf.inputs['Emission Color']); bsdf.inputs['Emission Strength'].default_value = glowmap[1]
    elif g:
        gm = N.new('ShaderNodeGamma'); gm.inputs[1].default_value = 1.6; Lk.new(col, gm.inputs[0]); Lk.new(gm.outputs[0], bsdf.inputs['Emission Color']); bsdf.inputs['Emission Strength'].default_value = g
    if MATCFG.get('sss') and b in ('packed_ice', 'blue_ice', 'ice', 'snow', 'snow_block'):
        bsdf.inputs['Subsurface Weight'].default_value = .35; bsdf.inputs['Subsurface Radius'].default_value = (.3, .5, .9); bsdf.inputs['Subsurface Scale'].default_value = .4
    _mats[key] = m; return m


def mesh(name, V, UV, mats, mi, coll=None):
    n = len(V) // 4; me = bpy.data.meshes.new(name); me.vertices.add(n * 4)
    P = np.empty((n * 4, 3), np.float32); P[:, 0] = V[:, 0]; P[:, 1] = -V[:, 2]; P[:, 2] = V[:, 1]
    me.vertices.foreach_set('co', P.ravel()); me.loops.add(n * 4); me.loops.foreach_set('vertex_index', np.arange(n * 4, dtype=np.int32)); me.polygons.add(n)
    me.polygons.foreach_set('loop_start', np.arange(0, n * 4, 4, dtype=np.int32)); me.polygons.foreach_set('loop_total', np.full(n, 4, np.int32)); me.polygons.foreach_set('material_index', np.asarray(mi, np.int32))
    u = me.uv_layers.new(name='uv'); q = np.asarray(UV, np.float32).copy(); q[:, 1] = 1 - q[:, 1]; u.data.foreach_set('uv', q.ravel())
    for m in mats: me.materials.append(m)
    me.update(); me.validate(); o = bpy.data.objects.new(name, me); (coll or bpy.context.scene.collection).objects.link(o); return o


TINT = {'grass': (.30, .55, .22), 'leaves': (.20, .42, .13), 'water': (.10, .30, .75)}


def world(vol, tint=TINT, name='world', skip=(), hide=None):
    v, pal, (ox, oy, oz) = vol; info = [block(s) for s in pal]; full = np.array([i[1] for i in info]); same = np.array([('glass' in s or s.split('[')[0] in ('minecraft:ice', 'minecraft:water', 'minecraft:lava')) for s in pal])
    pad = np.pad(v, 1, constant_values=-1); fullp = np.concatenate([full, [False]]); occ = fullp[pad]
    Vs, Us, Ms = [], [], []; mats = []; mid = {}
    for i, s in enumerate(pal):
        fs = info[i][0]
        if not fs or any(k in s for k in skip): continue
        pos = np.argwhere(v == i)
        if not len(pos): continue
        for fv, uv, tx, ti, cu in fs:
            p = pos
            if cu:
                d = DIR[cu]; q = pos + 1 + np.array(d); nb = pad[q[:, 0], q[:, 1], q[:, 2]]
                k = ~occ[q[:, 0], q[:, 1], q[:, 2]] & (nb != -1)
                if same[i]: k &= nb != i
                p = pos[k]
                if not len(p): continue
            b = tx.split('/')[-1]; tn = None
            if ti == 9: tn = tint['water']
            elif ti >= 0: tn = tint['leaves'] if 'leaves' in b or 'vine' in b else tint['grass']
            key = (tx, tn)
            if key not in mid: mid[key] = len(mats); mats.append(material(tx, tn))
            Vs.append((p[:, None, :] + fv[None] / 16).reshape(-1, 3)); Us.append(np.broadcast_to(uv, (len(p), 4, 2)).reshape(-1, 2)); Ms.append(np.full(len(p), mid[key], np.int32))
    V = np.concatenate(Vs) + (ox, oy, oz); print(name, 'quads', len(V) // 4, 'materials', len(mats))
    return mesh(name, V, np.concatenate(Us), mats, np.concatenate(Ms))


# ---------------------------------------------------------------- item models, bosses, players
def glowmask(t, theme, out=None):
    """bright saturated pixels of our own textures glow"""
    f = texfile(t); a = np.array(Image.open(f)).astype(float) / 255; r, g, b = a[..., 0], a[..., 1], a[..., 2]; mx = a[..., :3].max(-1); mn = a[..., :3].min(-1); sat = (mx - mn) / (mx + 1e-6)
    k = {'molten': (r > .85) & (b < .45) & (g > .25) & (g < .78) & (sat > .72), 'frost': (b > .92) & (g > .72) & (r < .75), 'void': (b > .7) & (r > .55) & (g < .55) & (sat > .4), 'any': (mx > .85) & (sat > .5)}[theme]
    o = f'{ROOT}/tex/glow_{theme}_{os.path.basename(f)}'; m = (a[..., :3] ** 2.4) * k[..., None]; Image.fromarray((m * 255).astype(np.uint8)).save(o); return o


def item(name, M, glow=None, strength=6, center=(8, 8, 8), rough=.45, metal=.15, obj='item'):
    """item model -> object; M = matrix in Minecraft space applied to (coords-center)/16"""
    fs = faces_of(name); Vs, Us, Ms, mats, mid = [], [], [], [], {}
    for v, uv, tx, ti, cu in fs:
        if tx not in mid:
            mid[tx] = len(mats); b = tx.split('/')[-1]; gm = (glowmask(tx, glow), strength) if glow else None
            rr, mm = {'gold': (.28, .9), 'silver': (.25, .8), 'steel': (.3, .8), 'ice': (.12, 0), 'ice_dark': (.12, 0), 'crystal': (.08, 0), 'plate': (.42, .35), 'plate_crack': (.42, .35), 'void_plate': (.3, .3)}.get(b, (rough, metal))
            if b in ('lava', 'eye', 'eye_cyan', 'eye_void', 'void_glow', 'crystal', 'edge'): gm = (texfile(tx), {'lava': 7, 'edge': 5, 'crystal': 2.2}.get(b, 10))
            elif b == 'plate_crack': gm = (glowmask(tx, 'molten'), 7)
            mats.append(material(tx, None, gm, rr, mm))
        Vs.append(v); Us.append(uv); Ms.append(mid[tx])
    V = (np.concatenate(Vs) - np.array(center)) / 16; A = np.array(M); V = V @ A[:3, :3].T + A[:3, 3]
    return mesh(obj, V, np.concatenate(Us), mats, Ms)


def T(*v): return Matrix.Translation(Vector(v))
def RX(d): return Matrix.Rotation(math.radians(d), 4, 'X')
def RY(d): return Matrix.Rotation(math.radians(d), 4, 'Y')
def RZ(d): return Matrix.Rotation(math.radians(d), 4, 'Z')
def S(k): return Matrix.Scale(k, 4)


def boss(id_, pos, yaw=0, pose=None, scale=1.0):
    """pose: part -> (rx, ry, rz) degrees or (rx,ry,rz, dx,dy,dz)"""
    pose = pose or {}; ps = json.load(open(f'/home/claude/mainwt/dungeon-plugin/src/main/resources/bossmodels/{id_}.json'))['parts']; W = {}; piv = {}; objs = []
    root = T(*pos) @ RY(-yaw) @ S(scale)
    for p in ps:
        n, par = p['name'], p['parent']; pv = Vector(p['pivot']); rel = pv - (piv[par] if par else Vector()); r = p.get('rest', [0, 0, 0]); q = pose.get(n, (0, 0, 0)); off = q[3:] if len(q) > 3 else (0, 0, 0)
        R = Matrix.Rotation(r[0], 4, 'X') @ Matrix.Rotation(r[1], 4, 'Y') @ Matrix.Rotation(r[2], 4, 'Z')
        W[n] = (W[par] if par else root) @ T(*rel) @ T(*off) @ R @ RX(q[0]) @ RY(q[1]) @ RZ(q[2]); piv[n] = pv
        o = item(p['item'], W[n] @ S(2), obj=f'{id_}_{n}'); objs.append(o)
    return objs, W


def boxfaces(u, v, w, h, d, lo, hi, tw=64, th=64):
    """MC box uv; lo/hi = corners in model pixels, texture faces for size w,h,d at (u,v). returns faces list"""
    R = {'west': (u, v + d, u + d, v + d + h), 'south': (u + d, v + d, u + d + w, v + d + h), 'east': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'north': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), 'up': (u + d, v, u + d + w, v + d), 'down': (u + d + w, v, u + d + 2 * w, v + d)}
    out = {}
    for k, r in R.items(): out[k] = (np.array(corners(k, lo, hi), float), r)
    return out


def player(skin, pos, yaw=0, pose=None, slim=None, armor=None, scale=.9375, obj='player'):
    """yaw 0 = facing south (+z). pose keys: head, body, rarm, larm, rleg, lleg = (rx, ry, rz) degrees; relbow, lelbow, rknee, lknee = bend; root = (rx,ry,rz,dx,dy,dz); twist = torso rotation around y.
    Limb rx > 0 swings forward. returns (objects, frames) with frames['rhand'], frames['lhand'], frames['head']"""
    pose = pose or {}; im = Image.open(skin).convert('RGBA'); old = im.size[1] == 32
    if old:
        n = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); n.paste(im, (0, 0)); n.paste(im.crop((0, 16, 16, 32)), (16, 48)); n.paste(im.crop((40, 16, 56, 32)), (32, 48)); im = n
    if slim is None: slim = im.getpixel((54, 20))[3] == 0
    f = f'{ROOT}/tex/skin_{os.path.basename(skin)}'; im.save(f); aw = 3 if slim else 4
    mat = material(f, rough=.62, metal=0); g = lambda k, n=3: tuple(pose.get(k, (0,) * n)); rt = g('root', 6)
    root = T(*pos) @ RY(-yaw) @ S(scale / 16) @ T(rt[3], rt[4], rt[5]) @ T(0, 12, 0) @ RX(rt[0]) @ RY(rt[1]) @ RZ(rt[2]) @ T(0, -12, 0)
    b = g('body'); torso = root @ T(0, 12, 0) @ RX(b[0]) @ RY(b[1]) @ RZ(b[2]) @ T(0, -12, 0); Vs, Us = [], []
    def add(M, u, v, w, h, d, lo, hi, part=None, inf=0):
        A = np.array(M)
        for k, (c, r) in boxfaces(u, v, w, h, d, lo, hi).items():
            u0, v0, u1, v1 = r
            if part and k not in ('up', 'down'):  # vertical slice of the limb: part = (top px, bottom px) from the top
                v1 = v0 + part[1]; v0 = v0 + part[0]
            elif part and ((k == 'up' and part[0] > 0) or (k == 'down' and part[1] < h)):
                u0, v0, u1, v1 = R4(u, v, w, h, d, part, k)
            c = c.copy(); mid = (np.array(lo) + np.array(hi)) / 2; c = c + np.sign(c - mid) * inf
            q = c @ A[:3, :3].T + A[:3, 3]; Vs.append(q)
            uv = np.array([(u0, v0), (u0, v1), (u1, v1), (u1, v0)], float)
            if k == 'down': uv = uv[[1, 0, 3, 2]]
            e = .02; cm = uv.mean(0); uv = uv + np.sign(cm - uv) * e; Us.append(uv / 64)
    def R4(u, v, w, h, d, part, k):  # cut surface colour: a strip of the front face
        y = v + d + (part[0] if k == 'up' else part[1] - 1); return (u + d, y, u + d + w, y + 1)
    h = g('head'); H = torso @ T(0, 24, 0) @ RY(h[1]) @ RX(h[0]) @ RZ(h[2])
    add(H, 0, 0, 8, 8, 8, (-4, 0, -4), (4, 8, 4)); add(H, 32, 0, 8, 8, 8, (-4, 0, -4), (4, 8, 4), inf=.5)
    add(torso, 16, 16, 8, 12, 4, (-4, 12, -2), (4, 24, 2)); add(torso, 16, 32, 8, 12, 4, (-4, 12, -2), (4, 24, 2), inf=.27)
    fr = {'head': H, 'torso': torso, 'root': root}
    for side, sx, uv1, uv2, base in (('r', -1, (40, 16), (40, 32), torso), ('l', 1, (32, 48), (48, 48), torso)):
        a = g(side + 'arm'); el = pose.get(side + 'elbow', 0); A = base @ T(sx * 5, 22, 0) @ RY(a[1]) @ RZ(a[2]) @ RX(-a[0])
        x0, x1 = (-3 if not slim else -2, 1) if sx < 0 else (-1, 3 if not slim else 2)
        lowr = A @ T(0, -4, -2) @ RX(-el) @ T(0, 4, 2)
        for uvb, inf in ((uv1, 0), (uv2, .26)):
            add(A, *uvb, aw, 12, 4, (x0, -4, -2), (x1, 2, 2), (0, 6), inf); add(lowr, *uvb, aw, 12, 4, (x0, -10, -2), (x1, -4, 2), (6, 12), inf)
        fr[side + 'hand'] = lowr @ T((x0 + x1) / 2, -9, 0)
    for side, sx, uv1, uv2 in (('r', -1, (0, 16), (0, 32)), ('l', 1, (16, 48), (0, 48))):
        a = g(side + 'leg'); kn = pose.get(side + 'knee', 0); A = root @ T(sx * 2, 12, 0) @ RY(a[1]) @ RZ(a[2]) @ RX(-a[0]); lowr = A @ T(0, -6, 2) @ RX(kn) @ T(0, 6, -2)
        for uvb, inf in ((uv1, 0), (uv2, .24)):
            add(A, *uvb, 4, 12, 4, (-2, -6, -2), (2, 0, 2), (0, 6), inf); add(lowr, *uvb, 4, 12, 4, (-2, -12, -2), (2, -6, 2), (6, 12), inf)
        fr[side + 'foot'] = lowr @ T(0, -12, 0)
    o = mesh(obj, np.concatenate(Vs), np.concatenate(Us), [mat], [0] * len(Vs)); return [o], fr


def hold(frame, name, glow, grip=(8, 8, 8), rot=(0, 0, 0), size=1.0, strength=7, rough=.4, metal=.3):
    """item in a hand: model +y (blade up) points along the arm's forward direction (+z of the hand frame) before rot"""
    M = frame @ RX(90) @ Euler([math.radians(a) for a in rot], 'XYZ').to_matrix().to_4x4() @ S(16 * size)
    return item(name, M, glow=glow, strength=strength, center=grip, rough=rough, metal=metal, obj='held_' + name.split('/')[-1])


# ---------------------------------------------------------------- scene helpers
def reset(res=(1600, 900), samples=48, exposure=0, look='AgX - Medium High Contrast', bounces=5):
    bpy.ops.wm.read_factory_settings(use_empty=True); _mats.clear(); s = bpy.context.scene; s.render.engine = 'CYCLES'; c = s.cycles
    c.device = 'CPU'; c.samples = samples; c.use_adaptive_sampling = True; c.adaptive_threshold = .02; c.use_denoising = True; c.denoiser = 'OPENIMAGEDENOISE'; c.max_bounces = bounces; c.diffuse_bounces = 3; c.glossy_bounces = 3; c.transparent_max_bounces = 12
    c.sample_clamp_indirect = 4; c.sample_clamp_direct = 0; c.blur_glossy = 1; c.caustics_reflective = False; c.caustics_refractive = False; c.use_light_tree = True
    s.render.resolution_x, s.render.resolution_y = res; s.render.threads_mode = 'AUTO'; s.view_settings.view_transform = 'AgX'; s.view_settings.look = look; s.view_settings.exposure = exposure
    s.world = bpy.data.worlds.new('w'); s.world.use_nodes = True; return s


def sky(color, strength): n = bpy.context.scene.world.node_tree.nodes['Background']; n.inputs[0].default_value = (*color, 1); n.inputs[1].default_value = strength


def bl(p): return Vector((p[0], -p[2], p[1]))


def camera(pos, look, lens=35, dof=None, fstop=2.8, roll=0):
    cd = bpy.data.cameras.new('cam'); cd.lens = lens; cd.clip_end = 2000; o = bpy.data.objects.new('cam', cd); bpy.context.scene.collection.objects.link(o); o.location = bl(pos); d = bl(look) - bl(pos)
    o.rotation_euler = (d.to_track_quat('-Z', 'Y').to_matrix() @ Matrix.Rotation(math.radians(roll), 3, 'Z')).to_euler(); bpy.context.scene.camera = o
    if dof: cd.dof.use_dof = True; cd.dof.focus_distance = (bl(dof) - bl(pos)).length; cd.dof.aperture_fstop = fstop
    return o


def area(pos, look, size, color, power, spread=180):
    l = bpy.data.lights.new('a', 'AREA'); l.size = size; l.color = color; l.energy = power; l.spread = math.radians(spread); o = bpy.data.objects.new('a', l); bpy.context.scene.collection.objects.link(o); o.location = bl(pos); o.rotation_euler = (bl(look) - bl(pos)).to_track_quat('-Z', 'Y').to_euler(); o.visible_camera = False; return o


def point(pos, color, power, r=.3):
    l = bpy.data.lights.new('p', 'POINT'); l.shadow_soft_size = r; l.color = color; l.energy = power; o = bpy.data.objects.new('p', l); bpy.context.scene.collection.objects.link(o); o.location = bl(pos); o.visible_camera = False; return o


def spot(pos, look, color, power, angle=45, blend=.6, r=.5):
    l = bpy.data.lights.new('s', 'SPOT'); l.shadow_soft_size = r; l.color = color; l.energy = power; l.spot_size = math.radians(angle); l.spot_blend = blend; o = bpy.data.objects.new('s', l); bpy.context.scene.collection.objects.link(o); o.location = bl(pos); o.rotation_euler = (bl(look) - bl(pos)).to_track_quat('-Z', 'Y').to_euler(); o.visible_camera = False; return o


def sun(dirn, color, power, angle=1):
    l = bpy.data.lights.new('sun', 'SUN'); l.color = color; l.energy = power; l.angle = math.radians(angle); o = bpy.data.objects.new('sun', l); bpy.context.scene.collection.objects.link(o); o.rotation_euler = bl(dirn).to_track_quat('-Z', 'Y').to_euler(); return o


def render(path, transparent=False, depth=None):
    """depth: also writes a raw z pass as .npy (float) via a second cheap pass"""
    s = bpy.context.scene; s.render.film_transparent = transparent; s.render.image_settings.file_format = 'PNG'; s.render.image_settings.color_mode = 'RGBA' if transparent else 'RGB'; s.render.image_settings.color_depth = '16'; s.render.filepath = path
    import time; t = time.time(); bpy.ops.render.render(write_still=True); print('rendered', path, round(time.time() - t, 1), 's', flush=True)


def depthpass(path):
    """distance to camera per pixel (1 sample), saved as exr->npy"""
    s = bpy.context.scene; o = {k: getattr(s.cycles, k) for k in ('samples', 'use_denoising', 'use_adaptive_sampling')}; s.cycles.samples = 1; s.cycles.use_denoising = False; s.cycles.use_adaptive_sampling = False
    m = bpy.data.materials.get('_depth') or bpy.data.materials.new('_depth'); m.use_nodes = True; nt = m.node_tree; nt.nodes.clear(); cd = nt.nodes.new('ShaderNodeCameraData'); em = nt.nodes.new('ShaderNodeEmission'); ou = nt.nodes.new('ShaderNodeOutputMaterial'); nt.links.new(cd.outputs['View Distance'], em.inputs['Strength']); nt.links.new(em.outputs[0], ou.inputs[0])
    vl = s.view_layers[0]; vl.material_override = m; dof = s.camera.data.dof.use_dof; s.camera.data.dof.use_dof = False; vt = s.view_settings.view_transform; f = s.render.image_settings.file_format; lk = s.view_settings.look
    ex = s.view_settings.exposure; s.view_settings.view_transform = 'Raw'; s.view_settings.look = 'None'; s.view_settings.exposure = 0; s.render.film_transparent = False; bgs = s.world.node_tree.nodes['Background'].inputs[1].default_value; s.world.node_tree.nodes['Background'].inputs[1].default_value = 0
    s.render.image_settings.file_format = 'OPEN_EXR'; s.render.image_settings.color_mode = 'RGB'; s.render.image_settings.color_depth = '32'; s.render.filepath = path + '.exr'; bpy.ops.render.render(write_still=True)
    im = bpy.data.images.load(path + '.exr'); a = np.array(im.pixels[:], np.float32).reshape(im.size[1], im.size[0], -1)[::-1, :, 0]; np.save(path + '.npy', a); os.remove(path + '.exr')
    vl.material_override = None; s.view_settings.view_transform = vt; s.view_settings.look = lk; s.view_settings.exposure = ex; s.render.image_settings.file_format = f; s.camera.data.dof.use_dof = dof; s.world.node_tree.nodes['Background'].inputs[1].default_value = bgs
    for k, v in o.items(): setattr(s.cycles, k, v)


def place(name, glow, at, up, front, frame=None, grip=(8, 8, 8), size=1.0, strength=2.5, rough=.4, metal=.3):
    """item with its model +y along `up` and model +z (south face) along `front`; vectors in the frame's rotation (player root) if given; at = world point of the grip"""
    R = frame.to_3x3().normalized() if frame else Matrix.Identity(3); u = (R @ Vector(up)).normalized(); f = R @ Vector(front); f = (f - u * f.dot(u)).normalized(); x = u.cross(f)
    M = Matrix(((x.x, u.x, f.x, at[0]), (x.y, u.y, f.y, at[1]), (x.z, u.z, f.z, at[2]), (0, 0, 0, 1))) @ S(size)
    return item(name, M, glow=glow, strength=strength, center=grip, rough=rough, metal=metal, obj='held_' + name.split('/')[-1])


def show(objs, cam):
    for o in objs: o.visible_camera = cam


def flat(rgb, emit=0, rough=.8):
    k = ('flat', rgb, emit)
    if k in _mats: return _mats[k]
    m = bpy.data.materials.new('flat'); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = (*rgb, 1); b.inputs['Roughness'].default_value = rough
    if emit: b.inputs['Emission Color'].default_value = (*rgb, 1); b.inputs['Emission Strength'].default_value = emit
    _mats[k] = m; return m


def boxes(lst, M=None, name='boxes'):
    """lst: (lo, hi, material)"""
    Vs, Ms, mats = [], [], []; A = np.array(M) if M is not None else np.eye(4)
    for lo, hi, m in lst:
        if m not in mats: mats.append(m)
        for d in DIR: Vs.append(np.array(corners(d, lo, hi), float) @ A[:3, :3].T + A[:3, 3]); Ms.append(mats.index(m))
    return mesh(name, np.concatenate(Vs), np.zeros((len(Vs) * 4, 2)), mats, Ms)


def santahat(H):
    r, w = flat((.62, .015, .02)), flat((.88, .90, .93)); L = []
    for a in range(-5, 5):  # fluffy brim made of small cubes with uneven heights
        for b in range(-5, 5):
            if a in (-5, 4) or b in (-5, 4): j = ((a * 7 + b * 13) % 5) * .12; L.append(((a, 6.6 - j, b), (a + 1, 8.9 + j, b + 1), w))
    L += [((-4.4, 8, -4.4), (4.4, 10.6, 4.4), r), ((-3.6, 10.6, -3.9), (3.4, 12.8, 3.1), r), ((-2.4, 12.8, -3.4), (3.0, 14.6, 2.0), r), ((-.6, 14.2, -3.0), (4.0, 15.8, 1.0), r), ((2.2, 13.0, -2.6), (5.4, 15.4, .4), r), ((4.6, 10.9, -2.3), (6.4, 14.0, -.1), r), ((4.1, 8.7, -2.9), (7.1, 11.7, .1), w)]
    return boxes(L, H, 'santahat')
