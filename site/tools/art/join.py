def drop(x,y,z):
    dg=bpy.context.evaluated_depsgraph_get(); h,loc,*_=bpy.context.scene.ray_cast(dg,bl((x,y,z)),Vector((0,0,-1))); return loc.z if h else y
def join(res,spp,portrait=False):
    s=reset(res,spp,exposure=.5,bounces=4); vol=spawnvol(); world(vol,tint=dict(TINT,leaves=(.16,.26,.12),grass=(.3,.45,.25))); dusk(); bpy.context.scene.world.node_tree.nodes['Background'].inputs[1].default_value=1.05
    C=Vector((-155,-46.3,422)); d=yp(38,-6); r=Vector((-d.z,0,d.x)).normalized()
    P=C+d*4.3+r*1.7; g=drop(P.x,-47.5,P.z); yaw=38+180-10
    pl,f=player('skins/ChickenSMP_.png',(P.x,g,P.z),yaw=yaw,pose=dict(larm=(166,0,30),lelbow=18,rarm=(-6,0,-16),relbow=22,rleg=(6,0,7),lleg=(-6,0,-7),head=(-6,0,-7)))
    g2=0
    L=C+d*1.5-r*1.2; area((L.x,g+3.2,L.z),(P.x,g+1.2,P.z),1.6,(1,.82,.62),140); K=C+d*9+r*4.5; area((K.x,g+4,K.z),(P.x,g+1.2,P.z),2,(1,.45,.25),420)
    print('ground',g,g2,P)
    c=C if not portrait else C+d*.4; camera((c.x,drop(c.x,-46.5,c.z)+1.35,c.z),tuple(C+d*8+Vector((0,g+2.3-(C+d*8).y,0))+(r*1.6 if portrait else Vector())),lens=25)
