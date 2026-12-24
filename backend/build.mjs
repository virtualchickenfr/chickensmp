// Runs on Vercel at every deploy. Collects everything the public needs (website, app updates, texture pack,
// APK) into public/, so nothing is loaded from GitHub at runtime and the repo can stay private.
//
// Where the files come from, per part (web, ota, media, apk):
//   1. sources.json "<part>": a direct download URL (for the private repo: a short-lived signed link)
//   2. env GITHUB_READ_TOKEN (optional, read-only) -> newest version straight from the repo
//   3. otherwise the files that are live right now are copied over unchanged (list: /_files.json)
import { execFileSync } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

const REPO = 'virtualchickenfr/chickensmp';
const LIVE = 'https://store.chickensmp.net';
const OUT = 'public';
const TOKEN = String(process.env.GITHUB_READ_TOKEN || '').trim();
const src = JSON.parse(fs.readFileSync('sources.json', 'utf8'));
const DEST = { web: '', ota: 'ota/', media: 'pack/', apk: 'ChickenSMP.apk' };

async function get(url, headers = {}) {
  let last;
  for (let i = 0; i < 4; i++) {
    try {
      const r = await fetch(url, { headers: { 'User-Agent': 'chickensmp-build', ...headers } });
      if (r.ok) return Buffer.from(await r.arrayBuffer());
      last = new Error(`HTTP ${r.status}`);
      if (r.status === 404 || r.status === 403 || r.status === 401) break;
    } catch (e) { last = e; }
    await new Promise((s) => setTimeout(s, 800 * (i + 1)));
  }
  throw new Error(`${url.split('?')[0]}: ${last.message}`);
}
const write = (rel, buf) => { const f = path.join(OUT, rel); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, buf); };
const walk = (d, base = d) => fs.readdirSync(d, { withFileTypes: true }).flatMap((e) => (e.isDirectory() ? walk(path.join(d, e.name), base) : [path.relative(base, path.join(d, e.name)).split(path.sep).join('/')]));

function unpack(part, tgz) {
  const dir = path.resolve('.tmp', part);
  fs.rmSync(dir, { recursive: true, force: true }); fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(`${dir}.tgz`, tgz);
  execFileSync('tar', ['-xzf', `${dir}.tgz`, '-C', dir, '--strip-components=1']);
  let n = 0;
  for (const f of walk(dir)) {
    if (f === '.nojekyll') continue;
    if (part === 'media' && !/^pack\/[A-Za-z0-9._-]+\.zip$/.test(f)) continue; // only the packs are public
    write(part === 'media' ? f : DEST[part] + f, fs.readFileSync(path.join(dir, f))); n++;
  }
  if (!n) throw new Error(`${part}: empty archive`);
  return n;
}

async function fromLive(part) {
  const list = JSON.parse((await get(`${LIVE}/_files.json?t=${Date.now()}`)).toString('utf8'))[part];
  if (!list || !Object.keys(list).length) throw new Error(`${part}: nothing live to copy`);
  const names = Object.keys(list);
  for (let i = 0; i < names.length; i += 8) {
    await Promise.all(names.slice(i, i + 8).map(async (f) => {
      const buf = await get(`${LIVE}/${f.split('/').map(encodeURIComponent).join('/')}`);
      if (crypto.createHash('sha256').update(buf).digest('hex') !== list[f]) throw new Error(`${f}: checksum differs`);
      write(f, buf);
    }));
  }
  return names.length;
}

