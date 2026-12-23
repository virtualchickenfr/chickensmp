import sys; sys.path.insert(0,'/home/claude/art')
from mcs import *
TH=dict(emberreaper='molten',wardenbreaker='molten',cinder_fang='molten',warden_horns='molten',winterpiercer='frost',icebreaker='frost',blizzard_staff='frost',frostfang_crown='frost',voidreaper='void',riftblade='void',singularity='void',voidstring='void',trinity='any')
for n,t in TH.items():
    if os.path.exists(f'th/{n}.png'): continue
    s=reset((640,640),32,exposure=.2,bounces=3,look='AgX - Base Contrast'); s.view_settings.view_transform='Standard'; s.view_settings.look='None'; sky((.85,.92,1),.7)
    V=np.concatenate([f[0] for f in faces_of('chickensmp:relic/'+n)]); c=tuple((V.min(0)+V.max(0))/2); r=np.linalg.norm(V-np.array(c),axis=1).max()/16; crown=n in('warden_horns','frostfang_crown')
    M=RX(12) @ RY(-24) @ RZ(0 if crown else (-14 if n=='voidstring' else -32)) @ S(1/r)
    item('chickensmp:relic/'+n,M,glow=t,strength=1.5,center=c,rough=.4,metal=.2)
    camera((0,0,6),(0,0,0),lens=95); area((3,4,5),(0,0,0),3,(1,.97,.93),260); area((-4,1,3),(0,0,0),3,(.8,.9,1),90); area((-2,3,-4),(0,0,0),3,(.7,.85,1),320)
    render(f'th/{n}.png',True)
