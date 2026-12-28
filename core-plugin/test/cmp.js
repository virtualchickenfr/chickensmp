// node cmp.js <A|B>: fuehrt alle Befehle der Module aus und schreibt auf, was der Spieler sieht
const fs=require('fs'); const mineflayer=require('/home/claude/srv-ev/node_modules/mineflayer');
const S=process.argv[2]; const srv='/home/claude/srv-core'+S; const cons=c=>fs.appendFileSync(srv+'/server.in',c+'\n');
const wait=ms=>new Promise(r=>setTimeout(r,ms));
const labels=fs.readFileSync('/home/claude/mainwt/core-plugin/commands.txt','utf8').trim().split('\n').map(l=>l.split(' '));
const owners={}; labels.forEach(([l,o])=>(owners[o]=owners[o]||[]).push(l)); const Y=require('child_process').execSync('for m in $(cat /home/claude/core/mods.txt); do sed -n "/^commands:/,/^[a-z]/p" /home/claude/core/x/$m/plugin.yml | grep -oE "^  [a-zA-Z]+:"; done').toString(); const first=new Set(Y.split('\n').map(x=>x.trim().replace(':','').toLowerCase()));
const skip=/restart|^stop/i; let rec=[]; const out=[];
const strip=o=>JSON.stringify(o,(k,v)=>typeof v==='bigint'?v.toString():v&&v.type==='Buffer'?'buf':v);
function mk(name){return new Promise((res,rej)=>{const b=mineflayer.createBot({host:'127.0.0.1',port:25599,username:name,version:'1.21.11',auth:'offline'});
 b._client.on('packet',(d,m)=>{ if(['system_chat','profileless_chat','player_chat','action_bar','set_title_text','set_title_subtitle','open_window','window_items','show_dialog','sound_effect','set_slot','boss_bar'].includes(m.name)){ if(m.name==='sound_effect')d={s:d.sound}; if(m.name==='set_slot'&&d.windowId===0)return; if(m.name==='open_window')d={t:d.inventoryType,w:d.windowTitle}; if(m.name==='window_items')d={i:d.items}; if(m.name==='boss_bar')return; rec.push(m.name+' '+strip(d)); }});
 b.once('spawn',()=>res(b)); b.on('kicked',r=>{console.log('KICK',strip(r));process.exit(2)}); b.on('error',rej);});}
async function run(b,who,cmd){ rec=[]; b.chat(cmd); await wait(450); out.push('### '+who+' '+cmd); rec.forEach(r=>out.push(r)); if(b.currentWindow){ try{b.closeWindow(b.currentWindow)}catch(e){} await wait(150);} }
(async()=>{
 const p=await mk('PlayerOne'); await wait(9000); p.on('error',()=>{});
 for(const [l,o] of labels){ if(skip.test(l))continue; await run(p,'player','/'+l); }
 // Tab
 const t=[]; for(const [l] of labels){ try{ const r=await Promise.race([p.tabComplete('/'+l+' '),wait(1500).then(()=>['timeout'])]); t.push('TAB player '+l+' '+strip(r.map(x=>x.match||x))); }catch(e){t.push('TAB player '+l+' ERR');} }
 cons('op PlayerOne'); await wait(1500);
 for(const [l,o] of labels){ if(skip.test(l))continue; await run(p,'op','/'+l); if(first.has(l))for(const a of ['help','status','list','info','reload','PlayerOne'])if(!/tpall|cutscene/.test(l)) await run(p,'op','/'+l+' '+a); }
 for(const [l] of labels){ try{ const r=await Promise.race([p.tabComplete('/'+l+' '),wait(1500).then(()=>['timeout'])]); t.push('TAB op '+l+' '+strip(r.map(x=>x.match||x))); }catch(e){t.push('TAB op '+l+' ERR');} }
 cons('deop PlayerOne'); await wait(500); rec=[]; for(const m of ['hello there','gg','test :heart: <3']){p.chat(m); await wait(1200);} out.push('### chat'); rec.forEach(r=>out.push(r));
 fs.writeFileSync('/tmp/cmp-'+S+'.txt',out.concat(t).join('\n')); console.log('fertig',out.length,t.length); p.end(); process.exit(0);
})().catch(e=>{console.log(e);process.exit(1)});
