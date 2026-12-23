def warden(res,spp,portrait=False):
    s=reset(res,spp,exposure=.0,bounces=4); MATCFG['glow']=.8
    world(load_dgn('hollow_depths',(150,6,548,256,80,628)))
    sky((.30,.07,.02),.05)
    b,W=boss('molten',(195.0,17.6,582.5),yaw=180+10,scale=1.6,pose=dict(arm_r=(-128,0,-30),arm_l=(-30,0,24),head=(22,8,-4),torso=(6,-8,0),leg_l=(-14,0,6),leg_r=(14,0,-6)))
    P=(201.0,18,571.4)
    pl,fr=player('skins/CarbonCPVP.png',P,yaw=8,pose=dict(rarm=(62,6,-14),relbow=30,larm=(38,0,22),lelbow=55,rleg=(-22,0,7),lleg=(26,0,-7),rknee=16,lknee=14,head=(-22,14,0),body=(6,10,0)))
    h=place('chickensmp:relic/icebreaker','frost',fr['rhand'].translation,(-.5,.85,.25),(.25,0,-1),frame=fr['root'],grip=(8,1,8),size=.9)
    if portrait: camera((200.4,18.9,566.6),(197.0,22.0,580),lens=26)
    else: camera((201.6,18.7,566.8),(199.2,21.9,580),lens=23)
    area((197,40,602),(195,22,582),7,(1,.38,.10),5200)
    area((208,24,577),(201,19,571.4),1.6,(1,.42,.12),700)
    area((203.8,21.5,568.2),(201,19.2,571.4),1.4,(.55,.78,1),240)
    area((186,28,572),(195,22,582),3,(1,.5,.2),500)
    return pl+[h],b
def void(res,spp,portrait=False):
    s=reset(res,spp,exposure=.1,bounces=4); MATCFG['glow']=1
    world(load_dgn('void_rift',(70,14,540,176,90,620)))
    sky((.18,.05,.42),.10)
    b,W=boss('void',(117.2,28.6,571),yaw=180+8,scale=1.5,pose=dict(arm_r=(-66,0,-22),scythe=(62,0,10),arm_l=(-128,0,26),head=(24,6,0),torso=(5,0,0)))
    P=(122.6,28,560.4)
    pl,fr=player('skins/Fuzed_d.png',P,yaw=12,pose=dict(rarm=(20,0,-38),relbow=20,larm=(-8,0,22),lelbow=36,rleg=(-16,0,8),lleg=(18,0,-8),rknee=10,lknee=10,head=(-20,10,0),body=(4,6,0)))
    h=place('chickensmp:relic/trinity','any',fr['rhand'].translation,(-.55,-.35,.7),(.6,.3,.6),frame=fr['root'],grip=(8,-10,8),size=.85)
    if portrait: camera((123.0,28.9,555.6),(119.4,32.0,570),lens=26)
    else: camera((123.9,28.7,555.8),(121.4,31.9,569),lens=23)
    area((119,50,592),(117,32,571),7,(.55,.22,1),5200)
    area((130,33,566),(122.6,29,560.4),1.6,(.75,.35,1),900)
    area((126,31,556.8),(122.6,29,560.4),1.2,(.8,.85,1),130)
    area((108,38,561),(117,32,571),3,(.7,.4,1),500)
    return pl+[h],b
def bossgrade(p,out,col,glowc,near,far,g0=(.6,.3),amt=.6):
    a=post.load(p+'.png'); z=np.load(p+'.npy'); z=np.where(z<=0,1e3,z); h,w=z.shape; y,x=np.mgrid[0:h,0:w].astype(np.float32)
    g=np.exp(-(((x/w-g0[0])/.36)**2+((y/h-g0[1])/.55)**2)); a=a[...,:3]*(1-np.clip((z-near)/12,0,1)*(1-g)*.55)[...,None]; a=post.fog(a,z,near,far,col,amt,1.2)
    k=np.clip((z-near)/(far-near),0,1)*g*.5; a=1-(1-a)*(1-k[...,None]*np.array(glowc[::-1],np.float32)); a=post.bloom(a,.6,.5); post.save(out,post.grade(a,1.14,1.06,1.05,.3))
