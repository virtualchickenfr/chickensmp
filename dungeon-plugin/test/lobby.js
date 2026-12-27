// Lobby test: /dungeon -> hall, NPC menu, gate menu, return portal, spawn portal.
// Needs spawn-portal in the test config: world "world", min [10,-60,0], max [11,-56,3], arrival [6.5,-60,1.5,-90].
const mineflayer = require('mineflayer');
const fs = require('fs');
const path = require('path');
const SRV = process.env.SRV || '/home/claude/srv-dg';
const RES = process.env.RES || path.join(__dirname, '../src/main/resources/dungeons');
const PORT = +(process.env.BOT_PORT || 25599);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const cmd = (c) => fs.appendFileSync(path.join(SRV, 'server.in'), c + '\n');
const logLen = () => fs.statSync(path.join(SRV, 'server.log')).size;
const logSince = (n) => fs.readFileSync(path.join(SRV, 'server.log')).subarray(n).toString('utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0;
const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) fails++; };
const L = JSON.parse(fs.readFileSync(path.join(RES, 'dungeon_lobby.json')));
const O = [0, 0, -1024];
const A = (p) => [p[0] + O[0], p[1] + O[1], p[2] + O[2]];
async function waitFor(fn, ms = 10000, step = 250) { const t = Date.now(); while (Date.now() - t < ms) { if (await fn()) return true; await sleep(step); } return false; }
const near = (b, p, d = 1.5) => Math.hypot(b.entity.position.x - p[0], b.entity.position.z - p[2]) < d;
async function walk(b, target, ms = 6000) {
  const t = Date.now();
  let last = b.entity.position.clone();
  b.stopWalk = false;
  while (Date.now() - t < ms && !b.stopWalk) {
    if (b.entity.position.distanceTo(last) > 4) break;
    last = b.entity.position.clone();
    const dx = target[0] - b.entity.position.x, dz = target[2] - b.entity.position.z;
    if (Math.hypot(dx, dz) < 0.3) break;
    await b.look(Math.atan2(-dx, -dz), 0, true);
    b.setControlState('forward', true);
    await sleep(100);
  }
  b.setControlState('forward', false);
}

