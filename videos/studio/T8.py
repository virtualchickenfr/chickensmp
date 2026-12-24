"""TikTok 2 (dungeon story), portrait: T8.py <h1|h2|chest|relic|end> <step>"""
from film import *
import sys
k=sys.argv[1]; st=int(sys.argv[2]); W='chickensmp_dungeons'; Z=-1024; O=f'execute in minecraft:{W} run '
def away():
    for n in('Fuzed_d','CarbonCPVP'): cmd(f'gamemode spectator {n}',f'stu tpp Spawn {n} -187 200 425 0 0')
if k in('h1','h2','end'):
    away(); cmd('stu clear','stu pack',f'stu load {W} 56 {Z+56} 6',f'stu tpp {W} Camera 56 18 {Z+70} 180 10'); time.sleep(20 if st>1 else 28)
if k=='h1':
    cmd(f'stu actor {W} me Fuzed_d 56.0 13 {Z+84.5} 180','stu hold me echo_shard[item_model="chickensmp:relic/emberreaper"]',f'stu actor {W} b CarbonCPVP 58.2 13 {Z+82.6} 180','stu hold b echo_shard[item_model="chickensmp:relic/riftblade"]'); time.sleep(4)
    film('S-h1',path([(0,(56.5,14.7,Z+91.5),(56.5,16.6,Z+56),70),(1,(56.5,14.9,Z+79.0),(56.5,17.6,Z+56),64)],5.0,k='l',shake=.12),[(-4,f'stu walk me 56.0 {Z+60} 0.125 0'),(-4,f'stu walk b 58.2 {Z+60} 0.125 0')],step=st)
if k=='h2':
    cmd(f'stu actor {W} me Fuzed_d 21.5 13 {Z+56.5} 90','stu hold me echo_shard[item_model="chickensmp:relic/emberreaper"]'); time.sleep(4)
    film('S-h2',path([(0,(28.5,14.5,Z+56.5),(9,17.6,Z+56.5),68),(1,(22.5,14.5,Z+56.5),(9,17.4,Z+56.5),62)],2.6,k='l',shake=.12),[(-4,f'stu walk me 8 {Z+56.5} 0.13 0')],step=st)
if k=='end':
    cmd('stu clear'); time.sleep(3)
    film('S-end',path([(0,(56.5,15.2,Z+84.0),(56.5,19.6,Z+56),66),(1,(56.5,15.8,Z+77.5),(56.5,21.0,Z+56),66)],6.0,k='l',shake=.06),step=st)
if k=='chest':
    B=(120.5,28,2616.5); x,y,z=B; away(); cmd('stu clear','dungeon admin stop',f'stu load {W} {x} {z} 4',f'stu tpp {W} Camera {x} {y+10} {z-16} 0 20'); time.sleep(24)
    for a,h,c,l in ((-3,2,-3,14),(3,2,-3,14),(0,6,-4,13)): cmd(O+f'setblock {int(x+a)} {int(y+h)} {int(z+c)} light[level={l}]')
    cmd('gamemode survival Fuzed_d','effect give Fuzed_d invisibility infinite 1 true','stu gear Fuzed_d none','clear Fuzed_d',f'stu tpp {W} Fuzed_d {x} {y} {z-6} 0 0',f'stu actor {W} me Fuzed_d {x-.7} {y} {z-4.2} -8','stu armor me netherite'); time.sleep(5)
    film('S-chest',path([(0,(x+1.3,y+1.4,z-9.0),(x+.05,y+2.7,z),64),(1,(x+.9,y+1.3,z-7.8),(x+.05,y+3.1,z),60)],6.0 if st>1 else 4.5,k='l',shake=.2),[(4 if st>1 else -14,'stu sudo Fuzed_d dungeon admin chest void singularity')],step=st)
if k in('relicA','relicB'):
    U=3 if k=='relicA' else -11
    import subprocess; X,Y,ZZ=-231.5,-49,487.5; S='execute in minecraft:overworld run '
    cmd('stu clear','dungeon admin stop','stu pack','gamerule pvp true','stu snow go -187 425 400','stu biome Spawn -187 425 104 snowy_plains','stu wx Spawn clear 12600','stu tpp Spawn Camera -225 -40 490 0 20'); time.sleep(6)
    cmd(S+'fill -241 -49 472 -212 -30 499 air',S+'fill -241 -50 472 -212 -50 499 snow_block',S+'fill -248 -49 466 -242 -46 505 air',S+'fill -241 -49 500 -212 -46 506 air',S+'kill @e[tag=stu]',S+'kill @e[type=item]'); time.sleep(4 if st>1 else 14)
    for n in ('Fuzed_d','CarbonCPVP'): cmd(f'gamemode survival {n}',f'clear {n}',f'attribute {n} minecraft:max_health base set 1000',f'effect give {n} instant_health 1 10 true',f'effect clear {n} invisibility',f'stu gear {n} {"netherite" if n[0]=="F" else "diamond"}')
    cmd('dungeon admin reload','dungeon admin relic singularity Fuzed_d',f'stu tpp Spawn Fuzed_d {X} {Y} {ZZ} -90 2',f'stu tpp Spawn CarbonCPVP {X+8} {Y} {ZZ} 90 0'); time.sleep(6)
    P=[(-3 if q>-9 else -17,f'stu tpp Spawn Fuzed_d {X} {Y} {ZZ} -90 2') for q in(U,)]+[(-3 if U>-9 else -17,f'stu tpp Spawn CarbonCPVP {X+8} {Y} {ZZ} 90 0'),(U,'stu use Fuzed_d')]
    if k=='relicA': film('S-relicA',path([(0,(-235.4,-47.2,489.0),(-225.0,-46.8,487.9),64),(1,(-234.9,-47.3,489.2),(-224.6,-46.6,487.8),60)],1.6,k='l',shake=.25),P,step=st)
    else: film('S-relicB',path([(0,(-219.6,-48.0,501.5),(-219.6,-45.4,487.5),58),(1,(-218.8,-48.1,499.0),(-218.9,-45.6,487.5),56)],4.0,k='l',shake=.25),P,step=st)
