import re,yaml,glob
mods=open('/home/claude/mainwt/core-plugin/modules.txt').read().split(); S=set(mods)
Y={}
for m in mods: Y[m]=yaml.safe_load(open(f'x/{m}/plugin.yml'))
allp={}
import os
for d in os.listdir('x'):
    p=f'x/{d}/plugin.yml'
    if os.path.exists(p): allp[d]=yaml.safe_load(open(p))
labels=set()
for m in mods:
    for c,v in (Y[m].get('commands') or {}).items():
        labels.add(c.lower()); al=(v or {}).get('aliases') or []
        for x in ([al] if isinstance(al,str) else al): labels.add(str(x).lower())
own={}
for l in open('/tmp/ord.txt'):
    q=re.match(r'\s*(\S+)\s+(\S+)\s+(\S+)\s+\[([^\]]*)\] \| perm=',l)
    if q and 'hidden-by-filter' in l:
        for x in q[4].split(', '):
            if x: own[x]=q[2]
print('labels',len(labels),'ohne Eintrag live:',sorted(labels-set(own)))
out=[]
for x in sorted(labels):
    o=own.get(x)
    if not o or o=='server': print('server/none',x,o); continue
    if o not in S: print('fremd',x,o)
    out.append(f'{x} {o} {x}')
open('/home/claude/mainwt/core-plugin/commands.txt','w').write('\n'.join(out)+'\n')
soft=set()
for m in mods:
    for k in('depend','softdepend'):
        v=Y[m].get(k) or []
        soft|=set([v] if isinstance(v,str) else v)
print('perms doppelt:'); seen={}
for d,y in allp.items():
    for p in (y.get('permissions') or {}): seen.setdefault(p,[]).append(d)
for p,d in seen.items():
    if len(d)>1 and set(d)&S: print(' ',p,d)
soft-=S
soft-={'Tidal'} # nur zur Laufzeit benutzt; so bleibt Tidal sicher hinter EconomyCore
print('soft',sorted(soft))
for d,y in allp.items():
    if d in S: continue
    dep=set()
    for k in('depend','softdepend','loadbefore'):
        v=y.get(k) or []; v=set([v] if isinstance(v,str) else v)
        if v&S: print('  extern',d,k,v&S, 'ZYKLUS' if d in soft else '')
open('/home/claude/mainwt/core-plugin/src/main/resources/plugin.yml','w').write(f"""name: ChickenSMPCore
version: ${{project.version}}
main: net.chickensmp.core.Core
api-version: '1.21'
author: ChickenSMP
description: All small ChickenSMP plugins in one jar
softdepend: [{', '.join(sorted(soft))}]
loadbefore: [ChickenSMPNewYear, ChickenSMPAdmin, ChickenSMPWebAdmin]
commands:
  chickencore:
    description: Shows which modules are running
    usage: /chickencore [all]
    permission: chickensmp.core
permissions:
  chickensmp.core:
    default: op
""")
