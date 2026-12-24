from film import *
cmd('stu wx Spawn clear 1200','stu load Spawn -187 425 8','stu tpp Spawn Camera -187 -20 425 0 40','tick rate 20'); time.sleep(25)
C=(-187.5,-46,425.5)
k=[(0,(-262,-34,470),C,60),(.5,(-235,-22,495),C,60),(1,(-187,-14,505),C,60)]
f=film('test1',path(k,3),step=9,warm=6)
sheet([f],'/tmp/a.jpg',n=6,cols=3,w=640)
