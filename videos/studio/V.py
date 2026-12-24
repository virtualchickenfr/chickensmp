"""TikTok 4 (play with friends, premium or cracked), portrait: V.py <v1..v6|skins> <step>"""
from film import *
import sys,math
k=sys.argv[1]; st=int(sys.argv[2]); O='execute in minecraft:overworld run '
FR=['Tom','Lara','Ben']           # Lara = Steve; names without an own skin = the default Minecraft skins
def scene(t):
    cmd('stu clear','stu gclear','stu snow go -187 425 400','stu biome Spawn -187 425 104 snowy_plains',f'stu wx Spawn clear {t}')
    for n in('Fuzed_d','CarbonCPVP'): cmd(f'gamemode spectator {n}',f'stu tpp chickensmp_dungeons {n} 56 200 -400 0 0')
def cam0(x,y,z): cmd(f'stu tpp Spawn Camera {x} {y} {z} 0 10'); time.sleep(7 if st>1 else 20)
def gy(*P):
    r=[]
    for x,z in P:
        n=len(log()); cmd(O+'kill @e[tag=gq]',f'execute in minecraft:overworld positioned {x} 0 {z} positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {{Tags:["gq"]}}','data get entity @e[tag=gq,limit=1] Pos[1]')
        for _ in range(40):
            time.sleep(.1); m=re.search(r'entity data: (-?[\d.]+)d',re.sub(r'\x1b\[[0-9;]*m','',log()[n:]))
            if m: break
        r.append(float(m.group(1)) if m else -49.)
    return r
if k=='skins':
    scene(700); cam0(-222,-46,425); N=sys.argv[3:]; y,=gy((-216.5,425.5)); 
    for i,n in enumerate(N): cmd(f'stu actor Spawn s{i} {n} {-215} {y} {421+i*1.0} 90')
    time.sleep(3); film('skins',path([(0,(-223,y+1.6,421+len(N)/2),(-215,y+1,421+len(N)/2),60),(1,(-223,y+1.6,421+len(N)/2),(-215,y+1,421+len(N)/2),60)],.4),step=st)
if k=='v1':   # four friends run towards the camera
    scene(11700); cam0(-205,-46,425); A=[('me','Fuzed_d',0,.55),('f0',FR[0],1.5,-1.0),('f1',FR[1],2.4,1.75),('f2',FR[2],3.6,-.1)]; X0,Z0=-182.5,425.2
    H=gy(*[(X0+dx,Z0+dz) for _,_,dx,dz in A]); print(H,flush=True)
    for (i,s,dx,dz),y in zip(A,H): cmd(f'stu actor Spawn {i} {s} {X0+dx} {y} {Z0+dz} 90')
    time.sleep(3); v=.235; n=int(4.9*30); cam=[]
    for i in range(n):
        t=i/30; x=X0-v*20*t; d=4.3+.16*t; cam.append((x-d,-50.95+.09*t,Z0+.38,-90+.5*math.sin(t*1.1)+.4*math.sin(t*9),-7.5+.5*math.sin(t*18),66,.35*math.sin(t*9)))
    S=[(0,f'stu walk {i} {X0-40} {Z0+dz} {v} {1 if i in("f0","f1") else 0}') for i,_,dx,dz in A]
    film('V-v1',cam,S,step=st)
if k=='v2':   # premium and cracked next to each other
    scene(12600); P=(-196.5,436.5); d=(.707,-.707); r=(.707,.707); cam0(P[0]-6,-46,P[1]+6)
    a=(P[0]-r[0]*.8,P[1]-r[1]*.8); b=(P[0]+r[0]*.8,P[1]+r[1]*.8); ya,yb=gy(a,b); y=max(ya,yb); print(ya,yb,flush=True); face=math.degrees(math.atan2(d[0],-d[1]))
    for x,z in((P[0]+2.3,P[1]-3.2),(P[0]+3.2,P[1]-1.2)): q,=gy((x,z)); cmd(O+f'setblock {math.floor(x)} {math.floor(q)} {math.floor(z)} lantern')
    cmd(f'stu actor Spawn me Fuzed_d {a[0]} {ya} {a[1]} {face}',f'stu actor Spawn f1 {FR[1]} {b[0]} {yb} {b[1]} {face}'); time.sleep(3)
    c=lambda dd,h,o:(P[0]-d[0]*dd+r[0]*o,y+h,P[1]-d[1]*dd+r[1]*o)
    S=[(8,f'stu label Spawn {a[0]} {ya+2.25} {a[1]} .8 &#00FC00&lPREMIUM'),(9,'stu swing me'),(30,f'stu label Spawn {b[0]} {yb+2.25} {b[1]} .8 &#FF6B1F&lCRACKED'),(31,'stu swing f1')]+[(t,f'stu swing {i}') for t,i in((52,'me'),(56,'f1'),(66,'me'),(70,'f1'))]
    film('V-v2',path([(0,c(6.2,1.5,.25),(P[0],y+1.75,P[1]),56),(1,c(5.0,1.35,-.1),(P[0],y+1.7,P[1]),54)],4.9,k='l',shake=.15),S,step=st)
