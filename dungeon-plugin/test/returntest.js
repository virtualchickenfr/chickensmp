// A run starts although returns.yml (old format) holds a place in the dungeon world, which is recreated at every start.
// Before the server start: node returntest.js prepare   After it: BOT_PORT=25599 node returntest.js
const fs = require('fs'), F = 'plugins/ChickenSMPDungeons/returns.yml';
const loc = (u, w) => `${u}:\n  ==: org.bukkit.Location\n  world: ${w}\n  x: 56.5\n  y: 12.0\n  z: -980.5\n  pitch: 0.0\n  yaw: 0.0\n`;
if (process.argv[2] === 'prepare') { fs.writeFileSync(F, loc('11111111-1111-1111-1111-111111111111', 'chickensmp_dungeons') + loc('22222222-2222-2222-2222-222222222222', 'chickensmp_event_gone') + loc('33333333-3333-3333-3333-333333333333', 'world')); process.exit(0); }
const mineflayer = require('mineflayer'); const sleep = ms => new Promise(r => setTimeout(r, ms)), cmd = c => fs.appendFileSync('server.in', c + '\n'), log = () => fs.readFileSync('server.log', 'utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== '' ? '  [' + x + ']' : '')); if (!c) fails++; };
const dim = async () => { const n = log().length; cmd('data get entity Alpha Dimension'); await sleep(600); return (log().slice(n).match(/entity data: "([^"]+)"/) || [])[1]; };
(async () => {
  await new Promise(r => mineflayer.createBot({ host: '127.0.0.1', port: +(process.env.BOT_PORT || 25599), username: 'Alpha', auth: 'offline', version: '1.21.11' }).once('spawn', r)); await sleep(1500);
  cmd('execute in minecraft:overworld run tp Alpha 5 -60 5'); await sleep(500); cmd('dungeon admin cooldown Alpha'); cmd('dungeon admin start frostfang_caverns nightmare Alpha'); await sleep(10000);
  ok(await dim() === 'minecraft:chickensmp_dungeons', 'player is in the dungeon'); cmd('dungeon admin status'); await sleep(500); ok(/RUNNING/.test(log().slice(-1500)), 'run is running'); ok(!/World unloaded|Couldn't save/.test(log()), 'saved without errors');
  console.log(fs.readFileSync(F, 'utf8').trim()); cmd('dungeon admin stop'); await sleep(17000); ok(await dim() === 'minecraft:overworld', 'back where he came from'); ok(!/Couldn't save|World unloaded/.test(log()), 'no errors'); console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(fails);
})();
