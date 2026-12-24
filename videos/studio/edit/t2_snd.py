import sys,os; sys.path.insert(0,'/home/claude/vid/edit')
from snd import *
T=25.0; fx=Mix(T); A=fx.add
A(wind(5.2,90,600),0,.7,fin=.5,fout=.6); A('block_amethyst_shimmer',.4,.35,fout=.6)
for k,t in enumerate(np.arange(.35,4.7,.36)): A('step_stone1',t,.5,pitch=.85+.05*(k%3),pan=.2*(-1)**k)
A(whoosh(1.0,200,3500,.8),4.0,.9); A('liquid_lava',4.8,.5); A('mob_blaze_breathe1',5.0,.35,pitch=.7)
for k,t in enumerate(np.arange(5.0,7.0,.36)): A('step_stone1',t,.5,pitch=.85+.05*(k%3))
A(whoosh(.5,300,5000,.8),6.8,.8); A('mob_warden_roar_1',7.2,.85,pitch=1.15,dur=2.2,fout=.7); A('block_amethyst_shimmer',7.6,.6,pitch=1.5); A('block_beacon_activate',8.4,.5,pitch=1.4,dur=1.2,fout=.4)
A(whoosh(.5,200,4000,.8),9.2,.8); A('mob_enderdragon_growl1',9.6,.85,pitch=.8,dur=2.2,fout=.6); A('mob_illusion_illager_mirror_move1',10.0,.7,pitch=.7)
A('block_beacon_activate',10.05,.55,pitch=1.6,dur=1.8,fout=.6); A(whoosh(.4,400,6000,.8),11.7,.6); A('random_anvil_land',12.05,.3,pitch=.6); A('random_chestopen',12.48,.9,pitch=.8); A('item_totem_use_totem',12.5,.35,pitch=1.1,dur=1.4,fout=.6)
for k in range(8): A('random_orb',13.0+k*.16,.3,pitch=1+.06*k)
A(whoosh(.5,200,5000,.8),14.0,.8); A('mob_evocation_illager_cast1',14.5,.6,pitch=.7); A(whoosh(3.2,50,800,.9),15.0,1.3); A('random_explode4',18.28,.95,pitch=.7); A('random_explode1',18.28,.6,pitch=.7)
A(whoosh(.9,300,4000,.7),18.7,.6); A('ui_toast_challenge_complete',19.35,.28); A(wind(5.4,90,900),19.2,.4,fin=.5,fout=1.4)
m=load('/home/claude/vid/mus/tt2.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); x=m*.62+fx.x*.5
v='/home/claude/vid/edit/voice_t2.wav'
if os.path.exists(v):
    y=load(v)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); x=x*(1-.55*np.clip(e/.06,0,1))[:,None]+y
n=int(.6*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,'/home/claude/vid/edit/t2_mix.wav'); print('ok')
