"""Voxel sculpting for Minecraft item models.

A Sculpt is a 2D pixel drawing where every pixel also has a thickness, so blades get real bevels. mesh() turns it into
as few cubes as possible (greedy rectangles per thickness), the drawing itself is the texture of the front and back.
box() adds free 3D parts (gems, spikes, rings) with a material swatch from the same texture."""
import json, math
import numpy as np
from PIL import Image
from scipy import ndimage as nd

def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def ramp(*hexes, n=9):
    """n colours from dark to light through the given stops"""
    c = np.array([rgb(h) for h in hexes], float); x = np.linspace(0, len(c) - 1, n); i = np.minimum(x.astype(int), len(c) - 2); t = (x - i)[:, None]
    return c[i] * (1 - t) + c[i + 1] * t
BLACKSTONE = ramp('0b080b', '1c161b', '2f262c', '463a40', '655659')
GOLD = ramp('5a3208', '9c6210', 'd99a1e', 'f7cf4a', 'fff3b0')
LAVA = ramp('8a1200', 'd63a00', 'ff7a08', 'ffc02e', 'fff6b8')
LEATHER = ramp('1d0f0a', '38201a', '5a3527', '7d5038')
BONE = ramp('4a4030', '8c7d60', 'c9bb95', 'eee6c8')
ICE = ramp('1c4f9c', '3f8fdc', '7cc6f7', 'bfeaff', 'ffffff')
DEEPICE = ramp('0a2058', '143e96', '2468cc', '52a2f0', 'a8dcff')
SILVER = ramp('39445a', '67758e', 'a0aec4', 'd6dfec', 'ffffff')
NAVY = ramp('070d24', '101d48', '1c3276', '3052a8')
CYAN = ramp('0070c8', '00aef5', '5fe6ff', 'd8ffff', 'ffffff')
VOID = ramp('06030c', '120a20', '22143a', '37225a', '553784')
PURPUR = ramp('4a2c50', '7a4e80', 'aa78aa', 'd2a6d0', 'f2d8f0')
ENDSTONE = ramp('6e7048', 'a5a873', 'd6da9f', 'f3f5cf')
VGLOW = ramp('4b0096', '9a18e6', 'dc4dff', 'ffa6ff', 'ffffff')
OBS = ramp('07040d', '140c22', '241736', '3a2756', '5e4586')

