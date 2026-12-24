"""Landscape shots at the spawn: LW.py <shot> <step>"""
from film import *
import sys
shot=sys.argv[1]; st=int(sys.argv[2]); O='execute in minecraft:overworld run '; FPS=24
def go(name,keys,dur,script=(),k='l',shake=.12): film(name,path(keys,dur,fps=FPS,k=k,shake=shake),script,fps=FPS,step=st)
def green(t=200): cmd('stu clear','stu biome Spawn -187 425 104 plains','stu snow off',f'stu wx Spawn clear {t}')
def white(t=200): cmd('stu clear','stu snow go -187 425 400','stu biome Spawn -187 425 104 snowy_plains',f'stu wx Spawn clear {t}')
def cam(x,y,z): cmd(f'stu tpp Spawn Camera {x} {y} {z} 0 20')
wait=9 if st>1 else 26
for n in('Fuzed_d','CarbonCPVP'): cmd(f'gamemode spectator {n}',f'stu tpp chickensmp_dungeons {n} 56 90 -400 0 0')
if shot=='L1':
    green(150); cam(-225,-35,480); time.sleep(wait+8)
    go('L1',[(0,(-262,-36,452),(-150,-37,424),56),(.5,(-246,-31,476),(-160,-37,424),54),(1,(-222,-27,494),(-170,-36,424),52)],6.2)
if shot=='farm':
    green(600); cam(-235,-40,485); X0,X1,Z0,Z1,Y=-240,-216,474,496,-49
    cmd(O+f'fill {X1+1} {Y} {Z0-2} {X1+26} {Y+9} {Z1+2} air',O+f'fill {X0} {Y} {Z0} {X1} {Y+12} {Z1} air',O+f'fill {X0} {Y-1} {Z0} {X1} {Y-1} {Z1} farmland[moisture=7]',O+f'fill {X0} {Y} {Z0} {X1} {Y} {Z1} wheat[age=7]')
    for x in range(X0+4,X1,8): cmd(O+f'fill {x} {Y-1} {Z0} {x} {Y-1} {Z1} water',O+f'fill {x} {Y} {Z0} {x} {Y} {Z1} air')
    for x in range(X0+4,X1,8): cmd(O+f'fill {x} {Y-1} {Z0+9} {x} {Y-1} {Z0+11} spruce_planks')
    cmd('gamerule random_tick_speed 0',f'stu actor Spawn me Fuzed_d -231.5 -49 485.5 -90','stu hold me netherite_hoe[enchantments={efficiency:5}]'); time.sleep(wait)
    s=[(0,'stu walk me -219 485.5 0.14 0')]
    for i in range(12):
        t=4+i*7; x=-231+i; s+=[(t,'stu swing me')]+[(t+3,O+f'setblock {x+1} -49 {z} wheat[age=0] destroy') for z in(484,485,486)]
    cmd('kill @e[type=item]'); go('farm',[(0,(-233.4,-46.9,493.6),(-229.3,-47.6,485.0),48),(1,(-227.4,-47.1,492.8),(-223.6,-47.5,485.0),46)],3.2,s)
if shot=='auction':
    white(100) if 'w' in sys.argv[3:] else green(11700); cam(-200,-45,425)
    I=[('netherite_sword[enchantments={sharpness:5}]','$250,000'),('elytra','$1,200,000'),('totem_of_undying','$85,000'),('enchanted_golden_apple','$140,000'),('diamond_block','$36,000')]
    cmd(O+'kill @e[tag=stu]')
    for i,(it,p) in enumerate(I):
        z=421.5+i*2.0; x=-200.5
        cmd(O+f'setblock {int(x-.5)} -52 {int(z)} polished_blackstone',O+f'setblock {int(x-.5)} -51 {int(z)} air')
        cid=it.split('[')[0]; comp=',components:{"minecraft:enchantments":{"minecraft:sharpness":5}}' if '[' in it else ''
        cmd(O+f'summon item_display {x} -50.3 {z} {{Tags:["stu","it{i}"],item:{{id:"minecraft:{cid}",count:1{comp}}},billboard:"fixed",brightness:{{sky:15,block:12}},transformation:{{translation:[0f,0f,0f],scale:[1f,1f,1f],left_rotation:[0f,.7071f,0f,.7071f],right_rotation:[0f,0f,0f,1f]}}}}')
        cmd(O+f'summon text_display {x-.8} -51.6 {z} {{Tags:["stu"],text:{{text:"{p}",color:"#FCE300",bold:true}},billboard:"center",background:0,shadow:1b,brightness:{{sky:15,block:15}},transformation:{{translation:[0f,0f,0f],scale:[.9f,.9f,.9f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}}}')
    time.sleep(wait)
    s=[(0,O+f'data merge entity @e[tag=it{i},limit=1] {{start_interpolation:0,interpolation_duration:90,transformation:{{left_rotation:[0f,{math.sin(math.radians(45+75)):.4f}f,0f,{math.cos(math.radians(45+75)):.4f}f]}}}}') for i in range(5)]
    go('auction',[(0,(-207.4,-49.9,420.6),(-200.5,-50.3,423.4),44),(1,(-207.0,-49.8,429.4),(-200.5,-50.3,427.2),44)],3.0,s)
