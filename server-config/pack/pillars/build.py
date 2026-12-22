"""Pillars of Fortune power items: 32x32 pixel textures + item models chickensmp:pf/<id>.
Run: python3 build.py <unpacked pack dir>   (or: python3 build.py --sheet out.png)"""
import sys, os, json, math, colorsys
from PIL import Image, ImageDraw
N = 32
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def ramp(h):
    """dark outline, shadow, mid, light, highlight - shadows lean to blue, lights to yellow"""
    r, g, b = [v / 255 for v in rgb(h)]; H, S, V = colorsys.rgb_to_hsv(r, g, b); out = []
    for dv, ds, m in ((.26, 1.05, .10), (.62, 1.05, .05), (1, 1, 0), (1.22, .78, .04), (1.45, .38, .06)):
        t = (H + (.66 - H) * m) if dv < 1 else (H + (.15 - H) * m if S > .05 else H)
        out.append(tuple(round(v * 255) for v in colorsys.hsv_to_rgb(t % 1, min(1, S * ds), min(1, V * dv))))
    return out
class T:
    def __init__(s): s.im = Image.new('RGBA', (N, N)); s.p = s.im.load()
    def px(s, x, y, c, a=255):
        x, y = int(x), int(y)
        if 0 <= x < N and 0 <= y < N: s.p[x, y] = tuple(c[:3]) + (a,)
    def mask(s, f): return {(x, y) for y in range(N) for x in range(N) if f(x + .5, y + .5)}
    def poly(s, pts):
        m = Image.new('1', (N, N)); ImageDraw.Draw(m).polygon([tuple(p) for p in pts], fill=1); q = m.load()
        return {(x, y) for y in range(N) for x in range(N) if q[x, y]}
    def line(s, a, b, w=1.0):
        (x0, y0), (x1, y1) = a, b; L = max(1e-6, math.hypot(x1 - x0, y1 - y0))
        def f(x, y):
            t = max(0, min(1, ((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / L / L))
            return math.hypot(x - x0 - t * (x1 - x0), y - y0 - t * (y1 - y0)) <= w
        return s.mask(f)
    def shape(s, m, h, outline=True, shade=2):
        """fills a mask with light from the top left, darker towards the bottom right, dark outline around it"""
        R = ramp(h)
        if outline:
            for x, y in m:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if (x + dx, y + dy) not in m: s.px(x + dx, y + dy, R[0])
        for x, y in m:
            c = R[2]
            if (x, y - 1) not in m or (x - 1, y) not in m: c = R[3]
            if (x - 1, y - 1) not in m and (x, y - 1) not in m and (x - 1, y) not in m: c = R[4]
            if any((x + k, y) not in m or (x, y + k) not in m for k in range(1, shade)) and c == R[2]: c = R[1]
            s.px(x, y, c)
        return R
    def art(s, x0, y0, rows, pal):
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch in pal: s.px(x0 + i, y0 + j, pal[ch])
def ball(t, cx, cy, r, h, lx=-.45, ly=-.5):
    R = ramp(h)
    for y in range(N):
        for x in range(N):
            dx, dy = (x + .5 - cx) / r, (y + .5 - cy) / r; d = math.hypot(dx, dy)
            if d <= 1:
                k = math.hypot(dx - lx, dy - ly)
                k += .06 * ((x + y) % 2)
                t.px(x, y, R[4] if k < .28 else R[3] if k < .72 else R[2] if k < 1.15 else R[1])
            elif d <= 1 + 1.05 / r: t.px(x, y, R[0])
    return R
W = 'F4F7FC'; STEEL = 'B9C2D0'; WOOD = '9A6332'; GOLD = 'FCD000'
A = {}
def item(n, handheld=False, frames=1):
    def d(f): A[n] = (f, handheld, frames); return f
    return d
@item('leap')
def leap(t, k):
    # a gold tipped feather with a gust under it
    ax, ay, bx, by = 7, 26, 26, 4
    ux, uy = (bx - ax), (by - ay); L = math.hypot(ux, uy); ux /= L; uy /= L
    def f(x, y):
        a = (x - ax) * ux + (y - ay) * uy; b = (x - ax) * -uy + (y - ay) * ux
        if a < 7 or a > L + 1: return False
        q = (a - 7) / (L - 6); w = 5.6 * math.sin(math.pi * min(1, q * .78 + .16)) ** .8
        return -w * .85 <= b <= w
    m = t.mask(f); R = t.shape(m, W, shade=3); G = ramp(GOLD)
    for x, y in m:
        a = (x + .5 - ax) * ux + (y + .5 - ay) * uy
        if a > 17 + ((x * 3 + y) % 3) * .7: t.px(x, y, G[3] if t.p[x, y][:3] in (R[3], R[4]) else G[1] if t.p[x, y][:3] == R[1] else G[2])
        b = (x + .5 - ax) * -uy + (y + .5 - ay) * ux
        if int(a * 1.0) % 5 == 0 and abs(b) > 1.4: t.px(x, y, ramp('AEB9CC')[2] if a < 17 else G[1])
    for x, y in t.line((ax - 1, ay + 1), (bx - 4, by + 4), .75): t.px(x, y, ramp('C98A1B')[2] if (x + y) % 3 else ramp('C98A1B')[3])
    S = rgb('7FD6FF')
    for x, y in ((15, 27), (16, 27), (17, 27), (18, 26), (19, 27), (20, 27), (21, 27), (22, 26), (21, 23), (22, 23), (23, 23), (24, 22), (25, 23), (26, 23), (13, 29), (14, 29), (15, 30), (16, 29)): t.px(x, y, S)
@item('swap', frames=4)
def swap(t, k):
    R = ball(t, 16, 16, 12.2, 'A303F9')
    # two arrows chasing each other
    for i in range(2):
        a0 = i * math.pi + k * math.pi / 4
        for s in range(0, 20):
            a = a0 + s * .105
            for r in (6.3, 7.1, 7.8): t.px(16 + math.cos(a) * r, 16 + math.sin(a) * r, rgb('FFFFFF' if r > 6.5 else 'E3B8FF'))
        a = a0 + 2.1; c = (16 + math.cos(a) * 7.1, 16 + math.sin(a) * 7.1); tx, ty = -math.sin(a), math.cos(a); nx, ny = math.cos(a), math.sin(a)
        for x, y in t.poly([(c[0] + nx * 3.6 - .5, c[1] + ny * 3.6 - .5), (c[0] - nx * 3.6 - .5, c[1] - ny * 3.6 - .5), (c[0] + tx * 4.4 - .5, c[1] + ty * 4.4 - .5)]): t.px(x, y, rgb('FFFFFF'))
    ball2 = [(16 + math.cos(k * 1.57 + .8) * 2, 16 + math.sin(k * 1.57 + .8) * 2)]
    for x, y in t.mask(lambda x, y: math.hypot(x - 16, y - 16) < 2.4): t.px(x, y, rgb('FCE300' if math.hypot(x + .5 - 16, y + .5 - 16) < 1.5 else 'FF9DF2'))
def cube(t, x, y, h, wool=True):
    """iso block, top corner at x,y ; 10 wide"""
    R = ramp(h)
    for j in range(14):
        for i in range(12):
            u = i - 5.5
            top = abs(u) / 2 <= j <= 5.5 - abs(u) / 2 + .01
            side = not top and abs(u) / 2 <= j and j <= 5.5 - abs(u) / 2 + 6
            if top: t.px(x + i, y + j, R[3] if (i + j) % 4 else R[4])
            elif side: t.px(x + i, y + j, (R[2] if (i + 2 * j) % 5 else R[3]) if u < 0 else (R[1] if (i + j) % 4 else R[2]))
@item('bridge')
def bridge(t, k):
    for i in range(3, -1, -1): cube(t, 1 + i * 6, 15 - i * 3 + 0, 'F97603')
    m = {(x, y) for x in range(N) for y in range(N) if t.p[x, y][3]}; D = ramp('F97603')[0]
    for x, y in m:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in m: t.px(x + dx, y + dy, D)
    R = ramp(GOLD)
    for i, (x, y) in enumerate(((5, 10), (11, 7))):
        t.art(x, y - 5, ['  oo  ', ' oyyo ', 'oywyyo', 'ooyyoo', ' oyyo ', '  oo  '][:0], {})
    ar = t.poly([(4, 10), (13, 5), (11, 2), (20, 2), (17, 10), (15, 8), (6, 13)]); t.shape(ar, 'FCE300')
@item('wall')
def wall(t, k):
    m = {(x, y) for x in range(3, 29) for y in range(9, 28)} | {(x, y) for x0 in (3, 10, 17, 24) for x in range(x0, x0 + 5) for y in range(4, 9)}
    B = ramp('8F98A8'); t.shape(m, '8F98A8', shade=2); D = ramp('8F98A8')[0]; mort = tuple(int(v * .62) for v in ramp('8F98A8')[1])
    for x, y in m:
        row = (y - 9) // 5 if y >= 9 else -1
        if y >= 9:
            yy = (y - 9) % 5; off = 0 if row % 2 == 0 else 4; xx = (x - 3 + off) % 9
            if yy == 4 or xx == 8: c = mort
            elif yy == 0 or xx == 0: c = B[4] if yy == 0 and xx < 3 else B[3]
            elif yy == 3 or xx == 7: c = B[1]
            else: c = B[2]
            t.px(x, y, c)
    O = ramp('F97603')
    # glowing orange rune brick in the middle
    t.shape(t.poly([(16, 12), (20, 17), (16, 23), (12, 17)]), 'F97603'); 
    for x, y in ((15, 15), (16, 14), (15, 16), (14, 17)): t.px(x, y, O[4])
@item('rescue')
def rescue(t, k):
    # life ring floating over a glass platform
    G = ramp('49C4FF')
    m = t.poly([(1, 24), (15, 18), (30, 24), (16, 31)])
    for x, y in m:
        e = (x + 1, y) not in m or (x - 1, y) not in m or (x, y - 1) not in m or (x, y + 1) not in m
        t.px(x, y, G[0] if e and y > 25 else G[3] if e else G[2] if (x - y) % 7 else G[4], 255 if e else 205)
    R, Wt = ramp('FC2A2A'), ramp(W); cx, cy = 16, 13.5
    for y in range(N):
        for x in range(N):
            dx, dy = x + .5 - cx, (y + .5 - cy) * 1.12; d = math.hypot(dx, dy); a = (math.degrees(math.atan2(dy, dx)) + 360 + 22) % 90
            if 5.2 <= d <= 11.6:
                C = Wt if a < 44 else R; q = (d - 8.4) / 3.2; l = -(dx + dy) / d * q
                t.px(x, y, C[4] if l > .75 else C[3] if l > .2 else C[1] if l < -.45 else C[2])
            elif 4.2 <= d < 5.2 or 11.6 < d <= 12.6: t.px(x, y, rgb('4A0D18'))
@item('tower')
def tower(t, k):
    m = {(x, y) for x in range(5, 18) for y in range(12, 30)} | {(x, y) for x in range(3, 20) for y in range(7, 13)} | {(x, y) for x0 in (3, 9, 15) for x in range(x0, x0 + 5) for y in range(3, 8)}
    m -= {(8, y) for y in range(3, 7)} | {(14, y) for y in range(3, 7)}
    B = t.shape(m, '7F8796', shade=3)
    for x, y in ((7, 16), (8, 16), (9, 16), (13, 19), (14, 19), (15, 19), (7, 23), (8, 23), (13, 26), (14, 26), (15, 26), (6, 9), (7, 9), (13, 10), (14, 10)): t.px(x, y, B[1]); t.px(x, y + 1, B[0])
    for y in range(15, 20):
        for x in (11, 12): t.px(x, y, rgb('10131A'))
    for y in range(24, 30):
        for x in range(9, 13): t.px(x, y, rgb('2A1A10') if x in (9, 12) or y == 24 else rgb('5B3A1E'))
    ar = t.poly([(24, 5), (30, 13), (27, 13), (27, 27), (22, 27), (22, 13), (18, 13)]); t.shape(ar, '00E98C', shade=2)
@item('shockwave', frames=3)
def shockwave(t, k):
    for r, w, h, al in ((13.6 - (2 - k) * 1.1, 1.0, 'FC3B00', 255), (9.4 - (2 - k) * .8, 1.2, 'FF8A00', 255)):
        for y in range(N):
            for x in range(N):
                dx, dy = x + .5 - 16, y + .5 - 16; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
                rr = r + .7 * math.sin(a * 8 + k)
                if abs(d - rr) < w:
                    if int((a + math.pi) / (math.pi / 6) + k) % 6 == 5: continue
                    R = ramp(h); t.px(x, y, R[3] if d < rr else R[2])
                elif w <= abs(d - rr) < w + .8 and t.p[x, y][3] == 0: t.px(x, y, ramp('8A0A00')[1])
    st = []
    for i in range(16):
        a = i * math.pi / 8 + .2; r = 6.3 if i % 2 == 0 else 3; st.append((15.5 + math.cos(a) * r, 15.5 + math.sin(a) * r))
    t.shape(t.poly(st), 'FC1414'); 
    for x, y in t.mask(lambda x, y: math.hypot(x - 16, y - 16) < 2.7): t.px(x, y, rgb('FFF6C0') if math.hypot(x + .5 - 16, y + .5 - 16) < 1.7 else rgb('FFC21A'))
@item('magnet', frames=2)
def magnet(t, k):
    def u(x, y):
        # rotated horseshoe, opening to the top right
        c = math.sqrt(.5); X = (x - 13.5) * c - (y - 18.5) * -c; Y = -(x - 13.5) * -c * -1 + (y - 18.5) * c
        X, Y = (x - 13.5) * c + (y - 18.5) * c, -(x - 13.5) * c + (y - 18.5) * c
        d = math.hypot(X, Y)
        return (Y >= 0 and 4.2 <= d <= 10) or (-11 <= Y < 0 and 4.2 <= abs(X) <= 10)
    m = t.mask(u); t.shape(m, 'FC00E3', shade=3); c = math.sqrt(.5); S = ramp(STEEL)
    for x, y in m:
        Y = -(x + .5 - 13.5) * c + (y + .5 - 18.5) * c
        if Y < -5.6: t.px(x, y, S[4] if (x, y - 1) not in m or (x - 1, y) not in m else S[1] if (x + 1, y) not in m or (x, y + 1) not in m else S[3])
        elif Y < -4.6: t.px(x, y, ramp('FC00E3')[0])
    Z = rgb('FCE300'); Z2 = rgb('FFFFFF')
    b1 = [(24, 14), (25, 13), (25, 12), (26, 12), (27, 11), (27, 10), (28, 9)]; b2 = [(17, 4), (18, 4), (19, 3), (20, 4), (21, 3), (22, 2), (23, 2)]; b3 = [(20, 10), (21, 9), (22, 9), (23, 8), (23, 7), (24, 6), (25, 6), (26, 5)]
    for i, (x, y) in enumerate(b1 + b2 + b3): t.px(x + (k if i % 3 == 1 else 0), y, Z if (i + k) % 3 else Z2)
@item('thunder', True, 3)
def thunder(t, k):
    t.shape(t.line((4, 28), (18, 14), 1.35), WOOD); G = ramp(GOLD)
    for i in range(3): 
        for x, y in t.line((7 + i * 4, 23.4 - i * 4), (9 + i * 4, 25.4 - i * 4), .6): t.px(x, y, G[2] if x % 2 else G[3])
    t.shape(t.line((16, 12), (20, 16), 1.5), GOLD)
    b = t.poly([(28, 1), (17, 9), (22, 11), (17, 19), (30, 9), (24, 8)]); t.shape(b, 'FCE300')
    for x, y in ((25, 4), (24, 5), (22, 7), (23, 10), (22, 12)): t.px(x, y, rgb('FFFFFF'))
    C = rgb('7FE0FF'); Wt = rgb('FFFFFF')
    for i, (x, y) in enumerate([[(14, 4), (15, 5), (14, 6), (15, 7), (28, 15), (27, 16), (28, 17), (27, 18)], [(18, 2), (19, 3), (18, 4), (29, 18), (28, 19), (29, 20), (28, 21), (13, 8)], [(12, 5), (13, 6), (12, 7), (13, 8), (24, 18), (25, 19), (24, 20), (25, 21)]][k]): t.px(x, y, C if i % 2 else Wt)
@item('levitate', True, 4)
def levitate(t, k):
    t.shape(t.line((4, 28), (17, 15), 1.15), '5B3AA8'); G = ramp(GOLD)
    t.shape(t.line((15, 14), (18, 17), 1.2), GOLD)
    b = t.poly([(23, 1), (28, 7), (23, 17), (18, 7)]); R = t.shape(b, 'C04BFF')
    for y in range(3, 15): t.px(22, y, R[4] if y < 9 else R[3])
    for x in range(20, 28): t.px(x, 7, R[3] if x < 23 else R[1])
    # ring around the crystal
    for s in range(60):
        a = s * math.pi / 30; x, y = 22.5 + math.cos(a) * 7.6, 9 + math.sin(a) * 2.7 - math.cos(a) * 1.4
        if math.sin(a) < -.1 and 18 < x < 27: continue
        t.px(x, y, rgb('FFFFFF') if (s // 6 + k * 2) % 5 == 0 else rgb('FF9DF2'))
    for x, y in ((12, 7 - k), (28, 20 - k), (9, 13 - k)): t.px(x, y, rgb('FFFFFF')); t.px(x, y + 1, rgb('C99BFF'))
@item('fireball', frames=4)
def fireball(t, k):
    cx, cy = 12, 20
    for h, s in (('E02500', 1.0), ('FF7A00', .76), ('FFC91A', .5)):
        R = ramp(h)
        def f(x, y):
            dx, dy = x - cx, y - cy; c = math.sqrt(.5); a = (dx - dy) * c; b = (dx + dy) * c
            if a < 0: return math.hypot(a, b) < 9.6 * s
            w = 9.6 * s * (1 - a / (24 * s)) ; w += 1.5 * math.sin(a * .9 + k * 1.57 + b * .5) * min(1, a / 6)
            return a < 24 * s and abs(b) < w
        m = t.mask(f)
        for x, y in m: t.px(x, y, R[2])
        if s == 1.0:
            for x, y in m:
                for d in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if (x + d[0], y + d[1]) not in m: t.px(x + d[0], y + d[1], ramp('7A0F00')[1])
    for x, y in t.mask(lambda x, y: math.hypot(x - 10.8, y - 21) < 3.4): t.px(x, y, rgb('FFFBE0'))
    for x, y in ((27, 5 + k), (24, 3), (29, 11 - k), (21, 5)): t.px(x, y, rgb('FF9A1F'))
@item('frost')
def frost(t, k):
    ball(t, 16, 16, 12.2, '5CC8FF'); 
    for i in range(6):
        a = i * math.pi / 3 + math.pi / 6; 
        for r in range(0, 10): t.px(16 + math.cos(a) * r, 16 + math.sin(a) * r, rgb('FFFFFF'))
        for r0, l in ((5, 3), (8, 2)):
            for s in (-1, 1):
                b = a + s * math.pi / 3.2
                for q in range(1, l + 1): t.px(16 + math.cos(a) * r0 + math.cos(b) * q, 16 + math.sin(a) * r0 + math.sin(b) * q, rgb('E9FAFF'))
    for x, y in ((3, 4), (28, 27), (4, 27)): 
        t.px(x, y, rgb('FFFFFF'))
        for d in ((1, 0), (-1, 0), (0, 1), (0, -1)): t.px(x + d[0], y + d[1], rgb('9FE4FF'))
@item('slapfish', True)
def slapfish(t, k):
    c = math.sqrt(.5)
    def body(x, y):
        a = ((x - 15) - (y - 16)) * c; b = ((x - 15) + (y - 16)) * c
        if -11 <= a <= 13: return abs(b) < 5.7 * math.sqrt(max(0, 1 - ((a - 2) / 11.5) ** 2)) + (0 if a > -6 else 0)
        return False
    def tail(x, y):
        a = ((x - 15) - (y - 16)) * c; b = ((x - 15) + (y - 16)) * c
        return -15.5 <= a <= -7 and abs(b) < 1.2 + (-7 - a) * .62 and not (a < -12.5 and abs(b) < (-12.5 - a) * 1.1)
    t.shape(t.poly([(10, 9), (17, 4), (18, 10), (13, 14)]), '0B7FB8'); t.shape(t.poly([(19, 21), (24, 16), (24, 22), (20, 25)]), '0B7FB8')
    t.shape(t.mask(tail), '0B7FB8'); m = t.mask(body); R = t.shape(m, '1EB8E9', shade=2)
    for x, y in m:
        b = ((x + .5 - 15) + (y + .5 - 16)) * c
        if b > 1.6: t.px(x, y, ramp('DDF3FA')[2] if b < 4.2 else ramp('A8CFDD')[2])
        a = ((x + .5 - 15) - (y + .5 - 16)) * c
        if b < 1 and int(a) % 4 == 0 and a < 7 and (x + y) % 2 == 0: t.px(x, y, R[1])
    for x, y in ((21, 8), (22, 8), (21, 9), (22, 9)): t.px(x, y, rgb('FFFFFF'))
    t.px(22, 9, rgb('101018')); t.px(22, 8, rgb('101018'))
    for x, y in ((24, 13), (23, 13), (22, 12)): t.px(x, y, rgb('7A1030'))
    for cx, cy in ((28, 4), (28, 19)):
        for d in range(-2, 3): t.px(cx + d, cy, rgb('FCE300')); t.px(cx, cy + d, rgb('FCE300'))
        t.px(cx, cy, rgb('FFFFFF'))
@item('lucky')
def lucky(t, k):
    # green spiral shell with a gold clover
    m = t.mask(lambda x, y: math.hypot((x - 16) / 13.2, (y - 16.5) / 12) < 1 or (x > 14 and 16 < y < 28 and x < 29.5 and (x - 29.5) + (y - 28) * .2 < 0 and math.hypot(x - 20, y - 20) < 11)); R = t.shape(m, '19C94A', shade=2)
    for s in range(150):
        a = s * .09; r = 1.2 + a * .92
        x, y = 13.5 + math.cos(a + .4) * r, 15 + math.sin(a + .4) * r * .95
        if (int(x), int(y)) in m: t.px(x, y, R[0] if s % 2 else R[1])
        x, y = 13.5 + math.cos(a + .4) * (r - 1.2), 15 + math.sin(a + .4) * (r - 1.2) * .95
        if (int(x), int(y)) in m: t.px(x, y, R[3])
    t.art(14, 14, [
        '  ooooo ooooo   ',
        ' owyyyooyyyyo   ',
        'owyyyyyyyyyyyo  ',
        'oyyyyydyyyyyyo  ',
        'oyyyyydyyyyygo  ',
        'ooyyyydyyyygoo  ',
        'ooddddddddddoo  ',
        'oyyyyydyyyyygo  ',
        'oyyyyydyyyyygo  ',
        'oyyyyydyyyyygo  ',
        'oyyyyggoyyyggo  ',
        ' ogggoodogggo   ',
        '  oooo odooo    ',
        '        ooddo   ',
        '          ooo   '], dict(o=rgb('4A3300'), w=rgb('FFF7B0'), y=rgb('FCE300'), g=rgb('D99A00'), d=rgb('B87A00')))
def frames(n):
    f, hh, k = A[n]; out = []
    for i in range(k): t = T(); f(t, i); out.append(t.im)
    return out
if __name__ == '__main__':
    if sys.argv[1] == '--sheet':
        S = 7; names = list(A); W_ = 7; im = Image.new('RGBA', (W_ * (N * S + 14), 2 * (N * S + 14) + 60), (139, 139, 139, 255))
        for i, n in enumerate(names):
            f = frames(n)[0]; x, y = (i % W_) * (N * S + 14) + 7, (i // W_) * (N * S + 14) + 7
            im.alpha_composite(f.resize((N * S, N * S), 0), (x, y)); im.alpha_composite(f, (10 + i * 40, 2 * (N * S + 14) + 14))
        im.save(sys.argv[2])
    else:
        b = sys.argv[1] + '/assets/chickensmp'
        for d in ('textures/item/pf', 'models/item/pf', 'items/pf'): os.makedirs(f'{b}/{d}', exist_ok=True)
        for n, (f, hh, k) in A.items():
            fr = frames(n); im = Image.new('RGBA', (N, N * k))
            for i, x in enumerate(fr): im.paste(x, (0, N * i))
            im.save(f'{b}/textures/item/pf/{n}.png')
            p = f'{b}/textures/item/pf/{n}.png.mcmeta'
            if k > 1: json.dump(dict(animation=dict(frametime=4, interpolate=False)), open(p, 'w'))
            json.dump(dict(parent='minecraft:item/' + ('handheld' if hh else 'generated'), textures=dict(layer0='chickensmp:item/pf/' + n)), open(f'{b}/models/item/pf/{n}.json', 'w'))
            json.dump(dict(model=dict(type='minecraft:model', model='chickensmp:item/pf/' + n)), open(f'{b}/items/pf/{n}.json', 'w'))
        print(len(A), 'items')
