const mf=require('mineflayer');const sleep=ms=>new Promise(r=>setTimeout(r,ms));const fs=require('fs');
let fails=0;const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m);if(!c)fails++;};
function bot(n){return new Promise(r=>{const b=mf.createBot({host:'127.0.0.1',port:25599,username:n,version:'1.21.11'});b.once('spawn',()=>r(b));});}
const cmd=c=>fs.appendFileSync('/home/claude/srv-ev/server.in',c+'\n');
const disp=b=>Object.values(b.entities).filter(e=>e.name==='text_display');
(async()=>{
  const a=await bot('Alpha');await sleep(800);const b=await bot('Bravo');await sleep(1000);
  cmd('nick Bravo Tester');cmd('tp Bravo Alpha');await sleep(3000);
  let d=disp(a)[0]; ok(!!d,'tag visible to Alpha');
  ok(d && d.vehicle && d.vehicle.username==='Bravo','client sees tag riding Bravo');
  ok(disp(b).length===0,'Bravo does not see own tag');
  cmd('apitp Bravo 30 100 30');await sleep(2000);
  ok(Math.abs(b.entity.position.x-30)<1,'API teleport works: '+b.entity.position);
  cmd('apitp Alpha 31 100 31');await sleep(3000);
  d=disp(a)[0]; ok(d && d.vehicle && d.vehicle.username==='Bravo','still riding after teleports');
  cmd('apitp Bravo 32 100 31');await sleep(2000);
  ok(Math.abs(b.entity.position.x-32)<1,'2nd API teleport works');
  cmd('execute in minecraft:the_nether run tp Bravo 0 100 0');await sleep(3000);
  cmd('execute in minecraft:overworld run tp Bravo Alpha');await sleep(3500);
  d=disp(a)[0]; ok(d && d.vehicle && d.vehicle.username==='Bravo','riding after world change');
  cmd('nick Bravo off');await sleep(2000);ok(disp(a).length===0,'removed on nick off');
  console.log(fails?'FAILED '+fails:'ALL PASSED');process.exit(0);})();
