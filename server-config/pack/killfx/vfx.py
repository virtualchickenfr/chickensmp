"""Hand-made effect sprites for ChickenSMPKillEffects 5: 
Every sprite is a character of the font chickensmp:kfx, shown by a text display (fades and scales smoothly). Most have two
layers: a colour layer (tinted by the text colour) and a white hot core on top of it. python3 vfx.py <assets> [Sheet.java]"""
import sys, os, json, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage as nd
S = {}
def sprite(f): S[f.__name__] = f; return f
def grid(n, m=None):
    m = m or n; y, x = np.mgrid[0:n, 0:m]; return (x + .5) / m * 2 - 1, (y + .5) / n * 2 - 1
def sm(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def fbm(n, m, seed, base=4, oct=5, wrap=False):
    r = np.random.default_rng(seed); out = np.zeros((n, m)); a = 1; tot = 0
    for o in range(oct):
        k = base * 2 ** o
        if k > min(n, m): break
        g = r.random((k + 1, k + 1)); 
        if wrap: g[:, -1] = g[:, 0]; g[-1] = g[0]
        out += a * nd.zoom(g, (n / (k + 1), m / (k + 1)), order=3)[:n, :m]; tot += a; a *= .55
    return out / tot
def rgba(rgb, a): 
    im = np.zeros(a.shape + (4,)); im[..., :3] = rgb if np.ndim(rgb) == 1 else rgb; im[..., 3] = np.clip(a, 0, 1) * 255; return im
WH = np.array([255, 255, 255.])
def two(c, k): return [rgba(WH, c), rgba(WH, k)]          # colour layer (tinted) + core
def rampc(stops, t):
    xs = [s[0] for s in stops]; cs = np.array([[int(s[1][i:i+2], 16) for i in (0, 2, 4)] for s in stops], float)
    return np.stack([np.interp(t, xs, cs[:, i]) for i in range(3)], -1)
def draw(n, f, ss=3, blur=0):
    im = Image.new('L', (n * ss, n * ss), 0); f(ImageDraw.Draw(im), n * ss); im = im.resize((n, n), Image.LANCZOS)
    if blur: im = im.filter(ImageFilter.GaussianBlur(blur))
    return np.asarray(im, float) / 255
def soft(a, *bl):   # glow around a line drawing
    out = np.zeros_like(a)
    for s, k in bl: out = np.maximum(out, nd.gaussian_filter(a, s) * k)
    return np.clip(out, 0, 1)

# ---------------------------------------------------------------- simple shapes
@sprite
def glow():
    x, y = grid(128); r = np.hypot(x, y); return [two(np.clip(np.exp(-(r / .42) ** 2) - .003, 0, 1) * .85 * sm(1, .8, r), np.exp(-(r / .17) ** 2))]
@sprite
def flare():
    x, y = grid(128); r = np.hypot(x, y); s = lambda u, v, w, l: np.exp(-(np.abs(u) / w) ** 1.1) * np.exp(-(np.abs(v) / l) ** 1.4)
    c = s(x, y, .06, .5) + s(y, x, .06, .5) + .5 * s(x + y, x - y, .07, .34) + .5 * s(x - y, x + y, .07, .34) + .55 * np.exp(-(r / .2) ** 2)
    k = s(x, y, .022, .42) + s(y, x, .022, .42) + np.exp(-(r / .08) ** 2); e = sm(1, .75, np.maximum(abs(x), abs(y))); return [two(c * e, k * e)]
@sprite
def ring():     # shock wave: hard outer edge, long soft tail to the inside
    x, y = grid(256); r = np.hypot(x, y); a = np.arctan2(y, x); n = fbm(64, 256, 5, 4, 4, True); st = n[np.clip((r * 63).astype(int), 0, 63), ((a / math.pi + 1) * 127.9).astype(int)]
    c = sm(.99, .955, r) * np.exp(-((.955 - r).clip(0) / .2) ** 1.0) * (.45 + 1.0 * sm(.35, .7, st)); k = np.exp(-((r - .945) / .014) ** 2); return [two(c, k * .95)]
@sprite
def halo():
    x, y = grid(256); r = np.hypot(x, y); return [two(np.exp(-((r - .86) / .055) ** 2) * .9, np.exp(-((r - .86) / .012) ** 2))]
@sprite
def dark():     # soft black disc
    x, y = grid(128); r = np.hypot(x, y); return [[rgba(np.zeros(3), sm(1, .35, r) * .96)]]
@sprite
def hole():     # event horizon: solid black, thin light rim, lensing glow
    x, y = grid(256); r = np.hypot(x, y); a = np.arctan2(y, x)
    return [[rgba(np.zeros(3), sm(.63, .61, r)), rgba(WH, np.exp(-((r - .66) / .05).clip(0) ** 1.2) * (r > .6) * sm(1, .8, r) * .9), rgba(WH, np.exp(-((r - .635) / .012) ** 2) * (.75 + .25 * np.cos(a)))]]
@sprite
def beam():     # vertical light column, fades out at the top
    x, y = grid(256, 64); n = nd.gaussian_filter(np.random.default_rng(3).random((256, 64)), (26, 1.6)); n = (n - n.min()) / np.ptp(n)
    f = sm(-1, -.55, y) ** .8; c = np.exp(-(np.abs(x) / .46) ** 2.2) * (.38 + .62 * n) * sm(1, .8, abs(x)); k = np.exp(-(np.abs(x) / .13) ** 2); return [two(c * f, k * f)]
@sprite
def dome():     # soap bubble / shield
    x, y = grid(256); r = np.hypot(x, y); rim = sm(1, .975, r) * (r ** 6); hl = np.exp(-(((x + .42) / .2) ** 2 + ((y + .5) / .11) ** 2)) * .9 + np.exp(-(((x - .45) / .07) ** 2 + ((y - .52) / .05) ** 2)) * .6
    arc = np.exp(-((np.hypot(x, y) - .86) / .025) ** 2) * sm(.2, .9, -(x + y) / 1.4)
    return [two(rim * .85 + .07 * (r < .985), np.clip(hl + arc * .8, 0, 1) * (r < .97))]
@sprite
def speed():    # radial impact lines
    n = 256; x, y = grid(n); r = np.hypot(x, y); a = np.arctan2(y, x); g = np.random.default_rng(9); k = np.zeros((n, n))
    for i in range(46): t = g.uniform(-math.pi, math.pi); w = g.uniform(.008, .03); l = g.uniform(.3, .62); d = np.abs((a - t + math.pi) % (2 * math.pi) - math.pi); k = np.maximum(k, sm(w * 1.3, w * .4, d * r ** .2) * sm(l, l + .3, r) * sm(1, .9, r))
    return [two(k * .8, k ** 3)]

# ---------------------------------------------------------------- flipbooks
@sprite
def arc():      # sword slash: the blade light sweeps around and thins out
    n = 256; x, y = grid(n); r = np.hypot(x, y * 1.0); a = np.degrees(np.arctan2(-y, x)) % 360; st = nd.gaussian_filter(np.random.default_rng(1).random(400), 2); st = (st - st.min()) / np.ptp(st); F = []
    for k in range(10):
        p = (k + 1) / 10; head = 200 - 220 * min(1, p * 1.55); tail = 200 - 220 * max(0, p * 1.55 - .62); u = ((a - head + 180) % 360 - 180) / max(1, tail - head); on = (u >= 0) & (u <= 1)
        w = np.where(on, np.sin(np.clip(u, 0, 1) ** .55 * math.pi) ** .8, 0) * .62 * (1 - .3 * p); o = .96; d = (o - r) / np.maximum(w, 1e-3); inb = (d >= 0) & (d <= 1) & (w > .012)
        s = st[np.clip((r * 399).astype(int), 0, 399)]; c = inb * np.clip(1 - d, 0, 1) ** .9 * (.5 + .7 * s) * (1 - .2 * u); hot = inb * np.exp(-(np.clip(d, 0, 9) / .17) ** 1.5) * np.clip(1 - u * .8, 0, 1)
        F.append(two(np.clip(nd.gaussian_filter(c, .8) * 1.25, 0, 1), np.clip(nd.gaussian_filter(hot, .7) * 1.3, 0, 1)))
    return F
FIRE = [(0, '1a1210'), (.18, '3a2620'), (.34, '7d2a10'), (.5, 'd84a0c'), (.66, 'ff8d1c'), (.8, 'ffd04a'), (.92, 'fff3b8'), (1, 'ffffff')]
def fireball(ramp_, seed, N=16, n=128):
    x, y = grid(n); r = np.hypot(x, y); big = fbm(n * 2, n * 2, seed, 5, 6); wx, wy = fbm(n, n, seed + 1, 3, 4) - .5, fbm(n, n, seed + 2, 3, 4) - .5; F = []; Y, X = np.mgrid[0:n, 0:n]
    for k in range(N):
        p = (k + 1) / N; R = .97 * (1 - (1 - p) ** 3.2); q = p ** 1.1; z = 1.1 - .45 * p
        u, v = n / 2 + (X - n / 2) * z + wx * 60 * (1 + p) + n / 2, n / 2 + (Y - n / 2) * z + wy * 60 * (1 + p) + n / 2 - p * 16
        f = nd.map_coordinates(big, [v, u], order=1, mode='wrap'); f = (f - .5) * 3.2 + .5
        edge = R * (.74 + .36 * np.clip(f, 0, 1)); body = sm(edge, edge - .13, r); diss = sm(q * 1.25 - .42, q * 1.25 - .1, f + .25 * (r / max(R, .05)) * (p > .3)); al = body * np.where(p < .35, 1, diss)
        heat = np.clip(1.18 - 1.28 * q + (f - .5) * .75 - .5 * (r / max(R, .05)) ** 2 * (.3 + q), 0, 1); F.append([rgba(rampc(ramp_, heat), np.clip(al * (1 - sm(.78, 1.02, p) * .75), 0, 1))])
    return F
@sprite
def boom(): return fireball(FIRE, 11)
@sprite
def boom_soul(): return fireball([(0, '0a1218'), (.2, '10303a'), (.4, '0c6a78'), (.6, '16b8c4'), (.8, '7ff4ee'), (1, 'ffffff')], 21)
@sprite
def boom_void(): return fireball([(0, '0c0614'), (.2, '260a40'), (.42, '6410a8'), (.62, 'b02af0'), (.82, 'f3a0ff'), (1, 'ffffff')], 31)
@sprite
def smoke():
    n = 96; x, y = grid(n); F = []; g = np.random.default_rng(4); L = [(g.uniform(-.55, .55), g.uniform(-.45, .5), g.uniform(.42, .62)) for _ in range(12)]; f = fbm(n, n, 8, 4, 5)
    for k in range(12):
        p = (k + 1) / 12; d = np.zeros((n, n)); sh = np.zeros((n, n))
        for cx, cy, r in L:
            q = np.hypot(x - cx * (.5 + p * .9), y - cy * (.5 + p * .9) + .12 * p) / (r * (.55 + .6 * p)); m = sm(1, .78, q + (f - .5) * .7); z = np.sqrt(np.clip(1 - q * q, 0, 1)); lit = np.clip(.62 + .38 * z - .45 * (y - cy) * .6, 0, 1); sh = np.where(m * z > d, lit, sh); d = np.maximum(d, m * z ** .3)
        al = np.clip(d, 0, 1) * sm(.95 * p - .3, .95 * p + .12, f * 1.05) * (1 - p ** 2.5 * .75); c = (150 + 105 * np.clip(sh, 0, 1))[..., None] * np.ones(3); F.append([rgba(c, al), rgba(WH, al * 0)])
    return F
@sprite
def flame():    # licking fire, loops
    n, m = 128, 96; x, y = grid(n, m); base = fbm(n * 2, m, 17, 4, 5, True); F = []; Y, X = np.mgrid[0:n, 0:m]
    for k in range(12):
        f = nd.map_coordinates(base, [(Y * .9 + k / 12 * n * 2) % (n * 2 - 1), X], order=1, mode='wrap'); f = (f - .5) * 2.6 + .5; h = (1 - y) / 2
        w = (.72 * (1 - h) ** .7 + .05) * (1 + (f - .5) * .6) * (.3 + .7 * sm(1, .5, y)); xx = x + np.sin(h * 5 + k / 12 * 2 * math.pi) * .1 * h; d = np.abs(xx) / np.maximum(w, .02); heat = np.clip((1.15 - d) * (1.15 - h * .9) + (f - .5) * .55, 0, 1); F.append([rgba(rampc(FIRE, .28 + .72 * heat), sm(.12, .34, heat) * sm(-1, -.8, y) * sm(1, .8, y))])
    return F
def boltpath(g, a, b, dev, d):
    P = [np.array(a, float), np.array(b, float)]
    for _ in range(d):
        Q = [P[0]]
        for p, q in zip(P, P[1:]): t = q - p; m = (p + q) / 2 + np.array([-t[1], t[0]]) / (np.hypot(*t) + 1e-6) * g.normal(0, dev); Q += [m, q]
        P = Q; dev *= .54
    return P
@sprite
def bolt():     # 6 lightning bolts, top to bottom
    F = []
    for k in range(6):
        g = np.random.default_rng(40 + k); W, H, ss = 128, 256, 2; im = Image.new('L', (W * ss, H * ss)); d = ImageDraw.Draw(im); M = boltpath(g, (W * ss * g.uniform(.35, .65), 0), (W * ss / 2, H * ss - 2), 42, 7)
        d.line([tuple(p) for p in M], fill=255, width=7, joint='curve')
        for _ in range(5): i = int(g.integers(8, len(M) - 24)); s = M[i]; e = s + np.array([g.choice([-1, 1]) * g.uniform(40, 100), g.uniform(50, 130)]); d.line([tuple(p) for p in boltpath(g, s, e, 13, 5)], fill=200, width=3)
        l = np.asarray(im.resize((W, H), Image.LANCZOS), float) / 255; F.append(two(soft(l, (1, 1.6), (4, 2.2), (10, 1.9)), np.clip(l * 1.4, 0, 1)))
    return F
@sprite
def splash():   # liquid burst seen from the side
    n = 128; g = np.random.default_rng(6); D = [(g.uniform(-1, 1), g.uniform(.6, 1.35), g.uniform(.035, .1)) for _ in range(60)]; F = []; x, y = grid(n)
    for k in range(10):
        p = (k + 1) / 10; a = np.zeros((n, n)); hi = np.zeros((n, n))
        for vx, vy, r in D:
            px, py = vx * .95 * p ** .7, .95 - (vy * 2.3 * p - 2.1 * p * p); rr = r * (1.15 - .75 * p); q = np.hypot((x - px), (y - py) / (1 + .7 * abs(1 - 2 * p))); a = np.maximum(a, sm(rr, rr * .72, q)); hi = np.maximum(hi, sm(rr * .4, 0, np.hypot(x - px + rr * .3, y - py + rr * .3)))
        w = .75 * sm(0, .3, p) * (1 - p) + .05; a = np.maximum(a, sm(0, .06, w * (1 - (x / (.35 + .5 * p)) ** 2) - (.98 - y) * .8) * (p < .8)); F.append(two(np.clip(a, 0, 1), hi * .8))
    return F
@sprite
def crack():    # broken ground, grows; dark lines + glow from below (tinted)
    n = 256; g = np.random.default_rng(12); ss = 2; B = []
    def grow(p, a, l, w, t0, dep):
        t = t0
        while l > 0: s = g.uniform(9, 22); q = p + np.array([math.cos(a), math.sin(a)]) * s * ss / 2; B.append((tuple(p), tuple(q), w, t)); p = q; a += g.normal(0, .34); l -= s; t += s / 118; w *= .955; (grow(p, a + g.choice([-1, 1]) * g.uniform(.5, 1.1), l * g.uniform(.35, .7), w * .65, t, dep + 1) if dep < 3 and g.random() < .27 else None)
    for i in range(11): grow(np.array([n * ss / 2] * 2, float), 2 * math.pi * i / 11 + g.normal(0, .16), g.uniform(170, 250), 11, 0, 0)
    F = []; x, y = grid(n); r = np.hypot(x, y)
    for k in range(5):
        T = (k + 1) / 5 * 2.3; im = Image.new('L', (n * ss, n * ss)); d = ImageDraw.Draw(im)
        for p, q, w, t in B:
            if t < T: d.line([p, q], fill=255, width=max(2, int(w * min(1, (T - t) * 1.6 + .25))))
        l = np.asarray(im.resize((n, n), Image.LANCZOS), float) / 255; e = sm(1, .86, r); F.append([rgba(np.array([14, 11, 12.]), np.clip(soft(l, (1.4, 1.7)), 0, 1) * e * .92), rgba(WH, np.clip(soft(l, (2.2, .75), (6, .8)) + l * .9, 0, 1) * e), rgba(WH, np.clip(nd.grey_erosion(l, 3) * 1.2, 0, 1) * e * sm(.8, .1, r))])
    return F

# ---------------------------------------------------------------- drawings
def runes(d, N, cx, r, n, s, seed, w):
    g = np.random.default_rng(seed)
    for i in range(n):
        a = 2 * math.pi * i / n; ca, sa = math.cos(a), math.sin(a); P = lambda u, v: (cx + ca * (r + v) - sa * u, cx + sa * (r + v) + ca * u); pts = [(-s, -s), (0, -s), (s, -s), (-s, 0), (0, 0), (s, 0), (-s, s), (0, s), (s, s)]
        o = g.permutation(9)[:int(g.integers(4, 6))]; d.line([P(*pts[j]) for j in o], fill=255, width=w)
def circ(d, c, r, w): d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=w)
def star(d, c, r, n, k, w, off=-math.pi / 2):
    p = [(c + r * math.cos(off + 2 * math.pi * i / n), c + r * math.sin(off + 2 * math.pi * i / n)) for i in range(n)]
    for i in range(n): d.line([p[i], p[(i + k) % n]], fill=255, width=w)
