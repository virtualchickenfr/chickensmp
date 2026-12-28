"""Five short tracks for the hiring TikToks, 100 BPM, original. python3 hire.py -> h1..h5.wav
Per bar one letter: . = only harp/hats, D = full beat, q = almost silent, L = last bar (rings out)"""
import sys; sys.path.insert(0,'/home/claude/mainwt/server-config/pack/music')
from lib import *
import numpy as np
from scipy.io import wavfile
B=.6; BAR=2.4; R=r'_([A-G]s?)(?=\d)'
harp=Inst('KSHarp',R); glock=Inst('glock_medium',R); vln=Inst('VlnEns_susVib',R); cel=Inst('Cello_Section',R); horn=Inst('F_Horn',R)
def M(s): return N[s[:-1]]+12*(int(s[-1])+1)
def make(name,bars,ch,root,lead,tr=0,plan='harp',kicks=((0,.75,2.5),(0,1.5,2.25,2.75)),seed=5):
    rng=np.random.default_rng(seed); T=len(bars)*BAR+1.2; mix=np.zeros((int(T*SR),2)); wet=np.zeros_like(mix)
    def add(y,t,g=1,w=0.,p=0):
        i=int(t*SR); y=y if y.ndim==2 else np.repeat(y[:,None],2,1); y=pan(y,p)*g; n=min(len(y),len(mix)-i)
        if n>0: mix[i:i+n]+=y[:n]; wet[i:i+n]+=y[:n]*w
    def kick():
        t=np.arange(int(.32*SR))/SR; f=45+125*np.exp(-t*32); return np.tanh(2.2*np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-t*11))+.3*rng.standard_normal(len(t))*np.exp(-t*400)
    def s808(m,d):
        n=int(d*SR); t=np.arange(n)/SR; f=440*2**((m-69)/12)*(1+.5*np.exp(-t*45)); y=np.sin(2*np.pi*np.cumsum(f)/SR); e=np.minimum(1,t*300)*np.exp(-t*1.3)*np.clip((d-t)*30,0,1); return np.tanh(2.6*y*e)*.8
    def clap():
        t=np.arange(int(.28*SR))/SR; n=filt(rng.standard_normal((len(t),2)),900,7500); e=sum(np.where(t>=a,np.exp(-(t-a)*k),0)*g for a,k,g in((0,160,.6),(.012,160,.7),(.025,20,1))); return n*e[:,None]*.6
    def hat(d=.05): t=np.arange(int(.12*SR))/SR; return filt(rng.standard_normal((len(t),2)),7500)*np.exp(-t/d*2.2)[:,None]*.35
    def riser(d): t=np.linspace(0,1,int(d*SR)); y=filt(rng.standard_normal((len(t),2)),500,9000); return y*(t**3)[:,None]*.5
    def boom(): t=np.arange(int(2.4*SR))/SR; return np.tanh(3*np.sin(2*np.pi*np.cumsum(34+60*np.exp(-t*9))/SR)*np.exp(-t*1.9))
    for b,k in enumerate(bars):
        t0=b*BAR; c=[M(x)+tr for x in (ch[b%4] if k!='L' else ch[0])]; prev=bars[b-1] if b else ''; r=M(root[b%4])+tr
        if k=='L':
            add(boom(),t0,.6,.3)
            for q in c: add(harp.note(q,2.8),t0,.6,.5)
            for q in c[1:4]: add(cel.note(q,BAR*1.2,att=.2,rel=.8),t0,.25,.4,.2)
            for n,a,d in lead[0][:2]: add(glock.note(M(n)+tr,1.6,rel=.6),t0+a*B,.5,.5,.15)
            continue
        if k=='q': add(harp.note(c[2],2.2),t0,.4,.6); add(cel.note(c[1],BAR*.98,att=.5,rel=.6),t0,.16,.6); continue
        pat={'harp':[0,2,3,4,3,2,3,1],'pluck':[0,3,2,3,4,3,2,3],'low':[0,0,2,0,3,0,2,1],'arp':[0,1,2,3,4,3,2,1],'skip':[0,None,3,2,None,4,3,None]}[plan]
        for i,q in enumerate(pat):
            if q is not None: add(harp.note(c[q],.8,vel=.9),t0+i*B/2,.75,.35,-.25+.1*(i%3))
        for q in c[1:4]: add(cel.note(q,BAR*.98,att=.25,rel=.6),t0,.26 if k=='D' else .15,.4,.2)
        for i in range(8): add(hat(.07 if i%2 else .03),t0+i*B/2,.3,.15,.35*(-1)**i)
        if k=='D':
            if prev!='D': add(boom(),t0,.6,.2)
            add(vln.note(c[4],BAR,att=.3,rel=.5),t0,.2,.4,-.2); add(vln.note(c[3]+12,BAR,att=.3,rel=.5),t0,.12,.4,.3)
            for n,a,d in lead[b%4]: add(glock.note(M(n)+tr,1.2,rel=.6),t0+a*B,.55,.5,.15)
            for q in kicks[b%2]: add(kick(),t0+q*B,.62)
            add(s808(r,.8),t0,.55); add(s808(r,.55),t0+1.5*B,.5); add(s808(r+(12 if b%2 else 7),.75),t0+2.5*B,.45); add(clap(),t0+2*B,.7,.25)
            for i in range(16): add(hat(.03 if i%4 else .06),t0+i*B/4,.55 if i%2==0 else .32,0,.2*(-1)**i)
            for i in range(3): add(hat(.02),t0+3.5*B+i*B/6,.4)
        elif b+1<len(bars) and bars[b+1]=='D': add(riser(2.0),t0+.4,.8,.2)
    g=np.random.default_rng(2); ir=g.standard_normal((int(2.4*SR),2)); tt=np.arange(len(ir))/SR; ir=filt(ir*np.exp(-tt*2.9)[:,None],250,7000); ir/=np.sqrt((ir**2).sum(0)); w=np.stack([fftconvolve(wet[:,q],ir[:,q])[:len(mix)] for q in(0,1)],1)
    x=mix+w*.55; x=filt(x,28); x/=np.abs(x).max(); x=np.tanh(x*2.1)/np.tanh(2.1)*.89
    wavfile.write(f'/home/claude/vid/mus/{name}.wav',SR,(x*32767).astype(np.int16)); print(name,'ok')
