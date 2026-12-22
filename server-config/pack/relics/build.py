"""Dungeon relics: 13 hand-made 3D item models + 3 boss chests -> python3 build.py <assets dir> [name ...]"""
import json, os, sys
import numpy as np
from sculpt import *

ITEMS = {}
def item(f): ITEMS[f.__name__] = f; return f
def q(v, step=.5): return np.maximum(np.round(np.asarray(v, float) / step) * step, step)

def wrap(s, m, pal, q_, turns=9):
    """leather / cloth wound around a grip"""
    s.paint(m, pal, .55 + .3 * np.sin((s.Y * .9 + s.X * .7) * 1.9), tex=.2, dep=2, bevel=False)

# ------------------------------------------------------------------ molten
@item
def emberreaper():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.5, .28)
    # shaft: gently bent, blackstone with lava veins, leather grips, gold rings
    m, t, side = s.curve([(56, 95), (53, 72), (50, 46), (54, 24), (57, 9)], 1.9)
    s.paint(m, BLACKSTONE, .62 - side * .16, dep=1.5)
    vein = m & (np.abs(side + 1.1 * np.sin(s.Y * .55)) < .55) & (np.sin(s.Y * .33) > -.35); s.paint(vein, LAVA, .62, dep=1.5, glow=True, bevel=False)
    for a, b in ((.2, .36), (.5, .6)): wrap(s, m & (t > a) & (t < b), LEATHER, t)
    for a in (.185, .37, .49, .61): s.paint(s.curve([(56, 95), (53, 72), (50, 46), (54, 24), (57, 9)], 2.8)[0] & (abs(t - a) < .012), GOLD, .7, dep=2.5)
    # blade: big crescent, dark spine, glowing cutting edge
    C = [(60, 17), (44, 8), (26, 9), (12, 21), (4, 41)]
    m, t, sd = s.curve(C, lambda q_: 7.6 * (1 - q_) ** .62 + .35, n=200); w = 7.6 * (1 - t) ** .62 + .35; r = sd / w      # r = -1 inner edge .. 1 back
    if (r[m & (s.Y > 20)]).mean() > 0: pass
    inner = -r
    s.paint(m, BLACKSTONE, np.clip(.55 + .28 * r, 0, 1), dep=q(np.clip(1.7 - np.maximum(inner, 0) * 1.4, .5, 2)))
    s.paint(m & (r > .3), BLACKSTONE, .72, dep=2); s.paint(m & (r > .3) & (r < .52), GOLD, .55, dep=2, bevel=False)
    s.paint(m & (inner > .28) & (inner <= .55), LAVA, .38 + .3 * inner, dep=1, glow=True, bevel=False)
    s.paint(m & (inner > .55), LAVA, .62 + .4 * (inner - .5), dep=.5, glow=True, bevel=False)
    crack = m & (np.abs(np.sin(t * 34 + r * 2.2)) < .13) & (r < .3) & (inner < .4); s.paint(crack, LAVA, .5, dep=1.5, glow=True, bevel=False)
    # spikes on the back of the blade
    for x, y, a, l in ((46, 4.5, -62, 9), (33, 4.5, -82, 10), (20, 9, -108, 11), (11, 19, -138, 9)):
        c_, s_ = math.cos(math.radians(a)), math.sin(math.radians(a)); p = [(x - s_ * 3.4, y + c_ * 3.4 + 1.5), (x + c_ * l, y + s_ * l + 1.5), (x + s_ * 3.4, y - c_ * 3.4 + 1.5)]
        k = s.poly(p); s.paint(k & (s.dep == 0), BLACKSTONE, .75, dep=1)
    # head: collar + counter blade on the right
    k = s.poly([(60, 8), (73, 3), (80, 9), (70, 13), (66, 20), (60, 22)]); s.paint(k, BLACKSTONE, .6, dep=1.5); e = s.edge(k); s.paint(k & (e < 1.6) & (s.X > 64), LAVA, .7, dep=.5, glow=True, bevel=False)
    k = s.rect(52, 6, 62, 24); s.paint(k, BLACKSTONE, .5, dep=3); s.paint(k & ((s.Y < 8) | (s.Y > 22)), GOLD, .7, dep=3.5)
    s.mat('gold', GOLD, .6); s.mat('stone', BLACKSTONE, .55); s.mat('lava', LAVA, .6, glow=True, fn='fit', tex=.25)
    x, y = 8 + (57 - 48) * .5, 32 - 15 * .5
    for z in (1.6, -1.6): s.gem(x, y, 8 + z, 1.5, 'lava')
    for z in (1.5, -1.5): s.ring(x, y, 8 + z, 2.35, .6, 1.0, 'gold')
    s.box((x - 1, 28.6, 7), (x + 1, 31, 9), 'stone'); s.box((x - .6, 30.6, 7.4), (x + .6, 31.9, 8.6), 'gold')
    # pommel spike
    px = 8 + (56 - 48) * .5; s.box((px - 1.4, -15.4, 6.6), (px + 1.4, -13.6, 9.4), 'gold'); s.gem(px, -14.4, 8, 1.0, 'lava')
    return s, hold((8 + (51 - 48) * .5, 32 - 62 * .5, 8), .92, up=45, tilt=10, gui=.36, gui_center=(5, 9, 8), gui_rot=(8, -20, -28), fp=0.40)

def rod(s, x, y0, y1, r, pal, light=.55, dep=None):
    """straight shaft"""
    m = s.rect(x - r, y0, x + r, y1); s.paint(m, pal, light - (s.X - x) / r * .14, dep=dep or r); return m

@item
def wardenbreaker():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.5, .25)
    m = rod(s, 48, 30, 93, 2, BLACKSTONE)
    wrap(s, m & (s.Y > 52) & (s.Y < 82), LEATHER, 0)
    for y in (51, 82.5): s.paint(s.rect(45, y - 1, 51, y + 1), GOLD, .7, dep=3)
    v = m & (abs(s.X - 48 - 1.2 * np.sin(s.Y * .6)) < .7) & (s.Y > 32) & (s.Y < 49); s.paint(v, LAVA, .6, dep=2, glow=True, bevel=False)
    # head: front drawing, everything deep is boxes
    k = s.poly([(17, 9), (21, 5), (75, 5), (79, 9), (79, 28), (75, 32), (21, 32), (17, 28)]); s.paint(k, BLACKSTONE, .5, dep=9, tex=.5)
    for x0 in (17, 67): s.paint(k & s.rect(x0, 0, x0 + 12, 40), BLACKSTONE, .72, dep=10)
    for x0 in (30, 63.5): s.paint(k & s.rect(x0, 0, x0 + 3, 40), GOLD, .62, dep=10.5)
    s.paint(s.circle(48, 18.5, 10.5) & k, GOLD, .55, dep=10); s.paint(s.circle(48, 18.5, 8.6) & k, BLACKSTONE, .3, dep=9)
    fl = s.poly([(48, 9.5), (51, 14), (54, 17), (54, 22), (51, 26), (45, 26), (42, 22), (42, 18), (45, 16), (45.5, 13)]); s.paint(fl, LAVA, .35 + (s.Y - 10) / 26, dep=9.5, glow=True, bevel=False); s.paint(s.ell(48, 22, 2.6, 3.6), LAVA, .95, dep=10, glow=True, bevel=False)
    for pts in ([(33, 6), (36, 12), (34, 18), (38, 25), (36, 32)], [(63, 6), (60, 13), (62, 20), (58, 26), (60, 32)]):
        s.paint(s.curve(pts, .8)[0] & k, LAVA, .6, dep=9, glow=True, bevel=False)
    s.mat('stone', BLACKSTONE, .5, .6); s.mat('gold', GOLD, .6); s.mat('lava', LAVA, .62, glow=True, fn='fit', tex=.25); s.mat('dark', BLACKSTONE, .3)
    cy = 32 - 18.5 * .5; X0, X1 = 8 + (17 - 48) * .5, 8 + (79 - 48) * .5
    for sx, x in ((-1, X0), (1, X1)):
        lo, hi = sorted((x, x + sx * 1.6)); s.box((lo, cy - 5, 8 - 4.4), (hi, cy + 5, 8 + 4.4), 'gold'); lo, hi = sorted((x + sx * 1.6, x + sx * 2.6)); s.box((lo, cy - 4.2, 8 - 3.6), (hi, cy + 4.2, 8 + 3.6), 'stone')
        for dy in (-2.4, 2.4):
            for dz in (-2, 2): lo, hi = sorted((x + sx * 2.6, x + sx * 4)); s.box((lo, cy + dy - 1, 8 + dz - 1), (hi, cy + dy + 1, 8 + dz + 1), 'stone'); lo, hi = sorted((x + sx * 4, x + sx * 5)); s.box((lo, cy + dy - .5, 8 + dz - .5), (hi, cy + dy + .5, 8 + dz + .5), 'gold')
    s.box((6, 29.2, 4.5), (10, 30.6, 11.5), 'gold'); s.box((7, 30.4, 6.6), (9, 31.9, 9.4), 'lava')
    for x in (-3.4, 19.4): s.box((x - 1.5, 27.8, 5), (x + 1.5, 30, 11), 'stone')
    s.box((6.2, -15.6, 6.2), (9.8, -13.6, 9.8), 'gold'); s.gem(8, -14.6, 8, 1.3, 'lava')
    return s, hold((8, -1.5, 8), .74, up=42, tilt=22, gui=.36, gui_center=(8, 9, 8), gui_rot=(14, -26, -38), fp=0.36)

