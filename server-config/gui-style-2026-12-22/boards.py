import sys;sys.path.insert(0,'/home/claude/live/work')
from rest import *
f='ChickenSMPBoards/config.yml';t=load(f)
i=t.index('\nnpc-animations:') if '\nnpc-animations:' in t else 0
L=t.split('\n');out=[];cur=None
NPC=dict(discord='5865F2',media='FC00E3',settings='00A4FC',shop='00FC00',ah='00A4FC',daily='FCE300',orders='00A4FC',rtp='00A4FC',help='00A4FC',store='00FC00',quests='00A4FC',killeffects='FC0000',eventhost='FCE300',shardy='A303F9')
sec=None;npc=None;old=set()
for l in L:
    m=re.match(r'^([a-z-]+):',l)
    if m: sec=m[1];npc=None
    if sec in('npc-animations','model-npcs'):
        m=re.match(r'^  ([a-z_0-9-]+):\s*$',l)
        if m: npc=m[1]
        c=NPC.get(npc)
        if c and '#' in l:
            if re.match(r"^\s*light-color:",l): l=re.sub(r"&#[0-9A-Fa-f]{6}",'&#'+c,l)
            elif re.match(r"^\s*shine-color:",l): l=re.sub(r"'&#[0-9A-Fa-f]{6}'","'&#FFFFFF'",l)
            else: l=re.sub(r'#[0-9A-Fa-f]{6}','#'+c,l)
            l=l.replace('&#'+c+'&lInformation','&#'+c+'Information')
    out.append(l)
t='\n'.join(out)
print('npcs',re.findall(r'^  ([a-z_0-9-]+):\s*$',t[t.index('npc-animations:'):t.index('animated-guis:')],re.M))
def cut(t,name):
    "removes a top-level section"
    m=re.search(r'(?ms)^'+name+r':.*?(?=^[a-z#])',t);assert m,name
    return t[:m.start()]+t[m.end():]
keep=t
t=recolor_text(t,lambda l:'shine-color' in l)
rar=dict(common='&#AAAAAA',rare=B,epic=P,legendary=Y)
for r,c in rar.items(): t=re.sub(r'(\n    '+r+r': ")&#[0-9A-F]{6}&l'+r.upper(),r'\1'+c+'&l'+r.upper(),t)
# pets and trails: name in the colour of the rarity, capitals like every item title
def trail(m): 
    n=re.sub(r'&#[0-9A-F]{6}|&[0-9a-flr]','',m[2]);return f'{m[1]}{rar[m[4]]}&l{n.upper()}"{m[3]}{m[4]}'
t=re.sub(r'(name: ")((?:&#[0-9A-F]{6}|&[a-f0-9l]|[A-Za-z ])+ Trail)"(,\s*rarity: )(\w+)',trail,t)
def pet(m): 
    n=re.sub(r'&#[0-9A-F]{6}|&[0-9a-flr]','',m[2]);return f'{m[1]}{rar[m[4]]}&l{n.upper()}"{m[3]}{m[4]}'
