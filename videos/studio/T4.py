# kill effect at the spawn: T4.py <effect> <step> [W=portrait|land]
from film import *
import sys
fx=sys.argv[1]; st=int(sys.argv[2]); tag=sys.argv[3] if len(sys.argv)>3 else 'T4'
V=(-196.5,-51.8,425.5); K=(-203.5,-51.8,425.5)
cmd('stu clear','gamemode survival CarbonCPVP','stu wx Spawn clear 300','stu biome Spawn -187 425 104 snowy_plains','stu tpp Spawn CarbonCPVP -196.5 -51.8 425.5 90 0','stu tpp Spawn Camera -205 -45 425 270 0','stu actor Spawn me Fuzed_d %f %f %f -90'%K,'stu hold me netherite_sword'); time.sleep(6 if st>1 else 20)
DUR=dict(train=3.6,meteor=3.3,chicken_god=3.3,kraken=3.0,supernova=6.0,judgement=4.4)[fx]
land='--land' in sys.argv
cmd('gamemode spectator Fuzed_d','stu tpp chickensmp_dungeons Fuzed_d 56 90 -400 0 0')
k=[(0,(-207.2,-49.6,427.9),(-197.5,-49.9,424.3),62),(1,(-206.4,-50.2,428.3),(-197.5,-49.4,424.6),58)] if not land else [(0,(-206.0,-50.3,427.5),(-197.0,-49.6,424.9),52),(1,(-205.3,-50.6,427.7),(-197.0,-49.2,425.0),50)]
film(f'{tag}-{fx}',path(k,DUR,k='l',shake=.25),[(-16,'stu swing me'),(-14,'gamemode spectator CarbonCPVP'),(-14,'ke play %s CarbonCPVP %f %f %f %f %f'%(fx,*V,K[0],K[2]))],step=st)