// Legal notice: the details come from the Vercel environment (IMPRINT_NAME, IMPRINT_MAIL, optional IMPRINT_STREET + IMPRINT_CITY), never from the repo.
// Without name and mail the page and all links to it are left out. Without an address its lines are dropped, also the reference to the law.
function imprint() {
  const v = Object.fromEntries(['NAME', 'MAIL', 'STREET', 'CITY'].map((k) => [k, String(process.env[`IMPRINT_${k}`] || '').trim()]));
  const page = path.join(OUT, 'impressum/index.html'); const ok = !!(v.NAME && v.MAIL && fs.existsSync(page)); const addr = !!(v.STREET && v.CITY);
  const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  if (ok) {
    let h = fs.readFileSync(page, 'utf8');
    if (!addr) h = h.replace('<br>{{STREET}}<br>{{CITY}}<br>Deutschland', '').replace('<p>Angaben gemäß § 5 DDG</p>', '').replace('{{NAME}}, Anschrift wie oben', '{{NAME}}');
    h = h.replace(/\{\{(NAME|STREET|CITY|MAIL)\}\}/g, (_, k) => (k === 'MAIL' ? `<a href="mailto:${esc(v.MAIL)}">${esc(v.MAIL)}</a>` : esc(v[k])));
    if (h.includes('{{')) throw new Error('imprint: a field is empty');
    fs.writeFileSync(page, h);
  } else {
    fs.rmSync(path.join(OUT, 'impressum'), { recursive: true, force: true });
    for (const f of walk(OUT).filter((x) => x.endsWith('.html'))) { const p = path.join(OUT, f); fs.writeFileSync(p, fs.readFileSync(p, 'utf8').replace(/ ?<a [^>]*data-imprint[^>]*>[^<]*<\/a>/g, '')); }
  }
  console.log(`imprint: ${ok ? (addr ? 'complete' : 'without address') : 'left out, name or mail is missing'}`);
}

fs.rmSync(OUT, { recursive: true, force: true }); fs.mkdirSync(OUT);
const gh = { Authorization: `Bearer ${TOKEN}`, Accept: 'application/vnd.github+json' };
const files = {};
for (const part of ['web', 'ota', 'media', 'apk']) {
  const before = new Set(walk(OUT));
  let from = '';
  const tries = [];
  if (src[part]) tries.push(['sources.json', () => get(src[part])]);
  if (TOKEN && part !== 'apk') tries.push(['repo', () => get(`https://api.github.com/repos/${REPO}/tarball/${part}`, gh)]);
  if (TOKEN && part === 'apk') tries.push(['repo', async () => {
    const rel = JSON.parse((await get(`https://api.github.com/repos/${REPO}/releases/latest`, gh)).toString('utf8'));
    return get(rel.assets.find((a) => a.name === 'ChickenSMP.apk').url, { ...gh, Accept: 'application/octet-stream' });
  }]);
  for (const [name, load] of tries) {
    try { const b = await load(); if (part === 'apk') write(DEST.apk, b); else unpack(part, b); from = name; break; } catch (e) { console.log(`${part}: ${name} failed (${e.message})`); }
  }
  if (!from) { await fromLive(part); from = 'live site'; }
  if (part === 'web' && from !== 'live site') imprint();
  const mine = walk(OUT).filter((f) => !before.has(f));
  if (part === 'ota') { // app updates point to our own domain instead of raw.githubusercontent.com
    const p = path.join(OUT, 'ota/manifest.json');
    const m = fs.readFileSync(p, 'utf8').replaceAll(`https://raw.githubusercontent.com/${REPO}/ota/`, `${LIVE}/ota/`);
    if (m.includes('raw.githubusercontent.com')) throw new Error('ota manifest still points to GitHub');
    fs.writeFileSync(p, m);
  }
  files[part] = Object.fromEntries(mine.map((f) => [f, crypto.createHash('sha256').update(fs.readFileSync(path.join(OUT, f))).digest('hex')]));
  console.log(`${part}: ${mine.length} files from ${from}`);
}
for (const need of ['index.html', '404.html', 'store/index.html', 'ota/manifest.json', 'ChickenSMP.apk']) if (!fs.existsSync(path.join(OUT, need))) throw new Error(`missing ${need}`);
write('_files.json', JSON.stringify(files));
fs.rmSync('.tmp', { recursive: true, force: true });