t=re.sub(r'(rainbow: \{ name: ")[^"]+"',lambda m:m[1]+P+'&lRAINBOW TRAIL"',t)
a=t.index('\npets:');b=t.index('\ntrails:')
t=t[:a]+re.sub(r'(name: ")([^"]+)"(\n\s+rarity: )(\w+)',pet,t[a:b])+t[b:]
t=t.replace('prefix: "&#FC00E3&lPETS &r&7» "','prefix: "'+B+'&lPETS &r&7» &f"').replace('prefix: "'+P+'&lTRAILS &r&7» "','prefix: "'+B+'&lTRAILS &r&7» &f"').replace("prefix: '&#FC00E3&lMYSTERY BOX &r&7» '","prefix: '"+B+"&lMYSTERY BOX &r&7» &f'").replace("prefix: '"+R+"&lKILLSTREAK &r&7» '","prefix: '"+R+"&lKILLSTREAK &r&7» &f'")
t=t.replace('&#FC00E3&l❓ MYSTERY BOX ❓',B+'&lMYSTERY BOX').replace('&7Click to open!','&fClick to open').replace("&f! First one to find it wins!'","&f. The first one to find it wins.'").replace("&7Nobody found the mystery box this time...","&fNobody found the mystery box this time.").replace('won {reward}&f!','won {reward}&f.')
t=t.replace("'"+G+"a Basic Key'","'"+G+"a Basic Key'").replace("'&7a Core Key'","'"+M+"an Elite Key'")
t=t.replace("'"+R+"&l🔥 {streak} &7kill streak'","'&fKillstreak: "+R+"{streak}'").replace('&fis on a '+R+'&l{streak} KILL STREAK&f! &7Bounty','&fis on a '+R+'{streak} killstreak&f. &7Bounty').replace("&fended &c{player}&f''s &c{streak} kill streak&f!'","&fended the "+R+"{streak} killstreak &fof "+R+"{player}&f.'")
t=t.replace("'"+Y+"&l⭐ SERVER GOAL REACHED ⭐'","'"+Y+"&lSERVER GOAL REACHED'").replace("'"+Y+"&lSERVER GOAL REACHED!'","'"+Y+"&lSERVER GOAL REACHED'").replace("{hours} hours&f! Everyone gets a "+M+"Key All&f.","{hours} hours&f. Everyone gets a "+G+"Key All&f.").replace("&fKey all for everyone, thanks for playing!","&fKey all for everyone.").replace(M+'&lKEY ALL',G+'&lKEY ALL').replace("'"+R+"&l✖ LOCKED ✖'","'"+R+"&lLOCKED'").replace('&lserver release&7!',"&lserver release&7.").replace("'"+Y+"&l⭐ SERVER RELEASE ⭐'","'"+Y+"&lSERVER RELEASE'").replace("'"+G+"&l✔ WE ARE LIVE ✔'","'"+G+"&lWE ARE LIVE'").replace("&fWelcome to "+Y+"&lChickenSMP&f!","&fWelcome to "+B+"&lChickenSMP&f.").replace("'"+Y+"&lWE ARE LIVE!'","'"+G+"&lWE ARE LIVE'").replace("'"+Y+"&l⭐ CHICKENSMP IS LIVE ⭐'","'"+G+"&lCHICKENSMP IS LIVE'").replace("everyone gets a "+M+"Key All&f!","everyone gets a "+G+"Key All&f.").replace("'&8Be online for the Key All!'","'&7Be online for the Key All.'").replace("'&8Play together to unlock a Key All for everyone'","'&7Play together to unlock a Key All for everyone'")
# AFK menu in the lore scheme
a=t.index('\nafk-menu:');b=t.index('\n# Model NPCs')
s=t[a:b]
s=s.replace("status-on: '"+G+"ACTIVE'","status-on: '"+G+"Active'").replace("status-off: '&cPAUSED'","status-off: '"+R+"Paused'")
s=s.replace("      - '&fYou have "+P+"%economy_shards% shards'\n      - ''\n      - '"+P+"Ways to earn'\n","      - '"+P+"Information'\n      - '&fYou have "+P+"%economy_shards% shards&f.'\n").replace(P+'▪ &f','&f').replace("      - '&8  (same player once every {kill-cooldown})'\n","      - '&7Same player once every {kill-cooldown}'\n")
s=s.replace("      - '&fStand in the","      - '"+P+"Information'\n      - '&fStand in the").replace("      - '&fSpend your shards","      - '"+P+"Information'\n      - '&fSpend your shards").replace("      - '&fStatus: {status}'","      - '"+P+"▶ &fStatus: {status}'")
s=s.replace("'"+P+"&lHOW IT WORKS'","'"+B+"&lHOW IT WORKS'").replace("      - '&7Information'\n      - ''\n      - '"+P+"1. &f","      - '&7Help'\n      - ''\n      - '"+B+"Information'\n      - '&f").replace("'"+P+"2. &f","'&f").replace("'"+P+"3. &f","'&f").replace("      - ''\n      - '&7The action bar shows the time'\n      - '&7until your next shard.'","      - '&fThe action bar shows the'\n      - '&ftime until your next shard.'").replace('to teleport','to Teleport').replace('to open the shop','to Open')
t=t[:a]+s+t[b:]
a=t.index('\nplayer-settings:');t=t[:a]+t[a:].replace(P,B)
# no title animations and no animated fish behind the fishing menu: every menu opens calm
t=re.sub(r'(?m)^(animated-guis:)\n(?:.*\n)*?(?=\n# Effects for)',r'\1 {} # off since 2026-12-22: calm menus, no title refresh\n',t)
t=re.sub(r'(?m)^(slot-models:)\n(?:  .*\n)+',r'\1 {} # off since 2026-12-22 (fish lanes behind the fishing menu)\n',t)
t=t.replace("    EA18: '#00FC00' # basic","    EA18: '#00FC00' # basic")
t=re.sub(r"(EA1A: ')#[0-9A-F]{6}",r'\1#00FC99',t)
save(f,t)
