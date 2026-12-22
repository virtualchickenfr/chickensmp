"""shot.py out.png name[:ry[:rx[:rz]]] ... -> contact sheet"""
import sys, threading, http.server, functools, io, os
from PIL import Image, ImageDraw
from playwright.sync_api import sync_playwright
os.chdir('/home/claude/relics'); W, H = int(os.environ.get('CW', 420)), int(os.environ.get('CH', 620)); COLS = int(os.environ.get('COLS', 5))
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s, *a): pass
sv = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Q); threading.Thread(target=sv.serve_forever, daemon=True).start()
with sync_playwright() as p:
    b = p.chromium.launch(executable_path='/usr/bin/google-chrome', args=['--use-gl=angle', '--use-angle=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'])
    pg = b.new_page(viewport=dict(width=W, height=H)); pg.on('console', lambda m: print('js', m.text) if m.type == 'error' else 0); pg.goto(f'http://127.0.0.1:{sv.server_port}/view.html'); pg.wait_for_function('window.ready'); ims = []
    for a in sys.argv[2:]:
        q = a.split(':'); o = {k: float(v) for k, v in zip(('ry', 'rx', 'rz', 'frame'), q[1:])}
        n = pg.evaluate('([n,w,h,o])=>shot(n,w,h,o)', [q[0], W, H, o]); im = Image.open(io.BytesIO(__import__('base64').b64decode(pg.evaluate("document.querySelector('canvas').toDataURL().split(',')[1]")))).convert('RGBA')
        bg = Image.new('RGBA', im.size, '#23262e'); bg.alpha_composite(im); ImageDraw.Draw(bg).text((8, 6), f'{q[0]} {n}', fill='#aab'); ims.append(bg)
    b.close()
c = min(COLS, len(ims)); sh = Image.new('RGB', (c * W, -(-len(ims) // c) * H))
for i, im in enumerate(ims): sh.paste(im.convert('RGB'), (i % c * W, i // c * H))
sh.save(sys.argv[1])