@item
def cinder_fang():
    s = Sculpt(64, 80, unit=.5, top=30, frames=8); s.anim = pulse(1.5, .35); cx = 32
    # wavy blade
    C = [(32, 55), (35, 44), (30, 32), (34, 20), (29, 4)]; m, t, sd = s.curve(C, lambda a: 6.4 * (1 - a) ** .5 + .3, n=200); w = 6.4 * (1 - t) ** .5 + .3; r = abs(sd) / w
    s.paint(m, BLACKSTONE, .62 - .1 * np.sign(sd), dep=q(1.9 - r * 1.4)); s.paint(m & (r > .62), LAVA, .5 + .5 * r, dep=.5, glow=True, bevel=False)
    s.paint(m & (r < .22) & (t < .86), LAVA, .5 + .3 * t, dep=2, glow=True, bevel=False); s.paint(m & (r > .22) & (r < .36) & (t < .8), BLACKSTONE, .2, dep=2, bevel=False)
    # guard: two fangs
    for d in (-1, 1):
        g, a, _ = s.curve([(cx, 56), (cx + d * 8, 56), (cx + d * 13, 50), (cx + d * 13.5, 43)], lambda a: 2.8 * (1 - a) + .5); s.paint(g, GOLD, .62, dep=q(2.5 * (1 - a) + .5))
    s.paint(s.circle(cx, 56.5, 4.6), GOLD, .5, dep=3)
    m = rod(s, cx, 60, 74, 1.8, LEATHER); wrap(s, m, LEATHER, 0)
    s.paint(s.rect(cx - 2.6, 73, cx + 2.6, 75), GOLD, .7, dep=2.5)
    s.mat('lava', LAVA, .62, glow=True, fn='fit', tex=.25); s.mat('gold', GOLD, .6)
    y = 30 - 56.5 * .5
    for z in (1.5, -1.5): s.gem(8, y, 8 + z, 1.15, 'lava')
    s.gem(8, 30 - 77 * .5, 8, 1.3, 'gold', glow=False)
    return s, hold((8, 30 - 67 * .5, 8), .62, up=20, tilt=22, gui=.52, gui_center=(8, 10.5, 8), fp=0.35)

def head_display(gui=.5, dy=0, rot=(20, 158, 0)):
    c = np.array([0, dy, 0.]); D = {'head': dict(rotation=[0, 180, 0], translation=[0, 0, 0], scale=[1, 1, 1])}
    D['gui'] = dict(rotation=[rot[0], rot[1] - 180, 0], translation=[round(float(v), 3) for v in -gui * (R((rot[0], rot[1] - 180, 0)) @ c)], scale=[gui] * 3)
    for h in ('righthand', 'lefthand'): D['thirdperson_' + h] = dict(rotation=[75, 45, 0], translation=[0, 2.5, 0], scale=[.4] * 3); D['firstperson_' + h] = dict(rotation=[0, 200, 0], translation=[0, 1, 0], scale=[.4] * 3)
    D['ground'] = dict(rotation=[0, 0, 0], translation=[0, 3, 0], scale=[.4] * 3); D['fixed'] = dict(rotation=[0, 180, 0], translation=[0, -dy * .5, 0], scale=[.5] * 3)
    return D

@item
def warden_horns():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.5, .25, 0, 1)
    for d in (-1, 1):
        P = [(48 + d * 14, 44), (48 + d * 26, 42), (48 + d * 36, 31), (48 + d * 36, 16), (48 + d * 27, 3)]
        m, t, sd = s.curve(P, lambda a: 6.2 * (1 - a) ** .7 + .4, n=200); w = 6.2 * (1 - t) ** .7 + .4; r = sd / w
        lt = .55 - .25 * r * d + .25 * np.sin(t * 70) * (t < .7); s.paint(m, BLACKSTONE, lt, dep=q(5 * (1 - t) ** .6 * np.sqrt(np.clip(1 - r * r, .1, 1)) + .5), bevel=False)
        s.paint(m & (t > .74), LAVA, .35 + (t - .74) * 2.4, dep=q(5 * (1 - t) ** .6 * np.sqrt(np.clip(1 - r * r, .1, 1)) + .5), glow=True, bevel=False)
        s.paint(m & (abs(r) < .2) & (t > .3) & (t < .76), LAVA, .55, dep=q(5 * (1 - t) ** .6 + .5), glow=True, bevel=False)
        for a in (.1, .27): g = s.curve(P, lambda a: 6.2 * (1 - a) ** .7 + 1.2, n=200); s.paint(g[0] & (abs(g[1] - a) < .022), GOLD, .7, dep=q(5 * (1 - a) ** .6 + 1))
    s.mat('stone', BLACKSTONE, .55, .6); s.mat('gold', GOLD, .62); s.mat('lava', LAVA, .62, glow=True, fn='fit', tex=.25); s.mat('dark', BLACKSTONE, .3)
    # circlet around the head (the head is 12.8 units wide, hat layer 14.4)
    s.ring(8, 10.4, 8, 8.1, 1.4, 4.2, 'stone', 'y'); s.ring(8, 12.7, 8, 8.2, 1.7, .9, 'gold', 'y'); s.ring(8, 8.2, 8, 8.2, 1.7, .9, 'gold', 'y')
    # brow plate with gem, nose guard, cheek plates
    s.box((4.2, 9, 15.6), (11.8, 14.6, 17.4), 'stone'); s.box((5, 14.4, 15.4), (11, 16, 17.2), 'gold'); s.box((6.6, 15.8, 15.6), (9.4, 18, 17), 'stone'); s.box((7.3, 17.8, 15.8), (8.7, 19.6, 16.8), 'gold')
    s.box((7.1, 4.6, 16), (8.9, 9.2, 17.4), 'stone'); s.box((7.4, 3.6, 16.2), (8.6, 4.8, 17.2), 'gold'); s.gem(8, 11.8, 17.2, 1.7, 'lava')
    for d in (-1, 1):
        x = 8 + d * 8.2; s.box((x - .9, 1.6, 9.6), (x + .9, 8.4, 14.6), 'stone'); s.box((x - 1.1, .8, 10), (x + 1.1, 1.9, 14.2), 'gold'); s.box((x - 1, 6.6, 6), (x + 1, 8.4, 10), 'stone')
        s.gem(8 + d * 9.4, 10.6, 8, 1.4, 'lava')
        for z in (3.4, 12.6): s.box((x - .7, 12.8, z - 1), (x + .7, 15.6, z + 1), 'stone'); s.box((x - .4, 15.4, z - .5), (x + .4, 16.8, z + .5), 'gold')
    for x in (4.4, 8, 11.6): s.box((x - 1, 12.8, -.8), (x + 1, 15.4, .6), 'stone'); s.box((x - .5, 15.2, -.5), (x + .5, 16.6, .3), 'gold')
    return s, head_display(.5, 6)

