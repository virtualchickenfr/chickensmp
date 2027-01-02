// Runs a list of operations on the PenguHost panel (Pterodactyl client API, panel.penguhost.com) from GitHub Actions.
// Needs env PANEL_KEY (repo secret, set by the owner) and OPS (JSON array). Writes panel-out.txt.
//
// ops: {"cmd":"list"} | {"cmds":["a","b"]} | {"wait":5} | {"ls":"/plugins"} | {"read":"/plugins/x/config.yml"}
//      {"pull":{"url":"https://raw...jar","dir":"/plugins","name":"X.jar"}}   (raw links of this repo are read from git and uploaded, so they work while it is private)
//      {"rename":{"root":"/plugins","from":"a.jar","to":"a.jar.disabled"}}
//      {"write":{"path":"/plugins/x/config.yml","repo":"server-config/x/config.yml"}}   (file from this repo)
//      {"copy":{"path":"/plugins/x/config.yml","to":"config.yml.bak-2026-12-03"}}      (backup next to it)
//      {"restart":true}  only if nobody is online (add "force":true to skip the check)
//      {"log":"/logs/2026-12-03-3.log.gz","grep":"regex"}  download (gunzip) a log, optional filter
//      {"api":{"method":"GET","path":"/backups"}}  raw client API call (path relative to the server, '' = server)
//      {"until":"Done (","timeout":240}  wait for a console line
//      {"find":{"text":"regex","dirs":["/plugins"],"depth":3,"ext":"yml|json"}}  which config files contain a text (file + line, secrets redacted)
//      {"sha":"/plugins/x.zip"}  SHA-1 + size of a server file
//      {"cfg":{"url":"https://raw.../cfg-<day>.json","stamp":"bak-<day>","write":false,"skip":[]}}  compare / write prepared configs;
//          lines marked REDACTED are filled from the live file, contents are never logged (the log branch can be public)
//      {"follow":{"cmd":"lp bulkupdate users delete ...","match":"(lp bulkupdate confirm \\d+)"}}  run a command, then the command found in its answer
//      {"idle":600,"max":1}  wait up to N seconds until nobody (or at most max players, two checks in a row) is online, otherwise stop the run here
//      {"seal":{"key":"<base64 DER public key>","files":["/plugins/x.jar"],"as":"x.bin"}}  download files encrypted
//      {"recv":300}  private files for the server although this repo is public: the run makes a one-time key pair, puts the public key on
//          branch xfer-key and waits up to N seconds for the encrypted files on branch xfer-data (made by scripts/panel-send.py)
import fs from 'node:fs';
import crypto from 'node:crypto';
import zlib from 'node:zlib';
import { execFileSync } from 'node:child_process';
import WebSocket from 'ws';

