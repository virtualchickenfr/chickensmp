def yp(yaw,pitch): a,b=math.radians(yaw),math.radians(pitch); return Vector((-math.sin(a)*math.cos(b),-math.sin(b),math.cos(a)*math.cos(b)))
def spawnvol():
    global _sv
    try: return _sv
    except NameError: _sv=load_region('/home/claude/srv-aura/Spawn/region',(-262,-64,350,-130,20,510)); return _sv
def dusk():
    n=bpy.context.scene.world.node_tree; bg=n.nodes['Background']; tc=n.nodes.new('ShaderNodeTexCoord'); sp=n.nodes.new('ShaderNodeSeparateXYZ'); cr=n.nodes.new('ShaderNodeValToRGB'); n.links.new(tc.outputs['Generated'],sp.inputs[0]); n.links.new(sp.outputs['Z'],cr.inputs[0]); n.links.new(cr.outputs[0],bg.inputs[0])
    e=cr.color_ramp.elements; e[0].position=0; e[0].color=(1,.30,.08,1); e[1].position=.75; e[1].color=(.015,.03,.12,1)
    for p,c in ((.10,(.95,.26,.14,1)),(.24,(.42,.14,.30,1)),(.45,(.07,.07,.27,1))): q=e.new(p); q.color=c
    bg.inputs[1].default_value=.55
def camp(res,spp,portrait=False,xmas=True):
    s=reset(res,spp,exposure=.45,bounces=4); GLOW['campfire_fire']=2.6; vol=spawnvol(); world(vol,tint=dict(TINT,leaves=(.16,.26,.12),grass=(.3,.45,.25))); dusk(); bpy.context.scene.world.node_tree.nodes['Background'].inputs[1].default_value=.9
    F=(-192.6,0,425.9); g=ground(vol,F[0],F[2]); 
    cf=(np.array([[[1]]]),['minecraft:air','minecraft:campfire[facing=north,lit=true,signal_fire=false]'],(0,0,0)); o=world(cf,name='fire'); o.location=bl((F[0]-.5,g,F[2]-.5))
    point((F[0],g+1.0,F[2]),(1,.42,.12),300,.35); point((F[0]-.2,g+2.2,F[2]),(1,.5,.18),160,.5)
    sit=lambda **k: dict(dict(rleg=(84,10,3),lleg=(80,-10,-3),rknee=22,lknee=30,root=(0,0,0,0,-10.2,0),body=(-4,0,0),rarm=(48,24,0),relbow=40,larm=(44,-24,0),lelbow=46),**k)
    def seat(skin,x,z,yaw,hat=False,**k):
        gy=ground(vol,x,z); ob,f=player('skins/%s.png'%skin,(x,gy,z),yaw=yaw,pose=sit(**k),obj=skin); 
        if hat and xmas: ob.append(santahat(f['head']))
        return ob,f
    seat('ChickenSMP_',F[0]+1.9,F[2]-.5,90+4,True,head=(4,8,0))
    seat('ItzPinguTime',F[0]+1.5,F[2]+1.35,90+42,False,head=(-6,-10,6),rarm=(110,20,0),relbow=30)
    seat('Fuzed_d',F[0]+.5,F[2]-2.1,90-62,False,head=(6,22,0))
    seat('CarbonCPVP',F[0]-.2,F[2]+2.4,90+88,True,head=(4,-10,0))
    if xmas:
        X,Z=F[0]+7.6,F[2]+3.6; gy=ground(vol,X,Z); W=11; H=9; v=np.zeros((W,H,W),int); pal=['minecraft:air','minecraft:spruce_log[axis=y]','minecraft:spruce_leaves[distance=1,persistent=true,waterlogged=false]','minecraft:snow[layers=2]']
        rad=[0,3.4,2.5,3.0,2.0,2.3,1.3,1.4,.5]
        for y in range(H):
            for a in range(W):
                for b in range(W):
                    if y>0 and (a-5)**2+(b-5)**2<=rad[y]**2+.3: v[a,y,b]=2
            if y<7: v[5,y,5]=1
        for a in range(W):
            for b in range(W):
                c=[y for y in range(H-1) if v[a,y,b]==2]
                for y in c:
                    if v[a,y+1,b]==0 and (a*31+b*17+y*7)%5<3: v[a,y+1,b]=3
        o=world((v,pal,(0,0,0)),tint=dict(TINT,leaves=(.10,.24,.10)),name='xtree'); o.location=bl((X-5.5,gy,Z-5.5))
        cols=[((1,.06,.03),1),((1,.48,.05),1),((.05,.3,1),1),((.05,.9,.12),1),((1,.08,.4),1)]; L=[]; import random; random.seed(4)
        for y in range(1,H):
            n=max(3,int(rad[y]*5.2))
            for i in range(n):
                t=2*math.pi*(i+.5*(y%2))/n+random.random()*.3; r=rad[y]+.35; x0,z0=X+math.cos(t)*r,Z+math.sin(t)*r; y0=gy+y+.15+random.random()*.6; k=.10; c=cols[(i+y)%5][0]; L.append(((x0-k,y0-k,z0-k),(x0+k,y0+k,z0+k),flat(c,1.7)))
        st=flat((1,.62,.12),4); L+=[((X-.18,gy+H-.2,Z-.75),(X+.18,gy+H+.25,Z+.75),st),((X-.18,gy+H-.6,Z-.25),(X+.18,gy+H+.75,Z+.25),st)]; boxes(L,name='lights'); point((X-3.4,gy+3,Z-2),(1,.7,.4),110,1.5)
        gifts=[((-1.2,-3.9),1.0,(.55,.02,.03),(.95,.75,.2)),((-3.2,-3.2),.8,(.03,.22,.62),(.92,.94,1)),((-4.2,-1.6),.65,(.04,.36,.12),(.9,.05,.06))]; G=[]
        for (dx,dz),k,c1,c2 in gifts:
            x0,z0=X+dx,Z+dz; y0=ground(vol,x0,z0); h=k/2; a,b=flat(c1),flat(c2,0,.4); G+=[((x0-h,y0,z0-h),(x0+h,y0+k*.8,z0+h),a),((x0-h*1.03,y0,z0-h*.18),(x0+h*1.03,y0+k*.82,z0+h*.18),b),((x0-h*.18,y0,z0-h*1.03),(x0+h*.18,y0+k*.82,z0+h*1.03),b),((x0-h*.35,y0+k*.8,z0-h*.12),(x0+h*.35,y0+k*.98,z0+h*.12),b)]
        boxes(G,name='gifts')
    cy=ground(vol,-199.4,424.6)
    if portrait: camera((-199.8,cy+1.5,425.2),(-192,g+3.6,425.6),lens=26)
    else: camera((-199.6,cy+1.35,424.2),(-192,g+2.75,424.5),lens=25)
    print('g',g,cy)
def campgrade(p,out):
    a=post.load(p+'.png'); z=np.load(p+'.npy'); z=np.where(z<=0,1e3,z); k=np.where(z<900,np.clip((z-14)/70,0,1)**.8*.45,0)[...,None]; a=a[...,:3]*(1-k)+np.array((.42,.24,.30),np.float32)*k; a=post.bloom(a,.6,.7,(.008,.03,.09)); post.save(out,post.grade(a,1.08,1.1,.95,.3))
