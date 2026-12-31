// Leaves the server at every moment of a delivery: each item must end up exactly once in the order, in the inventory or in the normal sale.
const m=require('mineflayer'),fs=require('fs'),cp=require('child_process');const s=t=>new Promise(r=>setTimeout(r,t));
const IN=process.env.IN||'/tmp/srvo/in',LOG=process.env.LOG||'/tmp/srvo/out.log',DB=process.env.DB||'/tmp/ord/db.py';const con=c=>fs.appendFileSync(IN,c+'\n');
const log=()=>fs.readFileSync(LOG,'utf8').replace(/\x1b\[[0-9;]*m/g,'');const N='QuitBot';
const got=()=>+cp.execFileSync('python3',[DB,'sql',"select sum(amount_delivered) from orders where buyer_name in ('OrdA','OrdC') and price_per_item in (300,250)"]).toString().match(/\d+/)[0];
const join=()=>new Promise(r=>{const b=m.createBot({host:'127.0.0.1',port:+(process.env.PORT||25597),username:N,auth:'offline',version:'1.21.11'});b.on('error',()=>{});b.once('spawn',()=>r(b))});
(async()=>{let fail=0,b=await join();for(const d of (process.env.AT||'0,40,80,120,160,200,240,280,320,360,400,450,500,600').split(',').map(Number)){await s(1200);con(`clear ${N}`);con(`effect give ${N} resistance 999 5 true`);await s(150);con(`minecraft:give ${N} bone 640`);await s(500);
 b.chat('/sell');await s(700);const w=b.currentWindow;for(let k=w.inventoryStart;k<w.slots.length;k++)if(w.slots[k]){await b.clickWindow(k,0,1).catch(()=>{});await s(40)}await s(300);const was=got(),n=log().length;
 b.closeWindow(w);await s(d);if(process.env.KICK)con('minecraft:kick '+N);else b._client.end();await s(1500);b=await join();await s(1000);const inv=b.inventory.items().filter(i=>i.name=='bone').reduce((a,i)=>a+i.count,0),order=got()-was,normal=[...log().slice(n).matchAll(/no order took \{BONE=(\d+)/g)].reduce((a,x)=>a+ +x[1],0);
 const ok=inv+order+normal==640;if(!ok)fail++;console.log(ok?'ok  ':'FAIL',d+' ms: order',order,'inventory',inv,'normal sale',normal)}
 console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail)})();
