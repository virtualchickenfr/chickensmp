def hero(res,spp,portrait=False):
    global SC
    s=reset(res,spp,exposure=.15,bounces=4); MATCFG['glow']=.55
    world(load_dgn('frostfang_caverns',(100,12,580,200,110,652)))
    sky((.03,.10,.32),.07)
    gx=146.6
    b,W=boss('frost',(gx,27.4,616.2),yaw=180+6,scale=1.82,pose=dict(arm_r=(-64,0,-10),staff=(58,0,6),arm_l=(-22,0,26),head=(26,4,3),torso=(7,0,0)))
    P=(148.05,28,604.55)
    pl,fr=player('skins/ChickenSMP_.png',P,yaw=180-14,pose=dict(rarm=(20,12,-10),relbow=112,larm=(-4,0,-20),lelbow=30,rleg=(10,0,8),lleg=(-10,0,-9),rknee=4,lknee=10,head=(-4,12,0),body=(2,-6,0)))
    h=place('chickensmp:relic/emberreaper','molten',fr['rhand'].translation,(-.10,.95,-.42),(0,.2,1),frame=fr['root'],grip=(8,3,8),size=.92)
    if portrait: camera((149.5,28.7,600.3),(147.75,31.1,606),lens=25)
    else: camera((150.3,28.8,600),(149.75,30.0,606),lens=27)
    area((150.6,30.5,600.6),(148,29.3,604.5),1.1,(1,.90,.80),85)
    area((147,43,634),(147,30,612),8,(.22,.58,1),4200)
    area((142.5,33,609.5),(148,29.5,604.5),1.6,(.28,.62,1),260)
    area((153.5,34,611),(148,29.5,604.5),1.6,(.28,.62,1),190)
    area((149,46,606),(147,36,616),4,(.35,.68,1),900)
    return pl+[h],b
def herograde(p,out,glow=(.62,.30)):
    a=post.load(p+'.png'); z=np.load(p+'.npy'); z=np.where(z<=0,1e3,z); h,w=z.shape; y,x=np.mgrid[0:h,0:w].astype(np.float32)
    g=np.exp(-(((x/w-glow[0])/.34)**2+((y/h-glow[1])/.55)**2))
    a=a[...,:3]*(1-np.clip((z-13)/10,0,1)*(1-g)*.62)[...,None]; a=post.fog(a,z,14,46,(.05,.17,.40),.5,1.2); k=np.clip((z-17)/22,0,1)*g*.5; a=1-(1-a)*(1-k[...,None]*np.array((1,.72,.38),np.float32))
    a=post.bloom(a,.6,.5); post.save(out,post.grade(a,1.14,1.06,1.05,.3))
