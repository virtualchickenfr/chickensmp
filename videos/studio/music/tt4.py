"""TikTok track 4: 100 BPM, D major, bright: harp + glockenspiel + strings + 808. Original melody."""
import sys; sys.path.insert(0,'/home/claude/mainwt/server-config/pack/music')
from lib import *
import numpy as np
B=.6; BAR=2.4; T=24; mix=np.zeros((int(T*SR),2)); wet=np.zeros_like(mix); rng=np.random.default_rng(5)
def add(y,t,g=1,w=0.,p=0):
    i=int(t*SR); y=y if y.ndim==2 else np.repeat(y[:,None],2,1); y=pan(y,p)*g; n=min(len(y),len(mix)-i)
    if n>0: mix[i:i+n]+=y[:n]; wet[i:i+n]+=y[:n]*w
R=r'_([A-G]s?)(?=\d)'
harp=Inst('KSHarp',R); glock=Inst('glock_medium',R); vln=Inst('VlnEns_susVib',R); cel=Inst('Cello_Section',R); horn=Inst('F_Horn',R)
def M(s): return N[s[:-1]]+12*(int(s[-1])+1)
def kick():
    t=np.arange(int(.32*SR))/SR; f=45+125*np.exp(-t*32); return np.tanh(2.2*np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-t*11))+.3*rng.standard_normal(len(t))*np.exp(-t*400)
def s808(m,d):
    n=int(d*SR); t=np.arange(n)/SR; f=440*2**((m-69)/12)*(1+.5*np.exp(-t*45)); y=np.sin(2*np.pi*np.cumsum(f)/SR); e=np.minimum(1,t*300)*np.exp(-t*1.3)*np.clip((d-t)*30,0,1); return np.tanh(2.6*y*e)*.8
def clap():
    t=np.arange(int(.28*SR))/SR; n=filt(rng.standard_normal((len(t),2)),900,7500); e=sum(np.where(t>=a,np.exp(-(t-a)*k),0)*g for a,k,g in((0,160,.6),(.012,160,.7),(.025,20,1))); return n*e[:,None]*.6
def hat(d=.05): t=np.arange(int(.12*SR))/SR; return filt(rng.standard_normal((len(t),2)),7500)*np.exp(-t/d*2.2)[:,None]*.35
def bells(g=1):
    t=np.arange(int(.16*SR))/SR; y=sum(np.sin(2*np.pi*f*t+rng.random()*6)*rng.random() for f in rng.uniform(4200,9800,26)); return (y/7*np.exp(-t*24)*np.minimum(1,t*600))*g
def riser(d): t=np.linspace(0,1,int(d*SR)); y=filt(rng.standard_normal((len(t),2)),500,9000); return y*(t**3)[:,None]*.5
def boom():
    t=np.arange(int(2.4*SR))/SR; return np.tanh(3*np.sin(2*np.pi*np.cumsum(34+60*np.exp(-t*9))/SR)*np.exp(-t*1.9))
ch=[['D3','A3','D4','Fs4','A4'],['B2','Fs3','B3','D4','Fs4'],['G2','D3','G3','B3','D4'],['A2','E3','A3','Cs4','E4']]; root=['D1','B0','G1','A1']
lead=[[('Fs6',0,.5),('A6',.5,.5),('Fs6',1,.5),('D6',1.5,1),('E6',2.5,.5),('Fs6',3,1)],[('D6',0,.5),('Fs6',.5,.5),('B6',1,1),('A6',2,.5),('Fs6',2.5,.5),('D6',3,1)],[('B5',0,.5),('D6',.5,.5),('G6',1,1),('Fs6',2,.5),('D6',2.5,.5),('B5',3,1)],[('Cs6',0,.5),('E6',.5,.5),('A6',1,1),('B6',2,.5),('A6',2.5,.5),('E6',3,1)]]
for b in range(8):
    t0=b*BAR; c=ch[b%4]; drop=b>=2; last=b==7
    if last: c=ch[0]
    for k in range(8 if not last else 1):
        add(harp.note(M(c[[0,2,3,4,3,2,3,1][k]]),.8,vel=.9),t0+k*B/2,.75,.35,-.25+.1*(k%3))
    if last:
        for q in c: add(harp.note(M(q),2.5),t0,.6,.5)
    for q in c[1:4]: add(cel.note(M(q),BAR*.98,att=.25,rel=.6),t0,.26 if drop else .16,.4,.2)
    if drop and not last: add(vln.note(M(c[4]),BAR,att=.3,rel=.5),t0,.2,.4,-.2); add(vln.note(M(c[3])+12,BAR,att=.3,rel=.5),t0,.13,.4,.3)
    for n,a,d in (lead[b%4] if not last else [('Fs6',0,3),('A6',.5,3)]): add(glock.note(M(n),1.2,rel=.6),t0+a*B,.55,.5,.15)
    for k in range(8 if not last else 1): add(hat(.07 if k%2 else .03),t0+k*B/2,.3,.15,.35*(-1)**k)
    if drop and not last:
        for k in ([0,.75,2.5] if b%2==0 else [0,1.5,2.25,2.75]): add(kick(),t0+k*B,.62)
        add(s808(M(root[b%4]),.8),t0,.55); add(s808(M(root[b%4]),.55),t0+1.5*B,.5); add(s808(M(root[b%4])+(12 if b%2 else 7),.75),t0+2.5*B,.45)
        add(clap(),t0+2*B,.7,.25)
        for k in range(16): add(hat(.03 if k%4 else .06),t0+k*B/4,.55 if k%2==0 else .32,0,.2*(-1)**k)
        for k in range(3): add(hat(.02),t0+3.5*B+k*B/6,.4)
add(riser(2.2),2.6,.9,.2); add(boom(),4.8,.6,.2); add(boom(),7*BAR,.6,.3)
add(boom(),9.6,.5,.2); add(riser(1.8),10.1,.6,.2); add(boom(),12.0,.5,.3)
for q in('D3','A3'): add(horn.note(M(q),1.0,att=.03,rel=.5),12.0,.4,.4)
g=np.random.default_rng(2); ir=g.standard_normal((int(2.4*SR),2)); tt=np.arange(len(ir))/SR; ir=filt(ir*np.exp(-tt*2.9)[:,None],250,7000); ir/=np.sqrt((ir**2).sum(0)); w=np.stack([fftconvolve(wet[:,c],ir[:,c])[:len(mix)] for c in(0,1)],1)
x=mix+w*.55; x=filt(x,28); x/=np.abs(x).max(); x=np.tanh(x*2.1)/np.tanh(2.1); e=np.ones(len(x)); a=int(21.6*SR); e[a:]=np.linspace(1,0,len(x)-a)**2; x*=e[:,None]*.89
from scipy.io import wavfile; wavfile.write('/home/claude/vid/mus/tt4.wav',SR,(x*32767).astype(np.int16)); print('ok',np.sqrt((x**2).mean()))