if shot=='share':
    green(300); cam(-225,-40,480); X,Y,Z=-236,-49,478
    cmd(O+f'fill {X-1} {Y-1} {Z-2} {X+21} {Y-1} {Z+8} smooth_quartz',O+f'fill {X-1} {Y} {Z-2} {X+21} {Y+13} {Z+8} air'); hs=[2,3,3,4,4,6,7,9]; names=['ItzPinguTime','ChickenSMP_','CarbonCPVP','Fuzed_d']
    for i,h in enumerate(hs[:4]): x=X+i*2+i//1*.0; cmd(O+f'fill {X+i*2+i} {Y} {Z} {X+i*2+i+1} {Y+h-1} {Z} emerald_block')
    cmd(O+'kill @e[type=item]'); time.sleep(wait); cmd(O+'kill @e[type=item]'); s=[]
    for j in range(4):
        i=4+j; t0=8+j*22; x=X+i*3; s+=[(t0,f'stu actor Spawn p{j} {names[j]} {X+6.5+j*2.6:.1f} {Y} {Z+4.6} {(-6,8,-10,5)[j]}'),(t0,O+f'particle totem_of_undying {X+6.5+j*2.6:.1f} {Y+1} {Z+4.6} .3 .8 .3 .25 30 force'),(t0+2,f'stu swing p{j}')]
        for h in range(hs[i]): s.append((t0+2+h,O+f'fill {x} {Y+h} {Z} {x+1} {Y+h} {Z} emerald_block'))
    go('share',[(0,(-229.5,-47.2,491.5),(-226.6,-45.8,478),58),(1,(-224.0,-46.6,490.0),(-225.0,-44.6,478),58)],5.4,s)
if shot=='crowd':
    white(11700); cmd(O+'kill @e[tag=stu]',O+'kill @e[type=item]'); cam(-205,-45,425); N=['Fuzed_d','CarbonCPVP','ItzPinguTime','ChickenSMP_']
    for i,n in enumerate(N): cmd(f'stu actor Spawn c{i} {n} {-199.5-(i%2)*1.2} -51.8 {421.8+i*2.4} 90')
    cmd('stu hold c0 echo_shard[item_model="chickensmp:relic/emberreaper"]','stu hold c1 echo_shard[item_model="chickensmp:relic/riftblade"]','stu hold c2 echo_shard[item_model="chickensmp:relic/icebreaker"]','stu hold c3 echo_shard[item_model="chickensmp:relic/trinity"]'); time.sleep(wait)
    go('crowd',[(0,(-209.5,-50.9,428.4),(-199.8,-49.6,425.6),50),(1,(-207.2,-50.6,423.6),(-199.8,-49.8,425.4),50)],3.0,[(14,'stu swing c1'),(30,'stu swing c0'),(44,'stu swing c3')])
if shot=='sale':
    white(17800); cam(-225,-40,500)
    from letters import letters
    cmd(O+'fill -241 -49 472 -212 -34 499 air'); cmd('stu snow go -187 425 400'); letters(-236,-47,482); cmd('stu actor Spawn me Fuzed_d -223.6 -48.9 489.5 -165','stu actor Spawn m2 CarbonCPVP -221.4 -48.9 489.2 170'); time.sleep(wait)
    go('sale',[(0,(-218,-44.3,504.5),(-225.0,-42.4,482),54),(1,(-224,-45.4,502.5),(-225.2,-42.4,482),52)],5.6)
if shot=='end':
    white(17800); cam(-225,-40,440); time.sleep(wait+8)
    go('end',[(0,(-232,-34,425.5),(-178,-30,424.5),58),(1,(-246,-27.5,425.8),(-178,-25,424.5),58)],8,shake=.06)
