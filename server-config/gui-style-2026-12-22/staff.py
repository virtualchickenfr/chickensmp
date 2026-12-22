import sys;sys.path.insert(0,'/home/claude/live/work')
from rest import *
def white(l): # &7label: value -> white label
    return re.sub(r'^&7(?=[A-Z])','&f',l)
def antilag(d,S):
    m='messages.'
    S(m+'prefix',B+'&lANTILAG &r&7» &f')
    S(m+'help.header','&8&m          &r '+B+'&lANTILAG &8&m          ');S(m+'help.line','  '+Y+'{command} &7» &f{description}')
    g=d['gui']
    def walk(x):
        for k in list(x):
            v=x[k]
            if isinstance(v,dict): walk(v)
            elif isinstance(v,list):
                x[k]=type(v)([Q(re.sub(r'^&8» ','&7» ',white(re.sub(r'&([a-z#])',r'&\1',str(i))))) for i in v])
    walk(g)
    S('gui.back',R+'&lBACK');S('gui.close',R+'&lCLOSE')
t=recolor_text(load('ChickenSMPAntiLag/config.yml'))
rp=[('  back: "&7« Back"','  back: "'+R+'&lBACK"'),('  close: "&cClose"','  close: "'+R+'&lCLOSE"'),('"&8AntiLag &7» &8Lag Scanner"','"&8'+sc('Lag Scanner')+'"'),('"&8AntiLag &7» &8Chunk {x}, {z}"','"&8'+sc('Chunk')+' {x}, {z}"'),
('prefix: "'+Y+'&lANTILAG','prefix: "'+B+'&lANTILAG'),('&lChickenSMP AntiLag&r','&lANTILAG'),('&lAntiLag&r &8» &7TPS &f{tps} &8| &7MSPT &f{mspt}','&lANTILAG &r&7» &fTPS '+Y+'{tps} &7| &fMSPT '+Y+'{mspt}'),
('"  '+Y+'{command} &8- &7{description}"','"  '+Y+'{command} &7» &f{description}"'),
(Y+'Left-click: &7teleport',click(Y,'Teleport','LEFT-CLICK')),(Y+'Right-click: &7chunk settings',click(Y,'Open','RIGHT-CLICK')),(Y+'Click twice',click(Y,'Continue')),
(R+'&lClick again to confirm!',click(G,'Confirm')),(Y+'Click to turn OFF for this chunk',click(R,'Turn Off')),(Y+'Click to turn ON again',click(G,'Turn On')),
('&fClear','&fClear')]
for a,b in rp: t=t.replace(a,b)
# titles of gui items in capitals
def up(m): return m[1]+m[2].upper()+m[3]
i=t.index('\ngui:');h,gt=t[:i],t[i:]
gt=re.sub(r'(: "&#[0-9A-F]{6}&l|: "&f&l)([A-Za-z /]+)(")',up,gt).replace('border: "&f&l','border: "'+B+'&l').replace('tp: "&#FC00E3&l','tp: "'+B+'&l')
gt='\n'.join(re.sub(r'(- "|  )&7(?=[A-Z][A-Za-z ().0-9]*: )',r'\1&f',l) for l in gt.split('\n'))
gt=re.sub(r'- "&7([^"{]*)"',r'- "&f\1"',gt)
gt=re.sub(r'(- "&f[A-Z][^":]*: )&f(?=\{)',r'\1'+Y,gt).replace('&8» &f{total','&7» '+Y+'{total').replace('} &7freezes','} &ffreezes').replace('} &7blocks broken','} &fblocks broken').replace('} &7entities','} &fentities').replace('} &7spawns','} &fspawns').replace(' &8| &7MSPT: &f',' &7| &fMSPT: '+Y)
save('ChickenSMPAntiLag/config.yml',h+gt)
# ---------------------------------------------------------------- ChickenSMPAC
t=recolor_text(load('ChickenSMPAC/messages.yml'))
t=t.replace('"'+B+'&lCHICKENSMP AC&r"','"'+R+'&lCHICKENSMP"')
rp=[('"&8Punish » &c{player}"','"&8'+sc('Punish')+' {player}"'),('"&8History » &c{player}"','"&8'+sc('History')+' {player}"'),('"&8Alts » &c{player} &8({count})"','"&8'+sc('Alts')+' {player} ({count})"'),('"&8Open Reports"','"&8'+sc('Open Reports')+'"'),
('"&8Refund » &c{player}"','"&8'+sc('Refund')+' {player}"'),('"&8Refund » &c{player} &8» {cause}"','"&8{player} {cause}"'),('"&8{player} &8» {cause}"','"&8{player} {cause}"'),
('back: "'+Y+'« Back"','back: "'+R+'&lBACK"'),('prev: "'+Y+'« Previous page &8({page}/{pages})"','prev: "'+R+'&lPREVIOUS PAGE &7({page}/{pages})"'),('next: "'+Y+'Next page » &8({page}/{pages})"','next: "'+G+'&lNEXT PAGE &7({page}/{pages})"'),
('click: "'+Y+'▶ Click to select"','click: "'+click(Y,'Select')+'"'),('confirm: "'+G+'&l▶ CLICK AGAIN TO CONFIRM"','confirm: "'+click(G,'Confirm')+'"'),('locked: "&c✖ No permission"','locked: "'+R+'✖ &fNo permission"'),
('name: "'+Y+'&lView History"','name: "'+B+'&lVIEW HISTORY"'),('name: "'+R+'&lClose"','name: "'+R+'&lCLOSE"'),('&lSilent: ON','&lSILENT ON'),('&lSilent: OFF','&lSILENT OFF'),
('filter: "'+B+'&lFilter"','filter: "'+B+'&lFILTER"'),('filter-active: "'+G+'▶ {option}"','filter-active: "'+B+'▶ &f{option}"'),('filter-inactive: "&7  {option}"','filter-inactive: "&7▶ &f{option}"'),
('"&8Left-click: next  Right-click: previous"','"'+click(B,'Change')+'"'),('"'+Y+'&lSort: Newest first"','"'+Y+'&lSORT &7- '+Y+'Newest first"'),('"'+Y+'&lSort: Oldest first"','"'+Y+'&lSORT &7- '+Y+'Oldest first"'),('"&8Click to toggle"','"'+click(Y,'Change')+'"'),
('"&c⇧ Shift + Right-click to revoke"','"'+click(R,'Revoke','SHIFT-RIGHT-CLICK')+'"'),('"'+Y+'Click to view history"','"'+click(Y,'View')+'"'),
('"'+Y+'Left-click &7teleport"','"'+click(B,'Teleport','LEFT-CLICK')+'"'),('"'+G+'Right-click &7resolve"','"'+click(G,'Resolve','RIGHT-CLICK')+'"'),('"&cShift-click &7punish"','"'+click(R,'Punish','SHIFT-CLICK')+'"'),
('"'+Y+'Click to browse"','"'+click(Y,'View')+'"'),('"'+Y+'Click to view"','"'+click(Y,'View')+'"'),
('&lReplace"','&lREPLACE"'),('&lCLICK AGAIN TO CONFIRM"','&lCLICK AGAIN TO CONFIRM"'),('&lGive out"','&lGIVE OUT"'),('&lTeleport to location"','&lTELEPORT"'),(P+'&lShow ender chest"',B+'&lSHOW ENDER CHEST"'),('&lShow inventory"','&lSHOW INVENTORY"'),
('&8[&#FC00E3&lSTAFF&8] '+M+'{player}&8: &#FC00E3{message}',B+'&lSTAFF &r&7» '+M+'{player}&7: &f{message}'),('&8['+R+'&lBROADCAST&8] &f{message}',B+'&lBROADCAST &r&7» &f{message}'),
('&8['+Y+'Spy&8] &7{player}',B+'&lSPY &r&7» '+M+'{player}'),('&#FC00E3PM&7','&7PM&7'),
('&lHistory &8» ','&lHISTORY &r&7» '),('&lIssued by ','&lISSUED BY '),('&lActive Bans ','&lACTIVE BANS '),('&lPlayer Check&r &8» ','&lPLAYER CHECK &r&7» '),('&lReport &8#','&lREPORT &7#'),('"'+Y+'&lReports &8(&7{total} open, page {page}/{pages}&8)"','"'+Y+'&lREPORTS &7({total} open, page {page}/{pages})"'),
('No open reports!','No open reports.'),('&cSlow down! Wait '+Y+'{seconds}s&c.','&7Please wait '+Y+'{seconds}s&7.')]
for a,b in rp:
    if a not in t: print('AC missing',a[:70])
    t=t.replace(a,b)
out=[]
for l in t.split('\n'):
    if l.lstrip().startswith('#'): out.append(l);continue
    l=re.sub(r'(- "|  )&7(?=[A-Z][A-Za-z ]*: )',r'\1&f',l)
    l=re.sub(r'(- "&f[A-Z][A-Za-z ]*: )&f(?=\{)',r'\1'+Y,l)
    l=re.sub(r'&8(#\{id\}|\||»|\()',r'&7\1',l);l=l.replace('&8)','&7)')
    l=re.sub(r'(&fUsage: )&f(?=/)',r'\1'+Y,l)
    out.append(l)
save('ChickenSMPAC/messages.yml','\n'.join(out))
t=recolor_text(load('ChickenSMPAC/config.yml'))
t=re.sub(r'(display: "&#[0-9A-F]{6}&l|display: "&f&l)([^"]+)"',lambda m:m[1].replace('&f&l',B+'&l').replace(P,O)+m[2].upper()+'"',t);save('ChickenSMPAC/config.yml',t)
