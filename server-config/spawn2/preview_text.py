"""summon commands for the texts (vanilla text displays) and stand-ins for the NPCs on the studio server"""
import yaml, re, json
H = yaml.safe_load(open('/home/claude/spawn2/out/setup-local/holograms.yml'))['holograms']; o = ['kill @e[tag=s2]']
def comp(l):
    out = []; c, b = 'white', False
    for tok in re.split(r'(&#[0-9A-Fa-f]{6}|&[0-9a-fk-or])', l):
        if tok.startswith('&#'): c = tok[1:]; b = False
        elif re.fullmatch('&[0-9a-fk-or]', tok):
            k = tok[1]
            if k == 'l': b = True
            elif k == 'r': c, b = 'white', False
            else: c = {'f': 'white', '7': 'gray', '8': 'dark_gray'}[k]; b = False
        elif tok: out.append(dict(text=tok, color=c, bold=b))
    return out
for n, h in H.items():
    t = []
    for i, l in enumerate(h['text']): t += ([dict(text='\n')] if i else []) + (comp(l) or [dict(text=' ')])
    s = h['scale_x']; q = h['location']
    o.append('execute in minecraft:spawn2 run summon text_display %s %s %s {Tags:["s2"],Rotation:[%sf,0f],billboard:"fixed",background:0,alignment:"center",line_width:2000,brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%sf,%sf,%sf]},text:%s}' % (q['x'], q['y'], q['z'], q['yaw'], s, s, s, json.dumps([''] + t, ensure_ascii=False)))
open('/tmp/s2/text.cmds', 'w').write('\n'.join(o) + '\n'); print(len(o))
