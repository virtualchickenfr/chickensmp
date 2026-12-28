const fs=require('fs'); const mineflayer=require('/home/claude/srv-ev/node_modules/mineflayer'); const {Vec3}=require('/home/claude/srv-ev/node_modules/vec3');
const S=process.argv[2],PH=process.argv[3]; const srv='/home/claude/srv-core'+S; const cons=c=>fs.appendFileSync(srv+'/server.in',c+'\n'); const wait=ms=>new Promise(r=>setTimeout(r,ms));
let rec=[]; const out=[]; const strip=o=>JSON.stringify(o,(k,v)=>typeof v==='bigint'?v.toString():v);
const want=['system_chat','profileless_chat','player_chat','action_bar','set_title_text','set_title_subtitle','open_window','window_items','show_dialog'];
function mk(name){return new Promise((res)=>{const b=mineflayer.createBot({host:'127.0.0.1',port:25599,username:name,version:'1.21.11',auth:'offline'});
 b._client.on('packet',(d,m)=>{if(!want.includes(m.name))return; if(m.name==='open_window')d={t:d.inventoryType,w:d.windowTitle}; if(m.name==='window_items')d={i:d.items}; rec.push(m.name+' '+strip(d));});
 b.on('kicked',r=>{console.log('KICK',name,strip(r));}); b.on('error',e=>console.log(e)); b.once('spawn',()=>res(b));});}
const mark=n=>{out.push('### '+n);rec.forEach(r=>out.push(r));rec=[];};
const inv=b=>b.inventory.slots.filter(Boolean).map(i=>i.slot+' '+i.name+' x'+i.count+' '+strip(i.components||i.nbt)).join('\n');
(async()=>{
 const a=await mk('Anna'); await wait(6000); const c=await mk('Bert'); await wait(8000); mark('join '+PH);
 if(PH==='1'){
  cons('op Anna'); cons('moneymanager add Anna 500000'); cons('shardmanager add Anna 5000'); cons('minecraft:gamemode survival @a'); cons('minecraft:give Anna diamond_sword 1'); cons('minecraft:give Anna dirt 64'); await wait(2500);
  a.setQuickBarSlot(0); console.log(a.inventory.items().map(i=>i.name).join()); const sw=a.inventory.items().find(i=>i.name==='iron_sword'); await a.equip(sw,'hand').catch(e=>console.log(e.message)); await wait(700); mark('vorbereitet');
  a.chat('/sign Best sword'); await wait(1200); mark('sign'); a.chat('/nick Tester'); await wait(1200); mark('nick'); a.chat('hello from the nick'); await wait(1500); mark('chat nick');
  c.chat('welcome'); await wait(1500); mark('welcome'); a.chat('/pay Bert 1000'); await wait(1500); mark('pay');
  a.chat('/daily'); await wait(1200); if(a.currentWindow){ for(let i=0;i<a.currentWindow.inventoryStart;i++){const it=a.currentWindow.slots[i]; if(it&&/minecart|gift|chest|emerald|lime/.test(it.name)){await a.clickWindow(i,0,0).catch(()=>{}); await wait(400); if(!a.currentWindow)break;}} } await wait(800); if(a.currentWindow)a.closeWindow(a.currentWindow); mark('daily claim');
  await wait(500); a.chat('/ec'); await wait(1500); if(a.currentWindow){ const w=a.currentWindow; const d=w.slots.findIndex((x,i)=>i>=w.inventoryStart&&x&&x.name==='cobblestone'); await a.clickWindow(d,0,0); await a.clickWindow(40,0,0).catch(()=>{}); await wait(400); a.closeWindow(w);} await wait(700); mark('enderchest hinein');
  a.chat('/stocks buy 2'); await wait(1500); mark('aktien'); a.chat('/warp x'); cons('gamerule keepInventory false'); cons('minecraft:give Bert stone 5'); await wait(700); rec=[];
  cons('minecraft:tp Bert Anna'); await wait(800); cons('minecraft:damage Bert 100 minecraft:player_attack by Anna'); await wait(2500); mark('kill'); c.respawn&&c.respawn(); await wait(2500); mark('respawn');
  const its=Object.values(a.entities).filter(e=>e.name==='item').map(e=>e.position.floored().toString()); out.push('### items '+its.length);
  a.setQuickBarSlot(0); const p=a.entity.position.floored(); cons('setblock '+(p.x+1)+' '+p.y+' '+p.z+' sugar_cane'); 
 } else {
  for(const x of ['/realname Tester','/daily','/quests','/payhistory','/stocks','/ec','/shareinfo','/codes','/referral','/statues','/antilag status','/sign','/afk','/spawn']){ a.chat(x); await wait(1300); if(a.currentWindow){a.closeWindow(a.currentWindow);await wait(200);} mark(x); }
  a.chat('nick still there'); await wait(1500); mark('chat'); c.chat('gg wp'); await wait(1500); mark('chat bert');
  out.push('### inventar Anna'); out.push('inv '+strip(inv(a))); out.push('### inventar Bert'); out.push('inv '+strip(inv(c)));
  for(const ph of ['%chickennick_name%','%chickennick_plain%','%keyall_timer%','%vault_eco_balance%','%chickenstocks_price%']){} 
  // Todesfall im Void
  cons('minecraft:tp Bert 0 -100 0'); await wait(4000); mark('void'); 
 }
 fs.writeFileSync('/tmp/cmp-'+S+'.txt',out.join('\n')); console.log('Phase',PH,S,'ok',out.length); process.exit(0);
})();
