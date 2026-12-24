"""relic attacks on the open snow field: RL.py <relic> <step> [dur]"""
from film import *
import sys,random
r=sys.argv[1]; st=int(sys.argv[2]); X,Y,Z=-231.5,-49,487.5; O='execute in minecraft:overworld run '
C=dict(emberreaper=dict(t=12450,d=7.5,dur=3.0,use=[4],k=[((-233.6,-47.6,492.4),(-226.5,-47.7,487.2),56),((-232.4,-47.8,492.9),(-226.2,-47.7,487.2),50)]),
 riftblade=dict(t=12450,d=5.5,dur=2.0,use=[5],k=[((-222.6,-47.9,491.6),(-227.6,-47.9,487.4),56),((-221.6,-47.7,490.9),(-226.4,-47.9,487.4),54)]),
 blizzard_staff=dict(t=12600,d=6.5,dur=2.4,use=[4],k=[((-234.6,-47.3,489.9),(-225,-47.6,486.7),56),((-233.9,-47.4,490.4),(-224.4,-47.6,486.8),51)]),
 singularity=dict(t=12600,d=8,dur=4.7,use=[4],k=[((-227.0,-48.1,496.0),(-224.4,-46.6,487.5),62),((-223.2,-48.2,496.2),(-221.0,-46.2,487.5),56)]))[r]
dur=float(sys.argv[3]) if len(sys.argv)>3 else C['dur']; vx=X+C['d']
cmd('stu clear','dungeon admin stop','stu pack','gamerule pvp true','stu snow go -187 425 400','stu biome Spawn -187 425 104 snowy_plains',f"stu wx Spawn clear {C['t']}",'stu tpp Spawn Camera -225 -40 490 0 20')
time.sleep(5); cmd(O+'fill -241 -49 472 -212 -30 499 air',O+'fill -241 -50 472 -212 -50 499 snow_block',O+'fill -248 -49 466 -242 -46 505 air',O+'fill -241 -49 500 -212 -46 506 air',O+'kill @e[tag=stu]',O+'kill @e[type=item]')
R=random.Random(5)
for _ in range(46):
    x,z=R.randint(-240,-214),R.randint(473,498)
    if abs(z-487)>2: cmd(O+f'fill {x} -49 {z} {x+R.randint(0,3)} -49 {z+R.randint(0,1)} snow[layers={R.randint(1,2)}]')
time.sleep(4 if st>1 else 16)
for n in ('Fuzed_d','CarbonCPVP'): cmd(f'gamemode survival {n}',f'clear {n}',f'attribute {n} minecraft:max_health base set 1000',f'effect give {n} instant_health 1 10 true',f'effect clear {n} fire_resistance',f'effect clear {n} invisibility',f'effect clear {n} resistance',f'effect clear {n} regeneration',f'stu gear {n} {"netherite" if n[0]=="F" else "diamond"}')
cmd('dungeon admin reload',f'dungeon admin relic {r} Fuzed_d',f'stu tpp Spawn Fuzed_d {X} {Y} {Z} -90 2',f'stu tpp Spawn CarbonCPVP {vx} {Y} {Z} 90 0'); time.sleep(6)
k=[(i/(len(C['k'])-1),*q) for i,q in enumerate(C['k'])]
film('R_'+r,path(k,dur,fps=24,shake=.2),[(-3,f'stu tpp Spawn Fuzed_d {X} {Y} {Z} -90 2'),(-3,f'stu tpp Spawn CarbonCPVP {vx} {Y} {Z} 90 0')]+[(t,'stu use Fuzed_d') for t in C['use']],fps=24,step=st)
