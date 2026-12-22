import sys;sys.path.insert(0,'/home/claude/live/work')
from lib import *
OR='/home/claude/live/orig/';NW='/home/claude/live/new/'
def load(f): return open(OR+f).read()
def save(f,t): open(NW+f,'w').write(t)
def dump(d):
    o=io.StringIO();yml().dump(d,o);return o.getvalue()
def edit(f,fn):
    d=yml().load(recolor_text(load(f)));fn(d,lambda p,v:setp(d,p,v));save(f,dump(d))
# ---------------------------------------------------------------- Tidal
def tidal(d,S):
    for k,c in dict(common='&7',uncommon=G,rare=B,epic=P,legendary=Y,mythic=O,divine=R).items(): S(f'rarities.{k}.color',c)
    for k,(c,n) in dict(coin_pouch=(Y,'Coin Pouch'),gold_bag=(Y,'Bag of Gold'),sunken_chest=(B,'Sunken Chest'),pirate_treasure=(Y,'&lPirate Treasure')).items(): S(f'money-catches.finds.{k}.name',c+n)
    S('conditions.storm',B+'Only during thunderstorms')
    S('items.fish-lore',['{rarity}','','&7{description}','{condition}','','&fValue: '+G+'{value}','&fCaught by: '+M+'{caught_by}','&fDate: '+Y+'{date}'])
    S('items.rod-lore',['&7Fishing Rod','',B+'Information','&fLuck: {luck_bar} '+Y+'+{luck}%','&fSpeed: {speed_bar} '+Y+'+{speed}%','&fTreasure: {treasure_bar} '+Y+'+{treasure}%','&fDouble: {double_bar} '+Y+'{double}%'])
    S('items.wand-name',B+'&lFISHING AREA WAND');S('items.wand-lore',['&7Staff Only','',B+'Information','&fLeft-click: '+Y+'position 1','&fRight-click: '+Y+'position 2','&fThen '+Y+'/fish area create'])
    S('resource-pack.prompt','&fThis server uses custom fish and rods.')
    m='messages.'
    S(m+'caught-actionbar','{rarity} &7| &f{fish} &7| '+G+'{value}')
    S(m+'dex-new','{prefix}'+Y+'{fish} &fwas added to your Fishdex. &7({count}/{total})');S(m+'double-catch','{prefix}Double catch. You also caught {fish}&f.')
    S(m+'catch-broadcast','{prefix}'+M+'{player} &fcaught a {rarity} &f{fish} &ffor '+G+'{value}&f.');S(m+'title-all-subtitle',M+'{player} &fcaught {fish}')
    S(m+'money-caught','{prefix}You fished up {find} &fworth '+G+'{amount}&f.');S(m+'money-broadcast','{prefix}'+M+'{player} &ffished up {find} &fworth '+G+'{amount}&f.')
    S(m+'not-in-area','&cYou can only fish in fishing areas.');S(m+'items-dropped','{prefix}Your inventory was full. Some items were dropped.')
    S(m+'chances-line','  &7» {rarity} &7- '+Y+'{chance}%');S(m+'chances-money','  &7» '+G+'Money catch &7- '+Y+'{chance}%')
    S(m+'stats',['&8&m                                        ','  '+B+'&lFISHING &r&7» '+M+'{player}','','  &fCatches: '+Y+'{catches}','  &fFishdex: '+Y+'{dex}&7/'+Y+'{total}','  &fEarned: '+G+'{earned}','  &fMoney fished up: '+G+'{money_fished}','  &fBest catch: {best}','&8&m                                        '])
    S(m+'top-entry','  '+Y+'#{rank} '+M+'{player} &7- &f{value}')
    S(m+'area-list-entry','  &7» '+Y+'{area} &7| &f{world} &7({x1}, {z1}) - ({x2}, {z2}) | &fluck '+Y+'+{luck}%')
    S(m+'area-created','{prefix}Fishing area '+Y+'{area} &fcreated. &7({size}, luck +{luck}%)');S(m+'reloaded','{prefix}Config '+G+'reloaded&f. &7({fish} fish, {rods} rods, {areas} areas)')
    S(m+'error.cant-eat','{prefix}&cYou cannot eat this fish. Sell it with /fish sell.')
    S(m+'help.header','&8&m             &r '+B+'&lFISHING &8&m             ');S(m+'help.line','  '+Y+'{command} &7» &f{description}')
    g='gui.'
    S(g+'back',R+'&lBACK');S(g+'close',R+'&lCLOSE');S(g+'previous-page',R+'&lPREVIOUS PAGE &7({page})');S(g+'next-page',G+'&lNEXT PAGE &7({page})')
    a=g+'main.'
    S(a+'profile',M+'&l{player}');S(a+'profile-lore',lore(M,'Your Stats',['&fCatches: '+Y+'{catches}','&fFishdex: '+Y+'{dex}&7/'+Y+'{total} &7({percent}%)','&fEarned: '+G+'{earned}','&fMoney fished up: '+G+'{money_fished}','&fBest catch: {best}']))
    S(a+'sell',G+'&lSELL FISH');S(a+'sell-lore',lore(G,'Money',['&fPut fish into a menu','&fand sell them at once.'],['Open']))
    S(a+'quick-sell',G+'&lSELL ALL');S(a+'quick-sell-lore',lore(G,'Money',['&fSells every fish','&fin your inventory.','&fFish: '+Y+'{count}','&fWorth: '+G+'{amount}'],['Sell']))
    S(a+'shop',B+'&lROD SHOP');S(a+'shop-lore',lore(B,'Shop',['&f{rods} rods, each one better','&fthan the one before.'],['Open']))
    S(a+'rod','&fYour rod: {rod}');S(a+'rod-footer',tail(B,'View Rods'));S(a+'no-rod','&#AAAAAA&lNO ROD')
    S(a+'dex',Y+'&lFISHDEX');S(a+'dex-lore',lore(Y,'Collection',['&fEvery fish you ever caught.','{bar} '+Y+'{percent}%',Y+'{dex}&7/'+Y+'{total} &ffish found'],['Open']))
    S(a+'top',Y+'&lLEADERBOARDS');S(a+'top-lore',lore(Y,'Best Fishers',['&fThe best fishers','&fof the server.'],['View']))
    S(a+'chances',B+'&lYOUR CHANCES');S(a+'chances-lore-header',['&7Fishing','',B+'Information','&fLuck: '+Y+'+{luck}%','&fArea: '+Y+'{area}',''])
    S(a+'chances-line','{rarity}&f: '+Y+'{chance}%');S(a+'chances-money',G+'Money catch&f: '+Y+'{chance}%')
    a=g+'sell.'
    S(a+'deposit',Y+'&lADD ALL FISH');S(a+'deposit-lore',lore(Y,'Your Items',['&fMoves every fish from your','&finventory into this menu.'],['Add']))
    S(a+'button',G+'&lSELL');S(a+'button-lore',lore(G,'Money',['&fFish: '+Y+'{count}','&fWorth: '+G+'{amount}'],['Sell']));S(a+'button-empty-lore',['&7Money','',G+'Information','&fPut fish into the','&fslots above.'])
    S(a+'info',B+'&lHOW IT WORKS');S(a+'info-lore',lore(B,'Help',['&fPut fish into the empty slots.','&fEverything else comes back','&fwhen you close the menu.']))
    a=g+'shop.'
    S(a+'footer',['','&fTier: '+Y+'{tier}&7/'+Y+'{tiers}','&fPrice: '+G+'{price}']);S(a+'status-holding',['',G+'✔ &fYou are holding this rod'])
    S(a+'status-buy',tail(G,'Buy'));S(a+'status-free',tail(G,'Get'));S(a+'status-confirm',['',G+'▶ '+G+'&l&nCLICK&r '+G+'again to Confirm']);S(a+'status-poor',['','&cYou need '+G+'{missing} &cmore.'])
    S(a+'balance',G+'&lBALANCE &7- '+G+'{amount}')
    a=g+'dex.'
    S(a+'caught-name','&7#{number} {fish}');S(a+'caught-lore',['{rarity}','&7{description}','{condition}','','&fValue: '+G+'{value}','&fCaught: '+Y+'{count}x','&fFirst catch: '+Y+'{first}'])
    S(a+'missing-name','&7#{number} &#AAAAAAUnknown');S(a+'missing-lore',['{rarity}','{condition}','','&fValue: '+G+'{value}','&#AAAAAANot caught yet'])
    S(a+'progress',Y+'&lFISHDEX &7{dex}/{total}');S(a+'progress-lore',['{bar} '+Y+'{percent}%','']);S(a+'progress-line','{rarity} &7- '+Y+'{have}&7/'+Y+'{total} {done}')
    S(a+'filter',B+'&lFILTER');S(a+'filter-selected',B+'▶ &f');S(a+'filter-unselected','&7▶ ');S(a+'filter-lore',tail(B,('Change','LEFT-CLICK'),('Go Back','RIGHT-CLICK')))
    a=g+'top.'
    S(a+'entry','{rank} '+M+'{player}');S(a+'entry-lore',lore(Y,'Leaderboard',['{value}','&fCatches: '+Y+'{catches}','&fFishdex: '+Y+'{dex}&7/'+Y+'{total}','&fEarned: '+G+'{earned}','&fBest: {best}']))
    S(a+'empty-rank','&7#{rank} &#AAAAAAEmpty');S(a+'tab-active',Y+'▶ &f');S(a+'tab-lore',tail(Y,'View'))
