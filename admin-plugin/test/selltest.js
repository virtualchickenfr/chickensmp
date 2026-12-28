// Sell axe on a server with EconomyCore. Run in the server folder (server.in / server.log), port 25599.
const mineflayer=require('mineflayer'),{Vec3}=require('vec3'),fs=require('fs');const sleep=ms=>new Promise(r=>setTimeout(r,ms));let fail=0;const ok=(c,m)=>{console.log((c?'PASS ':'FAIL ')+m);if(!c)fail++;};
const con=c=>fs.appendFileSync('server.in',c+'\n');const log=()=>fs.readFileSync('server.log','utf8').replace(/\x1b\[[0-9;]*m/g,'');const ask=async(c,ms=900)=>{const n=log().length;con(c);await sleep(ms);return log().slice(n);};
const N='SellBot'+Math.floor(Math.random()*999);const b=mineflayer.createBot({host:'127.0.0.1',port:25599,username:N,auth:'offline',version:'1.21.11'});const msgs=[];b.on('messagestr',m=>msgs.push(m));b._client.on('packet',(d,m)=>{if(m.name==='action_bar')msgs.push('BAR '+JSON.stringify(d));});b.on('error',e=>console.log(e));b.on('kicked',r=>console.log('KICK',JSON.stringify(r)));
b.once('spawn',async()=>{try{b.digTime=()=>700;for(let i=0;i<14;i++){await sleep(1000);if(b.currentWindow)b.closeWindow(b.currentWindow);}
 con('minecraft:gamemode survival '+N);con('minecraft:clear '+N);con(`execute at ${N} run fill ~-3 ~ ~-3 ~8 ~5 ~8 air`);await sleep(1500);con(`admin give ${N} tool sellaxe 1`);await sleep(1500);console.log(b.inventory.items().map(i=>i.name).join(),!!b.currentWindow);
 const inv=await ask(`data get entity ${N} Inventory`);ok(/golden_axe/.test(inv)&&/sellaxe/.test(inv),'got the axe');console.log(inv.slice(0,1500));b.setQuickBarSlot(0);await sleep(300);
 const p=b.entity.position.floored(),c=[p.x+2,p.y,p.z],at=c.join(' ');const O=`execute in minecraft:overworld run `;const W=b.game.dimension;const E=`execute at ${N} run `;
 const bal=async()=>{const n=msgs.length;b.chat('/money');await sleep(900);const m=msgs.slice(n).join(' ').match(/\$([\d.,]+)([KM]?)/);return m?parseFloat(m[1].replace(/,/g,''))*({K:1e3,M:1e6}[m[2]]||1):NaN;};
 const put=async(s,i)=>con(E+`item replace block ${at} container.${s} with ${i}`);const cnt=async()=>{const r=await ask(E+`data get block ${at} Items`,1000);return (r.match(/id: "/g)||[]).length+' '+((r.match(/id: "minecraft:(\w+)"/g)||[]).join(','));};
 const dig=async()=>{await b.lookAt(new Vec3(c[0]+.5,c[1]+.5,c[2]+.5),true);try{await b.dig(b.blockAt(new Vec3(...c)),true,'ignore');}catch(e){console.log('dig',e.message);}await sleep(900);};
 con(E+`setblock ${at} chest`);await sleep(600);await put(0,'minecraft:wheat 64');await put(1,'minecraft:diamond 3');await put(2,'minecraft:diamond_sword[enchantments={sharpness:5}]');await put(3,"minecraft:diamond[custom_name='\"Mine\"']");await put(4,'minecraft:iron_sword[damage=20]');await put(26,'minecraft:wheat 10');await sleep(900);
 const b0=await bal();msgs.length=0;await dig();const b1=await bal();console.log('Geld',b0,'->',b1);console.log(msgs.join(' | '));
 ok(b1>b0,'money paid');ok(b.blockAt(new Vec3(...c)).name==='chest','the chest stays');const r=await cnt();console.log(r);ok(/^2 /.test(r)&&/diamond_sword/.test(r),'enchanted and named items stay');
 const n=await cnt();msgs.length=0;await dig();ok(msgs.some(m=>/can be sold/.test(m)),'nothing more to sell '+msgs);ok(await bal()===b1,'no money twice');
 // Doppelkiste
 con(E+`setblock ${at} air`);await sleep(300);con(E+`setblock ${c[0]} ${c[1]} ${c[2]} chest[facing=west,type=right]`);con(E+`setblock ${c[0]} ${c[1]} ${c[2]+1} chest[facing=west,type=left]`);con(E+`setblock ${c[0]} ${c[1]} ${c[2]-1} air`);await sleep(600);await put(0,'minecraft:wheat 64');con(E+`item replace block ${c[0]} ${c[1]} ${c[2]+1} container.5 with minecraft:wheat 64`);await sleep(700);msgs.length=0;await dig();console.log(msgs.join(' | '));ok(msgs.some(m=>/Sold 128/.test(m)),'double chest: both halves');
 // Fass, leer
 con(E+`setblock ${c[0]} ${c[1]} ${c[2]+1} air`);con(E+`setblock ${at} barrel`);await sleep(600);await put(3,'minecraft:sugar_cane 32');await sleep(600);msgs.length=0;await dig();ok(msgs.some(m=>/Sold 32/.test(m)),'barrel');msgs.length=0;await dig();ok(msgs.some(m=>/empty/.test(m)),'empty: message '+msgs);
 // schleichen = abbauen
 b.setControlState('sneak',true);await sleep(500);await dig();ok(b.blockAt(new Vec3(...c)).name==='air','sneaking breaks it');b.setControlState('sneak',false);
 // Loot-Kiste und normaler Block
 con(E+`setblock ${at} chest{LootTable:"minecraft:chests/simple_dungeon"}`);await sleep(600);await dig();ok(b.blockAt(new Vec3(...c)).name==='air','unopened loot chest breaks normally');
 con(E+`setblock ${at} oak_planks`);await sleep(500);await dig();ok(b.blockAt(new Vec3(...c)).name==='air','other blocks as usual');
 }catch(e){console.log(e);fail++;}console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail?1:0);});
