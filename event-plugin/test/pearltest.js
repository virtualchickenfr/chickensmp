// Pearl pulls and other ways around the event rules. Run next to server.in / server.log.
const mineflayer = require('mineflayer');
const fs = require('fs');
const PORT = +(process.env.BOT_PORT || 25565);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let failed = 0;
const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) failed++; };
const con = (c) => fs.appendFileSync('server.in', c + '\n');
const log = () => fs.readFileSync('server.log', 'utf8');
let mark = 0;
const since = () => log().slice(mark).replace(/\x1b\[[0-9;]*m/g, '');
const setMark = () => { mark = log().length; };
const waitLog = async (re, ms = 15000) => { const t = Date.now(); while (Date.now() - t < ms) { if (re.test(since())) return true; await sleep(200); } return false; };
const count = (b, n) => b.inventory.items().filter((i) => i.name === n).reduce((a, i) => a + i.count, 0);
const inv = (b) => b.inventory.items().map((i) => i.name + 'x' + i.count).join(',');
function bot(name, early) {
  return new Promise((resolve) => {
    const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, auth: 'offline', version: '1.21.11' });
    b.msgs = []; b.on('messagestr', (m) => b.msgs.push(m));
    if (early) early(b);
    b.once('spawn', () => resolve(b)); b.once('error', () => resolve(b)); setTimeout(() => resolve(b), 25000);
  });
}
async function ask(cmd, re) { setMark(); con(cmd); await waitLog(re, 5000); return since().match(re); }
const dim = async (n) => ((await ask(`data get entity ${n} Dimension`, /entity data: "([^"]+)"/)) || [])[1];
const pos = async (n) => ((await ask(`data get entity ${n} Pos`, /\[([-0-9.]+)d, ([-0-9.]+)d, ([-0-9.]+)d\]/)) || []).slice(1).map(Number);
const uuid = async (n) => ((await ask(`data get entity ${n} UUID`, /(\[I; [^\]]+\])/)) || [])[1];
async function stock(b, item, n, x, z) {
  con(`clear ${b.username}`); await sleep(300);
  con(`give ${b.username} ${item} ${n}`); con(`tp ${b.username} ${x} -60 ${z}`); con(`gamemode survival ${b.username}`); await sleep(1000);
}
async function start(args, bots) {
  setMark(); con('event create ' + args); if (!await waitLog(/is open for joining/, 90000)) return null;
  for (const b of bots) { b.chat('/event join'); await sleep(400); } await sleep(1200);
  setMark(); con('event start'); if (!await waitLog(/has started with/, 30000)) return null;
  await sleep(6500); return (await dim(bots[0].username));
}
async function stop() { setMark(); con('event stop'); await waitLog(/deleted/, 40000); await sleep(1500); }