def magic(f): l = draw(256, f, 4); return [two(np.clip(soft(l, (.8, 1.1), (3, 1.0), (8, .9)), 0, 1), np.clip(l * .95, 0, 1))]
@sprite
def arcane():
    def f(d, N): c = N / 2; circ(d, c, N * .47, 10); circ(d, c, N * .455, 4); circ(d, c, N * .375, 5); runes(d, N, c, N * .415, 28, N * .012, 3, 7); star(d, c, N * .37, 6, 2, 7); star(d, c, N * .37, 6, 2, 5, 0); circ(d, c, N * .215, 7); circ(d, c, N * .2, 4); star(d, c, N * .195, 8, 3, 4); circ(d, c, N * .075, 6); [circ(d, c, 0, 1)]; [d.ellipse((c + N * .29 * math.cos(a) - 26, c + N * .29 * math.sin(a) - 26, c + N * .29 * math.cos(a) + 26, c + N * .29 * math.sin(a) + 26), outline=255, width=6) for a in [math.pi / 3 * i for i in range(6)]]
    return magic(f)
@sprite
def holy():
    def f(d, N):
        c = N / 2; circ(d, c, N * .47, 8); circ(d, c, N * .43, 5); circ(d, c, N * .26, 8); circ(d, c, N * .24, 4)
        for i in range(24): a = 2 * math.pi * i / 24; L = .425 if i % 2 == 0 else .36; w = .05 if i % 6 == 0 else .028; d.polygon([(c + N * L * math.cos(a), c + N * L * math.sin(a)), (c + N * .275 * math.cos(a + w * 2), c + N * .275 * math.sin(a + w * 2)), (c + N * .275 * math.cos(a - w * 2), c + N * .275 * math.sin(a - w * 2))], fill=255 if i % 2 == 0 else 150)
        for i in range(4): a = math.pi / 2 * i; d.polygon([(c + N * .21 * math.cos(a), c + N * .21 * math.sin(a)), (c + N * .045 * math.cos(a + math.pi / 4), c + N * .045 * math.sin(a + math.pi / 4)), (c, c), (c + N * .045 * math.cos(a - math.pi / 4), c + N * .045 * math.sin(a - math.pi / 4))], fill=255)
        for i in range(48): a = 2 * math.pi * i / 48; d.ellipse((c + N * .45 * math.cos(a) - 5, c + N * .45 * math.sin(a) - 5, c + N * .45 * math.cos(a) + 5, c + N * .45 * math.sin(a) + 5), fill=255)
    return magic(f)
