from film import *
import sys
cmd('stu load Spawn -187 425 8','stu tpp Spawn Camera -187 -45 425 270 0','stu wx Spawn clear 600','stu snow load plugins/ChickenSMPWinter/undo.txt','stu biome Spawn -187 425 104 plains','stu snow off'); time.sleep(30)
V=[((-196,-49.6,425.5),('r',270,-8),70),((-215,-48,425.5),('r',270,-6),60),((-187.5,-49.5,440),('r',250,-8),70),((-240,-30,425.5),(-180,-40,425),60),((-150,-49,425.5),('r',90,-8),70),((-187.5,-20,480),(-187,-40,420),60),((-260,10,350),(-187,-40,425),45),((-120,-10,480),(-180,-38,420),50)]
stills(V,'/tmp/a.jpg',w=420,cols=4)
