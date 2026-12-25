import struct, zlib, io, sys
def nbt(b):
    f=io.BytesIO(b); rd=f.read
    def s(): return rd(struct.unpack('>H',rd(2))[0]).decode('utf8','replace')
    def v(t):
        if t==1: return struct.unpack('>b',rd(1))[0]
        if t==2: return struct.unpack('>h',rd(2))[0]
        if t==3: return struct.unpack('>i',rd(4))[0]
        if t==4: return struct.unpack('>q',rd(8))[0]
        if t==5: return struct.unpack('>f',rd(4))[0]
        if t==6: return struct.unpack('>d',rd(8))[0]
        if t==7: return rd(struct.unpack('>i',rd(4))[0])
        if t==8: return s()
        if t==9: k=rd(1)[0]; n=struct.unpack('>i',rd(4))[0]; return [v(k) for _ in range(n)]
        if t==10:
            o={}
            while True:
                k=rd(1)[0]
                if k==0: return o
                n=s(); o[n]=v(k)
        if t==11: n=struct.unpack('>i',rd(4))[0]; return struct.unpack(f'>{n}i',rd(4*n))
        if t==12: n=struct.unpack('>i',rd(4))[0]; return struct.unpack(f'>{n}Q',rd(8*n))
    t=rd(1)[0]; s(); return v(t)
def chunks(p):
    d=open(p,'rb').read()
    for i in range(1024):
        o=int.from_bytes(d[4*i:4*i+3],'big')*4096
        if o: n=int.from_bytes(d[o:o+4],'big'); yield i, nbt(zlib.decompress(d[o+5:o+4+n]))
def blocks(c):
    r={}
    for q in c['sections']:
        b=q.get('block_states')
        if not b: continue
        p=[e['Name'][10:]+(str(sorted(e['Properties'].items())) if 'Properties' in e else '') for e in b['palette']]
        if 'data' not in b: r[q['Y']]=[p[0]]*4096; continue
        bits=max(4,(len(p)-1).bit_length()); per=64//bits; m=(1<<bits)-1; o=[]
        for w in b['data']:
            for k in range(per):
                if len(o)<4096: o.append(p[(w>>(bits*k))&m])
        r[q['Y']]=o
    return r
tot=[]
for f in ('-1.-1','-1.0','0.-1','0.0'):
    A={i:c for i,c in chunks(f'/tmp/s2/live/{f}.mca')}; B={i:c for i,c in chunks(sys.argv[1]+f'/r.{f}.mca')}
    for i in sorted(set(A)|set(B)):
        if i not in A or i not in B: tot.append((f,i,'chunk only in', 'live' if i in A else 'mine')); continue
        a,b=blocks(A[i]),blocks(B[i]); cx,cz=A[i]['xPos'],A[i]['zPos']
        for y in set(a)|set(b):
            u=a.get(y,['air']*4096); w=b.get(y,['air']*4096)
            if u==w: continue
            for k in range(4096):
                if u[k]!=w[k]: tot.append((cx*16+(k&15), y*16+(k>>8), cz*16+((k>>4)&15), w[k], '->', u[k]))
print(len(tot)); [print(t) for t in tot[:60]]
