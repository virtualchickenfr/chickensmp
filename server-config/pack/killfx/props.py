"""3D props for ChickenSMPKillEffects 5, sculpted as voxels: python3 props.py <assets dir> [names]
Pivot: middle of the bottom (x 8, y -16, z 8 = 1.5 blocks under the item's middle) unless the prop says centre; front = +z (south)."""
import sys, os, json, math
import numpy as np
from PIL import Image
from scipy import ndimage as nd
P = {}
def prop(f): P[f.__name__] = f; return f
def hx(h): return np.array([int(h[i:i+2], 16) for i in (0, 2, 4)], float)
class Vox:
    def __init__(s, nx, ny, nz, unit=.75, pivot='bottom'):
        s.n = (nx, ny, nz); s.u = unit; s.pivot = pivot; s.c = np.zeros(s.n, int); s.pal = [None]; s.names = {}; s.glow = set(); s.noise = {}
        g = np.mgrid[0:nx, 0:ny, 0:nz].astype(float) + .5; s.X, s.Y, s.Z = g[0] - nx / 2, g[1], g[2] - nz / 2
        if pivot == 'centre': s.Y = s.Y - ny / 2
        r = np.random.default_rng(3); s.r = r.random(s.n); f = nd.gaussian_filter(r.random(s.n), 1.6); s.f = (f - f.mean()) / f.std()
    def mat(s, name, col, glow=False, noise=9): s.names[name] = len(s.pal); s.pal.append(hx(col)); s.glow.add(s.names[name]) if glow else None; s.noise[s.names[name]] = noise; return s
    def mats(self, /, **k): s = self; [s.mat(n, c.strip('*'), c.endswith('*')) for n, c in k.items()]; return s
    def put(s, m, name): s.c[m] = s.names[name] if name else 0
    def on(s, m, name): return s.put(m & (s.c > 0), name)      # only recolour what is there
    def box(s, x0, x1, y0, y1, z0, z1): return (s.X > x0) & (s.X < x1) & (s.Y > y0) & (s.Y < y1) & (s.Z > z0) & (s.Z < z1)
    def ell(s, x, y, z, a, b, c): return ((s.X - x) / a) ** 2 + ((s.Y - y) / b) ** 2 + ((s.Z - z) / c) ** 2 <= 1
    def cyl(s, ax, a, b, r, lo, hi, r2=None):
        U, V, W = dict(x=(s.Y, s.Z, s.X), y=(s.X, s.Z, s.Y), z=(s.X, s.Y, s.Z))[ax]; t = np.clip((W - lo) / (hi - lo), 0, 1); R = r + ((r if r2 is None else r2) - r) * t; return (np.hypot(U - a, V - b) <= R) & (W > lo) & (W < hi)
    def cap(s, p, q, r, r2=None):
        p, q = np.array(p, float), np.array(q, float); d = q - p; t = np.clip(((s.X - p[0]) * d[0] + (s.Y - p[1]) * d[1] + (s.Z - p[2]) * d[2]) / (d @ d), 0, 1); R = r + ((r if r2 is None else r2) - r) * t
        return (s.X - p[0] - d[0] * t) ** 2 + (s.Y - p[1] - d[1] * t) ** 2 + (s.Z - p[2] - d[2] * t) ** 2 <= R * R
    def shell(s, k=1):
        f = s.c > 0; return f & ~nd.binary_erosion(np.pad(f, 1), iterations=k)[1:-1, 1:-1, 1:-1]
    def out(s):
        nx, ny, nz = s.n; C = s.c; F = np.pad(C > 0, 1); full = F[1:-1, 1:-1, 1:-1]; nb = [F[2:, 1:-1, 1:-1], F[:-2, 1:-1, 1:-1], F[1:-1, 2:, 1:-1], F[1:-1, :-2, 1:-1], F[1:-1, 1:-1, 2:], F[1:-1, 1:-1, :-2]]
        inner = full & np.logical_and.reduce(nb); W = np.where(inner, -1, C); left = (W > 0); used = np.zeros(s.n, bool); B = []
        for x, y, z in np.argwhere(left):
            if used[x, y, z] or not left[x, y, z]: continue
            c = W[x, y, z]; ok = lambda b: (((W[b] == c) & ~used[b]) | (W[b] == -1)).all(); best = None
            for order in ((0, 1, 2), (1, 0, 2), (2, 1, 0), (0, 2, 1), (1, 2, 0), (2, 0, 1)):
                e = [x + 1, y + 1, z + 1]; o = [x, y, z]
                for ax in order:
                    while e[ax] < s.n[ax]:
                        t = [slice(o[i], e[i]) for i in range(3)]; t[ax] = slice(e[ax], e[ax] + 1)
                        if ok(tuple(t)): e[ax] += 1
                        else: break
                b = tuple(slice(o[i], e[i]) for i in range(3)); v = ((W[b] == c) & ~used[b]).sum()
                if best is None or v > best[0]: best = (v, o, e, b)
            _, o, e, b = best; used[b] |= W[b] == c; B.append((o, e, c))
        T = 128 if len(s.pal) > 17 else 64; f = 16 / T; per = T // 16; im = np.zeros((T, T, 4), np.uint8); r = np.random.default_rng(1)
        for i in range(1, len(s.pal)):
            u, v = ((i - 1) % per) * 16, (i - 1) // per * 16; q = r.normal(0, s.noise[i], (16, 16)); q = q + nd.gaussian_filter(r.normal(0, s.noise[i] * 3, (16, 16)), 1.2, mode='wrap'); im[v:v+16, u:u+16, :3] = np.clip(s.pal[i] + q[..., None], 0, 255); im[v:v+16, u:u+16, 3] = 255
        E = []; ux = lambda a: round(8 + (a - nx / 2) * s.u, 4); uz = lambda a: round(8 + (a - nz / 2) * s.u, 4); uy = lambda a: round(8 + (a - ny / 2) * s.u if s.pivot == 'centre' else a * s.u - 16, 4)
        for i, (o, e, c) in enumerate(B):
            (x0, y0, z0), (x1, y1, z1) = o, e; ex = dict(east=x1 == nx or not F[x1+1, y0+1:y1+1, z0+1:z1+1].all(), west=not F[x0, y0+1:y1+1, z0+1:z1+1].all(), up=not F[x0+1:x1+1, y1+1, z0+1:z1+1].all(), down=not F[x0+1:x1+1, y0, z0+1:z1+1].all(), south=not F[x0+1:x1+1, y0+1:y1+1, z1+1].all(), north=not F[x0+1:x1+1, y0+1:y1+1, z0].all())
            su, sv = ((c - 1) % per) * 16, (c - 1) // per * 16; FC = {}
            for n, (a, b) in dict(east=(z1-z0, y1-y0), west=(z1-z0, y1-y0), up=(x1-x0, z1-z0), down=(x1-x0, z1-z0), south=(x1-x0, y1-y0), north=(x1-x0, y1-y0)).items():
                if ex[n]: a, b = min(16, a), min(16, b); p, q = (int(r.integers(0, 17 - v)) for v in (a, b)); FC[n] = dict(uv=[round(k * f, 4) for k in (su + p, sv + q, su + p + a, sv + q + b)], texture='#0')
            if not FC: continue
            d = {'from': [ux(x0), uy(y0), uz(z0)], 'to': [ux(x1), uy(y1), uz(z1)], 'faces': FC}
            if c in s.glow: d['light_emission'] = 15; d['shade'] = False
            assert all(-16 <= k <= 32 for k in d['from'] + d['to']), (d['from'], d['to']); E.append(d)
        return E, Image.fromarray(im, 'RGBA'), T
