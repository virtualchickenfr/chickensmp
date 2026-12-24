"""events: LE.py <arena|spleef|pillars|murder> <step|look>"""
from film import *
import sys
k=sys.argv[1]; look=sys.argv[2]=='look'; st=1 if look else int(sys.argv[2])
A={'arena':'ffa 600 2 sword 2 noprize arena','spleef':'spleef 600 2 sword 2 noprize','pillars':'pillars 600 2 sword 2 noprize','murder':'murder 600 2 sword 2 noprize'}[k]
W=event(*A.split(' ',1)); print(W,flush=True); cmd(f'stu load {W} 0 0 6',f'stu wx {W} clear 11900',f'stu tpp {W} Camera 0 110 0 0 40'); time.sleep(20)
if look:
    stills([((60,105,60),(0,66,0),60),((30,80,30),(0,66,0),60),((-55,90,10),(0,64,0),60),((14,70,14),(0,66,0),60)],f'/tmp/p_LE_{k}.jpg',w=640,cols=2)
elif k=='arena':
    cmd('stu clear',f'stu actor {W} a Fuzed_d -13 65 3 -90',f'stu actor {W} b CarbonCPVP -9 65 3 90',f'stu actor {W} c ItzPinguTime -3.5 65 13 200',f'stu actor {W} d ChickenSMP_ -5.5 65 -9 -20','stu armor a netherite','stu armor b diamond','stu hold a netherite_sword[enchantments={sharpness:5}]','stu hold b diamond_sword[enchantments={sharpness:5}]','stu hold c bow','stu hold d diamond_axe[enchantments={sharpness:5}]','stu fight a b -11 3 2.4'); time.sleep(8)
    film('ev_arena',path([(0,(-52,96,34),(-4,66,0),58),(.55,(-30,76,18),(-10,66,2),58),(1,(-15.6,66.7,9.4),(-10.6,66.1,2.8),52)],3.0,fps=24,k='o',shake=.1),[(t,'stu swing d') for t in(20,30,40,50)],fps=24,step=st)
elif k=='spleef':
    O=f'execute in minecraft:{W} run '
    cmd('stu clear',f'stu actor {W} a Fuzed_d -4.5 79 .5 -90',f'stu actor {W} b CarbonCPVP 2.5 79 .5 -90','stu hold a diamond_shovel[enchantments={efficiency:5}]','stu hold b diamond_shovel[enchantments={efficiency:5}]'); time.sleep(6)
    s=[(0,'stu walk a 1.5 .5 0.13 0'),(0,'stu walk b 5.5 .5 0.12 0')]
    s+=[(15,O+f'setblock {x} 78 {z} air destroy') for x in(3,4,5) for z in(0,1)]
    for i in range(8): t=2+i*3; s+=[(t,'stu swing a')]+[(t+1,O+f'setblock {-1+i} 78 {z} air destroy') for z in((0,1) if i%2 else (0,-1,1))]
    for j in range(12): s.append((17+j,O+f'minecraft:tp @e[type=mannequin,x=3.4,y=55,z=-3,dx=6,dy=30,dz=6] ~ ~-{.08+.08*j:.2f} ~'))
    film('ev_spleef',path([(0,(2.0,80.3,6.2),(.2,79.4,.5),58),(1,(5.4,80.5,5.4),(3.0,78.7,.5),56)],1.8,fps=24,shake=.3),s,fps=24,step=st)
elif k=='murder':
    cmd('stu clear',f'stu wx {W} clear 13000',f'stu actor {W} a Fuzed_d 1.5 65 -19.2 0',f'stu actor {W} b CarbonCPVP 2.4 65 -16.6 0','stu hold a iron_sword'); time.sleep(10)
    film('ev_murder',path([(0,(2.3,65.8,-5.6),(1.7,66.0,-14),60),(1,(2.3,65.7,-5.0),(1.7,65.9,-14),54)],1.8,fps=24,shake=.4),[(0,'stu walk a 1.5 -5 0.36 0'),(0,'stu walk b 2.4 -4 0.33 0'),(12,'stu swing a'),(24,'stu swing a')],fps=24,step=st)
