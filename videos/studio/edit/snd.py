import numpy as np, subprocess
from scipy.signal import butter,sosfilt,fftconvolve
SR=44100; S='/home/claude/vid/snd/'
def load(f):
    r=subprocess.run(['ffmpeg','-v','error','-i',f if f[0]=='/' else S+f+'.ogg','-f','f32le','-ac','2','-ar',str(SR),'-'],capture_output=True).stdout; return np.frombuffer(r,np.float32).reshape(-1,2).astype(np.float64)
def filt(x,lo=None,hi=None,o=2):
    if lo: x=sosfilt(butter(o,lo,'hp',fs=SR,output='sos'),x,axis=0)
    if hi: x=sosfilt(butter(o,hi,'lp',fs=SR,output='sos'),x,axis=0)
    return x
class Mix:
    def __init__(s,T): s.x=np.zeros((int(T*SR),2))
    def add(s,y,t,g=1.,pitch=1.,pan=0.,dur=None,fin=0,fout=0):
        if isinstance(y,str): y=load(y)
        if pitch!=1: n=int(len(y)/pitch); q=np.arange(n)*pitch; i=np.minimum(q.astype(int),len(y)-2); f=(q-i)[:,None]; y=y[i]*(1-f)+y[i+1]*f
        if dur: y=y[:int(dur*SR)]
        y=y.copy()
        if fin: n=min(len(y),int(fin*SR)); y[:n]*=np.linspace(0,1,n)[:,None]
        if fout: n=min(len(y),int(fout*SR)); y[-n:]*=np.linspace(1,0,n)[:,None]
        y*=np.array([np.cos((pan+1)*np.pi/4),np.sin((pan+1)*np.pi/4)])*1.414*g; i=int(t*SR); n=min(len(y),len(s.x)-i)
        if n>0: s.x[i:i+n]+=y[:n]
rng=np.random.default_rng(4)
def whoosh(d=.8,lo=300,hi=5000,peak=.6):
    n=int(d*SR); t=np.linspace(0,1,n); e=np.where(t<peak,(t/peak)**2.2,((1-t)/(1-peak))**1.6); return filt(rng.standard_normal((n,2)),lo,hi)*e[:,None]*.5
def wind(d,lo=200,hi=1400): n=int(d*SR); m=np.interp(np.arange(n),np.linspace(0,n,int(d*3)+2),rng.uniform(.35,1,int(d*3)+2)); return filt(rng.standard_normal((n,2)),lo,hi)*m[:,None]*.35
def master(x,out,gain=1.0,I=-13):
    x=x/np.percentile(np.abs(x),99.9)*.8; x=np.tanh(x*gain)/np.tanh(gain)*.8
    from scipy.io import wavfile; wavfile.write('/tmp/_m.wav',SR,(np.clip(x,-1,1)*32767).astype(np.int16))
    subprocess.run(['ffmpeg','-nostdin','-y','-loglevel','error','-i','/tmp/_m.wav','-af',f'loudnorm=I={I}:TP=-1.2:LRA=9','-ar','48000',out],check=True)
