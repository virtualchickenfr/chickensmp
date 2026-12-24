# boss: T3.py <dungeon idx 0..2> <ability> <step> <dur> [tag]
from film import *
import sys
d=int(sys.argv[1]); ab=sys.argv[2]; st=int(sys.argv[3]); dur=float(sys.argv[4]); tag=sys.argv[5] if len(sys.argv)>5 else 'T3'
B=[(198.5,18,580.5),(150.5,28,1634.5),(120.5,28,2616.5)][d]; D=['hollow_depths','frostfang_caverns','void_rift'][d]
W='chickensmp_dungeons'
et=['wither_skeleton','stray','wither_skeleton'][d]; ex=f'execute in minecraft:{W} run '
x,y,z=B
if '--start' in sys.argv:
    cmd('dungeon admin stop','stu pack','stu clear','gamemode survival Fuzed_d'); time.sleep(3)
    cmd(f'stu load {W} {x} {z} 4'); time.sleep(20)
    n=len(log()); cmd('dungeon admin cooldown Fuzed_d',f'dungeon admin start {D} normal Fuzed_d'); wait_log(r'Run #\d+: '+D,n); time.sleep(3)
    cmd('effect give Fuzed_d resistance infinite 5 true','effect give Fuzed_d regeneration infinite 5 true','dungeon admin opengate','clear Fuzed_d','stu gear Fuzed_d netherite','dungeon admin relic '+(sys.argv[sys.argv.index('--relic')+1] if '--relic' in sys.argv else 'emberreaper')+' Fuzed_d'); time.sleep(2)
    cmd(f'stu tpp {W} Camera {x} {y+12} {z-20} 0 20',f'stu tpp {W} Fuzed_d {x-1} {y} {z-9} 0 -10')
    for _ in range(40):
        n=len(log()); cmd(f'execute in minecraft:{W} if entity @e[type={et},x={x},y={y},z={z},distance=..60]'); time.sleep(1.5)
        if re.search('Test passed',log()[n:]): break
    print('boss there',flush=True); cmd(ex+f'data merge entity @e[type={et},limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] {{NoAI:1b,Rotation:[180f,0f]}}'); time.sleep(12)
if '--film' in sys.argv:
    land='--land' in sys.argv; bx,bz=(x+5.5,z-20) if not land else (x-7,z-19)
    for a,h,c,l in ((-2,2,-4,15),(2,2,-4,15),(0,6,-4,15),(-5,5,-5,15),(5,5,-5,15),(0,8,-3,14),(-3,3,-10,11),(6,2,-9,12),(-9,4,1,13),(9,4,1,13)): cmd(ex+f'setblock {int(x+a)} {int(y+h)} {int(z+c)} light[level={l}]')
    relic='emberreaper winterpiercer voidreaper'.split()[d]
    cmd(f'stu tpp {W} Camera {x} {y+12} {z-20} 0 20'); time.sleep(18)
    cmd('stu clear','gamemode survival Fuzed_d',f'stu tpp {W} Fuzed_d {bx} {y} {bz} 30 -10','effect give Fuzed_d fire_resistance infinite 1 true','effect give Fuzed_d invisibility infinite 1 true','stu gear Fuzed_d none')
    hx,hz=(x-2.1,z-5.6) if not land else (x-3.4,z-5.6)
    cmd(f'stu actor {W} me Fuzed_d {hx} {y} {hz} -12','stu armor me netherite',f'stu hold me echo_shard[item_model="chickensmp:relic/{relic}"]'); time.sleep(5)
    k=[(0,(x-.7,y+.62,z-10.7),(x-.95,y+2.7,z),68),(1,(x-1.0,y+.7,z-9.9),(x-.85,y+2.95,z),63)] if not land else [(0,(x-3.0,y+.6,z-9.6),(x+.6,y+2.6,z),58),(1,(x-1.8,y+.7,z-8.6),(x+.2,y+2.9,z),52)]
    fr=ex+f'data merge entity @e[type={et},limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] {{NoAI:1b,Rotation:[180f,0f]}}'; cmd(fr); time.sleep(2)
    n=len(log()); cmd(ex+f'data get entity @e[type={et},limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] Pos'); time.sleep(1.5); q=re.findall(r'(-?\d+\.\d+)',re.sub(r'\x1b\[[0-9;]*m','',log()[n:]).split('entity data')[-1])[:3]; print('pos',q,flush=True); B0=[float(v) for v in q] if len(q)==3 else [x,y,z]
    if d==2: cmd(ex+f'data merge entity @e[type={et},limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] {{Pos:[{x}d,{y}d,{z}d],Motion:[0d,0d,0d]}}'); time.sleep(2); cmd(ex+f'execute as @e[type=item_display,x={x},y={y},z={z},distance=..9] run data merge entity @s {{Rotation:[0f,0f]}}'); time.sleep(3)
    if not land and d:
        bx,bz=(B0[0],B0[2]) if d==1 else (x,z); k=[(0,(bx-.9,y+.7,bz-10.8),(bx-.35,y+2.9,bz),70),(1,(bx-1.1,y+.75,bz-9.9),(bx-.4,y+3.1,bz),66)]
        cmd(f'stu actor {W} me Fuzed_d {bx-1.95} {y} {bz-5.7} -10','stu armor me netherite',f'stu hold me echo_shard[item_model="chickensmp:relic/{relic}"]'); time.sleep(3)
    if land and d: k=[(0,(x-3.3,y+.6,z-10.7),(x+.5,y+3.0,z),60),(1,(x-2.2,y+.7,z-9.6),(x+.2,y+3.4,z),57)]
    n=len(log()); pre=[] if d!=2 else [c for t in(-17,-12,-7,-2,3,8,12) for c in((t,ex+f'data merge entity @e[type={et},limit=1,sort=nearest,x={x},y={y},z={z},distance=..60] {{NoAI:1b,Pos:[{x}d,{y}d,{z}d],Rotation:[180f,0f],Motion:[0d,0d,0d]}}'),(t+1,ex+f'execute as @e[type=item_display,x={x},y={y},z={z},distance=..9] run data merge entity @s {{Rotation:[0f,0f]}}'))]
    film(f'{tag}-{d}{ab}',path(k,dur,k='l',shake=.35),pre+[(-8 if ab in('meteors','eruption') else -4,'dungeon admin ability '+ab)],step=st)
