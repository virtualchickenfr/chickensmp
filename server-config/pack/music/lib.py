"""Tiny sampler: CC0 orchestra samples (VSCO 2 Community Edition) -> notes, plus a synthetic cave reverb."""
import numpy as np, glob, os, re, subprocess, json
from scipy.signal import fftconvolve, butter, sosfilt
SR = 44100
S = '/tmp/vsco/s/'
N = {'C':0,'Cs':1,'D':2,'Ds':3,'E':4,'F':5,'Fs':6,'G':7,'Gs':8,'A':9,'As':10,'B':11}

def load(f):
    r = subprocess.run(['ffmpeg','-v','error','-i',f,'-f','f32le','-ac','2','-ar',str(SR),'-'],capture_output=True).stdout
    return np.frombuffer(r, np.float32).reshape(-1,2).astype(np.float64)

def spec(x):
    m = x.mean(1); on = np.argmax(np.abs(m) > .1*np.abs(m).max())
    seg = m[on+int(.2*SR):on+int(2.2*SR)]
    if len(seg) < 8000: seg = m[on:]
    n = 1<<19; return np.abs(np.fft.rfft(seg*np.hanning(len(seg)), n)), SR/n

def peak(sp, fr, f, w=.45):
    a = int(f*2**(-w/12)/fr); b = int(f*2**(w/12)/fr)+2
    if b >= len(sp): return 0., f
    j = a+int(np.argmax(sp[a:b])); return float(sp[j]), j*fr

def score(sp, fr, midi):
    f = 440*2**((midi-69)/12); e = [peak(sp, fr, f*k)[0]**2 for k in range(1,13)]
    bg = sp[int(25/fr):int(9000/fr)]; tot = sum(e)+1e-20
    return (tot/(tot+.02*(bg**2).sum()))*(sum(e[0::2])/tot)**.5

def tune(sp, fr, midi):
    f = 440*2**((midi-69)/12); w = c = 0.
    for k in (1,2,3,4):
        a, g = peak(sp, fr, f*k); w += a; c += a*12*np.log2(g/(f*k))
    return midi + (c/w if w else 0)

class Inst:
    cache = {}
    def __init__(s, pat, rx, gain=1.0, trim=True):
        s.z = []
        for f in sorted(glob.glob(S+'*')):
            b = os.path.basename(f)
            if pat not in b: continue
            m = re.search(rx, b)
            if not m: continue
            x = load(f); mono = np.abs(x).max(1); on = int(np.argmax(mono > .02*mono.max()))
            x = x[max(0,on-200):]
            s.z.append([N[m.group(1)] + 12*int(b[m.end(1)]), x, b])
        sp = [spec(q[1]) for q in s.z]; tot = {}
        for o in (0,12,24,36): tot[o] = sum(score(*sp[i], q[0]+o) for i, q in enumerate(s.z))
        s.off = max(tot, key=tot.get); s.tot = tot
        for i, q in enumerate(s.z): q[0] = float(tune(*sp[i], q[0]+s.off))
        s.z.sort(key=lambda q: q[0]); 
        for q in s.z: # equal loudness of all samples
            a = q[1][:int(3*SR)]; q[1] = q[1]/np.sqrt((a**2).mean())*.1*gain
    def note(s, midi, dur, att=.01, rel=.4, vel=1.0, start=0.0, alt=0):
        o = sorted(range(len(s.z)), key=lambda i: abs(s.z[i][0]-midi))[alt if alt < len(s.z) else 0]
        p, x, _ = s.z[o]; r = 2**((midi-p)/12)
        n = int((dur+rel)*SR); t = start*SR + np.arange(n)*r
        ok = t < len(x)-2; t = t[ok]; i = t.astype(int); fr = (t-i)[:,None]
        y = x[i]*(1-fr) + x[i+1]*fr; n = len(y)
        e = np.ones(n); a = min(n, max(2,int(att*SR))); e[:a] = np.sin(np.linspace(0,np.pi/2,a))**2
        R = min(n, int(rel*SR)); e[n-R:] *= np.cos(np.linspace(0,np.pi/2,R))**2
        return y*e[:,None]*vel

def pan(y, p):  # -1..1, keeps the stereo picture of the sample
    l = np.cos((p+1)*np.pi/4)*1.414; r = np.sin((p+1)*np.pi/4)*1.414
    return y*np.array([l, r])

def filt(x, lo=None, hi=None, o=2):
    if lo: x = sosfilt(butter(o, lo, 'hp', fs=SR, output='sos'), x, axis=0)
    if hi: x = sosfilt(butter(o, hi, 'lp', fs=SR, output='sos'), x, axis=0)
    return x

def cave_ir(sec=5.5, seed=4):
    g = np.random.default_rng(seed); n = int(sec*SR); t = np.arange(n)/SR; out = np.zeros((n,2))
    for lo, hi, rt, a in ((60,250,3.6,.5),(250,900,4.4,1),(900,2500,3.3,.9),(2500,6000,1.9,.55),(6000,12000,.9,.25)):
        b = filt(g.standard_normal((n,2)), lo, hi)
        out += b*np.exp(-6.9*t/rt)[:,None]*a
    out *= np.clip(t/.05,0,1)[:,None]**.7            # soft build up
    pre = int(.028*SR); out = np.vstack([np.zeros((pre,2)), out])
    for ms, a in ((31,.5),(47,.42),(71,.36),(103,.3),(149,.22)):  # early echoes off the walls
        for c in (0,1): out[int((ms+7*c)*SR/1000), c] += a*22
    return out/np.sqrt((out**2).sum(0))