def edge(m, k=1): return m & ~nd.binary_erosion(m, iterations=k)

@prop
def gravestone():
    v = Vox(46, 56, 22, .72).mats(a='7b8088', b='696e76', c='5a5f67', d='474b52', hi='969ba3', m='5d8a3a', m2='47702c', cr='2f3237', go='c9a24a')
    base = v.box(-23, 23, 0, 4, -11, 11); v.put(base, 'c'); v.put(v.box(-20, 20, 4, 8, -8.5, 8.5), 'b'); st = (v.box(-15, 15, 8, 38, -4, 4)) | (v.cyl('z', 0, 38, 15, -4, 4) & (v.Y >= 37)); v.put(st, 'a')
    fr = (v.box(-15, 15, 8, 38, 3, 4)) | (v.cyl('z', 0, 38, 15, 3, 4) & (v.Y >= 37)); inn = (v.box(-11.5, 11.5, 12, 38, 2, 5)) | (v.cyl('z', 0, 38, 11.5, 2, 5) & (v.Y >= 37)); v.put(inn, None); v.on(inn | (st & (v.Z < 3) & (v.Z > 1)), 'b'); v.on(edge(fr | st) & (v.Z > 3), 'hi')
    v.put(v.box(-1.6, 1.6, 34, 49, 1.8, 4), 'go'); v.put(v.box(-5.5, 5.5, 41, 44, 1.8, 4), 'go'); v.on((v.f > 1.1) & (v.c > 0) & (v.Y > 3), 'c'); v.on((v.f < -1.25) & (v.Y > 8), 'hi')
    v.on((v.Y < 13 + 4 * np.sin(v.X * .5)) & (v.f > .1) & (v.Y > 3.5), 'm'); v.on((v.Y < 11) & (v.f > .9) & (v.Y > 3.5), 'm2'); v.on(v.shell() & (v.Y > 45) & (v.f > .4), 'm'); v.on(v.box(5, 6, 14, 30, 1, 5) & (np.abs(v.X - 5.5 - 3 * np.sin(v.Y * .7)) < 1), 'cr'); v.on(v.box(-4, 12, 12, 36, 1, 3) & (np.abs(v.X - 6 - 2.4 * np.sin(v.Y * .55)) < .8) & (v.Y > 22), 'cr'); return v
def coffinshape(v, k=0): w = np.where(v.Y < 38, 9.5 + (v.Y / 38) * 7.5, 17 - (v.Y - 38) / 18 * 7) - k; return (np.abs(v.X) < w) & (v.Y > k) & (v.Y < 56 - k)
@prop
def coffin_base():
    v = Vox(38, 58, 20, .72).mats(w='5a351d', w2='472815', w3='6d4326', g='d8a63c', g2='a87a24', r='8c1420', r2='6a0d18'); o = coffinshape(v); i = coffinshape(v, 2.5); v.put(o & (v.Z < 8) & (v.Z > -9), 'w'); v.put(i & (v.Z > -6), None); v.on(i & (v.Z < -5), 'r'); v.on(i & (v.Z < -5) & ((np.abs(v.X) % 6 < 1) | (v.Y % 7 < 1)), 'r2'); v.on(o & ~coffinshape(v, 1.2) & (v.Z > 5.5), 'g'); v.on((v.Y % 9 < 1) & (v.Z < 5.5) & ~i, 'w2')
    for y in (14, 34): v.put(v.box(-19, 19, y, y + 4, -1, 2) & ~v.box(-17.2, 17.2, 0, 60, -9, 9) & (np.abs(v.X) < 9.5 + y / 38 * 7.5 + 2.2), 'g2')
    return v
@prop
def coffin_lid():   # pivot = its lower middle, back side on z 8
    v = Vox(38, 58, 12, .72).mats(w='6d4326', w2='553219', w3='7f5231', g='d8a63c', g2='a87a24'); o = coffinshape(v); v.put(o & (v.Z > 0) & (v.Z < 3), 'w'); v.put(coffinshape(v, 3) & (v.Z >= 2) & (v.Z < 4), 'w3'); v.on(coffinshape(v, 3) & (v.Y % 9 < 1), 'w2'); v.on(o & ~coffinshape(v, 1.3) & (v.Z > 1), 'g'); v.put(v.box(-2, 2, 14, 46, 3, 6), 'g'); v.put(v.box(-8, 8, 33, 37, 3, 6), 'g'); v.on((v.Z > 4.9) & (v.box(-2, 2, 14, 46, 3, 6) | v.box(-8, 8, 33, 37, 3, 6)) & (v.X > 1) , 'g2'); return v
@prop
def duck():
    v = Vox(44, 44, 52, .72).mats(y='ffd21e', y2='ffe45c', y3='eeb20a', o='ff8a14', o2='d9650a', k='14161c', w='ffffff'); b = v.ell(0, 13, -3, 18, 13.5, 22); v.put(b & (v.Y > 0), 'y'); v.put(v.cap((0, 17, -17), (0, 26, -23), 6, 2.6), 'y'); v.put(v.ell(0, 31, 9, 12.5, 12.5, 12), 'y'); v.on(v.Y < 6, 'y3'); v.on((v.Y > 38) | ((v.Y > 22) & (v.Z < -8) & (v.Y > 24)), 'y2')
    for s in (-1, 1): v.put(v.ell(s * 16.5, 15, -4, 4.5, 7.5, 13), 'y3'); v.put(v.ell(s * 17.5, 16.5, -4, 4, 6, 11), 'y'); v.put(v.ell(s * 6.5, 34, 17.5, 3.1, 3.9, 3.4), 'k'); v.put(v.ell(s * 6.5 - 1.1, 35.8, 20, 1.4, 1.5, 1.2), 'w')
    v.put(v.ell(0, 28.5, 21, 7.4, 2.6, 6.4), 'o'); v.put(v.ell(0, 26.3, 20.5, 6.4, 1.7, 5.2), 'o2'); return v
