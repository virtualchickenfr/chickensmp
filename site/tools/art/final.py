import sys; sys.path.insert(0,'/home/claude/art')
import mcs; from mcs import *; import post,os
for f in ('bosses','hero','duel','camp'): exec(open(f'/home/claude/art/{f}.py').read())
D,M=(2200,1238),(900,1350)
def go(name,build,res,spp=16):
    if os.path.exists(f'fin/{name}.npy'): return
    build(res,spp,res is M); bpy.context.scene.cycles.adaptive_threshold=.05; render(f'fin/{name}.png'); depthpass(f'fin/{name}')
def heroL(res,suf):
    if os.path.exists(f'fin/hero-xfg{suf}.png'): return
    p=res is M; fg,_=hero(res,16,p); s=bpy.context.scene; s.cycles.adaptive_threshold=.05
    show(fg,False)
    if not os.path.exists(f'fin/hero-bg{suf}.npy'): render(f'fin/hero-bg{suf}.png'); depthpass(f'fin/hero-bg{suf}')
    show(fg,True)
    for o in s.objects:
        if o.type=='MESH' and o not in fg: o.visible_camera=False
    render(f'fin/hero-fg{suf}.png',True); santahat(HF['head']); render(f'fin/hero-xfg{suf}.png',True)
_pl=player
def player(*a,**k):
    global HF
    r=_pl(*a,**k)
    if 'ChickenSMP_' in a[0]: HF=r[1]
    return r
heroL(D,''); heroL(M,'-m')
go('molten',warden,D); go('void',void,D); go('camp',lambda r,s,p: camp(r,s,p,True),D); go('duel',duel,D)
go('molten-m',warden,M); go('void-m',void,M); go('camp-m',lambda r,s,p: camp(r,s,p,True),M); go('duel-m',duel,M)
go('campw',lambda r,s,p: camp(r,s,p,False),D); go('campw-m',lambda r,s,p: camp(r,s,p,False),M)
print('ALL DONE',flush=True)