# ------------------------------------------------------------------- frost
@item
def winterpiercer():
    s = Sculpt(96, 96, frames=1); cx = 48
    m = rod(s, cx, 30, 95, 1.5, DEEPICE, .5)
    s.paint(m & (np.sin((s.Y + s.X * .8) * .8) > .55), SILVER, .7, dep=1.5, bevel=False)
    wrap(s, s.rect(cx - 2, 52, cx + 2, 66) , NAVY, 0)
    for y in (51, 67, 38): s.paint(s.rect(cx - 3, y - 1, cx + 3, y + 1), SILVER, .65, dep=3)
    # head: long faceted ice leaf
    k = s.poly([(cx, 0), (cx + 4, 8), (cx + 6.5, 17), (cx + 4.5, 26), (cx + 2, 32), (cx - 2, 32), (cx - 4.5, 26), (cx - 6.5, 17), (cx - 4, 8)]); e = s.edge(k); L = s.X < cx
    s.paint(k, ICE, np.where(L, .72, .42) + .04 * (17 - s.Y) / 17, dep=q(np.clip(e * .5, .5, 2.5)), tex=.2); s.paint(k & (abs(s.X - cx) < 1), CYAN, .8, dep=2.5, glow=True, bevel=False)
    s.paint(k & (abs(s.Y - (12 + abs(s.X - cx) * 1.2)) < .7), ICE, 1, dep=q(np.clip(e * .5, .5, 2.5)), bevel=False)
    # side blades
    for d in (-1, 1):
        k = s.poly([(cx + d * 3, 33), (cx + d * 8, 27), (cx + d * 15, 13), (cx + d * 14, 25), (cx + d * 9, 34), (cx + d * 3, 38)]); e = s.edge(k); s.paint(k & (s.dep == 0), ICE, .55 - .12 * d + .3 * (e < 1.5), dep=q(np.clip(e * .45, .5, 1.5)), tex=.25)
        k = s.poly([(cx + d * 3, 38), (cx + d * 9, 38), (cx + d * 11, 45), (cx + d * 5, 42)]); s.paint(k & (s.dep == 0), DEEPICE, .7, dep=1)
    s.mat('ice', ICE, .6, fn='fit', tex=.3); s.mat('silver', SILVER, .6); s.mat('core', CYAN, .6, glow=True, fn='fit', tex=.3); s.mat('cloth', NAVY, .6)
    y = 32 - 35.5 * .5; s.ring(8, y, 8, 2.1, .9, 1.6, 'silver', 'y')
    for z in (1.6, -1.6): s.gem(8, y, 8 + z, 1.1, 'core')
    for x, yy, z, r in ((12.5, 29.5, 10, .55), (2.6, 27, 6, .6), (13.8, 21, 6.5, .45), (3.4, 31, 9.4, .4)): s.box((x - r, yy - r * 2, z - r), (x + r, yy + r * 2, z + r), 'ice', ((x, yy, z), 'z', 22.5))
    # pennant
    for i, (dx, dy, w) in enumerate(((1.4, 0, 2), (3.2, -.7, 2), (5, -1.6, 2), (6.8, -2.2, 1.6))): s.box((8 + dx - .1, 12.6 + dy - 2.6 + i * .35, 7.8), (8 + dx + w, 12.6 + dy, 8.2), 'cloth')
    s.box((7.1, -15.9, 7.1), (8.9, -13.5, 8.9), 'silver', ((8, -14.7, 8), 'y', 45)); s.gem(8, -14.6, 8, .8, 'core')
    return s, hold((8, 32 - 59 * .5, 8), .92, up=58, tilt=24, gui=.36, gui_center=(8, 13, 8), fp=0.42)

@item
def icebreaker():
    s = Sculpt(96, 96); cx = 48
    m = rod(s, cx, 6, 94, 1.9, NAVY, .62); s.paint(m & (np.sin(s.Y * .5) > .8), SILVER, .55, dep=2, bevel=False)
    wrap(s, m & (s.Y > 52) & (s.Y < 80), ramp('4f5a6c', '8d9aad', 'c9d4e2', 'f4f8ff'), 0)
    for y in (51, 81): s.paint(s.rect(cx - 3, y - 1, cx + 3, y + 1), SILVER, .7, dep=3)
    for d in (-1, 1):
        X = (s.X - cx) * d
        k = s.circle(cx + d * 9, 21, 22) & ~s.circle(cx + d * 7, -2, 16) & ~s.circle(cx + d * 7, 44, 16) & (X > 2); e = np.clip((np.hypot(s.X - cx - d * 9, s.Y - 21) - 22) * -1, 0, 30)
        fac = np.floor((np.arctan2(s.Y - 21, X) + 9) * 3.2) % 2; s.paint(k, DEEPICE, .62 + .16 * fac + .1 * (d < 0), dep=q(np.clip(e * .28, .5, 2.5)), tex=.25)
        s.paint(k & (e < 6.5), ICE, .5 + .2 * fac, dep=q(np.clip(e * .3, .5, 1.5)), tex=.2, bevel=False); s.paint(k & (e < 1.8), ICE, 1, dep=.5, bevel=False)
        s.paint(k & (abs(e - 7) < .8), SILVER, .75, dep=2, bevel=False); s.paint(k & (X < 6), SILVER, .55, dep=3)
        s.paint(k & (abs(s.Y - 21) < .8) & (e > 7) & (X > 6), CYAN, .7, dep=2.5, glow=True, bevel=False)
    s.paint(s.rect(cx - 4.5, 10, cx + 4.5, 32), SILVER, .5, dep=4); s.paint(s.rect(cx - 3, 12, cx + 3, 30), NAVY, .5, dep=4, bevel=False)
    s.mat('silver', SILVER, .6); s.mat('core', CYAN, .6, glow=True, fn='fit', tex=.3); s.mat('ice', ICE, .6, fn='fit', tex=.3); s.mat('navy', NAVY, .5)
    y = 32 - 21 * .5
    for z in (2.1, -2.1): s.ring(8, y, 8 + z, 2, .7, .8, 'silver'); s.gem(8, y, 8 + z, 1.4, 'core')
    for y0, w in ((28.6, 1.3), (30.3, .8)): s.box((8 - w, y0, 8 - w), (8 + w, y0 + 1.7, 8 + w), 'ice', ((8, y0, 8), 'y', 45))
    for d in (-1, 1):
        for y0 in (15.6, 26.4): x = 8 + d * 3; s.box((x - .8, y0 - .8, 6.6), (x + .8, y0 + .8, 9.4), 'silver')
    s.box((6.3, -15.8, 6.3), (9.7, -14.4, 9.7), 'silver'); s.gem(8, -14.6, 8, 1.1, 'core')
    return s, hold((8, -.8, 8), .78, up=42, tilt=20, gui=.36, gui_center=(8, 11, 8), gui_rot=(12, -20, -40), fp=0.37)

@item
def blizzard_staff():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.2, .25); cx = 48
    m, t, sd = s.curve([(48, 95), (47, 74), (49, 54), (48, 36)], 1.6); s.paint(m, SILVER, .5 - sd * .12, dep=1.5); s.paint(m & (np.sin((s.Y - s.X * 1.4) * .62) > .35), NAVY, .7, dep=1.5, bevel=False)
    for y in (52, 68): s.paint(s.rect(cx - 3, y - 1, cx + 3, y + 1), SILVER, .75, dep=2.5)
    wrap(s, s.rect(cx - 2, 53, cx + 2, 67), NAVY, 0)
    # open crescent
    r = np.hypot(s.X - cx, s.Y - 19); a = np.degrees(np.arctan2(s.X - cx, 19 - s.Y)); wd = 1.2 + 3.2 * (np.abs(a) / 180) ** 1.2
    k = (abs(r - 14.5) < wd) & (np.abs(a) > 24); s.paint(k, SILVER, .62 - .2 * (r - 14.5) / 4, dep=q(np.clip(wd * .55, .5, 2.5))); s.paint(k & (abs(r - 14.5) < wd * .33) & (np.abs(a) > 45), CYAN, .55, dep=q(np.clip(wd * .55, .5, 2.5)), glow=True, bevel=False)
    for ang, l in ((-150, 9), (-115, 10), (-80, 8), (-48, 6), (150, 9), (115, 10), (80, 8), (48, 6)):
        c_, s_ = math.sin(math.radians(ang)), -math.cos(math.radians(ang)); x, y = cx + c_ * 16.5, 19 + s_ * 16.5; p = s.poly([(x - s_ * 3, y + c_ * 3), (x + c_ * l, y + s_ * l), (x + s_ * 3, y - c_ * 3)]); s.paint(p & (s.dep == 0), ICE, .6 + .15 * (s.X < cx), dep=1, tex=.2)
    s.mat('silver', SILVER, .6); s.mat('ice', ICE, .62, fn='fit', tex=.3); s.mat('core', CYAN, .62, glow=True, fn='fit', tex=.3); s.mat('navy', NAVY, .55)
    y = 32 - 19 * .5
    # floating crystal
    for w, h, ro in ((2.7, 1.3, 0), (2.7, 1.3, 45), (2.1, 2.7, 0), (2.1, 2.7, 45), (1.5, 4, 0), (1.5, 4, 45), (.9, 5.3, 0), (.45, 6.4, 0)): s.box((8 - w, y - h, 8 - w), (8 + w, y + h, 8 + w), 'core' if ro else 'ice', ((8, y, 8), 'y', ro) if ro else None)
    for i, (x, yy, z) in enumerate(((3.6, y + 2, 11.5), (12.6, y - 1.5, 11), (4.4, y - 3, 4.4), (12, y + 3, 4.6), (8, y + 7.6, 8))): s.box((x - .55, yy - 1.1, z - .55), (x + .55, yy + 1.1, z + .55), 'ice', ((x, yy, z), 'xzyzx'[i], 22.5 if i % 2 else -22.5))
    yb = 32 - 35.5 * .5; s.ring(8, yb, 8, 1.9, .9, 2.4, 'silver', 'y'); s.box((6.6, yb - 3, 6.6), (9.4, yb - 1, 9.4), 'navy', ((8, yb, 8), 'y', 45)); s.gem(8, yb, 9.8, .8, 'core'); s.gem(8, yb, 6.2, .8, 'core')
    s.gem(8, -14.4, 8, 1.2, 'core')
    return s, hold((8, 32 - 60 * .5, 8), .84, up=52, tilt=24, gui=.36, gui_center=(8, 13, 8), fp=0.38)

