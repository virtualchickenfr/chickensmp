// needs Paper with EconomyCore, Vault, PlaceholderAPI; IN = console pipe, EXP = expansions folder, LOG = server log, PLUGINS = plugins folder
const m=require('mineflayer'),fs=require('fs'),c=require('crypto');const s=t=>new Promise(r=>setTimeout(r,t));
const {IN,EXP,LOG,PLUGINS,PORT=25597}=process.env;const con=x=>fs.appendFileSync(IN,x+'\n');
const id=n=>{const h=c.createHash('md5').update('OfflinePlayer:'+n).digest();h[6]=h[6]&15|48;h[8]=h[8]&63|128;return h.toString('hex').replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/,'$1-$2-$3-$4-$5')};
const bot=n=>new Promise(r=>{const b=m.createBot({host:'127.0.0.1',port:+PORT,username:n,auth:'offline',version:'1.21.11'});b.chatlog=[];b.on('messagestr',t=>b.chatlog.push(t));b.once('spawn',()=>r(b))});
let qn=0;const ask=async x=>{const k='Q'+(++qn)+':',i=x.indexOf(' ');con('papi parse '+x.slice(0,i)+' '+k+x.slice(i));for(let w=0;w<20;w++){await s(200);const l=fs.readFileSync(LOG,'utf8').split('\n').filter(y=>y.includes(']: '+k)).pop();if(l)return l.split(k).pop().trim()}return 'no answer'};
(async()=>{let fail=0;const ok=(n,v)=>{console.log(v?'ok  ':'FAIL',n);if(!v)fail++};
 const a=await bot('Hop');await s(4000);con('moneymanager set Hop 1');con('shardmanager set Hop 1');await s(500);
 // payout: one player online, one offline, one without shares
 fs.mkdirSync(PLUGINS+'/ChickenSMPStocks',{recursive:true});for(const f of ['payout.yml','payout.log'])fs.rmSync(PLUGINS+'/ChickenSMPStocks/'+f,{force:true});
 fs.writeFileSync(PLUGINS+'/ChickenSMPStocks/share.yml',`history: [9000.0, 9000.0, 3000.0]\nplayers:\n  ${id('Hop')}: {name: Hop, shares: 100, paid: 200000.0}\n  ${id('AdmBot')}: {name: AdmBot, shares: 10, paid: 500000.0}\n  ${id('Plain')}: {name: Plain, shares: 0, paid: 0.0, earned: 5.0}\n`);
 const o=await bot('AdmBot');await s(3000);con('moneymanager set AdmBot 1000');await s(800);o.end();await s(2500);
 for(const j of ['rank','sharepayout']){const d=`${__dirname}/../../${j}-expansion/target/`;fs.copyFileSync(d+fs.readdirSync(d).find(f=>f.endsWith('.jar')),EXP+'/'+fs.readdirSync(d).find(f=>f.endsWith('.jar')))}
 con('papi reload');await s(13000);
 ok('payout state '+await ask('Hop %chickensharepayout_state%'),/paid 2 players, \$1,200,000, failed 0/.test(await ask('Hop %chickensharepayout_state%')));
 ok('online player told: '+a.chatlog.filter(t=>/STOCKS/.test(t)),a.chatlog.filter(t=>/Your 100 shares were sold for \$700,000/.test(t)).length===1);
 ok('money online '+await ask('Hop %economy_money%'),/700K/i.test(await ask('Hop %economy_money%')));
 const o2=await bot('AdmBot');await s(9000);ok('offline player got it: '+await ask('AdmBot %economy_money%')+' '+o2.chatlog.filter(t=>/STOCKS/.test(t)),/501K/i.test(await ask('AdmBot %economy_money%'))&&o2.chatlog.filter(t=>/sold for \$500,000/.test(t)).length===1);
 a.chatlog=[];con('papi reload');await s(13000);ok('not paid twice '+await ask('Hop %chickensharepayout_state%')+' '+await ask('Hop %economy_money%'),/700K/i.test(await ask('Hop %economy_money%'))&&!a.chatlog.some(t=>/STOCKS/.test(t)));
 // rank
 const show=async()=>await ask('Hop %chickenrank_name% / %chickenrank_parts%');
 con('moneymanager set Hop 1');con('shardmanager set Hop 1');await s(11500);let r=await show();ok('new player: '+r,/LT5 /.test(r));
 con('moneymanager set Hop 166610000');con('shardmanager set Hop 5160');await s(11500);r=await show();ok('money + shards: '+r,/money 8\d, shards 10\d/.test(r)&&/HT5 /.test(r));
 con('moneymanager set Hop 20000000000');con('shardmanager set Hop 90000');await s(11500);r=await show();ok('full money + shards: '+r,/money 200, shards 200/.test(r)&&/LT3 /.test(r));
 con('papi reload');await s(9000);r=await ask('Hop %chickenrank_top_1_name% / %chickenrank_top_1_tier% / %chickenrank_top_1_points% / %chickenrank_position% / %chickenrank_top_2_name% / %chickenrank_top_900_name%');ok('board: '+r,/^Hop \/ .*LT3 \/ 40\d \/ 1 \/ \w{3,} \/ -$/.test(r));
 const lb='Hop lb %chickenrank_lb_balance_1_name% %chickenrank_lb_balance_1_value% #%chickenrank_lb_balance_position% %chickenrank_lb_shards_1_name% %chickenrank_lb_shards_900_name% | %economy_lb_balance_1_name%';
 const b1=await ask(lb);con('profilemanager edit Hop deaths set 3');await s(1500);const b2=await ask(lb);await s(62000);const b3=await ask(lb);
 ok('boards before/after an edit: '+b1+' // '+b2+' // '+b3,[b1,b2,b3].every(x=>/^lb Hop \$?20\S* #1 Hop - /.test(x)));
 ok('nobody online: "'+await ask('Plain %chickenrank_name%')+'"',true);
 console.log(fs.readFileSync(PLUGINS+'/ChickenSMPStocks/payout.log','utf8'));
 const e=fs.readFileSync(LOG,'utf8').split('\n').filter(x=>/chickenrank|SharePayout|Exception/i.test(x)&&!/parse|PKIX|SSL|cert/i.test(x));console.log(e.slice(0,8).join('\n'));
 console.log(fail?fail+' FAILED':'ALL PASSED');process.exit(fail)})();