@prop
def toilet():
    v = Vox(34, 58, 44, .75).mats(w='eef2f5', w2='d3dae1', w3='b6c0ca', b='2f9be8*', b2='7fd0ff*', s='f8fbfd', g='c8ced6', d='8b97a4'); v.put(v.cyl('y', 0, 5, 9, 0, 14, 7.5), 'w2'); v.put(v.cyl('y', 0, 6, 8, 12, 24, 14.5) & (v.Z > -10), 'w'); v.put(((v.X / 14.5) ** 2 + ((v.Z - 6) / 15.5) ** 2 < 1) & (v.Y > 23) & (v.Y < 27), 's'); k_ = np.clip((v.Y - 14) / 11, .3, 1); v.put(((v.X / 10.5 / k_) ** 2 + ((v.Z - 6.5) / 11.5 / k_) ** 2 < 1) & (v.Y > 17), None); v.put(((v.X / 9) ** 2 + ((v.Z - 6.5) / 10) ** 2 < k_ ** 2) & (v.Y > 17) & (v.Y < 20), 'b'); q = v.c == v.names['b']; v.on(q & (np.sin(np.arctan2(v.Z - 7, v.X) * 2 + np.hypot(v.X, v.Z - 7) * .8) > .3), 'b2')
    v.put(((v.X / 14) ** 2 + ((v.Y - 41) / 14.5) ** 2 < 1) & (v.Z > -11) & (v.Z < -8.6), 's'); v.on(((v.X / 11) ** 2 + ((v.Y - 41) / 11.5) ** 2 < 1) & (v.Z > -9.6) & (v.Z < -8.6), 'w2'); v.put(v.box(-15, 15, 26, 50, -21, -12), 'w'); v.put(v.box(-16, 16, 49, 53, -22, -11), 's'); v.on(v.box(-15, 15, 26, 28, -21, -11), 'w3'); v.put(v.box(-3, 3, 53, 55, -18, -14), 'g'); v.put(v.box(-10, 10, 0, 3, -14, 12), 'w3'); v.put(v.box(-6, 6, 3, 26, -16, -6), 'w2'); return v
@prop
def pie():
    v = Vox(40, 18, 40, .72, 'centre').mats(t='c4ccd4', t2='98a2ac', c='fff4dc', c2='f3dcb0', w='ffffff', r='e01830', r2='ff6a78', k='b8762e'); r = np.hypot(v.X, v.Z); v.put((r < 14 + (v.Y + 9) * .45) & (v.Y < -1), 't'); v.on((np.arctan2(v.Z, v.X) * 14 % 2 < 1) & (v.Y < -2), 't2'); v.put((r < 19) & (v.Y > -2) & (v.Y < 0), 'k'); v.put((r < 16) & (v.Y > -1) & (v.Y < 4 - r * r * .012), 'c')
    for i in range(10): a = i * math.pi / 5; v.put(v.ell(14 * math.cos(a), 1.5, 14 * math.sin(a), 4.6, 4, 4.6), 'w')
    for i in range(6): a = i * math.pi / 3; v.put(v.ell(6.5 * math.cos(a), 3.6, 6.5 * math.sin(a), 4, 3.4, 4), 'w' if i % 2 else 'c')
    v.put(v.ell(0, 6.2, 0, 3.4, 3, 3.4), 'r'); v.on(v.ell(-1, 7.4, 1, 1.4, 1.4, 1.4), 'r2'); return v
@prop
def gift_box():
    v = Vox(40, 32, 40, .75).mats(a='1aa7ff', b='0d86d8', r='ffd21e', r2='e0a90a', s='9fdcff'); v.put(v.box(-18, 18, 0, 30, -18, 18), 'a'); v.put(v.box(-16.5, 16.5, 2, 32, -16.5, 16.5), None); v.on(v.Y < 2, 'b'); v.on((np.abs(v.X) < 4) | (np.abs(v.Z) < 4), 'r'); v.on(((np.abs(v.X) > 3) & (np.abs(v.X) < 4)) | ((np.abs(v.Z) > 3) & (np.abs(v.Z) < 4)), 'r2'); v.on((v.c == 1) & (((v.X + v.Y) % 11 < 2) & ((v.X - v.Y) % 11 < 2) | ((v.Z + v.Y) % 11 < 2) & ((v.Z - v.Y) % 11 < 2)), 's'); return v
@prop
def gift_lid():
    v = Vox(44, 24, 44, .72).mats(a='1aa7ff', b='0d86d8', r='ffd21e', r2='e0a90a'); v.put(v.box(-20, 20, 0, 8, -20, 20), 'a'); v.put(v.box(-18, 18, -1, 6, -18, 18), None); v.on((np.abs(v.X) < 4.2) | (np.abs(v.Z) < 4.2), 'r')
    for s in (-1, 1): v.put(v.ell(s * 9, 13, 0, 8, 6, 4.5) & ~v.ell(s * 10, 13, 0, 4.6, 3.2, 6), 'r'); v.put(v.cap((s * 2, 9, 2), (s * 11, 8.6, 12), 2.4), 'r2')
    v.put(v.ell(0, 11.5, 0, 4, 4, 4), 'r2'); return v
@prop
def trap_base():
    v = Vox(64, 12, 64, .72).mats(a='565b63', b='3f434a', c='70767f', d='2a2d32', r='8f1a1a'); r = np.hypot(v.X, v.Z); v.put((r < 30) & (r > 25) & (v.Y < 4), 'a'); v.put(v.box(-30, 30, 0, 3, -4, 4), 'b'); v.put(v.box(-4, 4, 0, 3, -30, 30), 'b'); v.put((r < 9) & (v.Y < 6), 'c'); v.put((r < 7) & (v.Y < 7) & (v.Y > 5), 'r'); v.put(v.box(-32, -24, 0, 9, -5, 5), 'c'); v.put(v.box(24, 32, 0, 9, -5, 5), 'c'); v.on((v.f > 1.2) & (v.Y < 5), 'd'); return v
@prop
def trap_jaw():     # half ring standing up, hinge line through the pivot (x axis)
    v = Vox(64, 40, 12, .72).mats(a='6a7079', b='4a4f57', c='c9d0d8', d='90979f'); r = np.hypot(v.X, v.Y); v.put((r < 31) & (r > 25) & (np.abs(v.Z) < 3), 'a'); v.on((r > 29.5) | (np.abs(v.Z) > 2), 'b')
    for i in range(9):
        a = math.pi * (i + .5) / 9; t = (v.X * math.cos(a) + v.Y * math.sin(a)); n = -v.X * math.sin(a) + v.Y * math.cos(a); m = (t < 26) & (t > 14) & (np.abs(n) < (t - 14) / 12 * 4.4) & (np.abs(v.Z) < (t - 14) / 12 * 2.6); v.put(m, 'c'); v.on(m & (n > .8), 'd')
    return v
