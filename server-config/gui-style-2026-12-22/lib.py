import re,io,copy
from ruamel.yaml import YAML
from ruamel.yaml.scalarstring import DoubleQuotedScalarString as Q
B,G,R,Y,M,P,O='&#00A4FC','&#00FC00','&#FC0000','&#FCE300','&#00FC99','&#A303F9','&#F97603'
def yml():
    y=YAML();y.preserve_quotes=True;y.width=10**9;y.indent(mapping=2,sequence=4,offset=2);y.allow_unicode=True;return y
SC=dict(zip('abcdefghijklmnopqrstuvwxyz','ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡxʏᴢ'))
def sc(s): return ''.join(SC.get(c.lower(),c) for c in s)
def click(c,verb,key='CLICK'): return f'{c}▶ {c}&l&n{key}&r {c}to {verb}'
def lore(c,cat,info=(),clicks=()):
    out=['&7'+cat,'',c+'Information']+list(info)
    if clicks:
        out.append('');out+= [click(c,*([x] if isinstance(x,str) else x)) for x in clicks]
    return out
def tail(c,*clicks,pre=()):
    return ['']+list(pre)+[click(c,*([x] if isinstance(x,str) else x)) for x in clicks]
LEG={'a':G,'2':G,'b':B,'3':B,'9':B,'1':B,'e':Y,'6':Y,'d':P,'5':P,'4':R}
HEX={'3B7BFF':B,'7CC4FF':B,'3DDC84':G,'46C25A':G,'4FF0A0':M,'3EC6E8':B,'5FD4F0':B,'A7ECFB':B,'3E8EDB':B,'3B9BFF':B,'3E8EE8':B,'A346F0':P,'B565FF':P,'D29BFF':P,'D18BFF':P,'C13BFF':P,'DB86FF':P,
 'FFB800':Y,'FFD36E':Y,'FFD54A':Y,'FFB347':Y,'FFB020':Y,'F2A33A':Y,'F2C230':Y,'FFF27A':Y,'FF9F1C':O,'FFC266':O,'FFB36B':O,'FF55FF':'&#FC00E3','FFAAFF':'&#FC00E3','FF6AD5':'&#FC00E3','FF7DB8':'&#FC00E3','FF5FA8':'&#FC00E3','E05BB5':'&#FC00E3',
 'FF2E4D':R,'E5484D':R,'FF4040':R,'C0262D':R,'FF3B6B':R,'FF8FAE':R,'9AA6FF':'&#5865F2','7DFF7D':G,'5CFF4A':G}
NAMES='player|operator|reporter|killer|winner|loser|referrer|invited|opponent|top_name'
def recolor(line):
    line=re.sub(r'&([ab1-6de9])(?=[^=;])',lambda m:LEG[m[1]],line)
    line=re.sub(r'&#([0-9A-Fa-f]{6})',lambda m:HEX.get(m[1].upper(),m[0]),line)
    line=re.sub(r'(?<!&)#([0-9A-Fa-f]{6})\b',lambda m:HEX[m[1].upper()][1:] if m[1].upper() in HEX else m[0],line)
    line=re.sub(r'<gradient:#[0-9A-Fa-f]{6}:#[0-9A-Fa-f]{6}>(&l)?(.*?)</gradient>',lambda m:B+(m[1] or '')+m[2]+'&r',line)
    line=line.replace('&c&l',R+'&l')
    line=re.sub(r'(?:&#FCE300|&f)(\{(?:'+NAMES+r')\}|%player%)',M+r'\1',line)
    return line
def recolor_text(t,skip=lambda l:False):
    return '\n'.join(l if l.lstrip().startswith('#') or skip(l) else recolor(l) for l in t.split('\n'))
def setp(d,path,val):
    ks=path.split('.')
    for k in ks[:-1]: d=d[k] if k in d else d[int(k)]
    k=ks[-1]
    assert k in d,path
    if isinstance(val,(list,tuple)):
        from ruamel.yaml.comments import CommentedSeq
        s=CommentedSeq([Q(x) for x in val]); d[k]=s
    else: d[k]=Q(val) if isinstance(val,str) else val
