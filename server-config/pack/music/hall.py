"""The Delvers' Hall - original piece for the dungeon lobby of ChickenSMP (D minor, 66 bpm). python3 hall.py out.wav"""
import sys
from lib import *
g = np.random.default_rng(11)
BPM = 66; B = 60/BPM; BAR = 4*B; BARS = 47; T0 = 1.0
L = int((T0+BARS*BAR+9)*SR)
P = {n: i for i, n in enumerate(['C','C#','D','D#','E','F','F#','G','G#','A','A#','B'])}; P['Bb'] = 10; P['Eb'] = 3
def m(s): return P[s[:-1]] + 12*(int(s[-1])+1)
harp = Inst('Harp', 'KSHarp_([A-G]s?)\\d'); cello = Inst('Cello', 'susvib_([A-G]s?)\\d_v1'); celloF = Inst('Cello', 'susvib_([A-G]s?)\\d_v3')
viola = Inst('Viola', 'susvib_([A-G]s?)\\d_v1'); vln = Inst('Violin', 'susVib_([A-G]s?)\\d_v1'); bass = Inst('Contrabass', 'SusNV_([A-G]s?)\\d_v1')
glock = Inst('Glock', 'medium_([A-G]s?)\\d'); horn = Inst('Horn', 'sus_([A-G]s?)\\d_v1'); flute = Inst('Flute~susvib', 'susvib_([A-G]s?)\\d')
bus = {k: np.zeros((L,2)) for k in ('harp','flute','cello','vln','pad','bass','glock','horn','drum','fx')}
def put(b, t, y, p=0.0):
    i = int((T0+t)*SR); y = pan(y, p); n = min(len(y), L-i)
    if n > 0: bus[b][i:i+n] += y[:n]
def at(bar, beat): return (bar*4+beat)*B

# ---------------------------------------------------------------- harmony, one chord per bar
CH = {'Dm':('D2','D3 A3 D4 F4'), 'Dm9':('D2','D3 A3 E4 F4'), 'Bb':('Bb1','Bb2 F3 D4 F4'), 'Bbj':('Bb1','Bb2 F3 A3 D4'), 'F':('F2','F2 C3 A3 C4'), 'F/A':('A1','A2 F3 C4 F4'),
      'C':('C2','C3 G3 C4 E4'), 'C/E':('E2','E3 G3 C4 E4'), 'Gm':('G1','G2 D3 Bb3 D4'), 'Gm9':('G1','G2 D3 A3 Bb3'), 'Asus':('A1','A2 E3 A3 D4'), 'A':('A1','A2 E3 A3 C#4'),
      'Dm/F':('F2','F2 D3 A3 D4'), 'G':('G1','G2 D3 B3 D4'), 'Eb':('Eb2','Eb3 G3 Bb3 Eb4'), 'D5':('D2','D3 A3 D4 A4')}
intro = ['D5','D5','Dm9','Dm9','Bbj','Bbj','Dm9','Asus']
A = ['Dm','Bb','F','C','Gm','Dm/F','Bbj','Asus']
Bp = ['Bb','C','Dm','F','Bb','C','Gm','A']
seq = intro + A + A[:7] + ['A'] + Bp + A[:7] + ['A'] + ['Dm9','Bbj','Gm9','Asus','Dm9','D5','D5']
assert len(seq) == BARS, len(seq)
iA1, iA2, iB, iA3, iO = 8, 16, 24, 32, 40

# ---------------------------------------------------------------- melodies: (beats, note or None)
theme = [[(2,'A4'),(1,'D5'),(1,'E5')], [(3,'F5'),(.5,'E5'),(.5,'D5')], [(2,'C5'),(1,'A4'),(1,'C5')], [(1.5,'E5'),(.5,'D5'),(2,'G4')],
         [(2,'Bb4'),(1,'D5'),(1,'G5')], [(1.5,'F5'),(.5,'E5'),(2,'D5')], [(1.5,'D5'),(.5,'C5'),(1,'Bb4'),(1,'C5')], [(4,'A4')]]
wide = [[(1.5,'F5'),(.5,'G5'),(2,'A5')], [(1,'G5'),(1,'E5'),(2,'C5')], [(1.5,'F5'),(.5,'E5'),(1,'D5'),(1,'A5')], [(3,'C6'),(1,'A5')],
        [(1.5,'Bb5'),(.5,'A5'),(1,'G5'),(1,'F5')], [(1,'G5'),(1,'A5'),(2,'E5')], [(1,'D5'),(1,'F5'),(1,'G5'),(1,'Bb5')], [(2,'A5'),(1,'E5'),(1,'C#5')]]
