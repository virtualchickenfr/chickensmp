const mf=require('mineflayer'),fs=require('fs'),{execSync}=require('child_process');
const D='/home/claude/srv-wl/';const cmd=c=>fs.appendFileSync(D+'server.in',c+'\n');const w=ms=>new Promise(r=>setTimeout(r,ms));
let bad=0;const ok=(c,m)=>{console.log((c?'ok   ':'FAIL ')+m);if(!c)bad++};
const b=mf.createBot({host:'127.0.0.1',port:25599,username:'Tester',version:'1.21.11'});
let chat=[];b.on('message',(m,p)=>{chat.push(p+':'+m.toString())});b.on('kicked',r=>{console.log('kick',r);process.exit(1)});b.on('error',e=>console.log(e));
const bal=async()=>{chat=[];const a=fs.readFileSync(D+'server.log','utf8').length;cmd('papi parse Tester %vault_eco_balance%');await w(700);return fs.readFileSync(D+'server.log','utf8').slice(a).trim()};
const inv=()=>b.inventory.items().map(i=>i.name+'x'+i.count).join(' ')||'-';
async function open(c){let win=null;b.once('windowOpen',x=>win=x);b.chat(c);for(let i=0;i<30&&!win;i++)await w(100);return win}
async function put(win){const inS=win.slots.map((s,i)=>s&&i>=win.inventoryStart?i:-1).filter(i=>i>=0);for(const i of inS){await b.clickWindow(i,0,1);await w(150)}}
(async()=>{await new Promise(r=>b.once('spawn',r));await w(4000);cmd('op Tester');cmd('gamemode survival Tester');cmd('clear Tester');await w(500);

 cmd('fish give Tester fish silver_dace 5');cmd('fish give Tester fish mudskipper 2');cmd('minecraft:give Tester wheat 10');cmd('minecraft:give Tester cod 3');cmd('minecraft:give Tester bedrock 1');cmd('minecraft:give Tester sugar_cane 4');await w(1200);console.log('inv',inv());
 b.on('packet',()=>{});
 let win=await open('/sell');await put(win);await w(300);
 b._client.once('window_items',()=>{});
 const f=win.slots.find(s=>s&&JSON.stringify(s).includes('tidal'));console.log(JSON.stringify(f&&f.components&&f.components.filter(c=>c.type=='lore')).slice(0,1500));
 chat=[];b.closeWindow(win);await w(1200);console.log(chat);console.log('inv after',inv());
 ok(chat.some(c=>/950/.test(c)),'fish 5x150+2x100 = 950');ok(chat.some(c=>/7[.,]?8/.test(c)),'wheat 5400 + cane 2400 + cod 18 = 7818');ok(inv()=='bedrockx1'||inv()=='-','inv '+inv());
 // fish inside a shulker box
 cmd('clear Tester');cmd('minecraft:give Tester shulker_box 1');cmd('fish give Tester fish silver_dace 3');await w(800);
 const y=Math.floor(b.entity.position.y);const P=b.entity.position.floored();cmd(`minecraft:setblock ${P.x+1} ${y} ${P.z} shulker_box`);await w(600);
 const sw=await new Promise(r=>{b.once('windowOpen',r);b.activateBlock(b.blockAt(P.offset(1,0,0)))});await put(sw);b.closeWindow(sw);await w(300);
 cmd('clear Tester');cmd('gamemode survival Tester');await w(300);await b.dig(b.blockAt(P.offset(1,0,0)));await w(1500);console.log('inv',inv(),JSON.stringify(b.inventory.items().map(i=>i.components&&i.components.map(c=>c.type))));
 win=await open('/sell');await put(win);chat=[];b.closeWindow(win);await w(1200);console.log(chat,'inv after',inv());
 console.log(fs.readFileSync(D+'server.log','utf8').split('\n').filter(l=>/ERROR|Exception|FishSell/.test(l)).slice(-5).join('\n'));
 console.log(bad?bad+' FAILED':'ALL PASSED');b.quit();process.exit(0)})();