const HOST = process.env.PANEL_HOST || 'https://panel.penguhost.com';
const BASE = HOST + '/api/client/servers/' + (process.env.PANEL_SERVER || 'b11147a6');
const KEY = process.env.PANEL_KEY;
const out = [];
// the log is public: no player addresses (our own server's address may stay)
const noIp = (s) => String(s).replace(/\b(?!212\.87\.214\.90|167\.233\.141\.33|127\.0\.0\.1|0\.0\.0\.0)\d{1,3}(?:\.\d{1,3}){3}(?=[:"'\s,\]/)]|$)/g, 'x.x.x.x').replace(/\b(?:[0-9a-f]{1,4}:){4,7}[0-9a-f]{0,4}\b/gi, 'x:x').replace(/\b[0-9a-f]{1,4}(?::[0-9a-f]{1,4}){1,5}::(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4})*)?/gi, 'x:x');
// other tools build in the overworld from the console: their coordinates must not end up in the public log
const noPos = (s) => String(s).split('\n').map((l) => /minecraft:overworld/.test(l) ? l.replace(/-?\d+(?:\.\d+)?(?:[ ,]+-?\d+(?:\.\d+)?)+/g, 'x') : l).join('\n');
const log = (s) => { const l = noPos(noIp(`[${new Date().toISOString().slice(11, 19)}] ${s}`)); out.push(l); console.log(l); };
const console_ = [];
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const strip = (s) => s.replace(/\x1b\[[0-9;]*[A-Za-z]/g, '').replace(/§./g, '');

async function api(path, opt = {}) {
  // network hiccups between GitHub and the panel: try again (not for commands, renames and power)
  const again = !opt.method || opt.method === 'GET' || path.startsWith('/files/write') || path.startsWith('/files/pull');
  const go = async (url, o) => { for (let i = 0; ; i++) { try { return await fetch(url, o); } catch (e) { if (!again || i >= 4) throw new Error(`${opt.method || 'GET'} ${path.split('?')[0]}: ${e.message} ${e.cause?.code || e.cause?.message || ''}`); await new Promise((r) => setTimeout(r, 3000 * (i + 1))); } } };
  const res = await go(BASE + path, {
    ...opt,
    headers: { Authorization: 'Bearer ' + KEY, Accept: 'application/json', 'Content-Type': opt.raw ? 'text/plain' : 'application/json', ...(opt.headers || {}) },
  });
  const text = await res.text();
  if (!res.ok) throw new Error(`${opt.method || 'GET'} ${path} -> ${res.status} ${text.slice(0, 300)}`);
  return text;
}

let ws;
async function connect() {
  const { data } = JSON.parse(await api('/websocket'));
  ws = new WebSocket(data.socket, { origin: HOST });
  ws.on('open', () => ws.send(JSON.stringify({ event: 'auth', args: [data.token] })));
  ws.on('message', async (m) => {
    const e = JSON.parse(m.toString());
    if (e.event === 'console output') for (const a of e.args) console_.push(strip(a));
    if (e.event === 'token expiring' || e.event === 'token expired') {
      const t = JSON.parse(await api('/websocket')).data.token;
      ws.send(JSON.stringify({ event: 'auth', args: [t] }));
    }
  });
  ws.on('error', (err) => log('websocket error: ' + err.message));
  await sleep(2000);
}

async function cmd(c) {
  const mark = console_.length;
  await api('/command', { method: 'POST', body: JSON.stringify({ command: c }) });
  await sleep(1500); // LuckPerms drops edits sent faster than ~1/s
  log('> ' + c);
  for (const l of console_.slice(mark)) out.push('    ' + l);
}

async function online() {
  const mark = console_.length;
  await api('/command', { method: 'POST', body: JSON.stringify({ command: 'list' }) });
  for (let i = 0; i < 10; i++) {
    await sleep(700);
    for (const l of console_.slice(mark)) {
      const m = l.match(/There are (\d+) of a max/);
      if (m) return { n: +m[1], line: l };
    }
  }
  return null;
}

async function until(text, timeout = 240) {
  const mark = console_.length;
  const end = Date.now() + timeout * 1000;
  while (Date.now() < end) {
    const hit = console_.slice(mark).find((l) => l.includes(text));
    if (hit) { log('seen: ' + hit); return true; }
    await sleep(1000);
  }
  log(`not seen within ${timeout}s: ${text}`);
  return false;
}

// same redaction as when the prepared configs were made: secrets never leave the server
// login data: never read into the log
const PRIVATE = /ChickenSMPAuth\/(?!config\.yml)|AuthMe\/(?!config\.yml)|floodgate\/.*\.pem|users?\.(yml|json|db)$|\.(pem|key|db)$/i;
const red = (t) => t.replace(/\r\n/g, '\n').split('\n').map((l) => (/(password|passwd|hash|salt|secret|token|webhook|api[-_]?key|mongodb(\+srv)?:\/\/|username|license)\s*["']?\s*:/i.test(l) && !/^\s*#/.test(l) && !/(%|&#)/.test(l)) || /discord(app)?\.com\/api\/webhooks/i.test(l) ? l.replace(/:.*/, ': "REDACTED"') : l).join('\n');
const sha1 = (b) => crypto.createHash('sha1').update(b).digest('hex');
function mergeCfg(live, next) {
  const pool = {};
  for (const l of live.replace(/\r\n/g, '\n').split('\n')) { if (red(l) === l) continue; const k = l.split(':')[0]; (pool[k] = pool[k] || []).push(l); }
  return next.split('\n').map((l) => {
    if (!/: "REDACTED"/.test(l)) return l;
    const c = pool[l.split(':')[0]];
    if (!c || !c.length) throw new Error('no live line for a redacted key');
    return c.length > 1 ? c.shift() : c[0];
  }).join('\n');
}
async function runCfg(o) {
  const own = ours(o.url); const CFG = own ? JSON.parse(own.toString('utf8')) : await (await fetch(o.url)).json();
  const count = {};
  for (const [f, v] of Object.entries(CFG)) {
    if ((o.skip || []).includes(f)) { log('cfg skip ' + f); continue; }
    await sleep(200);
    let st;
    try {
      const live = await api('/files/contents?file=' + enc(f));
      const same = live.replace(/\r\n/g, '\n');
      const next = mergeCfg(live, v.new);
      if (same === next) st = 'already new';
      else if (sha1(red(live)) !== v.old) st = 'CHANGED since prepared';
      else if (/: "REDACTED"/.test(next)) st = 'REDACTED LEFT';
      else if (!o.write) st = 'ready';
      else {
        await api('/files/write?file=' + enc(f + '.' + o.stamp), { method: 'POST', body: live, raw: true });
        await sleep(150);
        await api('/files/write?file=' + enc(f), { method: 'POST', body: next, raw: true });
        st = 'written';
      }
    } catch (e) { st = 'ERROR ' + e.message.slice(0, 80); }
    count[st] = (count[st] || 0) + 1;
    if (!['ready', 'written', 'already new'].includes(st)) log(`cfg ${f}: ${st}`);
  }
  log('cfg ' + JSON.stringify(count));
}

// files of this (private) repo: raw.githubusercontent.com links don't work from outside, so the run takes them from git and uploads them itself
const OURS = /^https:\/\/raw\.githubusercontent\.com\/virtualchickenfr\/chickensmp\/([^/]+)\/([^?]+)/;
function ours(url) {
  const m = OURS.exec(url); if (!m) return null;
  git(['fetch', '-q', '--depth=1', 'origin', m[1]]);
  return git(['show', 'FETCH_HEAD:' + decodeURIComponent(m[2])]);
}
async function upload(dir, name, buf) {
  const url = JSON.parse(await api('/files/upload')).attributes.url;
  const form = new FormData(); form.append('files', new Blob([buf]), name);
  const r = await fetch(url + '&directory=' + enc(dir), { method: 'POST', body: form });
  if (!r.ok) throw new Error(`upload ${name}: ${r.status}`);
  const u = JSON.parse(await api('/files/download?file=' + enc(dir + '/' + name))).attributes.url;
  const back = Buffer.from(await (await fetch(u)).arrayBuffer());
  if (sha1(back) !== sha1(buf)) throw new Error(`${dir}/${name}: DIFFERENT ON THE SERVER`);
  log(`${dir}/${name}: ${back.length} bytes, arrived unchanged`);
}

const git = (args, input) => execFileSync('git', args, { input, maxBuffer: 1 << 28, stdio: ['pipe', 'pipe', 'ignore'], env: { ...process.env, GIT_AUTHOR_NAME: 'panel-bot', GIT_AUTHOR_EMAIL: 'panel-bot@users.noreply.github.com', GIT_COMMITTER_NAME: 'panel-bot', GIT_COMMITTER_EMAIL: 'panel-bot@users.noreply.github.com' } });
async function recv(seconds) {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('rsa', { modulusLength: 4096 }); // lives only in this run
  const pem = publicKey.export({ type: 'spki', format: 'pem' });
  const id = crypto.createHash('sha256').update(pem).digest('hex').slice(0, 16);
  const line = (args, input) => git(args, input).toString().trim();
  const tree = line(['mktree'], `100644 blob ${line(['hash-object', '-w', '--stdin'], pem)}\tkey.pem\n`);
  line(['push', '-q', '-f', 'origin', line(['commit-tree', tree, '-m', 'key ' + id]) + ':refs/heads/xfer-key']);
  log('waiting for files, key ' + id);
  for (const end = Date.now() + seconds * 1000; ;) {
    if (Date.now() > end) throw new Error('no files came');
    await sleep(5000);
    try { git(['fetch', '-q', '--depth=1', 'origin', 'xfer-data']); if (line(['log', '-1', '--format=%s', 'FETCH_HEAD']) === 'data ' + id) break; } catch {}
  }
  const b = git(['show', 'FETCH_HEAD:data.bin']);
  const key = crypto.privateDecrypt({ key: privateKey, padding: crypto.constants.RSA_PKCS1_OAEP_PADDING, oaepHash: 'sha256' }, b.subarray(0, 512));
  const d = crypto.createDecipheriv('aes-256-gcm', key, b.subarray(512, 524));
  d.setAAD(Buffer.from(id)); d.setAuthTag(b.subarray(b.length - 16));
  const files = JSON.parse(zlib.gunzipSync(Buffer.concat([d.update(b.subarray(524, b.length - 16)), d.final()])));
  for (const f of files) {
    const buf = Buffer.from(f.data, 'base64');
    if (f.text) await api('/files/write?file=' + enc(f.dir + '/' + f.name), { method: 'POST', body: buf.toString('utf8'), raw: true });
    else {
      const url = JSON.parse(await api('/files/upload')).attributes.url;
      const form = new FormData(); form.append('files', new Blob([buf]), f.name);
      const r = await fetch(url + '&directory=' + enc(f.dir), { method: 'POST', body: form });
      if (!r.ok) throw new Error(`upload ${f.name}: ${r.status}`);
    }
    const u = JSON.parse(await api('/files/download?file=' + enc(f.dir + '/' + f.name))).attributes.url;
    const back = Buffer.from(await (await fetch(u)).arrayBuffer());
    log(`${f.dir}/${f.name}: ${back.length} bytes, ${sha1(back) === sha1(buf) ? 'arrived unchanged' : 'DIFFERENT ON THE SERVER'}`);
  }
}

const enc = (p) => encodeURIComponent(p);
const ops = JSON.parse(process.env.OPS || '[]');
let failed = false;
try {
  // {"status": "host:port"} = is the game server online (public status API, works without the panel)
  for (const op of ops.filter((o) => o.status)) {
    try { const j = await (await fetch('https://api.mcsrvstat.us/3/' + op.status, { signal: AbortSignal.timeout(20000), headers: { 'User-Agent': 'chickensmp-panel' } })).json(); log(`status ${op.status}: online ${j.online}, ip ${j.ip}:${j.port}, version ${j.version || '-'}, players ${j.players ? j.players.online : '-'}, motd ${(j.motd?.clean || []).join(' | ')}`); } catch (x) { log(`status ${op.status}: ${x.message}`); }
  }
  if (ops.every((o) => o.status)) throw new Error('done (status only)');
  if (!KEY) throw new Error('Secret PANEL_KEY is missing');
  await connect();
  const st = JSON.parse(await api('/resources')).attributes;
  log(`server state: ${st.current_state}, ram ${(st.resources.memory_bytes / 1e9).toFixed(1)} GB, disk ${(st.resources.disk_bytes / 1e9).toFixed(1)} GB`);
  for (const op of ops) {
    if (op.status) continue;
    if (op.cmd) await cmd(op.cmd);
    else if (op.cmds) for (const c of op.cmds) await cmd(c);
    else if (op.wait) { const mark = console_.length; await sleep(op.wait * 1000); log(`waited ${op.wait}s`); for (const l of console_.slice(mark)) out.push('    ' + l); }
    else if (op.ls) {
      const d = JSON.parse(await api('/files/list?directory=' + enc(op.ls))).data;
      log('ls ' + op.ls);
      for (const f of d) out.push(`    ${f.attributes.is_file ? ' ' : 'd'} ${String(f.attributes.size).padStart(10)}  ${f.attributes.modified_at.slice(0, 16)}  ${f.attributes.name}`);
    } else if (op.read) {
      let t;
      if (PRIVATE.test(op.read)) { log(`read ${op.read}: refused, account data never goes into the log`); continue; }
      try { t = await api('/files/contents?file=' + enc(op.read)); } catch (e) { log(`read ${op.read}: ${e.message.slice(0, 120)}`); continue; }
      if (op.grep) t = t.split('\n').filter((l) => new RegExp(op.grep, 'i').test(l)).join('\n');
      log(`read ${op.read} (${t.length} chars${op.grep ? ', grep ' + op.grep : ''})`);
      out.push('-----8<-----', t.length > 200000 ? t.slice(-200000) : t, '-----8<-----');
    } else if (typeof op.log === 'string') {
      const u = JSON.parse(await api('/files/download?file=' + enc(op.log))).attributes.url;
      let buf = Buffer.from(await (await fetch(u)).arrayBuffer());
      if (op.log.endsWith('.gz')) buf = (await import('node:zlib')).gunzipSync(buf);
      let t = buf.toString('utf8');
      if (op.grep) t = t.split('\n').filter((l) => new RegExp(op.grep, 'i').test(l)).join('\n');
      log(`log ${op.log} (${t.length} chars${op.grep ? ', grep ' + op.grep : ''})`);
      out.push('-----8<-----', t.length > 200000 ? t.slice(-200000) : t, '-----8<-----');
    } else if (op.save) {
      // download a (binary) server file into the repo checkout; the workflow pushes it to panel-log/files/
      const u = JSON.parse(await api('/files/download?file=' + enc(op.save))).attributes.url;
      const buf = Buffer.from(await (await fetch(u)).arrayBuffer());
      fs.mkdirSync('/tmp/log/files', { recursive: true });
      const name = op.as || op.save.split('/').filter(Boolean).join('__');
      fs.writeFileSync('/tmp/log/files/' + name, buf);
      log(`saved ${op.save} (${buf.length} bytes) -> files/${name}`);
    } else if (op.seal) {
      // private files from the server although panel-log can be public: encrypted for the given public key (RSA-OAEP + AES-256-GCM)
      const pack = {};
      for (const f of op.seal.files) {
        const u = JSON.parse(await api('/files/download?file=' + enc(f))).attributes.url;
        pack[f] = Buffer.from(await (await fetch(u)).arrayBuffer()).toString('base64');
      }
      const key = crypto.randomBytes(32), iv = crypto.randomBytes(12), c = crypto.createCipheriv('aes-256-gcm', key, iv);
      const body = Buffer.concat([c.update(zlib.gzipSync(JSON.stringify(pack))), c.final()]);
      const k = crypto.publicEncrypt({ key: crypto.createPublicKey({ key: Buffer.from(op.seal.key, 'base64'), format: 'der', type: 'spki' }), oaepHash: 'sha256' }, key);
      fs.mkdirSync('/tmp/log/files', { recursive: true });
      fs.writeFileSync('/tmp/log/files/' + op.seal.as, Buffer.concat([k, iv, c.getAuthTag(), body]));
      log(`sealed ${op.seal.files.length} files -> files/${op.seal.as}`);
    } else if (op.fetch) {
      // download any URL into panel-log/files/ (e.g. the resource pack)
      const buf = Buffer.from(await (await fetch(op.fetch)).arrayBuffer());
      fs.mkdirSync('/tmp/log/files', { recursive: true });
      fs.writeFileSync('/tmp/log/files/' + op.as, buf);
      log(`fetched ${op.fetch} (${buf.length} bytes) -> files/${op.as}`);
    } else if (op.follow) {
      const mark = console_.length;
      await cmd(op.follow.cmd);
      const m = console_.slice(mark).map((l) => l.match(new RegExp(op.follow.match))).filter(Boolean).pop();
      if (m) await cmd(m[1]); else log('follow: no match');
    } else if (op.cfg) await runCfg(op.cfg);
    else if (op.sha) {
      const u = JSON.parse(await api('/files/download?file=' + enc(op.sha))).attributes.url;
      const buf = Buffer.from(await (await fetch(u)).arrayBuffer());
      log(`sha1 ${op.sha} ${sha1(buf)} ${buf.length}`);
    } else if (op.idle) {
      const end = Date.now() + op.idle * 1000, max = op.max || 0;
      for (let ok = 0; ok < (max ? 2 : 1);) {
        const o = await online().catch(() => null);
        ok = o && o.n <= max ? ok + 1 : 0;
        if (!ok && Date.now() > end) throw new Error('still players online: ' + (o ? o.n : 'unknown'));
        if (ok < (max ? 2 : 1)) await sleep(ok ? 10000 : 20000);
        if (console_.length > 20000) console_.splice(0, 10000);
      }
      log(max ? `at most ${max} online` : 'nobody online');
    } else if (op.recv) await recv(op.recv);
    else if (op.api) {
      // raw client API call: {api:{method:'GET',path:'/backups',body:{...}}} (path relative to the server)
      const r = await api(op.api.path, op.api.body ? { method: op.api.method || 'POST', body: JSON.stringify(op.api.body) } : { method: op.api.method || 'GET' });
      log(`api ${op.api.method || 'GET'} ${op.api.path}`); out.push(r.slice(0, 20000));
    } else if (op.recolor) {
      // server-side recolor to the EconomyCore palette; only file names + counts are logged, never contents
      const { recolorText, SKIP_DIRS, SKIP_FILES } = await import('./recolor.mjs');
      const stamp = op.recolor.stamp || 'bak-pal';
      let files = 0, repl = 0;
      const walk = async (dir) => {
        await sleep(150);
        const d = JSON.parse(await api('/files/list?directory=' + enc(dir))).data;
        for (const f of d) {
          const a = f.attributes, p = dir + '/' + a.name;
          if (!a.is_file) { if (!SKIP_DIRS.test(p + '/')) await walk(p); continue; }
          if (!/\.ya?ml$/i.test(a.name) || SKIP_FILES.test(a.name) || a.size > 400000) continue;
          await sleep(150);
          let t; try { t = await api('/files/contents?file=' + enc(p)); } catch { log('skip (read error) ' + p); continue; }
          const r = recolorText(t);
          if (!r.n) continue;
          if (!op.recolor.dry) {
            await api('/files/write?file=' + enc(p + '.' + stamp), { method: 'POST', body: t, raw: true });
            await sleep(150);
            await api('/files/write?file=' + enc(p), { method: 'POST', body: r.text, raw: true });
          }
          files++; repl += r.n; log(`${op.recolor.dry ? 'would recolor' : 'recolored'} ${p}: ${r.n}`);
        }
      };
      for (const dir of op.recolor.dirs) { try { await walk('plugins/' + dir); } catch (e) { log('skip dir ' + dir + ': ' + e.message.slice(0, 80)); } }
      log(`recolor done: ${files} files, ${repl} codes`);
    } else if (op.find) {
      const f = op.find; if (!f || typeof f.text !== 'string' || f.text.length < 3) throw new Error('find needs {"text": …} with at least 3 characters'); const re = new RegExp(f.text, 'i'), ext = new RegExp('\\.(' + (f.ext || 'yml|yaml|json|toml|txt|conf|properties') + ')$', 'i');
      const no = /^(data|userdata|players?|playerdata|users|saves|backups?|worlds|cache|libs|libraries|logs?|lang|locales?|translations|layouts|stats|\.paper-remapped|bstats)$/i;
      let seen = 0, hits = 0;
      const walk = async (dir, d) => {
        await sleep(120);
        let list;
        try { list = JSON.parse(await api('/files/list?directory=' + enc(dir))).data.map((x) => x.attributes); } catch (e) { log(`find ${dir}: ${e.message.slice(0, 80)}`); return; }
        for (const a of list) {
          const p = (dir === '/' ? '' : dir) + '/' + a.name;
          if (!a.is_file) { if (d > 0 && !no.test(a.name)) await walk(p, d - 1); continue; }
          if (PRIVATE.test(p) || !ext.test(a.name) || /cache|^log/i.test(a.name) || a.size > 400000 || a.size < 5) continue;
          await sleep(120);
          let t;
          try { t = await api('/files/contents?file=' + enc(p)); } catch { continue; }
          seen++;
          if (!re.test(t)) continue;
          red(t).split('\n').forEach((l, i) => { if (re.test(l) && ++hits <= 400) { log(`found ${p}:${i + 1}  ${l.trim().slice(0, 160)}`); } });
        }
      };
      for (const dir of f.dirs || ['/plugins']) await walk(dir, f.depth ?? 2);
      log(`find done: ${seen} files read, ${hits} lines`);
    } else if (op.replace) {
      // in-place text edit of a server file: {replace: path, from: regex, to: text}
      let t;
      try { t = await api('/files/contents?file=' + enc(op.replace)); } catch (e) { log(`replace ${op.replace}: ${e.message.slice(0, 120)}`); continue; }
      const n = t.replace(new RegExp(op.from, op.flags || 'm'), op.to);
      if (n === t) log(`replace ${op.replace}: no match for ${op.from}`);
      else { await api('/files/write?file=' + enc(op.replace), { method: 'POST', body: n, raw: true }); log(`replace ${op.replace}: ${op.from} -> ${op.to}`); }
    } else if (op.pull) {
      const own = ours(op.pull.url);
      if (own) await upload(op.pull.dir, op.pull.name, own);
      else await api('/files/pull', { method: 'POST', body: JSON.stringify({ url: op.pull.url, directory: op.pull.dir, filename: op.pull.name, use_header: false, foreground: true }) });
      log(`pulled ${op.pull.url} -> ${op.pull.dir}/${op.pull.name}`);
    } else if (op.rename) {
      await api('/files/rename', { method: 'PUT', body: JSON.stringify({ root: op.rename.root, files: [{ from: op.rename.from, to: op.rename.to }] }) });
      log(`renamed ${op.rename.root}/${op.rename.from} -> ${op.rename.to}`);
    } else if (op.copy) {
      const t = await api('/files/contents?file=' + enc(op.copy.path));
      const dir = op.copy.path.slice(0, op.copy.path.lastIndexOf('/'));
      await api('/files/write?file=' + enc(dir + '/' + op.copy.to), { method: 'POST', body: t, raw: true });
      log(`backup ${op.copy.path} -> ${dir}/${op.copy.to}`);
    } else if (op.write) {
      const t = fs.readFileSync(op.write.repo, 'utf8');
      await api('/files/write?file=' + enc(op.write.path), { method: 'POST', body: t, raw: true });
      log(`wrote ${op.write.repo} -> ${op.write.path} (${t.length} chars)`);
    } else if (op.restart) {
      const o = await online();
      log('players: ' + (o ? o.line : 'unknown'));
      if (!op.force && (!o || o.n > 0)) throw new Error('restart refused: players online or count unknown');
      await api('/power', { method: 'POST', body: JSON.stringify({ signal: 'restart' }) });
      log('restart sent');
      await sleep(5000);
      try { ws.terminate(); } catch {}
      for (let i = 0; i < 20; i++) { try { await connect(); break; } catch { await sleep(5000); } }
    } else if (op.expect) {        // stops the whole run when none of the last console lines matches
      const n = console_.slice(-(op.lines || 60)).some((l) => new RegExp(op.expect, 'i').test(l));
      log(`expect ${op.expect}: ${n ? 'ok' : 'NOT FOUND'}`);
      if (!n) throw new Error('expectation failed, nothing after this was done');
    } else if (op.until) await until(op.until, op.timeout);
    else log('unknown op: ' + JSON.stringify(op));
  }
} catch (e) {
  failed = true;
  log('ERROR ' + e.message);
  if (/fetch failed/.test(e.message)) for (const u of [HOST + '/', 'https://penguhost.com/', 'https://api.mcsrvstat.us/3/chickensmp.net']) { // who is down?
    try { const r = await fetch(u, { signal: AbortSignal.timeout(15000) }); const t = await r.text(); log(`check ${u} ${r.status} ${u.includes('mcsrv') ? 'game server online: ' + JSON.parse(t).online : ''}`); } catch (x) { log(`check ${u}: ${x.cause?.code || x.message}`); }
  }
}
try { ws && ws.terminate(); } catch {}
fs.writeFileSync('panel-out.txt', out.map(noIp).map(noPos).join('\n') + '\n');
process.exit(failed ? 1 : 0);
