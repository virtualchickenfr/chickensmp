"""Writes the panel.mjs ops that make Spawn2 the spawn (on.json) and undo it (off.json).
Only run on.json after the owner said so. Everything except /spawn becomes active at the next restart."""
import json, re, sys
P = '/plugins/'
def block(head, old, new):
    """replace the coordinates in a yaml block; old/new = list of 'key: value' lines in order"""
    return head, old, new
E = [  # file, old lines, new lines (both without regex)
 ('ChickenSMPSpawn/data.yml', ['  world: Spawn1', '  x: -173.5', '  y: -51.0', '  z: 423.5', '  yaw: 90.0', '  pitch: 0.0'], ['  world: Spawn2', '  x: 0.5', '  y: 65.0', '  z: 14.5', '  yaw: 0.0', '  pitch: 0.0']),
 ('ChickenSMPChickenRun/config.yml', ['  world: Spawn1', '  x: -170.22', '  y: -51.0', '  z: 423.47'], ['  world: Spawn2', '  x: 0.5', '  y: 65.0', '  z: 14.5']),
 ('ChickenSMPChickenRun/config.yml', ['  arena-radius: 28.0'], ['  arena-radius: 22.0']),
 ('ChickenSMPMiniGames/config.yml', ['  world: Spawn1', '  x: -170.22', '  y: -51.0', '  z: 423.47', '  radius: 28'], ['  world: Spawn2', '  x: 0.5', '  y: 65.0', '  z: 14.5', '  radius: 22']),
 ('ChickenSMPStatues/config.yml', ['  world: Spawn1', '  x: -144.0', '  y: -52.0', '  z: 431.5', '  yaw: 180.0'], ['  world: Spawn2', '  x: -19.5', '  y: 65.0', '  z: 14.5', '  yaw: -90.0']),
 ('ChickenSMPStocks/config.yml', ['  world: Spawn1', '  x: -171.54', '  y: -51.0', '  z: 434.21'], ['  world: Spawn2', '  x: 70.5', '  y: 66.0', '  z: 18.5']),
 ('ChickenSMPBoards/config.yml', ['  location: Spawn1,-189.50,-46.80,445.50'], ['  location: Spawn2,20.50,69.80,14.50']),
 ('ChickenSMPDuels/config.yml', ['spawn: {world: Spawn1, x: -187.5, y: -52.0, z: 425.5}'], ['spawn: {world: Spawn2, x: 0.5, y: 65.0, z: 14.5}']),
 ('ChickenSMPEvents/config.yml', ['fallback-worlds: [Spawn1, world]'], ['fallback-worlds: [Spawn2, Spawn1, world]']),
 ('ChickenSMPCPvP/config.yml', ['no-warmup-worlds: [Spawn1, afk]'], ['no-warmup-worlds: [Spawn2, Spawn1, afk]']),
 ('ChickenSMPBoss/config.yml', ['  ignore-protection: [Spawn1]'], ['  ignore-protection: [Spawn1, Spawn2]']),
]
TOUR = '''
# spawn2 begin
cutscene:
  join:
    center:
      world: Spawn2
      x: 0.5
      y: 65
      z: 14.5
    stops:
    - {name: "RANKS", text: "Plus, Titan, Mythic & Immortal perks", x: -14.5, y: 65, z: 31.5}
    - {name: "MARKET", text: "Shop, auction house, orders and stocks", x: 55.5, y: 65, z: 14.5}
    - {name: "RANDOM TELEPORT", text: "Jump into the wild and start your base", x: 0.5, y: 68, z: 62.5}
    - {name: "CRATES", text: "Open crates with your keys", x: 58.5, y: 68, z: 60.5}
    - {name: "FISHING", text: "Catch fish and sell them", x: -38.5, y: 65, z: 52.5}
    - {name: "DUNGEONS & EVENTS", text: "Two portals north of the square", x: 0.5, y: 65, z: -43.5}
end-lock:
  send-to-world: Spawn2
# spawn2 end
'''
def esc(l): return '\r?\n'.join(re.escape(x).replace('\\-', '-').replace('\\ ', ' ').replace('\\:', ':').replace('\\,', ',') for x in l)
def rep(f, a, b): return {'replace': P + f, 'from': esc(a) + r'(?=\s*$)', 'to': '\n'.join(b), 'flags': 'm'}
dungeon_on = {'replace': P + 'ChickenSMPDungeons/config.yml', 'from': r'^spawn-portal:\n(?:[ #].*\n)+', 'flags': 'm', 'to': 'spawn-portal:\n  # Spawn2: Multiverse-Portals opens the hall, this is only the way back\n  enabled: false\n  world: Spawn2\n  arrival: [-25.5, 65.0, -37.5, 0.0]\n'}
files = sorted({e[0] for e in E} | {'ChickenSMPAC-plus/config.yml', 'ChickenSMPDungeons/config.yml'})
BAK = 'vor-spawn2'
def name(f): return f.split('/')[-1] + '.bak-' + BAK
on = [{'cmd': 'list'}, {'wait': 1}]
on += [{'copy': {'path': P + f, 'to': name(f)}} for f in files]
on += [rep(*e) for e in E] + [dungeon_on]
on += [{'replace': P + 'ChickenSMPAC-plus/config.yml', 'from': r'\s*$(?![\s\S])', 'to': '\n' + TOUR, 'flags': ''}]
# New Year: no clock at the new spawn (owner, 30 Dec), only the fireworks move
NY = P + 'ChickenSMPNewYear/config.yml'
on += [{'copy': {'path': NY, 'to': 'config.yml.bak-' + BAK}}, {'replace': NY, 'from': r'  enabled: true\n  world: "Spawn1"\n  x: -212\.5\n  y: -51\.0\n  z: 419\.5\n  yaw: -90\.0', 'to': '  enabled: false\n  world: "Spawn2"\n  x: 0.5\n  y: 65.0\n  z: 44.5\n  yaw: 180.0', 'flags': ''}, {'cmd': 'newyear reload'}]
off_ny = [{'replace': NY, 'from': r'  enabled: false\n  world: "Spawn2"\n  x: 0\.5\n  y: 65\.0\n  z: 44\.5\n  yaw: 180\.0', 'to': '  enabled: true\n  world: "Spawn1"\n  x: -212.5\n  y: -51.0\n  z: 419.5\n  yaw: -90.0', 'flags': ''}, {'cmd': 'newyear reload'}]
on += [{'cmd': 'spawn reload'}, {'wait': 2}] + [{'read': P + f, 'grep': 'spawn1|spawn2'} for f in files]
off = off_ny + [rep(f, b, a) for f, a, b in E]
off += [{'replace': P + 'ChickenSMPAC-plus/config.yml', 'from': r'\n*# spawn2 begin[\s\S]*# spawn2 end\n?', 'to': '\n', 'flags': ''}]
off += [{'replace': P + 'ChickenSMPDungeons/config.yml', 'from': dungeon_on['from'], 'flags': 'm', 'to': '@DUNGEON_OLD@'}]
off += [{'cmd': 'spawn reload'}, {'wait': 2}] + [{'read': P + f, 'grep': 'spawn1|spawn2'} for f in files]
if __name__ == '__main__':
    old = re.search(r'^spawn-portal:\n(?:[ #].*\n)+', open(sys.argv[1]).read(), re.M)[0]
    for o in off:
        if o.get('to') == '@DUNGEON_OLD@': o['to'] = old
    json.dump(on, open('on.json', 'w'), indent=1); json.dump(off, open('off.json', 'w'), indent=1); print(len(on), len(off)); print(old)
