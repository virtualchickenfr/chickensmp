import sys,os; sys.path.insert(0,'/home/claude/vid/edit')
from snd import *
T=22.4; fx=Mix(T); A=fx.add
A(wind(5.2),0,.45,fin=.3,fout=.6); A('dig_snow2',.3,.6,pitch=.9); A('dig_snow1',.55,.45); A('block_amethyst_shimmer',.2,.3,fout=.6)
for k,t in enumerate(np.arange(1.75,4.6,.34)): A(['step_snow4','dig_snow1','dig_snow3'][k%3],t,.42-.03*k,pitch=1.05+.05*(k%2),pan=.1*(-1)**k)
def gift(t,big=0):
    A(whoosh(.35,500,6000,.7),t-.25,.5); A('entity_player_attack_strong1',t+.02,.25,pitch=1.4); A('random_chestopen',t+.25,.45,pitch=1.4)
    for k,p in enumerate((1.0,1.26,1.498,2.0)): A('random_orb',t+.45+k*.15,.5,pitch=p); A('block_amethyst_shimmer',t+.45+k*.15,.18,pitch=p)
    if big: A('ui_toast_challenge_complete',t+.5,.4); A('fireworks_blast_far1',t+.9,.6); A('fireworks_twinkle_far1',t+1.3,.5)
gift(4.8); gift(7.2); gift(9.6,1)
A(whoosh(.7,250,4000,.8),11.7,.7); A('random_levelup',12.35,.45); A(wind(10.2),12.1,.35,fin=.5,fout=1.4)
A(whoosh(1.4,150,3000,.75),15.9,.8); A('ui_toast_challenge_complete',16.95,.25); A('fireworks_launch1',17.6,.3); A('fireworks_blast_far1',18.5,.5,pan=-.3); A('fireworks_twinkle_far1',18.9,.4,pan=-.3); A('fireworks_blast_far1',19.6,.45,pan=.35); A('fireworks_twinkle_far1',20.0,.35,pan=.35)
m=load('/home/claude/vid/mus/tt3.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); x=m*.62+fx.x*.5
v='/home/claude/vid/edit/voice_t3.wav'
if os.path.exists(v):
    y=load(v)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); x=x*(1-.55*np.clip(e/.06,0,1))[:,None]+y
n=int(.6*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,'/home/claude/vid/edit/t3_mix.wav'); print('ok')
