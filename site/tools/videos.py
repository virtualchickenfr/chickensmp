"""Kill effect clips: 4x slow recordings of the real client (/tmp/fx/*.mkv) -> static/video/<id>.mp4 + poster"""
import cv2, numpy as np, subprocess, glob, os, sys
O = '/home/claude/mainwt/site/static/video/'; POST = dict(supernova=.36, chicken_god=.5, kraken=.42, train=.6, meteor=.46, ufo=.45, judgement=.48, rubber_duck=.5)
for f in sorted(glob.glob('/tmp/fx/*.mkv')):
    n = os.path.basename(f)[:-4]
    if len(sys.argv) > 1 and n not in sys.argv[1:]: continue
    c = cv2.VideoCapture(f); fr = []
    while True:
        ok, im = c.read()
        if not ok: break
        fr.append(cv2.resize(im, (320, 180), interpolation=cv2.INTER_AREA).astype(np.int16))
    if len(fr) < 200: print(n, 'short', len(fr)); continue
    base = fr[-1]; d = np.array([np.abs(x - base).mean() for x in fr]); on = np.where(d > .35)[0]; a, b = max(0, on[0] - 4), min(len(fr) - 1, on[-1] + 6); dur = (b - a) / 8
    vf = f"trim=start={a / 8}:duration={dur},setpts=(PTS-STARTPTS)/4,fps=30,crop=1216:684:32:36,scale=1280:720:flags=lanczos,eq=contrast=1.08:saturation=1.12:gamma=1.04,format=yuv420p"
    subprocess.run(['ffmpeg', '-nostdin', '-y', '-loglevel', 'error', '-i', f, '-vf', vf, '-an', '-c:v', 'libx264', '-preset', 'slow', '-crf', '25', '-profile:v', 'high', '-movflags', '+faststart', O + n + '.mp4'], check=True)
    t = dur / 4 * POST.get(n, .5); subprocess.run(['ffmpeg', '-nostdin', '-y', '-loglevel', 'error', '-ss', str(t), '-i', O + n + '.mp4', '-frames:v', '1', '-c:v', 'libwebp', '-quality', '80', O + n + '.webp'], check=True)
    print(n, 'frames', len(fr), 'cut', a, b, round(dur / 4, 1), 's', os.path.getsize(O + n + '.mp4') // 1024, 'KB', flush=True)
