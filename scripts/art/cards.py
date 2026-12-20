# Card art for the home page: a crop of a spawn screenshot, softly blurred and tinted in the
# card's colour, with the card's Minecraft item drawn big on the right (Minemen-style tiles).
import sys
from PIL import Image, ImageFilter, ImageEnhance
TEX = sys.argv[1]  # extracted client jar: assets/minecraft/textures
SHOTS = {'a': Image.open('assets/shots/spawn-avenue.jpg').convert('RGB'), 's': Image.open('assets/shots/spawn-sunrise.jpg').convert('RGB')}
W, H = 720, 420
CARDS = [  # id, shot, crop box (fraction x, y, w), tint, item
  ('survival', 'a', (0.05, 0.10, 0.55), (0, 164, 252), 'item/diamond_pickaxe'),
  ('dungeons', 's', (0.45, 0.30, 0.45), (163, 3, 249), 'item/mace'),
  ('events', 'a', (0.40, 0.05, 0.55), (252, 227, 0), 'item/firework_rocket'),
  ('market', 's', (0.05, 0.35, 0.50), (0, 252, 0), 'item/emerald'),
  ('fishing', 'a', (0.25, 0.40, 0.50), (30, 184, 233), 'item/fishing_rod'),
  ('killfx', 's', (0.30, 0.05, 0.50), (252, 0, 0), 'item/totem_of_undying'),
  ('playtime', 'a', (0.55, 0.30, 0.45), (252, 227, 0), 'item/clock_00'),
  ('kills', 's', (0.50, 0.50, 0.45), (252, 0, 0), 'item/diamond_sword'),
  ('money', 'a', (0.0, 0.45, 0.45), (0, 252, 0), 'item/gold_ingot'),
]
for cid, shot, (fx, fy, fw), tint, item in CARDS:
    im = SHOTS[shot]; iw, ih = im.size
    cw = int(iw * fw); ch = int(cw * H / W)
    x = int(iw * fx); y = min(int(ih * fy), ih - ch)
    bg = im.crop((x, y, x + cw, y + ch)).resize((W, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(9))
    bg = ImageEnhance.Brightness(bg).enhance(0.55)
    bg = Image.blend(bg, Image.new('RGB', (W, H), tint), 0.16)
    it = Image.open(f'{TEX}/{item}.png').convert('RGBA').crop((0, 0, 16, 16)).resize((300, 300), Image.NEAREST).rotate(-12, Image.NEAREST, expand=True)
    sh = Image.new('RGBA', it.size, (0, 0, 0, 0)); sh.putalpha(it.getchannel('A').point(lambda a: int(a * 0.55)))
    sh = sh.filter(ImageFilter.GaussianBlur(14))
    bg = bg.convert('RGBA')
    bg.alpha_composite(sh, (W - it.width - 6, (H - it.height) // 2 + 18))
    bg.alpha_composite(it, (W - it.width - 24, (H - it.height) // 2))
    # dark at the bottom-left where the text sits
    g = Image.linear_gradient('L').resize((W, H)).point(lambda v: int(v * 0.75))
    bg = Image.composite(Image.new('RGBA', (W, H), (10, 10, 11, 255)), bg, g)
    bg.convert('RGB').save(f'assets/cards/{cid}.jpg', quality=84)
    Image.open(f'{TEX}/{item}.png').convert('RGBA').crop((0, 0, 16, 16)).resize((64, 64), Image.NEAREST).save(f'assets/items/{cid}.png')
