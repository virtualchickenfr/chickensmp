// Relics are fully enchanted, old ones are updated (enchantments, damage, description). Run from the test server folder: BOT_PORT=25599 node enchanttest.js
const mineflayer = require('mineflayer'), fs = require('fs'); const { Vec3 } = require('vec3');
const PORT = +(process.env.BOT_PORT || 25599), SRV = process.env.SRV || process.cwd();
const sleep = ms => new Promise(r => setTimeout(r, ms)), size = () => fs.statSync(SRV + '/server.log').size;
const since = n => fs.readFileSync(SRV + '/server.log').subarray(n).toString('utf8').replace(/\x1b\[[0-9;]*m/g, ''), cmd = c => fs.appendFileSync(SRV + '/server.in', c + '\n');
let fails = 0; const ok = (c, m, x = '') => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== '' ? '  [' + x + ']' : '')); if (!c) fails++; };
async function ask(c, re, ms = 3000) { const n = size(); cmd(c); const t = Date.now(); while (Date.now() - t < ms) { const m = since(n).match(re); if (m) return m[1]; await sleep(40); } return null; }
const health = async n => parseFloat(await ask(`data get entity ${n} Health`, new RegExp(n + ' has the following entity data: ([\\d.]+)f')));
const hand = async n => await ask(`data get entity ${n} SelectedItem`, new RegExp(n + ' has the following entity data: (\\{.*\\})'));
const ench = s => { const m = (s || '').match(/"minecraft:enchantments": \{([^}]*)\}/); return m ? m[1].replace(/"minecraft:|"/g, '') : ''; };
const join = async n => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: n, auth: 'offline', version: '1.21.11' }); b.on('error', () => {}); b.on('kicked', r => console.log(n, 'kicked', JSON.stringify(r).slice(0, 200))); await new Promise(r => b.once('spawn', r)); await sleep(1200); return b; };
const MULT = +(process.env.MULT || 1.04); // relics.weapon-damage
const X = 1000, Y = 101, Z = 1000;
const SW = ['sharpness: 5', 'smite: 8', 'bane_of_arthropods: 5', 'looting: 3', 'sweeping_edge: 3', 'unbreaking: 3', 'mending: 1'], FIRE = [...SW, 'fire_aspect: 2'], AXE = ['sharpness: 5', 'smite: 8', 'bane_of_arthropods: 5', 'efficiency: 5', 'fortune: 3', 'unbreaking: 3', 'mending: 1'], HELM = ['protection: 4', 'fire_protection: 4', 'blast_protection: 4', 'projectile_protection: 4', 'respiration: 3', 'aqua_affinity: 1', 'unbreaking: 3', 'mending: 1'], BOW = ['power: 5', 'flame: 1', 'infinity: 1', 'smite: 8', 'bane_of_arthropods: 5', 'unbreaking: 3', 'mending: 1'];
const WANT = { emberreaper: [FIRE, 9], wardenbreaker: [AXE, 10], cinder_fang: [FIRE, 6], warden_horns: [HELM], winterpiercer: [SW, 9], icebreaker: [AXE, 10], blizzard_staff: [SW, 6], frostfang_crown: [HELM], voidreaper: [FIRE, 9], riftblade: [FIRE, 8], singularity: [FIRE, 6], voidstring: [BOW], trinity: [FIRE, 10] };
(async () => {
  cmd('execute in minecraft:overworld run forceload add 960 960 1040 1040'); await sleep(1500);
  cmd(`execute in minecraft:overworld run fill ${X - 12} ${Y - 1} ${Z - 12} ${X + 12} ${Y - 1} ${Z + 12} stone`); cmd(`execute in minecraft:overworld run fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y + 6} ${Z + 12} air`); cmd('gamerule pvp true'); cmd('difficulty normal');
  const a = await join('Att'), v = await join('Vic'); for (const n of ['Att', 'Vic']) { cmd('deop ' + n); cmd('gamemode survival ' + n); cmd('clear ' + n); cmd('effect clear ' + n); }
  const spot = async d => { cmd('execute in minecraft:overworld run tp Vic ' + [X + .5, Y, Z + .5 + d, 180, 0].join(' ')); cmd('execute in minecraft:overworld run tp Att ' + [X + .5, Y, Z + .5, 0, 0].join(' ')); await sleep(600); };
  await spot(2);
  for (const [id, [list, dmg]] of Object.entries(WANT)) {
    cmd('clear Att'); cmd(`dungeon admin relic ${id} Att`); await sleep(+process.env.WAIT || 450); a.setQuickBarSlot(0); await sleep(150); const s = await hand('Att'), e = ench(s), miss = list.filter(x => !e.includes(x));
    const d = (s.match(/id: "minecraft:base_attack_damage"[^}]*|[^{]*base_attack_damage[^}]*/) || [''])[0].match(/amount: ([\d.]+)d/); const hit = d ? +d[1] + 1 : null;
    ok(s.includes('relic/' + id) && !miss.length && e.split(',').length === list.length && /enchantment_glint_override": 0b/.test(s) && (!dmg || Math.abs(hit - dmg * MULT) < 0.01), id + ': fully enchanted' + (dmg ? ', damage ' + (hit && hit.toFixed(2)) : ''), miss.length ? 'missing ' + miss : e);
  }
  // an old Emberreaper (no enchantments, damage 13.5) and one with the player's own Knockback
  cmd('clear Att'); await sleep(200);
  cmd(`give Att netherite_sword[item_model="chickensmp:relic/emberreaper",custom_data={PublicBukkitValues:{"chickensmpdungeons:relic":"emberreaper"}},enchantments={knockback:2,sharpness:3},lore=["Legendary relic","","Information","Old text","","Cooldown: 12s","Source: The Hollow Depths","","▶ RIGHT-CLICK to Throw","","Signed by Fuzed_d"],attribute_modifiers=[{type:attack_damage,id:"base_attack_damage",amount:12.5,operation:add_value,slot:mainhand}]]`); await sleep(1600);
  let s = await hand('Att'); ok(['knockback: 2', ...FIRE].every(x => ench(s).includes(x)) && Math.abs(+(s.match(/amount: ([\d.]+)d/) || [])[1] + 1 - 9 * MULT) < 0.01, 'old relic updated by itself, own Knockback stays', ench(s));
  ok(/Cooldown: /.test(s) && /"9s"/.test(s) && /farthest point/.test(s) && !/Old text/.test(s) && /Signed by Fuzed_d/.test(s), 'old description replaced, signature kept');
  cmd('item replace entity Att container.20 with netherite_helmet[item_model="chickensmp:relic/warden_horns",custom_data={PublicBukkitValues:{"chickensmpdungeons:relic":"warden_horns"}}]'); await sleep(1500);
  const inv = await ask('data get entity Att Inventory', /entity data: (\[.*\])/); ok(/protection": 4/.test(inv || ''), 'old helmet in the inventory updated too');
  cmd('item replace entity Att container.0 with netherite_sword[enchantments={sharpness:1}]'); await sleep(1500); ok(ench(await hand('Att')) === 'sharpness: 1', 'normal swords stay as they are');
  // grindstone
  cmd(`execute in minecraft:overworld run setblock ${X + 1} ${Y} ${Z} grindstone`); cmd('clear Att'); await sleep(300); cmd('dungeon admin relic trinity Att'); await sleep(600);
  const g = await a.openBlock(a.blockAt(new Vec3(X + 1, Y, Z))); const from = g.slots.findIndex((x, i) => x && i > 2); await a.clickWindow(from, 0, 0); await a.clickWindow(0, 0, 0); await sleep(500);
  ok(g.slots[0] && !g.slots[2], 'grindstone gives nothing for a relic', g.slots[2] && g.slots[2].name); a.closeWindow(g); await sleep(400);
  // hits against full Protection IV netherite, crits not counted
  cmd('clear Att'); cmd('dungeon admin relic emberreaper Att'); const P = '[enchantments={protection:4}]'; for (const [k, m] of [['head', 'helmet'], ['chest', 'chestplate'], ['legs', 'leggings'], ['feet', 'boots']]) cmd(`item replace entity Vic armor.${k} with netherite_${m}${P}`);
  await sleep(700); await spot(2); cmd('effect give Vic instant_health 1 10 true'); await sleep(900); a.setQuickBarSlot(0); await sleep(1500);
  await a.lookAt(v.entity.position.offset(0, 1.2, 0), true); const h0 = await health('Vic'); a.attack(a.players.Vic.entity); await sleep(400); const h1 = await health('Vic'); ok(h0 - h1 > 1 && h0 - h1 < 12, 'one full hit against Protection IV netherite', (h0 - h1).toFixed(1) + ' of 20');
  const ex = since(0).match(/.*(?:Exception|at net\.chickensmp\.dungeons).*/g)?.filter(l => !/packetevents|api\.github/.test(l)); ok(!ex || !ex.length, 'no exceptions', ex ? ex.slice(0, 5).join(' | ') : '');
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(0);
})();
