// Big party: 9 players in one run, mob count capped (party-mob-cap), no "/max" in the texts. Env: BOT_PORT, SRV, N (players, 9 = above the cap)
const mineflayer = require('mineflayer'), fs = require('fs');
const PORT = +(process.env.BOT_PORT || 25599), SRV = process.env.SRV || process.cwd(), N = +(process.env.N || 9);
const sleep = ms => new Promise(r => setTimeout(r, ms)), cmd = c => fs.appendFileSync(SRV + '/server.in', c + '\n'), size = () => fs.statSync(SRV + '/server.log').size;
const since = n => fs.readFileSync(SRV + '/server.log').subarray(n).toString('utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x) => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x === undefined ? '' : '  [' + x + ']')); if (!c) fails++; };
const bot = name => new Promise(res => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, auth: 'offline', version: '1.21.11' }); b.msgs = []; b.on('messagestr', m => b.msgs.push(m)); b.on('error', e => console.log(name, e.message)); b.on('kicked', r => console.log(name, 'kicked', JSON.stringify(r))); b.once('spawn', () => res(b)); });
(async () => {
  const start = size(), bots = []; for (let i = 0; i < N; i++) { bots.push(await bot('Pt' + i)); await sleep(700); }
  const L = bots[0]; await sleep(1500);
  for (const b of bots) cmd(`dungeon admin cooldown ${b.username}`);
  for (const b of bots.slice(1)) { L.chat('/dungeon invite ' + b.username); await sleep(900); b.chat('/dungeon accept ' + L.username); await sleep(900); }
  L.chat('/dungeon party'); await sleep(900);
  const line = L.msgs.filter(m => /Party \(/.test(m)).pop() || ''; ok(line.includes('(' + N + ')'), 'party of ' + N + ', no maximum in the text', line);
  ok(!L.msgs.some(m => /full/.test(m)), 'nobody was refused');
  cmd(`dungeon admin start hollow_depths nightmare ${bots.map(b => b.username).join(' ')}`); await sleep(16000);
  const n = size(); cmd('dungeon admin status'); await sleep(900); const st = since(n); console.log(st.trim().split('\n').slice(0, 5).join('\n'));
  const inside = bots.filter(b => b.game && b.entity && b.entity.position.y > 0); ok(new RegExp(N + '').test(st), 'run with everyone', inside.length);
  const d = JSON.parse(fs.readFileSync(__dirname + '/../src/main/resources/dungeons/hollow_depths.json')), pts = d.regions.fungal.mob_spawns;
  for (const b of bots) cmd(`gamemode creative ${b.username}`);
  const [x, y, z] = pts[0], ox = +(process.env.SLOTX || 0);
  cmd(`execute in minecraft:chickensmp_dungeons run tp ${L.username} ${x + ox + .5} ${y} ${z + .5}`); await sleep(4000);
  const m = size(); cmd('dungeon admin status'); await sleep(900); const s2 = since(m); console.log(s2.trim().split('\n').slice(0, 5).join('\n'));
  const cnt = +((/mobs \d+\/(\d+)/.exec(s2) || [])[1] || -1), per = 2 * Math.min(1 + .5 * (N - 1), 4);
  ok(cnt > 0 && (per % 1 || cnt % per === 0), `mobs per spawn point: nightmare x${per} (never more than 8)`, cnt);
  ok(!/Exception/.test(since(start)), 'no exceptions'); cmd('dungeon admin stop'); await sleep(2000);
  console.log(fails ? fails + ' FAILED' : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