@item
def frostfang_crown():
    s = Sculpt(96, 96)
    for d in (-1, 1):   # antlers of ice in the middle plane
        for P, w0 in (([(48 + d * 15, 40), (48 + d * 24, 32), (48 + d * 27, 20), (48 + d * 24, 6)], 3.8), ([(48 + d * 24, 32), (48 + d * 33, 27), (48 + d * 38, 16)], 2.8), ([(48 + d * 27, 22), (48 + d * 20, 16), (48 + d * 18, 8)], 2.2)):
            m, t, sd = s.curve(P, lambda a: w0 * (1 - a) + .5); s.paint(m, ICE, .35 + .5 * t - .1 * np.sign(sd) * d, dep=q((w0 * (1 - t)) * .8 + .5), tex=.25)
    s.mat('silver', SILVER, .6); s.mat('ice', ICE, .6, .5); s.mat('deep', DEEPICE, .62, .6); s.mat('core', CYAN, .62, glow=True, fn='fit', tex=.3); s.mat('navy', NAVY, .5)
    s.ring(8, 10.2, 8, 8.1, 1.4, 3.4, 'deep', 'y'); s.ring(8, 12.2, 8, 8.2, 1.8, .9, 'silver', 'y'); s.ring(8, 8.3, 8, 8.2, 1.8, .9, 'silver', 'y')
    def shard(x, z, h, w, rot):
        y = 12.4
        for k, (a, b) in enumerate(((1, .5), (.72, .8), (.4, 1))): s.box((x - w * a, y, z - w * a), (x + w * a, y + h * b, z + w * a), ('deep', 'ice', 'ice')[k], rot)
    for x, h, an in ((8, 10, 0), (4.6, 7, 22.5), (11.4, 7, -22.5)):
        for z, sg in ((15.8, 1), (.2, -1)): shard(x, z, h * (1 if sg > 0 else .7), 1.25 if x == 8 else 1, ((x, 12.4, z), 'z', an * .0 + (an)) if an else None)
    for z, an in ((4.6, -22.5), (11.4, 22.5)):
        for d in (-1, 1): x = 8 + d * 7.8; shard(x, z, 5.5, .95, ((x, 12.4, z), 'x', an))
    for dx, dz in ((-1, 1), (1, 1), (-1, -1), (1, -1)): x, z = 8 + dx * 5.7, 8 + dz * 5.7; shard(x, z, 5, .9, ((x, 12.4, z), 'y', 45))
    s.box((5.6, 8, 15.8), (10.4, 13.4, 17.4), 'silver'); s.box((6.4, 13.2, 15.9), (9.6, 14.6, 17.2), 'silver'); s.box((7.2, 5.6, 16), (8.8, 8.2, 17.2), 'silver'); s.gem(8, 10.8, 17.2, 1.8, 'core')
    for d in (-1, 1): s.gem(8 + d * 9, 10.2, 8, 1.2, 'core'); s.box((8 + d * 4 - .9, 9.2, 15.9), (8 + d * 4 + .9, 11.2, 17), 'navy')
    # frozen veil at the back
    for x in (2.4, 5.2, 8, 10.8, 13.6): h = 6 + 2.2 * math.cos((x - 8) * .5); s.box((x - 1, 8 - h, -.9), (x + 1, 8.6, -.1), 'ice'); s.box((x - .5, 8 - h - 1.4, -.8), (x + .5, 8.6 - h, -.2), 'ice')
    return s, head_display(.52, 5)

# -------------------------------------------------------------------- void
@item
def voidreaper():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.4, .3, 1, -.6); cx = 48
    # segmented shaft of obsidian, end-rod light between the segments
    for i, (y0, y1) in enumerate(((22, 36), (38, 50), (52, 68), (70, 82), (84, 93))):
        x = 50 + (0, .5, 0, -.5, 0)[i]; m = rod(s, x, y0, y1, 2, OBS, .62); s.paint(m & (abs(s.Y - (y0 + y1) / 2 - 2 * np.sin(s.X)) < .8), VGLOW, .5, dep=2, glow=True, bevel=False); s.paint(s.rect(x - 2.8, y0, x + 2.8, y0 + 1.4) | s.rect(x - 2.8, y1 - 1.4, x + 2.8, y1), PURPUR, .6, dep=2.5)
    s.paint(s.rect(49, 20, 51, 94) & (s.dep == 0), VGLOW, .8, dep=1, glow=True, bevel=False); wrap(s, s.rect(48, 54, 52, 66), ramp('1a0c28', '3a1d58', '613490', '8a58c0'), 0)
    # upper blade: angular, broken into three shards with a glowing rift between them
    def blade(pts, cuts, dep):
        k = s.poly(pts); e = s.edge(k); lower = s.edge(k | (s.Y < 0))
        s.paint(k, OBS, .5 + .25 * (np.sin(s.X * .35 + s.Y * .5) > .2), dep=q(np.clip(e * .4, .5, dep)), tex=.4); s.paint(k & (e > 1.2) & (e < 2.4), PURPUR, .42, dep=q(np.clip(e * .4, .5, dep)), bevel=False)
        for x0, sl in cuts: g = k & (abs(s.X - x0 - (s.Y - 20) * sl) < 1.3); s.paint(g, VGLOW, .78, dep=.5, glow=True, bevel=False)
        return k, e
    top = [(52, 6), (38, 2), (24, 4), (12, 12), (4, 24), (0.5, 40), (8, 30), (17, 23), (28, 20), (40, 20), (52, 24)]; k, e = blade(top, ((36, -.35), (18, -.6)), 2)
    edge = k & (e < 1.6) & s.poly([(0, 44), (0, 34), (6, 25), (16, 17), (28, 14.5), (52, 14), (52, 30), (28, 26), (10, 34)]); s.paint(edge, VGLOW, .82, dep=.5, glow=True, bevel=False)
    k, e = blade([(52, 27), (40, 26), (30, 28), (22, 34), (17, 43), (27, 36), (38, 33), (52, 33)], ((36, -.3),), 1.5); s.paint(k & (e < 1.4) & (s.Y > 30), VGLOW, .82, dep=.5, glow=True, bevel=False)
    # crystal thorns on the back and on the other side
    for p in ([(40, 4), (43, -1), (46, 5)], [(26, 5), (25, -1), (32, 4)], [(14, 12), (9, 4), (19, 8)], [(5, 24), (0, 14), (9, 17)], [(56, 8), (70, 2), (63, 12), (74, 14), (62, 19), (68, 26), (56, 24)]): k = s.poly(p) & (s.dep == 0); s.paint(k, PURPUR, .5, dep=1)
    s.paint(s.rect(46, 5, 56, 31), OBS, .5, dep=3); s.paint(s.rect(46, 5, 56, 7) | s.rect(46, 29, 56, 31), PURPUR, .65, dep=3.5)
    s.mat('obs', OBS, .55, .6); s.mat('pur', PURPUR, .55); s.mat('glow', VGLOW, .6, glow=True, fn='fit', tex=.3); s.mat('eye', ramp('05251c', '0b5a45', '1fb383', '8affd0'), .6, fn='fit', tex=.3, glow=True); s.mat('pupil', VOID, .2)
    x, y = 8 + (51 - 48) * .5, 32 - 18 * .5
    for z in (1, -1):
        s.ring(x, y, 8 + z * 1.7, 3, .8, 1.2, 'pur'); s.box((x - 2.1, y - 2.1, 8 + z * 1.9 - .8), (x + 2.1, y + 2.1, 8 + z * 1.9 + .8), 'eye'); s.box((x - 1.6, y - 1.6, 8 + z * 2.1 - .8), (x + 1.6, y + 1.6, 8 + z * 2.1 + .8), 'eye', ((x, y, 8), 'z', 45)); s.box((x - .5, y - 1.6, 8 + z * 2.6 - .5), (x + .5, y + 1.6, 8 + z * 2.6 + .5), 'pupil', glow=False)
    s.box((x - .8, 29.4, 7.2), (x + .8, 31.8, 8.8), 'pur'); s.gem(9, -14.5, 8, 1.1, 'glow')
    for xx, yy, z, r in ((-13.6, 15.5, 9.5, .5), (-9, 27.5, 6.4, .5), (18.5, 29.6, 6.4, .5), (20.4, 22, 9.4, .45), (-3, 31, 9.8, .4)): s.box((xx - r, yy - r, z - r), (xx + r, yy + r, z + r), 'glow', ((xx, yy, z), 'z', 45))
    return s, hold((9, 32 - 60 * .5, 8), .92, up=45, tilt=10, gui=.36, gui_center=(4, 11, 8), gui_rot=(8, -20, -28), fp=0.40)