@prop
def cannon():       # barrel points to +z, pivot at the middle of the barrel's carriage
    v = Vox(40, 40, 64, .72).mats(a='3b3f47', b='2b2e35', c='545a64', g='d9a53a', g2='a87a22', w='6b4224', w2='523019', w3='835433', k='08090b'); v.put(v.cyl('z', 0, 22, 10.5, -20, 27, 8), 'a'); v.put(v.ell(0, 22, -20, 10.5, 10.5, 8), 'a'); v.put(v.ell(0, 22, -29, 3.4, 3.4, 3.4), 'g')
    for z, r in ((-19, 12), (-4, 11), (12, 10.2)): v.put(v.cyl('z', 0, 22, r, z, z + 4), 'g')
    v.put(v.cyl('z', 0, 22, 10.8, 25, 31), 'c'); v.put(v.cyl('z', 0, 22, 6, 6, 33), 'k'); v.on(v.cyl('z', 0, 22, 5.9, 6, 30), 'k'); v.on((v.Y > 28) & (v.c == 1), 'c')
    for s in (-1, 1): 
        q = np.hypot(v.Y - 11, v.Z + 2); w = (np.abs(v.X - s * 16) < 2.6); v.put(w & (q < 11.5) & (q > 8.5), 'w'); v.on(w & (q > 10.6), 'b'); v.put(w & (q < 10) & (np.abs(np.sin(np.arctan2(v.Y - 11, v.Z + 2) * 4)) < .32), 'w3'); v.put((np.abs(v.X - s * 16) < 3.6) & (q < 3), 'g2'); v.put(v.box(min(s * 10, s * 13.5), max(s * 10, s * 13.5), 6, 21, -24, 12), 'w2')
    v.put(v.box(-13, 13, 9, 13, -4, 0), 'w2'); return v
@prop
def glove():        # punches to +z... stands on its cuff, fist up: +y
    v = Vox(44, 52, 40, .72).mats(r='e3161e', r2='ff4a44', r3='b00c14', w='f4f4f4', w2='cfd3d8', g='ffd21e'); v.put(v.ell(0, 32, 0, 17, 18, 15), 'r'); v.put(v.ell(0, 36, 3, 16, 14, 14.5), 'r'); v.put(v.cap((-14, 22, 9), (-9, 36, 14), 6), 'r3'); v.on(v.cap((-14, 24, 11), (-9, 35, 16), 4), 'r'); v.put(v.cyl('y', 0, 0, 12.5, 0, 17), 'w'); v.on((v.Y > 5) & (v.Y < 9) & (v.Y < 17), 'w2'); v.put(v.cyl('y', 0, 0, 13.4, 13, 17), 'g'); v.on((v.Y > 41) & (v.c == 1), 'r2'); v.on((v.Y < 24) & (v.c == 1), 'r3'); v.on((np.abs(v.Y - 37 - v.X * .05) < .7) & (v.Z > 11), 'r3'); return v
@prop
def spring():
    v = Vox(28, 24, 28, .75).mats(a='c9d0d8', b='8a929c'); a = np.arctan2(v.Z, v.X); r = np.hypot(v.X, v.Z); h = (v.Y - (a / (2 * math.pi) % 1) * 8) % 8; m = (np.abs(r - 10) < 2) & (np.minimum(h, 8 - h) < 1.6); v.put(m, 'a'); v.on(m & (h > 4), 'b'); return v
@prop
def train():
    v = Vox(42, 56, 64, .75).mats(r='c41420', r2='8e0c16', k='1d2027', k2='31353e', g='e0ac3c', g2='a87a22', s='aab2bc', l='fff2b0*', w='7fc4ee', c='e8ecf0'); v.put(v.cyl('z', 0, 26, 13, -14, 28), 'k'); v.put(v.cyl('z', 0, 26, 14, 26, 30), 'k2'); v.put(v.cyl('z', 0, 26, 11, 29, 31.6), 'r'); v.put(v.cyl('z', 0, 26, 4, 30, 32), 'g')
    for z in (-6, 6, 18): v.put(v.cyl('z', 0, 26, 13.7, z, z + 2.4), 'g')
    v.put(v.cyl('y', 0, 20, 4, 36, 50, 5), 'k'); v.put(v.cyl('y', 0, 20, 6.8, 48, 53), 'k2'); v.put(v.cyl('y', 0, 20, 4.4, 50, 56), None); v.put(v.cyl('y', 0, 6, 4.4, 36, 45), 'g'); v.put(v.ell(0, 45, 6, 4.4, 3, 4.4), 'g'); v.put(v.box(-17, 17, 12, 50, -31, -13), 'r'); v.put(v.box(-13, 13, 32, 46, -40, -14), None); v.put(v.box(-20, 20, 49, 54, -32, -10), 'k2')
    for s in (-1, 1): v.put(v.box(min(s * 16, s * 18), max(s * 16, s * 18), 33, 44, -27, -17), 'w'); v.put(v.box(min(s * 5, s * 12), max(s * 5, s * 12), 34, 45, -14, -12), 'w')
    v.put(v.box(-15, 15, 9, 13, -31, 30), 'r2'); v.put(v.box(-18, 18, 12, 14, -14, 31), 'r'); v.put(v.box(-18, 18, 6, 14, 28, 31.8), 'r'); v.put(v.cyl('z', 0, 42, 4.6, 24, 30), 'g2'); v.put(v.cyl('z', 0, 42, 3.6, 29, 31.8), 'l')
    for s in (-1, 1):
        for z, r in ((-22, 9), (-3, 9), (14, 7), (25, 5)): q = np.hypot(v.Y - r, v.Z - z); w = np.abs(v.X - s * 16.5) < 2.6; v.put(w & (q < r), 'k2'); v.on(w & (q < r - 2) & (q > 2.4), 'r'); v.on(w & (q < 2.4), 'g')
        v.put(v.box(min(s * 18.6, s * 20.4), max(s * 18.6, s * 20.4), 7.5, 10, -23, 15), 's')
    for i in range(7): x = -15 + i * 5; v.put((np.abs(v.X - x) < 1.5) & (v.Y < 9) & (v.Y > 0) & (v.Z > 26) & (v.Z < 26 + (9 - v.Y) * .62), 'g2')
    return v
