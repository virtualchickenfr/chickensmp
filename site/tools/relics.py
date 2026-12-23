import sys; sys.path.insert(0,'/home/claude/art')
from mcs import *
TH=dict(emberreaper='molten',wardenbreaker='molten',cinder_fang='molten',warden_horns='molten',winterpiercer='frost',icebreaker='frost',blizzard_staff='frost',frostfang_crown='frost',voidreaper='void',riftblade='void',singularity='void',voidstring='void',trinity='any')
O='/home/claude/mainwt/site/static/relics/'
for n,t in TH.items():
    fs=faces_of('chickensmp:relic/'+n); V=np.concatenate([f[0] for f in fs]); U=np.concatenate([f[1] for f in fs]); tx={f[2] for f in fs}; assert len(tx)==1,tx; tx=tx.pop()
    c=(V.min(0)+V.max(0))/2; V=V-c; Q=V.reshape(-1,4,3); N=np.cross(Q[:,1]-Q[:,0],Q[:,3]-Q[:,0]); N/=np.linalg.norm(N,axis=1,keepdims=True)+1e-9
    b=struct.pack('<I',len(V))+(V*64).round().astype('<i2').tobytes()+(np.clip(U,0,1)*65535).round().astype('<u2').tobytes()
    b+=b'\0'*((4-len(b)%4)%4)+np.repeat((N*127).round().astype('i1'),4,0).tobytes(); open(O+n+'.bin','wb').write(b)
    im=Image.open(texfile(tx)); im.save(O+n+'.png',optimize=True); g=Image.open(glowmask(tx,t)); g=Image.fromarray(np.clip(np.array(im.convert('RGB')).astype(int)*(np.array(g).max(-1,keepdims=True)>0),0,255).astype(np.uint8)); g.save(O+n+'-glow.png',optimize=True)
    print(n,len(V)//4,len(b),im.size,V.max(0).round(1),(N@np.array([0,0,1])>.5).sum())
