// 2v2 and 3v3 with real packets. SRV = server folder
const mineflayer = require('/home/claude/srv-ev/node_modules/mineflayer'), fs = require('fs');
const SRV = process.env.SRV || process.cwd(), sleep = ms => new Promise(r => setTimeout(r, ms)), log = () => fs.readFileSync(SRV + '/server.log', 'utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x) => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== undefined ? '  [' + x + ']' : '')); if (!c) fails++; };
const cmd = async (c, t = 400) => { const n = log().length; fs.appendFileSync(SRV + '/server.in', c + '\n'); await sleep(t); return log().slice(n); };
const join = name => new Promise(r => { const b = mineflayer.createBot({ host: '127.0.0.1', port: 25599, username: name, version: '1.21.11', auth: 'offline', viewDistance: 4 }); b.msgs = []; b.on('messagestr', m => b.msgs.push(m)); b.on('error', () => {}); b.once('spawn', () => setTimeout(() => r(b), 1200)); });
const dim = async n => { const m = (await cmd(`minecraft:data get entity ${n} Dimension`)).match(/entity data: "([^"]+)"/); return m && m[1]; };
const pos = async n => { const m = (await cmd(`minecraft:data get entity ${n} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m && m.slice(1).map(Number); };
const hp = async n => { const m = (await cmd(`minecraft:data get entity ${n} Health`)).match(/entity data: ([\d.]+)f/); return m && +m[1]; };
const count = async (n, item) => { const m = (await cmd(`minecraft:clear ${n} ${item} 0`)).match(/Found (\d+) matching/); return m ? +m[1] : 0; };
const D = 'minecraft:chickensmp_duels', O = 'minecraft:overworld';
const waitFree = async () => { for (let i = 0; i < 40; i++) if (!/USED|RESETTING/.test(await cmd('duel admin status', 700))) return true; return false; };
const allIn = async l => { for (let i = 0; i < 40; i++) { await sleep(500); let n = 0; for (const b of l) if (await dim(b.username) === D) n++; if (n === l.length) return true; } return false; };
const said = (b, re) => b.msgs.some(m => re.test(m));
const dist = (p, q) => Math.hypot(p[0] - q[0], p[2] - q[2]);
const NAMES = ['Ann', 'Ben', 'Cid', 'Dan', 'Eve', 'Fay'].map(x => x + 'Bot'), GEM = ['diamond', 'emerald', 'gold_ingot', 'iron_ingot', 'lapis_lazuli', 'coal'];
(async () => {
  const B = []; for (const n of NAMES) B.push(await join(n)); const [a, b, c, d, e, f] = B;
  const reset = async () => { for (let i = 0; i < 6; i++) { await cmd(`clear ${NAMES[i]}`, 60); await cmd(`gamemode survival ${NAMES[i]}`, 60); await cmd(`execute in ${O} run minecraft:tp ${NAMES[i]} ${20 + i * 2} -60 20`, 60); await cmd(`give ${NAMES[i]} ${GEM[i]} ${10 + i}`, 60); await cmd(`deop ${NAMES[i]}`, 60); } await sleep(300); B.forEach(x => x.msgs.length = 0); };
  await reset();
  // teams
  a.chat('/duel invite BenBot'); await sleep(500); ok(said(b, /AnnBot invites you to a duel team/), 'invite arrives'); b.chat('/duel join AnnBot'); await sleep(500); ok(said(a, /BenBot joined the team/) && said(b, /Team: AnnBot, BenBot/), 'team of two');
  b.chat('/duel queue'); await sleep(400); ok(said(b, /Only the leader/), 'only the leader starts'); a.chat('/duel CidBot'); await sleep(400); ok(said(a, /Both teams need the same size/), 'different size is refused'); a.chat('/duel queue 1v1'); await sleep(400); ok(said(a, /too many for 1v1/), 'team does not fit into 1v1');
  // 2v2: team + two single players
  a.chat('/duel queue'); await sleep(500); ok(said(b, /Your team is in the 2v2 queue, 2\/4/), 'both are told'); ok(said(c, /looking for a 2v2, 2\/4/), 'others are told'); c.chat('/duel queue 2v2'); await sleep(500); ok(await dim('AnnBot') === O, 'three are not enough'); d.chat('/duel 2v2');
  ok(await allIn([a, b, c, d]), '2v2: all four are in the arena'); ok(await dim('EveBot') === O, 'nobody else'); ok(said(a, /2v2 with BenBot against (CidBot, DanBot|DanBot, CidBot)/), 'the team stays together', a.msgs.find(m => /2v2 with/.test(m)));
  const P = []; for (const n of NAMES.slice(0, 4)) P.push(await pos(n)); ok(dist(P[0], P[1]) < 8 && dist(P[2], P[3]) < 8 && dist(P[0], P[2]) > 30, 'team side by side, enemies far away', [dist(P[0], P[1]), dist(P[2], P[3]), dist(P[0], P[2])].map(x => x.toFixed(1)));
  await sleep(6500); ok(said(a, /Fight/), 'fight starts');
  await cmd(`minecraft:damage BenBot 4 minecraft:player_attack by AnnBot`); ok(await hp('BenBot') === 20, 'no friendly fire'); await cmd(`minecraft:damage CidBot 4 minecraft:player_attack by AnnBot`); ok(await hp('CidBot') < 20, 'enemies can be hurt', await hp('CidBot'));
  // one of the later winners falls, an enemy takes nothing
  await cmd('minecraft:kill BenBot', 1500); ok(said(a, /BenBot is out\. 1v2/) && said(c, /BenBot is out\. 2v1/), 'one is out, the fight goes on'); ok(await dim('AnnBot') === D && await dim('CidBot') === D, 'the others still fight'); ok(await dim('BenBot') === O, 'the fallen one is back at the spawn'); ok(await count('BenBot', 'emerald') === 0, 'and has lost his items for now');
  b.msgs.length = 0; b.chat('/duel queue 1v1'); await sleep(400); ok(said(b, /Only the leader|queue/), 'the fallen one is not locked'); 
  await cmd('minecraft:kill CidBot', 1200); await cmd('minecraft:kill DanBot', 1800); ok(said(e, /AnnBot, BenBot won a 2v2 against/), 'result for everybody', e.msgs.find(m => /won a 2v2/.test(m)));
  ok(said(b, /Items you dropped/) && await count('BenBot', 'emerald') === 11, 'the fallen winner gets his items back', await count('BenBot', 'emerald')); ok(await dim('AnnBot') === D, 'the winner may loot'); a.chat('/duel leave'); await sleep(1500);
  ok(await dim('AnnBot') === O && await count('AnnBot', 'gold_ingot') === 12 && await count('AnnBot', 'iron_ingot') === 13 && await count('AnnBot', 'diamond') === 10, 'the winner has the loot'); ok(await count('CidBot', 'gold_ingot') === 0, 'the losers have not'); await waitFree();
  // 2v2 between two teams by challenge, both winners alive: shared loot
  await reset(); c.chat('/duel invite DanBot'); await sleep(400); d.chat('/duel join CidBot'); await sleep(400); a.chat('/duel DanBot'); await sleep(500); ok(said(c, /AnnBot challenges your team to a 2v2: AnnBot, BenBot/), 'challenge goes to the leader'); c.chat('/duel accept AnnBot'); ok(await allIn([a, b, c, d]), 'challenge: all four are in'); await sleep(7000);
  await cmd('minecraft:kill CidBot', 800); d.quit(); await sleep(1800); ok(said(e, /AnnBot, BenBot won a 2v2 against/) || said(a, /You won/), 'logging out is a loss'); b.chat('/duel leave'); await sleep(900); ok(await dim('BenBot') === O && await dim('AnnBot') === D, 'one winner goes, the other one still loots'); a.chat('/duel leave'); await sleep(1500);
  ok(await count('AnnBot', 'gold_ingot') + await count('BenBot', 'gold_ingot') === 12 && await count('AnnBot', 'iron_ingot') + await count('BenBot', 'iron_ingot') === 13, 'all of the loot is there'); B[3] = await join('DanBot'); const d2 = B[3]; ok(await count('DanBot', 'iron_ingot') === 0, 'the one who logged out has lost it'); await waitFree();
  // 3v3: team of two + four single players, draw with a fallen one
  await reset(); c.msgs.length = 0; for (const x of [a, c, d2, e, f]) { x.chat('/duel queue 3v3'); await sleep(350); }
  ok(await allIn(B), '3v3: all six are in the arena'); const mate = a.msgs.find(m => /3v3 with/.test(m)); ok(/3v3 with .*BenBot/.test(mate), 'the team of two is on one side', mate); await sleep(6500);
  const third = NAMES.slice(2).find(n => new RegExp('with [^.]*' + n + '.* against').test(mate)), foe = NAMES.slice(2).filter(n => n !== third);
  await cmd(`minecraft:kill ${foe[0]}`, 1500); ok(said(a, new RegExp(foe[0] + ' is out\\. 3v2')), 'foe out 3v2'); const live = B.filter(x => x.username !== foe[0]); live.forEach(x => x.msgs.length = 0);
  a.chat('/draw'); await sleep(400); ok(said(b, /AnnBot offers a draw\. Everybody/), 'draw offer to all'); for (const x of live.slice(1, 4)) { x.chat('/draw'); await sleep(250); } ok(await dim('AnnBot') === D && said(a, /agrees to the draw\. 4\/5/), 'one is missing, nothing happens', a.msgs.filter(m => /agrees/.test(m)).pop()); live[4].chat('/draw'); await sleep(2000);
  let back = 0, items = 0; for (let i = 0; i < 6; i++) { if (await dim(NAMES[i]) === O) back++; if (await count(NAMES[i], GEM[i]) === 10 + i) items++; } ok(back === 6 && items === 6, 'draw: everybody is back with his items, the fallen one too', back + ' ' + items); await waitFree();
  // team ends when somebody leaves, 3v3 cancelled by an admin
  a.chat('/duel 3v3'); await sleep(300); b.msgs.length = 0; b.chat('/duel leave'); await sleep(300); b.chat('/duel leave'); await sleep(400); ok(said(b, /You left the (team|queue)/), 'leave team'); ok(/Queue 0/.test(await cmd('duel admin status')), 'the queue is empty then');
  for (const x of B) { x.chat('/duel queue 3v3'); await sleep(300); } ok(await allIn(B), '3v3 with six single players'); await sleep(6500); await cmd('minecraft:kill AnnBot', 1200); await cmd('duel admin cancel', 2000); items = 0; for (let i = 0; i < 6; i++) if (await dim(NAMES[i]) === O && await count(NAMES[i], GEM[i]) === 10 + i) items++; ok(items === 6, 'cancelled: everybody has his items', items); ok(await waitFree(), 'arena is free again');
  ok(!/Exception|SEVERE/.test(log().split('Done (')[1]), 'no errors in the log'); console.log(fails ? 'FAILED ' + fails : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