answer = {1:[(None,3),('A5',.5),('F5',.5)]}
def line(inst, b, bar0, mel, tr=0, vel=1, att=.09, rel=.35, p=0, legato=.12, bars=None):
    for i, bar in enumerate(mel):
        if bars is not None and i not in bars: continue
        t = 0
        for d, n in bar:
            if n:
                hi = 1+.10*np.sin(np.pi*(i+t/4)/len(mel)) + (.06 if d >= 2 else 0)
                put(b, at(bar0+i, t)+g.normal(0,.010)-.45*att, inst.note(m(n)+tr, d*B+legato, att=att, rel=rel, vel=vel*hi*g.uniform(.95,1.04), start=.02), p)
            t += d

line(flute, 'flute', iA1, theme, 0, .85, p=-.18)
line(celloF, 'cello', iA2, theme, -12, 1.0, att=.12, rel=.5, p=.22)
line(vln, 'vln', iB, wide, 0, .80, att=.16, rel=.55, p=-.25); line(viola, 'vln', iB, wide, -12, .55, att=.16, rel=.55, p=.15)
line(celloF, 'cello', iA3, theme, -12, .85, att=.12, rel=.5, p=.22, bars=(0,1,4,5))
line(flute, 'flute', iA3, theme, 0, .80, p=-.18, bars=(2,3,6,7))
# flute answers the cello in its long notes, far away
for bar, beat, notes in ((iA2+1,1,[(.5,'A5'),(.5,'G5'),(1.5,'F5')]), (iA2+3,2.5,[(.5,'E5'),(1,'G5')]), (iA2+5,2.5,[(.5,'F5'),(1.2,'A5')]), (iA2+7,1,[(1,'E5'),(1,'A5'),(1.2,'C#6')])):
    t = beat
    for d, n in notes: put('flute', at(bar,t)+g.normal(0,.01), flute.note(m(n), d*B+.1, att=.12, rel=.5, vel=.42), -.45); t += d
# last call of the theme in the ending
line(flute, 'flute', iO, [[(2,'A4'),(1,'D5'),(1,'E5')], [(4,'F5')], [(1,'D5'),(1,'C5'),(2,'Bb4')], [(4,'A4')]], 0, .6, p=-.25)

# ---------------------------------------------------------------- harp: slow broken chords
pat = [[0,2,3,4,5,4,3,2],[0,2,4,3,5,3,4,2],[0,3,2,4,5,6,4,3],[0,2,3,5,4,6,5,3]]
for i, c in enumerate(seq):
    root, v = CH[c]; tones = [m(root)+12] + [m(x) for x in v.split()]
    pcs = sorted({x%12 for x in tones[1:]}); up = sorted({tones[1]} | {o*12+q for o in range(4,8) for q in pcs if 50 <= o*12+q <= 82})
    lad = [tones[0]-(12 if tones[0] > 45 else 0), tones[0]] + [x for x in up if x >= 57][:6]
    if i < 2 or i >= BARS-1: continue
    if i < 4: hits = [(0,2),(1,3),(2,5),(3,4)] if i%2 == 0 else [(0,3),(2,6)]
    elif i >= iO+2: hits = [(0,0),(1,2),(2,4),(3,5)] if i < BARS-3 else [(0,0),(.5,2),(1,3),(1.5,5),(2,6)]
    elif iA3 <= i < iA3+4: hits = [(0,0),(1,2),(1.5,3),(2,4),(3,5)] if i%2 else [(0,0),(.5,2),(1,3),(2,5),(3,3)]
    else: hits = [(k*.5, pat[i%4][k]) for k in range(8)]
    lvl = .62 if iB <= i < iA3 else .72 if i >= 8 else .6
    if i >= iO: lvl *= .85
    for bt, k in hits:
        if g.random() < .06 and bt not in (0,2): continue
        n = lad[min(k, len(lad)-1)]
        put('harp', at(i,bt)+abs(g.normal(0,.012)), harp.note(n, 3.6, att=.002, rel=1.2, vel=lvl*(1.15 if bt == 0 else 1)*g.uniform(.78,1.08)), np.clip((n-64)/36,-.5,.5))
