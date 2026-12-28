// The boss model stays upright after the boss was teleported (blink, leash) and a dash into a player at the same spot doesn't fail.
// Run from the server dir: BOT_PORT=25599 node tilttest.js
const mineflayer = require('mineflayer'); const fs = require('fs');
const sleep = (ms) => new Promise(r => setTimeout(r, ms)); const cmd = (c) => fs.appendFileSync('server.in', c + '\n');
const logLen = () => fs.readFileSync('server.log', 'utf8').length;
const since = (n) => fs.readFileSync('server.log', 'utf8').slice(n).replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== '' ? '  [' + x + ']' : '')); if (!c) fails++; };
const PORT = +(process.env.BOT_PORT || 25599), W = 'minecraft:chickensmp_dungeons';
(async () => {
  const A = await new Promise(r => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: 'Alpha', auth: 'offline', version: '1.21.11' }); b.once('spawn', () => r(b)); }); await sleep(1500);
  for (const [d, type, c, ab] of [['void_rift', 'wither_skeleton', [120.5, 28, 2616.5], 'blink'], ['hollow_depths', 'wither_skeleton', [198.5, 18, 580.5], 'dash']]) {
    cmd('execute in minecraft:overworld run tp Alpha 0 -60 0'); await sleep(500);
    cmd('dungeon admin cooldown Alpha'); let n = logLen(); cmd(`dungeon admin start ${d} normal Alpha`); await sleep(9000);
    ok(new RegExp(`Run #\\d+: ${d} normal`).test(since(n)), d + ' started');
    for (const e of ['resistance', 'regeneration', 'saturation']) cmd(`effect give Alpha ${e} infinite 4 true`);
    cmd('dungeon admin opengate'); await sleep(800); cmd(`execute in ${W} run tp Alpha ${c[0]} ${c[1]} ${c[2] - 7}`); await sleep(8000);
    const boss = `@e[type=${type},x=${c[0]},y=${c[1]},z=${c[2]},distance=..25,limit=1,sort=nearest]`;
    n = logLen(); cmd('dungeon admin ability ' + ab);
    for (let i = 0; i < 12; i++) { await sleep(400); if (ab === 'dash') cmd(`execute in ${W} at ${boss} run tp Alpha ~ ~ ~`); }
    ok(!/Exception|ability failed/.test(since(n)), d + ': ' + ab + ' without errors');
    cmd(`execute in ${W} run minecraft:tp ${boss} ${c.join(' ')} 140 25`); await sleep(1000);
    n = logLen(); cmd(`execute in ${W} at ${boss} as @e[type=item_display,distance=..8] run data get entity @s Rotation`); await sleep(900);
    const rot = [...since(n).matchAll(/entity data: \[(-?[\d.]+)f, (-?[\d.]+)f\]/g)].map(m => [+m[1], +m[2]]);
    ok(rot.length > 8 && rot.every(r => r[0] === 0 && r[1] === 0), d + ': model upright after a teleport', rot.length + ' parts, ' + JSON.stringify(rot[0]));
    n = logLen(); cmd('dungeon admin killboss'); await sleep(6000);
    cmd(`execute in ${W} run execute if entity @e[type=item_display,x=${c[0]},y=${c[1]},z=${c[2]},distance=..12]`); await sleep(700);
    ok(!/Exception/.test(since(n)), d + ': boss death without errors'); await sleep(16000);
  }
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