MA=[['D3','A3','D4','Fs4','A4'],['B2','Fs3','B3','D4','Fs4'],['G2','D3','G3','B3','D4'],['A2','E3','A3','Cs4','E4']]; RA=['D1','B0','G1','A1']
MI=[['A2','E3','A3','C4','E4'],['F2','C3','F3','A3','C4'],['C3','G3','C4','E4','G4'],['G2','D3','G3','B3','D4']]; RI=['A0','F1','C1','G1']
DO=[['E3','B3','E4','G4','B4'],['C3','G3','C4','E4','G4'],['A2','E3','A3','C4','E4'],['B2','Fs3','B3','D4','Fs4']]; RO=['E1','C1','A0','B0']
L1=[[('A5',0,1),('C6',.5,.5),('E6',1.5,1),('D6',2.5,.5),('C6',3,1)],[('A5',0,.5),('C6',1,.5),('F6',1.5,1),('E6',3,1)],[('G5',0,.5),('E6',.5,.5),('D6',1.5,.5),('C6',2,.5),('G5',3,1)],[('B5',0,.5),('D6',1,.5),('G6',1.5,1),('E6',3,.5)]]
L2=[[('D6',0,1),('A6',1,1),('Fs6',2,1),('E6',3,1)],[('D6',0,1),('Fs6',1,.5),('B5',2,1),('Cs6',3,1)],[('B5',0,1),('D6',1,1),('G6',2,1),('Fs6',3,.5)],[('E6',0,1),('Cs6',1,1),('A6',2,.5),('E6',2.5,.5),('Cs6',3,1)]]
L3=[[('B5',0,.5),('E6',.75,.5),('G6',1.5,.5),('E6',2.25,.5),('B5',3,.5)],[('C6',0,.5),('E6',.75,.5),('G6',1.5,.5),('C6',2.25,.5)],[('A5',0,.5),('C6',.75,.5),('E6',1.5,.5),('A6',2.25,.5),('E6',3,.5)],[('B5',0,.5),('D6',.75,.5),('Fs6',1.5,.5),('B5',3,.5)]]
if __name__=='__main__' and '2' not in sys.argv:
    make('h1','..'+'.DD'+'DL',MI,RI,L1,0,'skip')
    make('h2','DDDqDDL',DO,RO,L3,0,'low',((0,1.5,2.5),(0,.75,2.25,2.75)))
    make('h3','.DDqqDDL',MA,RA,L2,-2,'pluck')
    make('h4','.DDDDDDL',MI,RI,L1,3,'arp',((0,2,2.5),(0,1.5,2,2.75)),7)
    make('h5','DDDDDDL',MA,RA,L2,3,'harp',((0,.75,1.5,2.5),(0,.75,2.25,3.25)),9)
if '2' in sys.argv:
    L4=[[('Fs6',0,1),('D6',1,.5),('A5',1.5,1),('D6',3,1)],[('D6',0,1),('B5',1,.5),('Fs6',1.5,1),('D6',3,.5)],[('G6',0,1),('D6',1,.5),('B5',1.5,1),('G5',3,1)],[('E6',0,1),('A6',1,.5),('Cs6',1.5,1),('E6',3,.5)]]
    make('h6','.DDD.DDL',DO,RO,L3,2,'pluck',((0,.75,2.5),(0,2,2.75)),11)
    make('h7','q.D.DDDL'[:7]+'L',MI,RI,L1,-2,'low',((0,1.5,2.5),(0,.75,2.5)),12)
    make('h8','DDDDDDL',MA,RA,L4,0,'skip',((0,1.5,2.5),(0,.5,1.5,2.75)),13)
    make('h9','DDDqDL',DO,RO,L3,-3,'arp',((0,.75,2.5),(0,1.5,2.25,2.75)),14)
    make('h10','DqqDDL',MI,RI,L1,1,'harp',((0,2,2.5),(0,.75,2.75)),15)
