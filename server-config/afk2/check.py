"""can anybody get out of the crater? and what can be reached on foot from the arrival deck"""
import numpy as np, json
from scipy import ndimage
v=np.load('/home/claude/spawn2/out/vol.npy');p=[q[10:] for q in json.load(open('/home/claude/spawn2/out/pal.json'))]
soft=('air','water','light[','short_grass','fern','tall_grass','pink_petals','moss_carpet','cave_vines','hanging_roots','spore','glow_lichen','sea_pickle','seagrass','lily','lantern','candle','amethyst_cluster','large_ameth','medium_ameth','small_ameth','azure','tulip','white_t','pink_t','oxeye','allium','bush','iron_chain','leaf_l','potted','button','big_drip','lily_of','red_carpet','stone_button','white_wall','vine')
P=np.array([q=='air' or q.startswith(soft) for q in p]);S=P[v]
C,G=200,86;S2=S.copy();S2[:,G+72:,:]=False;lab,n=ndimage.label(S2);L=lab[-33+C,1+G,0+C];R=(lab==L)
X,Z=np.meshgrid(np.arange(400)-C,np.arange(400)-C,indexing='ij');r=np.hypot(X,Z)
out=R&(r>52)[:,None,:]; print('cells inside',int(R.sum()),'| cells outside the wall reached:',int(out[:, :G+74, :].sum()))
if out[:, :G+74,:].any(): q=np.argwhere(out[:, :G+74,:]);print(q[:5]-[C,G,C])
# on foot: stand on solid, 2 high free, step up 1, fall up to 30, water = swim
solid=~S;W=np.array([q.startswith('water') or 'waterlogged=true' in q for q in p])[v]
st=np.zeros_like(S);st[:,1:-1,:]=S[:,1:-1,:]&S[:,2:,:]&(solid[:,:-2,:]|W[:,1:-1,:]|W[:,:-2,:])
seen=np.zeros_like(st);q=[(-33+C,1+G,0+C)];seen[q[0]]=1
while q:
    nq=[]
    for x,y,z in q:
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            X_,Z_=x+a,z+b
            if not(0<X_<399 and 0<Z_<399):continue
            for dy in(1,0,-1,-2,-3,-4,-5,-6,-8,-10):
                Y=y+dy
                if st[X_,Y,Z_] and (dy<1 or S[x,y+2,z]):
                    if not seen[X_,Y,Z_]:seen[X_,Y,Z_]=1;nq.append((X_,Y,Z_))
                    break
    q=nq
for k,(x,y,z) in {'island':(5-7,2,-17+3),'bridge east':(44,1,-6),'behind waterfall':(44,1,4),'north path':(3,1,-34),'pools':(-26,2,-36),'south path':(14,1,36),'tea house':(-13,1,33)}.items():
    b=seen[x+C-2:x+C+3,y+G-3:y+G+5,z+C-2:z+C+3];print(f'{k:18}','ok' if b.any() else 'NOT REACHED')
low=seen&W; print('highest reachable on foot', int(np.argwhere(seen)[:,1].max()-G))
# from the water back to land
