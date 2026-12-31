# helper for the tests: writes orders straight into orders.db (only while the test server is stopped, the plugin keeps them in memory);
# the item data is copied from another orders.db (a copy of a real one, not in this repo)
import sqlite3,sys,time,hashlib,uuid
L=sqlite3.connect('/tmp/ord/live/plugins/Order/orders.db')
import base64
data={}
for (d,) in L.execute('select item_data from orders'):
  b=base64.b64decode(d); i=b.rfind(b'minecraft:'); k=b[i+10:b.index(b'sq',i)].decode() if b.find(b'sq',i)>0 else '?'
  data[k]=d
def off(n):
  h=bytearray(hashlib.md5(('OfflinePlayer:'+n).encode()).digest());h[6]=h[6]&15|48;h[8]=h[8]&63|128;return str(uuid.UUID(bytes=bytes(h)))
c=sqlite3.connect('/tmp/srvo/plugins/Order/orders.db',timeout=5)
def add(buyer,item,n,price,id=None):
  id=id or str(uuid.uuid4());now=int(time.time()*1000)
  c.execute('insert into orders values(?,?,?,?,?,0,0,?,?,?,?,0,0,0)',(id,off(buyer),buyer,data[item],n,price,n*price,now,now+604800000));c.commit();return id
if __name__=='__main__':
  a=sys.argv[1:]
  if a[0]=='add': print(add(a[1],a[2],int(a[3]),float(a[4]),a[5] if len(a)>5 else None))
  if a[0]=='sql': print(c.execute(a[1]).fetchall());c.commit()
  if a[0]=='show':
    for r in c.execute('select id,buyer_name,amount_ordered,amount_delivered,amount_collected,price_per_item,amount_paid,cancelled,expired from orders'):print(r)
  if a[0]=='items': print(list(data))
