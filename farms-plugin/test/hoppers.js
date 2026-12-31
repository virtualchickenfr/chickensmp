// needs a Paper server with the built ChickenSMPFarms.jar and one player (chunks); everything through the console
const m=require('mineflayer'),fs=require('fs');const s=t=>new Promise(r=>setTimeout(r,t));
const D=process.env.SRV||'/tmp/srvo',PORT=+(process.env.PORT||25597);const con=c=>fs.appendFileSync(D+'/in',c+'\n');
const log=()=>fs.readFileSync(D+'/out.log','utf8').replace(/\x1b\[[0-9;]*m/g,'');const ask=async c=>{const n=log().length;con(c);await s(250);return log().slice(n)};
let fail=0;const ok=(n,v)=>{console.log(v?'ok  ':'FAIL',n);if(!v)fail++};
const count=async(at,id)=>{let n=0;const t=await ask(`data get block ${at} Items`);for(const x of t.matchAll(/\{[^{}]*\}/g)){const c=+((x[0].match(/count: (\d+)/)||[])[1]||0);if(!id||x[0].includes('minecraft:'+id+'"'))n+=c}return n};
const fill=(at,item,slots,n=64)=>{for(let i=0;i<slots;i++)con(`item replace block ${at} container.${i} with minecraft:${item} ${n}`)};
(async()=>{const b=await new Promise(r=>{const b=m.createBot({host:'127.0.0.1',port:PORT,username:'Hop',auth:'offline',version:'1.21.11'});b.once('spawn',()=>r(b))});await s(2500);
 con('op Hop');con('gamemode creative Hop');con('tp Hop 200 -50 200');con('minecraft:tp Hop 200 -50 200');await s(2500);con('fill 190 -60 190 215 -45 215 air');con('fill 190 -61 190 215 -61 215 stone');await s(800);
 // 1) chain: chest -> 2 hoppers -> chest, 10 stacks
 con('setblock 200 -57 200 chest');con('setblock 200 -58 200 hopper[facing=down]');con('setblock 200 -59 200 hopper[facing=down]');con('setblock 200 -60 200 chest');await s(300);
 fill('200 -57 200','stone',10);let t0=Date.now();await s(4000);let n=await count('200 -60 200');const secs=(Date.now()-t0)/1000;console.log('after',secs.toFixed(1),'s:',n);ok('about one stack a second',n>=64*(secs-2.2)&&n<=64*(secs+1));
 for(let i=0;i<20&&n<640;i++){await s(1000);n=await count('200 -60 200')}console.log('all after',((Date.now()-t0)/1000).toFixed(1),'s');ok('nothing lost: '+n,n==640&&await count('200 -57 200')==0);
 // 2) mixed single items are not slower than in the normal game (8 ticks each)
 con('setblock 204 -58 200 chest');con('setblock 204 -59 200 hopper[facing=down]');con('setblock 204 -60 200 chest');await s(300);['wooden_sword','stone_sword','iron_sword','golden_sword','diamond_sword','bow','shield','saddle','iron_helmet','iron_boots'].forEach((x,i)=>con(`item replace block 204 -58 200 container.${i} with minecraft:${x}`));await s(5200);n=await count('204 -60 200');ok('10 single items in 5 s: '+n,n==10);
 // 3) item sorter: line of hoppers over a filter for diamonds
 const X=208,Z=200;con(`setblock ${X} -57 ${Z} chest`);con(`setblock ${X} -58 ${Z} hopper[facing=east]`);con(`setblock ${X+1} -58 ${Z} chest`);
 con(`setblock ${X} -59 ${Z} hopper[facing=south]`);con(`setblock ${X} -60 ${Z} hopper[facing=down]`);
 await s(200);
 // the classic sorter: comparator reads the filter hopper, three wires, repeater, torch locks the hopper below
 con(`fill ${X} -62 ${Z} ${X} -62 ${Z+4} stone`);con(`setblock ${X} -61 ${Z} chest`);
 for(const [y,z] of [[-60,1],[-60,2],[-60,3],[-61,4],[-61,2]])con(`setblock ${X} ${y} ${Z+z} stone`);
 con(`setblock ${X} -61 ${Z+3} repeater[facing=south]`);con(`setblock ${X} -61 ${Z+1} redstone_wall_torch[facing=north]`);
 con(`setblock ${X} -59 ${Z+1} comparator[facing=north]`);con(`setblock ${X} -59 ${Z+2} redstone_wire`);con(`setblock ${X} -59 ${Z+3} redstone_wire`);con(`setblock ${X} -60 ${Z+4} redstone_wire`);await s(500);
 ['0','1','2','3','4'].forEach(i=>con(`item replace block ${X} -59 ${Z} container.${i} with minecraft:${i=='0'?'diamond 41':'stick 1'}`));await s(500);
 console.log('sorter blocks',(await ask(`data get block ${X} -60 ${Z}`)).slice(-160).trim());
 for(let i=0;i<12;i++)con(`item replace block ${X} -57 ${Z} container.${i} with minecraft:${i%2?'diamond':'dirt'} 64`);
 await s(+(process.env.WAIT||30000));const right=await count(`${X} -61 ${Z}`,'diamond')+await count(`${X} -60 ${Z}`,'diamond')+await count(`${X} -59 ${Z}`,'diamond')-41,wrong=await count(`${X} -61 ${Z}`,'dirt'),past=await count(`${X+1} -58 ${Z}`,'diamond'),dirt=await count(`${X+1} -58 ${Z}`,'dirt');
 console.log('diamonds sorted',right,'past the filter',past,'dirt in the diamonds',wrong,'dirt at the end',dirt,'left',await count(`${X} -57 ${Z}`));ok('sorter: no dirt in the diamonds',wrong==0);ok('sorter: no diamond past the filter',past==0&&right>0);
 console.log((await ask('chickenfarms stats')).slice(0,600));
 console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail)})();
