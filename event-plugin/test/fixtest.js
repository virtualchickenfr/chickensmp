// A client that refuses to build only swings: step 1 = border + game mode again, step 2 = far border + particles. A normal client is left alone.
const mineflayer = require('mineflayer'); const fs = require('fs');
const PORT = +(process.env.BOT_PORT || 25565); const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let failed = 0; const ok = (c, m) => { console.log((c ? 'PASS ' : 'FAIL ') + m); if (!c) failed++; };
const con = (c) => fs.appendFileSync('server.in', c + '\n'); let mark = 0;
const since = () => fs.readFileSync('server.log', 'utf8').slice(mark).replace(/\x1b\[[0-9;]*m/g, '');
const waitLog = async (re, ms) => { const t = Date.now(); while (Date.now() - t < ms) { if (re.test(since())) return true; await sleep(200); } return false; };
const bot = (name) => new Promise((res) => { const b = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, auth: 'offline', version: '1.21.11' });
  b.size = 0; b.mid = { x: 0, z: 0 }; b.dust = 0; b.msgs = []; b.on('messagestr', (m) => b.msgs.push(m));
  b._client.on('packet', (d, m) => { if (m.name === 'initialize_world_border') b.size = d.newDiameter; if (m.name === 'world_border_size') b.size = d.diameter; if (m.name === 'world_border_center') b.mid = d; if (m.name === 'world_particles') b.dust++; });
  b.once('spawn', () => res(b)); b.on('error', (e) => console.log(e.message)); });
(async () => {
  const A = await bot('Alpha'), B = await bot('Bravo'); await sleep(1500);
  for (const b of [A, B]) con('gamemode survival ' + b.username);
  mark = fs.readFileSync('server.log', 'utf8').length;
  con('event create ffa 60 0 smp'); ok(await waitLog(/is open for joining/, 240000), 'event open');
  A.chat('/event join'); await sleep(400); B.chat('/event join'); await sleep(2500); con('event start');
  ok(await waitLog(/has started with/, 60000), 'started'); await sleep(15000); // countdown (and the camera flight, if it is on)
  for (const b of [A, B]) await b.look(b.entity.yaw, -Math.PI / 2, true);
  await sleep(500);
  const spot = B.blockAt(B.entity.position.offset(0, -0.5, 0));
  B._client.write('block_dig', { status: 0, location: spot.position, face: 1, sequence: 1 }); // Bravo's client works
  B._client.write('block_dig', { status: 1, location: spot.position, face: 1, sequence: 2 });
  const swing = async (b, n) => { for (let i = 0; i < n; i++) { b.swingArm(); await sleep(200); } };
  await Promise.all([swing(A, 8), swing(B, 14)]); await sleep(500);
  ok(/fix step 1 for Alpha/.test(since()), 'step 1 for the client that only swings');
  await swing(A, 8); await sleep(800);
  ok(/fix step 2 for Alpha/.test(since()), 'step 2 when it still only swings');
  ok(!/fix step \d for Bravo/.test(since()), 'normal client left alone');
  const size = (b) => b.size;
  ok(size(A) > 900000, 'Alpha got the far border (' + size(A) + ')'); ok(size(B) < 1000, 'Bravo keeps the real one (' + size(B) + ')');
  await sleep(6000); ok(size(A) > 900000, 'still far after the 5 s resend');
  const bx = Math.floor(B.mid.x), bz = Math.floor(B.mid.z), h = size(B) / 2;
  A.dust = 0; con(`execute as Alpha at @s run minecraft:spreadplayers ${bx + Math.floor(h) - 6} ${bz} 0 3 false @s`); await sleep(3000);
  ok(A.dust > 20, 'border drawn near the edge (' + A.dust + ' particle packets)');
  B.chat('/event fix'); await sleep(800); ok(/fix step 1 for Bravo .*asked for it/.test(since()), '/event fix works');
  con('event stop'); await sleep(7000); ok(size(A) > 1e6, 'border back to normal after the event (' + size(A) + ')');
  ok(!/Exception/.test(since()), 'no errors'); console.log(since().split('\n').filter((l) => /fix step/.test(l)).join('\n'));
  console.log(failed ? failed + ' FAILED' : 'ALL PASSED'); process.exit(failed ? 1 : 0);
})();
