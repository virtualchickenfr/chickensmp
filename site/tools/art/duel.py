def duelvol():
    global _dv
    try: return _dv
    except NameError: pass
    _dv=load_region('/home/claude/webw/shotworld/region',(5950,46,7756,6062,112,7850)); v,pal,o=_dv; kill=np.array([any(k in q for k in ('leaves','_log','fern','short_grass','tall_grass','sweet_berry')) for q in pal]); X,Z=np.meshgrid(np.arange(v.shape[0])+o[0]-6005,np.arange(v.shape[2])+o[2]-7824,indexing='ij'); near=(X**2+Z**2)<17**2; m=kill[v]&near[:,None,:]; v[m]=0; sn=np.array([q.startswith('minecraft:snow[') for q in pal]); fl=np.array([block(q)[1] for q in pal]); b=np.zeros_like(v,bool); b[:,1:]=fl[v[:,:-1]]; v[sn[v]&~b&near[:,None,:]]=0; return _dv
def ground(vol,x,z):
    v,pal,o=vol; full=np.array([block(s)[1] and 'leaves' not in s and 'log' not in s for s in pal]); c=full[v[int(math.floor(x))-o[0],:,int(math.floor(z))-o[2]]]; h=o[1]+len(c)-1-int(np.argmax(c[::-1]))
    s=pal[v[int(math.floor(x))-o[0],h+1-o[1],int(math.floor(z))-o[2]]]; return h+1+(int(s.split('layers=')[1].split(',')[0].rstrip(']'))/8 if 'layers=' in s else 0)
def duel(res,spp,portrait=False):
    s=reset(res,spp,exposure=.25,bounces=4,look='AgX - Medium High Contrast'); vol=duelvol()
    world(vol,tint=dict(TINT,grass=(.42,.62,.50),leaves=(.22,.36,.22)))
    sky((.62,.78,1.0),.85); sun((-.55,-.62,-.55),(1,.86,.70),3.2,2)
    A=(6004.2,0,7825.0); B=(6006.7,0,7825.5); ga=ground(vol,A[0],A[2]); gb=ground(vol,B[0],B[2]); print('ground',ga,gb)
    # Fuzed_d jumps in from the left, CarbonCPVP blocks
    p1,f1=player('skins/Fuzed_d.png',(A[0],ga+.75,A[2]),yaw=-90+8,pose=dict(rarm=(150,0,-10),relbow=22,larm=(-40,0,28),lelbow=40,rleg=(-35,0,4),rknee=60,lleg=(48,0,-4),lknee=70,head=(16,14,0),body=(14,-16,0)),obj='fuzed')
    w1=place('chickensmp:relic/riftblade','void',f1['rhand'].translation,(0,.62,.78),(1,.1,.0),frame=f1['root'],grip=(8,-10,8),size=.72,strength=3)
    p2,f2=player('skins/CarbonCPVP.png',(B[0],gb,B[2]),yaw=90-10,pose=dict(rarm=(112,30,0),relbow=30,larm=(80,-34,0),lelbow=60,rleg=(-34,0,8),rknee=22,lleg=(34,0,-8),lknee=30,head=(-24,-16,0),body=(-8,14,0),root=(0,0,0,0,-1.6,0)),obj='carbon')
    w2=place('chickensmp:relic/cinder_fang','molten',f2['rhand'].translation,(.75,.6,.2),(.2,0,1),frame=f2['root'],grip=(8,-10,8),size=.72,strength=3)
    area((6004.5,ga+3.2,7829.6),(6005,ga+1.4,7825.2),2.2,(1,.95,.9),150)
    mid=((A[0]+B[0])/2,ga+1.9,A[2])
    if portrait: camera((6003.5,ga+.42,7831.6),(6005.39,ga+2.2,7825),lens=33)
    else: camera((6003.5,ga+.42,7831.6),(6003.75,ga+2.05,7825),lens=27)
    return p1+[w1]+p2+[w2],mid
def duelgrade(p,out):
    a=post.load(p+'.png'); z=np.load(p+'.npy'); z=np.where(z<=0,1e3,z); a=post.fog(a,z,14,110,(.80,.88,.97),.88,.8); a=post.bloom(a,.86,.35); post.save(out,post.grade(a,1.10,1.08,1.0,.12))
