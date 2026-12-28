import re,json,collections
def norm(o):
    if isinstance(o,dict) and 'data' in o and o.get('type')=='custom_data': o={**o,'data':json.dumps(o['data'],sort_keys=True)}
    if isinstance(o,dict): return {k:norm(v) for k,v in o.items() if k not in('sender','senderUuid','salt','timestamp','signature','globalIndex','index','previousMessages')}
    if isinstance(o,list):
        l=[norm(x) for x in o]
        if l and all(isinstance(x,dict) and 'type' in x and 'data' in x for x in l) or l and all(isinstance(x,int) for x in l): l.sort(key=lambda x: re.sub(r'-?\d+','#',json.dumps(x,sort_keys=True)))
        return l
    return o
def n(l):
    t,_,j=l.partition(' ')
    try: j=json.dumps(norm(json.loads(j)),sort_keys=True,ensure_ascii=False)
    except Exception: pass
    return t+' '+re.sub(r'-?\d+','#',re.sub(r'"(type|itemId|t)": (\d+)',r'"\1": id\2',j))
def load(s):
    d=collections.OrderedDict(); k=None; t=[]
    for l in open(f'/tmp/cmp-{s}.txt'):
        l=l.rstrip('\n')
        if l.startswith('### '): k=l; d.setdefault(k,[])
        elif l.startswith('TAB'): t.append(l)
        elif k: d[k].append(n(l))
    return d,t
K=lambda l:' '.join(sorted(re.findall(r'"(?:[^"\\\\]|\\\\.)*"|id\d+',l)))
a,ta=load('A'); b,tb=load('B'); same=diff=0
def text(l): return l.split(' ')[0]+' '+' '.join(re.findall(r'"(?:text|translate|soundName|)": \{"type": "string", "value": "([^"]*)"',l))[:230]
for k in a:
    x,y=a[k],b.get(k,['fehlt']); N='quests are available'
    x=[l for l in x if N not in l and l[:12]!='sound_effect' or 'villager' in l]; y=[l for l in y if N not in l and l[:12]!='sound_effect' or 'villager' in l]
    if sorted(map(K,x))==sorted(map(K,y)): same+=1; continue
    ka,kb=set(map(K,x)),set(map(K,y)); x=[l for l in x if K(l) not in kb]; y=[l for l in y if K(l) not in ka]
    if x==y: same+=1; continue
    diff+=1; print(k)
    cx,cy=collections.Counter(x),collections.Counter(y)
    for l in (cx-cy): print('  A',text(l))
    for l in (cy-cx): print('  B',text(l))
print('gleich',same,'verschieden',diff,'ohne Antwort',sum(not v for v in a.values()))
print('TAB gleich',ta==tb,len(ta)); [print(x[:200]) for x in sorted(set(ta)^set(tb))]
import sys
if len(sys.argv)>1:
    for k in sys.argv[1:]:
        for x,y in zip(sorted(a[k]),sorted(b[k])):
            if x!=y:
                i=next(i for i in range(min(len(x),len(y))) if x[i]!=y[i]); print(k,'\n  A',x[max(0,i-150):i+150],'\n  B',y[max(0,i-150):i+150])