# harp glissando into the wide part and at its end
for bar, notes in ((iB-1, 'A3 C#4 E4 G4 A4 C#5 E5 G5 A5 C#6'), (iA3-1, 'A5 G5 E5 C#5 A4 G4 E4 C#4 A3')):
    ns = notes.split()
    for k, n in enumerate(ns): put('harp', at(bar,2.7)+k*.105*(1-.02*k), harp.note(m(n), 2.5, att=.002, rel=1, vel=.34+.03*k), -.4+.8*k/len(ns))

# ---------------------------------------------------------------- strings pad, bass, horn
for i, c in enumerate(seq):
    root, v = CH[c]; vo = [m(x) for x in v.split()]
    e = np.interp(i, [0,2,7,8,15,16,23,24,31,32,39,44,46], [.0,.35,.6,.45,.5,.55,.7,.95,.95,.55,.55,.35,.12])
    if e <= .01: continue
    for k, n in enumerate(vo):
        ins = cello if n < 55 else viola
        put('pad', at(i,0)-.25, ins.note(n, BAR+.55, att=.9, rel=1.1, vel=e*(.5 if k else .42)*g.uniform(.94,1.05), start=.1, alt=0), (-.35,.3,-.1,.4)[k])
    if iB <= i < iA3: put('pad', at(i,0)-.25, vln.note(vo[-1]+12, BAR+.5, att=1.1, rel=1.1, vel=.22, start=.1), -.5)
    if i >= 2: put('bass', at(i,0)-.1, bass.note(m(root), BAR+.35, att=.5, rel=.8, vel=.75*e+.12, start=.05), 0)
for i, (a, b_) in enumerate((('D4','F4'),('C4','E4'),('A3','D4'),('A3','C4'),('Bb3','D4'),('C4','E4'),('Bb3','D4'),('A3','C#4'))):
    for n, p in ((a,.35),(b_,.5)): put('horn', at(iB+i,0)-.08, horn.note(m(n), BAR+.25, att=.35, rel=.7, vel=.36, start=.03), p)
for i, n in ((iA3-2,'D3'),(iA3-1,'A2')): put('horn', at(i,0), horn.note(m(n), BAR+.2, att=.5, rel=.9, vel=.38), .4)

# ---------------------------------------------------------------- bells, drum, gong
for bar, bt, n, v in ((2,2,'A6',.30),(4,1,'D7',.26),(5,3,'F6',.24),(6,2,'E7',.24),(iA2,3,'D7',.2),(iA2+2,1,'A6',.2),(iA2+4,3,'D7',.18),(iA2+6,2,'F6',.2),(iB,0,'D7',.3),(iB+1,0,'C7',.26),(iB+2,0,'A6',.28),(iB+3,0,'C7',.28),
                      (iB+4,0,'D7',.3),(iB+5,0,'E7',.26),(iB+6,0,'D7',.28),(iB+7,0,'A6',.28),(iO,2,'A6',.24),(iO+2,1,'D7',.22),(iO+4,2,'E7',.22),(iO+5,0,'D7',.24)):
    put('glock', at(bar,bt)+g.normal(0,.01), glock.note(m(n), 3.5, att=.001, rel=1.5, vel=v), g.uniform(-.6,.6))
D = {k: load(glob.glob(S+f'*EthnicLargeMallet_hit_{k}_1*')[0]) for k in ('pp','mf')}
for k in D: D[k] = D[k]/np.abs(D[k]).max()
def drum(t, v, k='pp'): put('drum', t+g.normal(0,.006), filt(D[k], None, 900)*v, 0)
for i in range(iA2, iB): drum(at(i,0), .30); (drum(at(i,2.5), .15) if i%2 else None)
for i in range(iB, iA3): drum(at(i,0), .42, 'mf'); drum(at(i,1.5), .16); drum(at(i,2.5), .22); (drum(at(i,3.5), .14) if i%2 else None)
for i in range(iA3, iO, 2): drum(at(i,0), .26)
drum(at(iO,0), .3); drum(at(0,0), .10)
def roll(t0, t1, v):
    x = load(glob.glob(S+'*Rolls*Timpani2_Roll_v3*')[0]); x /= np.abs(x).max(); n = int((t1-t0)*SR); x = x[:n]*np.linspace(0,1,min(n,len(x)))[:,None]**2*v
    put('drum', t0, filt(x, None, 700))
