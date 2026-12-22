import sys, threading, http.server, base64, os
from playwright.sync_api import sync_playwright
os.chdir('/home/claude/relics')
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s, *a): pass
sv = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Q); threading.Thread(target=sv.serve_forever, daemon=True).start()
R = dict(R=('Rare', '#00A4FC'), E=('Epic', '#C25CFF'), L=('Legendary', '#FCE300'), M=('Mythic', '#FF4A4A'))
S = [('The Hollow Depths', 'Molten Warden', '#F97603', 'molten', [
  ('emberreaper', 'Emberreaper', 'L', 'Sense werfen: fliegt im Bogen, zündet Gegner an und kommt zurück', (-24, 8, 14)),
  ('wardenbreaker', 'Wardenbreaker', 'E', 'Bodenschlag: Schockwelle wirft alle um dich hoch', (-30, 14, 0)),
  ('cinder_fang', 'Cinder Fang', 'R', 'Flammen-Dash durch die Gegner hindurch', (-24, 8, -28)),
  ('warden_horns', "Warden's Horns", 'E', 'Helm: Feuer und Lava machen dir nichts, Wut bei wenig Leben', (-28, 12, 0))]),
 ('Frostfang Caverns', 'Frostfang', '#7CC6F7', 'frost', [
  ('winterpiercer', 'Winterpiercer', 'L', 'Speer werfen: friert ein, platzt in Eis und kommt zurück', (-28, 8, -30)),
  ('icebreaker', 'Icebreaker', 'E', 'Eisstacheln schießen in einer Linie aus dem Boden', (-28, 10, 0)),
  ('blizzard_staff', 'Blizzard Staff', 'R', '5 Eissplitter, die ihr Ziel selbst suchen', (-26, 10, -16)),
  ('frostfang_crown', "Frostfang's Crown", 'E', 'Helm: kein Einfrieren, Eisschild bei wenig Leben', (-28, 12, 0))]),
 ('The Void Rift', 'Void Herald', '#DC4DFF', 'void', [
  ('voidreaper', 'Voidreaper', 'L', 'Sense werfen, nochmal klicken = zu ihr teleportieren', (-24, 8, 14)),
  ('riftblade', 'Riftblade', 'E', 'Blitzschnitt: 7 Blöcke nach vorne, trifft alles dazwischen', (-28, 8, -30)),
  ('singularity', 'Singularity', 'R', 'Schwarzes Loch: zieht Gegner zusammen und implodiert', (-24, 16, -14)),
  ('voidstring', 'Voidstring', 'E', 'Bogen: volle Schüsse fliegen gerade, geduckt = Sternenregen', (-26, 6, 24))])]
with sync_playwright() as p:
    b = p.chromium.launch(executable_path='/usr/bin/google-chrome', args=['--use-gl=angle', '--use-angle=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist'])
    pg = b.new_page(); pg.goto(f'http://127.0.0.1:{sv.server_port}/view.html'); pg.wait_for_function('window.ready')
    def r(n, v, w=640, h=640, k=0):
        pg.evaluate('([n,w,h,o])=>shot(n,w,h,o)', [n, w, h, dict(ry=v[0], rx=v[1], rz=v[2], frame=0, **({'k': k} if k else {}))]); return pg.evaluate("document.querySelector('canvas').toDataURL()")
    H = ''
    for title, boss, col, th, items in S:
        H += f'<section style="--c:{col}"><header><h2>{title}</h2><p>Boss: {boss}</p></header><div class=row>'
        for n, nm, ra, ab, v in items: H += f'<figure><img src="{r(n, v)}"><figcaption><b>{nm}</b><i style="color:{R[ra][1]}">{R[ra][0]}</i><span>{ab}</span></figcaption></figure>'
        H += '</div></section>'
    C = ''.join(f'<img src="{r(f"chest_{t}_base+chest_{t}_lid@0,11,-8.5,{a}", (-32, 16, 0), 560, 520)}">' for t in ('molten', 'frost', 'void') for a in (0, -100))
    H += f'<section style="--c:#FF4A4A" class=last><header><h2>Aus jeder Truhe</h2><p>In allen drei Dungeons</p></header><div class=row><figure class=tri><img src="{r("trinity", (-26, 8, -32))}"><figcaption><b>Trinity</b><i style="color:#FF4A4A">Mythic</i><span>Großschwert aus Feuer, Eis und Leere: jede Fähigkeit ist reihum ein anderes Element</span></figcaption></figure><div class=chests>{C}</div></div></section>'
    css = '''*{margin:0;box-sizing:border-box}body{background:#101218;color:#fff;font:400 22px/1.35 "Plus Jakarta Sans",Inter,"DejaVu Sans",sans-serif;width:2000px;padding:56px 60px}
    section{margin-bottom:46px}header{display:flex;align-items:baseline;gap:22px;margin-bottom:14px}h2{font-size:42px;color:var(--c);font-weight:800}header p{color:#9aa0ad;font-size:24px}
    .row{display:grid;grid-template-columns:repeat(4,1fr);gap:22px}figure{background:radial-gradient(circle at 50% 38%,color-mix(in srgb,var(--c) 24%,#191c25),#191c25 68%);border-radius:14px;padding:20px 24px 24px}
    figure img{width:100%;height:430px;object-fit:contain;display:block}figcaption{display:grid;grid-template-columns:1fr auto;gap:4px 12px;margin-top:14px;align-items:baseline}b{font-size:30px;font-weight:800}i{font-style:normal;font-weight:700}span{grid-column:1/3;color:#c9cdd6}
    .chests{grid-column:2/5;display:grid;grid-template-columns:repeat(3,1fr);grid-template-rows:auto auto;grid-auto-flow:column;gap:6px;background:#191c25;border-radius:14px;padding:16px}.chests img{width:100%;height:290px;object-fit:contain}'''
    F = '/home/claude/chickensmp-app/assets/fonts'; fonts = ''
    for w, nm in ((400, '400Regular'), (700, '700Bold'), (800, '800ExtraBold')):
        f = f'{F}/PlusJakartaSans_{nm}.ttf'
        if os.path.exists(f): fonts += f'@font-face{{font-family:"Plus Jakarta Sans";font-weight:{w};src:url(data:font/ttf;base64,{base64.b64encode(open(f, "rb").read()).decode()})}}'
    q = b.new_page(viewport=dict(width=2000, height=1200)); q.set_content(f'<style>{fonts}{css}</style>{H}'); q.wait_for_timeout(600); q.screenshot(path=sys.argv[1], full_page=True); b.close()
