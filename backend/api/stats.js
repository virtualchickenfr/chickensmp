// Website statistics without cookies and without stored IP addresses.
// One Redis hash per day (st:d:<yyyy-mm-dd>) with counters and one HyperLogLog (st:u:<day>) for the number of
// visitors. A HyperLogLog only keeps a statistical estimate, no list of visitors.
// POST            {p:'/store', l:'de', d:'m', r:'google.com', n:1, t:42, c:['copy_ip', ...]}  (sendBeacon)
// GET  ?days=30   for the owners only (login token of the website)
import { getJson, sha, readBody } from './_store.js';

const URL_ = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || '';
const TOKEN = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || '';
const OWNERS = ['8aae6529-3b81-4583-b85a-dc5da92c6ddd', '6a291609-f975-45de-98eb-6c5bc40cf258', 'a0deb483-eda2-497c-96c0-d0c373325b54']; // Fuzed_d, CarbonCPVP, ChickenSMP_
const PAGES = ['/', '/join', '/store', '/community', '/profile', '/tickets', '/terms', '/privacy', '/404'];
const CLICKS = /^(copy_ip|copy_cmd|join_guide|discord|tiktok|youtube|penguhost|login|ticket|compare|play_effect|boss|relic|arena|lang|nav|share|sale|buy_[a-z_]{2,20})$/;
const KEEP = 400 * 86400;

async function cmd(...args) {
  const r = await fetch(URL_, { method: 'POST', headers: { Authorization: `Bearer ${TOKEN}`, 'Content-Type': 'application/json' }, body: JSON.stringify(args) });
  const d = await r.json();
  if (d.error) throw new Error(d.error);
  return d.result;
}
export const berlin = (ms = Date.now()) => {
  const p = Object.fromEntries(new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Berlin', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', hourCycle: 'h23' }).formatToParts(ms).map((x) => [x.type, x.value]));
  return { day: `${p.year}-${p.month}-${p.day}`, hour: p.hour };
};

// one script = one Redis command: limit per visitor and minute, then all counters
const WRITE = `
local n = redis.call('INCR', KEYS[4]); if n == 1 then redis.call('EXPIRE', KEYS[4], 60) end
if n > 40 then return 0 end
redis.call('PFADD', KEYS[2], ARGV[1]); redis.call('PFADD', KEYS[3], ARGV[1]); redis.call('EXPIRE', KEYS[3], 600)
for i = 3, #ARGV, 2 do redis.call('HINCRBY', KEYS[1], ARGV[i], ARGV[i + 1]) end
redis.call('EXPIRE', KEYS[1], ARGV[2]); redis.call('EXPIRE', KEYS[2], ARGV[2])
return 1`;
const READ = `
local out = {}
local n = tonumber(ARGV[1])
for i = 1, n do out[i] = { redis.call('HGETALL', KEYS[i]), redis.call('PFCOUNT', KEYS[n + i]) } end
local all = {}; for i = 1, n do all[i] = KEYS[n + i] end
local live = {}; for i = 2 * n + 1, #KEYS do live[#live + 1] = KEYS[i] end
return { out, redis.call('PFCOUNT', unpack(all)), redis.call('PFCOUNT', unpack(live)) }`;

export default async function handler(req, res) {
  res.setHeader('Cache-Control', 'no-store');
  if (req.method === 'POST') {
    const ua = String(req.headers['user-agent'] || '');
    if (!ua || /bot|crawl|spider|slurp|preview|headless|lighthouse|monitor|curl|wget|python|axios/i.test(ua)) return res.status(204).end();
    const b = readBody(req);
    const ip = String(req.headers['x-real-ip'] || String(req.headers['x-forwarded-for'] || '').split(',')[0]).trim();
    const who = sha(`${TOKEN.slice(0, 24)}|${ip}|${ua}`).slice(0, 24); // only used inside this request
    const now = Date.now(); const { day, hour } = berlin(now);
    const add = [];
    const inc = (k, n = 1) => add.push(k, String(n));
    const page = PAGES.includes(b.p) ? b.p : '/404';
    if (b.v) {
      inc('v'); inc(`p:${page}`); inc(`h:${hour}`);
      if (b.n) {
        inc('s'); inc(`d:${b.d === 'm' ? 'm' : 'd'}`); inc(`l:${b.l === 'de' ? 'de' : 'en'}`);
        const co = String(req.headers['x-vercel-ip-country'] || '').toUpperCase(); if (/^[A-Z]{2}$/.test(co)) inc(`co:${co}`);
        const ref = String(b.r || '').toLowerCase().replace(/^www\./, ''); inc(`r:${/^[a-z0-9.-]{3,60}$/.test(ref) && ref.includes('.') ? ref : 'direct'}`);
      }
    }
    const sec = Math.min(1800, Math.max(0, Math.round(Number(b.t) || 0))); if (sec) { inc('sec', sec); inc('secn'); }
    for (const c of (Array.isArray(b.c) ? b.c : []).slice(0, 40)) if (typeof c === 'string' && CLICKS.test(c)) { inc('c'); inc(`c:${c}`); }
    if (!add.length) return res.status(204).end();
    try { await cmd('EVAL', WRITE, '4', `st:d:${day}`, `st:u:${day}`, `st:l:${Math.floor(now / 300000)}`, `st:rl:${who}:${Math.floor(now / 60000)}`, who, String(KEEP), ...add); } catch (e) { console.error('stats', e.message); }
    return res.status(204).end();
  }
  if (req.method !== 'GET') return res.status(405).json({ error: 'method' });
  const tok = String(req.headers.authorization || '').replace(/^Bearer\s+/i, '').trim();
  const t = tok.length === 64 ? await getJson(`tokens/${sha(tok)}.json`) : null;
  if (!t) return res.status(401).json({ error: 'auth' });
  if (!OWNERS.includes(String(t.uuid).toLowerCase())) return res.status(403).json({ error: 'owner' });
  const days = [7, 30, 90].includes(Number(req.query && req.query.days)) ? Number(req.query.days) : 30;
  const now = Date.now(); const list = [];
  for (let i = days - 1; i >= 0; i--) list.push(berlin(now - i * 86400000).day);
  const b5 = Math.floor(now / 300000);
  const [rows, visitors, live] = await cmd('EVAL', READ, String(2 * days + 2), ...list.map((d) => `st:d:${d}`), ...list.map((d) => `st:u:${d}`), `st:l:${b5}`, `st:l:${b5 - 1}`, String(days));
  const total = {};
  const out = rows.map(([h, u], i) => {
    const o = {}; for (let k = 0; k < h.length; k += 2) { o[h[k]] = Number(h[k + 1]); total[h[k]] = (total[h[k]] || 0) + Number(h[k + 1]); }
    return { day: list[i], visitors: Number(u), views: o.v || 0, clicks: o.c || 0, copies: o['c:copy_ip'] || 0 };
  });
  return res.json({ days: out, visitors: Number(visitors), live: Number(live), total });
}
