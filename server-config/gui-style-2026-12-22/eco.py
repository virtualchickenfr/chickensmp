import sys;sys.path.insert(0,'/home/claude/live/work')
from rest import *
E='EconomyCore/economy/'
def sub(f,*rp,**k):
    t=load(f)
    for a,b in rp:
        if a not in t: print('!! missing',f,a[:60]);continue
        t=t.replace(a,b)
    save(f,t);return t
def title(f,glyph,text=None,key='title'):
    t=open(NW+f).read();v=f'&f\\uEAF0\\u{glyph}'+(f'\\uF808\\uF806\\uF804\\uF801&8{text}' if text else '')
    n=re.subn(r'(?m)^(\s*'+key+r':\s*).*$',lambda m:m[1]+'"'+v+'"',t,count=1);assert n[1]==1,f;save(f,n[0])
# one glyph = one ready-made screen; screens with a changing title get the text from here (gray small caps on the light bar)
title('Auction/gui/wipe_confirm.yml','EA06',sc('Confirm Wipe')+' %player%')
title(E+'worth/gui/mainmenu.yml','EA48',sc('Worth')+' %page%/%maxpage%')
title(E+'leaderboard/gui/leaderboard.yml','EA37','%type%')
title(E+'homes/gui/delete.yml','EC03',sc('Delete Home')+' %number%','TITLE')
title(E+'homes/gui/mainmenu.yml','EC02',key='TITLE');title(E+'kits/gui/main.yml','EC01',key='TITLE');title(E+'bounty/gui/mainmenu.yml','EC04');title(E+'bounty/gui/confirm.yml','EC05',key='TITLE')
title(E+'stats/gui/mainmenu.yml','EC06');title(E+'pay/gui/confirm.yml','EC07',key='TITLE');title(E+'menus/rules.yml','EC08');title(E+'sellmulti/gui/overview.yml','EC09',key='TITLE')
t=open(NW+'CoinFlip/config.yml').read()
for g,x in (('\uEA13',sc('Flip for')+' {amount}'),('\uEA17',sc('Flipping for')+' {amount}')):
    t,n=re.subn('(title: ")&f\uEAF0'+g+'[^"]*"',lambda m:m[1]+'&f\\uEAF0\\u%04X'%ord(g)+'\\uF808\\uF806\\uF804\\uF801&8'+x+'"',t);assert n==1,n
save('CoinFlip/config.yml',t)
# --- reminders
t=recolor_text(load(E+'announcement/reminder.yml'))
def block(t,name,c):
    m=re.search(r'(?ms)^  '+name+r':\n.*?(?=^  [a-z]+:|\Z)',t);b=m[0]
    b=re.sub(r'&#(?!5865F2)[0-9A-F]{6}',c,b);return t[:m.start()]+b+t[m.end():]
# Bedrock is back on (2026-12-22 evening): cfg.json has the reminder again
# t=re.sub(r'(?ms)^  bedrock:\n.*?(?=^  [a-z]+:|\Z)','',t) # Bedrock is off since 2026-12-21
t=t.replace('&#FFC31C',Y)
for n,c in dict(app=B,website=B,daily=Y,tickets=B,keyall=G,referral=M,quests=B).items():
    if re.search(r'(?m)^  '+n+':',t): t=block(t,n,c)
t=re.sub(r"https://github\.com/[^']*ChickenSMP\.apk",'https://store.chickensmp.net/ChickenSMP.apk',t)
i=t.index('\nreminders:');t=t[:i]+re.sub(r'(?m)^(      - ".*)$',lambda m:re.sub(r'!(?=["<]|$| )','.',m[1]).replace('&f.','&f.') if 'click:' not in m[1] else m[1],t[i:])
save(E+'announcement/reminder.yml',t)
# --- menus
def caps(t): return re.sub(r'(&nCLICK&r &#[0-9A-F]{6}to )([a-z])',lambda m:m[1]+m[2].upper(),t).replace('to Get the link','to Get the Link')
t=load(E+'menus/guide.yml')
t=re.sub(r'(?m)^  glass\d+:\n(?:    .*\n)+(?:\n)?','',t)
t=caps(t.replace('&#1EB8E9',B)).replace('&#AAAAAAfor help','&#AAAAAAto View');t=t.replace(O,B).replace('glass frame','own screen (glyph EC00)')
save(E+'menus/guide.yml',t);title(E+'menus/guide.yml','EC00')
for f in ('discord','media','store','ranks','rankplus','rankelite','ranksupreme','rankprestige','rules'):
    src=open(NW+E+f'menus/{f}.yml').read();save(E+f'menus/{f}.yml',caps(src))
t=load(E+'kits/kits/starter.yml');i=t.index('\npermission:');save(E+'kits/kits/starter.yml',t[:i].replace('&#3DDC84',G)+t[i:])
# --- worth.yml: the same block twice, the second entry was already the one in use
t=load(E+'worth/worth.yml').split('\n')
for k in ('PALE_OAK_WOOD','STRIPPED_PALE_OAK_WOOD'):
    ix=[i for i,l in enumerate(t) if re.match(r'\s+'+k+r':',l)]
    print(k,[t[i].strip() for i in ix])
    if len(ix)==2 and t[ix[0]].split(':')[1]==t[ix[1]].split(':')[1]: del t[ix[0]]
save(E+'worth/worth.yml','\n'.join(t))
# --- shop: prices above three times the sell value (highest sell multiplier), shard shop one row bigger
t=load(E+'shop/shop.yml')
for k,p in dict(REDSTONE=160,TARGET=820,REPEATER=400,PISTON=280,COMPARATOR=200,**{'SLIME-BLOCK':190},OBSERVER=380,HOPPER=190).items():
    t,n=re.subn(r'(?m)(^  '+k+r'-ITEM:\n(?:    .*\n)*?    PRICE-PER-UNIT: )([0-9.]+)',lambda m:m[1]+f'{p}.0',t,count=1);assert n==1,k
i=t.index('\nSHARD-MENU:');s=t[i:]
s=re.sub(r'BACK-BUTTON-SLOT: 27','BACK-BUTTON-SLOT: 36',s,count=1);s=re.sub(r'(?m)^  SIZE: 36','  SIZE: 45',s,count=1)
save(E+'shop/shop.yml',t[:i]+s)
t=load('Crates/crates/plust.yml');save('Crates/crates/plust.yml',t.replace("'&8plust'","'&8"+sc('plust')+"'"))
