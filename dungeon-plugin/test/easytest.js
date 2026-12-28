// Easy difficulty + no shulkers: menu, lives, mobs, boss health. Env like test.js
const mineflayer = require('mineflayer'), fs = require('fs'), path = require('path');
const SRV = process.env.SRV || '/home/claude/srv-dg', RES = process.env.RES || path.join(__dirname, '../src/main/resources/dungeons');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms)), cmd = (c) => fs.appendFileSync(SRV + '/server.in', c + '\n');
const log = () => fs.readFileSync(SRV + '/server.log', 'utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) fails++; };
const ask = async (c, ms = 900) => { const n = log().length; cmd(c); await sleep(ms); return log().slice(n); };
(async () => {
  const b = mineflayer.createBot({ host: '127.0.0.1', port: 25599, username: 'Easy1', auth: 'offline', version: '1.21.11' }); const msgs = [];
  b.on('messagestr', (m) => msgs.push(m)); await new Promise((r) => b.once('spawn', r)); await sleep(1500);
  await ask('op Easy1'); b.chat('/dungeon menu'); const w = await new Promise((r) => b.once('windowOpen', r)); await sleep(300);
  const next = new Promise((r) => b.once('windowOpen', r)); b.clickWindow(16, 0, 0).catch(() => {}); const d = await next; await sleep(500);
  const at = [9, 11, 13, 16].map((s) => d.slots[s] && d.slots[s].name);
  ok(at.join() === 'light_blue_dye,lime_dye,orange_dye,red_dye', 'menu: easy, normal, hard, nightmare ' + at);
  const lore = JSON.stringify(d.slots[9]); ok(/x0\.5/.test(lore) && /10,000/.test(lore), 'menu: easy values');
  b.closeWindow(d); cmd('minecraft:gamemode creative Easy1');
  const M = JSON.parse(fs.readFileSync(RES + '/void_rift.json')); const all = {};
  for (const diff of ['easy', 'nightmare']) {
    cmd('dungeon admin cooldown Easy1'); msgs.length = 0; await ask('dungeon admin start void_rift ' + diff + ' Easy1', 11000);
    let n = 0, sh = 0; const points = M.spawns || M.mobs || M.regions; const list = [];
    for (const [k, v] of Object.entries(points)) for (const p of (Array.isArray(v) ? v : v.mob_spawns || v.spawns || v.points || [])) list.push([k, p]);
    const seen = {}; for (const [k, p] of list) { if (seen[k]) continue; seen[k] = 1; cmd(`execute in minecraft:chickensmp_dungeons run minecraft:tp Easy1 ${p[0]} ${p[1] + 2} ${p[2] + 2048}`); await sleep(1500); }
    const st = await ask('dungeon admin status'); console.log(diff, Object.keys(seen).length + ' regions', st.split('\n').filter((l) => /void_rift/.test(l)).join(' ').slice(0, 200));
    ok(st.includes('Easy1(' + (diff === 'easy' ? 5 : 3) + ')'), diff + ': lives'); const s2 = await ask('execute in minecraft:chickensmp_dungeons if entity @e[type=minecraft:shulker]'); ok(/failed/i.test(s2) && !/passed/i.test(s2), diff + ': no shulker');
    const s3 = await ask('execute in minecraft:chickensmp_dungeons if entity @e[type=minecraft:skeleton]'); console.log(diff, 'skeletons', (s3.match(/count: (\d+)/i) || [])[1]);
    const hp = await ask('execute in minecraft:chickensmp_dungeons as @e[type=minecraft:skeleton,limit=1] run data get entity @s Health'); all[diff] = +(hp.match(/([\d.]+)f/) || [])[1]; console.log(diff, 'skeleton health', all[diff]);
    await ask('dungeon admin stop', 5000);
  }
  ok(all.easy === 30, 'easy: skeleton 30 health (20 x 0.5 x 3)');
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