@sprite
def demon():
    def f(d, N): c = N / 2; circ(d, c, N * .47, 12); circ(d, c, N * .38, 7); runes(d, N, c, N * .425, 20, N * .016, 8, 9); star(d, c, N * .38, 5, 2, 12, math.pi / 2); circ(d, c, N * .145, 6); [d.polygon([(c + N * .47 * math.cos(a), c + N * .47 * math.sin(a)), (c + N * .4 * math.cos(a + .06), c + N * .4 * math.sin(a + .06)), (c + N * .4 * math.cos(a - .06), c + N * .4 * math.sin(a - .06))], fill=255) for a in [2 * math.pi * i / 10 for i in range(10)]]
    return magic(f)
@sprite
def reticle():
    def f(d, N): c = N / 2; [d.arc((c - N * r, c - N * r, c + N * r, c + N * r), s, s + l, fill=255, width=w) for r, w, l, k in ((.46, 14, 60, 4), (.4, 5, 360, 1), (.25, 9, 40, 6), (.1, 7, 360, 1)) for s in [360 / k * i + 15 for i in range(k)]]; [d.line([(c + N * a * x, c + N * a * y) for a in (.3, .49)], fill=255, width=10) for x, y in ((1, 0), (-1, 0), (0, 1), (0, -1))]; d.ellipse((c - 14, c - 14, c + 14, c + 14), fill=255)
    return magic(f)
