// Relics + boss chest. Run from the test server folder: BOT_PORT=25599 node relictest.js
const mineflayer = require('mineflayer'), fs = require('fs');
const PORT = +(process.env.BOT_PORT || 25599), SRV = process.env.SRV || process.cwd();
const sleep = ms => new Promise(r => setTimeout(r, ms));
const size = () => fs.statSync(SRV + '/server.log').size;
const since = n => fs.readFileSync(SRV + '/server.log').subarray(n).toString('utf8').replace(/\x1b\[[0-9;]*m/g, '');
const cmd = c => fs.appendFileSync(SRV + '/server.in', c + '\n');
let fails = 0; const ok = (c, m, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== '' ? '  [' + x + ']' : '')); if (!c) fails++; };
async function ask(c, re, ms = 3000) { const n = size(); cmd(c); const t = Date.now(); while (Date.now() - t < ms) { const m = since(n).match(re); if (m) return m[1]; await sleep(40); } return null; }
const health = async n => parseFloat(await ask(`data get entity ${n} Health`, new RegExp(n + ' has the following entity data: ([\\d.]+)f')));
const hand = async n => await ask(`data get entity ${n} SelectedItem`, new RegExp(n + ' has the following entity data: (\\{.*\\})'));
const pos = async n => (await ask(`data get entity ${n} Pos`, new RegExp(n + ' has the following entity data: \\[(.*)\\]'))).split(',').map(parseFloat);
const join = async n => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: n, auth: 'offline', version: '1.21.11' }); b.on('error', () => {}); b.on('kicked', r => console.log(n, 'kicked', JSON.stringify(r).slice(0, 200))); await new Promise(r => b.once('spawn', r)); await sleep(1200); return b; };
const X = 1000, Y = 101, Z = 1000;
let a, v;
async function setup(dist = 5) {
  cmd('execute in minecraft:overworld run tp Vic ' + [X + .5, Y, Z + .5 + dist, 180, 0].join(' ')); cmd('execute in minecraft:overworld run tp Att ' + [X + .5, Y, Z + .5, 0, 0].join(' '));
  cmd('effect clear Vic'); cmd('attribute Vic minecraft:max_health base set 200'); cmd('effect give Vic minecraft:instant_health 1 20 true'); await sleep(700);
}
async function give(id) { cmd('clear Att'); cmd('dungeon admin relic ' + id + ' Att'); await sleep(500); a.setQuickBarSlot(0); await sleep(200); }
const use = async () => { await a.look(Math.PI, 0, true); await sleep(80); a.activateItem(); };
const model = s => (s.match(/"minecraft:item_model": "([^"]+)"/) || [])[1];
(async () => {
  cmd('deop Att'); cmd('gamemode survival Att'); cmd('gamemode survival Vic'); cmd('gamerule pvp true'); cmd('execute in minecraft:overworld run forceload add 960 960 1040 1040'); await sleep(1500);
  cmd(`execute in minecraft:overworld run fill ${X - 25} ${Y - 1} ${Z - 25} ${X + 25} ${Y - 1} ${Z + 25} stone`); cmd(`execute in minecraft:overworld run fill ${X - 25} ${Y} ${Z - 25} ${X + 25} ${Y + 10} ${Z + 25} air`); cmd('difficulty normal');
  a = await join('Att'); v = await join('Vic'); cmd('gamemode survival Att'); cmd('gamemode survival Vic'); cmd('clear Vic'); cmd('attribute Att minecraft:max_health base set 40'); await sleep(500);
  const only = process.env.ONLY ? process.env.ONLY.split(',') : null; const want = k => !only || only.includes(k);
  if (want('abilities')) for (const [id, dist, wait, min] of [['emberreaper', 6, 3500, 5], ['wardenbreaker', 3, 1500, 5], ['cinder_fang', 2, 1500, 4], ['winterpiercer', 12, 3500, 6], ['icebreaker', 6, 2000, 4], ['blizzard_staff', 9, 3500, 5], ['voidreaper', 6, 3500, 5], ['riftblade', 4, 1200, 4], ['singularity', 9, 5000, 5], ['trinity', 5, 2000, 4]].filter(x => !process.env.IDS || process.env.IDS.split(',').includes(x[0]))) {
    await setup(dist); await give(id); const h0 = await health('Vic'); const before = await hand('Att'); await use();
    if (['emberreaper', 'winterpiercer', 'voidreaper'].includes(id)) { await sleep(150); const f = await hand('Att'); ok(model(f) === 'chickensmp:blank', id + ': in the air, hand looks empty', model(f)); }
    await sleep(wait); const h1 = await health('Vic'), after = await hand('Att');
    ok(h0 - h1 >= min, id + ': hits', (h0 - h1).toFixed(1)); ok(model(after) === 'chickensmp:relic/' + id && !/relic_thrown/.test(after), id + ': item back in the hand', model(after));
    const h2 = await health('Vic'); if (id !== 'singularity' && id !== 'emberreaper' && id !== 'cinder_fang' && id !== 'trinity') { cmd('execute in minecraft:overworld run tp Vic ' + [X + .5, Y, Z + 3, 180, 0].join(' ')); cmd('execute in minecraft:overworld run tp Att ' + [X + .5, Y, Z + .5, 0, 0].join(' ')); await sleep(400); await use(); await sleep(1200); const h3 = await health('Vic'); ok(h2 - h3 <= 0.01, id + ': cooldown blocks the second use', (h2 - h3).toFixed(1)); }
  }
  if (want('teleport')) { await setup(20); await give('voidreaper'); await sleep(200); cmd('dungeon admin reload'); a.quit(); await sleep(800); a = await join('Att'); await setup(20); a.setQuickBarSlot(0); await sleep(14500); const p0 = await pos('Att'); await use(); await sleep(450); a.activateItem(); await sleep(600); const p1 = await pos('Att'); const d = Math.hypot(p1[0] - p0[0], p1[2] - p0[2]); ok(d > 4, 'voidreaper: second click teleports', d.toFixed(1)); const it = await hand('Att'); ok(model(it) === 'chickensmp:relic/voidreaper', 'voidreaper: back in the hand after the teleport'); }
  if (want('quit')) { await setup(20); await give('emberreaper'); await sleep(12500); await use(); await sleep(200); const f = await hand('Att'); a.quit(); await sleep(1200); a = await join('Att'); a.setQuickBarSlot(0); await sleep(300); const it = await hand('Att'); ok(model(f) === 'chickensmp:blank' && model(it) === 'chickensmp:relic/emberreaper', 'quit while the scythe flies: item is normal again', model(f) + ' -> ' + (it && model(it))); }
  if (want('pvp')) { cmd('execute in minecraft:overworld run gamerule pvp false'); await sleep(300); for (const id of ['wardenbreaker', 'trinity', 'singularity']) { await setup(3); await give(id); await sleep(500); a.quit(); await sleep(500); a = await join('Att'); await setup(3); a.setQuickBarSlot(0); await sleep(id === 'singularity' ? 20500 : 14500); const h0 = await health('Vic'), p0 = await pos('Vic'); await use(); await sleep(4200); const h1 = await health('Vic'), p1 = await pos('Vic'); ok(h0 - h1 < .01 && Math.hypot(p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]) < .4, id + ': does nothing where PvP is off', (h0 - h1).toFixed(1)); } cmd('execute in minecraft:overworld run gamerule pvp true'); await sleep(300); }
  if (want('bow')) { await setup(14); await give('voidstring'); cmd('give Att arrow 16'); await sleep(500); const h0 = await health('Vic'); await a.look(Math.PI, 0, true); a.activateItem(); await sleep(1400); a.deactivateItem(); await sleep(1500); const h1 = await health('Vic'); ok(h0 - h1 > 6, 'voidstring: full shot hits 14 blocks away', (h0 - h1).toFixed(1)); a.setControlState('sneak', true); await sleep(300); a.activateItem(); await sleep(1400); a.deactivateItem(); await sleep(4000); a.setControlState('sneak', false); const h2 = await health('Vic'); ok(h1 - h2 > 10, 'voidstring: star rain', (h1 - h2).toFixed(1)); }
  if (want('helmets')) {
    await setup(3); cmd('clear Att'); cmd('dungeon admin relic warden_horns Att'); await sleep(600); a.setQuickBarSlot(0); a.activateItem(); await sleep(1800); const worn = await ask('data get entity Att equipment.head', /Att has the following entity data: (\{.*\})/); ok(worn && model(worn) === 'chickensmp:relic/warden_horns', 'horns: worn with right click'); let ef = await ask('data get entity Att active_effects', /entity data: (\[.*\])/); ok(/fire_resistance/.test(ef), 'horns: fire resistance');
    cmd('effect give Att minecraft:instant_health 1 10 true'); await sleep(300); cmd('damage Att 34 minecraft:generic_kill'); await sleep(600); ef = await ask('data get entity Att active_effects', /entity data: (\[.*\])/); ok(/strength/.test(ef) && /resistance/.test(ef), 'horns: rage below 4 hearts', await health('Att')); cmd('clear Att'); cmd('effect clear Att');
    cmd('dungeon admin relic frostfang_crown Att'); await sleep(600); a.activateItem(); await sleep(1500); cmd('effect give Att minecraft:instant_health 1 10 true'); await sleep(300); cmd('damage Att 34 minecraft:generic_kill'); await sleep(600); ef = await ask('data get entity Att active_effects', /entity data: (\[.*\])/); ok(/absorption/.test(ef), 'crown: ice shield below 4 hearts'); cmd('effect give Att minecraft:instant_health 1 10 true');
  }
  if (want('sell')) { await give('trinity'); a.chat('/sell all'); await sleep(900); const it = await hand('Att'); ok(it && model(it) === 'chickensmp:relic/trinity', '/sell keeps relics'); }
  if (want('chest')) {
    const lay = JSON.parse(fs.readFileSync(process.env.RES || '/home/claude/chickensmp-app/dungeon-plugin/src/main/resources/dungeons/hollow_depths.json')); const c = lay.boss.arena_center;
    const run = async (quit) => {
      cmd('clear Att'); cmd('dungeon admin cooldown Att'); await setup(3); await sleep(300); const n = size(); cmd('dungeon admin start hollow_depths nightmare Att'); let t = 0; while (!/Clear the caves|run/i.test('') && t++ < 14) await sleep(1000);
      cmd('effect give Att minecraft:resistance infinite 5 true'); cmd('dungeon admin opengate'); await sleep(500); const p = await pos('Att'); cmd(`execute as Att at Att run tp Att ${p[0] - (lay.player_spawn[0] + .5) + c[0] + .5} ${c[1]} ${p[2] - (lay.player_spawn[2] + .5) + c[2] - 6}`);
      let tries = 0; while (tries++ < 20 && !/Boss chest: Att gets/.test(since(n))) { await sleep(1000); cmd('dungeon admin killboss'); }
      const got = (since(n).match(/Boss chest: Att gets (\S+)/) || [])[1]; ok(!!got, 'boss killed, prize decided', got);
      if (quit) { await sleep(3000); a.quit(); await sleep(1500); a = await join('Att'); await sleep(4500); }
      else await sleep(17000);
      const inv = await ask('data get entity Att Inventory', /entity data: (\[.*\])/); ok(new RegExp('relic/' + got).test(inv || ''), (quit ? 'left during the show: got it on the next join' : 'chest hands the relic over') + '', got);
      if (!quit) { await sleep(7000); const w = await ask('data get entity Att Dimension', /entity data: "([^"]+)"/); ok(w === 'minecraft:overworld', 'sent back after the show', w); }
      const left = await ask('execute in minecraft:chickensmp_dungeons run execute if entity @e[type=item_display,distance=..100000,nbt={item:{components:{"minecraft:item_model":"chickensmp:relic/chest_molten_base"}}}]', /(Test passed|Test failed)/); if (!quit) ok(left === 'Test failed', 'nothing of the chest is left', left);
      cmd('effect clear Att');
    };
    await run(false); await run(true);
  }
  const log = since(0); const ex = log.match(/.*(?:Exception|at net\.chickensmp\.dungeons).*/g)?.filter(l => !/packetevents|api\.github/.test(l)); ok(!ex || !ex.length, 'no exceptions', ex ? ex.slice(0, 6).join(' | ') : '');
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(0);
})();
