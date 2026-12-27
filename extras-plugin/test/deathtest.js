// Items of a dead player: 2x2 square, explosion safe. Run in the test server folder (cmd.sh, server.log): node deathtest.js [restart]
const mf=require(process.cwd()+'/node_modules/mineflayer'),fs=require('fs');const sleep=t=>new Promise(r=>setTimeout(r,t));
const cmd=c=>fs.appendFileSync('server.in',c+'\n');
let fails=0;const ok=(n,c,x='')=>{console.log((c?'PASS ':'FAIL ')+n+' '+x);if(!c)fails++};
const log=()=>fs.readFileSync('server.log','utf8').replace(/\x1b\[[0-9;]*m/g,'');
async function items(){const n=log().length;cmd('execute as @e[type=item] run data get entity @s Pos');await sleep(700);
 return [...log().slice(n).matchAll(/entity data: \[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/g)].map(m=>[+m[1],+m[2],+m[3]])}
const inside=(l,x,z)=>l.every(p=>Math.abs(p[0]-x)<=1.01&&Math.abs(p[2]-z)<=1.01);
const span=(l,x,z)=>l.length?`n=${l.length} dx=${Math.max(...l.map(p=>Math.abs(p[0]-x))).toFixed(2)} dz=${Math.max(...l.map(p=>Math.abs(p[2]-z))).toFixed(2)} y=${Math.min(...l.map(p=>p[1])).toFixed(2)}..${Math.max(...l.map(p=>p[1])).toFixed(2)}`:'n=0';
const MATS=['diamond_sword','iron_sword','stone_sword','bow','shield','diamond_helmet','diamond_chestplate','diamond_leggings','diamond_boots','iron_helmet','iron_chestplate','iron_leggings','iron_boots','diamond_pickaxe','iron_pickaxe','stone_pickaxe','diamond_axe','iron_axe','diamond_shovel','trident'];
(async()=>{
 const N='DropBot';
 if(process.argv[2]==='after'){ // second run after a restart: the items are still there and still safe
  const b=mf.createBot({host:'127.0.0.1',port:25599,username:N,version:'1.21.11'});await new Promise(r=>b.once('spawn',r));cmd(`gamemode creative ${N}`);cmd(`execute in minecraft:overworld run tp ${N} 1000.5 153 1004.5`);await sleep(4000);
  let l=await items();ok('after restart: items there',l.length===20,span(l,1000.5,1000.5));
  cmd('execute in minecraft:overworld run summon tnt 1000.5 151 1000.5 {fuse:1}');await sleep(1500);l=await items();
  ok('after restart: TNT does nothing',l.length===20&&inside(l,1000.5,1000.5),span(l,1000.5,1000.5));
  console.log(fails?fails+' FAILED':'ALL PASSED');b.quit();await sleep(300);process.exit(fails?1:0)}
 const b=mf.createBot({host:'127.0.0.1',port:25599,username:N,version:'1.21.11'});b.on('error',e=>console.log(e.message));await new Promise(r=>b.once('spawn',r));await sleep(1500);
 cmd('gamerule keepInventory false');cmd('gamerule keep_inventory false');cmd('execute in minecraft:overworld run forceload add 990 990 1010 1010');await sleep(2500);
 async function die(x,y,z,setup=[]){
  cmd('kill @e[type=item]');cmd('execute in minecraft:overworld run fill 985 145 985 1015 165 1015 air');cmd('execute in minecraft:overworld run fill 990 150 990 1010 150 1010 obsidian');
  for(const s of setup)cmd('execute in minecraft:overworld run '+s);
  cmd(`gamemode survival ${N}`);cmd(`clear ${N}`);cmd(`execute in minecraft:overworld run tp ${N} ${x} ${y} ${z}`);await sleep(1500);
  for(const m of MATS)cmd(`give ${N} ${m} 1`);await sleep(700);cmd(`kill ${N}`);await sleep(2500);b.respawn&&0;return items()}
 let l=await die(1000.5,151,1000.5);
 ok('flat: 20 stacks in 2x2',l.length===20&&inside(l,1000.5,1000.5),span(l,1000.5,1000.5));
 // corner with 1 block thick walls
 l=await die(1000.3,151,1000.3,['fill 999 151 995 999 154 1005 obsidian','fill 995 151 999 1005 154 999 obsidian']);
 ok('corner: nothing behind the walls',l.length===20&&l.every(p=>p[0]>1000&&p[2]>1000),span(l,1000.3,1000.3));
 // edge of the platform: nothing falls down
 l=await die(1010.8,151,1000.5);
 ok('edge: nothing falls into the hole',l.length===20&&l.every(p=>p[1]>=150.9),span(l,1010.8,1000.5));
 // half slab floor
 l=await die(1000.5,151.5,1000.5,['fill 995 151 995 1005 151 1005 stone_slab']);
 ok('slab: spread out',l.length===20&&inside(l,1000.5,1000.5)&&new Set(l.map(p=>p[0].toFixed(1))).size>2,span(l,1000.5,1000.5));
 l=await die(1000.5,151,1000.5);
 const boom=async(n,c,k=1)=>{for(let i=0;i<k;i++){cmd('execute in minecraft:overworld run '+c);await sleep(350)}
  let worst=0;for(let i=0;i<3;i++){l=await items();worst=Math.max(worst,...l.map(p=>p[1]))}
  ok(n,l.length===20&&inside(l,1000.5,1000.5)&&worst<152,span(l,1000.5,1000.5)+' top='+worst.toFixed(2))};
 await boom('TNT x5','summon tnt 1001.2 151 1000.5 {fuse:1}',5);
 await boom('creeper','summon creeper 1000.5 151 1002.5 {Fuse:1,ignited:1b,ExplosionRadius:6b}',2);
 for(let i=0;i<3;i++){cmd('execute in minecraft:overworld run summon end_crystal 1002.5 151 1000.5');await sleep(200);cmd('execute in minecraft:overworld run damage @e[type=end_crystal,limit=1] 5 minecraft:player_attack')}
 await boom('end crystals','say x');
 await boom('wind charges','summon wind_charge 1000.5 151.6 1000.2 {Motion:[0d,-1d,0d],acceleration_power:0.1}',4);
 await boom('breeze wind charges','summon breeze_wind_charge 1001.5 151.8 1000.5 {Motion:[0d,-1d,0d],acceleration_power:0.1}',3);
 // items that were just thrown are still normal
 cmd('execute in minecraft:overworld run summon item 1006.5 151 1006.5 {Item:{id:"minecraft:dirt",count:1}}');await sleep(300);
 cmd('execute in minecraft:overworld run summon tnt 1006.5 151 1006.5 {fuse:1}');await sleep(1200);l=await items();
 ok('normal items still explode',l.length===20,span(l,1000.5,1000.5));
 // pick up
 const e=log().split('\n').filter(x=>/Extras/.test(x)&&/(ERROR|WARN|Exception)/.test(x));ok('no errors',e.length===0,e.slice(0,3).join(' | '));
 cmd('save-all flush');await sleep(1500);
 console.log(fails?fails+' FAILED':'ALL PASSED');b.quit();await sleep(300);process.exit(fails?1:0)})();