@sprite
def web():
    def f(d, N):
        c = N / 2; g = np.random.default_rng(2); A = [2 * math.pi * i / 14 + g.normal(0, .06) for i in range(14)]
        for a in A: d.line([(c, c), (c + N * .49 * math.cos(a), c + N * .49 * math.sin(a))], fill=235, width=7)
        for r in np.linspace(.06, .47, 9):
            for a, b in zip(A, A[1:] + [A[0] + 2 * math.pi]):
                P = [(c + N * r * (1 - .16 * math.sin(math.pi * t)) * math.cos(a + (b - a) * t), c + N * r * (1 - .16 * math.sin(math.pi * t)) * math.sin(a + (b - a) * t)) for t in np.linspace(0, 1, 7)]; d.line(P, fill=215, width=5)
    l = draw(256, f, 4); return [two(np.clip(soft(l, (1.2, .8)) + l, 0, 1) * .9, l * .5)]
@sprite
def swirl():
    x, y = grid(256); r = np.hypot(x, y); a = np.arctan2(y, x); n = fbm(256, 256, 3, 5, 5); s = np.sin(a * 5 + np.log(r + .06) * 7.5 + (n - .5) * 5); s2 = np.sin(a * 3 + np.log(r + .06) * 5 + 1 + (n - .5) * 4); c = (sm(-.35, 1, s) * .75 + sm(0, 1, s2) * .4) * sm(1, .7, r) * (.55 + .45 * sm(0, .5, r)); k = sm(.62, 1, s) * sm(.95, .5, r) * .8 + np.exp(-(r / .16) ** 2); return [two(np.clip(c + .16 * sm(1, .8, r), 0, 1), np.clip(k, 0, 1))]
