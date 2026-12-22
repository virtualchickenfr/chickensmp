import yaml,json,glob,re,sys
R=sys.argv[1] if len(sys.argv)>1 else '/home/claude/live/orig'
s=yaml.load(open(R+'/EconomyCore/economy/shop/shop.yml'),Loader=yaml.BaseLoader);w=yaml.load(open(R+'/EconomyCore/economy/worth/worth.yml'),Loader=yaml.BaseLoader)
mult=float(w.get('MULTIPLIER',1));worth={}
for c,v in w['TYPE'].items():
    for k,p in v.items(): worth[k]=float(p)*mult
buy={}
for m,v in s.items():
    if m.endswith('-MENU') and v.get('CURRENCY')=='MONEY':
        for k,i in v.items():
            if isinstance(i,dict) and i.get('GIVE-ITEM')=='true' and 'POTION-TYPE' not in i and 'ENCHANTMENTS' not in i: buy[i['MATERIAL']]=float(i['PRICE-PER-UNIT'])
tags={}
def tag(t):
    t=t.replace('#','').replace('minecraft:','')
    if t in tags: return tags[t]
    d=json.load(open(f'/home/claude/gui/van/data/minecraft/tags/item/{t}.json'));o=[]
    for x in d['values']:
        x=x if isinstance(x,str) else x['id'];o+= tag(x) if x[0]=='#' else [x.replace('minecraft:','').upper()]
    tags[t]=o;return o
def ing(x):
    if isinstance(x,list): return [a for i in x for a in ing(i)]
    return tag(x) if x[0]=='#' else [x.replace('minecraft:','').upper()]
rec=[]
for f in glob.glob('/home/claude/gui/van/data/minecraft/recipe/*.json'):
    r=json.load(open(f));t=r['type']
    if t.endswith('crafting_shaped'): need=[ing(r['key'][c]) for row in r['pattern'] for c in row if c!=' ']
    elif t.endswith('crafting_shapeless'): need=[ing(i) for i in r['ingredients']]
    elif t.split(':')[1] in('smelting','stonecutting'): need=[ing(r['ingredient'])]
    else: continue
    res=r['result'];rec.append((res['id'].replace('minecraft:','').upper(),res.get('count',1),need,t))
cost=dict(buy);how={k:'shop' for k in buy}
for _ in range(12):
    ch=False
    for o,n,need,t in rec:
        try: c=sum(min(cost[i] for i in g if i in cost) for g in need)/n
        except ValueError: continue
        if c<cost.get(o,1e18)-1e-9: cost[o]=c;how[o]=t.split(':')[1]+' '+'+'.join(sorted({min((i for i in g if i in cost),key=cost.get) for g in need}));ch=True
    if not ch: break
L=[(worth[k]*3/c,k,c,worth[k],how[k]) for k,c in cost.items() if k in worth and worth[k]*3>c]
for r,k,c,v,h in sorted(L,reverse=True): print(f'{k:28} Kosten {c:9.2f}  /sell {v:8.2f}  x3 {v*3:8.2f}  {h}')
print(len(L),'Schleifen');print({k:(v,worth.get(k)) for k,v in buy.items()})