if k=='v3':   # the cracked friend looks at the spawn, chat is drawn in the edit
    scene(700); P=(-206.5,425.4); cam0(-210,-47,428); y,=gy(P); print(y,flush=True)
    cmd(f'stu actor Spawn f1 {FR[1]} {P[0]} {y} {P[1]} -90'); time.sleep(3)
    film('V-v3',path([(0,(P[0]-3.1,y+2.0,P[1]+.95),(P[0]+6,y+1.9,P[1]-.7),64),(1,(P[0]-2.6,y+1.9,P[1]+.8),(P[0]+6,y+2.0,P[1]-.7),61)],2.5,k='l',shake=.15),[(18,'stu walk f1 -190 425.4 .24 1')],step=st)
if k=='v5':   # duel between friends, loot explodes
    a='savanna'; cx,cz=9988.5,-17520.5; y=71; W='chickensmp_duels'; ex=f'execute in minecraft:{W} '
    cmd('stu clear',f'stu load {W} {cx} {cz} 7',f'stu wx {W} clear 4300',f'stu tpp {W} Camera {cx} {y+22} {cz} 0 60',f'stu actor {W} a Fuzed_d {cx-2} {y} {cz} -90',f'stu actor {W} b {FR[0]} {cx+2} {y} {cz} 90','stu armor a netherite','stu armor b diamond','stu hold a netherite_sword[enchantments={sharpness:5}]','stu hold b diamond_sword[enchantments={sharpness:5}]',f'stu fight a b {cx} {cz} 2.2'); time.sleep(12 if st>1 else 30)
    cam=path([(0,(9980.2,73.6,-17512.4),(9988.5,72.0,-17520.5),60),(1,(9983.6,72.5,-17516.0),(9988.6,72.1,-17520.6),56)],2.5,k='o',shake=.25); cam=[c+(.75,cx,y,cz) for c in cam]
    at=f'execute in minecraft:{W} at @e[type=mannequin,nbt={{equipment:{{chest:{{id:"minecraft:diamond_chestplate"}}}}}},limit=1] run '
    I=['diamond_chestplate','diamond_leggings','diamond_boots','diamond_sword','elytra','totem_of_undying','enchanted_golden_apple','diamond_block','ender_pearl','netherite_ingot','emerald_block','golden_apple']
    S=[(31,at+f'summon item ~ ~{1+.05*i:.2f} ~ {{PickupDelay:200,Item:{{id:"minecraft:{q}",count:1}},Motion:[{math.cos(i*2.4)*(.1+.02*(i%4)):.3f}d,{.32+.05*(i%3):.2f}d,{math.sin(i*2.4)*(.1+.02*(i%4)):.3f}d]}}') for i,q in enumerate(I)]
    S+=[(30,'stu swing a'),(31,at+'particle minecraft:crit ~ ~1 ~ .3 .5 .3 .5 40 force'),(31,at+'particle minecraft:poof ~ ~1 ~ .3 .6 .3 .06 24 force'),(31,'stu kill b')]
    film('V-v5',cam,S,step=st)