@sprite
def galaxy():
    n = 256; x, y = grid(n); r = np.hypot(x, y); a = np.arctan2(y, x); f = fbm(n, n, 5, 5, 6); g = np.random.default_rng(1); arm = (.5 + .5 * np.cos(2 * a + np.log(r + .05) * 5.2 + (f - .5) * 3)) ** 2.2; d = arm * np.exp(-(r / .5) ** 2) * (.5 + 1.2 * f) + np.exp(-(r / .16) ** 2) * 1.3; st = np.zeros((n, n))
    for _ in range(420): q = g.random() ** .6 * .92; b = g.choice([0, math.pi]) - np.log(q + .05) * 2.6 + g.normal(0, .42); i, j = int((q * math.sin(b) + 1) * n / 2), int((q * math.cos(b) + 1) * n / 2); st[np.clip(i, 0, n - 1), np.clip(j, 0, n - 1)] = g.uniform(.5, 1)
    st = np.clip(st + nd.gaussian_filter(st, 1) * 2.4, 0, 1); col = rampc([(0, '24106a'), (.3, '6a28e0'), (.5, 'e04cc8'), (.7, 'ff9a5a'), (.85, 'ffe6b0'), (1, 'ffffff')], np.clip(np.exp(-(r / .34) ** 1.5) * .95 + arm * .22 - .02, 0, 1)); al = np.clip(d * 1.35, 0, 1) * sm(1, .75, r)
    return [[rgba(col, al), rgba(WH, st * sm(1, .85, r))]]