if __name__!="__main__" or 1: edit('Tidal/config.yml',tidal)
t=recolor_text(load('Tidal/rods.yml'));save('Tidal/rods.yml',t)
# ---------------------------------------------------------------- Daily
def daily(d,S):
    for n in range(1,29):
        x=d['days'][n];c=[B,G,M,Y][(n-1)//7]
        x['name']=Q(c+f'&lDAY {n}'+('' if n%7 else ' - WEEK BONUS' if n<28 else ' - JACKPOT'))
        rl=[]
        for l in x['reward-lore']:
            l=l.replace('&7Core Key',M+'Elite Key').replace('&cCrimson',R+'Crimson').replace('&f1x ',Y+'1x ').replace('&f2x ',Y+'2x ')
            rl.append(Q(l))
        x['reward-lore']=type(x['reward-lore'])(rl) if False else rl
    S('info.name',B+'&lYOUR STREAK');S('info.lore',lore(B,'Daily Rewards',['&fStreak: '+Y+'%streak% &fdays','%status%','','&fClaim every day to reach','&fthe jackpot on '+Y+'Day 28&f.','&fMiss a day and you','&fstart again at Day 1.']))
    S('best.name',Y+'&lBEST STREAK');S('best.lore',lore(Y,'Daily Rewards',['&fLongest: '+Y+'%best% &fdays','&fCurrent: '+Y+'%streak% &fdays']))
    m='messages.'
    S(m+'prefix',B+'&lDAILY &r&7» &f')
    S(m+'claimed','%prefix%You claimed '+Y+'Day %day%&f. Streak: '+Y+'%streak%&f.');S(m+'claimed-milestone','%prefix%Week bonus claimed: '+Y+'Day %day%&f. Streak: '+Y+'%streak%&f.')
    S(m+'claimed-big','%prefix%Jackpot claimed: '+Y+'Day 28&f. Streak: '+Y+'%streak%&f.');S(m+'broadcast','%prefix%'+M+'%player% &fclaimed the '+Y+'Day 28 Jackpot&f. Use '+Y+'/daily&f.')
    S(m+'streak-lost','%prefix%&cYou missed a day. Your streak starts again at Day 1.');S(m+'reminder','%prefix%Your '+Y+'Day %day% &freward is ready. Use '+Y+'/daily&f.')
    S(m+'close',R+'&lCLOSE');S(m+'week-name',Y+'&lWEEK %week%');S(m+'claimed-name',G+'&lDAY %day% &7- '+G+'Claimed')
    S(m+'status.ready',G+'▶ &fStatus: '+G+'Ready');S(m+'status.wait',Y+'⌚ &fNext reward: '+Y+'%time%')
    S(m+'lore.header','&7Daily Reward');S(m+'lore.claimed',G+'✔ &fClaimed');S(m+'lore.claim',click(G,'Claim'));S(m+'lore.tomorrow',Y+'⌚ &fAvailable in '+Y+'%time%');S(m+'lore.locked','&#AAAAAAUnlocks in %days% days')
if __name__!="__main__" or 1: edit('ChickenSMPDaily/config.yml',daily)
# ---------------------------------------------------------------- small ones
def keyall(d,S):
    for k,c in dict(basic=G,plus=B,core=M,supreme=Y,crimson=R,cherry='&#FC00E3').items(): S(f'keys.{k}.color',c)
    S('animation.intro-title',G+'&lKEY ALL');S('animation.reel-subtitle','&7» {key} &7«');S('animation.result-subtitle',Y+'{amount}x {key} &ffor everyone')
    S('messages.prefix',G+'&lKEYALL &r&7» &f');S('messages.broadcast','{prefix}Everyone received '+Y+'{amount}x {key}&f. &7({players} players)');S('messages.auto-warning','{prefix}Key all in '+Y+'{time}&f.');S('messages.timer','{prefix}Next key all in '+Y+'{time}&f.')
    S('messages.help',[B+'&lKEYALL']+[re.sub(r'^ &f','&#FCE300',l).replace('&8- &7','&7» &f') for l in d['messages']['help'][1:]])
if __name__!="__main__" or 1: edit('ChickenSMPKeyAll/config.yml',keyall)
def bat(d,S):
    S('name',G+'&lMONEY BAT') if 'name' in d else None
if __name__!="__main__" or 1: edit('ChickenSMPMoneyBat/config.yml',bat)
for f,n in (('ChickenSMPCodes/config.yml','CODES'),('ChickenSMPReferral/config.yml','REFERRAL')):
    t=recolor_text(load(f));t=re.sub(r'prefix: "&#[0-9A-F]{6}&l'+n,f'prefix: "{B}&l{n}',t);t=t.replace(M+'{player} &fredeemed the code '+Y+'{code}&f!',M+'{player} &fredeemed the code '+Y+'{code}&f.');save(f,t)
t=recolor_text(load('RtpLock/config.yml'))
t=t.replace(R+'&lNETHER &8- '+R+'&lLOCKED',R+'&lNETHER &7- '+R+'LOCKED').replace('&#CC99FF&lTHE END &8- '+R+'&lLOCKED','&#CC99FF&lTHE END &7- '+R+'LOCKED').replace("'&7currently "+R+"&llocked&7.'","'&7currently "+R+"locked&7.'").replace('&c✖ RTP not available',R+'✖ &fNot available').replace('&#FC00E3The End','&#CC99FFThe End').replace('into the &cNether','into the '+R+'Nether')
t=t.replace("'&cThe Nether has been locked for RTP!'","'"+B+"&lRTP &r&7» &fThe "+R+"Nether &fis now "+R+"locked&f.'").replace("'"+G+"The Nether has been unlocked for RTP!'","'"+B+"&lRTP &r&7» &fThe "+R+"Nether &fis now "+G+"open&f.'").replace("'&cThe End has been locked for RTP!'","'"+B+"&lRTP &r&7» &#CC99FFThe End &fis now "+R+"locked&f.'").replace("'"+G+"The End has been unlocked for RTP!'","'"+B+"&lRTP &r&7» &#CC99FFThe End &fis now "+G+"open&f.'")
save('RtpLock/config.yml',t)
t=recolor_text(load('ChickenSMPLagGuard/config.yml'));t=re.sub(r'prefix: "&#FCE300&lLagGuard &8» &7"',f'prefix: "{B}&lLAGGUARD &r&7» &f"',t).replace('&cLag machine &7(','&cLag machine &7(').replace(Y+'[TP]',B+'[TP]');save('ChickenSMPLagGuard/config.yml',t)
def restart(d,S):
    S('messages.kick' if 'kick' in d['messages'] else 'messages.prefix',d['messages'].get('kick',d['messages']['prefix']))
t=recolor_text(load('ChickenSMPRestart/config.yml'));t=t.replace(B+'&lChicken SMP&r',B+'&lCHICKENSMP').replace(B+'&lServer Restart&r',R+'&lRESTART').replace('&c{time}',Y+'{time}').replace(R+'&lServer restart &8» &f{time}',R+'&lRESTART &r&7» &fServer restarts in '+Y+'{time}').replace('&f/{label}',Y+'/{label}').replace('&8- &7','&7» &f').replace('&fThe server restarts in '+Y+'{time}&f!','&fThe server restarts in '+Y+'{time}&f.');save('ChickenSMPRestart/config.yml',t)
t=recolor_text(load('ChickenSMPSpawn/config.yml'));t=t.replace("{prefix}Teleporting in &#FCE300{seconds}s&f... don't move!","&7Teleporting to spawn in &#FCE300{seconds}s&7...").replace(G+'Welcome back to spawn!','&fWelcome back to spawn.').replace(B+'&l»&r &fWelcome '+M+'{player} &fto '+Y+'&lChicken SMP&f! &8(#{number})',G+'&lNEW &r&7» &fWelcome '+M+'{player} &fto '+B+'ChickenSMP&f. &7(#{number})').replace('Teleporting {bar} &f{seconds}s','Teleporting {bar} '+Y+'{seconds}s');save('ChickenSMPSpawn/config.yml',t)
t=recolor_text(load('ChickenSMPChickenRun/config.yml'));t=t.replace("prefix: '"+Y+"&lCHICKEN RUN &r&7» '","prefix: '"+B+"&lCHICKEN RUN &r&7» &f'").replace(Y+'&lCHICKEN RUN',B+'&lCHICKEN RUN').replace('&f!','&f.').replace('catch it!','catch it.').replace('golden chicken!','golden chicken.');save('ChickenSMPChickenRun/config.yml',t)
t=recolor_text(load('ChickenSMPStocks/config.yml'));t=t.replace('prefix: "'+M+'&lSTOCKS &r&7» "','prefix: "'+B+'&lSTOCKS &r&7» &f"').replace(M+'&lSTOCKS &r&7» %name%',B+'&lSTOCKS &r&7» &f%name%').replace(M+'&lMARKET NEWS &r&7» %name%',B+'&lMARKET NEWS &r&7» &f%name%').replace(G+'%amount% %ticker%',Y+'%amount% %ticker%').replace('&c%amount% %ticker%',Y+'%amount% %ticker%').replace(Y+'$%price%',G+'$%price%').replace('need &f$%cost%','need '+G+'$%cost%').replace('most &f%max%','most '+Y+'%max%');save('ChickenSMPStocks/config.yml',t)
t=load('ChickenQuests/config.yml').replace('prefix: "'+Y+'&lQUESTS','prefix: "'+B+'&lQUESTS');save('ChickenQuests/config.yml',t)
