import sys, json; sys.argv=['x']; src=open('/tmp/s2/cmpw.py').read().split('tot=[]')[0]; exec(src)
def st(c):
    r={}
    for q in c['sections']:
        b=q.get('block_states')
        if not b: continue
        p=[e['Name'][10:]+('['+','.join(f'{k}={v}' for k,v in sorted(e['Properties'].items()))+']' if 'Properties' in e else '') for e in b['palette']]
        if 'data' not in b: r[q['Y']]=[p[0]]*4096; continue
        bits=max(4,(len(p)-1).bit_length()); per=64//bits; m=(1<<bits)-1; o=[]
        for w in b['data']:
            for k in range(per):
                if len(o)<4096: o.append(p[(w>>(bits*k))&m])
        r[q['Y']]=o
    return r
def diff(new,old):
    out=[]
    for f in ('-1.-1','-1.0','0.-1','0.0'):
        A=dict(chunks(f'{new}/r.{f}.mca')); B=dict(chunks(f'{old}/r.{f}.mca'))
        for i in A:
            a=st(A[i]); b=st(B[i]) if i in B else {}; cx,cz=A[i]['xPos'],A[i]['zPos']
            for y in set(a)|set(b):
                u=a.get(y,['air']*4096); w=b.get(y,['air']*4096)
                if u==w: continue
                for k in range(4096):
                    if u[k]!=w[k]: out.append([cx*16+(k&15),y*16+(k>>8)-64,cz*16+((k>>4)&15),w[k],u[k]])
    return out
def ents(d):
    c={}
    for f in ('-1.-1','-1.0','0.-1','0.0'):
        for i,q in chunks(f'{d}/r.{f}.mca'):
            for e in q.get('Entities',[]): c[e['id']]=c.get(e['id'],0)+1
    return c
D=diff('/tmp/s2/mch/region','/tmp/s2/unz3/Spawn2/region'); import collections; T=[q for q in D if -12<=q[0]<=26 and -10<=q[2]<=22 and q[1]>=0 and (q[2]<=-5 or q[0]>=24 and 6<=q[2]<=22)]; print(len(D),'in the torii boxes different:',len(T),T[:12])

