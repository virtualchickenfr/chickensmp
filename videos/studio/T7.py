"""TikTok 2, one kill effect in portrait: T7.py <effect> <step> [dur] [side]"""
from film import *
import sys
fx=sys.argv[1]; st=int(sys.argv[2]); dur=float(sys.argv[3]) if len(sys.argv)>3 else 6.0
TIME=dict(rubber_duck=300,flushed=300,piano=11700,shark=11700,kraken=12500,chicken_god=300,meteor=12900,phoenix=12900,judgement=12900,supernova=17800,black_hole_x=17800,reaper=17800,ufo=17800,dragon_breath=12900,titan_fist=11700).get(fx,300)
V=(-196.5,-51.8,425.5); K=(-203.5,-51.8,425.5)
cmd('stu clear','gamemode survival CarbonCPVP','gamemode spectator Fuzed_d','stu tpp chickensmp_dungeons Fuzed_d 56 90 -400 0 0','stu snow go -187 425 400',f'stu wx Spawn clear {TIME}','stu biome Spawn -187 425 104 snowy_plains','stu tpp Spawn CarbonCPVP -196.5 -51.8 425.5 90 0','stu tpp Spawn Camera -205 -45 425 270 0'); 
if fx=='rubber_duck': cmd('stu actor Spawn me Fuzed_d %f %f %f -90'%(-203.4,-51.8,426.6),'stu hold me netherite_sword')
time.sleep(5 if st>1 else 14)
k=[(0,(-205.4,-50.2,428.0),(-196.7,-49.1,425.2),66),(1,(-204.5,-50.5,428.2),(-196.7,-48.9,425.3),62)]
s=[(-14,'gamemode spectator CarbonCPVP'),(-14,'ke play %s CarbonCPVP %f %f %f %f %f'%(fx,*V,K[0],K[2]))]
if fx=='rubber_duck': s.append((-16,'stu swing me'))
film(f'E-{fx}',path(k,dur,k='l',shake=.25),s,step=st)
