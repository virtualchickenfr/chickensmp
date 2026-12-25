"""real client pictures: mc.py <sheet name> <view> … ; views in design coordinates (ground 0 = world y 64)"""
import sys; sys.path.insert(0, '/home/claude/studio')
from film import *
from PIL import Image
VW = {'b_north': ((0, 3.2, 20), (0, 6.2, -6), 78), 'b_top': ((-11, 3.0, 8), (-15, 4.2, -4), 62), 'b_ranks': ((-13, 2.7, 20), (-15, 4, 33), 74), 'b_info': ((13, 2.7, 20), (15, 4, 33), 74), 'b_shops': ((40, 3.0, 17), (52, 4.6, 5), 78), 'b_shop1': ((36, 2.7, 15), (33, 4, 5), 64), 'b_market': ((12, 3.4, 14), (25, 7, 14), 66), 'b_fish': ((-19, 3.0, 47.5), (-19, 4.6, 57), 74), 'b_rtp': ((0, 4.4, 47), (0, 4.6, 73), 72), 'b_gate': ((0, 3.4, 74), (0, 7.4, 87), 66), 'b_dung': ((-24, 3.0, -21), (-26, 5, -39), 66), 'b_crate': ((49, 5.0, 60), (62, 7, 60), 86), 'b_cherry': ((0, 25, 34), (0, 1, 13), 60),
      'spawn': ((0, 3.0, 33), (0, 17, -60), 68), 'over': ((112, 84, 150), (0, 4, -12), 70), 'castle': ((27, 22, -14), (0, 34, -66), 66), 'market': ((25, 4.0, 15.5), (70, 6, 13), 70), 'lake': ((-23, 7, 80), (-64, 9, 56), 66), 'pagoda': ((-52, 16, 26), (-64, 26, -34), 66), 'hall': ((20, 6, 58), (54, 11, 60), 66), 'pvp': ((14, 20, 158), (-14, 8, 92), 68),
      'rice': ((158, 26, 62), (100, 6, 2), 66), 'gate': ((0, 5, 122), (0, 12, 80), 62), 'mount': ((108, 34, -56), (46, 34, -137), 66), 'onsen': ((66, 7, -38), (66, 5, -70), 72), 'portal': ((-14, 4.4, -24), (-27, 4, -42), 72), 'bamboo': ((103, 6, 97), (125, 10, 122), 74), 'sumo': ((66, 13, 158), (46, 8, 140), 66), 'inhall': ((0, 18.7, -54.5), (0, 19.5, -76), 78), 'incrate': ((36, 4.7, 60), (62, 6, 60), 78), 'shop': ((36, 2.8, 12), (31, 3, 2), 78), 'under': ((230, -30, 200), (0, -10, 0), 62), 'camp': ((-8, 12, 162), (-30, 6, 140), 70), 'ruin': ((-116, 10, 4), (-140, 8, -14), 70), 'river': ((-104, 14, 118), (-124, 2, 84), 70), 'top': ((40, 60, -118), (0, 0, 10), 70)}
def sh(name, views, t=1200, warm=26):
    out = []
    for k in views:
        e, g, f = VW[k]; yaw = math.degrees(math.atan2(-(g[0] - e[0]), g[2] - e[2])); cmd(f'stu wx Spawn2 clear {t}', f'stu tpp Spawn2 Camera {e[0]} {e[1] + 64} {e[2]} {yaw:.1f} 0'); time.sleep(5)
        E = (e[0], e[1] + 64, e[2]); T = (g[0], g[1] + 64, g[2]); far = math.hypot(e[0], e[2]) > 125 or k in ('top',)
        q = film('sp2', path([(0, E, T, f), (1, (E[0] + .01, E[1], E[2]), T, f)], 3 / 30), (), warm=warm * (3 if far else 1)); subprocess.run(['ffmpeg', '-nostdin', '-y', '-loglevel', 'error', '-ss', '0.06', '-i', q, '-frames:v', '1', '-q:v', '2', f'/tmp/s2/mc_{k}.jpg']); out.append(f'mc_{k}')
    subprocess.run(['python3', '/home/claude/spawn2/sheet.py', name, *out])
if __name__ == '__main__': sh(sys.argv[1], sys.argv[3:], int(sys.argv[2]))
