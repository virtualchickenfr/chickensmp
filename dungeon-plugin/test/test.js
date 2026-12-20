// ChickenSMPDungeons end-to-end test with mineflayer bots.
// Env: BOT_PORT (25599), SRV (server dir with server.in / server.log), RES (plugin resources/dungeons)
const mineflayer = require('mineflayer');
const fs = require('fs');
const path = require('path');
const SRV = process.env.SRV || '/home/claude/srv-dg';
const RES = process.env.RES || path.join(__dirname, '../src/main/resources/dungeons');
const PORT = +(process.env.BOT_PORT || 25599);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const cmd = (c) => fs.appendFileSync(path.join(SRV, 'server.in'), c + '\n');
const logLen = () => fs.readFileSync(path.join(SRV, 'server.log'), 'utf8').length;
const logSince = (n) => fs.readFileSync(path.join(SRV, 'server.log'), 'utf8').slice(n).replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0;
const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) fails++; };
const M = { h: JSON.parse(fs.readFileSync(path.join(RES, 'hollow_depths.json'))), f: JSON.parse(fs.readFileSync(path.join(RES, 'frostfang_caverns.json'))) };
const ORIGIN = { h: [0, 0, 0], f: [0, 0, 1024] }; // slot 0
const W = (k, p) => [p[0] + ORIGIN[k][0] + 0.5, p[1] + ORIGIN[k][1], p[2] + ORIGIN[k][2] + 0.5];

function bot(name) {
  const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, auth: 'offline', version: '1.21.11' });
  b.msgs = [];
  b.on('messagestr', (m) => b.msgs.push(m));
  b.on('title', (t) => b.msgs.push('TITLE ' + JSON.stringify(t)));
  b.on('actionBar', (t) => b.msgs.push('BAR ' + (t.toString ? t.toString() : JSON.stringify(t))));
  b.on('error', (e) => console.log(name, 'error', e.message));
  b.on('kicked', (r) => console.log(name, 'kicked', JSON.stringify(r)));
  return new Promise((res) => b.once('spawn', () => res(b)));
}
const saw = (b, re) => b.msgs.some((m) => re.test(m));
async function waitFor(fn, ms = 10000, step = 250) { const t = Date.now(); while (Date.now() - t < ms) { if (await fn()) return true; await sleep(step); } return false; }
const tpd = (who, x, y, z) => cmd(`execute in minecraft:chickensmp_dungeons run tp ${who} ${x} ${y} ${z}`);
async function status() { const n = logLen(); cmd('dungeon admin status'); await sleep(700); return logSince(n); }

