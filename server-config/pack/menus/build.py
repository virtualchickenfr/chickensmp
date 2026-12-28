"""ChickenSMP menu textures: one calm frame for every chest menu (EconomyCore palette).
Dark all over (2026-12-22, owner: "remove the white stuff at the top and bottom"): light title text, thin accent line below it,
only the slots a menu uses. Titles the server sends in dark gray are made light by ChickenSMPGuiClean (light-titles), the
client's own "Inventory" label is emptied in every language file (it would be dark on dark).
Run: python3 build.py <unpacked pack dir>"""
from gk import *
from PIL import ImageDraw
import sys,json,os,re
BLUE,GREEN,RED,YELLOW,MINT,PURPLE,ORANGE='00A4FC','00FC00','FC0000','FCE300','00FC99','A303F9','F97603'
PINK,END='FC00E3','CC99FF'
S=dict(edge='0D0F13',body='2B303A',body2='20242C',bodyhi='343A46',band='232832',bandhi='3B4250',slot='16191F',slo='0C0E12',shi='3B414D')
TITLE=(226,230,237,255);LABEL=(170,178,191,255)
def soft(c): # palette colour, a little calmer for thin lines and frames
    return mix(rgb(c),rgb(S['slot']),.18)
def R(s):
    out=[]
    for p in str(s).replace(' ','').split(','):
        if not p: continue
        if '-' in p: a,b=map(int,p.split('-'));out+=range(a,b+1)
        else: out.append(int(p))
    return out
def slotbox(d,x,y,c=None,key=None):
    d.rectangle((x,y,x+17,y+17),fill=rgb(S['slot']))
    d.line((x,y,x+17,y),fill=rgb(S['slo']));d.line((x,y,x,y+17),fill=rgb(S['slo']))
    d.line((x,y+17,x+17,y+17),fill=rgb(S['shi']));d.line((x+17,y,x+17,y+17),fill=rgb(S['shi']))
    if key: d.rectangle((x,y,x+17,y+17),outline=soft(key))
    elif c: d.line((x,y+17,x+17,y+17),fill=soft(c))
def frame(H,W=176,inv=True,accent=BLUE,invy=None,slots=None):
    im=Image.new('RGBA',(W,H),(0,0,0,0));d=ImageDraw.Draw(im)
    d.rounded_rectangle((0,0,W-1,H-1),3,fill=rgb(S['edge']))
    d.rounded_rectangle((1,1,W-2,H-2),2,fill=rgb(S['body']))
    d.line((3,H-2,W-4,H-2),fill=rgb(S['body2']))
    # title bar
    d.rectangle((1,2,W-2,13),fill=rgb(S['band']));d.line((3,1,W-4,1),fill=rgb(S['bandhi']))
    d.line((1,14,W-2,14),fill=soft(accent));d.line((1,15,W-2,15),fill=rgb(S['edge']));d.line((1,16,W-2,16),fill=rgb(S['bodyhi']))
    if inv:
        y=invy if invy is not None else H-94
        d.line((7,y+3,W-8,y+3),fill=rgb(S['edge']));d.line((7,y+4,W-8,y+4),fill=rgb(S['bodyhi'])) # quiet divider
        for r in range(3):
            for c in range(9): slotbox(d,7+18*c,(slots or y+10)+18*r)
        for c in range(9): slotbox(d,7+18*c,(slots or y+10)+58)
    return im
