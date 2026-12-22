import os,hashlib,json
O='/home/claude/live/orig';N='/home/claude/live/new';out={}
for d,_,fs in os.walk(N):
    for f in fs:
        n=os.path.join(d,f);r=os.path.relpath(n,N);o=os.path.join(O,r)
        a=open(o).read();b=open(n).read()
        if a==b or r.endswith('data.yml'): continue
        ra=[l.split(':')[0] for l in a.split('\n') if 'REDACTED' in l];rb=[l.split(':')[0] for l in b.split('\n') if 'REDACTED' in l];assert ra==rb and len(set(ra))==len(ra),(r,ra,rb)
        out['/plugins/'+r]=dict(old=hashlib.sha1(a.encode()).hexdigest(),new=b)
json.dump(out,open('/home/claude/live/cfg.json','w'),ensure_ascii=False,indent=0);print(len(out),*out,sep='\n')
