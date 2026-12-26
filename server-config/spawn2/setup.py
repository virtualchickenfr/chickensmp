import re
"""setup.py [local] – turns out/setup.json (made by gen.py) into the plugin files for world Spawn2: holograms, NPC commands, region, portals.
local = with example values instead of placeholders, for the studio server"""
import json, sys, os, yaml
loc = 'local' in sys.argv; d = json.load(open('/home/claude/spawn2/out/setup.json')); o = '/home/claude/spawn2/out/setup' + ('-local' if loc else ''); os.makedirs(o, exist_ok=True); W = 'Spawn2'
EX = {'%player_name%': 'Fuzed_d', '%luckperms_meta_npcrank%': '&#1EB8E9&lOWNER &r'}
def ex(l, i):
    if not loc: return l
    for a, b in EX.items(): l = l.replace(a, b)
    if '%crate_keys' in l: l = l[:l.index('%')] + '3'
    if '%economy_lb_' in l: r = re.search(r'_(\d+)_name%', l); r = int(r[1]) if r else 0; l = re.sub(r'[\ueb10-\ueb13]', '', l); return re.sub(r'%economy_lb_\w+?_name%', f'PlayerName{r}', re.sub(r'%economy_lb_\w+?_value%', f'{84 - r * 5}.{r % 10}M', re.sub(r'%economy_lb_\w+?_position%', '4', re.sub(r'%economy_(?!lb_)\w+?%', '12.4M', l))))
    if l.startswith('%chickenboard_'): k, n = l.strip('%').split('_')[1:]; c = {'balance': '00FC00', 'playtime': 'FCE300', 'shards': 'A303F9', 'kills': 'FC0000'}[k]; n = int(n); return '&r' if n == 13 else '&7You &8» &#%s#4 &8┃ &f12.4M' % c if n == 14 else '&f &#%sPlayerName%d &8» &f%d.%dM' % (c, n - 2, 90 - n * 5, n % 10)
    return l
H = {}
for s in d['signs']:
    H['s2_' + s['name']] = dict(type='TEXT', location=dict(world=W, x=s['x'], y=s['y'], z=s['z'], yaw=float(s['yaw']), pitch=0.0), visibility_distance=96, visibility='ALL', persistent=True, scale_x=s['scale'], scale_y=s['scale'], scale_z=s['scale'],
        translation_x=0.0, translation_y=0.0, translation_z=0.0, shadow_radius=0.0, shadow_strength=1.0, block_brightness=15, sky_brightness=15, billboard='fixed', text=[ex(l, i) for i, l in enumerate(s['lines'])], text_shadow=False, see_through=False, text_alignment='center', update_text_interval=s['every'], background='transparent')
y = yaml.safe_dump(H, allow_unicode=True, sort_keys=False, width=4000); y = ''.join('  ' + l + '\n' for l in y.splitlines())
if loc: open(o + '/holograms.yml', 'w').write('version: 2\nholograms:\n' + y)
else:
    live = open(sys.argv[1]).read(); L = yaml.safe_load(live); assert not any(k.startswith('s2_') for k in L['holograms']) or True
    for k in [k for k in L['holograms'] if k.startswith('s2_')]: del L['holograms'][k]
    L['holograms'].update(H); out = yaml.safe_dump(L, allow_unicode=True, sort_keys=False, width=4000); assert yaml.safe_load(out) == L; open(o + '/holograms.yml', 'w').write(out)
# NPCs
SK = {'discord': 'Fuzed_d', 'media': 'claxsin', 'settings': 'tarukino', 'shop': 'shopify', 'daily': 'tigaud', 'ah': 'eryqz', 'orders': 'pker5', 'help': 'help_whiteeyes.png', 'store': 'GlazeMeRq', 'quests': 'CarbonCPVP', 'stocks': 'ChickenSMP_', 'killeffects': '@mirror', 'mirror': '@mirror'}
GL = {'rank_plus': 'aqua', 'rank_core': 'green', 'rank_supreme': 'dark_purple', 'rank_prestige': 'gold'}
C = []
for n in d['npcs']:
    nm = n['name'].replace('rank_', 'rank') + '2'; ty = {'rtp': 'INTERACTION', 'fisherman': 'VILLAGER'}.get(n['like'])
    C.append(f"npc create {nm} --location {n['x']} {n['y']} {n['z']} --world {W}" + (f' --type {ty}' if ty else '')); C.append(f'npc displayname {nm} <empty>'); C.append(f"npc action {nm} ANY_CLICK add player_command {n['cmd']}")
    if n['like'] == 'rtp': C += [f'npc attribute {nm} set width 4.4', f'npc attribute {nm} set height 4.6']; continue
    if ty: C.append(f'npc attribute {nm} set profession fisherman')
    else: C.append(f"npc skin {nm} {SK.get(n['like'], '@mirror')}")
    C += [f"npc rotate {nm} {n['yaw']} 0", f'npc turn_to_player {nm} true', f'npc collidable {nm} false']
    if n['name'] in GL: C.append(f"npc glowing {nm} {GL[n['name']]}")
C.append('fancynpcs save'); json.dump(C, open(o + '/npcs.json', 'w'), indent=0); print(len(H), 'texts', len(d['npcs']), 'npcs', len(C), 'commands')