if k=='v4':   # four friends against the Molten Warden (T3.py 0 fireRing 1 1 --start first)
    x,y,z=198.5,18,580.5; W='chickensmp_dungeons'; ex=f'execute in minecraft:{W} run '; ab=sys.argv[3] if len(sys.argv)>3 else 'beam'
    for a,h,c,l in ((-2,2,-4,15),(2,2,-4,15),(0,6,-4,15),(-5,5,-5,15),(5,5,-5,15),(0,8,-3,14),(-3,3,-10,11),(6,2,-9,12),(-9,4,1,13),(9,4,1,13)): cmd(ex+f'setblock {int(x+a)} {int(y+h)} {int(z+c)} light[level={l}]')
    cmd(f'stu tpp {W} Camera {x} {y+12} {z-20} 0 20'); time.sleep(8 if st>1 else 18)
    cmd('stu clear','gamemode survival Fuzed_d',f'stu tpp {W} Fuzed_d {x+(1.2 if ab=="meteors" else 5.5)} {y} {z-(2.6 if ab=="meteors" else 20)} 30 -10','effect give Fuzed_d fire_resistance infinite 1 true','effect give Fuzed_d invisibility infinite 1 true','stu gear Fuzed_d none')
    A=[('me','Fuzed_d',-1.15,-5.3,'netherite','echo_shard[item_model="chickensmp:relic/emberreaper"]',-12),('f0',FR[0],-.42,-4.1,'diamond','diamond_sword[enchantments={sharpness:5}]',-6),('f1',FR[1],.5,-4.3,'iron','echo_shard[item_model="chickensmp:relic/winterpiercer"]',8),('f2',FR[2],1.25,-5.5,'diamond','diamond_axe[enchantments={sharpness:5}]',14)]
    for i,s,dx,dz,ar,h,yw in A: cmd(f'stu actor {W} {i} {s} {x+dx} {y} {z+dz} {yw}',f'stu armor {i} {ar}',f'stu hold {i} {h}')
    cmd(ex+f'data merge entity @e[type=wither_skeleton,limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] {{NoAI:1b,Rotation:[180f,0f]}}'); time.sleep(6)
    S=[(-8 if ab in('meteors','eruption') else -4,'dungeon admin ability '+ab)]+[(t,f'stu swing {i}') for t,i in((3,'me'),(8,'f0'),(13,'f2'),(17,'f1'),(22,'me'),(27,'f0'),(32,'f2'),(36,'f1'),(41,'me'))]
    film('V-v4'+(ab if st>1 else ''),path([(0,(x-.2,y+1.15,z-11.4),(x,y+2.7,z),68),(1,(x+.15,y+1.05,z-10.7),(x,y+2.95,z),65)],2.5,k='l',shake=.35),S,step=st)
if k=='v6':   # all friends cheer in front of the spawn, camera goes up for the end card
    scene(12550); P=(-201.5,425.4); cam0(-210,-46,425); A=[('me','Fuzed_d',0,-.5),('f0',FR[0],.2,.55),('f1',FR[1],.5,-1.5),('f2',FR[2],.6,1.5)]; H=gy(*[(P[0]+dx,P[1]+dz) for _,_,dx,dz in A]); y=H[0]; print(H,flush=True)
    for x,z in((P[0]+1.6,P[1]-2.6),(P[0]+1.4,P[1]+2.7),(P[0]-1.6,P[1]-2.1),(P[0]-1.8,P[1]+2.2),(P[0]-3.2,P[1]-.4)): cmd(O+f'setblock {math.floor(x)} {math.floor(y)} {math.floor(z)} '+('light[level=11]' if x<P[0] else 'lantern'))
    for (i,s_,dx,dz),q in zip(A,H): cmd(f'stu actor Spawn {i} {s_} {P[0]+dx} {q} {P[1]+dz} 90')
    time.sleep(3)
    fw=lambda x,h,z,c,f,s_:O+f'summon firework_rocket {x} {y+h} {z} {{LifeTime:6,FireworksItem:{{id:"minecraft:firework_rocket",count:1,components:{{"minecraft:fireworks":{{flight_duration:1b,explosions:[{{shape:"{s_}",colors:[I;{c}],fade_colors:[I;{f}],has_trail:1b,has_twinkle:1b}}]}}}}}}}}'
    S=[(t,f'stu swing {i}') for t in range(4,112,9) for i in('me','f0','f1','f2') if (t+len(i)*3+ord(i[-1]))%2]
    S+=[(t,f'stu walk {i} {P[0]+dx-.05} {P[1]+dz} .012 1') for j,t in enumerate(range(3,110,12)) for i,_,dx,dz in (A if j%3==0 else A[1:3] if j%3==1 else (A[0],A[3]))]
    S+=[(t,fw(P[0]+dx,h,P[1]+dz,c,f,s_)) for t,dx,h,dz,c,f,s_ in((8,14,10,-4,16739103,16770304,'large_ball'),(17,17,12,4,42236,16777215,'large_ball'),(38,16,13,-8,42236,16777215,'large_ball'),(56,15,11,8,16739103,16770304,'large_ball'),(74,17,15,-8,16770304,16739103,'large_ball'),(92,15,12,8,42236,16777215,'large_ball'))]
    film('V-v6',path([(0,(P[0]-5.0,y+1.7,P[1]+.1),(P[0]+.4,y+1.8,P[1]+.05),56),(.3,(P[0]-6.2,y+1.9,P[1]),(P[0]+.4,y+3.2,P[1]),58),(1,(P[0]-7.6,y+2.1,P[1]-.1),(P[0]+.4,y+4.9,P[1]),60)],5.7,k='l',shake=.1),S,step=st)