def menu(rows,title,slots,accent=BLUE,key=None,line=None,labels=(),art=None):
    H=114+18*rows;im=frame(H,accent=accent);d=ImageDraw.Draw(im)
    if title: text(im,8,6,sc(title),TITLE)
    for k in R(slots): slotbox(d,7+18*(k%9),17+18*(k//9))
    for k,c in (line or {}).items(): slotbox(d,7+18*(k%9),17+18*(k//9),c)
    for k,c in (key or {}).items(): slotbox(d,7+18*(k%9),17+18*(k//9),key=c)
    if art: art(im,d)
    for x,y,t,c,al in labels:
        t=sc(t);w=tw(t);text(im,x-(w//2 if al=='c' else w if al=='r' else 0),y,t,c or LABEL)
    out=Image.new('RGBA',(176,H+16),(0,0,0,0));out.alpha_composite(im,(0,16));return out
def cx(slot): return 7+18*(slot%9)+9
def sy(row): return 17+18*row
GRID=lambda n:f'0-{n}'
M={}
def add(n,*a,**k): M[n]=menu(*a,**k)
# --- auction house
add('mainmenu',6,'Auction House','0-45,47-51,53')
add('my_items',5,'Your Listings','0-36,39-41,44')
add('transactions',5,'Transactions','0-36,39-41,44')
add('purchase_confirm',3,'Confirm Purchase','11,13,15',GREEN)
add('sell_confirm',3,'Confirm Listing','11,13,15',GREEN)
add('admin_remove',3,'Admin Remove','10,12,14,16',RED)
add('wipe_confirm',3,None,'11,13,15',RED)
# --- shop
add('shop_main',3,'Shop','11-15')
add('shop_purchase',3,'Purchase','9-11,13,15-17,21,23',GREEN)
add('shop_blocks',6,'Blocks','11-15,20-24,29-33,38-42,45')
add('shop_redstone',5,'Redstone','11-15,20-24,29-33,36')
add('shop_gear',6,'Gear','11-15,20-24,29-33,38-42,45')
add('shop_brewing',4,'Brewing','11-15,20-24,27')
add('shop_shard',5,'Shard Shop','11-15,20-24,29-33,36',PURPLE)
# --- coinflip
add('cf_main',6,'Coinflip','0-35,45-53')
add('cf_create',6,'Create Flip','10-16,19-21,23-25,28,29,33,34,38,40,42,45,49',key={13:GREEN})
add('cf_confirm',3,None,'10-12,14-16',GREEN,key={13:MINT})
add('cf_live',6,'Live Flips','0-44,49')
add('cf_history',6,'Your Flips','0-44,49')
add('cf_flip',6,None,'1,4,7,13,18-26,31,49',key={22:YELLOW})
add('cf_top',6,'Leaderboards','4,12,14,28-34,45,47-51',YELLOW)
# --- crates
for n,t,c in (('basic','Basic Crate',GREEN),('plus','Plus Crate',BLUE),('core','Elite Crate',MINT),('supreme','Supreme Crate',YELLOW),('crimson','Crimson Crate',RED),('cherry','Cherry Crate',PINK)):
    add('crate_'+n,3,t,'',c,line={k:c for k in range(10,17)},labels=((88,56,'Pick one reward',None,'c'),))
add('crate_confirm',3,'Claim Reward','11,15',GREEN,key={13:GREEN})
# --- random teleport
def cube(im,x,y,top,side,tint=None):
    a=Image.open(V+f'textures/block/{top}.png').convert('RGBA').crop((0,0,16,16));b=Image.open(V+f'textures/block/{side}.png').convert('RGBA').crop((0,0,16,16))
    ov=Image.open(V+'textures/block/grass_block_side_overlay.png').convert('RGBA') if top=='grass_block_top' else None
    def sh(p,f,t=None):
        r,g,bb,al=p
        if t: r,g,bb=r*t[0]//255,g*t[1]//255,bb*t[2]//255
        return (int(r*f),int(g*f),int(bb*f),255)
    for u in range(16):
        for v in range(16):
            px=x+16+u-v
            for k in (0,1): 
                if 0<=px+k-1<im.width: im.putpixel((px+k-1,y+(u+v)//2),sh(a.getpixel((u,v)),1,tint))
    for u in range(16):
        for v in range(16):
            p=b.getpixel((u,v));t=None
            if ov and ov.getpixel((u,v))[3]>0: p=ov.getpixel((u,v));t=tint
            im.putpixel((x+u,y+8+u//2+v),sh(p,.78,t))
            p=b.getpixel((u,v));t=None
            if ov and ov.getpixel((u,v))[3]>0: p=ov.getpixel((u,v));t=tint
            im.putpixel((x+16+u,y+8+(15-u)//2+v),sh(p,.6,t))
def rtp(im,d):
    for i,(t,c,top,side,tint) in enumerate((('World',GREEN,'grass_block_top','grass_block_side',(124,189,107)),('Nether',RED,'netherrack','netherrack',None),('The End',END,'end_stone','end_stone',None))):
        x=7+54*i;y=17
        d.rectangle((x,y,x+53,y+53),fill=rgb(S['slot']));d.rectangle((x,y,x+53,y+53),outline=rgb(S['shi']));d.line((x,y,x+53,y),fill=rgb(S['slo']));d.line((x,y,x,y+53),fill=rgb(S['slo']))
        d.line((x+1,y+52,x+52,y+52),fill=soft(c))
        cube(im,x+11,y+5,top,side,tint)
        s=sc(t);text(im,x+27-tw(s)//2,y+42,s,LABEL)
add('rtp_selector',3,'Random Teleport','',art=rtp)
add('rtp_queue',3,'RTP Queue','10,12-14,16')
add('tpa',3,'Teleport Request','10,12-14,16')
add('tpahere',3,'Teleport Here','10,12-14,16')
# --- cookie clicker
add('cc_main',5,'Cookie Clicker','4,20-21,23-24,31,40,44',key={13:YELLOW,22:YELLOW})
add('cc_buildings',6,'Buildings','10-16,19-25,28-34,45,49,53')
add('cc_upgrades',6,'Upgrades','4,19-25,28-34,37-43,45,48,50,53')
add('cc_sell',4,'Sell Cookies','4,19,21,23,25,27,35',GREEN)
add('cc_prestige',3,'Prestige','12,14,18,26',key={13:BLUE})
add('cc_top',6,'Top Bakers','4,12,14,28-34,45,47,48,50,51,53',YELLOW)
# --- leaderboard
add('lb_list',6,None,'0-45,48-50,53',YELLOW)
add('lb_category',3,'Leaderboards','11-15',YELLOW)
# --- orders
add('or_main',6,'Orders','0-45,47-51,53')
add('or_my_orders',4,'My Orders','0-27,31,35')
add('or_new_order',3,'New Order','10,12-14,16')
add('or_confirm_cancel',3,'Cancel Order','11,13,15',RED)
add('or_confirm_deliver',3,'Confirm Delivery','11,13,15',GREEN)
add('or_edit_order',3,'Edit Order','10,13,15,18')
add('or_admin_remove',3,'Admin Remove','10,12,14,16',RED)
add('or_collect_items',6,'Collect Items','0-45,52,53')
add('or_item_selector',6,'Select Item','0-45,48-50,53')
# --- fishing
add('td_main',5,'Fishing','4,19-25,40')
add('td_sell',6,'Sell Fish','0-45,47,49,51,53',GREEN)
add('td_shop',6,'Rod Shop','10-16,19-25,28-34,45,49,53')
add('td_dex',6,'Fishdex','0-45,47,49,51,53')
add('td_top',6,'Top Fishers','4,12,14,28-34,45,47,48,50,51,53',YELLOW)
# --- settings, worth, tags
add('settings',5,'Settings','10-17,19-26,28-34,37-39')
add('worth',6,None,'0-45,48-50,53',GREEN)
add('tags',5,'Tags','0-36,39-41,44');M['tags_0']=M['tags']
# --- single item menus
for n,t,c in (('discord_0','Discord','5865F2'),('media_0','Media Rank',PINK),('store_0','Store',GREEN)): add(n,3,t,'',c,key={13:c})
add('afk_0',3,'AFK Zone','11,15,22',PURPLE,key={13:PURPLE})
# --- ranks
RK=(('plus','Plus Rank',BLUE),('elite','Titan Rank',GREEN),('supreme','Mythic Rank',PURPLE),('prestige','Immortal Rank',ORANGE))
add('ranks',3,'Ranks','',key={10:BLUE,12:GREEN,14:PURPLE,16:ORANGE})
for n,t,c in RK: add('rank_'+n,3,t,'',c,key={13:c})
# --- daily
add('daily',3,'Daily Rewards','4,10-16,26',YELLOW)
add('streak',6,'Daily Streak','4,10-16,19-25,28-34,37-43,45,49',YELLOW)
for w in range(1,5):
    days=range(1+7*(w-1),8+7*(w-1))
    add(f'streak_w{w}',6,f'Daily Streak - Week {w}','4,10,12,14,16,28-33,45,49',YELLOW,key={10+2*(w-1):BLUE,34:YELLOW},
        labels=[(cx(28+i),91,str(n),None,'c') for i,n in enumerate(days)]+[(28,112,'Best',None,'l')])
# --- quests, profile, pets, trails, lottery
add('quests',6,'Quests','4,10,13,19,21-23,37,39-41,49',labels=((167,40,'Hourly',None,'r'),(167,58,'Daily',None,'r'),(167,94,'Weekly',None,'r')))
add('profile',6,'Profile','20,22,24,28-34,49',key={13:MINT})
add('pets',6,'Pets','10,11,13-16,28,29,33,34,47,49,51',labels=((43,55,'Common',None,'c'),(115,55,'Rare',None,'c'),(43,91,'Epic',None,'c'),(133,91,'Legendary',None,'c')))
add('trails',5,'Trails','10-16,20-24,31,40')
add('lottery',5,'Lottery','11,13,15,20,22,24,31',YELLOW)
# --- stocks
add('stocks_market',6,'Stock Market','0,4,8,10-16,19-25,28-34,37-43,45,48,50,53')
add('stocks_stock',6,'Trade','2,4,6,9-35,37-43,45,47,51,53')
add('stocks_list',6,'Investors','4,10-16,19-25,45,53',YELLOW)
# --- menus that had no texture before
add('guide',5,'Guide','10-16,19-25,28-34,40',key={4:BLUE})
add('kits',3,'Kits','9,11,13,15,17,19,21,23,25')
add('homes',6,'Your Homes','10-16,19-25,28-34,37-43')
add('home_delete',3,None,'10,13,16',RED)
add('bounties',6,'Bounties','0-45,48-50,53',RED)
add('bounty_confirm',3,'Confirm Bounty','11,13,15',RED)
add('stats',3,'Stats','11-15',YELLOW)
add('pay_confirm',3,'Confirm Payment','11,13,15',GREEN)
add('rules',3,'Rules','11,15')
add('sellmulti',3,'Sell Multiplier','9-17',GREEN)
# --- dungeons
def dl(*a): return [(cx(k),24,t,None,'c') for k,t in a]
add('dg_main',3,'Dungeons','18,20,22,26',key={10:ORANGE,13:BLUE,16:PURPLE},labels=dl((10,'Hollow'),(13,'Frost'),(16,'Void')))
for n,t,c in (('diff_hollow','The Hollow Depths',ORANGE),('diff_frost','Frostfang Caverns',BLUE),('diff_void','The Void Rift',PURPLE)):
    add('dg_'+n,3,t,'18,26',c,key={9:BLUE,11:GREEN,13:YELLOW,16:RED},labels=dl((9,'Easy'),(11,'Normal'),(13,'Hard'),(16,'Nightmare')))
add('dg_loot',3,'Dungeon Loot','0-26',YELLOW);add('dg_secret',3,'Secret Loot','0-26',PURPLE)
# --- events: every button has its name next to it, options are shown side by side (item models gui/none + gui/sel_* on top)
NAME=(222,227,235,255);DIM=(122,131,146,255)
def panel(d,slot,w,c=None):
    x,y=7+18*(slot%9),17+18*(slot//9)
    d.rectangle((x,y,x+18*w-1,y+17),fill=rgb(S['slot']));d.line((x,y,x+18*w-1,y),fill=rgb(S['slo']));d.line((x,y,x,y+17),fill=rgb(S['slo']))
    d.line((x,y+17,x+18*w-1,y+17),fill=rgb(S['shi']));d.line((x+18*w-1,y,x+18*w-1,y+17),fill=rgb(S['shi']))
    if c: d.line((x,y,x,y+17),fill=soft(c));d.line((x+1,y,x+1,y+17),fill=soft(c))
    return x,y
def lines(im,x,y,t,col=NAME,center=0):
    L=t.split('/')
    for i,l in enumerate(L):
        text(im,x+(center-tw(l))//2 if center else x,y+(5 if len(L)==1 else 1+8*i),l,col)
def cards(*cs):
    def art(im,d):
        for slot,name,c in cs:
            x,y=panel(d,slot,4,c);lines(im,x+22,y,name)
    return art
def form(*rows,start=None):
    def art(im,d):
        for r,row in enumerate(rows):
            for lab,slot,opts in row:
                lines(im,8+18*(slot%9),17+18*(slot//9),lab,LABEL)
                for o,t,w in opts:
                    x,y=panel(d,o,w);lines(im,x,y,t,NAME,18*w)
        if start:
            x,y=7+18*(start%9),17+18*(start//9);d.rectangle((x,y,x+89,y+17),fill=mix(rgb(GREEN),rgb('101318'),.62),outline=soft(GREEN));lines(im,x,y,'Start Event',(255,255,255,255),90)
    return art
def seq(a,ts,w): return [(a+i*w,t,w) for i,t in enumerate(ts)]
def also(f,g):
    def art(im,d): f(im,d);g(im,d)
    return art
def words(*ws):
    def art(im,d):
        for slot,t in ws: lines(im,8+18*(slot%9)+(1 if slot>43 else 0),17+18*(slot//9),t,LABEL)
    return art
add('ev_host',6,None,'45,49,53',art=also(cards((0,'Team/Fight',RED),(5,'Free/For All',RED),(9,'Spleef',BLUE),(14,'Sumo',BLUE),(18,'TNT Run',BLUE),(23,'Parkour/Race',BLUE),(27,'Mace/Roulette',BLUE),(32,'Pillars of/Fortune',BLUE),(36,'Murder/Mystery',BLUE)),words((46,'Lobby'),(50,'Manage'))))
add('ev_kit',6,None,'45,53',YELLOW,art=cards(*[(9*(i//2)+5*(i%2),t,YELLOW) for i,t in enumerate(('Sword','Axe','UHC','Crystal','SMP','Pot','Netherite/OP','Mace','Spear/Mace'))]))
def setup(name,first,pr):
    rows=list(first);r=len(rows);
    for lab,opts,w in (('Join time',('30 sec','1 min','2 min'),2),('Max/players',('∞','8','16','24','32','50'),1)): rows.append([(lab,9*r,seq(9*r+3,opts,w))]);r+=1
    rows.append([(l,9*r+a,seq(9*r+b,o,w)) for l,a,b,o,w in pr]);r+=1
    add(name,r+1,None,f'{9*r},{9*r+8}',GREEN,art=form(*rows,start=9*r+2))
MAP=[('Map',0,seq(3,('Vanilla','Arena'),3))];SZ=lambda r,o=('Small','Medium','Large'):[('Size' if o[0]=='Small' else 'Length',9*r,seq(9*r+3,o,2))]
PRIZE=[('Prize',0,3,('On','Off'),3)]
setup('ev_teams',[MAP,SZ(1)],[('Teams',0,2,('2','3','4'),1),('Prize',5,7,('On','Off'),1)])
setup('ev_ffa',[MAP,SZ(1)],PRIZE)
setup('ev_mini',[SZ(0)],PRIZE)
setup('ev_course',[SZ(0,('Short','Medium','Long'))],PRIZE)
add('ev_open',5,None,'36,40,44',art=cards((0,'Start Now',GREEN),(5,'+30/Seconds',YELLOW),(9,'Joining',BLUE),(14,'Announce',BLUE),(18,'Spectate',BLUE),(23,'Players',MINT),(32,'Cancel/Event',RED)))
add('ev_run',5,None,'36,40,44',art=cards((0,'Pause',BLUE),(5,'Heal All',GREEN),(9,'Rekit All',BLUE),(14,'Revive All',GREEN),(18,'Spectate',BLUE),(23,'Players',MINT),(27,'End Now',YELLOW),(32,'Cancel/Event',RED)))
add('ev_player',3,None,'18,22,26',MINT,art=cards((0,'Revive',GREEN),(5,'Rekit',BLUE),(9,'Knock Out',RED),(14,'Kick',RED)))
add('ev_players',6,None,'0-44,45,53',MINT)
add('ev_preview',6,None,'0-35,38-41,44,45,49,53',YELLOW,line={k:YELLOW for k in range(27,36)},art=words((36,'Armour'),(43,'Off/hand')))
# --- hopper sized
def hopper(title,accent=BLUE):
    im=frame(133,accent=accent,invy=39,slots=50);d=ImageDraw.Draw(im)
    if title: text(im,8,6,sc(title),TITLE)
    for i in range(5): slotbox(d,43+18*i,19)
    return im
h=hopper('Sell Item');o=Image.new('RGBA',(176,149),(0,0,0,0));o.alpha_composite(h,(0,16));M['sell_hopper']=o
def generic(full=True):
    "256x256 sheet: 17+108 px top part at y 0, 96 px bottom part at y 125+1"
    im=frame(221,invy=128,slots=138);d=ImageDraw.Draw(im) # the client draws 125 px from the top and 96 px from v=126
    for k in range(54): slotbox(d,7+18*(k%9),17+18*(k//9))
    o=Image.new('RGBA',(256,256),(0,0,0,0));o.paste(im.crop((0,0,176,125)),(0,0));o.paste(im.crop((0,125,176,221)),(0,126));return o
# --- button icons (item models chickensmp:gui/<name>)
def icon(rows,c):
    c1=mix(rgb(c),(255,255,255,255),.12);c2=mix(rgb(c),rgb('101318'),.32);o=rgb('08090C')
    n=len(rows);w=len(rows[0]);im=Image.new('RGBA',(16,16),(0,0,0,0));ox=(16-w)//2;oy=(16-n)//2
    on={(ox+x,oy+y) for y,r in enumerate(rows) for x,ch in enumerate(r) if ch=='#'}
    for x,y in on:
        for dx in(-1,0,1):
            for dy in(-1,0,1):
                p=(x+dx,y+dy)
                if p not in on and 0<=p[0]<16 and 0<=p[1]<16: im.putpixel(p,o)
    for x,y in on: im.putpixel((x,y),c2 if (x,y+1) not in on else c1)
    return im
XX=['##......##','###....###','.###..###.','..######..','...####...','...####...','..######..','.###..###.','###....###','##......##']
CK=['.........##','........###','.......###.','......###..','##...###...','###.###....','.#####.....','..###......','...#.......']
AR=['.....##.....','.....###....','.....####...','############','############','############','.....####...','.....###....','.....##.....']
AL=[r[::-1] for r in AR]
BK=['...##.......','..###.......','.########...','###########.','.###########','..###....###','...##.....##','..........##','........####','........###.']
PL=['....##....']*4+['##########']*2+['....##....']*4
MI=['##########']*2
TR=['....####....','.##########.','............','..########..','..#.#..#.#..','..#.#..#.#..','..#.#..#.#..','..#.#..#.#..','..########..','...######...']
EM=['##..##..##']*2
ICONS=dict(cancel=icon(XX,RED),close=icon(XX,RED),confirm=icon(CK,GREEN),confirm_off=icon(CK,'8A93A3'),next=icon(AR,GREEN),prev=icon(AL,RED),back=icon(BK,RED),delete=icon(TR,RED),plus=icon(PL,GREEN),minus=icon(MI,RED),empty=icon(EM,'8A93A3'))
def tile(c):
    im=Image.new('RGBA',(16,16),(0,0,0,0));d=ImageDraw.Draw(im);d.rectangle((3,3,12,12),fill=mix(rgb(c),rgb('101318'),.1),outline=rgb('08090C'));d.line((4,11,11,11),fill=mix(rgb(c),rgb('101318'),.4));return im
for n,c in dict(green=GREEN,red=RED,yellow=YELLOW,blue=BLUE,purple=PURPLE,orange=ORANGE,white='E8EBEF',gray='6B7482').items(): ICONS['tile_'+n]=tile(c)
def write_icons(P):
    for n,im in ICONS.items():
        for sub,ext,data in (('textures/item/gui','.png',None),('models/item/gui','.json',dict(parent='minecraft:item/generated',textures=dict(layer0='chickensmp:item/gui/'+n))),('items/gui','.json',dict(model=dict(type='minecraft:model',model='chickensmp:item/gui/'+n)))):
            d=f'{P}/assets/chickensmp/{sub}';os.makedirs(d,exist_ok=True)
            if data is None: im.save(f'{d}/{n}{ext}')
            else: json.dump(data,open(f'{d}/{n}{ext}','w'))
def write_select(P):
    "gui/none = invisible button, gui/sel_1|l|m|r = green frame over a whole 18x18 slot (part of a wide option)"
    base=f'{P}/assets/chickensmp'
    json.dump(dict(model=dict(type='minecraft:empty')),open(base+'/items/gui/none.json','w'))
    g=soft(GREEN)
    for n,(l,r) in dict(sel_1=(1,1),sel_l=(1,0),sel_m=(0,0),sel_r=(0,1)).items():
        im=Image.new('RGBA',(32,32),(0,0,0,0));d=ImageDraw.Draw(im);d.rectangle((0,0,17,17),fill=rgb(GREEN,52));d.line((0,0,17,0),fill=g);d.line((0,17,17,17),fill=g)
        if l: d.line((0,0,0,17),fill=g)
        if r: d.line((17,0,17,17),fill=g)
        im.save(f'{base}/textures/item/gui/{n}.png')
        json.dump(dict(gui_light='front',textures=dict(a='chickensmp:item/gui/'+n,particle='chickensmp:item/gui/'+n),elements=[{'from':[-1,-1,8],'to':[17,17,8],'faces':{'south':dict(uv=[0,0,9,9],texture='#a')}}]),open(f'{base}/models/item/gui/{n}.json','w'))
        json.dump(dict(model=dict(type='minecraft:model',model='chickensmp:item/gui/'+n),oversized_in_gui=True),open(f'{base}/items/gui/{n}.json','w')) # else the client cuts it to 16x16
LANGS='''af_za ar_sa ast_es az_az ba_ru bar be_by be_latn bg_bg br_fr brb bs_ba ca_es cbk_zam cs_cz cv_cu cy_gb da_dk de_at de_ch de_de el_gr en_au en_ca en_gb en_nz en_pt en_ud en_us enp enws eo_uy es_ar es_cl es_ec es_es es_mx es_uy es_ve esan et_ee eu_es fa_ir fi_fi fil_ph fo_fo fr_ca fr_ch fr_fr fra_de fur_it fy_nl ga_ie gd_gb gl_es go_fr got_de hal_ua haw_us he_il hi_in hn_no hr_hr hu_hu hy_am id_id ig_ng io_en is_is isv it_it ja_jp jbo_en jv_id ka_ge kk_kz kn_in ko_kr ksh kw_gb ky_kg la_la lb_lu li_li lmo lo_la lol_us lt_lt lv_lv lzh mk_mk mn_mn ms_my mt_mt nah nds_de nl_be nl_nl nn_no no_no oc_fr ovd pl_pl pls pt_br pt_pt qcb_es qid qya_aa ro_ro rpr ru_ru ry_ua sah_sah se_no sk_sk sl_si so_so sq_al sr_cs sr_sp sv_se sxu szl ta_in th_th tl_ph tlh_aa tok tr_tr tt_ru tzo_mx uk_ua uz_uz val_es vec_it vi_vn vp_vl vro yi_de yo_ng zh_cn zh_hk zh_tw zlm_arab'''.split()
def write_lang(P):
    "no 'Inventory' label between menu and inventory (drawn by the client in dark gray)"
    d=P+'/assets/minecraft/lang';os.makedirs(d,exist_ok=True)
    for l in LANGS:
        f=f'{d}/{l}.json';j=json.load(open(f)) if os.path.exists(f) else {}
        j['container.inventory']='';json.dump(j,open(f,'w'),ensure_ascii=True,separators=(',',':'))
if __name__=='__main__':
    P=sys.argv[1];A=P+'/assets/minecraft/textures/font/chickensmp_ah/';D=P+'/assets/minecraft/textures/font/chickensmp_dungeons/'
    fj=P+'/assets/minecraft/font/default.json';F=json.load(open(fj))
    os.makedirs(P+'/assets/minecraft/textures/gui/container',exist_ok=True)
    have={os.path.basename(p['file'])[:-4]:p for p in F['providers'] if p['type']=='bitmap' and '/chickensmp_' in p['file']}
    new=dict(guide_big=0xEC00,kits=0xEC01,homes=0xEC02,home_delete=0xEC03,bounties=0xEC04,bounty_confirm=0xEC05,stats=0xEC06,pay_confirm=0xEC07,rules=0xEC08,sellmulti=0xEC09,**{'ev_'+n:0xEC10+i for i,n in enumerate(('host','kit','teams','ffa','mini','course','open','run','player','players','preview'))})
    for n,im in M.items():
        if n.startswith('dg_'): im.save(D+n[3:]+'.png');continue
        targets=[n]
        m=re.match(r'(.*)_0$',n)
        if m: targets=[f'{m[1]}_{i}' for i in range(16) if os.path.exists(A+f'{m[1]}_{i}.png')]
        if n=='guide': targets=['guide_big']
        for t in targets:
            im.save(A+t+'.png')
            if t in have: have[t]['height']=im.height
            elif t in new: F['providers'].append(dict(type='bitmap',file=f'minecraft:font/chickensmp_ah/{t}.png',ascent=29,height=im.height,chars=[chr(new[t])]))
            else: print('no char for',t)
    json.dump(F,open(fj,'w'),ensure_ascii=True,separators=(',',':'))
    generic().save(P+'/assets/minecraft/textures/gui/container/generic_54.png')
    # shulker box: same layout as a 3-row chest, 1 px higher sheet
    im=frame(167,invy=72,slots=83);d=ImageDraw.Draw(im)
    for k in range(27): slotbox(d,7+18*(k%9),17+18*(k//9))
    o=Image.new('RGBA',(256,256),(0,0,0,0));o.paste(im,(0,0));o.save(P+'/assets/minecraft/textures/gui/container/shulker_box.png')
    hp=hopper(None);o=Image.new('RGBA',(256,256),(0,0,0,0));o.paste(hp,(0,0));o.save(P+'/assets/minecraft/textures/gui/container/hopper.png')
    write_icons(P);write_select(P);write_lang(P)
    print(len(M),'menus',len(ICONS),'icons')