@sprite
def clock():
    n = 256; x, y = grid(n); r = np.hypot(x, y)
    def f(d, N):
        c = N / 2; circ(d, c, N * .475, 20); circ(d, c, N * .43, 6); circ(d, c, N * .3, 5)
        for i in range(60): a = 2 * math.pi * i / 60; r0 = .37 if i % 5 == 0 else .4; d.line([(c + N * q * math.cos(a), c + N * q * math.sin(a)) for q in (r0, .42)], fill=255, width=18 if i % 15 == 0 else 11 if i % 5 == 0 else 4)
        star(d, c, N * .3, 12, 5, 4)
    l = draw(n, f, 4); return [[rgba(np.array([10, 14, 26.]), sm(.96, .94, r) * .62), rgba(WH, np.clip(soft(l, (.8, 1), (3, 1)), 0, 1)), rgba(WH, l * .8)]]
def hand(L, w):
    def f(d, N): c = N / 2; d.polygon([(c - N * w, c + N * .06), (c - N * w * .7, c - N * L * .75), (c, c - N * L), (c + N * w * .7, c - N * L * .75), (c + N * w, c + N * .06)], fill=255); d.ellipse((c - N * .045, c - N * .045, c + N * .045, c + N * .045), fill=255)
    l = draw(256, f, 4); return [two(np.clip(soft(l, (1, 1.2), (4, 1)), 0, 1), l)]
