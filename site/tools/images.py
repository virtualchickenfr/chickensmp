"""Turns the rendered key art (art/fin/*.png + depth) into the pictures of the website. python3 images.py [names...]"""
import sys, os, cv2, numpy as np
from PIL import Image
sys.path.insert(0, '/home/claude/art'); import post
F = '/home/claude/art/fin/'; O = '/home/claude/mainwt/site/static/img/'
def dep(p): z = np.load(p + '.npy'); return np.where(z <= 0, 1e3, z)
def gl(h, w, c, s=(.34, .55)): y, x = np.mgrid[0:h, 0:w].astype(np.float32); return np.exp(-(((x / w - c[0]) / s[0]) ** 2 + ((y / h - c[1]) / s[1]) ** 2))
def cave(p, col, glow, near, far, c, dark=.6, amt=.55, start=0):
    a = post.load(p + '.png')[..., :3]; z = dep(p); g = gl(*z.shape, c); a = a * (1 - np.clip((z - near + 1) / 11, 0, 1) * (1 - g) * dark)[..., None]; a = post.fog(a, z, near, far, col, amt, 1.2)
    k = np.clip((z - near - 2) / (far - near) * 1.3, 0, 1) * g * .5; return 1 - (1 - a) * (1 - k[..., None] * np.array(glow[::-1], np.float32))
def finish(a): return post.grade(post.bloom(a, .6, .5), 1.14, 1.06, 1.05, .28)
def out(name, a, q=(82, 60)):
    im = Image.fromarray(cv2.cvtColor((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8), cv2.COLOR_BGR2RGB) if a.shape[2] == 3 else cv2.cvtColor((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8), cv2.COLOR_BGRA2RGBA)); save(name, im, q)
def save(name, im, q=(82, 60)):
    for suf, w in ((('', 900),) if name.endswith('-m') else (('', 2200), ('-1400', 1400))):
        i = im if im.width == w else im.resize((w, round(im.height * w / im.width)), Image.LANCZOS); i.save(O + name + suf + '.webp', quality=q[0], method=6); i.save(O + name + suf + '.avif', quality=q[1], speed=5)
    print(name, im.size, {f: os.path.getsize(O + f) // 1024 for f in (name + '.webp', name + '.avif')}, flush=True)
def fgglow(p):  # cut-out figure plus the glow of the weapon as soft light
    a = post.load(p + '.png'); al = a[..., 3:4]; c = a[..., :3]; pre = c * al; h, w = al.shape[:2]; b = np.clip(pre - .55, 0, 1) / .45 * pre; sm = cv2.resize(b, (w // 4, h // 4), interpolation=cv2.INTER_AREA); L = sum(cv2.GaussianBlur(sm, (0, 0), k * w / 4) for k in (.006, .02, .06)) / 3; L = np.clip(cv2.resize(L, (w, h)) * 1.0, 0, 1)
    g = np.clip(post.grade(c, 1.12, 1.06, 1.0, 0), 0, 1); rgb = 1 - (1 - g * al) * (1 - L); A = np.clip(np.maximum(al[..., 0], L.max(-1) * 1.15), 0, 1); return np.dstack([np.clip(rgb / np.maximum(A, 1e-3)[..., None], 0, 1), A])
ICE = dict(col=(.05, .17, .40), glow=(.38, .72, 1)); FIRE = dict(col=(.16, .04, .015), glow=(1, .42, .12)); VOID = dict(col=(.09, .03, .2), glow=(.6, .3, 1))
def camp(p):
    a = post.load(p + '.png')[..., :3]; z = dep(p); k = np.where(z < 900, np.clip((z - 14) / 70, 0, 1) ** .8 * .45, 0)[..., None]; a = a * (1 - k) + np.array((.42, .24, .30), np.float32) * k; return post.grade(post.bloom(a, .6, .7, (.008, .03, .09)), 1.08, 1.1, .95, .3)
def duel(p): a = post.load(p + '.png')[..., :3]; return post.grade(post.bloom(post.fog(a, dep(p), 14, 110, (.80, .88, .97), .88, .8), .86, .35), 1.10, 1.08, 1.0, .12)
J = {'hero-bg': lambda s: finish(cave(F + 'hero-bg' + s, near=14, far=46, c=(.62, .3) if not s else (.5, .3), **ICE)), 'molten': lambda s: finish(cave(F + 'molten' + s, near=18, far=50, c=(.6, .3), **FIRE)), 'void': lambda s: finish(cave(F + 'void' + s, near=18, far=50, c=(.6, .3), **VOID)),
     'camp': lambda s: camp(F + 'camp' + s), 'campw': lambda s: camp(F + 'campw' + s), 'join': lambda s: camp(F + 'join' + s), 'duel': lambda s: duel(F + 'duel' + s), 'hero-fg': lambda s: fgglow(F + 'hero-fg' + s), 'hero-xfg': lambda s: fgglow(F + 'hero-xfg' + s)}
def team():  # portraits of the team
    for w in ('Fuzed_d', 'CarbonCPVP', 'ItzPinguTime'):
        if os.path.exists(F + 't_' + w + '.png'):
            a = post.load(F + 't_' + w + '.png')[..., :3]; a = post.grade(post.bloom(a, .7, .5), 1.1, 1.06, 1.03, .2); im = Image.fromarray(cv2.cvtColor((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8), cv2.COLOR_BGR2RGB)).resize((560, 640), Image.LANCZOS); os.makedirs(O + 'team', exist_ok=True); im.save(O + 'team/' + w + '.webp', quality=84, method=6)
if __name__ == '__main__':
    if len(sys.argv) == 1 or 'team' in sys.argv[1:]: team()
    for n, fn in J.items():
        for s in ('', '-m'):
            if len(sys.argv) > 1 and n not in sys.argv[1:]: continue
            if not os.path.exists(F + n + s + '.png') or ('fg' not in n and not os.path.exists(F + n + s + '.npy')): continue
            if len(sys.argv) == 1 and os.path.exists(O + n + s + '.avif') and os.path.getmtime(O + n + s + '.avif') > os.path.getmtime(F + n + s + '.png'): continue
            a = fn(s); out(('frost' if n == 'hero-bg' and s else n) + s, a)
            if n == 'hero-bg' and not s: out('frost', a)  # Frostfang alone = first giant
            if n == 'hero-bg' and s: out('hero-bg-m', finish(cave(F + 'hero-bgc-m', near=14, far=46, c=(.75, .1), **ICE)))  # closer crop for phones
