const mf=require('mineflayer');const sleep=ms=>new Promise(r=>setTimeout(r,ms));const fs=require('fs');
let fails=0;const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m);if(!c)fails++;};
function bot(n){return new Promise(r=>{const b=mf.createBot({host:'127.0.0.1',port:25599,username:n,version:'1.21.11'});b.once('spawn',()=>r(b));});}
const cmd=c=>fs.appendFileSync('server.in',c+'\n');
const disp=b=>Object.values(b.entities).filter(e=>e.name==='text_display');
(async()=>{
  const a=await bot('Alpha');await sleep(800);const b=await bot('Bravo');await sleep(1000);
  cmd('nick Bravo Tester');cmd('tp Bravo Alpha');await sleep(3000);
  let d=disp(a)[0]; ok(!!d,'tag visible');
  ok(d && d.vehicle && d.vehicle.username==='Bravo','tag rides Bravo (vehicle='+(d&&d.vehicle&&d.vehicle.username)+')');
  const y0=b.entity.position.clone();
  cmd('tp Bravo 50 100 50');await sleep(2000);
  ok(Math.abs(b.entity.position.x-50)<1,'teleport works with tag: '+b.entity.position);
  cmd('tp Bravo Alpha');await sleep(2500);
  d=disp(a)[0]; ok(d && d.vehicle && d.vehicle.username==='Bravo','re-mounted after teleport');
  cmd('execute in minecraft:the_nether run tp Bravo 0 100 0');await sleep(3000);
  ok(b.game.dimension.includes('nether'),'world change works: '+b.game.dimension);
  cmd('execute in minecraft:overworld run tp Bravo Alpha');await sleep(3000);
  d=disp(a)[0]; ok(d && d.vehicle && d.vehicle.username==='Bravo','re-mounted after world change');
  console.log(fails?'FAILED '+fails:'ALL PASSED');process.exit(0);})();