@prop
def piano():
    v = Vox(62, 48, 30, .75).mats(k='15161b', k2='26282f', k3='3a3d47', w='f6f4ec', w2='d8d5c8', b='08080a', g='dcae44', p='fbfaf4'); v.put(v.box(-30, 30, 0, 46, -14, 0), 'k'); v.put(v.box(-31, 31, 44, 48, -15, 2), 'k2'); v.put(v.box(-30, 30, 17, 22, 0, 13), 'k'); v.put(v.box(-28, 28, 21, 23, 1, 12), 'w')
    for i in range(28): x = -28 + i * 2; v.on((np.abs(v.X - x) < .55) & (v.Y > 21) & (v.Z > 1), 'w2')
    for i in range(28): 
        if i % 7 in (0, 1, 3, 4, 5): x = -26.5 + i * 2; v.put((np.abs(v.X - x) < 1) & (v.Y > 22) & (v.Y < 24.4) & (v.Z > 0) & (v.Z < 7), 'b')
    for s in (-1, 1): v.put(v.box(min(s * 26, s * 31), max(s * 26, s * 31), 0, 24, -14, 14), 'k2'); v.put(v.box(min(s * 28, s * 31), max(s * 28, s * 31), 22, 26, 0, 14), 'k2')
    v.put(v.box(-24, 24, 27, 41, 0, 1), 'k3'); v.put(v.box(-9, 9, 26, 38, 1, 2.6), 'p'); v.put(v.box(-26, 26, 25, 26, 0, 3), 'g'); [v.put(v.box(x - 1.4, x + 1.4, 1, 3, 0, 5), 'g') for x in (-5, 0, 5)]; v.on((v.Z > -1) & (v.Y < 15) & (np.abs(v.X) < 24) & ((np.abs(v.X) > 22) | (v.Y > 13) | (v.Y < 5)), 'k3'); return v
@prop
def ufo():
    v = Vox(64, 34, 64, .75, 'centre').mats(a='aeb8c4', b='8793a2', c='d6dde6', d='5a6472', g='7fffb0*', y='ffe04a*', l='7af0ff*', gl='9fe8ff', al='58d83a', k='101216'); r = np.hypot(v.X, v.Z); v.put((r < 31) & (np.abs(v.Y + 3) < 6.5 * (1 - (r / 31.5) ** 2) ** .5 + .6), 'a'); v.on((v.Y > -3) & (r < 24), 'c'); v.on(v.Y < -4, 'b'); v.on((np.abs(v.Y + 3) < 1.6) & (r > 26), 'd')
    for i in range(12): a = i * math.pi / 6; v.put(v.ell(28.5 * math.cos(a), -2.6, 28.5 * math.sin(a), 2.6, 2.6, 2.6), 'y' if i % 2 else 'g')
    v.put(v.cyl('y', 0, 0, 13, 2, 5), 'd'); v.put(v.ell(0, 4, 0, 11.6, 11, 11.6) & (v.Y > 4), 'gl'); v.put(v.ell(0, 4, 0, 10, 9.6, 10) & (v.Y > 4), None); v.put((v.ell(0, 4, 0, 11.6, 11, 11.6) & (v.Y > 4) & (v.Z > 2) & (np.abs(v.X) < 8) & (v.Y < 13)), None); v.put(v.ell(0, 9, 0, 4.4, 5, 4.2), 'al'); [v.put(v.ell(s * 2, 9.6, 3.6, 1.4, 1.9, 1.2), 'k') for s in (-1, 1)]; v.put(v.cyl('y', 0, 0, 10, -12, -8), 'd'); v.put(v.cyl('y', 0, 0, 8, -13, -10), 'l'); return v
@prop
def shark():        # nose up (+y), jaws open: jumps out of the ground
    v = Vox(46, 64, 46, .75).mats(a='5c7488', b='49606f', c='74909f', w='eef3f5', r='8e1626', r2='c42c3c', t='ffffff', k='0c0e12'); R = np.interp(v.Y, [0, 14, 30, 46, 58, 64], [9.5, 13.5, 15, 13.4, 8.4, 3]); q = np.sqrt((v.X) ** 2 + (v.Z * 1.04) ** 2); v.put(q < R, 'a'); v.on((v.Z > 4 + np.abs(v.X) * .1) & (v.Y < 52), 'w'); v.on((v.Z < -8) & (v.f > .2), 'b'); v.on((v.Z < -4) & (v.f < -1), 'c')
    m = (v.Y > 34) & (v.Z > 1 + (64 - v.Y) * .02) & (np.abs(v.Z - 6 - (v.Y - 34) * .16) < (v.Y - 33) * .24); v.put(m & (q < R + 1), None); deep = (v.Y > 30) & (v.Y < 37) & (q < 11); v.put(deep & (v.Z > 0), 'r'); v.on((nd.binary_dilation(m, iterations=1)) & (q < R - 1.6), 'r2')
    for z0, up in ((0, 1), (1, -1)):
        for i in range(9): y = 38 + i * 2.6; z = 6 + (y - 34) * .16 + (-1 if z0 == 0 else 1) * ((y - 33) * .24); rr = np.interp(y, [30, 46, 58, 64], [15, 13.4, 8.4, 3]) - 1.4; [v.put(v.ell(s * math.sqrt(max(0, rr * rr - z * z)), y, z + up * 1.2, 1.3, 1.3, 1.9), 't') for s in (-1, 1) if rr * rr > z * z]
    for s in (-1, 1): v.put(v.ell(s * 11.6, 45, -4, 1.8, 2, 2), 'k'); f = (np.abs(v.Y - 20 + (np.abs(v.X) - 13) * .8) < 5.4 - (np.abs(v.X) - 13) * .42) & (v.X * s > 11) & (np.abs(v.Z - 1) < 2); v.put(f, 'b'); [v.on((np.abs(v.Y - y) < .6) & (np.abs(v.Z) < 5) & (v.X * s > 11), 'k') for y in (29, 32)]
    v.put((np.abs(v.X) < 2) & (v.Z < -11) & (v.Z > -23) & (np.abs(v.Y - 22 - (v.Z + 12) * .55) < 7 + (v.Z + 12) * .55), 'b'); return v
@prop
def fin():
    v = Vox(8, 30, 34, .75).mats(a='5c7488', b='49606f'); v.put((np.abs(v.X) < 3.4 - v.Y * .09) & (v.Z < 15 - v.Y * .72) & (v.Z > -15 + (v.Y ** 1.7) * .035), 'a'); v.on(v.Z < -9 + v.Y * .1, 'b'); return v
