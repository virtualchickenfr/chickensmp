"""dungeon hall: LC.py <cave1|cave2> <step>"""
from film import *
import sys
k=sys.argv[1]; st=int(sys.argv[2]); W='chickensmp_dungeons'; Z=-1024
for n in('Fuzed_d','CarbonCPVP'): cmd(f'gamemode spectator {n}',f'stu tpp Spawn {n} -187 200 425 0 0')
cmd('stu clear',f'stu load {W} 56 {Z+56} 6',f'stu tpp {W} Camera 56 18 {Z+70} 180 10'); time.sleep(22)
if k=='cave1':
    cmd(f'stu actor {W} me Fuzed_d 55.4 13 {Z+81.5} 180',f'stu hold me echo_shard[item_model="chickensmp:relic/emberreaper"]',f'stu actor {W} b CarbonCPVP 57.8 13 {Z+80.2} 180'); time.sleep(4)
    film('cave1',path([(0,(56.5,14.9,Z+87.5),(56.5,16.0,Z+56),62),(1,(56.5,14.7,Z+80.0),(56.5,16.6,Z+56),58)],2.8,fps=24,shake=.12),[(-4,f'stu walk me 55.4 {Z+60} 0.12 0'),(-4,f'stu walk b 57.8 {Z+60} 0.12 0')],fps=24,step=st)
else:
    cmd(f'stu actor {W} me Fuzed_d 22.5 13 {Z+56.5} 90','stu hold me echo_shard[item_model="chickensmp:relic/emberreaper"]'); time.sleep(4)
    film('cave2',path([(0,(31,14.7,Z+56.5),(9,16.6,Z+56.5),58),(1,(22.5,14.7,Z+56.5),(9,16.2,Z+56.5),52)],2.8,fps=24,shake=.12),[(-4,f'stu walk me 10 {Z+56.5} 0.13 0')],fps=24,step=st)
