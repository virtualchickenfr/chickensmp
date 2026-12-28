"""Sound of the hiring TikToks: python3 h_snd.py <1..5>"""
import sys,os; sys.path.insert(0,'/home/claude/vid/edit'); v=int(sys.argv[1]); sys.argv=['x','x']
from snd import *; from h import V
d=V[v]; T=d['T']; fx=Mix(T); A=fx.add; ATK=['entity_player_attack_crit1','entity_player_attack_strong2','entity_player_attack_sweep3','entity_player_attack_strong1']
def clip(n,a,b,s,sp):
    L=b-a; ev=lambda q,f,g,**k:(A(f,a+(q-s)/sp,g,**k) if 0<=(q-s)/sp<L-.03 else None)
    if n in('T3-0fireRing','V-v4','T3-0beam'):
        A('mob_ravager_roar1' if n!='T3-0beam' else 'mob_ravager_roar3',a,.5,pitch=.75,dur=L+.3,fout=.2); A('mob_blaze_breathe1',a+.2,.35,dur=L)
        if n=='V-v4': [ev(q,'entity_player_attack_sweep1',.25) for q in(.15,.4,.7,1.0,1.4,1.8)]; ev(1.4,'random_explode1',.7)
        if n=='T3-0fireRing': ev(.9,'random_explode4',.5,pitch=.7)
        if n=='T3-0beam': ev(1.3,'block_beacon_activate',.6,pitch=1.4)
    elif n=='V-v5':
        for k,q in enumerate((.1,.35,.6,.9,1.15,1.35,1.8,2.1)): ev(q,ATK[k%4],.45,pan=.15*(-1)**k)
        ev(1.55,'item_totem_use_totem',.35)
    elif n=='T5-snow':
        for k in range(8): ev(1.3+.3*k,ATK[k%4],.4,pan=.2*(-1)**k)
    elif n=='S-chest': ev(1.9,'random_chestopen',.9); ev(2.0,'block_beacon_activate',.6,pitch=1.2); ev(2.3,'ui_toast_challenge_complete',.4); ev(1.6,'random_anvil_land',.35,pitch=.6)
    elif n=='S-relicB': A('block_end_portal_endportal',a,.35,pitch=1.3,dur=L,fout=.2); ev(2.9,'random_explode1',.6); ev(1.0,'mob_illusion_illager_mirror_move1',.6)
    elif n=='S-relicA': ev(.4,'mob_evocation_illager_cast1',.6)
    elif n=='T4-train': A('minecart_base',a,.6,pitch=1.2,dur=L,fout=.1); ev(1.6,'item_goat_horn_call0',.45,pitch=1.3); ev(2.35,'random_explode1',.9)
    elif n=='H-kraken': A('block_end_portal_endportal',a,.25,pitch=.8,dur=L,fout=.3); ev(.75,'mob_warden_roar_1',.5,pitch=1.2); ev(1.0,'item_trident_riptide1',.6); ev(2.2,'random_explode4',.4,pitch=.8)
    elif n=='H-meteor': ev(.6,'liquid_lava',.4); ev(1.0,'random_explode1',1.0); ev(1.03,'random_explode4',.7,pitch=.7)
    elif n=='H-chicken_god': ev(.8,'block_bell_bell_use01',.5); ev(1.2,'random_explode4',.6,pitch=.8); ev(1.5,'mob_enderdragon_growl1',.35,pitch=1.6)
    elif n=='V-v6':
        for t,p in((.45,-.3),(.9,.3),(1.9,-.5),(2.8,.5),(3.6,-.5)):
            if a+t<T-.8: A('fireworks_launch1',a+max(0,t-.35),.2,pan=p); A('fireworks_blast_far1',a+t+.2,.5,pan=p); A('fireworks_twinkle_far1',a+t+.65,.35,pan=p)
    elif n in('V-v1',): [A('step_snow1' if k%2 else 'step_snow4',a+.15*k,.3,pan=.2*(-1)**k) for k in range(int(L/.15))]
    elif n=='H-judgement': ev(1.3,'block_beacon_activate',.4,pitch=.8); ev(2.72,'random_explode1',1.0); ev(2.74,'ambient_weather_thunder1',.7); ev(2.76,'random_anvil_land',.5,pitch=.5)
    elif n=='H-supernova': A('block_end_portal_endportal',a,.25,pitch=1.2,dur=min(L,max(.1,3.7-s)),fout=.1) if s<3.6 else None; ev(3.95,'random_explode1',1.0); ev(3.98,'random_explode4',.8,pitch=.7); ev(4.15,'fireworks_twinkle_far1',.7)
    elif n in('S-1beam','S-2beam'): A('mob_ravager_roar3' if n=='S-2beam' else 'mob_warden_roar_1',a,.4,pitch=.8 if n=='S-2beam' else 1.3,dur=L+.2,fout=.2); ev(1.2,'block_beacon_activate',.7,pitch=1.4); ev(1.25,'item_trident_throw1',.5,pitch=.7)
    elif n in('S-h1',): [A('step_stone1',a+.1+.32*k,.45,pan=.2*(-1)**k) for k in range(int(L/.32))]
    elif n=='S-end': A(wind(L,200,900),a,.5,fin=.3,fout=.1)
    elif n=='T6': A(wind(L,200,1100),a,.8,fin=.3,fout=.2)
    elif n=='T1': A(wind(L),a,.4,fin=.2,fout=.2); [A('step_snow1',a+.3*k,.35) for k in range(8)]
