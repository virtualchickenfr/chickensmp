"""Final pack of 2026-12-22: live pack (new auction house / orders look from another session) + our menus, Pillars items,
relics, boss atlas.  python3 merge-live.py <live dir> <base dir = pack our menus were built on> <out dir> <relics assets dir>
Rules: menus and icons changed on the live server win; our five icons with the same names move aside: the items the
auction / order configs use point to chickensmp:item/gui/ah_<name>."""
import sys, os, json, shutil, subprocess, filecmp
live, base, out, rel = sys.argv[1:5]; here = os.path.dirname(os.path.abspath(__file__))
if os.path.exists(out): shutil.rmtree(out)
shutil.copytree(live, out)
mine = out + '-mine'
if os.path.exists(mine): shutil.rmtree(mine)
shutil.copytree(base, mine)
subprocess.run([sys.executable, f'{here}/menus/build.py', mine], check=True, stdout=subprocess.DEVNULL)
subprocess.run([sys.executable, f'{here}/pillars/build.py', mine], check=True, stdout=subprocess.DEVNULL)
walk = lambda d: {os.path.relpath(os.path.join(r, f), d) for r, _, fs in os.walk(d) for f in fs}
L, B, M = walk(live), walk(base), walk(mine)
same = lambda a, b, f: f in walk_cache[a] and f in walk_cache[b] and filecmp.cmp(f'{a}/{f}', f'{b}/{f}', False)
walk_cache = {live: L, base: B, mine: M}
changed_live = {f for f in L | B if not same(live, base, f)}; changed_mine = {f for f in M | B if not same(mine, base, f)}
G = 'assets/chickensmp/{}/item/gui/'; FONT = 'assets/minecraft/font/default.json'
kept = []; aside = []
for f in sorted(changed_mine):
    if f == FONT: continue
    if f in changed_live:
        if '/item/gui/' in f: aside.append(f)
        else: kept.append(f); continue
    os.makedirs(os.path.dirname(f'{out}/{f}'), exist_ok=True); shutil.copy(f'{mine}/{f}', f'{out}/{f}')
names = sorted({os.path.basename(f)[:-4] for f in aside if f.endswith('.png')})
for n in names:   # live icon -> ah_<n>
    shutil.copy(f'{live}/' + G.format('textures') + n + '.png', f'{out}/' + G.format('textures') + f'ah_{n}.png')
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"chickensmp:item/gui/ah_{n}"}}, open(f'{out}/' + G.format('models') + f'ah_{n}.json', 'w'))
d = f'{out}/assets/minecraft/items'
for f in sorted(os.listdir(d)):
    t = open(f'{d}/{f}').read(); r = t
    for n in names: r = r.replace(f'chickensmp:item/gui/{n}"', f'chickensmp:item/gui/ah_{n}"')
    if r != t: open(f'{d}/{f}', 'w').write(r); print('item', f, '->', r.strip()[:90])
# font: live + our glyphs (live wins for glyphs it changed itself)
fl, fb, fm = (json.load(open(f'{p}/{FONT}')) for p in (live, base, mine))
key = lambda p: (p.get('type'), p.get('file'), json.dumps(p.get('chars', p.get('advances')), sort_keys=True))
bk = {key(p): p for p in fb['providers']}; lk = {key(p): i for i, p in enumerate(fl['providers'])}
for p in fm['providers']:
    k = key(p)
    if k in bk and bk[k] == p: continue
    if k in lk:
        if fl['providers'][lk[k]] == bk.get(k): fl['providers'][lk[k]] = p; print('glyph changed', p.get('file'), p.get('height'))
        else: print('glyph kept live', p.get('file'))
    else: fl['providers'].append(p)
json.dump(fl, open(f'{out}/{FONT}', 'w'), ensure_ascii=True)
seen = {}
for p in fl['providers']:
    for row in p.get('chars', []):
        for c in row:
            if c in seen and c not in '\0 ' and ord(c) >= 0xE000: print('DUPLICATE GLYPH', hex(ord(c)), seen[c], p.get('file'))
            seen[c] = p.get('file')
shutil.copytree(rel, f'{out}/assets/chickensmp', dirs_exist_ok=True)
os.makedirs(f'{out}/assets/minecraft/atlases', exist_ok=True)
a = f'{out}/assets/minecraft/atlases/items.json'
print('atlas exists' if os.path.exists(a) else 'atlas new'); open(a, 'w').write('{"sources":[{"type":"minecraft:directory","source":"boss","prefix":"boss/"}]}')
shutil.rmtree(mine); print('kept from live', len(kept), [os.path.basename(k) for k in kept]); print('icons moved aside', names); print('files', len(walk(out)))
