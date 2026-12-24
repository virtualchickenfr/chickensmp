import sys,os; sys.path.insert(0,'/home/claude/vid/edit')
from snd import *
T=22.4; fx=Mix(T); A=fx.add
A(wind(5.0),0,.35,fin=.2,fout=.5)
for k,t in enumerate(np.arange(.1,4.7,.145)): A(['step_snow4','dig_snow1','dig_snow3','step_snow1'][k%4],t,.26+.05*(k%3),pitch=1.0+.05*(k%5),pan=.3*(-1)**k)
A('random_levelup',.05,.22,pitch=1.2)
A(whoosh(.45,400,6000,.7),4.45,.55)
for t,p in((5.2,1.0),(6.3,1.26)): A('random_orb',t,.7,pitch=p); A('block_amethyst_shimmer',t,.3,pitch=p)
for t in(5.25,6.35,7.4,7.6,8.1,8.3): A('entity_player_attack_strong1',t,.12,pitch=1.7)
A(whoosh(.45,400,6000,.7),9.25,.55)
r=np.random.default_rng(3)
for t in np.arange(9.72,10.36,.045): A('random_successful_hit' if False else 'step_stone1',t+r.uniform(-.008,.008),.2,pitch=2.4+r.uniform(-.2,.2))
A('random_levelup',10.46,.5)
A(whoosh(.45,300,5000,.7),11.65,.6); A('mob_ravager_roar1',12.0,.5,pitch=.75); A('mob_warden_roar_1',11.9,.3,pitch=.9)
for t in(12.15,12.4,12.65,12.85,13.1,13.35,13.6): A('entity_player_attack_sweep1',t,.25,pitch=.95+.05*(t%.3),pan=.2)
A('mob_blaze_breathe1',12.6,.35); A('random_explode1',13.6,.85); A('random_explode4',13.65,.5,pitch=.7)
A(whoosh(.45,400,6000,.7),14.05,.6)
for k,t in enumerate((14.5,14.75,15.0,15.3,15.55,15.75)): A(['entity_player_attack_crit1','entity_player_attack_strong2','entity_player_attack_sweep3'][k%3],t,.45,pan=.15*(-1)**k); A('damage_hit1' if k%2 else 'damage_hit2',t+.02,.3)
A('item_totem_use_totem',15.95,.3); A('entity_player_attack_crit2',15.95,.6); A('random_orb',16.15,.5); A('random_orb',16.28,.45,pitch=1.26); A('random_orb',16.4,.4,pitch=1.5)
A(whoosh(1.1,150,3500,.75),15.95,.75); A('ui_toast_challenge_complete',16.95,.3)
for t,p in((17.2,-.3),(17.65,.3),(18.7,-.6),(19.6,.6),(20.5,-.6)): A('fireworks_launch1',t-.35,.2,pan=p); A('fireworks_blast_far1',t+.35,.5,pan=p); A('fireworks_twinkle_far1',t+.8,.35,pan=p)
m=load('/home/claude/vid/mus/tt4.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); x=m*.62+fx.x*.5
v='/home/claude/vid/edit/voice_t4.wav'
if os.path.exists(v):
    y=load(v)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); x=x*(1-.55*np.clip(e/.06,0,1))[:,None]+y
n=int(.6*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,'/home/claude/vid/edit/t4_mix.wav'); print('ok')
