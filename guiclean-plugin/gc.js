const mf=require('mineflayer');const sleep=ms=>new Promise(r=>setTimeout(r,ms));const fs=require('fs');
let fails=0;const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m);if(!c)fails++;};
function bot(n){return new Promise(r=>{const b=mf.createBot({host:'127.0.0.1',port:25599,username:n,version:'1.21.11'});b.once('spawn',()=>r(b));});}
(async()=>{
  const a=await bot('Alpha');await sleep(800);fs.appendFileSync('server.in','op Alpha\n');await sleep(1200);
  a.chat('/nick');await sleep(1500);
  const w=a.currentWindow; ok(!!w,'menu open');
  const top=w.slots.slice(0,w.inventoryStart);
  const panes=top.filter(i=>i&&/glass_pane/.test(i.name)).length, items=top.filter(i=>i).map(i=>i.name);
  ok(panes===0,'no panes visible ('+panes+')'); ok(items.includes('name_tag')&&items.includes('barrier'),'buttons still there: '+items.length);
  await a.clickWindow(1,0,0);await sleep(600); ok(a.currentWindow===w||!!a.currentWindow,'clicking empty filler slot keeps menu');
  const it=a.inventory.items().map(i=>i.name); ok(!it.some(n=>/glass/.test(n)),'no pane taken: '+it);
  fs.appendFileSync('server.in','guiclean off\n');await sleep(500);a.closeWindow(a.currentWindow);await sleep(300);a.chat('/nick');await sleep(1500);
  ok(a.currentWindow.slots.slice(0,45).filter(i=>i&&/glass_pane/.test(i.name)).length>0,'off -> panes back');
  fs.appendFileSync('server.in','guiclean on\n');
  console.log(fails?'FAILED '+fails:'ALL PASSED');process.exit(0);})();
