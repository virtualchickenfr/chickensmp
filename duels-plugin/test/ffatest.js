// FFA: 3 players start a timer, others join, last one alive takes everything. SRV = server folder, timer in the config: 60 s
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
const allIn = async (l, t = 40) => { for (let i = 0; i < t; i++) { await sleep(500); let n = 0; for (const b of l) if (await dim(b.username) === D) n++; if (n === l.length) return true; } return false; };
const until = async (b, re, s) => { for (let i = 0; i < s * 4; i++) { if (said(b, re)) return true; await sleep(250); } return false; };
const said = (b, re) => b.msgs.some(m => re.test(m)), dist = (p, q) => Math.hypot(p[0] - q[0], p[2] - q[2]);
const NAMES = ['Ann', 'Ben', 'Cid', 'Dan', 'Eve', 'Fay'].map(x => x + 'Bot'), GEM = ['diamond', 'emerald', 'gold_ingot', 'iron_ingot', 'lapis_lazuli', 'coal'];
(async () => {
  const B = []; for (const n of NAMES) B.push(await join(n)); const [a, b, c, d, e, f] = B;
  const reset = async () => { for (let i = 0; i < 6; i++) { await cmd(`clear ${NAMES[i]}`, 60); await cmd(`gamemode survival ${NAMES[i]}`, 60); await cmd(`execute in ${O} run minecraft:tp ${NAMES[i]} ${20 + i * 2} -60 20`, 60); await cmd(`give ${NAMES[i]} ${GEM[i]} ${10 + i}`, 60); await cmd(`deop ${NAMES[i]}`, 60); } await sleep(300); B.forEach(x => x.msgs.length = 0); };
  await reset();
  // queue and timer
  a.chat('/duel ffa'); await sleep(500); ok(said(a, /You are in the FFA/) && said(f, /AnnBot is looking for an FFA, 1\/3/), 'one waits, others are told'); b.chat('/duel queue ffa'); await sleep(500); ok(said(a, /BenBot joined the FFA. Players: 2\/3/) && !said(a, /starts in/), 'two are not enough');
  a.chat('/duel queue 1v1'); await sleep(400); ok(/FFA 1/.test(await cmd('duel admin status')), 'another queue takes him out of the FFA'); a.chat('/duel ffa'); await sleep(400); ok(/Queue 0.*FFA 2/.test(await cmd('duel admin status')), 'and back');
  c.chat('/duel ffa'); await sleep(500); const t0 = Date.now(); ok(said(a, /The FFA starts in 60s with 3 players/) && said(f, /An FFA starts in 60s, 3 players/), 'three: the timer starts');
  c.chat('/duel leave'); await sleep(500); ok(said(a, /The timer stopped/) && /FFA 2,/.test(await cmd('duel admin status')), 'one leaves: the timer stops'); a.msgs.length = 0; c.chat('/duel ffa'); await sleep(400); const t1 = Date.now(); ok(said(a, /starts in 60s with 3/), 'the timer starts again'); await sleep(5000); d.chat('/duel ffa'); await sleep(300); e.chat('/duel ffa'); await sleep(400); ok(said(a, /EveBot joined the FFA. Players: 5/), 'others join while it runs'); ok(await dim('AnnBot') === O, 'nobody is teleported early');
  await cmd('gamemode creative EveBot'); ok(await until(a, /FFA with 4 players/, 70), 'it starts'); const took = (Date.now() - t1) / 1000; ok(took > 58 && took < 64, 'after one minute', took.toFixed(1)); ok(said(e, /You are not in the FFA any more/), 'who can not fight loses his place'); await cmd('gamemode survival EveBot');
  ok(await allIn([a, b, c, d]), 'all four are in the arena'); ok(await dim('EveBot') === O && await dim('FayBot') === O, 'nobody else');
  const P = []; for (const n of NAMES.slice(0, 4)) P.push(await pos(n)); let min = 999; for (let i = 0; i < 4; i++) for (let k = 0; k < i; k++) min = Math.min(min, dist(P[i], P[k])); ok(min > 15, 'everybody stands apart', min.toFixed(1)); await sleep(6500); ok(said(a, /Everyone against everyone. There is no way out/), 'fight');
  await cmd('minecraft:damage BenBot 4 minecraft:player_attack by AnnBot'); await cmd('minecraft:damage CidBot 4 minecraft:player_attack by BenBot'); ok(await hp('BenBot') < 20 && await hp('CidBot') < 20, 'everybody can hurt everybody'); a.chat('/spawn'); await sleep(300); ok(said(a, /can't use that command/), 'no way out');
  // a full inventory for the winner, so that the loot does not fit
  await cmd('minecraft:damage BenBot 100 minecraft:player_attack by AnnBot', 1500); ok(said(c, /BenBot was killed by AnnBot. Players left: 3/), 'kill message'); ok(said(b, /Place 4 of 4/) && await dim('BenBot') === O && await count('BenBot', 'emerald') === 0, 'the dead one is out, his items stay'); b.chat('/duel ffa'); await sleep(400); ok(said(b, /You are in the FFA/), 'he can wait for the next one'); b.chat('/duel leave');
  c.quit(); await sleep(1500); ok(said(a, /CidBot (is out|was killed).*Players left: 2/), 'logging out is a death'); ok(await dim('AnnBot') === D && await dim('DanBot') === D, 'two are left');
  for (let i = 0; i < 40; i++) await cmd(`give AnnBot minecraft:wooden_sword[custom_name="A${i}"] 1`, 40); for (let i = 0; i < 20; i++) await cmd(`give DanBot minecraft:stone_sword[custom_name="D${i}"] 1`, 40);
  await cmd('minecraft:kill DanBot', 1800); ok(said(f, /AnnBot won an FFA against 3 players/), 'result for everybody', f.msgs.find(m => /won an FFA/.test(m))); ok(await dim('AnnBot') === D && said(a, /You have 120s to take the loot/), 'time for the loot'); const had = await count('AnnBot', 'emerald');
  a.chat('/duel leave'); await sleep(2000); ok(await dim('AnnBot') === O && said(a, /stacks are waiting in \/duel loot/), 'back, the rest is kept', a.msgs.find(m => /stacks/.test(m)));
  // loot store
  await cmd('clear AnnBot minecraft:wooden_sword', 500); a.chat('/duel loot'); await sleep(1200); ok(a.currentWindow && a.currentWindow.slots.slice(0, 54).filter(Boolean).length > 0, '/duel loot opens', a.currentWindow && a.currentWindow.slots.slice(0, 54).filter(Boolean).length);
  for (let i = 0; i < 60 && a.currentWindow; i++) { a.currentWindow.requiresConfirmation = false; try { await Promise.race([a.clickWindow(0, 0, i % 2), sleep(300)]); } catch (x) { } await sleep(60); } await sleep(800);
  const got = [await count('AnnBot', 'diamond'), await count('AnnBot', 'emerald'), await count('AnnBot', 'gold_ingot'), await count('AnnBot', 'iron_ingot'), await count('AnnBot', 'stone_sword')]; ok(String(got) === '10,11,12,13,20', 'the winner has everything exactly once', got); a.msgs.length = 0; a.chat('/duel loot'); await sleep(500); ok(said(a, /no loot waiting/), 'nothing left');
  ok(await waitFree(), 'arena is free again'); B[2] = await join('CidBot'); ok(await count('CidBot', 'gold_ingot') === 0, 'who logged out has lost his items');
  // draw with a dead one, two at the same time
  await reset(); for (const x of B) { x.chat('/duel ffa'); await sleep(200); } ok(await allIn(B, 90), 'second FFA with six'); await sleep(6500); await cmd('minecraft:kill FayBot', 1200); const L = B.slice(0, 5); for (const x of L) { x.chat('/draw'); await sleep(300); } await sleep(2000); let good = 0; for (let i = 0; i < 6; i++) if (await dim(NAMES[i]) === O && await count(NAMES[i], GEM[i]) === 10 + i) good++; ok(good === 6, 'draw: everybody has his items, the dead one too', good); await waitFree();
  await reset(); for (const x of B.slice(0, 3)) { x.chat('/duel ffa'); await sleep(200); } ok(await until(a, /FFA with 3 players/, 70), 'third FFA'); B[2].quit(); await sleep(4000); ok(await dim('AnnBot') === O && said(a, /Some players were missing.*2\/3|won|You won/), 'one leaves while the arena loads', a.msgs.slice(-2).join(' | ')); 
  ok(await waitFree(), 'free'); ok(!/Exception|SEVERE/.test(log().split('Done (')[1]), 'no errors in the log'); console.log(fails ? 'FAILED ' + fails : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
