const mineflayer = require('mineflayer'); const fs=require('fs');
const sleep=(ms)=>new Promise(r=>setTimeout(r,ms)); const cmd=(c)=>fs.appendFileSync('server.in',c+'\n');
const logLen=()=>fs.readFileSync('server.log','utf8').length; const since=(n)=>fs.readFileSync('server.log','utf8').slice(n).replace(/\x1b\[[0-9;]*m/g,'');
let fails=0; const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m); if(!c)fails++;};
const bot=(n)=>new Promise(r=>{const b=mineflayer.createBot({host:'127.0.0.1',port:25599,username:n,auth:'offline',version:'1.21.11'}); b.once('spawn',()=>r(b));});
(async()=>{
 const D=await bot('Delta'), E=await bot('Echo'); await sleep(1500);
 cmd('dungeon admin cooldown Delta'); cmd('dungeon admin cooldown Echo');
 let n=logLen(); cmd('dungeon admin start frostfang_caverns nightmare Delta Echo');
 await sleep(9000);
 ok(/Run #\d+: frostfang_caverns nightmare/.test(since(n)), 'frost nightmare run started');
 for (const b of ['Delta','Echo']) { cmd(`effect give ${b} resistance infinite 4 true`); cmd(`effect give ${b} regeneration infinite 4 true`); }
 cmd('dungeon admin opengate'); await sleep(1000);
 cmd('execute in minecraft:chickensmp_dungeons run tp Delta 150.5 28 1620.5'); cmd('execute in minecraft:chickensmp_dungeons run tp Echo 152.5 28 1620.5');
 await sleep(6000);
 n=logLen(); cmd('dungeon admin status'); await sleep(600);
 const m=/boss (\d+)\/(\d+)/.exec(since(n)); ok(m && +m[2]===3120, 'boss health scaled for 2 players on nightmare: '+(m&&m[0]));
 n=logLen(); await sleep(30000);
 let used=[...new Set((since(n).match(/Boss #\d+: (\w+)/g)||[]).map(x=>x.split(': ')[1]))]; ok(used.length>=2,'frostfang abilities: '+used);
 // phase 3: set real health low
 n=logLen(); cmd('execute in minecraft:chickensmp_dungeons run data merge entity @e[type=stray,limit=1,sort=nearest,x=150,y=28,z=1634] {Health:250f}');
 await sleep(30000);
 used=[...new Set((since(n).match(/Boss #\d+: (\w+)/g)||[]).map(x=>x.split(': ')[1]))]; ok(used.length>=1,'phase 3 abilities: '+used);
 n=logLen(); cmd('dungeon admin status'); await sleep(600); console.log(since(n).split('\n').filter(l=>l.includes('#')).join('\n'));
 n=logLen(); cmd('dungeon admin killboss'); await sleep(3000);
 ok(/Reward: moneymanager add Delta 200000/.test(since(n)) && /keymanager add Echo supreme 1/.test(since(n)), 'nightmare rewards');
 await sleep(17000);
 const log=fs.readFileSync('server.log','utf8'); ok(!/Exception/.test(log),'no exceptions');
 const leftovers=since(0).match(/runs: (\d)/g); 
 console.log(fails?fails+' FAILED':'ALL PASSED'); process.exit(0);
})();
