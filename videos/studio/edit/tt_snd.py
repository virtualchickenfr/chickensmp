import sys; sys.path.insert(0,'/home/claude/vid/edit')
from snd import *
T=22.4; fx=Mix(T); A=fx.add
A(wind(5.2),0,.5,fin=.4,fout=.6)
for k,t in enumerate(np.linspace(.9,2.6,11)): A(['dig_snow1','dig_snow2','dig_snow3'][k%3],t,.35+.35*(k/10),pitch=.8+.03*(k%4),pan=-.4+.08*k)
A('block_amethyst_shimmer',.5,.35,fout=.6); A(whoosh(1.5,250,3500,.75),3.35,.9)
A('block_beacon_activate',4.8,.45,dur=2.2,fout=.8); A(whoosh(.35,900,7000,.5),5.45,.7); A('random_successful_hit',6.05,.6,pitch=1.2); A('random_levelup',6.08,.4)
A(whoosh(.5,300,5000,.8),8.0,.8); A('mob_ravager_roar1',8.42,.9,pitch=.8); A('mob_wither_spawn',8.5,.18,dur=2.2,fout=1); A('liquid_lava',8.4,.4)
A('mob_blaze_breathe1',8.65,.8,pitch=.7); A('random_explode4',8.72,.5,pitch=.8)
A('item_goat_horn_call2',10.72,.55,pitch=1.1,dur=1.5,fout=.7); A('minecart_base',10.8,.7,dur=2.2,fin=.25,fout=.5)
A('random_explode1',12.2,.95,pitch=1.15); A('random_anvil_land',12.2,.6,pitch=.7); A('entity_player_attack_strong1',12.19,.8)
A(whoosh(1.7,180,3000,.7),13.1,1.0); A(wind(2.4),13.2,.6,fout=1)
for k,t in enumerate([14.55,15.0,15.42,15.86,16.25,16.6]): A(['entity_player_attack_strong1','entity_player_attack_crit1','entity_player_attack_sweep1','entity_player_attack_strong2'][k%4],t,.6+.05*k,pan=(-.3,.3)[k%2]); A(['damage_hit1','damage_hit2'][k%2],t+.02,.35)
A(whoosh(.6,300,4000,.8),16.35,.7); A('ui_toast_challenge_complete',16.9,.28); A(whoosh(.4,1000,8000,.5),17.45,.35); A(wind(5.5),16.9,.35,fin=.5,fout=1.2)
m=load('/home/claude/vid/mus/tt.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); f=fx.x
import os
v='/home/claude/vid/edit/voice_tt.wav'; x=m*.62+f*.5
if os.path.exists(v): 
    y=load(v)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); d=1-.55*np.clip(e/.06,0,1); x=x*d[:,None]+y*1.0
n=int(.5*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,'/home/claude/vid/edit/tt_mix.wav')
