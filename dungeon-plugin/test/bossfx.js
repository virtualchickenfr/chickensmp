// Boss models + all boss abilities on both dungeons. Alpha accepts the dungeon pack (sees the item-model rig),
// Bravo declines (sees the block-display copy). Run from the server dir: BOT_PORT=25599 node bossfx.js
const mineflayer = require('mineflayer'); const fs = require('fs');
const sleep = (ms) => new Promise(r => setTimeout(r, ms)); const cmd = (c) => fs.appendFileSync('server.in', c + '\n');
const logLen = () => fs.readFileSync('server.log', 'utf8').length;
const since = (n) => fs.readFileSync('server.log', 'utf8').slice(n).replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) fails++; };
const PORT = +(process.env.BOT_PORT || 25599);
const bot = (n) => new Promise(r => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: n, auth: 'offline', version: '1.21.11' }); b.once('spawn', () => r(b)); });
const W = 'minecraft:chickensmp_dungeons';
const count = async (type, c, r) => { const n = logLen(); cmd(`execute in ${W} if entity @e[type=${type},x=${c[0]},y=${c[1]},z=${c[2]},distance=..${r}]`); await sleep(700);
  const m = /Test passed, count: (\d+)/.exec(since(n)); return m ? +m[1] : 0; };
const seen = (b, name, c, r) => Object.values(b.entities).filter(e => e.name === name && e.position.distanceTo({ x: c[0], y: c[1], z: c[2] }) < r).length;
(async () => {
  const A = await bot('Alpha'), B = await bot('Bravo'); await sleep(1500);
  { const n0 = logLen(); cmd('dungeon admin debug'); await sleep(700); if (/Debug log .*off/.test(since(n0))) cmd('dungeon admin debug'); }
  cmd('dungeon admin pack Alpha'); cmd('dungeon admin pack Bravo');
  const pack = (b, results) => new Promise((r) => { const tm = setTimeout(() => r(false), 8000);
    b._client.once('add_resource_pack', (pk) => { clearTimeout(tm); for (const res of results) b._client.write('resource_pack_receive', { uuid: pk.uuid, result: res }); r(true); }); });
  ok((await Promise.all([pack(A, [3, 4, 0]), pack(B, [1])])).every(x => x), 'pack offered');
  await sleep(1000);
  const bosses = [
    { d: 'hollow_depths', c: [198.5, 18, 580.5], ab: ['slam', 'fireRing', 'beam', 'dash', 'pull', 'summon', 'eruption', 'sweep', 'meteors'] },
    { d: 'frostfang_caverns', c: [150.5, 28, 1634.5], ab: ['spikes', 'nova', 'beam', 'twin', 'avalanche', 'blizzard', 'summon', 'crystals', 'prison'] },
    { d: 'void_rift', c: [120.5, 28, 2616.5], ab: ['beam', 'blink', 'bullets', 'breath', 'rift', 'summon', 'crystals', 'sweep'] }];
  if (process.env.ONLY) bosses.splice(0, bosses.length, ...bosses.filter(b => b.d.startsWith(process.env.ONLY)));
  for (const bs of bosses) {
    console.log('--- ' + bs.d);
    cmd('dungeon admin cooldown Alpha'); cmd('dungeon admin cooldown Bravo');
    let n = logLen(); cmd(`dungeon admin start ${bs.d} normal Alpha Bravo`); await sleep(9000);
    ok(new RegExp(`Run #\\d+: ${bs.d} normal`).test(since(n)), bs.d + ' run started');
    for (const b of ['Alpha', 'Bravo']) { cmd(`effect give ${b} resistance infinite 4 true`); cmd(`effect give ${b} regeneration infinite 4 true`); cmd(`effect give ${b} saturation infinite 4 true`); }
    cmd('dungeon admin opengate'); await sleep(1000);
    const c = bs.c;
    cmd(`execute in ${W} run tp Alpha ${c[0] - 6} ${c[1]} ${c[2] - 6}`); cmd(`execute in ${W} run tp Bravo ${c[0] + 6} ${c[1]} ${c[2] - 6}`);
    await sleep(7000);
    await sleep(1500);
    const ai = seen(A, 'item_display', c, 16), ab = seen(A, 'block_display', c, 16), bi = seen(B, 'item_display', c, 16), bb = seen(B, 'block_display', c, 16);
    ok(ai >= 11 && ab < 60, `pack player sees the item-model rig (items ${ai}, blocks ${ab})`);
    ok(bi === 0 && bb >= 55, `no-pack player sees the block copy (items ${bi}, blocks ${bb})`);
    const boss = Object.values(A.entities).find(e => (e.name === 'wither_skeleton' || e.name === 'stray') && e.position.distanceTo({ x: c[0], y: c[1], z: c[2] }) < 16);
    ok(!!boss, 'boss entity visible to the client');
    for (const a of bs.ab) {
      n = logLen(); cmd('dungeon admin ability ' + a);
      const t0 = Date.now(); let fired = false, bd = 0;
      while (Date.now() - t0 < 9000) { await sleep(500); const s = since(n); if (new RegExp(`Boss #\\d+: ${a === 'twin' ? 'twin beam' : a}\\b`).test(s) || false) fired = true;
        bd = Math.max(bd, seen(B, 'block_display', c, 60)); if (fired && Date.now() - t0 > 6000) break; }
      ok(fired && !/Exception|Boss ability failed/.test(since(n)), `${bs.d}: ability ${a}` + (/(beam|twin|sweep|crystals|eruption|avalanche|rift|breath)/.test(a) ? ` (max block displays seen ${bd})` : ''));
      await sleep(a.includes('beam') || a === 'twin' || a === 'sweep' ? 5500 : 1500);
    }
    // phase change + enrage
    n = logLen(); cmd(`execute in ${W} run data merge entity @e[type=${bs.d.startsWith('frost') ? 'stray' : 'wither_skeleton'},limit=1,sort=nearest,x=${c[0]},y=${c[1]},z=${c[2]}] {Health:150f}`);
    await sleep(3000);
    cmd('dungeon admin status'); await sleep(700);
    n = logLen(); cmd('dungeon admin killboss'); await sleep(2500);
    ok(/Reward: moneymanager add Alpha/.test(since(n)), 'boss killed, rewards');
    await sleep(4000);
    const left = seen(A, 'item_display', c, 30) + seen(B, 'block_display', c, 30);
    ok(left === 0, 'model removed after the death animation (left ' + left + ')');
    await sleep(14000);
  }
  const log = fs.readFileSync('server.log', 'utf8'); ok(!/Exception/.test(log), 'no exceptions');
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(0);
})();
