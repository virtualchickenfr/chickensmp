"""pics.py view ...  pictures from the real client (client.sh) of the world afk2; same views as look.py"""
import sys, time, subprocess, math, os, re
os.environ['DISPLAY'] = ':99'
from Xlib import X, XK, display
from Xlib.ext import xtest
src = open(os.path.dirname(os.path.abspath(__file__)) + '/look.py').read(); VW = eval(re.search(r'VW = (\{.*?\})\n', src, re.S).group(1))
S = '/tmp/srv/in'; d = display.Display()
def c(s): open(S, 'a').write(s + '\n')
def key(k):
    q = d.keysym_to_keycode(XK.string_to_keysym(k)); xtest.fake_input(d, X.KeyPress, q); d.sync(); time.sleep(.08); xtest.fake_input(d, X.KeyRelease, q); d.sync()
if '--first' in sys.argv: c('gamemode spectator Cam'); time.sleep(1); key('F1')
for k in [a for a in sys.argv[1:] if a[0] != '-']:
    e, g, f = VW[k]; dx, dy, dz = (g[i] - e[i] for i in range(3)); yaw = math.degrees(math.atan2(-dx, dz)); pit = -math.degrees(math.atan2(dy, math.hypot(dx, dz)))
    c(f'execute in minecraft:afk2 run tp Cam {e[0]} {e[1] + 64 - 1.62:.2f} {e[2]} {yaw:.1f} {pit:.1f}'); time.sleep(9 if '--first' in sys.argv else 6)
    subprocess.run(['import', '-window', 'root', f'/tmp/s2/r_{k}.png'], check=True)