class Sculpt:
    def __init__(s, w=96, h=96, unit=.5, cx=None, top=32, tex=128, frames=1, z0=8):
        """w x h pixels, one pixel = `unit` model units; pixel column cx is the middle (x = 8), row 0 is at y = top"""
        s.z0 = z0; s.W, s.H, s.u, s.cx, s.top, s.tex, s.frames = w, h, unit, w / 2 if cx is None else cx, top, tex, frames
        s.col = np.zeros((h, w, 3)); s.dep = np.zeros((h, w)); s.glow = np.zeros((h, w), bool); s.pi = np.zeros((h, w), int); s.pals = []; s.li = np.zeros((h, w))
        s.Y, s.X = np.mgrid[0:h, 0:w] + .5
        s.boxes = []; s.mats = {}; s.anim = None; s.rng = np.random.default_rng(7)
        s.dith = np.where((np.indices((h, w)).sum(0)) % 2 == 0, .25, -.25)
        s.noise = nd.gaussian_filter(s.rng.random((h, w)), 1.1); s.noise = (s.noise - s.noise.mean()) / s.noise.std()
        s.fine = s.rng.normal(size=(h, w))
    # ---- shapes: boolean masks
    def circle(s, x, y, r): return np.hypot(s.X - x, s.Y - y) <= r
    def ell(s, x, y, rx, ry): return ((s.X - x) / rx) ** 2 + ((s.Y - y) / ry) ** 2 <= 1
    def rect(s, x0, y0, x1, y1): return (s.X >= x0) & (s.X <= x1) & (s.Y >= y0) & (s.Y <= y1)
    def poly(s, pts):
        m = np.zeros((s.H, s.W), bool); n = len(pts); j = n - 1
        for i in range(n):
            (xi, yi), (xj, yj) = pts[i], pts[j]
            if yi != yj: m ^= ((yi > s.Y) != (yj > s.Y)) & (s.X < (xj - xi) * (s.Y - yi) / (yj - yi) + xi)
            j = i
        return m
    def curve(s, pts, w0, w1=None, n=120):
        """tapered stroke along a Catmull-Rom curve; returns (mask, position 0..1, signed side)"""
        P = np.array(pts, float); P = np.vstack([2 * P[0] - P[1], P, 2 * P[-1] - P[-2]]); L = []
        for i in range(1, len(P) - 2):
            for t in np.linspace(0, 1, n // (len(P) - 3), endpoint=False):
                a, b, c, d = P[i-1:i+3]; L.append(.5 * (2 * b + (c - a) * t + (2*a - 5*b + 4*c - d) * t*t + (3*b - a - 3*c + d) * t**3))
        L.append(P[-2]); L = np.array(L); w1 = w0 if w1 is None else w1
        D = np.hypot(s.X[..., None] - L[:, 0], s.Y[..., None] - L[:, 1]); k = D.argmin(-1); q = k / (len(L) - 1)
        T = np.gradient(L, axis=0); side = (s.X - L[k, 0]) * -T[k, 1] + (s.Y - L[k, 1]) * T[k, 0]; side /= np.hypot(T[k, 0], T[k, 1]) + 1e-9
        wd = w0(q) if callable(w0) else w0 + (w1 - w0) * q
        return D.min(-1) <= wd, q, side
    @staticmethod
    def edge(m): return nd.distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1]
    # ---- painting
    def paint(s, m, pal, light=.5, dep=None, tex=.35, glow=False, bevel=True, grain=None):
        """light: 0..1 number or array; bevel adds a bright top-left and a dark bottom-right rim"""
        L = np.broadcast_to(np.asarray(light, float), m.shape) * (len(pal) - 1)
        L = L + s.dith * tex * 1.6 + s.noise * tex * .8 + (grain if grain is not None else 0)
        if bevel:
            up = m & ~np.roll(m, 1, 0); lf = m & ~np.roll(m, 1, 1); dn = m & ~np.roll(m, -1, 0); rt = m & ~np.roll(m, -1, 1)
            L = L + 1.5 * (up | lf) - 1.4 * ((dn | rt) & ~(up | lf))
        i = np.clip(np.round(L), 0, len(pal) - 1).astype(int)
        s.col[m] = pal[i][m]
        if dep is not None: s.dep = np.where(m, np.broadcast_to(dep, m.shape), s.dep)
        s.glow = np.where(m, glow, s.glow); s.pals.append(pal); s.pi[m] = len(s.pals) - 1; s.li[m] = i[m]
    def cut(s, m): s.dep = np.where(m, 0, s.dep)
    def tint(s, m, color, a): s.col[m] = s.col[m] * (1 - a) + np.array(rgb(color)) * a
    def mat(s, name, pal, light=.5, tex=.5, glow=False, fn=None, size=14):
        """material swatch for box(): size x size pixels"""
        s.mats[name] = dict(pal=pal, light=light, tex=tex, glow=glow, fn=fn, n=size)
    def box(s, a, b, m, rot=None, glow=None, shade=True):
        """a, b: corners in model units (x right, y up, z towards the viewer); rot = (origin, axis, angle)"""
        s.boxes.append((tuple(map(float, a)), tuple(map(float, b)), m, rot, glow, shade))
    def gem(s, x, y, z, r, m, glow=True):
        """cut stone: three nested turned cubes"""
        o = (x, y, z)
        s.box((x-r*.72, y-r*.72, z-r*.72), (x+r*.72, y+r*.72, z+r*.72), m, (o, 'z', 45), glow)
        s.box((x-r*.7, y-r*.7, z-r*.7), (x+r*.7, y+r*.7, z+r*.7), m, None, glow)
        s.box((x-r*.72, y-r*.72, z-r*.72), (x+r*.72, y+r*.72, z+r*.72), m, (o, 'y', 45), glow)
        s.box((x-r*.72, y-r*.72, z-r*.72), (x+r*.72, y+r*.72, z+r*.72), m, (o, 'x', 45), glow)
    def ring(s, x, y, z, r, w, d, m, axis='z', glow=None, n=8, half=0):
        """ring of n (8 or 16) bars around `axis`; w = bar thickness, d = depth along the axis"""
        for i in range(n):
            ang = 360 / n * i + half; k = r * math.tan(math.pi / n) + w * .28
            base = round(ang / 90) * 90; off = ang - base; ra = math.radians(base)
            c, sn = round(math.cos(ra)), round(math.sin(ra)); lo, hi = r - w / 2, r + w / 2
            if c: u0, u1, v0, v1 = (lo, hi, -k, k) if c > 0 else (-hi, -lo, -k, k)
            else: u0, u1, v0, v1 = (-k, k, lo, hi) if sn > 0 else (-k, k, -hi, -lo)
            if axis == 'z': a, b = (x+u0, y+v0, z-d/2), (x+u1, y+v1, z+d/2)
            elif axis == 'y': a, b = (x+u0, y-d/2, z-v1), (x+u1, y+d/2, z-v0)
            else: a, b = (x-d/2, y+u0, z+v0), (x+d/2, y+u1, z+v1)
            s.box(a, b, m, ((x, y, z), axis, off) if abs(off) > .01 else None, glow)
    # ---- output
    def _rects(s, m):
        m = m.copy(); out = []
        while m.any():
            y, x = np.unravel_index(np.argmax(m), m.shape)
            w = 1
            while x + w < s.W and m[y, x + w]: w += 1
            h = 1
            while y + h < s.H and m[y + h, x:x + w].all(): h += 1
            # try tall first as well, keep the bigger one
            h2 = 1
            while y + h2 < s.H and m[y + h2, x]: h2 += 1
            w2 = 1
            while x + w2 < s.W and m[y:y + h2, x + w2].all(): w2 += 1
            if w2 * h2 > w * h: w, h = w2, h2
            m[y:y+h, x:x+w] = False; out.append((x, y, w, h))
        return out
    def mesh(s):
        T = s.tex; f = 16 / T; E = []
        D = np.pad(s.dep, 1); u = s.u
        def X(px): return round(8 + (px - s.cx) * u, 4)
        def Y(py): return round(s.top - py * u, 4)
        def uv(x0, y0, x1, y1): return [round(v * f, 4) for v in (x0, y0, x1, y1)]
        for g in (False, True):
            for d in sorted(set(np.unique(s.dep)) - {0}):
                for x, y, w, h in s._rects((s.dep == d) & (s.glow == g)):
                    F = {'south': dict(uv=uv(x, y, x+w, y+h)), 'north': dict(uv=uv(x+w, y, x, y+h))}
                    if (D[y+1:y+1+h, x+w+1] < d).any(): F['east'] = dict(uv=uv(x+w-1, y, x+w, y+h))
                    if (D[y+1:y+1+h, x] < d).any(): F['west'] = dict(uv=uv(x, y, x+1, y+h))
                    if (D[y, x+1:x+1+w] < d).any(): F['up'] = dict(uv=uv(x, y, x+w, y+1))
                    if (D[y+h+1, x+1:x+1+w] < d).any(): F['down'] = dict(uv=uv(x, y+h-1, x+w, y+h))
                    e = {'from': [X(x), Y(y+h), round(s.z0 - d*u, 4)], 'to': [X(x+w), Y(y), round(s.z0 + d*u, 4)], 'faces': F}
                    if g: e['light_emission'] = 15; e['shade'] = False
                    E.append(e)
        # material swatches are placed right of / under the drawing
        free = []
        for my in range(0, T - 15, 16):
            for mx in range(0, T - 15, 16):
                if mx + 16 <= s.W and my + 16 <= s.H and s.dep[my:my+16, mx:mx+16].any(): continue
                if mx < s.W and my < s.H and s.dep[my:min(my+16, s.H), mx:min(mx+16, s.W)].any(): continue
                free.append((mx, my))
        free.reverse(); s.slots = {}
        for n in s.mats: s.slots[n] = free.pop(0)
        for i, (a, b, m, rot, glow, shade) in enumerate(s.boxes):
            sx, sy = s.slots[m]; n = s.mats[m]['n']; dx, dy, dz = (b[k] - a[k] for k in range(3)); F = {}
            r = np.random.default_rng(i)
            for name, (du, dv) in dict(south=(dx, dy), north=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items():
                pu, pv = min(n, max(1, round(du * 2))), min(n, max(1, round(dv * 2)))
                ox, oy = int(r.integers(0, n - pu + 1)), int(r.integers(0, n - pv + 1))
                if s.mats[m]['fn'] == 'fit': ox = oy = 0; pu = pv = n
                F[name] = dict(uv=uv(sx+1+ox, sy+1+oy, sx+1+ox+pu, sy+1+oy+pv))
            e = {'from': [round(v, 4) for v in a], 'to': [round(v, 4) for v in b], 'faces': F}
            if rot: e['rotation'] = dict(origin=[round(v, 4) for v in rot[0]], axis=rot[1], angle=rot[2])
            if s.mats[m]['glow'] if glow is None else glow: e['light_emission'] = 15; e['shade'] = False
            elif not shade: e['shade'] = False
            E.append(e)
        for e in E:
            for fc in e['faces'].values(): fc['texture'] = '#0'
            for v in e['from'] + e['to']: assert -16 <= v <= 32, ('out of range', e['from'], e['to'])
        return E
    def frame(s, k=0):
        T = s.tex; im = np.zeros((T, T, 4)); col = s.anim(s, k) if s.anim and s.frames > 1 else s.col
        im[:s.H, :s.W, :3] = col; im[:s.H, :s.W, 3] = np.where(s.dep > 0, 255, 0)
        for n, (x, y) in s.slots.items():
            m = s.mats[n]; r = np.random.default_rng(sum(map(ord, n))); N = 16
            nz = nd.gaussian_filter(r.random((N, N)), 1.0, mode='wrap'); nz = (nz - nz.mean()) / nz.std(); yy, xx = np.mgrid[0:N, 0:N]
            L = np.full((N, N), m['light']) * (len(m['pal']) - 1) + nz * m['tex'] * 1.3 + np.where((xx + yy) % 2, .3, -.3) * m['tex']
            if m['fn'] == 'fit':
                r2 = np.maximum(abs(xx - 7.5), abs(yy - 7.5)); L = L + np.where(r2 > 6, -1.6, 0) + np.where((xx <= 2) | (yy <= 2), 1.8, 0) + (7.5 - xx + 7.5 - yy) * .13
            elif callable(m['fn']): L = m['fn'](xx, yy, L, k)
            elif m['glow'] and s.frames > 1: L = L + 1.1 * np.sin(2 * math.pi * (k / s.frames + (xx + yy) / 16))
            im[y:y+N, x:x+N, :3] = m['pal'][np.clip(np.round(L), 0, len(m['pal']) - 1).astype(int)]; im[y:y+N, x:x+N, 3] = 255
        return Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA')
    def texture(s):
        fr = [s.frame(k) for k in range(s.frames)]
        if s.frames == 1: return fr[0]
        out = Image.new('RGBA', (s.tex, s.tex * s.frames))
        for k, im in enumerate(fr): out.paste(im, (0, k * s.tex))
        return out

def pulse(amp=1.2, wave=.22, dirx=1, diry=1):
    """animation: glowing pixels run through their own palette like flowing lava / energy"""
    def f(s, k):
        col = s.col.copy()
        for n in np.unique(s.pi[s.glow & (s.dep > 0)]):
            m = s.glow & (s.dep > 0) & (s.pi == n); P = s.pals[n]; ph = 2 * math.pi * (k / s.frames) - wave * (s.X[m] * dirx + s.Y[m] * diry)
            col[m] = P[np.clip(np.round(s.li[m] + amp * np.sin(ph)), 0, len(P) - 1).astype(int)]
        return col
    return f

# ---- how the player holds it
def Rx(a): c, s = math.cos(a), math.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def Ry(a): c, s = math.cos(a), math.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def Rz(a): c, s = math.cos(a), math.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
def R(r): r = [math.radians(v) for v in r]; return Rx(r[0]) @ Ry(r[1]) @ Rz(r[2])
def hold(grip, size, gui=None, gui_center=None, gui_rot=(12, -24, -45), fp=None, tilt=0, yaw=0, tpsize=None, up=0):
    """display block for a tool that stands upright in the model. grip = (x, y, z) point in the hand, size = scale,
    up = degrees the weapon is raised in third person (0 = points forward like a vanilla tool)"""
    grip = np.array(grip, float) - 8; D = {}
    for hand in ('righthand', 'lefthand'):
        left = hand == 'lefthand'
        for view, (r, t, sc) in dict(thirdperson=((0, -90, 55), (0, 4, .5), .85), firstperson=((0, -90, 25), (1.13, 3.2, 1.13), .68)).items():
            H = np.array(t) + sc * (R(r) @ np.array([-4.5, -4.5, 0]))
            r2 = (r[0], -90, r[2] - 45 + (-up if view == 'thirdperson' else tilt)); q = (tpsize or size) if view == 'thirdperson' else (fp or size * .8)
            if yaw: r2 = (r2[0], r2[1] + yaw, r2[2])
            tr = H - q * (R(r2) @ grip)
            rr = [r2[0], r2[1], r2[2]]
            if left: rr = [r2[0], -r2[1], -r2[2]]; tl = np.array([tr[0], tr[1], tr[2]])   # vanilla mirrors x of the left hand itself
            D[f'{view}_{hand}'] = dict(rotation=[round(v, 2) for v in rr], translation=[round(float(v), 3) for v in (tl if left else tr)], scale=[round(q, 3)] * 3)
    c = np.array(gui_center if gui_center is not None else (8, 8, 8), float) - 8; g = gui or .42
    D['gui'] = dict(rotation=list(gui_rot), translation=[round(float(v), 3) for v in -g * (R(gui_rot) @ c)], scale=[g] * 3)
    fx = (0, 180, -45); D['fixed'] = dict(rotation=[0, 180, 0], translation=[round(float(v), 3) for v in -g * 1.5 * (R((0, 180, 0)) @ c)], scale=[g * 1.5] * 3)
    D['ground'] = dict(rotation=[0, 0, 0], translation=[0, 3, 0], scale=[size * .55] * 3)
    return D