@prop
def tentacle():     # one segment, y up; bottom r 12, top r 10.5
    v = Vox(34, 22, 34, .75).mats(a='6a1f9c', b='4f1378', c='8a35c4', s='f0a8e6', s2='c874c0'); v.put(v.cyl('y', 0, 0, 14.5, 0, 22, 12.6), 'a'); v.on((v.Z < -6) & (v.f > -.1), 'b'); v.on((v.Z < -10) & (v.f < -.7), 'c')
    for y in (6, 16): [v.put(v.cyl('z', x, y, 4.2, 8, 15.5), 's') or v.put(v.cyl('z', x, y, 1.9, 13, 16), 's2') for x in (-6, 6)]
    return v
@prop
def tentacle_tip():
    v = Vox(30, 40, 30, .75).mats(a='6a1f9c', b='4f1378', c='8a35c4', s='f0a8e6', s2='c874c0'); v.put(v.cyl('y', 0, 0, 13, 0, 34, 3.4), 'a'); v.put(v.ell(0, 34, 0, 3.6, 5, 3.6), 'c'); v.on((v.Z < -4) & (v.f > 0), 'b'); [v.put(v.cyl('z', 0, y, 3.8 - y * .06, 4, 13.5 - y * .27), 's') for y in (6, 15, 23)]; return v
@prop
def reaper():
    v = Vox(56, 64, 40, .74).mats(k='17161f', k2='0e0d14', k3='262433', p='3b2a5c', b='e6e0cc', b2='b8b096', e='b45cff*', h='000000'); y = v.Y; rad = np.interp(y, [0, 8, 30, 42, 46], [17, 15, 12.5, 14.5, 9]); wav = 1.6 * np.sin(np.arctan2(v.Z, v.X) * 9 + y * .25) * np.clip(1 - y / 34, 0, 1); q = np.hypot(v.X, v.Z * 1.25); v.put((q < rad + wav) & (y < 46) & (y > 4 + 4 * np.sin(np.arctan2(v.Z, v.X) * 7) + 3 * np.sin(np.arctan2(v.Z, v.X) * 3)), 'k'); v.put((q < rad - 3) & (y < 12), None); v.on((wav < -.6) & (y < 40), 'k2'); v.on(wav > 1.0, 'k3')
    v.put(v.ell(0, 52, -1, 11.6, 12, 11.6), 'k'); v.put(v.ell(0, 51, 7, 8.2, 9.4, 9), None); v.on(v.ell(0, 51, 5, 9, 10, 9), 'h'); v.put(v.ell(0, 51.4, 2.4, 6.2, 6.4, 5.4), 'b'); v.put(v.box(-4, 4, 43.6, 47, 2, 7), 'b'); [v.on((np.abs(v.X - x) < .55) & (y < 47) & (y > 43) & (v.Z > 5.4), 'h') for x in (-2.6, -.9, .9, 2.6)]
    for s in (-1, 1): v.put(v.ell(s * 2.8, 52, 7.4, 1.9, 2, 2.4), 'h'); v.put(v.ell(s * 2.8, 52, 8.7, 1.5, 1.5, 1.2), 'e'); v.put(v.cap((s * 12, 40, 0), (s * 20, 28, 9), 6, 5), 'k'); v.on(v.cap((s * 18, 31, 7), (s * 20, 28, 9), 6), 'p'); v.put(v.ell(s * 21, 26, 13, 2.6, 2.6, 4), 'b'); [v.put(v.cap((s * 21 + d, 26, 15), (s * 21 + d * 1.2, 23, 18), 1), 'b2') for d in (-1.8, 0, 1.8)]
    v.put(v.ell(0, 49.5, 7.6, 1, 1.4, 1), 'h'); v.on((y > 44) & (y < 46) & (q > 8), 'p'); return v
@prop
def satellite():
    v = Vox(64, 28, 28, .75, 'centre').mats(g='d9b04a', g2='a87f2a', s='c9d1da', s2='8f99a6', b='1c4fa8', b2='3f86e8', l='ff5a4a*', k='22262e'); v.put(v.box(-9, 9, -8, 8, -8, 8), 'g'); v.on((v.f > .5), 'g2'); v.put(v.cyl('y', 0, 0, 7, -14, -8, 4), 's'); v.put(v.cyl('y', 0, 0, 4.4, -14, -11), 'l')
    for s in (-1, 1): v.put(v.box(min(s * 9, s * 13), max(s * 9, s * 13), -1.4, 1.4, -1.4, 1.4), 's2'); p = v.box(min(s * 13, s * 32), max(s * 13, s * 32), -1, 1, -12, 12); v.put(p, 'b'); v.on(p & ((np.abs(v.X) % 5 < 1) | (v.Z % 6 < 1)), 's2'); v.on(p & (v.f > 1), 'b2')
    v.put(v.ell(0, 11, 0, 9, 3.4, 9) & ~v.ell(0, 13, 0, 8, 3.6, 8), 's'); v.put(v.cyl('y', 0, 0, .9, 8, 14), 's2'); return v
@prop
def crystal():      # big amethyst spike, base at the pivot
    v = Vox(26, 64, 26, .75).mats(a='9a4cf0*', b='7a2cd0*', c='c890ff*', d='f0dcff*', e='5a1aa6*'); y = v.Y; w = np.where(y < 46, 8.5 + y * .06, (64 - y) * .62); h = np.maximum(np.abs(v.X), np.abs(v.X) * .5 + np.abs(v.Z) * .866); v.put(h < w, 'a'); v.on((v.Z > 0) & (v.X < -2 + y * .02), 'c'); v.on((v.X > 4), 'b'); v.on((v.Z < -4), 'e'); v.on(edge(h < w) & (np.abs(np.abs(v.X) - w * .98) < 1) & (v.Z > 0), 'd'); v.on((y > 46) & (v.X < 0) & (v.Z > 0), 'd'); return v
@prop
def fist():         # titan's stone fist, knuckles down
    v = Vox(52, 64, 46, .74).mats(a='8d949c', b='757c84', c='a7aeb6', d='5b6169', m='5f8f3a', g='ffb52e*', k='3b3f45'); v.put(v.box(-18, 18, 5, 32, -15, 15), 'a')
    for i in range(4): x = -13.6 + i * 9; v.put(v.ell(x, 7, 4, 5.6, 7, 12.5), 'a'); v.put(v.ell(x, 14, 12, 5, 8, 6), 'c')
    v.put(v.cap((19, 24, 4), (6, 13, 19), 5.4), 'b'); v.put(v.cyl('y', 0, 0, 14, 30, 64, 17), 'b'); v.put(v.cyl('y', 0, 0, 17.5, 36, 42), 'd'); v.put(v.cyl('y', 0, 0, 19, 54, 59), 'd'); v.on((v.f > 1) & (v.c > 0), 'b'); v.on((v.f < -1.2), 'c'); [v.on((np.abs(v.X - x) < .7) & (v.Y < 24) & (v.Z > 2), 'k') for x in (-9.1, -.1, 8.9)]; v.on(v.shell() & (np.abs(np.sin(v.X * .28 + v.Y * .2) + np.sin(v.Z * .31 - v.Y * .16)) < .09), 'g'); v.on((v.Y > 40) & (v.f > .7) & (v.Y < 62), 'm'); return v