@sprite
def hand_h(): return hand(.24, .026)
@sprite
def hand_m(): return hand(.38, .016)
@sprite
def wing():     # one glowing feather wing, root at the lower left
    n = 256
    def f(d, N):
        for row, (cnt, L0, L1, w, sh) in enumerate(((11, .5, .9, .05, 150), (9, .34, .62, .045, 200), (7, .2, .4, .04, 255))):
            for i in range(cnt):
                t = i / (cnt - 1); bx, by = N * (.06 + .5 * t ** .9), N * (.62 - .36 * math.sin(t * 1.75)); a = math.radians(78 - 92 * t); L = N * (L0 + (L1 - L0) * math.sin(math.pi * min(1, .25 + t * .75))) * .62; ux, uy = math.cos(a), math.sin(a); vx, vy = -uy, ux; W = N * w
                P = [(bx + ux * L * q + vx * W * s * math.sin(math.pi * min(1, .12 + q * .86)) ** .6, by + uy * L * q + vy * W * s * math.sin(math.pi * min(1, .12 + q * .86)) ** .6) for s, qs in ((1, np.linspace(0, 1, 9)), (-1, np.linspace(1, 0, 9))) for q in qs]; d.polygon(P, fill=sh, outline=90); d.line([(bx, by), (bx + ux * L * .92, by + uy * L * .92)], fill=min(255, sh + 60), width=4)
    l = draw(n, f, 4); return [two(np.clip(l * .95 + soft((l > .1) * 1., (5, .55)), 0, 1), np.clip((l - .55) * 1.6, 0, 1) * .8)]
@sprite
def feather():
    def f(d, N): d.polygon([(N * .5 + N * .17 * s * math.sin(math.pi * q) ** .7, N * (.06 + .8 * q)) for s, qs in ((1, np.linspace(0, 1, 14)), (-1, np.linspace(1, 0, 14))) for q in qs], fill=235); d.line([(N * .5, N * .1), (N * .5, N * .97)], fill=140, width=8); [d.line([(N * .5, N * (.2 + .09 * i)), (N * (.5 + s * .13), N * (.14 + .09 * i))], fill=175, width=3) for i in range(8) for s in (-1, 1)]
    l = draw(64, f, 6); return [[rgba((l[..., None] * 255), (l > .3) * 1.), rgba(WH, l * 0)]]
@sprite
def splat():    # blob of cream / ink / slime
    x, y = grid(128); a = np.arctan2(y, x); r = np.hypot(x, y); g = np.random.default_rng(5); e = .5 + sum(g.uniform(.02, .11) * np.cos(k * a + g.uniform(0, 6)) for k in range(2, 11)); m = sm(e, e - .03, r)
    for _ in range(16): t, q, s = g.uniform(0, 6.28), g.uniform(.62, .92), g.uniform(.03, .085); m = np.maximum(m, sm(s, s * .7, np.hypot(x - q * math.cos(t), y - q * math.sin(t))))
    z = nd.gaussian_filter(m, 4); gy, gx = np.gradient(z); L = np.clip(.86 - (gx + gy) * 5.5, 0, 1); return [[rgba((L * 255)[..., None] * np.ones(3), m), rgba(WH, np.clip(-(gx + gy) * 9 - .25, 0, 1) * m)]]
