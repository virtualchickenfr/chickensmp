"""Trailer sound: music + effects (+ voice_tr.wav if there) -> tr_mix.wav"""
import sys,os; sys.path.insert(0,'/home/claude/vid/edit')
from snd import *
B=8/3; T=23*B+8; fx=Mix(T); A=fx.add
ST=['entity_player_attack_strong1','entity_player_attack_crit1','entity_player_attack_sweep1','entity_player_attack_strong2','entity_player_attack_crit2']
A(wind(2*B+.5),0,.45,fin=1,fout=.8); A('block_amethyst_shimmer',1.2,.35,fout=.6)
def cut(t,g=.5,d=.45): A(whoosh(d,350,5000,.8),t-d*.8,g)
# farm / auction / share
cut(2*B)
for k in range(7): A(['dig_snow1','step_snow4','dig_snow3'][k%3],2*B+.35+k*.35,.5,pitch=1.35+.05*(k%3),pan=.25*(-1)**k)
cut(3*B); A('random_orb',3*B+.35,.5); A('random_orb',3*B+.95,.5,pitch=1.12); A('random_orb',3*B+1.55,.5,pitch=1.26); A('mob_villager_yes1',3*B+1.9,.35)
cut(4*B)
for j in range(4): t=4*B+.4+j*1.1; A('random_levelup' if j%2 else 'random_successful_hit',t,.4,pitch=1+.08*j); [A('step_stone1',t+.1+h*.05,.4,pitch=.9+.06*h) for h in range((4,6,7,9)[j])]
# underground
A(whoosh(1.6,100,1800,.8),6*B-1.3,1.0); A(wind(2*B+.4,90,600),6*B-.1,.9,fin=.4,fout=.6); A('liquid_lava',6*B+.4,.3); A('block_end_portal_endportal',7*B-.05,.3,dur=2.6,fout=1)
# bosses
A('mob_ravager_roar1',8*B-.02,.95,pitch=.75); A('mob_blaze_breathe1',8*B+.35,.7,pitch=.7); A('random_explode4',8*B+.05,.6,pitch=.75)
A('mob_warden_roar_1',8*B+2*B/3-.02,.85,pitch=1.15,dur=2.0,fout=.6); A('block_amethyst_shimmer',8*B+2*B/3+.2,.6,pitch=1.4)
A('mob_enderdragon_growl1',8*B+4*B/3-.02,.85,pitch=.8); A('mob_illusion_illager_mirror_move1',8*B+4*B/3+.4,.6,pitch=.8)
# relics
A(whoosh(.8,200,5000,.7),10*B-.5,.9); A('item_trident_throw1',10*B+.25,.9,pitch=.8); A('mob_blaze_breathe1',10*B+.4,.5); A('random_explode1',10*B+1.4,.6,pitch=1.1)
A('item_trident_riptide1',11*B+.15,.7,pitch=1.3); A('entity_player_attack_sweep3',11*B+.3,.8); A('entity_player_attack_sweep5',11*B+.8,.8)
for k in range(6): A('block_amethyst_shimmer',11.6*B+.25+k*.09,.35,pitch=1.5+.08*k,pan=.2*(-1)**k)
A('mob_evocation_illager_cast1',11.6*B+.1,.45); A('mob_evocation_illager_cast1',12.35*B+.1,.6,pitch=.7); A(whoosh(2.6,60,900,.85),12.35*B+.3,1.2); A('random_explode4',12.35*B+3.15,.8,pitch=.7)
# duel
cut(14*B,.8)
for k,t in enumerate(np.arange(14*B+.5,16*B-.7,.42)): A(ST[k%5],t,.55+.03*k,pan=(-.3,.3)[k%2]); A(['damage_hit1','damage_hit2'][k%2],t+.02,.35)
A('entity_player_attack_crit1',16*B-.45,.9,pitch=.85)
# kill effects
A(whoosh(.8,150,2500,.95),16*B-.3,.8); A('random_explode1',16*B+.65,.95,pitch=.8); A('random_explode4',16*B+.65,.7)
A('random_anvil_land',16*B+2*B/3+.7,.55,pitch=.6); A('random_explode4',16*B+2*B/3+.7,.8,pitch=.7); A('item_goat_horn_call0',16*B+2*B/3,.35,dur=1.4,fout=.5)
A('mob_ravager_roar3',16*B+4*B/3+.1,.6,pitch=.7); A('item_trident_riptide1',16*B+4*B/3+.2,.7,pitch=.7); A('random_explode4',16*B+4*B/3+1.2,.6,pitch=.7)
# events
A('block_bell_bell_use01',18*B+.02,.5); A('item_goat_horn_call2',18*B+.05,.5,dur=2.4,fout=.8); A('fireworks_launch1',18*B+.7,.5); A('fireworks_blast_far1',18*B+1.5,.6); A('fireworks_twinkle_far1',18*B+1.9,.5)
cut(19*B); [A('dig_snow%d'%(k%3+1),19*B+.15+k*.16,.5,pan=.3*(-1)**k) for k in range(7)]
cut(19.5*B); [A('step_stone1',19.5*B+.1+k*.14,.6,pitch=1.1,pan=.2*(-1)**k) for k in range(8)]; A('entity_player_attack_sweep1',19.5*B+.7,.5)
# crowd, sale, end
cut(20*B); A(ST[2],20*B+.6,.5); A(ST[0],20*B+1.3,.5); A(ST[3],20*B+1.9,.5)
A('block_beacon_activate',21*B-.05,.55,dur=2.4,fout=.8); A('ui_toast_challenge_complete',21*B+.2,.3); A(wind(2*B),21*B,.35,fin=.4,fout=.6)
A(whoosh(1.2,150,3000,.75),23*B-.9,.9); A('item_totem_use_totem',23*B+.25,.3,pitch=.8); A(wind(7),23*B,.4,fin=.5,fout=2)
m=load('/home/claude/vid/mus/trailer.wav')[:int(T*SR)]; m=np.vstack([m,np.zeros((len(fx.x)-len(m),2))]); x=m*.72+fx.x*.42
v='/home/claude/vid/edit/voice_tr.wav'
if os.path.exists(v):
    y=load(v)[:len(x)]; y=np.vstack([y,np.zeros((len(x)-len(y),2))]); e=np.convolve(np.abs(y).max(1),np.ones(4410)/4410,'same'); x=x*(1-.55*np.clip(e/.06,0,1))[:,None]+y
n=int(1.2*SR); x[-n:]*=np.linspace(1,0,n)[:,None]; master(x,'/home/claude/vid/edit/tr_mix.wav'); print('ok',T)