@item
def riftblade():
    s = Sculpt(64, 96, frames=8); s.anim = pulse(1.4, .35, .3, 1); cx = 32
    # slender single-edged blade, three pieces hanging on a beam of rift light
    P = [(33, 66), (33.5, 44), (32, 24), (26, 2)]; m, t, sd = s.curve(P, lambda a: 4.6 - 2.6 * a ** 2.5, n=200); w = 4.6 - 2.6 * t ** 2.5; r = sd / w
    gap = np.zeros_like(m)
    for a in (.3, .56, .8): gap |= m & (abs(t - a - r * .03) < .017)
    s.paint(m, OBS, .52 + .22 * (r > 0), dep=q(np.clip(1.8 - 1.4 * np.clip(-r, 0, 1), .5, 2)), tex=.4)
    s.paint(m & (r < -.42), VGLOW, .42 - .4 * r, dep=.5, glow=True, bevel=False); s.paint(m & (r > .55), PURPUR, .5, dep=1.5, bevel=False); s.paint(m & (abs(r - .05) < .16) & (np.sin(t * 60) > -.2), VGLOW, .5, dep=2, glow=True, bevel=False)
    s.cut(gap); s.paint(gap & (abs(r) < .5), VGLOW, .95, dep=.5, glow=True, bevel=False)
    # guard: torn ring
    k = s.poly([(cx - 14, 62), (cx - 8, 66), (cx, 65), (cx + 9, 68), (cx + 15, 74), (cx + 7, 72.5), (cx, 71), (cx - 8, 71)]); e = s.edge(k); s.paint(k, PURPUR, .55, dep=q(np.clip(e * .9, .5, 2.5)))
    m = rod(s, cx, 72, 90, 1.9, OBS); wrap(s, m, ramp('1a0c28', '3a1d58', '613490', '8a58c0'), 0); s.paint(m & (abs((s.Y + abs(s.X - cx) * 1.2) % 5 - 2.5) < .8), PURPUR, .7, dep=2, bevel=False)
    s.paint(s.rect(cx - 2.8, 89, cx + 2.8, 91.5), PURPUR, .7, dep=2.5)
    s.mat('glow', VGLOW, .6, glow=True, fn='fit', tex=.3); s.mat('pur', PURPUR, .55); s.mat('obs', OBS, .55)
    y = 32 - 68 * .5
    for z in (1.5, -1.5): s.gem(8, y, 8 + z, 1.2, 'glow')
    s.box((7, -15.6, 7), (9, -13.6, 9), 'pur', ((8, -14.6, 8), 'y', 45))
    for xx, yy, z, r in ((12.5, 24, 9.4, .45), (3.4, 18, 6.6, .5), (12.8, 14, 6.6, .45), (2.8, 29, 9.2, .4)): s.box((xx - r, yy - r, z - r), (xx + r, yy + r, z + r), 'glow', ((xx, yy, z), 'z', 45))
    return s, hold((8, 32 - 81 * .5, 8), .72, up=25, tilt=24, gui=.36, gui_center=(8, 8, 8), fp=0.36)

@item
def singularity():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.4, .3, 0, 1); cx = 48
    m = rod(s, cx, 40, 92, 1.7, OBS, .6); s.paint(m & (np.sin((s.Y + s.X * 1.6) * .5) > .6), VGLOW, .45, dep=1.5, glow=True, bevel=False); wrap(s, s.rect(cx - 2, 60, cx + 2, 76), ramp('1a0c28', '3a1d58', '613490', '8a58c0'), 0)
    for y in (46, 59, 77): s.paint(s.rect(cx - 3, y - 1.2, cx + 3, y + 1.2), PURPUR, .65, dep=3)
    # claws holding the hole
    for d in (-1, 1):
        k, t, sd = s.curve([(cx, 43), (cx + d * 11, 39), (cx + d * 18, 26), (cx + d * 14, 12), (cx + d * 7, 5)], lambda a: 3.2 * (1 - a) ** .7 + .4, n=180); s.paint(k, OBS, .6 - .15 * d * np.sign(sd), dep=q(2.5 * (1 - t) + .5)); s.paint(k & (abs(sd) < .6) & (t > .1) & (t < .85), VGLOW, .6, dep=q(2.5 * (1 - t) + .5), glow=True, bevel=False)
        for p in ([(cx + d * 16, 34), (cx + d * 25, 37), (cx + d * 19, 28)], [(cx + d * 19, 24), (cx + d * 28, 20), (cx + d * 18, 17)], [(cx + d * 15, 13), (cx + d * 20, 4), (cx + d * 11, 8)]): j = s.poly(p) & (s.dep == 0); s.paint(j, PURPUR, .5, dep=1)
    s.mat('hole', ramp('000000', '05010a', '0c0416'), .3, .3); s.mat('disk', VGLOW, .62, glow=True, tex=.6); s.mat('disk2', ramp('d6da9f', 'f3f5cf', 'ffffff'), .5, glow=True, tex=.3); s.mat('pur', PURPUR, .55); s.mat('obs', OBS, .6, .6); s.mat('glow', VGLOW, .6, glow=True, fn='fit', tex=.3)
    y = 32 - 22 * .5; o = (8, y, 8)
    for a in ((3.2, 1.6, 1.6), (1.6, 3.2, 1.6), (1.6, 1.6, 3.2), (2.7, 2.7, 1.4), (2.7, 1.4, 2.7), (1.4, 2.7, 2.7), (2.2, 2.2, 2.2)): s.box((8 - a[0], y - a[1], 8 - a[2]), (8 + a[0], y + a[1], 8 + a[2]), 'hole', None, False, False)
    s.ring(8, y, 8, 4.3, .8, .5, 'disk2', 'y', n=16); s.ring(8, y, 8, 5.5, 1.5, .35, 'disk', 'y', n=16); s.ring(8, y, 8, 7, .7, .25, 'glow', 'y', n=16); s.ring(8, y, 8, 3.8, .5, .4, 'disk', 'z', n=16)
    for d in (-1, 1): s.gem(8 + d * 9.1, y - 2, 8, .9, 'glow'); s.gem(8 + d * 3.6, y + 8.7, 8, .8, 'glow')
    s.box((6.6, y - 10.6, 6.2), (9.4, y - 8.6, 9.8), 'pur'); s.box((7.2, y - 8.8, 7.2), (8.8, y - 7.2, 8.8), 'obs')
    s.gem(8, -14, 8, 1.3, 'glow'); s.box((6.9, -13.4, 6.9), (9.1, -12.4, 9.1), 'pur')
    return s, hold((8, 32 - 68 * .5, 8), .72, up=48, tilt=24, gui=.4, gui_center=(8, 13, 8), gui_rot=(24, -20, -30), fp=0.36)

def bow(stage):
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.4, .3, .5, 1); pull = (0, 5, 10, 15)[stage]
    tipx, tipy = 56 + pull * .35, 5 + pull * .45   # limbs bend while pulling
    for d in (-1, 1):
        Y = lambda v: 48 + d * (48 - v)
        P = [(35, Y(44)), (34, Y(34)), (40, Y(20)), (tipx - 4, Y(tipy + 5)), (tipx + 3, Y(tipy))]; m, t, sd = s.curve(P, lambda a: 4.2 * (1 - a) ** .8 + .9, n=200); w = 4.2 * (1 - t) ** .8 + .9; r = sd / w * d
        s.paint(m, OBS, .56 + .2 * r, dep=q(2.2 * (1 - t) ** .6 + .5)); s.paint(m & (abs(r) < .25) & (t > .12) & (t < .9), VGLOW, .5 + .3 * t, dep=q(2.2 * (1 - t) ** .6 + .5), glow=True, bevel=False)
        for a in (.2, .5, .78): g = s.curve(P, lambda a: 4.2 * (1 - a) ** .8 + 1.8, n=200); s.paint(g[0] & (abs(g[1] - a) < .02), PURPUR, .65, dep=q(2.2 * (1 - a) ** .6 + 1))
        # chorus thorns on the outside
        for p in ([(31, 36), (22, 28), (33, 30)], [(33, 27), (27, 16), (38, 21)], [(41, 17), (38, 6), (47, 13)]): k = s.poly([(x, Y(y)) for x, y in p]) & (s.dep == 0); s.paint(k, PURPUR, .5, dep=1)
    m = s.rect(33, 41, 38, 55); wrap(s, m, ramp('1a0c28', '3a1d58', '613490', '8a58c0'), 0); s.paint(s.rect(32, 40, 39, 42) | s.rect(32, 54, 39, 56), PURPUR, .7, dep=3)
    # string of light
    sx = tipx + 1.5; nx = sx + pull * 1.7
    for d in (-1, 1): a, b = (sx, 48 + d * (48 - tipy - 1)), (nx, 48); L = math.hypot(b[0] - a[0], b[1] - a[1]); k = (abs((b[0] - a[0]) * (a[1] - s.Y) - (a[0] - s.X) * (b[1] - a[1])) / L < .75) & (s.Y >= min(a[1], b[1])) & (s.Y <= max(a[1], b[1])) & (s.dep == 0); s.paint(k, VGLOW, .85, dep=.5, glow=True, bevel=False)
    s.mat('glow', VGLOW, .62, glow=True, fn='fit', tex=.3); s.mat('pur', PURPUR, .55); s.mat('star', ramp('dc4dff', 'ffa6ff', 'ffffff'), .7, glow=True, tex=.3)
    X = lambda px: 8 + (px - 48) * .5
    for z in (1.7, -1.7): s.gem(X(35.5), 8, 8 + z, 1.25, 'glow')
    if stage:   # star arrow
        x0, x1 = X(nx) - 22, X(nx); s.box((x0 + 3, 7.7, 7.7), (x1, 8.3, 8.3), 'star'); s.box((x0, 7.2, 7.2), (x0 + 3, 8.8, 8.8), 'star', ((x0 + 1.5, 8, 8), 'x', 45)); s.box((x0 - 1.4, 7.6, 7.6), (x0 + .4, 8.4, 8.4), 'star', ((x0, 8, 8), 'x', 45)); s.gem(x0 + 2.4, 8, 8, 1.3, 'glow')
        s.box((x1 - 4, 6.9, 7.9), (x1 - .8, 9.1, 8.1), 'glow'); s.box((x1 - 4, 7.9, 6.9), (x1 - .8, 8.1, 9.1), 'glow')
    grip = np.array([X(35.5) - 8, 0, 0]); D = {}
    for hand, sg in (('righthand', 1), ('lefthand', -1)):
        for view, (r, t, sc, k) in dict(thirdperson=((-80, 260 if sg > 0 else -280, -40 * sg), (-1, -2, 2.5), .9, .6), firstperson=((0, -90 * sg, 25 * sg), (1.13, 3.2, 1.13), .68, .32)).items():
            H = np.array(t) + sc * (R((-80, 260, -40) if view == 'thirdperson' else (0, -90, 25)) @ np.array([-3.5, 3.5, 0])); base = (-80, 260, -85) if view == 'thirdperson' else (0, -90, -20); tr = H - k * (R(base) @ grip)
            D[f'{view}_{hand}'] = dict(rotation=[base[0], base[1] if sg > 0 else -base[1] , base[2] * sg], translation=[round(float(v), 3) for v in tr], scale=[k] * 3)
    g = .36; gr = (10, -18, -45); D['gui'] = dict(rotation=list(gr), translation=[round(float(v), 3) for v in -g * (R(gr) @ np.array([0, 0, 0]))], scale=[g] * 3); D['ground'] = dict(rotation=[0, 0, 0], translation=[0, 3, 0], scale=[.4] * 3); D['fixed'] = dict(rotation=[0, 180, 0], translation=[0, 0, 0], scale=[.55] * 3)
    return s, D
