// needs a Paper server with PlaceholderAPI + packetevents; IN = console pipe, EXP = expansions folder, JAR = built jar
const m=require('mineflayer'),fs=require('fs');const s=t=>new Promise(r=>setTimeout(r,t));
const {IN,EXP,JAR,PORT=25597}=process.env;const con=c=>fs.appendFileSync(IN,c+'\n');
(async()=>{let fail=0;const ok=(n,v)=>{console.log(v?'ok  ':'FAIL',n);if(!v)fail++};
 const b=m.createBot({host:'127.0.0.1',port:+PORT,username:'AdvBot',auth:'offline',version:'1.21.11'});
 let flags=[],chat=[];b._client.on('raw.advancements',x=>flags.push(x[x.length-1]));b.on('messagestr',t=>chat.push(t));b.on('kicked',e=>console.log('kicked',e));
 await new Promise(r=>b.once('spawn',r));await s(2000);
 con('minecraft:advancement revoke AdvBot everything');con('execute in minecraft:overworld run gamerule show_advancement_messages true');await s(1500);
 flags=[];chat=[];con('minecraft:advancement grant AdvBot only minecraft:story/mine_stone');await s(1500);
 ok('before: pop-up allowed '+flags,flags.includes(1));ok('before: chat message',chat.some(t=>/advancement/.test(t)));
 fs.copyFileSync(JAR,EXP+'/ChickenNoAdvancementsExpansion.jar');con('papi reload');await s(5000);
 flags=[];chat=[];con('minecraft:advancement grant AdvBot only minecraft:story/upgrade_tools');con('minecraft:advancement grant AdvBot only minecraft:story/smelt_iron');await s(1500);
 ok('after: packets arrive, no pop-up '+flags,flags.length>0&&!flags.includes(1));ok('after: no chat message',!chat.some(t=>/advancement/.test(t)&&/AdvBot has/.test(t)));
 con('papi reload');await s(4000);flags=[];con('minecraft:advancement grant AdvBot only minecraft:story/lava_bucket');await s(1500);
 ok('after a second reload '+flags,flags.length>0&&!flags.includes(1));ok('still connected',!!b.entity);
 console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail)})();
