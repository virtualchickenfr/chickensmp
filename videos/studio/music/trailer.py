"""Trailer music: 90 BPM, D minor -> D major end. Strings, horns, harp, big drums + synth low end. Original."""
import sys; sys.path.insert(0,'/home/claude/mainwt/server-config/pack/music')
from lib import *
import numpy as np
B=60/90; BAR=4*B; NB=25; T=NB*BAR+5; mix=np.zeros((int(T*SR),2)); wet=np.zeros_like(mix); rng=np.random.default_rng(9)
def add(y,t,g=1,w=0.,p=0):
    i=int(t*SR); y=y if y.ndim==2 else np.repeat(y[:,None],2,1); y=pan(y,p)*g; n=min(len(y),len(mix)-i)
    if n>0 and i>=0: mix[i:i+n]+=y[:n]; wet[i:i+n]+=y[:n]*w
R=r'_([A-G]s?)(?=\d)'; Rv=r'_([A-G]s?)(?=\d_v1)'
harp=Inst('KSHarp',R); glock=Inst('glock_medium',R); vln=Inst('VlnEns_susVib',Rv); vla=Inst('ViolaEns',Rv); cel=Inst('Cello_Section',Rv); bas=Inst('Contrabass',Rv); horn=Inst('F_Horn',R); flute=Inst('LDFlute_susvib',R)
import glob
drum=[load(f) for f in sorted(glob.glob(S+'*EthnicLargeMallet_hit_*'))]; drum=[d/np.abs(d).max() for d in drum]; roll=[load(f) for f in sorted(glob.glob(S+'*Timpani3_Roll*'))]; roll=[r/np.abs(r).max() for r in roll]; gong=[load(f) for f in sorted(glob.glob(S+'*gong*'))]; gong=[r/np.abs(r).max() for r in gong]
def M(s): return N[s[:-1]]+12*(int(s[-1])+1)
def boom(d=2.6,f0=36): t=np.arange(int(d*SR))/SR; return np.tanh(3*np.sin(2*np.pi*np.cumsum(f0+70*np.exp(-t*10))/SR)*np.exp(-t*1.7))
def tick(d=.03): t=np.arange(int(.1*SR))/SR; return filt(rng.standard_normal((len(t),2)),5000)*np.exp(-t/d*2)[:,None]*.3
def riser(d): t=np.linspace(0,1,int(d*SR)); return filt(rng.standard_normal((len(t),2)),400,8000)*(t**2.6)[:,None]*.5
def pulse(m,d):
    n=int(d*SR); t=np.arange(n)/SR; f=440*2**((m-69)/12); y=sum(np.sin(2*np.pi*f*k*t*(1+.002*(k%2)))/k for k in range(1,9)); return filt(np.repeat((y*np.exp(-t*7)*np.minimum(1,t*400))[:,None],2,1),None,900)*.5
