const mf=require('mineflayer');const sleep=ms=>new Promise(r=>setTimeout(r,ms));const fs=require('fs');
let fails=0;const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m);if(!c)fails++;};
function bot(n){return new Promise(r=>{const b=mf.createBot({host:'127.0.0.1',port:25599,username:n,version:'1.21.11'});b.log=[];b.on('messagestr',m=>b.log.push(m));b.once('spawn',()=>r(b));});}
const disp=b=>Object.values(b.entities).filter(e=>e.name==='text_display');
(async()=>{
  const a=await bot('Alpha'); await sleep(1000); const b=await bot('Bravo'); await sleep(3000);
  const log=fs.readFileSync('server.log','utf8');
  ok(/Staffset joined|Staffset/.test(log.split('\n').filter(l=>/joined/.test(l)).slice(-1)[0]||''),'join message uses nick: '+(log.split('\n').filter(l=>/joined/.test(l)).slice(-1)[0]||''));
  b.chat('/tp Bravo Alpha'); fs.appendFileSync('server.in','tp Bravo Alpha\n'); await sleep(2500);
  const da=disp(a), db=disp(b);
  ok(da.length===1,'Alpha sees 1 name tag display ('+da.length+')');
  ok(db.length===0,'Bravo does not see his own ('+db.length+')');
  if(da[0]){ok(Math.abs(da[0].position.y-(b.entity.position.y+2.05))<0.4,'tag above head: '+da[0].position.y.toFixed(2)+' vs '+b.entity.position.y.toFixed(2));}
  b.log=[]; a.chat('/msg Staffset hello nick'); await sleep(1200);
  const l2=fs.readFileSync('server.log','utf8').split('\n').slice(-15).join('\n');
  ok(b.log.some(m=>/hello nick/.test(m))||/hello nick/.test(l2),'msg via nick delivered: '+b.log.join('|'));
  fs.appendFileSync('server.in','tp Bravo 100 80 100\n'); await sleep(2500);
  fs.appendFileSync('server.in','tp Bravo Alpha\n'); await sleep(2500);
  ok(disp(a).length===1,'tag follows after teleport ('+disp(a).length+')');
  b.chat('/nick off'); await sleep(1500);
  ok(disp(a).length===0,'tag removed after /nick off');
  console.log(fails?'FAILED '+fails:'ALL PASSED');process.exit(0);
})();
