// Paper server + PlaceholderAPI (+ ChickenSMPFarms) in SRV; MODE=off measures the normal game with the same checks
const m=require('mineflayer'),fs=require('fs');const s=t=>new Promise(r=>setTimeout(r,t));
const D=process.env.SRV||'/tmp/srvo',PORT=+(process.env.PORT||25597),OFF=process.env.MODE==='off',E=D+'/plugins/PlaceholderAPI/expansions/ChickenHopperSleepExpansion.jar';
const con=c=>fs.appendFileSync(D+'/in',c+'\n');const log=()=>fs.readFileSync(D+'/out.log','utf8').replace(/\x1b\[[0-9;]*m/g,'');
const ask=async(c,w=200)=>{const n=log().length;con(c);await s(w);return log().slice(n)};
let fail=0;const ok=(n,v)=>{console.log(v?'ok  ':'FAIL',n);if(!v)fail++};
const count=async(at)=>{let n=0;for(const x of (await ask(`data get block ${at} Items`)).matchAll(/count: (\d+)/g))n+=+x[1];return n};
const state=async()=>((await ask('papi parse Hop st:%chickenhoppersleep_state%',300)).match(/st:.*?world: (\d+) asleep, (\d+) woken, (\d+) ticking/)||[]).slice(1).map(Number);
const mspt=async()=>{await s(11000);return +((await ask('mspt',400)).match(/[\d.]+\/[\d.]+\/[\d.]+, ([\d.]+)\//)||[])[1]};
(async()=>{fs.rmSync(E,{force:true});con('papi reload');await s(2500);
 const b=await new Promise(r=>{const b=m.createBot({host:'127.0.0.1',port:PORT,username:'Hop',auth:'offline',version:'1.21.11'});b.once('spawn',()=>r(b))});await s(2500);
 con('op Hop');con('gamemode creative Hop');con('minecraft:tp Hop 600 -40 600');await s(3000);
 con('fill 580 -61 580 640 -61 640 stone');con('fill 580 -60 580 640 -40 640 air');await s(1500);
 // the farm: 14,400 empty hoppers in 4 layers, one under stone, one under farmland height blocks
 for(let y=0;y<4;y++){con(`fill 580 ${-60+y*2} 580 639 ${-60+y*2} 639 hopper[facing=north]`);con(`fill 580 ${-59+y*2} 580 639 ${-59+y*2} 639 ${y%2?'dirt_path':'stone'}`);await s(900)}
 await s(6000);const before=await mspt();
 if(!OFF){fs.copyFileSync(__dirname+'/../target/ChickenHopperSleepExpansion.jar',E);con('papi reload');await s(16000)}
 const after=await mspt();console.log('mspt with 14,400 idle hoppers:',before,'->',after,'state',await state());
 if(!OFF){const t=await state();ok('they sleep: '+t,t[0]>14000&&t[2]<400)}
 con('fill 580 -52 580 639 -52 639 air');con('fill 595 -53 595 630 -60 630 air');await s(1500); // room for the checks, 1,000s of sleeping hoppers broken
 if(!OFF){const t=await state();ok('broken ones are forgotten: '+t,t[0]>8000&&t[0]<10500)}
 con('fill 595 -61 595 630 -61 630 stone');await s(300);
 // 1 chain of 6 hoppers to a chest, asleep
 con('setblock 598 -58 600 chest');con('setblock 598 -59 600 hopper[facing=east]');for(let x=599;x<604;x++)con(`setblock ${x} -59 600 hopper[facing=east]`);con('setblock 604 -59 600 chest');
 // 2 water stream that passes one hopper, 3 chest minecart that passes one hopper, 4 open hopper, 5 clock
 con('fill 597 -59 607 611 -58 609 glass');con('fill 598 -58 608 610 -58 608 air');con('setblock 604 -59 608 hopper[facing=down]');con('setblock 604 -60 608 chest');
 con('fill 598 -60 614 612 -60 614 stone');con('fill 598 -59 614 612 -59 614 rail[shape=east_west]');con('setblock 605 -60 614 hopper[facing=down]');con('setblock 605 -61 614 chest');
 con('setblock 598 -59 620 hopper[facing=down]');con('setblock 598 -60 620 chest');
 con('setblock 604 -60 620 hopper[facing=east]');con('setblock 605 -60 620 hopper[facing=west]');con('item replace block 604 -60 620 container.0 with stone 1');
 con('setblock 610 -59 620 furnace');con('setblock 610 -60 620 hopper[facing=east]');con('setblock 611 -60 620 chest');
 await s(OFF?1000:16000);if(!OFF)console.log('state',await state());
 con('item replace block 598 -58 600 container.0 with diamond 1');let t0=Date.now();while(Date.now()-t0<15000&&await count('604 -59 600')<1)await s(50);console.log('1 item through 6 hoppers:',((Date.now()-t0)/1000).toFixed(1),'s');ok('chain',await count('604 -59 600')==1);
 // covered chain: stone above every hopper, and a block that is taken away again
 con('fill 599 -58 600 603 -58 600 stone');await s(OFF?500:16000);con('item replace block 598 -58 600 container.0 with diamond 1');t0=Date.now();while(Date.now()-t0<15000&&await count('604 -59 600')<2)await s(50);console.log('the same below stone:',((Date.now()-t0)/1000).toFixed(1),'s');ok('covered chain',await count('604 -59 600')==2);
 con('setblock 601 -58 600 air');await s(300);con('summon item 601.5 -57.8 600.5 {Item:{id:"minecraft:diamond",count:1}}');await s(5000);ok('item into an uncovered one: '+await count('604 -59 600'),await count('604 -59 600')==3);
 con('setblock 598 -58 608 water');await s(4000);for(let i=0;i<5;i++){con(`summon item 599 -57.5 608.5 {Item:{id:"minecraft:emerald",count:1},PickupDelay:32767}`);await s(i==0?9000:2500)}await s(2500);console.log('water:',await count('604 -60 608'),'of 5');ok('items in a stream are caught',await count('604 -60 608')==5);
 for(let i=0;i<3;i++){con('summon chest_minecart 599.5 -58.9 614.5 {Motion:[1.0,0.0,0.0],Items:[{Slot:0b,id:"minecraft:gold_ingot",count:64}]}');await s(2500);console.log('minecart pass',i+1,'->',await count('605 -61 614'));con('kill @e[type=chest_minecart]');con('kill @e[type=item]');await s(7000)}
 const g=await count('605 -61 614');ok('a passing minecart gives items: '+g,g>=3);
 con('summon item 598.5 -57 620.5 {Item:{id:"minecraft:apple",count:3}}');t0=Date.now();while(Date.now()-t0<6000&&await count('598 -60 620')<3)await s(50);console.log('3 apples thrown in:',((Date.now()-t0)/1000).toFixed(1),'s');ok('open hopper',await count('598 -60 620')==3);
 con('item replace block 610 -59 620 container.2 with iron_ingot 5');t0=Date.now();while(Date.now()-t0<8000&&await count('611 -60 620')<5)await s(50);console.log('5 ingots out of a furnace:',((Date.now()-t0)/1000).toFixed(1),'s');ok('furnace',await count('611 -60 620')==5);
 let sw=0,p='';for(let i=0;i<30;i++){const n=(await count('604 -60 620'))>0?'a':'b';if(p&&n!==p)sw++;p=n}ok('clock still runs, changes seen: '+sw,sw>=4);
 // leaving and coming back
 con('minecraft:tp Hop 3000 100 3000');await s(20000);con('minecraft:tp Hop 600 -40 600');await s(9000);
 con('item replace block 598 -58 600 container.0 with diamond 5');await s(9000);ok('after unloading and loading: '+await count('604 -59 600'),await count('604 -59 600')==8);
 if(!OFF){await s(9000);console.log('state',await state());con('papi reload');await s(1500);const t=await state();ok('reload wakes everybody: '+t,!t.length||t[0]==0);
  fs.rmSync(E);con('papi reload');await s(2000);con('item replace block 598 -58 600 container.0 with diamond 2');await s(8000);ok('without the add-on: '+await count('604 -59 600'),await count('604 -59 600')==10)}
 con('fill 580 -60 580 640 -50 640 air');con('kill @e[type=item]');
 console.log(log().split('\n').filter(x=>/HopperSleep|ConcurrentMod|NullPointer/.test(x)).slice(0,5).join('\n'));console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail)})();