(async () => {
  cmd('gamerule keep_inventory true');
  cmd('dungeon admin debug');
  const A = await bot('Alpha'), B = await bot('Bravo');
  await sleep(1500);
  const home = A.entity.position.clone(), homeB = B.entity.position.clone();
  // ---- custom screens: Alpha accepts the GUI pack, Bravo declines
  cmd('dungeon admin pack Alpha'); cmd('dungeon admin pack Bravo');
  const pack = (b, results) => new Promise((r) => { const tm = setTimeout(() => r(false), 8000);
    b._client.once('add_resource_pack', (pk) => { clearTimeout(tm); for (const res of results) b._client.write('resource_pack_receive', { uuid: pk.uuid, result: res }); r(true); }); });
  const [gotA, gotB] = await Promise.all([pack(A, [3, 4, 0]), pack(B, [1])]);
  ok(gotA && gotB, 'screens: GUI pack offered to both');
  await sleep(1500);
  const openMenu = async (b) => new Promise((r) => { const t = setTimeout(() => r(null), 4000); b.once('windowOpen', (w) => { clearTimeout(t); r(w); }); b.chat('/dungeon menu'); });
  let wa = await openMenu(A); const ta = wa ? JSON.stringify(wa.title) : '';
  ok((ta.includes('\uEB80') || /\\ueb80/i.test(ta)), 'screens: Alpha sees the textured main screen ' + ta.slice(0, 60));
  if (wa) A.closeWindow(wa);
  let wb = await openMenu(B); const tb = wb ? JSON.stringify(wb.title) : '';
  ok(wb && !(tb.includes('\uEB80') || /\\ueb80/i.test(tb)), 'screens: Bravo (no pack) sees the text title ' + tb.slice(0, 60));
  if (wb) B.closeWindow(wb);
  await sleep(500);
  // ---- party
  A.chat('/dungeon invite Bravo');
  ok(await waitFor(() => saw(B, /invited you to a dungeon party/)), 'party: Bravo got the invite');
  B.chat('/dungeon accept Alpha');
  ok(await waitFor(() => saw(A, /Bravo joined the party/)), 'party: Bravo joined');
  // ---- command blocked outside? (not in run -> allowed)
  // ---- start
  let n0 = logLen();
  A.chat('/dungeon play hollow_depths normal');
  ok(await waitFor(() => /Run #1: hollow_depths normal slot 0/.test(logSince(n0)), 9000), 'start: run #1 created after countdown');
  ok(await waitFor(() => Math.abs(A.entity.position.x - W('h', M.h.player_spawn)[0]) < 2 && Math.abs(B.entity.position.z - W('h', M.h.player_spawn)[2]) < 2, 8000), 'start: both teleported to the dungeon spawn ' + A.entity.position);
  for (const b of [A, B]) cmd(`effect give ${b.username} resistance infinite 4 true`), cmd(`effect give ${b.username} regeneration infinite 4 true`);
  await sleep(800);
  // ---- protection
  const below = A.blockAt(A.entity.position.offset(0, -1, 0));
  try { await A.dig(below, true); } catch (e) {}
  await sleep(800);
  let nb = logLen();
  cmd(`execute in minecraft:chickensmp_dungeons if block ${below.position.x} ${below.position.y} ${below.position.z} minecraft:${below.name}`);
  ok(await waitFor(() => /Test passed/.test(logSince(nb)), 3000), 'protect: block under Alpha can\'t be broken (' + below.name + ')');
  A.chat('/spawn');
  ok(await waitFor(() => saw(A, /can't use that in a dungeon/)), 'protect: /spawn is blocked inside the run');
  // ---- chests (own loot)
  const ch = M.h.chests[0].pos;
  tpd('Alpha', ...(`${W('h', ch)[0] + 1} ${ch[1]} ${W('h', ch)[2]}`).split(' '));
  await sleep(2500);
  const cb = A.blockAt(A.entity.position.offset(-1, 0, 0).floored());
  const chestBlock = A.findBlock({ matching: (bl) => bl.name === 'chest', maxDistance: 4 });
  ok(!!chestBlock, 'chest: chest block found next to the marker');
  if (chestBlock) {
    const win = await new Promise((res) => { const t = setTimeout(() => res(null), 4000); A.once('windowOpen', (w) => { clearTimeout(t); res(w); }); A.activateBlock(chestBlock).catch(() => {}); });
    const items = win ? win.containerItems() : [];
    ok(win && items.length > 0, 'chest: loot window with ' + items.length + ' stacks: ' + items.map((i) => i.name + 'x' + i.count).join(','));
    if (win) A.closeWindow(win);
  }
  // ---- walk the regions (tp bots to every spawn point) -> mobs spawn
  n0 = logLen();
  for (const [reg, r] of Object.entries(M.h.regions)) {
    for (const p of r.mob_spawns.slice(0, 1)) { tpd('Alpha', ...(`${W('h', p).join(' ')}`).split(' ')); tpd('Bravo', ...(`${W('h', p).join(' ')}`).split(' ')); await sleep(1500); }
  }
  let st = await status();
  const m = /mobs (\d+)\/(\d+) gate (\w+)/.exec(st);
  ok(m && +m[2] > 30, 'mobs: spawned after walking all areas: ' + (m && m[0]));
  // ---- death + lives
  cmd('effect clear Bravo'); await sleep(300); cmd('kill Bravo');
  ok(await waitFor(() => saw(B, /Lives left: 2/), 6000), 'lives: Bravo died and has 2 lives left');
  await sleep(1500);
  cmd(`effect give Bravo resistance infinite 4 true`);
  ok(B.entity.position.distanceTo(new (require('vec3'))(...W('h', M.h.player_spawn))) < 4, 'lives: Bravo respawned at the checkpoint ' + B.entity.position);
  // ---- kill all mobs -> gate opens
  n0 = logLen();
  for (const t of ['zombie', 'skeleton', 'spider', 'wither_skeleton', 'blaze', 'magma_cube', 'husk', 'stray', 'cave_spider']) cmd(`kill @e[type=minecraft:${t}]`);
  ok(await waitFor(() => saw(A, /THE GATE IS OPEN/i) || /gate true/.test(''), 6000) || /gate true/.test(await status()), 'gate: opened after the mobs were cleared');
  // ---- boss
  const entry = W('h', M.h.boss.arena_center);
  tpd('Alpha', ...(`${entry[0]} ${entry[1]} ${entry[2] - 10}`).split(' ')); tpd('Bravo', ...(`${entry[0] + 2} ${entry[1]} ${entry[2] - 10}`).split(' '));
  ok(await waitFor(async () => /boss \d+\/\d+/.test(await status()), 12000, 1500), 'boss: Molten Warden spawned');
  n0 = logLen();
  await sleep(25000); // let it use abilities
  st = await status();
  const used = [...new Set((logSince(n0).match(/Boss #1: (\w+)/g) || []).map((x) => x.split(': ')[1]))];
  ok(used.length >= 1, 'boss: used abilities ' + used.join(','));
  cmd('execute in minecraft:chickensmp_dungeons run data merge entity @e[type=wither_skeleton,limit=1,sort=nearest] {Health:200f}');
  await sleep(1500);
  st = await status();
  ok(!/Exception/.test(logSince(n0)), 'boss: 25 s of abilities without exceptions (' + (/boss [\d/]+/.exec(st) || [''])[0] + ')');
  n0 = logLen();
  cmd('dungeon admin killboss');
  ok(await waitFor(() => saw(A, /cleared/) && /Reward: moneymanager add Alpha 25000/.test(logSince(n0)), 8000), 'victory: broadcast + reward commands for Alpha');
  ok(/Reward: keymanager add Bravo basic 1/.test(logSince(n0)), 'victory: Bravo got the key reward command');
  ok(await waitFor(() => A.entity.position.distanceTo(home) < 2 && B.entity.position.distanceTo(homeB) < 2, 25000), 'end: both sent back to where they started A ' + A.entity.position + ' / ' + home + ' B ' + B.entity.position + ' / ' + homeB);
  st = await status();
  ok(/runs: 0/.test(st), 'end: no runs left');
  // ---- cooldown
  A.chat('/dungeon play hollow_depths normal');
  ok(await waitFor(() => saw(A, /Cooldown/)), 'cooldown: second start refused');
  // ---- outsiders can't teleport in
  cmd('tp Alpha 10 5 10'); // still overworld, fine
  // ---- frost: solo run, pit rescue, quit + rejoin
  B.chat('/dungeon leave');
  await sleep(500);
  n0 = logLen();
  B.chat('/dungeon play frostfang_caverns hard');
  ok(await waitFor(() => /Run #2: frostfang_caverns hard slot 0/.test(logSince(n0)), 9000), 'frost: solo run started (hard)');
  const fs0 = W('f', M.f.player_spawn);
  ok(await waitFor(() => Math.abs(B.entity.position.x - fs0[0]) < 2 && Math.abs(B.entity.position.z - fs0[2]) < 2, 8000), 'frost: Bravo is at the frost spawn ' + B.entity.position);
  cmd('effect give Bravo resistance infinite 4 true');
  const pit = W('f', M.f.hazards.chasm_pit.center);
  tpd('Bravo', ...(`${pit[0]} ${pit[1] + 2} ${pit[2]}`).split(' '));
  const cp = W('f', M.f.hazards.chasm_pit.checkpoint);
  ok(await waitFor(() => Math.abs(B.entity.position.x - cp[0]) < 1.5 && Math.abs(B.entity.position.z - cp[2]) < 1.5, 6000), 'frost: falling into the abyss teleports back to the bridge ' + B.entity.position);
  B.quit();
  await sleep(2500);
  st = await status();
  ok(/runs: 0/.test(st), 'quit: run ended when the only player left');
  const B2 = await bot('Bravo');
  ok(await waitFor(() => B2.entity.position.distanceTo(homeB) < 6, 8000), 'quit: Bravo is sent back home on rejoin ' + B2.entity.position);
  // ---- nobody can tp into the dungeon world
  n0 = logLen();
  cmd('execute in minecraft:chickensmp_dungeons run tp Bravo 30 101 1060');
  await sleep(1500);
  ok(B2.entity.position.distanceTo(homeB) < 6, 'protect: /tp into the dungeon world is cancelled for non-admins');
  const log = fs.readFileSync(path.join(SRV, 'server.log'), 'utf8');
  ok(!/Exception/.test(log), 'log: no exceptions');
  console.log(fails ? `${fails} FAILED` : 'ALL PASSED');
  process.exit(fails ? 1 : 0);
})();
