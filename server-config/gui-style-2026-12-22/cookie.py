import sys;sys.path.insert(0,'/home/claude/live/work')
from lib import *
def run(src):
    y=yml(); d=y.load(recolor_text(src)); S=lambda p,v:setp(d,p,v)
    for k,c in dict(click=Y,crit=R,autoclick=B,synergy=B,kitchen=B,discount=G,golden=Y,**{'golden-power':Y},lucky=G,oven=O,nap=B).items():
        n=re.sub(r'&#[0-9A-F]{6}|&.','',d['upgrades'][k]['name']); S(f'upgrades.{k}.name',c+n)
        S(f'upgrades.{k}.effect',Y+re.sub(r'&f|&7','&f',d['upgrades'][k]['effect'])[2:].replace('&f','&f'))
    S('block-item.name',B+'&lCOOKIE BLOCK')
    S('block-item.lore',['&7Placeable Block','',B+'Information','&fLeft-click or mine it','&fto bake cookies, right-click','&fto open the menu.'])
    S('hologram.lines',[B+'&lCOOKIE CLICKER','&fLeft-click to bake cookies','&fRight-click to open the menu','','&fTop baker: '+M+'{top_name} &7('+Y+'{top_value}&7)','&fBaked in total: '+Y+'{server_total}'])
    m='messages.'
    S(m+'prefix',B+'&lCOOKIES &r&7» &f')
    S(m+'actionbar',Y+'{cookies} &fcookies &7| '+Y+'+{per_click} &fper click &7| '+Y+'{cps} &fper second{boost}')
    S(m+'boost-frenzy',' &7| '+G+'&lFRENZY '+Y+'{seconds}s');S(m+'boost-click-frenzy',' &7| '+G+'&lCLICK FRENZY '+Y+'{seconds}s')
    S(m+'floating-text',Y+'+{amount}');S(m+'floating-crit',R+'&lCRIT '+Y+'+{amount}')
    S(m+'milestone','{prefix}'+M+'{player} &fhas baked '+Y+'{amount} cookies&f.')
    S(m+'golden.title',Y+'&lGOLDEN COOKIE');S(m+'golden.frenzy',G+'Frenzy &7- '+Y+'x{multiplier} &fproduction for '+Y+'{seconds}s');S(m+'golden.click-frenzy',G+'Click Frenzy &7- '+Y+'x{multiplier} &fper click for '+Y+'{seconds}s')
    S(m+'golden.chat','{prefix}&fYou found a '+Y+'Golden Cookie&f: {result}');S(m+'golden.broadcast','{prefix}'+M+'{player} &ffound a '+Y+'Golden Cookie&f: {result}')
    S(m+'building-boost','{prefix}{building} &fproduction '+G+'doubled &f(you own {amount}).')
    S(m+'bought-upgrade','{prefix}{upgrade} &fis now level '+Y+'{level}&f. &7('+Y+'{cost} cookies&7)')
    S(m+'prestige-title',B+'&lPRESTIGE');S(m+'prestige-subtitle','&fLevel '+Y+'{level} &7| '+G+'+{bonus}% &fproduction')
    S(m+'prestige-broadcast','{prefix}'+M+'{player} &freached '+Y+'prestige level {level}&f.')
    S(m+'block-placed','{prefix}Cookie block placed &7({x}, {y}, {z})&f.')
    S(m+'list-entry','  &7» &f{world} &7({x}, {y}, {z})');S(m+'reloaded','{prefix}Config '+G+'reloaded &7({buildings} buildings, {upgrades} upgrades, {blocks} blocks)&f.')
    S(m+'stats',['&8&m                                        ','  '+B+'&lBAKERY &r&7» '+M+'{player}','','  &fCookies: '+Y+'{cookies}','  &fProduction: '+Y+'{cps}/s &7| '+Y+'{per_click}/click','  &fBaked this run: '+Y+'{baked} &7| &fall time: '+Y+'{all_time}','  &fClicks: '+Y+'{clicks} &7| &fGolden cookies: '+Y+'{golden}','  &fSold: '+Y+'{sold} cookies &7('+G+'{money}&7)','  &fPrestige: '+Y+'{prestige} &7('+G+'+{bonus}%&7)','&8&m                                        '])
    S(m+'top-entry','  '+Y+'#{rank} '+M+'{player} &7- {value}')
    S(m+'top-values.baked',Y+'{value} &fcookies');S(m+'top-values.cps',Y+'{value}&f/s');S(m+'top-values.clicks',Y+'{value} &fclicks');S(m+'top-values.prestige',Y+'Level {value}')
    S(m+'help.header','&8&m             &r '+B+'&lCOOKIE CLICKER &8&m             ');S(m+'help.line','  '+Y+'{command} &7» &f{description}')
    g='gui.'
    S(g+'back',R+'&lBACK');S(g+'close',R+'&lCLOSE');S(g+'previous-page',R+'&lPREVIOUS PAGE &7({page})');S(g+'next-page',G+'&lNEXT PAGE &7({page})')
    a=g+'main.'
    S(a+'cookie',Y+'&l{cookies} COOKIES')
    S(a+'cookie-lore',lore(Y,'Your Bakery',['&fProduction: '+Y+'{cps}/s','&fPer click: '+Y+'{per_click}','&fGolden cookie chance: '+Y+'{golden}%','&fCrit chance: '+Y+'{crit}%','&fAuto clicks: '+Y+'{auto}/s','&fPrestige bonus: '+G+'+{bonus}%']))
    S(a+'cookie-click',tail(Y,'Bake'));S(a+'frenzy',G+'▶ &fFrenzy active: '+Y+'{seconds}s');S(a+'click-frenzy',G+'▶ &fClick Frenzy active: '+Y+'{seconds}s')
    S(a+'profile',M+'&l{player}');S(a+'profile-lore',lore(M,'Your Stats',['&fBaked all time: '+Y+'{all_time}','&fBaked this prestige: '+Y+'{baked}','&fClicks: '+Y+'{clicks}','&fGolden cookies: '+Y+'{golden}','&fCookies sold: '+Y+'{sold} &7('+G+'{money}&7)','&fPrestige: '+Y+'{prestige}']))
    S(a+'help',B+'&lHOW TO PLAY');S(a+'help-lore',lore(B,'Help',['&fClick the cookie block to','&fbake cookies. '+Y+'Upgrades &fmake','&fyour clicks stronger. '+G+'Sell','&fcookies for money. '+Y+'Golden','&fcookies appear while clicking.',Y+'Prestige &fresets you for','&fa permanent bonus.']))
    S(a+'admin',R+'&lADMIN');S(a+'admin-lore',lore(R,'Staff Only',['&fCookie blocks, settings','&fand reload.'],['Open']))
    S(a+'buildings',B+'&lBUILDINGS');S(a+'buildings-lore',lore(B,'Production',['&fBuildings bake cookies','&feven when you do not click.','&fYou own: '+Y+'{owned} &7({cps}/s)'],['Open']))
    S(a+'upgrades',B+'&lUPGRADES');S(a+'upgrades-lore',lore(B,'Progress',['&fStronger clicks, more golden','&fcookies and better prices.'],['Open']))
    S(a+'sell',G+'&lSELL COOKIES');S(a+'sell-lore',lore(G,'Money',['&fTurn cookies into money.','&fPrice: '+G+'{price} &fper cookie'],['Open']))
    S(a+'top',Y+'&lLEADERBOARDS');S(a+'top-lore',lore(Y,'Best Bakers',['&fThe best bakers','&fof the server.'],['View']))
    S(a+'prestige',B+'&lPRESTIGE');S(a+'prestige-lore',lore(B,'Permanent Bonus',['&fYour level: '+Y+'{level}','&fNext level at '+Y+'{next}','&fcookies baked.'],['Open']))
    S(a+'prestige-ready',lore(B,'Permanent Bonus',['&fYour level: '+Y+'{level}',G+'You can prestige &7(+{gain} levels)'],['Open']))
    a=g+'buildings.'
    S(a+'info',Y+'&l{cookies} COOKIES');S(a+'info-lore',lore(Y,'Your Bakery',['&fProduction: '+Y+'{cps}/s','&fBuildings: '+Y+'{owned}']))
    S(a+'lore',lore(B,'Building',['&fOwned: '+Y+'{owned}','&fEach bakes: '+Y+'{each}/s','&fTogether: '+Y+'{total}/s &7({percent}%)','&fPrice: {cost} &fcookies','&fPrice for 10: {cost10} &fcookies']))
    S(a+'controls',tail(B,'Buy 1',('Buy 10','SHIFT-CLICK'),('Buy {max}','RIGHT-CLICK')))
    a=g+'upgrades.'
    S(a+'tab-active',G+'▶ &f');S(a+'tab-lore',tail(B,'View'))
    S(a+'name','{upgrade} &7(Level {level})')
    S(a+'lore',['&fLevel: '+Y+'{level}&7/'+Y+'{max}','&fNow: {now}','&fNext: {next}']);d['gui']['upgrades']['lore'].insert(0,Q(''))
    S(a+'buy',tail(G,'Buy',pre=['&fPrice: '+Y+'{cost} cookies','']));S(a+'poor',['','&fPrice: '+R+'{cost} cookies']);S(a+'maxed',['',G+'✔ &fMax level reached'])
    S(a+'info',Y+'&l{cookies} COOKIES');S(a+'info-lore',lore(Y,'Your Bakery',['&fPer click: '+Y+'{per_click}','&fProduction: '+Y+'{cps}/s']))
    a=g+'sell.'
    S(a+'info',Y+'&l{cookies} COOKIES');il=['&fPrice: '+G+'{price} &fper 1,000','&fAll cookies: '+G+'{worth}']
    S(a+'info-lore',lore(Y,'Your Cookies',il));S(a+'info-lore-limit',lore(Y,'Your Cookies',il+['&fSold today: '+G+'{today}&7/'+G+'{limit}']))
    S(a+'button',G+'&lSELL {percent}%');S(a+'button-lore',lore(G,'Money',['&fCookies: '+Y+'{amount}','&fYou get: '+G+'{money}'],['Sell']))
    a=g+'prestige.'
    S(a+'info',B+'&lYOUR PRESTIGE');S(a+'info-lore',lore(B,'Permanent Bonus',['&fLevel: '+Y+'{level}','&fBonus: '+G+'+{bonus}% &fproduction','&fPer level: '+G+'+{per_level}%','&fBaked all time: '+Y+'{all_time}']))
    S(a+'ascend',G+'&lPRESTIGE &7(+{gain} levels)');S(a+'ascend-lore',lore(G,'New Run',['&fYou lose your '+R+'cookies&f,','&f'+R+'buildings &fand '+R+'upgrades&f.','&fYou keep your stats and levels.','&fNew bonus: '+G+'+{bonus}%'],['Prestige']))
    S(a+'confirm-lore',['&7New Run','',G+'Information','&fAre you sure? Your cookies','&fand upgrades will be reset.','',click(G,'Confirm')])
    S(a+'locked','&#AAAAAA&lPRESTIGE');S(a+'locked-lore',['&7New Run','','&#AAAAAAInformation','&fBake '+Y+'{next} &fcookies','&ffor the next level.'])
    S(a+'next',Y+'&lNEXT LEVEL');S(a+'next-lore',lore(Y,'Progress',['&fNeeded: '+Y+'{next} cookies','&fYou have: '+Y+'{all_time}']))
    a=g+'top.'
    S(a+'entry','{rank} '+M+'{player}');S(a+'entry-lore',lore(Y,'Leaderboard',['{value}','&fBaked: '+Y+'{all_time}','&fProduction: '+Y+'{cps}/s','&fClicks: '+Y+'{clicks}','&fPrestige: '+Y+'{prestige}']))
    S(a+'empty-rank','&7#{rank} &#AAAAAAEmpty');S(a+'tab-active',Y+'▶ &f');S(a+'tab-lore',tail(Y,'View'))
    a=g+'admin.'
    S(a+'title','&8'+sc('Cookie Admin'));S(a+'block-item',B+'&lGET COOKIE BLOCK');S(a+'block-item-lore',lore(B,'Staff Only',['&fPlace it anywhere, players','&fbake cookies on it.'],['Get 1',('Get 16','SHIFT-CLICK')]))
    S(a+'blocks',Y+'&lCOOKIE BLOCKS');S(a+'blocks-lore',lore(Y,'Staff Only',['&fPlaced: '+Y+'{count}'],['View']))
    S(a+'stats',B+'&lSERVER STATS');S(a+'stats-lore',lore(B,'Staff Only',['&fBakers: '+Y+'{bakers}','&fBaked in total: '+Y+'{total}','&fCookie blocks: '+Y+'{blocks}','&fOnline: '+Y+'{online}']))
    S(a+'reload',G+'&lRELOAD');S(a+'reload-lore',lore(G,'Staff Only',['&fReloads the config','&fand the blocks.'],['Reload']))
    S(a+'toggles-header','&7&lSETTINGS');S(a+'toggle-on',tail(B,'Toggle',pre=[B+'▶ &fStatus: '+G+'Enabled','']));S(a+'toggle-off',tail(B,'Toggle',pre=[B+'▶ &fStatus: '+R+'Disabled','']))
    S(a+'number',tail(Y,('Add {step}','LEFT-CLICK'),('Remove {step}','RIGHT-CLICK'),('Change by {big}','SHIFT-CLICK'),pre=['&fNow: '+Y+'{value}','']))
    S(a+'state-on',G+'Enabled');S(a+'state-off',R+'Disabled')
    a=g+'blocks.'
    S(a+'title','&8'+sc('Cookie Blocks'));S(a+'entry',Y+'&lCOOKIE BLOCK #{number}');p=['&fWorld: '+Y+'{world}','&fPosition: '+Y+'{x}, {y}, {z}'];ck=['Teleport',('Remove','SHIFT-RIGHT-CLICK')]
    S(a+'entry-lore',lore(Y,'Staff Only',p,ck));S(a+'missing-lore',lore(R,'Staff Only',p+['&cThe honey block is gone.'],ck))
    S(a+'info',Y+'&l{count} COOKIE BLOCKS');S(a+'info-lore',lore(Y,'Staff Only',['&fGet new ones in','&fthe admin menu.']))
    o=io.StringIO();y.dump(d,o);t=o.getvalue()
    return '\n'.join(re.sub(r'"&7(Off = prestige|Players can|Turn off|Crumbs|Numbers|Text above|Tell everyone|What one|Max |Anti|Base|the big|cookie should|finds a|from selling|\(before|Extra|bakes)',r'"&f\1',l) for l in t.split('\n'))
if __name__=='__main__':
    r=run(open('/home/claude/live/orig/CookieClicker/config.yml').read());open('/home/claude/live/new/CookieClicker/config.yml','w').write(r)
