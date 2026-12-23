def team(which,res,spp):
    s=reset(res,spp,exposure=.35,bounces=3); sky((.05,.09,.2),.35)
    m=bpy.data.materials.new('bg'); m.use_nodes=True; m.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value=(.035,.075,.19,1); m.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value=.7
    boxes([((-12,-1,-7),(12,0,9),m),((-12,0,-7),(12,14,-6),m)],name='room')
    if which=='Fuzed_d':
        pl,f=player('skins/Fuzed_d.png',(0,0,0),yaw=-20,pose=dict(rarm=(16,0,-16),relbow=20,larm=(-4,0,14),lelbow=24,rleg=(6,0,6),lleg=(-6,0,-6),head=(4,10,0)))
        place('chickensmp:relic/trinity','any',f['rhand'].translation,(-.25,-.86,.42),(.3,.2,1),frame=f['root'],grip=(8,-10,8),size=.8,strength=2.2)
    if which=='CarbonCPVP':
        pl,f=player('skins/CarbonCPVP.png',(0,0,0),yaw=18,pose=dict(rarm=(24,16,-10),relbow=106,larm=(-4,0,14),lelbow=18,rleg=(6,0,6),lleg=(-6,0,-6),head=(2,-12,0)))
        place('chickensmp:relic/icebreaker','frost',f['rhand'].translation,(-.12,.95,-.36),(1,0,.35),frame=f['root'],grip=(8,-2,8),size=.8,strength=2.2)
    if which=='ItzPinguTime':
        pl,f=player('skins/ItzPinguTime.png',(0,0,0),yaw=-14,pose=dict(rarm=(52,18,0),relbow=40,larm=(50,-18,0),lelbow=40,rleg=(4,0,8),lleg=(-4,0,-8),head=(0,8,0)))
        a,b=f['rhand'].translation,f['lhand'].translation; place('chickensmp:relic/wardenbreaker','molten',tuple((a+b)/2),(0,-1,.05),(0,.05,1),frame=f['root'],grip=(8,-8,8),size=.62,strength=2.2)
    area((2.6,3.2,4.2),(0,1.2,0),2,(1,.94,.86),170); area((-3.4,2.8,-2.6),(0,1.2,0),1.4,(.3,.62,1),420); area((3.4,2.4,-2.8),(0,1.1,0),1.2,(1,.42,.15) if which!='CarbonCPVP' else (.4,.7,1),260)
    area((-1.2,1.9,3.4),(0,1.2,0),1.2,(1,.97,.93),70 if which=='CarbonCPVP' else 24)
    x=-.16 if which=='Fuzed_d' else 0; camera((x,1.14,4.2),(x,1.0 if which!='CarbonCPVP' else 1.12,0),lens=58)
