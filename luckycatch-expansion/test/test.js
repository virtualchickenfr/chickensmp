// srv-wl: real Tidal, a bot fishes in a pool. "luckycatch Tester" must give one Tide Sovereign / Celestial-tier fish, then normal fish again.
const mf=require('mineflayer'),fs=require('fs');
const D='/home/claude/srv-wl/';const cmd=c=>fs.appendFileSync(D+'server.in',c+'\n');const w=ms=>new Promise(r=>setTimeout(r,ms));
let bad=0;const ok=(c,m)=>{console.log((c?'ok   ':'FAIL ')+m);if(!c)bad++};
const b=mf.createBot({host:'127.0.0.1',port:25599,username:'Tester',version:'1.21.11'});
let chat=[];b.on('message',m=>chat.push(m.toString()));b.on('kicked',r=>{console.log('kick',r);process.exit(1)});b.on('error',e=>console.log(e));
const log=()=>fs.readFileSync(D+'server.log','utf8');
async function fish(){chat=[];const a=log().length;cmd('clear Tester');cmd('minecraft:give Tester fishing_rod 1');await w(600);await b.equip(b.inventory.items().find(i=>i.name=='fishing_rod'),'hand');await b.look(0,-0.6,true);
 await Promise.race([b.fish().catch(e=>console.log('fish',e.message)),w(60000)]);await w(1500);return {chat:chat.slice(),log:log().slice(a),inv:b.inventory.items().map(i=>i.name).join(' ')}}
(async()=>{await new Promise(r=>b.once('spawn',r));await w(3000);cmd('gamemode survival Tester');cmd('lp user Tester permission set tidal.bypass.areas true');cmd('minecraft:tp Tester 0.5 200 0.5 180 30');
 cmd('fill -3 199 1 3 199 3 stone');cmd('fill -8 197 -14 8 199 0 water');cmd('fill -8 196 -14 8 196 0 stone');cmd('fill -1 199 0 1 199 3 stone');await w(1500);cmd('minecraft:tp Tester 0.5 200 1.5 180 30');cmd('gamerule spawn_mobs false');cmd('weather clear');await w(1000);
 for(const [t,want] of [['day',/Tide Sovereign/],['midnight',/Tide Sovereign/]]){cmd('time set '+t);cmd('luckycatch Tester');await w(500);const r=await fish();
  console.log(t,r.chat,r.inv);ok(r.chat.some(c=>want.test(c))||want.test(r.log),t+': best fish');ok(/got the lucky catch, waiting: \[\]/.test(r.log),'used once');}
 for(let i=0;i<2;i++){const n=await fish();console.log('normal',n.chat,n.inv);ok(!/Sovereign|DIVINE/.test(n.log+n.chat),'normal catch after');ok(n.chat.length>0,'something caught')}
 console.log(log().split('\n').filter(l=>/ERROR|Exception|LuckyCatch/.test(l)).slice(-12).join('\n'));
 console.log(bad?bad+' FAILED':'ALL PASSED');b.quit();process.exit(0)})();
