from film import *
import sys
st=int(sys.argv[1]) if len(sys.argv)>1 else 1
cmd('stu tpp Spawn Camera -205 -40 425 270 0','stu wx Spawn clear '+(sys.argv[2] if len(sys.argv)>2 else '200'),'stu biome Spawn -187 425 104 plains','stu snow off','stu clear','stu actor Spawn me Fuzed_d -199.5 -52 425.2 -90'); time.sleep(28)
E=(-150,-40,423)
k=[(0,(-203.9,-50.0,426.1),(-180,-46.6,424.7),66),(.35,(-206.8,-48.6,426.1),(-175,-45,424.4),62),(1,(-238,-31,425.5),(-178,-41,424.5),58)]
film('T1',path(k,5,k='io',shake=.12),[(2,'stu snow go -152 420 1.4')],step=st)
