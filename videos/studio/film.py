"""film.py: helpers to film shots with the recording client (lockstep). Local studio only."""
import math,os,time,subprocess,numpy as np
S='/home/claude/srv-studio/'; OUT='/home/claude/vid/raw/'; os.makedirs(OUT,exist_ok=True)
def cmd(*c):
    with open(S+'server.in','a') as f:
        for x in c: f.write(x+'\n')
def log(): return open(S+'server.log',errors='replace').read()
def ease(u,k='io'):
    return u if k=='l' else u*u*(3-2*u) if k=='io' else 1-(1-u)**3 if k=='o' else u**3 if k=='i' else u
def path(keys,dur,fps=30,k='l',shake=0):
    """keys: [(t,(x,y,z),(tx,ty,tz)|('r',yaw,pitch),fov,roll)] centripetal-ish cubic through the keys; t 0..1"""
    T=np.array([q[0] for q in keys],float); P=np.array([list(q[1])+(list(q[2]) if q[2][0]!='r' else [q[1][0]-math.sin(math.radians(q[2][1]))*math.cos(math.radians(q[2][2]))*10,q[1][1]-math.sin(math.radians(q[2][2]))*10,q[1][2]+math.cos(math.radians(q[2][1]))*math.cos(math.radians(q[2][2]))*10])+[q[3],q[4] if len(q)>4 else 0] for q in keys],float)
    n=int(dur*fps); L=[]
    from numpy import interp
    m=np.gradient(P,T,axis=0) if len(T)>2 else np.repeat((P[1:]-P[:-1])/(T[1]-T[0]),2,0)
    rs=np.random.RandomState(3); ph=rs.rand(6)*6
    for i in range(n):
        u=ease(i/max(1,n-1),k); j=min(len(T)-2,max(0,np.searchsorted(T,u,'right')-1)); h=T[j+1]-T[j]; s=(u-T[j])/h
        v=(2*s**3-3*s**2+1)*P[j]+(s**3-2*s**2+s)*h*m[j]+(-2*s**3+3*s**2)*P[j+1]+(s**3-s**2)*h*m[j+1]
        x,y,z,a,b,c,f,r=v; t=i/fps; yaw=math.degrees(math.atan2(-(a-x),c-z)); pit=-math.degrees(math.atan2(b-y,math.hypot(a-x,c-z)))
        if shake: yaw+=shake*(math.sin(t*2.3+ph[0])+.5*math.sin(t*5.1+ph[1])); pit+=shake*(math.sin(t*1.9+ph[2])+.5*math.sin(t*4.3+ph[3])); r+=shake*.6*math.sin(t*1.7+ph[4])
        L.append((x,y,z,yaw,pit,f,r))
    return L
def film(name,cam,script=(),warm=12,fps=30,timeout=3000,step=1):
    """step>1 = preview: only every n-th frame"""
    cam=cam[::step]; open('/dev/shm/stu.cam','w').write('\n'.join(' '.join(f'{v:.5f}' for v in c) for c in cam))
    w0=round(warm*20/(fps/step))+10; open('/dev/shm/stu.script','w').write('\n'.join(f'{int(t)+w0} {c}' for t,c in script))
    while open('/dev/shm/stu.bin','rb').read(8)!=bytes(8) or os.path.exists('/dev/shm/stu.cmd'): time.sleep(.3)
    time.sleep(.5)
    if os.path.exists('/dev/shm/stu.done'): os.remove('/dev/shm/stu.done')
    out=OUT+name+('-p' if step>1 else '')+'.mkv'; open('/dev/shm/stu.tmp','w').write(f'{len(cam)} {warm} {fps/step} {out} /dev/shm/stu.cam'); os.rename('/dev/shm/stu.tmp','/dev/shm/stu.cmd'); t=time.time()
    while not os.path.exists('/dev/shm/stu.done') and time.time()-t<timeout:
        time.sleep(.3)
        if subprocess.run(['pgrep','-f','KnotClient'],capture_output=True).returncode: print('CLIENT DEAD',flush=True); open('/tmp/q/log','a').write('CLIENT DEAD '+name+'\n'); os._exit(3)
    print(name,len(cam),'frames',round(time.time()-t),'s',flush=True); return out
def sheet(files,out,n=6,w=480,cols=6):
    from PIL import Image; ims=[]
    for f in files:
        d=float(subprocess.check_output(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',f]))
        for i in range(n):
            subprocess.run(['ffmpeg','-nostdin','-y','-loglevel','error','-ss',str(max(0,d*(i+.3)/n)),'-i',f,'-frames:v','1','-vf',f'scale={w}:-2','/tmp/_s.png']); ims.append(Image.open('/tmp/_s.png').convert('RGB'))
    W,H=ims[0].size; g=Image.new('RGB',(W*cols,H*((len(ims)+cols-1)//cols)))
    for i,m in enumerate(ims): g.paste(m.resize((W,H)),(i%cols*W,i//cols*H))
    g.save(out,quality=86)
def stills(views,out,hold=4,w=640,cols=3,fps=30,script=()):
    """views: [((x,y,z),(tx,ty,tz)|('r',yaw,pitch),fov)] -> contact sheet, one picture per view"""
    cam=[]
    for v in views: cam+=path([(0,*v),(1,*v)],hold/fps)
    f=film('stills',cam,script,warm=3)
    from PIL import Image; ims=[]
    for i in range(len(views)):
        subprocess.run(['ffmpeg','-nostdin','-y','-loglevel','error','-ss',str((i*hold+hold-1.5)/fps),'-i',f,'-frames:v','1','-vf',f'scale={w}:-2','/tmp/_s.png']); ims.append(Image.open('/tmp/_s.png').convert('RGB'))
    W,H=ims[0].size; g=Image.new('RGB',(W*cols,H*((len(ims)+cols-1)//cols)))
    for i,m in enumerate(ims): g.paste(m,(i%cols*W,i//cols*H))
    g.save(out,quality=86)
import re
def wait_log(rx,since,timeout=90):
    t=time.time()
    while time.time()-t<timeout:
        if re.search(rx,log()[since:]): return True
        time.sleep(.5)
    print('timeout',rx,flush=True); return False
def event(kind,args,timeout=90):
    """opens an event on the local server and returns its world name"""
    import glob
    cmd('event cancel'); time.sleep(4); n=len(log()); b=set(glob.glob(S+'chickensmp_event_*')); cmd(f'event create {kind} {args}'); wait_log('open for joining|is open',n,timeout)
    m=[w for w in glob.glob(S+'chickensmp_event_*') if w not in b and '_s' not in w.split('event')[1][:2]] or sorted(glob.glob(S+'chickensmp_event_*'),key=os.path.getmtime)
    return os.path.basename(m[-1])
