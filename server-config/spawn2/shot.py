"""shot.py name ex ey ez tx ty tz [fov] [w h] — coordinates are design coordinates (centre 0/0, ground 0)."""
import sys, json, subprocess, math, numpy as np, os
from PIL import Image
import table
C, G = 200, 86
def shot(name, eye, tgt, fov=70, w=1280, h=720, ss=1, sun=(215, 38), fog=900, ortho=None):
    v = np.load('/home/claude/spawn2/out/vol.npy', mmap_mode='r'); W, H, L = v.shape
    if not os.path.exists('/tmp/s2.bin') or os.path.getmtime('/tmp/s2.bin') < os.path.getmtime('/home/claude/spawn2/out/vol.npy'):
        np.ascontiguousarray(v).tofile('/tmp/s2.bin'); bad = table.write(json.load(open('/home/claude/spawn2/out/pal.json')), '/tmp/s2.txt')
        if bad: print('unknown', bad)
    e = [eye[0] + C, eye[1] + G, eye[2] + C]; d = [t - q for t, q in zip([tgt[0] + C, tgt[1] + G, tgt[2] + C], e)]
    yaw = math.degrees(math.atan2(d[2], d[0])); pit = math.degrees(math.atan2(d[1], math.hypot(d[0], d[2])))
    a = ['/home/claude/spawn2/day', '/tmp/s2.bin', W, H, L, '/tmp/s2.txt', *e, yaw, pit, ortho or fov, w, h, ss, *sun, fog, f'/tmp/s2/{name}.ppm'] + (['o'] if ortho else [])
    subprocess.run(list(map(str, a)), check=True); Image.open(f'/tmp/s2/{name}.ppm').save(f'/tmp/s2/{name}.jpg', quality=90); return f'/tmp/s2/{name}.jpg'
if __name__ == '__main__':
    a = sys.argv; f = list(map(float, a[2:])); print(shot(a[1], f[:3], f[3:6], *(f[6:7] or [70])))