@prop
def bird():         # phoenix body, flies to +z; wings are separate
    v = Vox(30, 34, 60, .75, 'centre').mats(r='ff4a10*', o='ff8a1c*', y='ffd04a*', w='fff4c0*', k='3a0a04', d='d42a08*'); v.put(v.ell(0, 0, 0, 7.5, 7.5, 13), 'o'); v.put(v.cap((0, 3, 9), (0, 9, 17), 4.8, 4), 'o'); v.put(v.ell(0, 11, 19, 4.8, 4.6, 5.4), 'y'); v.put(v.cap((0, 10.4, 23), (0, 8.4, 28), 2, .8), 'w'); [v.put(v.ell(s * 4.2, 12, 20.4, 1, 1.2, 1.3), 'k') for s in (-1, 1)]; [v.put(v.cap((0, 14, 17), (x, 16.5, 11 - abs(x)), 1.1), 'r') for x in (-3, 0, 3)]; v.on((v.Y < -2) & (v.Z > -9), 'y')
    for i, x in enumerate((-9, -4.5, 0, 4.5, 9)): v.put(v.cap((x * .3, 0, -10), (x, -3 - abs(x) * .2, -28 + abs(x) * .5), 2.4, 1.2), 'r' if i % 2 else 'o'); v.put(v.ell(x, -3 - abs(x) * .2, -27 + abs(x) * .5, 2.2, 1.6, 2.6), 'y')
    v.on((v.Y > 4) & (v.Z < 6) & (v.f > 0), 'd'); return v
@prop
def popper():
    v = Vox(28, 44, 28, .75).mats(a='fc00e3', b='00a4fc', c='fce300', d='ffffff', k='2a2430'); r = 3 + v.Y * .24; v.put((np.hypot(v.X, v.Z) < r) & (v.Y < 40), 'a'); v.on(((np.arctan2(v.Z, v.X) * 3 / math.pi * 2 + v.Y * .22) % 3 < 1), 'b'); v.on(((np.arctan2(v.Z, v.X) * 3 / math.pi * 2 + v.Y * .22) % 3 > 2), 'c'); v.put((np.hypot(v.X, v.Z) < r - 1.6) & (v.Y > 34), None); v.on((v.Y > 38), 'd'); v.put(v.cyl('y', 0, 0, 1.4, 0, 3), 'k'); return v
@prop
def rocketship():
    v = Vox(44, 64, 44, .74).mats(w='eef1f4', w2='c6ccd4', r='e2202a', r2='a8121c', b='66c8ff', g='8a929c', k='2a2d34', y='ffd21e'); r = np.interp(v.Y, [8, 16, 30, 44, 54, 64], [8.4, 11, 12, 10.6, 6.4, .8]); q = np.hypot(v.X, v.Z); v.put((q < r) & (v.Y > 8), 'w'); v.on(v.Y > 46, 'r'); v.on((v.Y > 20) & (v.Y < 23), 'r'); v.on((v.Y > 44) & (v.Y < 46), 'g'); v.on((v.X > 5) & (v.c == 1), 'w2'); v.put(v.cyl('y', 0, 0, 6, 3, 9, 8), 'k'); v.put(v.cyl('z', 0, 34, 5.6, 8, 13), 'g'); v.put(v.cyl('z', 0, 34, 3.8, 10, 13.6), 'b')
    for a in (0, 90, 180, 270): c, s = round(math.cos(math.radians(a))), round(math.sin(math.radians(a))); t = v.X * c + v.Z * s; n = -v.X * s + v.Z * c; f = (np.abs(n) < 1.6) & (t > 8) & (t < 21) & (v.Y > (t - 8) * -.1 + 1) & (v.Y < 25 - (t - 8) * 1.1); v.put(f, 'r'); v.on(f & (t > 18), 'r2')
    return v
@prop
def meteor():
    v = Vox(48, 48, 48, .75, 'centre').mats(a='2c2426', b='3d3234', c='1c1618', l='ff8a14*', l2='ffd04a*', l3='e84a08*'); n = nd.gaussian_filter(np.random.default_rng(8).random(v.n), 4); n = (n - n.mean()) / n.std(); q = np.sqrt(v.X ** 2 + v.Y ** 2 + v.Z ** 2); v.put(q < 20 + n * 1.9, 'a'); v.on(n > .6, 'b'); v.on(n < -.8, 'c'); w = np.abs(nd.gaussian_filter(np.random.default_rng(5).random(v.n), 3.4) - .5); w = w / w.std(); v.on(v.shell(2) & (w < .26), 'l3'); v.on(v.shell(2) & (w < .17), 'l'); v.on(v.shell(2) & (w < .07), 'l2'); return v
@prop
def egg():
    v = Vox(28, 36, 28, .75).mats(g='ffcf3a', g2='ffe98a', g3='e09a12', w='fffbe0'); R = np.interp(v.Y, [0, 6, 13, 24, 32, 36], [5, 11, 13, 10, 5, 0]); q = np.hypot(v.X, v.Z); v.put(q < R, 'g'); v.on((v.Y < 7), 'g3'); v.on((v.X < -3) & (v.Y > 14) & (v.Z > 0), 'g2'); v.on(v.ell(-5, 23, 7, 2.6, 3.4, 4), 'w'); return v
@prop
def globe_base():
    v = Vox(60, 18, 60, .75).mats(w='6b3f20', w2='4f2c14', g='e0b040', g2='b07f22', s='f6faff', s2='d6e4f2'); r = np.hypot(v.X, v.Z); v.put((r < 29.5) & (v.Y < 4), 'w2'); v.put((r < 27.5 - np.abs(v.Y - 8) * .3) & (v.Y >= 4) & (v.Y < 12), 'w'); v.put((r < 28.6) & (v.Y >= 11) & (v.Y < 14), 'g'); v.on((r < 28.6) & (v.Y >= 11) & (v.Y < 12), 'g2'); v.put((r < 25) & (v.Y >= 13) & (v.Y < 15.5 + v.f * .8), 's'); v.on((v.f > .8) & (v.Y > 14), 's2'); v.put(v.box(-10, 10, 5, 11, 26, 29), 'g'); return v