(async () => {
  const A = await bot('Alpha'), B = await bot('Bravo'); await sleep(1500);
  for (const b of [A, B]) con('deop ' + b.username);
  con('forceload add 40 40 80 80'); con('gamerule fall_damage false');
  const ua = await uuid('Alpha'); console.log('uuid', ua);
  await stock(A, 'diamond', 3, 10, 10); await stock(B, 'emerald', 4, 12, 10);

  // 1. stasis pearl in the overworld, triggered during the event
  con(`summon ender_pearl 60 0 60 {NoGravity:1b,Tags:["stasis"],Owner:${ua}}`);
  let w = await start('ffa 60 0 crystal 2 noprize arena', [A, B]);
  ok(w && w.includes('chickensmp_event'), 'event runs in ' + w);
  con('data merge entity @e[tag=stasis,limit=1] {NoGravity:0b,Motion:[0.0,-2.0,0.0]}'); await sleep(5000);
  ok(await dim('Alpha') === w, 'stasis pearl from the overworld does not pull out of the event (' + await dim('Alpha') + ')');
  ok(count(A, 'diamond') === 0, 'still the event kit');

  // 2. pearls inside the arena
  let p = await pos('Alpha');
  con(`execute in ${w} run tp Alpha 0.5 66 10.5 0 0`); await sleep(500);
  const slot = A.inventory.items().find((i) => i.name === 'ender_pearl');
  await A.equip(slot, 'hand'); await A.look(0, 0.3, true); await sleep(300);
  p = await pos('Alpha'); A.activateItem(); await sleep(3500);
  let q = await pos('Alpha');
  ok(Math.hypot(p[0] - q[0], p[2] - q[2]) > 5, `normal pearl works (${p.map(v => v.toFixed(1))} -> ${q.map(v => v.toFixed(1))})`);
  const n0 = count(A, 'ender_pearl');
  con(`execute in ${w} run tp Alpha 5.5 67 8.5 -90 -45`); await sleep(800); p = await pos('Alpha');
  await A.look(-Math.PI / 2, 0.75, true); await sleep(1500); A.activateItem(); await sleep(5000);
  console.log('bar', A.msgs.slice(-3), await ask('execute as @e[type=ender_pearl] run data get entity @s Pos', /Pos|entity data.*/));
  q = await pos('Alpha');
  ok(Math.hypot(q[0], q[2]) < 31.5, `pearl over the wall does not leave the arena (${q.map(v => v.toFixed(1))})`);
  ok(count(A, 'ender_pearl') === n0, 'the pearl comes back (' + n0 + ' -> ' + count(A, 'ender_pearl') + ')');

  // 3. chorus-like: outsider pearl into the event world is covered by 4. Pearl in the air while leaving
  con(`execute in ${w} run tp Alpha 0.5 66 10.5`); await sleep(1500);
  await A.look(0, Math.PI / 2, true); await sleep(300); A.activateItem(); await sleep(350);
  con(`execute in ${w} run summon ender_pearl 0 90 0 {NoGravity:1b,Tags:["inside"],Owner:${ua}}`);
  con('op Alpha'); await sleep(200); // staff may enter with commands, but never by pearl
  A.chat('/event leave'); await sleep(400);
  con(`execute in ${w} run data merge entity @e[tag=inside,limit=1] {NoGravity:0b,Motion:[0.0,-2.0,0.0]}`); await sleep(6000);
  ok(await dim('Alpha') === 'minecraft:overworld', 'event pearl does not pull back in after leaving (' + await dim('Alpha') + ')');
  ok(count(A, 'diamond') === 3, 'items are back');
  ok(count(A, 'ender_pearl') <= 1, 'only the pearl thrown before the event came back (' + inv(A) + ')');
  con('deop Alpha'); await stop();

  // 4. no escape from a fight
  await stock(A, 'diamond', 3, 10, 10); await stock(B, 'emerald', 4, 11, 10);
  setMark(); con('event create spleef 60 0'); await waitLog(/is open for joining/, 60000);
  await A.lookAt(B.entity.position.offset(0, 1, 0)); A.attack(B.entity); await sleep(700);
  A.msgs = []; A.chat('/event join'); await sleep(900);
  ok(A.msgs.some((m) => /in combat/.test(m)) && count(A, 'diamond') === 3, 'no joining out of a fight: ' + A.msgs.filter((m) => /combat/.test(m)));
  await sleep(15000);

  // 5. items on the cursor when joining
  const d = A.inventory.items().find((i) => i.name === 'diamond');
  if (d) await A.clickWindow(d.slot, 0, 0).catch(() => {}); await sleep(400);
  A.chat('/event join'); B.chat('/event join'); await sleep(1500);
  setMark(); con('event start'); ok(await waitLog(/has started with/, 30000), 'spleef started'); await sleep(6500);

  // 6. logout in the event, items thrown away the moment he is back
  A.quit(); await sleep(2500);
  setMark();
  const A2 = await bot('Alpha', (b) => { // throw everything as early as a modified client could
    let n = 0; const t = setInterval(() => { if (b._client.state !== 'play') return; try { for (let s = 0; s < 9; s++) { b._client.write('held_item_slot', { slotId: s }); b._client.write('block_dig', { status: 3, location: { x: 0, y: 0, z: 0 }, face: 0, sequence: 0 }); } } catch (e) {} if (++n > 14) clearInterval(t); }, 10);
    
  });
  await sleep(4000);
  const ground = await ask('execute if entity @e[type=item,nbt={Item:{id:"minecraft:diamond"}}]', /Test (passed|failed)/);
  const num = async (n, i) => { const m = await ask(`clear ${n} ${i} 0`, /Found (\d+) matching|No items were found/); return m && m[1] ? +m[1] : 0; };
  const gm = ground && ground[1] === 'passed' ? await ask('execute as @e[type=item] run data get entity @s Item', /entity data: \{(?=[^}]*diamond)[^}]*\}/) : null;
  const lying = gm ? +((gm[0].match(/count: (\d+)/) || [])[1] || 1) : 0;
  const have = await num('Alpha', 'diamond'), bravo = await num('Bravo', 'diamond');
  ok(have + bravo + lying === 3, `no duplication by throwing items on rejoin (inventory ${have}, Bravo ${bravo}, on the ground ${lying})`);
  await stop();
  ok(count(B, 'emerald') === 4, 'Bravo has his items (' + inv(B) + ')');

  // 7. cursor items: join with a stack on the cursor
  await stock(A2, 'gold_ingot', 7, 10, 10);
  setMark(); con('event create sumo 60 0'); await waitLog(/is open for joining/, 60000);
  const gi = A2.inventory.items().find((i) => i.name === 'gold_ingot');
  if (gi) await A2.clickWindow(gi.slot, 0, 0).catch(() => {}); await sleep(300);
  A2.chat('/event join'); await sleep(1500); await stop();
  ok(count(A2, 'gold_ingot') === 7, 'a stack held on the cursor while joining is not lost (' + inv(A2) + ')');
  ok(!/Exception/.test(log()), 'no exceptions in the log');
  console.log(failed ? failed + ' FAILED' : 'ALL PASSED'); process.exit(failed ? 1 : 0);
})();
