"""Banner of the update screen (/updates, ChickenSMPExtras): python3 build.py <unpacked pack dir>
background.jpg = real screenshot of the newest thing; 1024x288 texture, shown 256x72 as 4x2 glyphs U+EC30..EC37."""
import sys, os, json
from PIL import Image, ImageEnhance, ImageFilter, ImageDraw
here = os.path.dirname(os.path.abspath(__file__)); P = sys.argv[1]; W, H = 1024, 288
bg = Image.open(here + '/background.jpg').convert('RGB'); s = W / bg.width * 1.04; bg = bg.resize((int(bg.width * s), int(bg.height * s)), Image.LANCZOS)
x, y = (bg.width - W) // 2, int((bg.height - H) * .42); bg = bg.crop((x, y, x + W, y + H))
bg = ImageEnhance.Color(ImageEnhance.Brightness(bg).enhance(1.25)).enhance(1.2)
sh = Image.new('L', (W, H), 0); d = ImageDraw.Draw(sh); d.ellipse((W * .2, -H * .15, W * .8, H * 1.15), fill=150); sh = sh.filter(ImageFilter.GaussianBlur(70)); bg.paste((8, 12, 20), (0, 0), sh)
lo = Image.open(here + '/../../../assets/logo.png').convert('RGBA'); lo = lo.crop(lo.getbbox()); h = 165; lo = lo.resize((int(lo.width * h / lo.height), h), Image.LANCZOS)
im = bg.convert('RGBA'); g = Image.new('RGBA', im.size, (0, 0, 0, 0)); a = lo.split()[3]; g.paste((0, 0, 0, 170), ((W - lo.width) // 2, (H - h) // 2 + 6), a); im.alpha_composite(g.filter(ImageFilter.GaussianBlur(10))); im.alpha_composite(lo, ((W - lo.width) // 2, (H - h) // 2))
d = ImageDraw.Draw(im); d.rectangle((0, 0, W - 1, H - 1), outline=(10, 13, 19, 255), width=4); d.rectangle((0, H - 8, W, H - 5), fill=(0, 164, 252, 255))
f = f'{P}/assets/chickensmp/textures/font/update'; os.makedirs(f, exist_ok=True); im.save(f + '/banner.png', optimize=True)
j = f'{P}/assets/minecraft/font/default.json'; F = json.load(open(j)); F['providers'] = [p for p in F['providers'] if 'font/update/banner' not in p.get('file', '')]
used = {c for p in F['providers'] for r in p.get('chars', []) for c in r}; rows = [''.join(chr(0xEC30 + r * 4 + c) for c in range(4)) for r in range(2)]; assert not used & set(rows[0] + rows[1])
F['providers'].append(dict(type='bitmap', file='chickensmp:font/update/banner.png', ascent=7, height=36, chars=rows)); json.dump(F, open(j, 'w'), ensure_ascii=True, separators=(',', ':'))
sp = [p['advances'].get('\uF801') for p in F['providers'] if p['type'] == 'space']; print('banner', os.path.getsize(f + '/banner.png'), 'space F801', sp)