@prop
def hook():
    v = Vox(34, 48, 12, .75, 'centre').mats(a='3c4048', b='2a2d33', c='5f6570', g='ff5a14*'); q = np.hypot(v.X, v.Y + 8); a = np.arctan2(v.Y + 8, v.X); m = (np.abs(q - 11) < 3.2 - 1.6 * np.clip((a + math.pi) / math.pi, 0, 1) * (v.Y < -8)) & (np.abs(v.Z) < 2.8) & ~((v.X < 0) & (v.Y > -8)); v.put(m, 'a'); v.put(v.box(-2.6, 2.6, 2, 18, -2.6, 2.6), 'a'); v.put((np.abs(np.hypot(v.X, v.Y - 19) - 4) < 1.7) & (np.abs(v.Z) < 1.8), 'b'); v.on((v.Z > 1.6), 'c'); t = (v.X < -4) & (v.X > -16) & (v.Y < 4) & (v.Y > -9) & (np.abs(v.Z) < 1.8) & (np.abs(v.X + 11.4 + (v.Y + 8) * .0) < (4 - v.Y) * .27); v.put(t, 'c'); v.on(v.box(-1, 1, 4, 16, 2, 3), 'g'); return v

FONT = dict(E=('#####', '#####', '##...', '####.', '####.', '##...', '#####', '#####'), Z=('#####', '#####', '...##', '..##.', '.##..', '##...', '#####', '#####'), B=('####.', '#####', '##.##', '####.', '##.##', '##.##', '#####', '####.'), A=('.###.', '#####', '##.##', '##.##', '#####', '#####', '##.##', '##.##'), N=('##..#', '###.#', '###.#', '#####', '#####', '#.###', '#.###', '#..##'), D=('####.', '#####', '##.##', '##.##', '##.##', '##.##', '#####', '####.'))
def letters(v, word, x, y, px, m, z0, z1, gap=1):     # block letters, x = left edge
    for ch in word:
        for r, row in enumerate(FONT[ch]):
            for c, k in enumerate(row):
                if k == '#': v.put(v.box(x + c * px, x + (c + 1) * px, y + (7 - r) * px, y + (8 - r) * px, z0, z1), m)
        x += (5 + gap) * px
@prop
def word_ez():      # pivot = middle of the bottom
    v = Vox(62, 46, 18, .75).mats(a='fff6a0*', b='ffe22a*', c='ffc41a*', d='ff9a14*', e='ff7206*', s='a83c00', s2='7c2a00', o='3a1200'); letters(v, 'EZ', -27.5, 3, 5, 's', -5, 6); m = v.c > 0; v.put(nd.binary_dilation(m, iterations=1) & (v.Z > -7) & (v.Z < 3) & ~m, 'o'); v.on((v.Z < 0) & m, 's2'); f = m & (v.Z > 4)
    for i, k in enumerate('edcba'): v.on(f & (v.Y > 3 + i * 8), k)
    return v
@prop
def word_banned():
    v = Vox(64, 18, 10, .74).mats(a='ffb0a0*', b='ff5a4a*', c='ff2018*', d='d80a0a*', s='7a0000', o='2a0004'); letters(v, 'BANNED', -30, 1, 1.8, 's', -3, 4, .75); m = v.c > 0; v.put(nd.binary_dilation(m, iterations=1) & (v.Z > -4) & (v.Z < 2) & ~m, 'o'); f = m & (v.Z > 3)
    for i, k in enumerate('dcba'): v.on(f & (v.Y > 1 + i * 4), k)
    return v
@prop
def banhammer():    # stands on its head, handle up
    v = Vox(48, 64, 30, .75).mats(a='30323a', b='22242b', c='4a4d58', g='ffc93a', g2='c98a18', r='ff2a1a*', r2='ff8a5a*', h='4a2618', h2='6b3a24'); v.put(v.box(-20, 20, 2, 24, -11, 11), 'a'); v.put(v.box(-23, -17, 0, 26, -13, 13), 'c'); v.put(v.box(17, 23, 0, 26, -13, 13), 'c'); v.on(edge(v.box(-23, -17, 0, 26, -13, 13)) & ((np.abs(v.Z) > 11.4) & ((v.Y < 1.6) | (v.Y > 24.4))), 'g'); v.on(edge(v.box(17, 23, 0, 26, -13, 13)) & ((np.abs(v.Z) > 11.4) & ((v.Y < 1.6) | (v.Y > 24.4))), 'g')
    v.on(v.box(-17, 17, 0, 30, -20, 20) & ((v.Y < 4) | (v.Y > 22)), 'g'); v.on(v.box(-17, 17, 0, 30, -20, 20) & ((v.Y < 3) | (v.Y > 23)), 'g2'); v.on((np.abs(v.Z) < 1.5) & (np.abs(v.X) > 17), 'r')
    for s in (1, -1):
        n = Vox(48, 64, 30, .75).mats(q='ffffff'); letters(n, 'BAN', -15.5, 5, 1.8, 'q', 10, 12); q = (n.c > 0) if s > 0 else (n.c > 0)[::-1, :, ::-1]; v.put(q, 'r'); v.on(q & (v.Y > 13), 'r2')
    v.put(v.cyl('y', 0, 0, 5, 24, 29), 'g'); v.put(v.cyl('y', 0, 0, 3, 28, 58), 'h'); v.on((np.sin(v.Y * 1.1 + np.arctan2(v.Z, v.X)) > .4) & (v.Y > 29) & (v.Y < 56), 'h2'); v.put(v.cyl('y', 0, 0, 4.6, 55, 60), 'g'); v.put(v.ell(0, 61, 0, 4, 3, 4), 'r'); return v

def write(out, names=None):
    T, M, I = (f'{out}/chickensmp/{d}/kfx' for d in ('textures/item', 'models', 'items'))
    for d in (T, M, I): os.makedirs(d, exist_ok=True)
    for n, f in P.items():
        if names and n not in names: continue
        E, im, t = f().out(); im.save(f'{T}/{n}.png', optimize=True); json.dump(dict(texture_size=[t, t], textures={'0': f'chickensmp:item/kfx/{n}', 'particle': f'chickensmp:item/kfx/{n}'}, elements=E, display={}), open(f'{M}/{n}.json', 'w'), separators=(',', ':')); json.dump(dict(model=dict(type='minecraft:model', model=f'chickensmp:kfx/{n}')), open(f'{I}/{n}.json', 'w'), separators=(',', ':')); print(f'{n:14} {len(E):5} cubes {os.path.getsize(f"{M}/{n}.json") // 1024} KB')
if __name__ == '__main__': write(sys.argv[1], sys.argv[2:])