roll(at(iB-1,0), at(iB,0), .16)
gong = load(glob.glob(S+'*hit_light2*')[0]); gong = gong/np.abs(gong).max()
put('fx', at(iB,0)-.05, filt(gong, 60, 2500)*.16); put('fx', at(iO,0), filt(gong, 60, 1500)*.10)

# ---------------------------------------------------------------- the cave: air, drops, small bells
t = np.arange(L)/SR
air = filt(g.standard_normal((L,2)), 110, 520)*(.55+.45*np.sin(2*np.pi*t/23.0+1)*np.sin(2*np.pi*t/9.1))[:,None]
bus['fx'] += air*.020
for _ in range(34):
    a = g.uniform(0, BARS*BAR); f = g.uniform(900,2100); n = int(.16*SR); q = np.arange(n)/SR
    s = np.sin(2*np.pi*(f*q + f*1.3*q*q))*np.exp(-q*38)*np.clip(q/.0015,0,1); d = np.repeat(s[:,None],2,1)*g.uniform(.012,.05)
    put('fx', a, d, g.uniform(-.9,.9))
    if g.random() < .35: put('fx', a+g.uniform(.12,.3), d*.5, g.uniform(-.9,.9))
nb = sorted(glob.glob(S+'*Nepalese*fx1_short*'))
for a, k in ((at(0,1),0),(at(1,2.5),3),(at(iA1-1,2),5),(at(iO+4,1),2),(at(BARS-1,0),7)):
    x = load(nb[k]); x /= np.abs(x).max(); put('fx', a, filt(x, 700, 7000)*.05, g.uniform(-.7,.7))

# ---------------------------------------------------------------- mix
mix = {'harp':(.27,.34,120,9000),'flute':(.80,.50,250,8500),'cello':(.85,.34,70,6500),'vln':(.95,.52,200,8000),'pad':(.62,.50,90,4200),'bass':(.62,.15,36,900),'glock':(.75,.62,600,11000),'horn':(.80,.62,110,3200),'drum':(1.1,.45,35,1200),'fx':(1.0,.7,60,9000)}
ir = cave_ir(); dry = np.zeros((L,2)); wet = np.zeros((L,2)); lev = {}
for k, (gn, w, lo, hi) in mix.items():
    x = filt(bus[k], lo, hi)*gn
    kw = filt(x, 180, None, 1); sec = [(iA1,iA2),(iA2,iB),(iB,iA3),(iA3,iO),(iO,BARS)]
    lev[k] = [int(round(20*np.log10(np.sqrt((kw[int((T0+a*BAR)*SR):int((T0+b_*BAR)*SR)]**2).mean())+1e-9))) for a, b_ in [(2,iA1)]+sec]
    dry += x*(1-.35*w); wet += x*w
out = dry + .55*np.stack([fftconvolve(wet[:,c], ir[:,c])[:L] for c in (0,1)], 1)
out = filt(out, 32, 13500)
# very gentle levelling: slow gain rider, then a soft limiter
r = np.sqrt(fftconvolve((out**2).mean(1), np.hanning(SR*2)/np.hanning(SR*2).sum(), 'same').clip(1e-9)); tgt = np.sqrt(np.mean(r[SR*8:-SR*14]**2))
out *= np.clip((tgt/r)**.15, .7, 1.3)[:,None]
out *= .30/np.percentile(np.abs(out), 99.5); out = np.where(np.abs(out) > .6, np.sign(out)*(.6+.3*np.tanh((np.abs(out)-.6)/.3)), out)
f = int(6*SR); out[-f:] *= np.cos(np.linspace(0,np.pi/2,f))[:,None]**1.5; out[:int(.5*SR)] *= np.linspace(0,1,int(.5*SR))[:,None]
[print(k.ljust(6), v) for k, v in lev.items()]; print('sec', round(L/SR,2), 'peak', round(np.abs(out).max(),2))
p = subprocess.Popen(['ffmpeg','-y','-v','error','-f','f32le','-ac','2','-ar',str(SR),'-i','-','-c:a','pcm_s24le',sys.argv[1]], stdin=subprocess.PIPE); p.communicate(out.astype(np.float32).tobytes())
if len(sys.argv) > 2:
    for k in bus: bus[k].astype(np.float32).tofile(f'/tmp/stem_{k}.f32')
