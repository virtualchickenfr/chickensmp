# duel: T5.py <arena> <step> [tag] [dur]: dive from above the wall into the fight
from film import *
import sys
P=dict(snow=dict(c=(5977.5,7806.5),y=63,k=[(0,(6046,103,7842),(5996,66,7812),62),(.45,(6010,82,7822),(5980,64,7807),62),(1,(5983.4,64.3,7812.0),(5977.5,64.2,7806.5),54)]),
 canyon=dict(c=(11352.5,17078.5),y=103,k=[(0,(11376,152,17000),(11350,104,17062),62),(.5,(11362,122,17046),(11352,104,17078),62),(1,(11358.4,104.4,17073.6),(11352.4,104.6,17078.6),58)]),
 savanna=dict(c=(9988.5,-17520.5),y=71,k=[(0,(9944,102,-17482),(9984,73,-17516),62),(.5,(9972,82,-17505),(9988,72,-17520),60),(1,(9984.0,72.2,-17516.6),(9988.6,72.2,-17520.6),54)]))
a=sys.argv[1]; st=int(sys.argv[2]); tag=sys.argv[3] if len(sys.argv)>3 else 'T5'; dur=float(sys.argv[4]) if len(sys.argv)>4 else 3.8; p=P[a]; cx,cz=p['c']; y=p['y']; W='chickensmp_duels'
cmd('stu clear',f'stu load {W} {cx} {cz} 7',f'stu wx {W} clear {dict(canyon=11500,savanna=4300).get(a,1000)}',f'stu tpp {W} Camera {cx} {y+22} {cz} 0 60',f'stu actor {W} a Fuzed_d {cx-2} {y} {cz} -90',f'stu actor {W} b CarbonCPVP {cx+2} {y} {cz} 90','stu armor a netherite','stu armor b diamond','stu hold a netherite_sword[enchantments={sharpness:5}]','stu hold b diamond_sword[enchantments={sharpness:5}]',f'stu fight a b {cx} {cz} 2.6'); time.sleep(30)
cam=path(p['k'],dur,k='o',shake=.2); n=len(cam)
def sm(u): u=min(1,max(0,u)); return u*u*(3-2*u)
cam=[c+(sm((i/n-.25)/.45),cx,y,cz) for i,c in enumerate(cam)]
S=[]
if a=='savanna':
    at=f'execute in minecraft:{W} at @e[type=mannequin,nbt={{equipment:{{chest:{{id:"minecraft:diamond_chestplate"}}}}}},limit=1] run '
    I=['diamond_chestplate','diamond_leggings','diamond_boots','diamond_sword','elytra','totem_of_undying','enchanted_golden_apple','diamond_block','ender_pearl','netherite_ingot','emerald_block','golden_apple']
    S=[(60,at+f'summon item ~ ~{1+.05*i:.2f} ~ {{PickupDelay:200,Item:{{id:"minecraft:{q}",count:1}},Motion:[{math.cos(i*2.4)*(.1+.02*(i%4)):.3f}d,{.32+.05*(i%3):.2f}d,{math.sin(i*2.4)*(.1+.02*(i%4)):.3f}d]}}') for i,q in enumerate(I)]
    S+=[(59,'stu swing a'),(60,at+'particle minecraft:crit ~ ~1 ~ .3 .5 .3 .5 40 force'),(60,at+'particle minecraft:poof ~ ~1 ~ .3 .6 .3 .06 24 force'),(60,'stu kill b')]
film(f'{tag}-{a}',cam,S,step=st)