@item
def voidstring(): return bow(0)
for _i in (1, 2, 3): ITEMS[f'voidstring_{_i}'] = (lambda k: lambda: bow(k))(_i)

# ----------------------------------------------------------- all dungeons
@item
def trinity():
    s = Sculpt(96, 96, frames=8); s.anim = pulse(1.2, .3, 0, 1); cx = 48; glow = {}
    # one greatsword, forged from three: lava on the left, ice on the right, the void in the middle
    k = s.poly([(cx, 0), (cx + 5, 7), (cx + 8, 14), (cx + 7, 30), (cx + 9.5, 46), (cx + 8, 63), (cx - 8, 63), (cx - 9.5, 46), (cx - 7, 30), (cx - 8, 14), (cx - 5, 7)]); e = s.edge(k); L = s.X < cx; X = abs(s.X - cx)
    dep = q(np.clip(e * .42, .5, 2.5))
    s.paint(k & L, BLACKSTONE, .62, dep=dep, tex=.4); s.paint(k & ~L, DEEPICE, .72, dep=dep, tex=.3)
    s.paint(k & L & (e < 2.4), LAVA, .85 - .14 * e, dep=.5, glow=True, bevel=False); s.paint(k & ~L & (e < 2.4), ICE, 1 - .14 * e, dep=.5, bevel=False)
    s.paint(k & L & (abs(np.sin(s.Y * .42 + X * .9)) < .16) & (e > 2), LAVA, .55, dep=dep, glow=True, bevel=False); s.paint(k & ~L & (abs(np.sin(s.Y * .3 - X * .8)) < .18) & (e > 2), ICE, .95, dep=dep, bevel=False)
    core = k & (X < 2.2 + .9 * np.sin(s.Y * .35)) & (s.Y > 7); s.paint(core, VOID, .5, dep=3); s.paint(core & (X < 1.1), VGLOW, .62, dep=3, glow=True, bevel=False)
    for y in (18, 34, 50): s.paint(s.poly([(cx, y - 4), (cx + 3.4, y), (cx, y + 4), (cx - 3.4, y)]), GOLD, .6, dep=3); s.paint(s.poly([(cx, y - 2.2), (cx + 1.8, y), (cx, y + 2.2), (cx - 1.8, y)]), VGLOW, .8, dep=3.5, glow=True, bevel=False)
    # guard: a lava wing and an ice wing
    for d, pal, ed, gl in ((-1, BLACKSTONE, LAVA, True), (1, DEEPICE, ICE, False)):
        w = s.poly([(cx, 63), (cx + d * 10, 62), (cx + d * 18, 57), (cx + d * 25, 46), (cx + d * 24, 58), (cx + d * 29, 56), (cx + d * 24, 66), (cx + d * 12, 71), (cx, 71)]); e = s.edge(w); w &= s.dep == 0; s.paint(w, pal, .66, dep=q(np.clip(e * .6, .5, 2.5))); s.paint(w & (e < 1.6) & (s.Y < 66) & (X > 10), ed, .8, dep=.5, glow=gl, bevel=False)
        s.paint(w & (e > 1.6) & (e < 2.7) & (X > 7), GOLD, .6, dep=q(np.clip(e * .6, .5, 2.5)), bevel=False)
    s.paint(s.circle(cx, 67, 6.4), GOLD, .55, dep=3.5); s.paint(s.circle(cx, 67, 4.6), VOID, .4, dep=3.5, bevel=False)
    m = rod(s, cx, 73, 90, 2, LEATHER); wrap(s, m, ramp('1a0c28', '3a1d58', '613490', '8a58c0'), 0); s.paint(m & (abs((s.Y + (s.X - cx)) % 6 - 3) < .8), GOLD, .7, dep=2, bevel=False); s.paint(s.rect(cx - 3, 89.5, cx + 3, 92), GOLD, .7, dep=3)
    s.mat('void', VGLOW, .62, glow=True, fn='fit', tex=.3); s.mat('lava', LAVA, .62, glow=True, fn='fit', tex=.25); s.mat('core', CYAN, .62, glow=True, fn='fit', tex=.3); s.mat('gold', GOLD, .6)
    y = 32 - 67 * .5
    for z in (1.9, -1.9): s.gem(8, y, 8 + z, 1.6, 'void'); s.ring(8, y, 8 + z, 2.7, .6, .8, 'gold'); s.gem(8 - 6.4, y + .6, 8 + z * .55, .9, 'lava'); s.gem(8 + 6.4, y + .6, 8 + z * .55, .9, 'core')
    s.gem(8, -14.6, 8, 1.3, 'void')
    return s, hold((8, 32 - 81 * .5, 8), .88, up=32, tilt=24, gui=.36, gui_center=(8, 8.5, 8), gui_rot=(10, -18, -45), fp=0.42)

# ------------------------------------------------- boss chests (base + lid)
TH = dict(molten=dict(body=BLACKSTONE, trim=GOLD, glow=LAVA, dark=ramp('050304', '120b0e', '1c161b'), gem=LAVA),
          frost=dict(body=DEEPICE, trim=SILVER, glow=CYAN, dark=NAVY, gem=CYAN),
          void=dict(body=OBS, trim=PURPUR, glow=VGLOW, dark=VOID, gem=ramp('05251c', '0b5a45', '1fb383', '8affd0')))
