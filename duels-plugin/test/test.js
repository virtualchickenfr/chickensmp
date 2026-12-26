// Duel test with real packets. SRV = server folder
const mineflayer = require('/home/claude/srv-ev/node_modules/mineflayer'), fs = require('fs'), { Vec3 } = require('/home/claude/srv-ev/node_modules/vec3');
const SRV = process.env.SRV || process.cwd(), sleep = ms => new Promise(r => setTimeout(r, ms)), log = () => fs.readFileSync(SRV + '/server.log', 'utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x) => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== undefined ? '  [' + x + ']' : '')); if (!c) fails++; };
const cmd = async (c, t = 500) => { const n = log().length; fs.appendFileSync(SRV + '/server.in', c + '\n'); await sleep(t); return log().slice(n); };
const join = name => new Promise(r => { const b = mineflayer.createBot({ host: '127.0.0.1', port: 25599, username: name, version: '1.21.11', auth: 'offline', viewDistance: 4 }); b.msgs = []; b.on('messagestr', m => b.msgs.push(m)); b.on('error', () => {}); b.once('spawn', () => setTimeout(() => r(b), 1500)); });
const dim = async n => { const m = (await cmd(`minecraft:data get entity ${n} Dimension`)).match(/entity data: "([^"]+)"/); return m && m[1]; };
const pos = async n => { const m = (await cmd(`minecraft:data get entity ${n} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m && m.slice(1).map(Number); };
const count = async (n, item) => { const m = (await cmd(`minecraft:clear ${n} ${item} 0`)).match(/Found (\d+) matching/); return m ? +m[1] : 0; };
const D = 'minecraft:chickensmp_duels';
const arenas = () => { const l = []; for (const m of log().matchAll(/(\w+) (FREE|USED|RESETTING|BUILDING|NEW) (-?\d+) (-?\d+) (-?\d+), floor (-?\d+), wall (-?\d+), roof (-?\d+)/g)) l.push({ id: m[1], st: m[2], x: +m[3], z: +m[5], floor: +m[6], wall: +m[7], roof: +m[8] }); return l; };
const near = p => arenas().slice(-5).find(a => Math.hypot(a.x - p[0], a.z - p[2]) < 60);
const waitFree = async () => { for (let i = 0; i < 40; i++) { const o = await cmd('duel admin status', 700); if (!/USED|RESETTING/.test(o)) return true; } return false; };
const start = async (a, b, how) => { how === 'queue' ? (a.chat('/duel queue'), await sleep(600), b.chat('/duel queue')) : (a.chat('/duel ' + b.username), await sleep(600), b.chat('/duel accept ' + a.username)); for (let i = 0; i < 30; i++) { await sleep(500); if (await dim(a.username) === D && await dim(b.username) === D) return true; } return false; };
(async () => {
  let a = await join('DuelA'), b = await join('DuelB'); const c = await join('Watcher');
  for (const n of ['DuelA', 'DuelB']) { await cmd(`clear ${n}`); await cmd(`gamemode survival ${n}`); await cmd(`minecraft:tp ${n} ${n === 'DuelA' ? 20 : 30} -60 20`); }
  await cmd('deop DuelA'); await cmd('deop DuelB'); await cmd('deop Watcher'); await cmd('give DuelB diamond 13'); await cmd('give DuelB netherite_sword'); await cmd('give DuelA ender_pearl 16'); await cmd('duel admin status');
  ok(await start(a, b, 'queue'), 'queue: both are in the arena'); let p = await pos('DuelA'), A = near(p); ok(!!A, 'arena', A && A.id); const pb = await pos('DuelB'); ok(Math.hypot(p[0] - pb[0], p[2] - pb[2]) > 30, 'start far from each other', Math.hypot(p[0] - pb[0], p[2] - pb[2]).toFixed(0));
  // countdown: nobody moves
  a.setControlState('forward', true); await sleep(1500); a.setControlState('forward', false); let q = await pos('DuelA'); ok(Math.hypot(p[0] - q[0], p[2] - q[2]) < 1, 'frozen in the countdown'); await sleep(6000); ok(a.msgs.some(x => /Fight/.test(x)), 'fight starts');
  // ways out
  for (const x of ['/spawn', '/tp 0 0 0', '/minecraft:tp DuelA 0 0 0', '/home', '/tpa DuelB', '/ec']) { a.msgs.length = 0; a.chat(x); await sleep(300); ok(a.msgs.some(m => /can't use that command/.test(m)), 'blocked ' + x); }
  a.msgs.length = 0; a.chat('/msg DuelB hi'); await sleep(300); ok(!a.msgs.some(m => /can't use/.test(m)), 'messages work');
  await cmd('execute in minecraft:overworld run minecraft:tp DuelA 0 -60 0'); ok(await dim('DuelA') === D, 'teleport out is refused');
  const tries = { north: [A.x, A.z - 70], wall: [A.x + 51, A.z], behind: [A.x + 60, A.z + 60], far: [A.x + 400, A.z] };
  for (const [k, v] of Object.entries(tries)) { await cmd(`execute in ${D} run minecraft:tp DuelA ${v[0]} ${A.wall + 2} ${v[1]}`); q = await pos('DuelA'); ok(Math.hypot(q[0] - A.x - .5, q[2] - A.z - .5) <= 49, 'can not be moved out: ' + k, q.map(x => x.toFixed(1))); }
  // block checks around the whole ring: wall, barrier, roof and floor are closed
  let holes = 0, all = 0; const bad = []; const chk = []; for (let g = 0; g < 360; g += 6) for (const [r, y] of [[50, A.floor + 1], [50, A.wall - 10], [50, A.wall], [48.8, A.wall + 2], [48.8, A.roof - 1], [53.8, A.wall - 3], [30, A.roof], [47, A.roof], [10, A.floor], [40, A.floor], [47, A.floor - 2]]) { const x = Math.round(A.x + Math.cos(g * Math.PI / 180) * r), z = Math.round(A.z + Math.sin(g * Math.PI / 180) * r); chk.push([x, y, z]); }
  const n0 = log().length; fs.appendFileSync(SRV + '/server.in', chk.map(v => `execute in ${D} if block ${v.join(' ')} #minecraft:air run say HOLE ${v.join(' ')}`).join('\n') + '\n'); await sleep(4000); const h = [...log().slice(n0).matchAll(/HOLE (-?\d+ -?\d+ -?\d+)/g)].map(m => m[1]); ok(h.length === 0, `${chk.length} spots of wall, roof and floor are closed`, h.slice(0, 4));
  // wall and floor can't be broken, explosions neither
  await cmd('minecraft:gamemode survival DuelA'); await cmd('give DuelA diamond_pickaxe[enchantments={efficiency:5}]');
  const xw = Math.round(A.x + 50), yy = A.wall - 12; await cmd(`execute in ${D} run minecraft:summon tnt ${A.x + 47} ${yy} ${A.z} {fuse:1}`, 1500); await cmd(`execute in ${D} run minecraft:summon tnt ${A.x + 47} ${yy} ${A.z} {fuse:1}`, 1500);
  let o = await cmd(`execute in ${D} if block ${xw} ${yy} ${A.z} #minecraft:air run say BROKEN`, 700); ok(!/Server\] BROKEN/.test(o), 'TNT does not hurt the wall');
  // the fight
  c.msgs.length = 0; const spotB = await pos('DuelB'); await cmd(`execute in ${D} run minecraft:tp DuelA ${spotB[0]} ${spotB[1]} ${spotB[2]}`); await cmd(`execute in ${D} run minecraft:setblock ${Math.floor(spotB[0]) + 2} ${Math.floor(spotB[1])} ${Math.floor(spotB[2])} gold_block`);
  await cmd('minecraft:damage DuelB 1000 minecraft:player_attack by DuelA', 1500); ok(c.msgs.some(m => /DuelA won a duel against DuelB/.test(m)), 'result in chat'); ok(await dim('DuelB') !== D, 'loser is out', await dim('DuelB')); ok(await count('DuelB', 'diamond') === 0, 'loser lost the items'); ok(await dim('DuelA') === D, 'winner may loot');
  await sleep(2500); a.chat('/duel leave'); await sleep(1500); ok(await dim('DuelA') === 'minecraft:overworld', 'winner is back'); q = await pos('DuelA'); ok(Math.hypot(q[0] - 20, q[2] - 20) < 2, 'at the old place', q); ok(await count('DuelA', 'diamond') === 13 && await count('DuelA', 'netherite_sword') === 1, 'winner has all the loot', await count('DuelA', 'diamond'));
  ok(await waitFree(), 'arena is free again'); await cmd(`execute in ${D} run forceload add ${Math.floor(spotB[0])} ${Math.floor(spotB[2])}`, 2500); o = await cmd(`execute in ${D} if block ${Math.floor(spotB[0]) + 2} ${Math.floor(spotB[1])} ${Math.floor(spotB[2])} gold_block run say STILL`); ok(!/Server\] STILL/.test(o), 'arena was put back'); await cmd(`execute in ${D} run forceload remove all`);
  // logging out = lost
  await cmd('give DuelB emerald 21'); await cmd('minecraft:tp DuelB 30 -60 20'); ok(await start(a, b, 'challenge'), 'challenge: both are in the arena'); await sleep(7000); b.quit(); await sleep(2500); ok(await dim('DuelA') === D, 'winner still there'); await sleep(1500); a.chat('/duel leave'); await sleep(1500); ok(await count('DuelA', 'emerald') === 21, 'logout = the winner gets the items', await count('DuelA', 'emerald'));
  b = await join('DuelB'); await sleep(1500); ok(await dim('DuelB') !== D && await count('DuelB', 'emerald') === 0, 'who logged out has nothing and is at spawn', await dim('DuelB')); await waitFree();
  // draw / cancel: both keep everything
  await cmd('give DuelB lapis_lazuli 9'); ok(await start(a, b, 'queue'), 'third duel'); await sleep(7000); await cmd('duel admin cancel', 1500); ok(await dim('DuelA') === 'minecraft:overworld' && await dim('DuelB') === 'minecraft:overworld' && await count('DuelB', 'lapis_lazuli') === 9 && await count('DuelA', 'emerald') === 21, 'cancelled: both back with their items'); await waitFree();
  // /draw: only if both agree
  a.msgs.length = 0; a.chat('/draw'); await sleep(500); ok(a.msgs.some(m => /only use \/draw while/.test(m)), '/draw outside of a duel');
  ok(await start(a, b, 'queue'), 'duel for /draw'); await sleep(7000); a.msgs.length = b.msgs.length = 0;
  await cmd('minecraft:item replace entity DuelA hotbar.8 with iron_ingot 5'); a.setQuickBarSlot(8); await sleep(300); a._client.write('block_dig', { status: 3, location: new Vec3(0, 0, 0), face: 0, sequence: 0 }); await sleep(700); ok(await count('DuelA', 'iron_ingot') === 0, 'item thrown away before the draw');
  a.chat('/draw'); await sleep(500); ok(b.msgs.some(m => /DuelA offers a draw/.test(m)), 'offer arrives'); a.chat('/draw'); await sleep(500); ok(a.msgs.some(m => /already offered/.test(m)) && await dim('DuelA') === D, 'nobody can end it alone');
  b.chat('/draw no'); await sleep(500); ok(a.msgs.some(m => /DuelB wants to fight on/.test(m)) && await dim('DuelB') === D, 'declined: fight goes on'); a.msgs.length = 0; a.chat('/draw'); await sleep(500); ok(a.msgs.some(m => /again in \d+s/.test(m)), 'no spam after a no');
  await sleep(30000); b.chat('/draw'); await sleep(500); a.chat('/draw'); await sleep(1800); ok(a.msgs.some(m => /agreed to a draw/.test(m)), 'agreed'); ok(await dim('DuelA') === 'minecraft:overworld' && await dim('DuelB') === 'minecraft:overworld', 'both are back');
  ok(await count('DuelA', 'emerald') === 21 && await count('DuelB', 'lapis_lazuli') === 9 && await count('DuelA', 'iron_ingot') === 5, 'both have their items, thrown ones too'); await waitFree();
  // restart kick is not a loss
  ok(await start(a, b, 'queue'), 'fourth duel'); await sleep(7000); await cmd('minecraft:kick DuelB The server is restarting', 2500); ok(await dim('DuelA') === 'minecraft:overworld', 'restart kick: the other one is back'); b = await join('DuelB'); await sleep(1500); ok(await count('DuelB', 'lapis_lazuli') === 9 && await dim('DuelB') === 'minecraft:overworld', 'restart kick: items kept'); await waitFree();
  ok(!/Duels.*(Exception|SEVERE)|Could not pass event|Exception/.test(log().split('Done (')[1]), 'no errors in the log');
  if (process.env.KILL) { ok(await start(a, b, 'queue'), 'fifth duel (crash test)'); await sleep(6500); }
  console.log(fails ? 'FAILED ' + fails : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
