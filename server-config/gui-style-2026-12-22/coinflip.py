import sys;sys.path.insert(0,'/home/claude/live/work')
from lib import *
def run(src):
    t=recolor_text(src); y=yml(); d=y.load(t)
    for k in list(d['messages']):
        v=d['messages'][k]
        if isinstance(v,str):
            # amounts of money are green
            v=re.sub(r'&#FCE300([+-]?\{(?:amount|min|max|limit|left|lost)\})',G+r'\1',v) if k not in('too-many-bets',) else v
            d['messages'][k]=Q(v)
    g=d['gui']
    S=lambda p,v:setp(d,p,v)
    S('gui.back',R+'&lBACK')
    m='gui.main.'
    S(m+'bet-name',M+'{player} &7- '+G+'{amount}'); S(m+'challenge-name',M+'{player} &7- '+G+'{amount}')
    S(m+'bet-lore',lore(B,'Open Flip',['&fBet: '+G+'{amount}','&fYou win: '+G+'{pot}','&fTheir side: '+Y+'{side}','&fYour side: '+Y+'{your_side}','&fOpen for: '+Y+'{age}'])+[''])
    S(m+'challenge-lore',lore(B,'Private Challenge',['&fBet: '+G+'{amount}','&fYour side: '+Y+'{your_side}'])+[''])
    S(m+'bet-click',click(B,'Flip'));S(m+'challenge-click',click(B,'Accept'));S(m+'bet-own',click(R,'Cancel','RIGHT-CLICK'))
    S(m+'empty','&#AAAAAA&lNO OPEN FLIPS');S(m+'empty-lore',['&7Open Flips','','&#AAAAAAInformation','&fNobody has an open','&fflip right now.'])
    S(m+'prev',R+'&lPREVIOUS PAGE &7{page}/{pages}');S(m+'next',G+'&lNEXT PAGE &7{page}/{pages}')
    S(m+'sort',Y+'&lSORT');S(m+'sort-active',Y+'▶ &f{option}');S(m+'sort-inactive','&7▶ &f{option}')
    S(m+'create',G+'&lCREATE FLIP');S(m+'create-lore',lore(G,'New Flip',['&fPick a side and a bet.','&fMinimum: '+G+'{min}','&fMaximum: '+G+'{max}'],['Create']))
    S(m+'live',B+'&lLIVE FLIPS &7({count})');S(m+'live-lore',lore(B,'Spectate',['&fWatch flips that are','&fspinning right now.'],['View']))
    S(m+'stats',M+'&l{player}');S(m+'stats-lore',lore(M,'Your Stats',['&fBalance: '+G+'{balance}','&fWins: '+G+'{wins}','&fLosses: '+R+'{losses}','&fWinrate: '+Y+'{winrate}','&fProfit: {profit}','&fStreak: '+Y+'{streak} &7(best {best_streak})']))
    S(m+'top',Y+'&lLEADERBOARDS');S(m+'top-lore',lore(Y,'Best Players',['&fProfit, wins, biggest win,','&fbest streak and wagered.'],['View']))
    S(m+'history',B+'&lHISTORY');S(m+'history-lore',lore(B,'Your Flips',['&fYour last 45 flips.'],['View']))
    S(m+'broadcasts-on',B+'&lANNOUNCEMENTS');S(m+'broadcasts-off',B+'&lANNOUNCEMENTS')
    S(m+'broadcasts-lore',lore(B,'Settings',['&fShow or hide coinflip','&fannouncements in chat.'],['Toggle']))
    c='gui.create.'
    S(c+'amount',G+'&l{amount}');S(c+'amount-lore',lore(G,'Your Bet',['&fBalance: '+G+'{balance}','&fYou win: '+G+'{pot}']))
    S(c+'amount-lore-poor',['&7Your Bet','','&cNot enough money.','&fBalance: '+G+'{balance}'])
    S(c+'minus',R+'- {step}');S(c+'plus',G+'+ {step}');S(c+'min',Y+'&lMINIMUM &7({amount})');S(c+'half',Y+'&lHALF BALANCE');S(c+'double',Y+'&lDOUBLE');S(c+'all',Y+'&lALL IN')
    S(c+'all-lore',lore(Y,'Your Bet',['&fYour whole balance,','&fcapped at the max bet.'],['Select']))
    S(c+'selected',G+'▶ ');S(c+'random',B+'&lRANDOM');S(c+'cancel',R+'&lCANCEL');S(c+'confirm',G+'&lCONFIRM &7- '+G+'{amount}')
    S(c+'confirm-lore',lore(G,'New Flip',['&fSide: '+Y+'{side}','&fTax: '+Y+'{tax}% &fof the pot','&fYour money is held until','&fsomeone accepts or you cancel.'],['Confirm']))
    c='gui.confirm.'
    S(c+'accept',G+'&lCONFIRM &7- '+G+'{amount}');S(c+'accept-lore',lore(G,'Accept Flip',['&fYou win: '+G+'{pot}','&fYour side: '+Y+'{side}'],['Confirm']))
    S(c+'decline',R+'&lCANCEL');S(c+'opponent',M+'&l{player}');S(c+'opponent-lore',lore(M,'Opponent',['&fBet: '+G+'{amount}','&fTheir side: '+Y+'{side}']))
    c='gui.live.'
    S(c+'entry',M+'{player} &7vs '+M+'{opponent}');S(c+'entry-lore',lore(B,'Live Flip',['&fPot: '+G+'{pot}','&fWatching: '+Y+'{spectators}'],['Watch']))
    S(c+'empty','&#AAAAAA&lNOTHING IS SPINNING')
    c='gui.top.'
    S(c+'entry','{rank} '+M+'{player}');S(c+'entry-lore',lore(Y,'Leaderboard',['{value}','&fWins: '+G+'{wins}','&fLosses: '+R+'{losses}','&fWinrate: '+Y+'{winrate}','&fProfit: {profit}','&fBest streak: '+Y+'{best_streak}']))
    S(c+'empty-rank','&7#{rank} &#AAAAAAEmpty');S(c+'tab-active',Y+'▶ &f')
    c='gui.history.'
    S(c+'empty','&#AAAAAA&lNO FLIPS YET');S(c+'won',G+'&lWON &7- '+G+'+{amount}');S(c+'lost',R+'&lLOST &7- '+R+'-{amount}')
    S(c+'entry-lore',lore(B,'Your Flips',['&fOpponent: '+M+'{opponent}','&fBet: '+G+'{bet}','&fPayout: '+G+'{payout} &7(tax {tax})','&fCoin: '+Y+'{side}','&fDate: '+Y+'{date}']))
    c='gui.flip.'
    S(c+'player-name',M+'&l{player}');S(c+'player-lore',lore(M,'Player',['&fSide: '+Y+'{side}','&fBet: '+G+'{amount}']))
    S(c+'pot',G+'&lPOT &7- '+G+'{amount}');S(c+'pot-lore',lore(G,'Winner Takes All',[Y+'{tax}% &ftax is taken','&ffrom the pot.']))
    S(c+'winner',M+'{player} &7- '+Y+'{side}');S(c+'loser-mark','&7{player}');S(c+'title-lose',R+'&lYOU LOST');S(c+'subtitle-win',G+'{amount}');S(c+'subtitle-lose',M+'{player} &7won this one.')
    S('messages.prefix',B+'&lCOINFLIP &r&7» &f')
    h=d['messages']['help'];h['header']=Q('&8&m          &r '+B+'&lCOINFLIP &8&m          ');h['line']=Q(' '+Y+'{command} &7» &f{description}');h['footer']=Q(' &7Amounts: 500, 2.5k, 1m, half, all')
    o=io.StringIO();y.dump(d,o);return o.getvalue()
if __name__=='__main__':
    s=open('/home/claude/live/orig/CoinFlip/config.yml').read();r=run(s)
    open('/home/claude/live/new/CoinFlip/config.yml','w').write(r)
