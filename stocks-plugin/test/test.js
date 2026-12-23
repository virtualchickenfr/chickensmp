// Test for ChickenSMPStocks 4 (one share, price = $1,000 x players). Server folder = SRV, needs testeco and an old data.yml with shares.
const mineflayer = require('mineflayer'), fs = require('fs');
const SRV = process.env.SRV || process.cwd(), PORT = +(process.env.BOT_PORT || 25599), OUT = process.env.OUT_IP;
const sleep = ms => new Promise(r => setTimeout(r, ms)), log = () => fs.readFileSync(SRV + '/server.log', 'utf8').replace(/\x1b\[[0-9;]*m/g, '');
let fails = 0; const ok = (c, m, x) => { console.log((c ? 'PASS ' : 'FAIL ') + m + (x !== undefined ? '  [' + x + ']' : '')); if (!c) fails++; };
const cmd = async c => { const n = log().length; fs.appendFileSync(SRV + '/server.in', c + '\n'); await sleep(700); return log().slice(n); };
const bal = async p => +(await cmd('teco ' + p)).match(/ECO \S+ ([\d.-]+)/)[1];
const price = async () => { const m = (await cmd('stocks info')).match(/Price \$([\d,]+), players counted (\d+)\/(\d+)/); return [+m[1].replace(/,/g, ''), +m[2], +m[3]]; };
const join = (name, host = '127.0.0.1') => new Promise(r => { const b = mineflayer.createBot({ host, port: PORT, username: name, version: '1.21.11', auth: 'offline' }); b.msgs = []; b.dialogs = 0;
  b.on('messagestr', m => b.msgs.push(m)); b._client.on('show_dialog', () => b.dialogs++); b.on('error', () => {}); b.once('spawn', () => setTimeout(() => r(b), 1500)); });
const say = async (b, c) => { const n = b.msgs.length; b.chat(c); await sleep(700); return b.msgs.slice(n).join(' | '); };
(async () => {
  const D = SRV + '/plugins/ChickenSMPStocks/';
  ok(!fs.existsSync(D + 'data.yml') && fs.existsSync(D + 'data.yml.old-stocks'), 'old stocks file is done');
  ok(await bal('8aae6529-3b81-4583-b85a-dc5da92c6ddd') === 16767210, 'old shares were paid out at the last price'); ok(await bal('4082a509-358b-430a-b0ac-2d457624ec02') === 0, 'no shares, no money');
  const a = await join('TraderA'); await cmd('teco TraderA 10000000'); let p = await price(); ok(p[0] === 1000 && p[1] === 1, '1 player = $1,000', p);
  if (/opens in/.test(await cmd('stocks info'))) ok(/market opens in/.test(await say(a, '/stocks buy 1')), 'closed after a restart'); await cmd('stocks open');
  const b = await join('TraderB'); await sleep(800); p = await price(); ok(p[0] === 2000, '2 players = $2,000', p);
  const c = await join('TraderC'); await sleep(800); p = await price(); ok(p[0] === 3000, '3 players = $3,000', p);
  let m = await say(a, '/stocks buy 10'); ok(await bal('TraderA') === 10000000 - 30450, 'buy 10 at $3,000 + 1.5% fee', m);
  m = await say(a, '/stocks sell 10'); ok(/You can sell in/.test(m) && await bal('TraderA') === 9969550, 'no selling right after buying', m);
  m = await say(a, '/stocks buy all'); ok(await bal('TraderA') === 9695500, 'buy all stops at 100 shares', m); m = await say(a, '/stocks buy 1'); ok(/100 shares at most/.test(m), 'not more than 100', m);
  m = await say(b, '/stocks buy 1'); ok(/You need/.test(m) && await bal('TraderB') === 0, 'no money, no shares', m);
  for (const x of ['-5', '0', 'abc', '1e9', '99999999999']) { m = await say(a, '/stocks sell ' + x); ok(await bal('TraderA') === 9695500, 'bad amount ' + x + ' does nothing', m); }
  await cmd('teco TraderB 7000'); m = await say(b, '/stocks buy all'); ok(await bal('TraderB') === 910, 'buy all buys what the money is enough for', m);
  b.chat('/stocks'); a.chat('/stocks'); await sleep(900); ok(a.dialogs === 1 && b.dialogs === 1, 'screen opens', a.dialogs + ' ' + b.dialogs); a.chat('/stocks top'); await sleep(700); ok(a.dialogs === 2, 'top traders opens');
  ok(/Usage/.test(await say(c, '/stocks reload')), 'reload is for admins only');
  // no waiting time from here on
  const cfg = D + 'config.yml'; fs.writeFileSync(cfg, fs.readFileSync(cfg, 'utf8').replace(/hold-minutes: \d+/, 'hold-minutes: 0')); await cmd('stocks reload'); await cmd('teco TraderC 100000'); await say(c, '/stocks buy 10');
  const d = await join('TraderD'); await sleep(900); p = await price(); ok(p[0] === 4000, '4 players = $4,000', p); const before = await bal('TraderC'); m = await say(c, '/stocks sell all'); ok(await bal('TraderC') === before + 10 * 4000 * .985, 'sold with profit', m);
  m = await say(c, '/stocks sell 1'); ok(/don't own that many/.test(m), 'nothing left to sell', m);
  if (OUT) { const e = await join('AltE', OUT), f = await join('AltF', OUT); await sleep(900); p = await price(); ok(p[0] === 5000 && p[2] === 6, 'two accounts of one connection count once', p); e.quit(); f.quit(); await sleep(1200); }
  a.quit(); await sleep(1500); p = await price(); ok(p[0] === 3000, 'price falls when a player leaves', p);
  const a2 = await join('TraderA'); await sleep(5500); ok(a2.msgs.some(x => /Your 100 shares are worth \$400,000/.test(x)), 'told the value on join', a2.msgs.filter(x => /shares/.test(x)));
  ok(!/Exception/.test(log().split('Done (')[1]?.replace(/packetevents[\s\S]{0,400}/g, '') || ''), 'no errors in the log');
  console.log(fails ? 'FAILED ' + fails : 'ALL PASSED'); process.exit(fails ? 1 : 0);
})();