def chest(theme, lid):
    c = TH[theme]; s = Sculpt(64, 40, top=20, z0=16.5 if lid else 8, frames=8); s.anim = pulse(1.3, .3, 1, .4); cx = 32; B, G, V = c['body'], c['trim'], c['glow']
    s.mat('body', B, .55, .6); s.mat('trim', G, .6); s.mat('glow', V, .6, glow=True, fn='fit', tex=.3); s.mat('gem', c['gem'], .62, glow=True, fn='fit', tex=.25); s.mat('dark', c['dark'], .5); s.mat('ice', ICE, .6, .5); s.mat('light', V, .75, glow=True, tex=.6)
    rnd = np.random.default_rng(3)
    if not lid:   # y 8..19, pivot = middle of the floor
        y0, y1 = 2, 24; k = s.rect(6, y0, 58, y1); s.paint(k, B, .5 + .1 * np.sin(s.Y * 1.15), dep=16, tex=.6)
        for a in (10.5, 17): s.paint(k & (abs(s.Y - a) < .55), B, .1, dep=15.5, bevel=False)
        for x in (15, 23, 41, 50):
            p = [(x + rnd.uniform(-3, 3), y) for y in (3, 8, 13, 18, 23)]; m = s.curve(p, .75)[0] & k & (s.Y > 4) & (s.Y < 22); s.paint(m, V, .55, dep=15.5, glow=True, bevel=False)
        for x0, x1 in ((6, 11), (53, 58)): s.paint(k & s.rect(x0, y0, x1, y1), G, .55, dep=17)
        s.paint(k & (s.Y > y1 - 3), G, .5, dep=17); s.paint(k & (s.Y < y0 + 2.2), G, .68, dep=17)
        for x in (8.5, 55.5):
            for y in (6.5, 12.5, 18.5): s.paint(s.circle(x, y, 1.2), G, .95, dep=17.5)
        s.paint(s.poly([(26, 2), (38, 2), (38, 9), (32, 14), (26, 9)]), G, .55, dep=17.5); s.paint(s.poly([(28, 3), (36, 3), (36, 8), (32, 11.4), (28, 8)]), c['dark'], .6, dep=17.5, bevel=False)
        s.box((-4.3, 19, .2), (20.3, 19.05, 15.8), 'light'); s.cut(s.rect(8, 0, 56, 0))
        for d in (-1, 1):
            x = 8 + d * 13; a, b = sorted((x, x + d * .7)); s.box((a, 8, -.6), (b, 19, 2.4), 'trim'); s.box((a, 8, 13.6), (b, 19, 16.6), 'trim'); s.box((a, 8, 2.4), (b, 9.6, 13.6), 'trim'); s.box((a, 17.6, 2.4), (b, 19, 13.6), 'trim')
            a, b = sorted((x, x + d * .35)); s.box((a, 9.6, 2.4), (b, 17.6, 13.6), 'body')
            a, b = sorted((x + d * .4, x + d * 2.4)); s.box((a, 14.2, 4.6), (b, 15.4, 5.8), 'trim'); s.box((a, 14.2, 10.2), (b, 15.4, 11.4), 'trim'); a, b = sorted((x + d * 1.5, x + d * 2.5)); s.box((a, 12.6, 5.2), (b, 14.4, 10.8), 'dark')
            for z in (.4, 15.6): s.box((x - d * 1.4 - 1.7, 6.4, z - 1.7), (x - d * 1.4 + 1.7, 8.6, z + 1.7), 'trim'); s.box((x - d * 1.4 - 1.2, 5.6, z - 1.2), (x - d * 1.4 + 1.2, 6.6, z + 1.2), 'body')
        if theme == 'frost':
            for i in range(9): x = -3.6 + i * 2.9; h = 1.2 + 1.8 * abs(math.sin(i * 1.7)); s.box((x - .6, 9.5 - h, 16.2), (x + .6, 9.8, 17.1), 'ice') if abs(x - 8) > 1 else None
            for x, z, h, an in ((-4.6, 17, 6, 22.5), (20.8, 16.8, 5, -22.5), (-5, -.6, 5, 22.5), (21, -.4, 6.4, -22.5)): s.box((x - 1.2, 6, z - 1.2), (x + 1.2, 6 + h, z + 1.2), 'ice', ((x, 6, z), 'z', an)); s.box((x - .6, 6 + h, z - .6), (x + .6, 7.6 + h, z + .6), 'ice', ((x, 6, z), 'z', an))
        if theme == 'void':
            for x, z in ((-5.6, 17), (21.6, 17), (-5.6, -1), (21.6, -1)): s.box((x - .5, 6, z - .5), (x + .5, 16, z + .5), 'light'); s.box((x - 1, 5.6, z - 1), (x + 1, 7, z + 1), 'trim'); s.box((x - .9, 15.6, z - .9), (x + .9, 16.8, z + .9), 'trim')
        if theme == 'molten':
            for d in (-1, 1):
                for z in (.4, 15.6): x = 8 + d * 13.9; s.box((x - .9, 9.4, z - .9), (x + .9, 12.2, z + .9), 'body', ((x, 10, z), 'z', -22.5 * d)); s.box((x - .5, 12, z - .5), (x + .5, 14, z + .5), 'glow', ((x, 10, z), 'z', -22.5 * d))
        return s, {}
    # lid: y 8..17, the hinge (8, 8, 8) is its lower back edge
    top, bot = 5, 24; prof = [(24, 17), (20, 17), (13, 16), (9, 14), (7, 11.5), (5.6, 8)]
    d_ = np.interp(-s.Y, [-24, -14, -10, -7.6, -5], [17, 17, 15, 12, 7]); k = s.rect(6, top, 58, bot)
    s.paint(k, B, .55 + .1 * np.sin(s.Y * 1.3), dep=q(d_ - 1, 1), tex=.6)
    for x in (14, 24, 42, 51): p = [(x + rnd.uniform(-3, 3), y) for y in (5, 10, 15, 20)]; m = s.curve(p, .75)[0] & k & (s.Y < 20) & (s.Y > 8); s.paint(m, V, .55, dep=q(d_ - 1.5, .5), glow=True, bevel=False)
    for x0, x1 in ((6, 11), (53, 58), (18, 21), (43, 46)): s.paint(k & s.rect(x0, top, x1, bot), G, .6, dep=q(d_, 1))
    s.paint(k & (s.Y > bot - 3), G, .6, dep=17)
    for x in (8.5, 55.5):
        for y in (14.5, 19): s.paint(s.circle(x, y, 1.2), G, .95, dep=17.5)
    s.box((-4.4, 7.95, 8.6), (20.4, 8.02, 24.4), 'dark'); s.box((-3.5, 7.9, 9.6), (19.5, 7.96, 23.4), 'glow')
    for d in (-1, 1):   # side panels
        x = 8 + d * 13; a, b = sorted((x, x + d * .3)); s.box((a, 9.8, 9.6), (b, 13.4, 23.4), 'body'); s.box((a, 13.4, 11.4), (b, 15.4, 21.6), 'body'); a, b = sorted((x + d * .2, x + d * 1)); s.box((a, 11, 15), (b, 14, 18), 'trim'); s.gem(x + d * .8, 12.5, 16.5, 1, 'gem')
    # lock
    s.box((4.6, 5.6, 24.8), (11.4, 12.4, 26.3), 'trim'); s.box((5.4, 4.6, 24.9), (10.6, 13.4, 26.1), 'trim'); s.box((5.6, 6.6, 26), (10.4, 11.4, 26.7), 'dark'); s.gem(8, 9, 26.4, 1.9, 'gem')
    if theme == 'molten':
        for d in (-1, 1):   # horns
            x = 8 + d * 10.6
            for (dx, y, r, an) in ((0, 15.4, 1.6, 0), (d * 1.7, 17.4, 1.35, -22.5 * d), (d * 2.9, 19.8, 1.05, 0), (d * 2.7, 22, .8, 22.5 * d), (d * 1.9, 23.8, .5, 22.5 * d)): s.box((x + dx - r, y - 1.4, 16.5 - r), (x + dx + r, y + 1.5, 16.5 + r), 'glow' if y > 21 else 'body', ((x + dx, y, 16.5), 'z', an) if an else None)
            s.box((x - 2, 15.4, 14.5), (x + 2, 16.6, 18.5), 'trim')
        for x in (4, 8, 12): s.box((x - .8, 17, 15.7), (x + .8, 18.6, 17.3), 'body'); s.box((x - .4, 18.4, 16.1), (x + .4, 19.6, 16.9), 'trim')
    if theme == 'frost':
        for x, z, h, w, ax, an in ((8, 16.5, 7.5, 1.7, None, 0), (4.6, 15.4, 5.6, 1.3, 'z', 22.5), (11.6, 17.6, 5.4, 1.3, 'z', -22.5), (7, 19.6, 4.6, 1.1, 'x', 22.5), (9.4, 13, 4.4, 1.1, 'x', -22.5), (-1, 18, 3.8, 1, 'z', 22.5), (17.4, 15, 4.2, 1, 'z', -22.5)):
            for a, b in ((1, .55), (.7, .82), (.35, 1)): s.box((x - w * a, 15.6, z - w * a), (x + w * a, 16.2 + h * b, z + w * a), 'ice', ((x, 16, z), ax, an) if ax else None)
    if theme == 'void':
        for sg in (0,): s.box((7.4, 6.9, 27.9), (8.6, 11.1, 28.5), 'dark', None, False)
        for x, z, h, an in ((-1.4, 16.5, 4.6, 22.5), (17.4, 16.5, 4.6, -22.5), (3, 16.5, 3.4, 22.5), (13, 16.5, 3.4, -22.5)): s.box((x - 1, 15.6, z - 1), (x + 1, 16.6 + h * .6, z + 1), 'trim', ((x, 16, z), 'z', an)); s.box((x - .5, 16, z - .5), (x + .5, 16.6 + h, z + .5), 'trim', ((x, 16, z), 'z', an))
        s.ring(8, 21.4, 16.5, 2.6, .7, .7, 'trim', 'z'); s.gem(8, 21.4, 16.5, 1.3, 'glow'); s.box((7.3, 16.6, 15.8), (8.7, 18.8, 17.2), 'trim')
        for x, y, z in ((-4, 21, 20), (20, 22.6, 13), (3.6, 24, 12.4), (13, 25, 20)): s.box((x - .6, y - .6, z - .6), (x + .6, y + .6, z + .6), 'glow', ((x, y, z), 'z', 45))
    return s, {}
