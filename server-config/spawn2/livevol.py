import sys,json,numpy as np,zlib
src=open('/home/claude/chickensmp/server-config/spawn2/cmpw.py').read();src=src[:src.index('def blocks')]
exec(src)
W,H,L=400,224,400;C,G=200,86
v=np.zeros((W,H,L),np.uint16);pal={'minecraft:air':0}
for rx in(0,-1):
  for rz in(0,-1):
    for i,c in chunks(f'/tmp/sp2/Spawn2__region__r.{rx}.{rz}.mca'):
        cx,cz=c['xPos'],c['zPos']
        for q in c['sections']:
            b=q.get('block_states')
            if not b: continue
            ids=[]
            for e in b['palette']:
                n=e['Name'];pr=e.get('Properties')
                if pr:n+='['+','.join(f'{k}={w}' for k,w in sorted(pr.items()))+']'
                ids.append(pal.setdefault(n,len(pal)))
            ids=np.array(ids,np.uint16)
            if 'data' not in b: a=np.full(4096,ids[0],np.uint16)
            else:
                bits=max(4,(len(ids)-1).bit_length());per=64//bits;d=np.array(b['data'],np.uint64)
                idx=((d[:,None]>>(np.arange(per,dtype=np.uint64)*np.uint64(bits)))&np.uint64((1<<bits)-1)).ravel()[:4096].astype(int);a=ids[idx]
            a=a.reshape(16,16,16).transpose(2,0,1) # x,y,z
            X,Y,Z=cx*16+C,q['Y']*16-64+G,cz*16+C
            if X<0 or Z<0 or X+16>W or Z+16>L: continue
            y0=max(0,-Y);y1=min(16,H-Y)
            if y1<=y0: continue
            v[X:X+16,Y+y0:Y+y1,Z:Z+16]=a[:,y0:y1,:]
import os;os.makedirs('/tmp/sp2/out',exist_ok=True);np.save('/tmp/sp2/out/vol.npy',v);json.dump(list(pal),open('/tmp/sp2/out/pal.json','w'));print(len(pal),(v>0).sum())