C=d['CUT']
for n,a,b,s,sp in C:
    if n not in('EDIT','REW','SLOW','CUTS'): clip(n,a,b,s,sp)
    if n=='CUTS': [clip(q,a+k*.6,a+(k+1)*.6,z,1) for k,(q,z) in enumerate((('S-chest',2.0),('H-kraken',1.0),('S-relicB',2.3),('H-meteor',1.0)))]
    if a and b-a>1: A(whoosh(.45,400,6000,.7),a-.35,.5)
    elif a: A(whoosh(.22,600,7000,.6),a-.13,.35)
A(whoosh(.9,150,3500,.75),d['END']-.75,.6); A('random_levelup',d['END']+.55,.35); A('random_orb',d['END']+1.6,.6); A('random_orb',d['END']+1.72,.5,pitch=1.26)
if v==1:
    click=filt(rng.standard_normal((int(.03*SR),2)),1800,9000)*np.exp(-np.arange(int(.03*SR))/SR*220)[:,None]
    for k in range(6): A(click,4.8+.3*k,1.3); A(click,4.84+.3*k,.8,pitch=.7); A('entity_player_attack_sweep1',4.8+.3*k,.18,pitch=2.2)
    A(load('entity_player_attack_sweep1'),.5,.0)
if v==3: # freeze frame = camera click
    click=filt(rng.standard_normal((int(.05*SR),2)),1500,9000)*np.exp(-np.arange(int(.05*SR))/SR*120)[:,None]
    A(click,3.35,1.6); A(click,3.43,1.2,pitch=.8)
for q,_,_ in d.get('TAG',[]): A('random_successful_hit',q+.02,.4,pitch=1.4)
if v==10:
    A(filt(rng.standard_normal((int(1.5*SR),2)),900,6000)*np.interp(np.arange(int(1.5*SR)),[0,2000,int(1.4*SR),int(1.5*SR)],[0,.35,.5,0])[:,None]*(1+.6*np.sin(np.arange(int(1.5*SR))/SR*2*np.pi*np.linspace(9,22,int(1.5*SR))))[:,None],2.85,.6)
    A('mob_illusion_illager_mirror_move1',2.4,.5,pitch=.6); A(wind(1.8,100,700),4.8,.8,fin=.2,fout=.1)
    click=filt(rng.standard_normal((int(.05*SR),2)),1500,9000)*np.exp(-np.arange(int(.05*SR))/SR*120)[:,None]; A(click,6.6,1.6); A(click,6.68,1.2,pitch=.8); A('random_levelup',6.8,.3,pitch=1.3)
    A('random_explode1',8.2,.9); A('fireworks_twinkle_far1',8.4,.7)
if 'CLOCK' in d:
    for q,_ in d['CLOCK']: A('random_successful_hit',q+.02,.35,pitch=1.4)
m=load(f'/home/claude/vid/mus/h{v}.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); x=m*.62+fx.x*.5
vf=f'/home/claude/vid/edit/voice_h{v}.wav'
if os.path.exists(vf):
    y=load(vf)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); x=x*(1-.55*np.clip(e/.06,0,1))[:,None]+y
if v==3: # sign 2: the sound is really gone, it comes back with the next shot
    g=np.ones(len(x)); i,j=int(4.95*SR),int(7.0*SR); g[i:j]=0; k=int(.06*SR); g[i-k:i]=np.linspace(1,0,k); g[j:j+k]=np.linspace(0,1,k); x=x*g[:,None]
n=int(.6*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,f'/home/claude/vid/edit/h{v}_mix.wav'); print('ok',v)