(async () => {
  const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: 'Lobbyist', auth: 'offline', version: '1.21.11' });
  b.msgs = [];
  b.on('messagestr', (m) => b.msgs.push(m));
  b.on('title', (t) => b.msgs.push('TITLE ' + JSON.stringify(t)));
  b.on('kicked', (r) => console.log('kicked', JSON.stringify(r)));
  await new Promise((r) => b.once('spawn', r));
  await sleep(1500);
  // /dungeon -> hall
  b.chat('/dungeon');
  const sp = A(L.player_spawn);
  ok(await waitFor(() => near(b, sp) && Math.abs(b.entity.position.y - sp[1]) < 1.1, 10000), '/dungeon teleports into the hall ' + b.entity.position);
  const c = A(L.center);
  cmd(`execute in minecraft:chickensmp_dungeons run tp Lobbyist ${c[0]} ${c[1]} ${c[2] + 8} 180 0`);
  await waitFor(() => Object.values(b.entities).some((e) => e.name === 'mannequin') && Object.values(b.entities).filter((e) => e.name === 'text_display').length >= 4, 30000);
  await waitFor(() => Object.values(b.entities).filter((e) => e.name === "block_display").length >= 6, 15000);
  console.log('at', b.entity.position.toString());
  const ents = Object.values(b.entities);
  const npc = ents.find((e) => e.name === 'mannequin');
  ok(!!npc, 'NPC (mannequin) is there ' + (npc ? npc.position : ents.map((e) => e.name).join(',')));
  const texts = ents.filter((e) => e.name === 'text_display').length, blocks = ents.filter((e) => e.name === 'block_display').length;
  ok(texts >= 4 && blocks >= 6, `labels ${texts} / portal+crystal displays ${blocks}`);
  // /dungeon again in the hall opens the menu
  let w = await new Promise((r) => { const t = setTimeout(() => r(null), 4000); b.once('windowOpen', (x) => { clearTimeout(t); r(x); }); b.chat('/dungeon'); });
  ok(!!w, '/dungeon inside the hall opens the menu');
  if (w) b.closeWindow(w);
  // click the NPC
  if (npc) {
    const nl = npc.position;
    const by = A(L.npc);
    cmd(`execute in minecraft:chickensmp_dungeons run tp Lobbyist ${by[0]} ${by[1]} ${by[2] + 2.5} 180 0`);
    await sleep(1500);
    w = await new Promise((r) => { const t = setTimeout(() => r(null), 4000); b.once('windowOpen', (x) => { clearTimeout(t); r(x); }); b.activateEntity(npc); });
    ok(!!w && /Dungeons|ᴅᴜɴɢᴇᴏɴꜱ|ᴅᴜɴɢᴇᴏɴѕ|EB80|\uEB80/i.test(JSON.stringify(w.title)) , 'NPC click opens the dungeon menu ' + (w ? JSON.stringify(w.title).slice(0, 50) : ''));
    if (w) b.closeWindow(w);
    await sleep(500);
    w = await new Promise((r) => { const t = setTimeout(() => r(null), 4000); b.once('windowOpen', (x) => { clearTimeout(t); r(x); }); b.attack(npc); });
    ok(!!w, 'hitting the NPC opens the menu too (Bedrock)');
    if (w) b.closeWindow(w);
  }
  // start a run from inside the hall
  cmd('dungeon admin cooldown Lobbyist');
  b.chat('/dungeon play hollow_depths normal');
  await sleep(3000);
  ok(!b.msgs.some((m) => /dungeon world|cancelled/i.test(m)), 'a run can be started from the hall');
  ok(await waitFor(() => b.entity.position.z >= 0, 30000), 'teleported into the dungeon ' + b.entity.position);
  b.chat('/dungeon leave');
  ok(await waitFor(() => near(b, sp, 3) || (b.entity.position.z < 0 && b.entity.position.z > -1024), 20000), 'after leaving you are back in the hall ' + b.entity.position);
  await sleep(1500);
  // west gate -> difficulty menu
  const g = L.gates.hollow_depths;
  const gin = A([g.min[0] + 0.5, g.min[1], (g.min[2] + g.max[2]) / 2]);
  cmd(`execute in minecraft:chickensmp_dungeons run tp Lobbyist ${gin[0] + 4} ${gin[1]} ${gin[2]} 90 0`);
  await sleep(1500);
  const wp = new Promise((r) => { const t = setTimeout(() => r(null), 7000); b.once('windowOpen', (x) => { clearTimeout(t); b.stopWalk = true; r(x); }); });
  walk(b, gin, 4000);
  w = await wp;
  ok(!!w, 'walking into the Hollow Depths gate opens a menu ' + (w ? JSON.stringify(w.title).slice(0, 60) : ''));
  if (w) b.closeWindow(w);
  await sleep(800);
  ok(b.entity.position.x > gin[0] + 1, 'pushed back out of the gate ' + b.entity.position.x.toFixed(1));
  // return portal -> spawn-portal arrival (test world)
  const r = L.return_portal;
  const rin = A([(r.min[0] + r.max[0]) / 2, r.min[1], r.min[2] + 0.5]);
  cmd(`execute in minecraft:chickensmp_dungeons run tp Lobbyist ${rin[0]} ${rin[1]} ${rin[2] - 3} 0 0`);
  await sleep(1500);
  await walk(b, rin, 3000);
  ok(await waitFor(() => near(b, [6.5, -60, 1.5]), 6000), 'return portal brings you to the spawn arrival ' + b.entity.position);
  await sleep(2000);
  // spawn portal (in "world" at x 10, z 0..3) -> hall
  const sents = Object.values(b.entities).filter((e) => e.name === 'block_display' && Math.abs(e.position.x - 10) < 2).length;
  ok(sents >= 2, 'spawn portal membrane is shown (' + sents + ')');
  await walk(b, [10.5, -60, 1.5], 3000);
  ok(await waitFor(() => near(b, sp), 6000), 'spawn portal brings you into the hall ' + b.entity.position);
  ok(b.msgs.some((m) => /DELVERS/.test(m)), 'hall title shown');
  // protection in the hall
  await sleep(1000);
  const below = b.blockAt(b.entity.position.offset(0, -1, 0));
  try { await b.dig(below, true); } catch (e) {}
  await sleep(600);
  await sleep(1500);
  const after = b.blockAt(below.position);
  ok(after && after.name === below.name, 'hall floor can\'t be broken (' + below.name + ' -> ' + (after && after.name) + ')');
  // leave with /spawn works (no run)
  // logging out in the hall puts you at the spawn portal (the dungeon world is recreated at every start)
  b.quit();
  await sleep(2500);
  const b2 = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: 'Lobbyist', auth: 'offline', version: '1.21.11' });
  await new Promise((r) => b2.once('spawn', r));
  await waitFor(() => near(b2, [6.5, -60, 1.5], 2), 8000);
  ok(near(b2, [6.5, -60, 1.5], 2), 'quit in the hall -> rejoin at the spawn portal ' + b2.entity.position);
  b2.quit();
  console.log(fails ? `FAILED ${fails}` : 'ALL PASSED');
  process.exit(fails ? 1 : 0);
})();
