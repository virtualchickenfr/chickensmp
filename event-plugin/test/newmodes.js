// Mace Roulette, Pillars of Fortune, Murder Mystery: start, core rule, end, items restored.
const mineflayer = require('mineflayer');
const fs = require('fs');
const PORT = +(process.env.BOT_PORT || 25565);
const ONLY = process.env.ONLY ? process.env.ONLY.split(',') : null;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let failed = 0;
const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) failed++; };
const con = (c) => fs.appendFileSync('server.in', c + '\n');
const log = () => fs.readFileSync('server.log', 'utf8');
let mark = 0;
const since = () => log().slice(mark).replace(/\x1b\[[0-9;]*m/g, '');
const setMark = () => { mark = log().length; };
const waitLog = async (re, ms = 15000) => { const t = Date.now(); while (Date.now() - t < ms) { if (re.test(since())) return true; await sleep(200); } return false; };
const has = (b, n) => b.inventory.items().some((i) => i.name === n);
const count = (b, n) => b.inventory.items().filter((i) => i.name === n).reduce((a, i) => a + i.count, 0);
const run = (n) => !ONLY || ONLY.includes(n);
function bot(name) {
  return new Promise((resolve) => {
    const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, auth: 'offline', version: '1.21.11' });
    b.msgs = []; b.on('messagestr', (m) => b.msgs.push(m));
    b.once('spawn', () => resolve(b)); b.once('error', () => resolve(b)); setTimeout(() => resolve(b), 25000);
  });
}
async function stock(b, item, n, x, z) {
  con(`clear ${b.username}`); await sleep(300);
  con(`give ${b.username} ${item} ${n}`); con(`tp ${b.username} ${x} -60 ${z}`); con(`gamemode survival ${b.username}`); await sleep(1200);
}
async function open(args) { setMark(); con('event create ' + args); return await waitLog(/is open for joining/, 60000); }
async function joinAll(bots) { for (const b of bots) { b.chat('/event join'); await sleep(400); } await sleep(1200); }
async function startGame() { setMark(); con('event start'); return await waitLog(/has started with/, 30000); }
function back(b, item, n, label) { ok(count(b, item) === n && b.inventory.items().length === 1, `${label}: ${b.username} got exactly ${n} ${item} back (${b.inventory.items().map(i => i.name + 'x' + i.count)})`); }

