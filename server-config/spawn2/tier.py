"""tier leaderboard on the free spot east of the square: changes against the live world -> setblock commands"""
import sys,json,numpy as np
sys.path.insert(0,'/home/claude/spawn2')
import base,arch
from base import V
live=np.load('/tmp/sp2/out/vol.npy');pal=json.load(open('/tmp/sp2/out/pal.json'))
ids=np.array([V.id(p[10:]) for p in pal]);V.v[:]=ids[live];old=V.v.copy()
X,Z=22,24
import inspect
src=inspect.getsource(arch.board).replace('W2 = w + 3','W2 = w + 2');exec(src,arch.__dict__)  # shorter roof: the market gate is next to it
fr=arch.board(X,Z,1,3,2,6)
hit=[]
for x,y,z in np.argwhere(V.v!=old):
    o=V.palette[old[x,y,z]]
    if o!='minecraft:air' and y>base.G: hit.append((x-200,y-86,z-200,o[10:],V.palette[V.v[x,y,z]][10:]));V.v[x,y,z]=old[x,y,z]
print('kept',hit)
mine=V.v!=old
base.finish()
V.v[~mine]=old[~mine]
ch=np.argwhere(V.v!=old);print(len(ch),ch.min(0)-[200,86,200],ch.max(0)-[200,86,200])
json.dump([[int(x-200),int(y-86+64),int(z-200),V.palette[old[x,y,z]],V.palette[V.v[x,y,z]]] for x,y,z in ch],open('/tmp/sp2/tier.json','w'))
import os;os.makedirs('/tmp/sp2/o2',exist_ok=True);np.save('/tmp/sp2/o2/vol.npy',V.v);json.dump(V.palette,open('/tmp/sp2/o2/pal.json','w'))