D=['D','F','A']; prog=[('D2',['D3','A3','D4','F4','A4']),('As1',['D3','F3','As3','D4','F4']),('F1',['C3','F3','A3','C4','F4']),('C2',['C3','G3','C4','E4','G4'])]
maj=[('G1',['B2','D3','G3','B3','D4']),('As1',['D3','F3','As3','D4','F4']),('C2',['C3','E3','G3','C4','E4']),('D2',['D3','A3','D4','Fs4','A4']),('D2',['D3','A3','D4','Fs4','A4'])]
mel=[[('A4',0,1.5),('D5',1.5,.5),('F5',2,1),('E5',3,1)],[('D5',0,2),('F5',2,1),('G5',3,1)],[('A5',0,1.5),('G5',1.5,.5),('F5',2,1),('C5',3,1)],[('E5',0,2),('G5',2,1),('E5',3,1)]]
# bars: 0-1 intro, 2-5 economy (harp pulse), 6-7 down into the cave, 8-13 dungeons/relics (full), 14-15 breath, 16-19 duel/effects/events full, 20-23 end (major)
for b in range(NB):
    t0=b*BAR; r,c=(maj[b-20] if b>=20 else prog[b%4]); full=8<=b<14 or 16<=b<20 or b in(20,21,22); end=b>=23; intro=b<2; cave=b in(6,7); breath=b in(14,15)
    if end and b==24: continue
    d=BAR*(2.4 if b==23 else 1)
    add(bas.note(M(r)+12 if M(r)<30 else M(r),d,att=.15,rel=.8),t0,.42 if full or end else .28,.3)
    for q,i in((c[0],0),(c[1],1)): add(cel.note(M(q),d,att=.3 if not full else .06,rel=.7),t0,.34 if full or end else .24,.45,.25-.2*i)
    for q in c[2:4]: add(vla.note(M(q),d,att=.35 if not full else .08,rel=.7),t0,.26 if full or end else (.17 if not cave else .1),.5,-.1)
    if not cave: add(vln.note(M(c[4]),d,att=.5 if not full else .1,rel=.8),t0,.2 if full or end else .11,.55,-.3)
    if intro or 2<=b<6 or breath or end:
        for k in range(8 if not end else 16):
            if end and k*B/2>4*BAR*.4: break
            add(harp.note(M(c[[0,1,2,3,4,3,2,1][k%8]])+(12 if k%8 in(4,) else 0),1.4,rel=.9),t0+k*B/2,.42 if not intro else .32,.6,-.3+.08*k%.6)
    if 2<=b<6:
        for k in range(8): add(pulse(M(r)+12,.32),t0+k*B/2,.4)
        for k in(1,3): add(tick(.05),t0+k*B,.6,.2)
        for n,a,l in mel[b%4]: add(glock.note(M(n)+12,1,rel=.6),t0+a*B,.28,.6,.2)
        add(drum[3],t0,.35,.3)
    if full:
        for n,a,l in (mel[b%4] if b<20 else [('B4',0,1.5),('D5',1.5,.5),('G5',2,2)] if b==20 else [('D5',0,1.5),('F5',1.5,.5),('As5',2,2)] if b==21 else [('E5',0,1),('G5',1,1),('C6',2,2)]):
            add(horn.note(M(n)-12,l*B,att=.03,rel=.4),t0+a*B,.5,.5,.1); add(vln.note(M(n),l*B,att=.05,rel=.3),t0+a*B,.32,.5,-.3); add(vln.note(M(n)+12,l*B,att=.05,rel=.3),t0+a*B,.18,.5,-.4)
        for k in(0,1.5,2.5): add(drum[2 if k==0 else 0],t0+k*B,.8 if k==0 else .5,.35,.1); 
        for k in(3.25,3.5,3.75): add(drum[0],t0+k*B,.35,.3,.2)
        for k in range(8): add(cel.note(M(c[0]),.16,att=.01,rel=.08,start=.12),t0+k*B/2,.5 if k%2==0 else .34,.25,.2); add(tick(.03),t0+k*B/2,.35,.1,.3*(-1)**k)
        for k in range(16): add(pulse(M(r)+12,.16),t0+k*B/4,.26 if k%4 else .4)
        add(boom(1.6),t0,.42)
    if cave: add(boom(2.6,30),t0,.5,.3); add(gong[0],t0,.25,.5)
    if end: 
        for n,a,l in [('D5',0,2),('A5',2,2),('D6',4,6)]: add(vln.note(M(n),l*B,att=.2,rel=1),t0+a*B,.24,.6,-.2); add(glock.note(M(n)+12,2,rel=1),t0+a*B,.3,.7,.2)
        for q in('D3','A3','D4','Fs4'): add(horn.note(M(q),d*.9,att=.1,rel=1),t0,.3,.5)
        add(boom(3),t0,.6,.3); add(drum[2],t0,.8,.4)
for t1 in(2,8,16,20,23): add(riser(BAR*.9),t1*BAR-BAR*.92,.5,.3)
for t1 in(8,16): add(roll[-1][:int(BAR*SR)]*np.linspace(.1,1,int(BAR*SR))[:min(len(roll[-1]),int(BAR*SR)),None] if len(roll[-1])>=int(BAR*SR) else roll[-1],(t1-1)*BAR,.5,.4); add(boom(3),t1*BAR,.7,.3); add(gong[1],t1*BAR,.35,.5); add(drum[1],t1*BAR,.9,.4)
g=np.random.default_rng(2); ir=g.standard_normal((int(3.4*SR),2)); tt=np.arange(len(ir))/SR; ir=filt(ir*np.exp(-tt*2.1)[:,None],220,6500); ir/=np.sqrt((ir**2).sum(0)); w=np.stack([fftconvolve(wet[:,c],ir[:,c])[:len(mix)] for c in(0,1)],1)
x=filt(mix+w*.7,30); x/=np.percentile(np.abs(x),99.97); x=np.tanh(x*1.5)/np.tanh(1.5); a=int((T-2.2)*SR); x[a:]*=np.linspace(1,0,len(x)-a)[:,None]**1.5
from scipy.io import wavfile; wavfile.write('/home/claude/vid/mus/trailer.wav',SR,(np.clip(x*.89,-1,1)*32767).astype(np.int16)); print('ok',T,np.sqrt((x**2).mean()))