(async () => {
  const A = await bot('Alpha'), B = await bot('Bravo'), C = await bot('Charlie');
  await sleep(1500);
  for (const b of [A, B, C]) con('deop ' + b.username);
  con('difficulty peaceful');

  if (run('mace')) {
    await stock(A, 'diamond', 3, 10, 10); await stock(B, 'emerald', 4, 12, 10); await stock(C, 'coal', 5, 14, 10);
    ok(await open('mace 60 0'), 'mace: opened');
    await joinAll([A, B, C]);
    ok(await startGame(), 'mace: started');
    const tw = Date.now(); while (Date.now() - tw < 20000 && ![A, B, C].some((b) => has(b, 'mace'))) await sleep(300);
    await sleep(500);
    const macer = [A, B, C].find((b) => has(b, 'mace'));
    ok(!!macer, 'mace: one player has the mace (' + (macer && macer.username) + ')');
    ok([A, B, C].filter((b) => has(b, 'mace')).length === 1, 'mace: only one mace');
    ok(macer && has(macer, 'wind_charge'), 'mace: macer has wind charges');
    if (macer) {
      const victim = [A, B, C].find((b) => b !== macer);
      // normal hit on the ground does nothing
      setMark();
      con(`tp ${macer.username} ${victim.username}`); await sleep(800);
      macer.attack(victim.entity); await sleep(800);
      ok(!/is out/.test(since()), 'mace: hit on the ground does not knock out');
      // smash from above
      const p = victim.entity.position;
      con(`execute as ${macer.username} at ${victim.username} run tp @s ~ ~5 ~`);
      for (let i = 0; i < 30; i++) {
        await sleep(50);
        const d = macer.entity.position.distanceTo(victim.entity.position);
        if (macer.entity.velocity.y < -0.3 && d < 3) { macer.attack(victim.entity); break; }
      }
      ok(await waitLog(/is out \(by /, 4000), 'mace: smash attack knocks out');
    }
    setMark(); con('event stop');
    ok(await waitLog(/deleted/, 40000), 'mace: ended, world deleted');
    await sleep(2000);
    back(A, 'diamond', 3, 'mace'); back(B, 'emerald', 4, 'mace'); back(C, 'coal', 5, 'mace');
  }

  if (run('pillars')) {
    await stock(A, 'diamond', 2, 10, 20); await stock(B, 'emerald', 2, 12, 20); await stock(C, 'coal', 2, 14, 20);
    ok(await open('pillars 60 0'), 'pillars: opened');
    await joinAll([A, B, C]);
    ok(await startGame(), 'pillars: started');
    await sleep(8000);
    const under = A.blockAt(A.entity.position.offset(0, -1, 0));
    ok(under && under.name === 'bedrock', 'pillars: standing on a bedrock pillar (' + (under && under.name) + ')');
    ok(A.inventory.items().length >= 1 && B.inventory.items().length >= 1, 'pillars: got random items (' + A.inventory.items().map(i => i.name) + ')');
    ok(!has(A, 'diamond'), 'pillars: own items are stored away');
    { const n0 = A.inventory.items().reduce((a, i) => a + i.count, 0); const first = A.inventory.items()[0];
      await A.tossStack(first).catch(() => {}); await sleep(800);
      const n1 = A.inventory.items().reduce((a, i) => a + i.count, 0);
      ok(n1 < n0, `pillars: dropping an item works (${n0} -> ${n1})`); }
    { con(`give ${A.username} nautilus_shell[custom_data={PublicBukkitValues:{"chickensmpevents:pf":"lucky","chickensmpevents:kit":1b}}] 1`); await sleep(800);
      const sh = A.inventory.items().find((i) => i.name === 'nautilus_shell');
      if (sh) { await A.equip(sh, 'hand'); const c0 = A.inventory.items().length; A.activateItem(); await sleep(800); A.deactivateItem();
        ok(!has(A, 'nautilus_shell') && A.inventory.items().length >= c0, 'pillars: Lucky Shell gives items (' + c0 + ' -> ' + A.inventory.items().length + ')'); }
      else ok(false, 'pillars: lucky shell given'); }
    { con(`give ${A.username} feather[custom_data={PublicBukkitValues:{"chickensmpevents:pf":"leap","chickensmpevents:kit":1b}}] 1`); await sleep(800);
      const f = A.inventory.items().find((i) => i.name === 'feather'); await A.equip(f, 'hand'); const y0 = A.entity.position.y;
      let gotVel = null; A._client.on('entity_velocity', (pk) => { if (pk.entityId === A.entity.id && pk.velocity.y > 0.3) gotVel = pk.velocity; });
      A.activateItem(); let maxY = y0; for (let i = 0; i < 10; i++) { await sleep(100); maxY = Math.max(maxY, A.entity.position.y); } A.deactivateItem();
      setMark(); con('data get entity Alpha Pos'); await sleep(500); const mm = since().match(/Pos.*?\[([-0-9.]+)d, ([-0-9.]+)d, ([-0-9.]+)d\]/); console.log('server pos after leap', mm && mm[0], 'y0', y0);
      if (mm) maxY = Math.max(maxY, +mm[2]);
      ok(maxY > y0 + 1 || gotVel, 'pillars: Leap Feather launches (vel packet ' + JSON.stringify(gotVel) + ' ' + (maxY - y0).toFixed(2) + ' feather=' + has(A,'feather') + ' vel=' + JSON.stringify(A.entity.velocity) + ')'); await sleep(3000); }
    setMark(); con(`execute as ${C.username} at @s run tp @s ~ 20 ~`);
    ok(await waitLog(/Charlie is out/, 6000), 'pillars: falling into the void = out');
    setMark(); con('event stop');
    ok(await waitLog(/deleted/, 40000), 'pillars: ended');
    await sleep(2000);
    back(A, 'diamond', 2, 'pillars'); back(B, 'emerald', 2, 'pillars'); back(C, 'coal', 2, 'pillars');
  }

  if (run('murder')) {
    await stock(A, 'diamond', 1, 10, 30); await stock(B, 'emerald', 1, 12, 30); await stock(C, 'coal', 1, 14, 30);
    ok(await open('murder 60 0'), 'murder: opened');
    await joinAll([A, B, C]);
    setMark();
    ok(await startGame(), 'murder: started');
    ok(await waitLog(/Murder Mystery roles: murderer=(\w+), detective=(\w+)/, 15000), 'murder: roles given');
    const m = since().match(/murderer=(\w+), detective=(\w+)/);
    const bots = { Alpha: A, Bravo: B, Charlie: C };
    const M = bots[m[1]], D = bots[m[2]], I = [A, B, C].find((b) => b !== M && b !== D);
    await sleep(1000);
    ok(has(D, 'bow') && has(D, 'arrow'), 'murder: detective has bow + arrow');
    ok(!has(M, 'iron_sword'), 'murder: no sword during the grace time');
    await sleep(11000);
    ok(has(M, 'iron_sword'), 'murder: murderer got the sword');
    // innocent can't hurt anyone
    setMark(); con(`tp ${I.username} ${D.username}`); await sleep(600); I.attack(D.entity); await sleep(600);
    ok(!/is out/.test(since()), 'murder: innocent hit does nothing');
    // murderer kills the detective -> the kill message does not name him
    M.setQuickBarSlot(1);
    setMark(); con(`tp ${M.username} ${D.username}`); await sleep(700); M.attack(D.entity);
    ok(await waitLog(/is out \(was killed\)/, 4000), 'murder: kill without naming the killer');
    ok(!new RegExp('is out \\(by ' + M.username).test(since()), 'murder: killer stays secret');
    ok(await waitLog(/detective is dead/i, 3000) || /detective is dead/i.test(I.msgs.join('\n')), 'murder: bow dropped');
    // innocent picks up the bow
    con(`tp ${I.username} ${D.username}`); await sleep(300);
    con(`execute as ${I.username} at @s run tp @s ~ ~ ~`); await sleep(1500);
    // murderer kills the last innocent -> murderer wins
    setMark(); con(`tp ${M.username} ${I.username}`); await sleep(700); M.attack(I.entity);
    ok(await waitLog(/the murderer won/, 6000), 'murder: murderer wins when everyone is dead');
    ok(await waitLog(/deleted/, 40000), 'murder: ended');
    await sleep(2000);
    back(A, 'diamond', 1, 'murder'); back(B, 'emerald', 1, 'murder'); back(C, 'coal', 1, 'murder');
  }

  console.log(failed ? `FAILED ${failed}` : 'ALL PASSED');
  process.exit(failed ? 1 : 0);
})();
