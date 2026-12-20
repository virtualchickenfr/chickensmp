// Run in the PenguHost panel tab (S/H defined). Rewrites the default + bedrock boards in NovaSMP style,
// keeps the existing animated store footer (line 0).
(async()=>{
const F='/plugins/SimpleScore/scoreboards.yml';
let t=await fetch(S+'/files/contents?file='+encodeURIComponent(F),{headers:H}).then(r=>r.text());
const a=t.indexOf('default:\r\n  titles:'), z=t.indexOf('  # Hide scoreboard score numbers', a);
const f0=t.indexOf('    0:\r\n      - frames:', a);
const footer=t.slice(f0, z);
const L=[
"    12: '<head:%player_name%> &#00A4FC%chickennick_name%%economy_tag%'",
"    11: '&#00FC00$ &fMoney: &#00FC00$%economy_money%'",
"    10: '&#A303F9✦ &fShards: &#A303F9%economy_shards%'",
"    9:  '&#FC0000⚔ &fKills: &#FC0000%economy_kills%'",
"    8:  '&#F97603☠ &fDeaths: &#F97603%economy_deaths%'",
"    7:  '&#FCE300⌚ &fPlaytime: &#FCE300%economy_playtime%'",
"    6:  '&#00A4FC⚑ &fTeam: &#00A4FC%economy_team%'",
"    5:  ' '",
"    4:  '&#00A4FC● &fOnline: &#00A4FC%server_online%&7/&#00A4FC%server_max_players%'",
"    3:  '&#00FC00⌛ &fKeyall: &#00FC00%keyall_timer%'",
"    2:  '&#FC00E3⇄ &fPing: &#FC00E3%economy_ping%'",
"    1:  '  '"];
const block="default:\r\n  titles: '&#00A4FC&lCHICKENSMP'\r\n  scores:\r\n"+L.join('\r\n')+"\r\n"+footer;
let n=t.slice(0,a)+block+t.slice(z);
const b0=n.indexOf('bedrock:\r\n'), b1=n.indexOf('  defaultHideNumber', b0);
const B=["    9: '&#00A4FC%chickennick_plain%'","    8: '&#00FC00Money &f$%economy_money%'","    7: '&#A303F9Shards &f%economy_shards%'",
"    6: '&#FC0000Kills &f%economy_kills%'","    5: '&#F97603Deaths &f%economy_deaths%'","    4: '&#FCE300Time &f%economy_playtime%'",
"    3: '&#00A4FCOnline &f%server_online%'","    2: '&#00FC00Keyall &f%keyall_timer%'","    1: '&#FC00E3Ping &f%economy_ping%'","    0: '&#00A4FCstore.chickensmp.net'"];
n=n.slice(0,b0)+"bedrock:\r\n  titles: '&#00A4FC&lCHICKENSMP'\r\n  scores:\r\n"+B.join('\r\n')+"\r\n"+n.slice(b1);
await fetch(S+'/files/copy',{method:'POST',headers:H,body:JSON.stringify({location:F})});
await fetch(S+'/files/rename',{method:'PUT',headers:H,body:JSON.stringify({root:'/plugins/SimpleScore',files:[{from:'scoreboards copy.yml',to:'scoreboards.yml.bak-2026-12-12'}]})});
const w=await fetch(S+'/files/write?file='+encodeURIComponent(F),{method:'POST',headers:{...H,'Content-Type':'text/plain'},body:n});
window.__nova='write '+w.status+' footer '+footer.length;
})();