for _t in TH:
    for _l in (0, 1): ITEMS[f'chest_{_t}_' + ('lid' if _l else 'base')] = (lambda a, b: lambda: chest(a, b))(_t, _l)

@item
def event_trophy():
    """golden cup over the fountain of the event lobby"""
    s = Sculpt(64, 64, unit=.5, top=26); cx = 32
    for d in (-1, 1):
        m, t, sd = s.curve([(cx + d * 11, 9), (cx + d * 19, 9), (cx + d * 20, 17), (cx + d * 15, 24), (cx + d * 8, 27)], 1.7); s.paint(m, GOLD, .62 - .12 * sd * d, dep=1.5)
    s.mat('gold', GOLD, .62, .5); s.mat('light', GOLD, .85, .4); s.mat('dark', GOLD, .35, .4); s.mat('stone', OBS, .55, .6); s.mat('gem', VGLOW, .62, glow=True, fn='fit', tex=.3)
    for r, y0, y1, m in ((6.3, 22.6, 24, 'light'), (5.7, 18.5, 22.8, 'gold'), (5.1, 15.5, 18.6, 'gold'), (3.9, 13.5, 15.6, 'gold'), (2.3, 12.4, 13.6, 'dark'), (1.2, 8.6, 12.5, 'gold'), (2.2, 9.8, 10.8, 'light'), (3.2, 7.2, 8.7, 'light'), (4.4, 6, 7.3, 'gold')):
        k = r * .4142
        for rot in (0, 45):
            o = ((8, y0, 8), 'y', rot) if rot else None; s.box((8 - r, y0, 8 - k), (8 + r, y1, 8 + k), m, o); s.box((8 - k, y0, 8 - r), (8 + k, y1, 8 + r), m, o)
    s.box((2.6, 2, 2.6), (13.4, 6.1, 13.4), 'stone'); s.box((3.4, 3, 13), (12.6, 5.2, 13.9), 'light'); s.box((3.4, 3, 2.1), (12.6, 5.2, 3), 'light'); s.box((1.8, 1, 1.8), (14.2, 2.2, 14.2), 'stone')
    s.ring(8, 24.3, 8, 6, .9, .8, 'light', 'y')
    for z, sg in ((14, 1), (2, -1)):
        zz = 8 + sg * 5.9; s.gem(8, 19.6, zz, 2.1, 'gem'); s.box((7.3, 16.4, zz - .5), (8.7, 22.8, zz + .5), 'light'); s.box((4.8, 18.9, zz - .5), (11.2, 20.3, zz + .5), 'light')
    s.gem(8, 26.6, 8, 2.4, 'gem')
    return s, {}

# ------------------------------------------------------ effect models used by the abilities
@item
def fx_hole():
    s = Sculpt(16, 16, frames=8, tex=64); s.anim = pulse()
    s.mat('hole', ramp('000000', '05010a', '0c0416'), .3, .3); s.mat('disk', VGLOW, .62, glow=True, tex=.6); s.mat('disk2', ramp('d6da9f', 'f3f5cf', 'ffffff'), .5, glow=True, tex=.3); s.mat('glow', VGLOW, .6, glow=True, fn='fit', tex=.3)
    for a in ((5, 2.5, 2.5), (2.5, 5, 2.5), (2.5, 2.5, 5), (4.2, 4.2, 2.2), (4.2, 2.2, 4.2), (2.2, 4.2, 4.2), (3.5, 3.5, 3.5)): s.box(tuple(8 - v for v in a), tuple(8 + v for v in a), 'hole', None, False, False)
    s.ring(8, 8, 8, 6.4, 1.2, .5, 'disk2', 'y', n=16); s.ring(8, 8, 8, 8.4, 2.4, .35, 'disk', 'y', n=16); s.ring(8, 8, 8, 11.4, 1, .25, 'glow', 'y', n=16); s.ring(8, 8, 8, 14, .5, .2, 'glow', 'y', n=16)
    for h in (0, 22.5): s.ring(8, 8, 8, 5.7, .5, .5, 'disk', 'z', n=8, half=0) if not h else None
    return s, {}
@item
def fx_shard():
    s = Sculpt(16, 16, tex=64); s.mat('ice', ICE, .6, fn='fit', tex=.3); s.mat('core', CYAN, .7, glow=True, tex=.3)
    for w, a, b, r in ((1.6, 5, 10, 0), (1.6, 5, 10, 45), (1.1, 2.6, 13, 0), (.6, .6, 15.4, 45)): s.box((8 - w, a, 8 - w), (8 + w, b, 8 + w), 'core' if r else 'ice', ((8, 8, 8), 'y', r) if r else None)
    return s, {}
@item
def fx_spike():
    """ice spikes growing out of the ground; y = 8 is the ground"""
    s = Sculpt(16, 16, tex=64); s.mat('ice', ICE, .62, .5); s.mat('deep', DEEPICE, .6, .6)
    for x, z, h, w, rot in ((8, 8, 22, 3, None), (4, 9, 13, 2.2, ('z', 22.5)), (12.4, 7, 14, 2.2, ('z', -22.5)), (8.6, 12, 11, 2, ('x', 22.5)), (7, 4, 11, 2, ('x', -22.5))):
        for k, (a, b) in enumerate(((1, .4), (.72, .66), (.44, .86), (.2, 1))): s.box((x - w * a, 5, z - w * a), (x + w * a, 8 + h * b, z + w * a), 'deep' if k == 0 else 'ice', ((x, 8, z), *rot) if rot else None)
    return s, {}
@item
def fx_magma():
    """chunk of glowing rock thrown up by the hammer"""
    s = Sculpt(16, 16, tex=64); s.mat('stone', BLACKSTONE, .5, .7); s.mat('lava', LAVA, .6, glow=True, tex=.6)
    s.box((3, 3, 3), (13, 13, 13), 'stone'); s.box((2.6, 4.4, 4.4), (13.4, 11, 11.8), 'stone', ((8, 8, 8), 'y', 22.5)); s.box((4.4, 2, 4), (11.6, 14.4, 11), 'stone', ((8, 8, 8), 'z', 22.5))
    s.box((2.85, 6.6, 2.85), (13.15, 7.7, 13.15), 'lava'); s.box((6.2, 2.85, 2.85), (7.2, 13.15, 13.15), 'lava'); s.box((2.85, 2.85, 9), (13.15, 13.15, 9.9), 'lava')
    return s, {}

WEAPONS = 'emberreaper wardenbreaker cinder_fang winterpiercer icebreaker blizzard_staff voidreaper riftblade singularity voidstring trinity'.split()
def off_hand_empty(model):
    """nothing in the off hand: ChickenSMPDungeons (BackWeapons) shows the weapon on the player's back"""
    side = lambda h: dict(type='minecraft:select', property='minecraft:display_context', cases=[dict(when=[f'firstperson_{h}hand', f'thirdperson_{h}hand'], model=dict(type='minecraft:empty'))], fallback=model)
    return dict(type='minecraft:select', property='minecraft:main_hand', cases=[dict(when='left', model=side('right'))], fallback=side('left'))
def write(out, names=None):
    for d in ('models/relic', 'textures/item/relic', 'items/relic'): os.makedirs(f'{out}/chickensmp/{d}', exist_ok=True)
    for n, f in ITEMS.items():
        if names and n not in names: continue
        s, disp = f(); E = s.mesh(); tx = s.texture()
        json.dump(dict(texture_size=[s.tex, s.tex], textures={'0': f'chickensmp:item/relic/{n}', 'particle': f'chickensmp:item/relic/{n}'}, elements=E, display=disp, gui_light='front'), open(f'{out}/chickensmp/models/relic/{n}.json', 'w'), separators=(',', ':'))
        tx.save(f'{out}/chickensmp/textures/item/relic/{n}.png', optimize=True)
        if s.frames > 1: json.dump(dict(animation=dict(frametime=3, interpolate=True)), open(f'{out}/chickensmp/textures/item/relic/{n}.png.mcmeta', 'w'))
        one = dict(type='minecraft:model', model=f'chickensmp:relic/{n}')
        json.dump(dict(model=off_hand_empty(one) if n in WEAPONS else one), open(f'{out}/chickensmp/items/relic/{n}.json', 'w'))
        print(n, len(E), 'cubes')
    m = lambda n: dict(type='minecraft:model', model=f'chickensmp:relic/{n}')
    if not names or 'voidstring' in names: json.dump(dict(model=off_hand_empty(dict(type='minecraft:condition', property='minecraft:using_item', on_false=m('voidstring'), on_true=dict(type='minecraft:range_dispatch', property='minecraft:use_duration', scale=.05,
        entries=[dict(threshold=.65, model=m('voidstring_2')), dict(threshold=.9, model=m('voidstring_3'))], fallback=m('voidstring_1'))))), open(f'{out}/chickensmp/items/relic/voidstring.json', 'w'))
if __name__ == '__main__': write(sys.argv[1], sys.argv[2:])
