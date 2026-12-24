// Bosses never regain health: Herald crystals shield (half damage) instead of healing, instant damage / regeneration do nothing.
// Run from the server dir: BOT_PORT=25599 node healtest.js
const mineflayer = require('mineflayer'); const fs = require('fs');
const sleep = (ms) => new Promise(r => setTimeout(r, ms)); const cmd = (c) => fs.appendFileSync('server.in', c + '\n');
const logLen = () => fs.readFileSync('server.log', 'utf8').length;
const since = (n) => fs.readFileSync('server.log', 'utf8').slice(n).replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== '' ? '  [' + x + ']' : '')); if (!c) fails++; };
const PORT = +(process.env.BOT_PORT || 25599), W = 'minecraft:chickensmp_dungeons', C = [120.5, 28, 2616.5];
const SEL = `@e[type=wither_skeleton,x=${C[0]},y=${C[1]},z=${C[2]},distance=..20,limit=1,sort=nearest,nbt={Tags:[]}]`;
const hp = async () => { const n = logLen(); cmd(`execute in ${W} as @e[type=wither_skeleton,x=${C[0]},y=${C[1]},z=${C[2]},distance=..20] if data entity @s attributes[{id:"minecraft:max_health"}] run data get entity @s Health`); await sleep(800);
  const m = [...since(n).matchAll(/has the following entity data: ([\d.]+)f/g)].map(x => +x[1]); return m.length ? Math.max(...m) : NaN; };
(async () => {
  const A = await new Promise(r => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: 'Alpha', auth: 'offline', version: '1.21.11' }); b.once('spawn', () => r(b)); }); await sleep(1500);
  cmd('dungeon admin cooldown Alpha'); let n = logLen(); cmd('dungeon admin start void_rift normal Alpha'); await sleep(9000);
  ok(/Run #\d+: void_rift normal/.test(since(n)), 'run started');
  for (const e of ['resistance', 'regeneration', 'saturation']) cmd(`effect give Alpha ${e} infinite 4 true`);
  cmd('dungeon admin opengate'); await sleep(800); cmd(`execute in ${W} run tp Alpha ${C[0] - 6} ${C[1]} ${C[2] - 6}`); await sleep(8000);
  const bossSel = `@e[type=wither_skeleton,x=${C[0]},y=${C[1]},z=${C[2]},distance=..20,limit=1,sort=nearest]`;
  cmd(`execute in ${W} run damage ${bossSel} 300 minecraft:generic`); await sleep(1000);
  const h0 = await hp(); ok(h0 > 0, 'boss hurt', h0);
  cmd(`execute in ${W} run effect give ${bossSel} instant_damage 1 4`); cmd(`execute in ${W} run effect give ${bossSel} regeneration 10 5`); await sleep(3500);
  const h1 = await hp(); ok(h1 <= h0, 'no health back from instant damage / regeneration', h0 + ' -> ' + h1);
  cmd('effect clear ' + bossSel);
  n = logLen(); cmd('dungeon admin ability crystals'); await sleep(4500);
  ok(!/Exception/.test(since(n)), 'crystals spawned without errors');
  const h2 = await hp(); await sleep(3000); const h3 = await hp(); ok(h3 <= h2, 'crystals do not heal', h2 + ' -> ' + h3);
  cmd(`execute in ${W} run damage ${bossSel} 100 minecraft:generic`); await sleep(800); const h4 = await hp();
  cmd(`execute in ${W} run kill @e[type=end_crystal,x=${C[0]},y=${C[1]},z=${C[2]},distance=..40]`); await sleep(1500);
  cmd(`execute in ${W} run damage ${bossSel} 100 minecraft:generic`); await sleep(800); const h5 = await hp();
  ok(Math.abs((h3 - h4) * 2 - (h4 - h5)) < 1 || (h3 - h4) < (h4 - h5), 'half damage while crystals stand', `${(h3 - h4).toFixed(1)} vs ${(h4 - h5).toFixed(1)}`);
  cmd('dungeon admin stop'); await sleep(1500);
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
