"""TikTok 3 (gift hunt), portrait: G.py <g1|g2|g3|g4|g5> <step>"""
from film import *
import sys,math
k=sys.argv[1]; st=int(sys.argv[2]); O='execute in minecraft:overworld run '; X='&#'
def gy(*P):
    """height of the ground at x z"""
    r=[]
    for x,z in P:
        n=len(log()); cmd(O+'kill @e[tag=gq]',f'execute in minecraft:overworld positioned {x} 0 {z} positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {{Tags:["gq"]}}','data get entity @e[tag=gq,limit=1] Pos[1]')
        for _ in range(40):
            time.sleep(.1); m=re.search(r'entity data: (-?[\d.]+)d',re.sub(r'\x1b\[[0-9;]*m','',log()[n:]))
            if m: break
        r.append(float(m.group(1)) if m else -49.)
    return r
def scene(t,bio=True):
    cmd('stu clear','stu gclear','stu snow go -187 425 400','stu biome Spawn -187 425 104 snowy_plains',f'stu wx Spawn clear {t}')
    for n in('Fuzed_d','CarbonCPVP'): cmd(f'gamemode spectator {n}',f'stu tpp chickensmp_dungeons {n} 56 200 -400 0 0')
def cam0(x,y,z): cmd(f'stu tpp Spawn Camera {x} {y} {z} 0 10'); time.sleep(6 if st>1 else 20)
def yaw(a,b): return math.degrees(math.atan2(-(b[0]-a[0]),b[1]-a[1]))
R=dict(red='&#00FC00$500K &f+ &#00A4FCPlus Key',purple='&#A303F9250 Shards &f+ &#FCE300Supreme Key',gold='&#00FC00$5M &f+ &#FC0000Crimson Key')
def opening(name,kind,P,D,skin,t,dist,dur,lamps=(),armor='none',up=1.05,fov=58):
    """P gift x z, D camera looking direction (dx,dz)"""
    scene(t); L=math.hypot(*D); d=(D[0]/L,D[1]/L); r=(-d[1],d[0]); cam0(P[0]-d[0]*6,-46,P[1]-d[1]*6)
    y,=gy(P); A=(P[0]+r[0]*1.3+d[0]*.35,P[1]+r[1]*1.3+d[1]*.35); ya,=gy(A); print(name,'y',y,ya,flush=True)
    for x,z,b in lamps: q,=gy((x,z)); cmd(O+f'setblock {math.floor(x)} {math.floor(q)} {math.floor(z)} {b}')
    cmd(f'stu gift Spawn g {kind} {P[0]} {y} {P[1]} {yaw(P,(P[0]-d[0],P[1]-d[1]))+14:.1f}',f'stu actor Spawn me {skin} {A[0]:.2f} {ya} {A[1]:.2f} {yaw(A,P):.1f}',f'stu armor me {armor}'); time.sleep(3)
    c=lambda dd,h,o:(P[0]-d[0]*dd+r[0]*o,y+h,P[1]-d[1]*dd+r[1]*o); T=lambda h,o:(P[0]+r[0]*o,y+h,P[1]+r[1]*o)
    film(name,path([(0,c(dist,1.0,-.7),T(up,.4),fov),(1,c(dist-.5,1.1,-.3),T(up+.1,.4),fov-2)],dur,k='l',shake=.2),[(0,'stu swing me'),(1,f'stu gopen g {"chickensmp:shardy_shard" if kind=="purple" else "chickensmp:gift_coin"} {R[kind]}')],step=st)
if k=='g1':
    P=(-212.5,412.5); scene(300); cam0(-216,-46,409); E=[(-208.5,411.5,'green'),(-209.5,418.5,'purple'),(-204.5,416.5,'red'),(-202.5,424.5,'gold')]
    y,ya,*Y=gy(P,(P[0]+1.0,P[1]+1.05),*[e[:2] for e in E]); y=ya=min(y,ya); print(y,ya,Y,flush=True)
    cmd(f'stu gift Spawn g red {P[0]} {y} {P[1]} 150'); [cmd(f'stu gift Spawn e{i} {e[2]} {e[0]} {q} {e[1]} {100+50*i}') for i,(e,q) in enumerate(zip(E,Y))]
    cmd(f'stu actor Spawn me Fuzed_d {P[0]-.28} {ya} {P[1]+1.06} -165','stu pose me sneaking'); time.sleep(3)
    film('G-g1',path([(0,(P[0]-1.75,y+.62,P[1]-1.55),(P[0]+.55,y+.72,P[1]+.6),62),(1,(P[0]-2.15,y+1.02,P[1]-2.0),(P[0]+1.1,y+1.12,P[1]+1.3),60)],5.0,k='io',shake=.15),[(6,'stu swing me'),(30,'stu swing me'),(56,'stu swing me')],step=st)
if k=='g2': opening('G-g2','red',(-196.5,436.5),(1,-1),'CarbonCPVP',700,5.0,2.7,armor='diamond')
if k=='g3': opening('G-g3','purple',(-224.5,488.5),(.55,-1),'ItzPinguTime',12500,5.0,2.7)
if k=='g4': opening('G-g4','gold',(-174.5,425.5),(-1,.06),'ChickenSMP_',17800,5.0,2.7,lamps=[(-176.5,423.2,'lantern'),(-177.5,428.0,'lantern'),(-172.5,427.6,'lantern')])
if k=='g5':
    C=(-225.5,486.5); scene(17800); cam0(-228,-44,496); y,=gy(C); print(y,flush=True); y=int(y); cmd(O+f'fill -240 {y} 472 -211 {y+5} 500 air',O+f'fill -240 {y-1} 472 -211 {y-1} 500 snow_block',O+f'fill -240 {y-3} 472 -211 {y-2} 500 dirt',*[O+f'setblock {a} {y+h} {b} light[level={l}]' for a,h,b,l in((-226,3,491,13),(-229,2,488,11),(-222,2,488,11))])
    cmd(f'stu actor Spawn me Fuzed_d {C[0]} {y} {C[1]} 0'); n=0; kinds=['red','green','red','purple','green','red','gold','green','red','red','purple','green','red','green','gold','red','purple','green','purple','red']
    for m,rad in((8,2.1),(12,3.25)):
        for i in range(m):
            a=math.radians(-118+236*i/(m-1)); x,z=C[0]+math.sin(a)*rad,C[1]+math.cos(a)*rad*.8-.2; cmd(f'stu gift Spawn a{n} {kinds[n]} {x:.2f} {y} {z:.2f} {-math.degrees(a)*.6+((n*37)%40-20):.0f}'); n+=1
    cmd(f'stu label Spawn {C[0]} {y+2.1} {C[1]} 1.0 &8[&#FF3B3BX&#FF7070M&#FFA8A8A&#FFFFFFS&#8BE79B2&#2FA5576&8] &fFuzed_d'); time.sleep(3)
    film('G-g5',path([(0,(C[0]+1.4,y+3.5,C[1]+7.2),(C[0],y+1.15,C[1]),52),(.42,(C[0]+.4,y+2.3,C[1]+7.6),(C[0],y+1.5,C[1]),52),(.62,(C[0]-.2,y+1.5,C[1]+8.6),(C[0],y+4.2,C[1]),58),(1,(C[0]-.9,y+1.4,C[1]+9.4),(C[0],y+4.9,C[1]),58)],10.4,k='l',shake=.1),[(30,'stu swing me'),(60,'stu swing me')],step=st)