@sprite
def scratch():  # three claw marks
    n = 256; x, y = grid(n); c = np.zeros((n, n)); k = np.zeros((n, n))
    for o in (-.42, 0, .42): u, v = (x + y) / 1.414 - o * 1.05, (x - y) / 1.414 + .18 * np.sin((x + y) * 1.5); w = .085 * np.clip(1 - (v / .95) ** 2, 0, 1) ** .8; d = np.abs(u - .12 * v * v) / np.maximum(w, 1e-3); c = np.maximum(c, sm(1.5, .5, d) * (w > .004)); k = np.maximum(k, sm(.55, .1, d) * (w > .01))
    return [two(c, k)]
@sprite
def note():
    def f(d, N): d.ellipse((N * .12, N * .66, N * .42, N * .9), fill=255); d.ellipse((N * .58, N * .56, N * .88, N * .8), fill=255); d.polygon([(N * .36, N * .2), (N * .88, N * .08), (N * .88, N * .24), (N * .36, N * .36)], fill=255); d.rectangle((N * .35, N * .2, N * .42, N * .78), fill=255); d.rectangle((N * .81, N * .1, N * .88, N * .68), fill=255)
    l = draw(64, f, 6); return [two(np.clip(soft(l, (2.5, .8)) + l, 0, 1), l * .35)]

def write(out, java=None):
    """font chickensmp:kfx - text displays can fade and grow smoothly, item displays can't fade"""
    T, FN = f'{out}/chickensmp/textures/kfx', f'{out}/chickensmp/font'; os.makedirs(T, exist_ok=True); os.makedirs(FN, exist_ok=True); prov = []; code = 0xE000; enum = []; adv = {}
    for name, f in S.items():
        F = f(); h, w = F[0][0].shape[:2]; L = len(F[0]); n = len(F); cells = n * L; cols = min(cells, max(1, math.ceil(math.sqrt(cells * h / w)))); rows = math.ceil(cells / cols); im = Image.new('RGBA', (cols * w, rows * h))
        for i in range(cells):
            q = np.nan_to_num(np.clip(F[i // L][i % L], 0, 255)).astype(np.uint8); q[h // 2, w - 1, 3] = max(1, q[h // 2, w - 1, 3]); im.paste(Image.fromarray(q, 'RGBA'), ((i % cols) * w, i // cols * h))   # one invisible pixel keeps the full width
        im.save(f'{T}/{name}.png', optimize=True); chars = [''.join(chr(code + r * cols + c) if r * cols + c < cells else '\0' for c in range(cols)) for r in range(rows)]
        prov.append(dict(type='bitmap', file=f'chickensmp:kfx/{name}.png', height=40, ascent=17, chars=chars)); wide = round(40 * w / h); adv[wide] = chr(0xF000 + wide); tint = 1 if L == 3 or name in ('galaxy',) else 0
        enum.append(f'{name.upper()}(0x{code:X}, {n}, {L}, {tint if name not in ("boom", "boom_soul", "boom_void", "flame", "dark", "galaxy") else -1}, {wide})'); code += cells; print(f'{name:10} {n:2}x{L} {im.size[0]}x{im.size[1]} {os.path.getsize(f"{T}/{name}.png") // 1024} KB')
    prov.append(dict(type='space', advances={c: -(w + 1) for w, c in adv.items()})); json.dump(dict(providers=prov), open(f'{FN}/kfx.json', 'w'), ensure_ascii=True, separators=(',', ':'))
    if java: open(java, 'w').write("""package dev.killeffects;

/** Sprites of the font chickensmp:kfx - generated by server-config/pack/killfx/vfx.py, don't edit. */
enum Sheet {
    """ + ',\n    '.join(enum) + """;

    /** first character, pictures, layers per picture, layer that takes the colour (-1 = none), width at height 40 */
    final int first, frames, layers, tint, wide;

    Sheet(int first, int frames, int layers, int tint, int wide) {
        this.first = first;
        this.frames = frames;
        this.layers = layers;
        this.tint = tint;
        this.wide = wide;
    }
}
""")
if __name__ == '__main__': write(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)
