// Runs in the panel page (built-in browser tab "seed", https://panel.penguhost.com/). Paste, then: await D.check(); await D.write(); await D.jars(); await D.pack(); await D.verify()
window.D=(()=>{
const REF='19ff894d45afdc5a8cb85f2adf3b7c9aabe72bf0',RAW='https://raw.githubusercontent.com/virtualchickenfr/chickensmp/'+REF+'/',DAY='2026-12-22';
const X=()=>decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/)||[])[1]||'');
const SV=window.S||'/api/client/servers/b11147a6';
const call=async(p,o={})=>{const r=await fetch(SV+p,{...o,headers:{Accept:'application/json','X-XSRF-TOKEN':X(),...(o.headers||{})}});if(!r.ok)throw new Error(r.status+' '+p+' '+(await r.text()).slice(0,200));return r;};
const js=(p,m,b)=>call(p,{method:m,headers:{'Content-Type':'application/json'},body:JSON.stringify(b)});
const get=async f=>(await call('/files/contents?file='+encodeURIComponent(f))).text();
const put=(f,t)=>call('/files/write?file='+encodeURIComponent(f),{method:'POST',headers:{'Content-Type':'text/plain'},body:t});
const red=t=>t.replace(/\r\n/g,'\n').split('\n').map(l=>/(password|passwd|secret|token|webhook|api[-_]?key|mongodb(\+srv)?:\/\/|username|license)\s*["']?\s*:/i.test(l)&&!/^\s*#/.test(l)&&!/(%|&#)/.test(l)||/discord(app)?\.com\/api\/webhooks/i.test(l)?l.replace(/:.*/,': "REDACTED"'):l).join('\n');
const sha=async s=>[...new Uint8Array(await crypto.subtle.digest('SHA-1',new TextEncoder().encode(s)))].map(x=>x.toString(16).padStart(2,'0')).join('');
const nap=ms=>new Promise(r=>setTimeout(r,ms));
let CFG,LIVE={},state={};
const merge=(f)=>{const pool={};for(const l of LIVE[f].replace(/\r\n/g,'\n').split('\n')){if(red(l)===l)continue;const k=l.split(':')[0];(pool[k]=pool[k]||[]).push(l);}
 return CFG[f].new.split('\n').map(l=>{if(!/: "REDACTED"/.test(l))return l;const c=pool[l.split(':')[0]];if(!c||!c.length)throw new Error('no live line for '+l.split(':')[0]+' in '+f);return c.length>1?c.shift():c[0];}).join('\n');};
return{
 async check(){CFG=await(await fetch(RAW+'cfg-2026-12-22.json')).json();const bad=[];const ks=Object.keys(CFG);
  for(let i=0;i<ks.length;i+=4){await Promise.all(ks.slice(i,i+4).map(async f=>{try{LIVE[f]=await get(f);const h=await sha(red(LIVE[f]));state[f]=h===CFG[f].old?'ok':'changed';if(state[f]!=='ok')bad.push(f);else merge(f);}catch(e){state[f]='err';bad.push(f+' '+e.message);}}));await nap(150);}
  return ks.length+' files, differ: '+(bad.join('\n')||'none');},
 async write(skip=[]){const out=[];for(const f of Object.keys(CFG)){if(state[f]!=='ok'||skip.includes(f)){out.push('SKIP '+f);continue;}const n=merge(f);if(/"REDACTED"/.test(n)){out.push('REDACTED LEFT '+f);continue;}
  await put(f+'.bak-'+DAY+'-style',LIVE[f]);await put(f,n);state[f]='written';LIVE[f]=n;await nap(120);}return out.join('\n')||'all written';},
 async jars(){const out=[];for(const j of ['ChickenSMPGuiClean','ChickenSMPEvents','ChickenSMPDungeons','ChickenSMPNick','ChickenSMPExtras']){
  await js('/files/rename','PUT',{root:'/plugins',files:[{from:j+'.jar',to:j+'.jar.bak-'+DAY+'-style'}]});
  await js('/files/pull','POST',{url:RAW+j+'.jar',directory:'/plugins',filename:j+'.jar',foreground:true});out.push(j);await nap(400);}
  const l=await(await call('/files/list?directory=%2Fplugins')).json();return l.data.map(x=>x.attributes).filter(a=>/^(ChickenSMP(GuiClean|Events|Dungeons|Nick|Extras))\.jar$/.test(a.name)).map(a=>a.name+' '+a.size).join('\n');},
 async pack(){const d='/plugins/ChickenSMPPackHost';await js('/files/rename','PUT',{root:d,files:[{from:'pack.zip',to:'pack.zip.bak-'+DAY+'-style'}]});
  await js('/files/pull','POST',{url:RAW+'pack-2026-12-22d.zip',directory:d,filename:'pack.zip',foreground:true});
  const l=await(await call('/files/list?directory='+encodeURIComponent(d))).json();return l.data.map(x=>x.attributes.name+' '+x.attributes.size).join('\n');},
 // Bedrock (Geyser) and cracked players back on (owner 2026-12-22 20:05); shows what was changed
 async open(){const out=[];const l=(await(await call('/files/list?directory=%2Fplugins')).json()).data.map(x=>x.attributes.name);
  const g=l.filter(n=>/geyser|floodgate|ChickenSMPAuth/i.test(n));out.push(g.join(', '));
  if(!l.includes('Geyser-Spigot.jar')&&l.includes('Geyser-Spigot.jar.disabled')){await js('/files/rename','PUT',{root:'/plugins',files:[{from:'Geyser-Spigot.jar.disabled',to:'Geyser-Spigot.jar'}]});out.push('Geyser on');}
  const sp=await get('/server.properties');let n=sp.replace(/^online-mode=.*$/m,'online-mode=false').replace(/^enforce-secure-profile=.*$/m,'enforce-secure-profile=false').replace(/^white-list=.*$/m,m=>m);
  out.push(sp.split('\n').filter(x=>/^(online-mode|enforce-secure-profile|white-list|enforce-whitelist|spawn-protection)=/.test(x)).join(' '));
  if(n!==sp){await put('/server.properties.bak-'+DAY+'-open',sp);await put('/server.properties',n);out.push('server.properties changed');}
  const y=await get('/plugins/Geyser-Spigot/config.yml').catch(e=>'ERR '+e.message);out.push(y.split('\n').filter(x=>/^\s*(port|webrtc-port|address|auth-type|clone-remote-port|advertise)/i.test(x)).join(' | '));return out.join('\n');},
 async verify(){const bad=[];const ks=Object.keys(CFG);for(let i=0;i<ks.length;i+=4){await Promise.all(ks.slice(i,i+4).map(async f=>{if(state[f]==='written'&&(await get(f)).replace(/\r\n/g,'\n')!==LIVE[f].replace(/\r\n/g,'\n'))bad.push(f);}));await nap(150);}return 'rewritten by the server: '+(bad.join('\n')||'none');}
};})();'loaded';
