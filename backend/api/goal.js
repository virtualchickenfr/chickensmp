// Monthly goal on the website. The team sells by hand in Discord tickets, so an owner enters every sale on /stats.
// GET                 {month, goal, sum}                 public, amounts in euros
// POST {add: 9.79}    adds a sale                        owners only (login token of the website)
// POST {undo: true}   takes the last sale of this month back
// POST {goal: 30}     changes the goal
// Redis: goal:<yyyy-mm> = list of sales in cents (newest first), goal:target = goal in cents.
import { getJson, sha, readBody } from './_store.js';
import { berlin } from './stats.js';

const URL_ = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || '';
const TOKEN = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || '';
const OWNERS = ['8aae6529-3b81-4583-b85a-dc5da92c6ddd', '6a291609-f975-45de-98eb-6c5bc40cf258', 'a0deb483-eda2-497c-96c0-d0c373325b54']; // Fuzed_d, CarbonCPVP, ChickenSMP_
const GOAL = 3000;

async function cmd(...args) {
  const r = await fetch(URL_, { method: 'POST', headers: { Authorization: `Bearer ${TOKEN}`, 'Content-Type': 'application/json' }, body: JSON.stringify(args) });
  const d = await r.json();
  if (d.error) throw new Error(d.error);
  return d.result;
}
const cents = (v, max) => { const n = Math.round(Number(String(v).replace(',', '.')) * 100); return Number.isFinite(n) && n > 0 && n <= max ? n : 0; };
async function state() {
  const month = berlin().day.slice(0, 7);
  const [list, target] = await Promise.all([cmd('LRANGE', `goal:${month}`, '0', '-1'), cmd('GET', 'goal:target')]);
  return { month, goal: (Number(target) || GOAL) / 100, sum: (list || []).reduce((a, b) => a + Number(b), 0) / 100, sales: (list || []).length, last: list && list.length ? Number(list[0]) / 100 : 0 };
}

export default async function handler(req, res) {
  try {
    if (req.method === 'GET') {
      const { month, goal, sum } = await state();
      res.setHeader('Cache-Control', 'public, max-age=0, s-maxage=30, stale-while-revalidate=300');
      return res.json({ month, goal, sum });
    }
    res.setHeader('Cache-Control', 'no-store');
    if (req.method !== 'POST') return res.status(405).json({ error: 'method' });
    const tok = String(req.headers.authorization || '').replace(/^Bearer\s+/i, '').trim();
    const t = tok.length === 64 ? await getJson(`tokens/${sha(tok)}.json`) : null;
    if (!t) return res.status(401).json({ error: 'auth' });
    if (!OWNERS.includes(String(t.uuid).toLowerCase())) return res.status(403).json({ error: 'owner' });
    const b = readBody(req); const key = `goal:${berlin().day.slice(0, 7)}`;
    if (b.add !== undefined) { const n = cents(b.add, 50000); if (!n) return res.status(400).json({ error: 'amount' }); await cmd('LPUSH', key, String(n)); }
    if (b.undo) await cmd('LPOP', key);
    if (b.goal !== undefined) { const n = cents(b.goal, 1000000); if (!n) return res.status(400).json({ error: 'amount' }); await cmd('SET', 'goal:target', String(n)); }
    return res.json(await state());
  } catch (e) { console.error('goal', e.message); return res.status(500).json({ error: 'server' }); }
}
