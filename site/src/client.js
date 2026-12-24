// Everything that moves or reacts on the static pages. Account pages (profile, tickets, stats) load their own bundle.
import { track } from './track.js';
import { DISCORD_INVITE_API, SALE, saleOn, STATUS_API, STATUS_API_BACKUP } from './const.js';

const $ = (s, r = document) => r.querySelector(s); const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const calm = matchMedia('(prefers-reduced-motion: reduce)'); const lang = document.documentElement.lang; const API = '/api/app';
const nf = new Intl.NumberFormat(lang === 'de' ? 'de-DE' : 'en-US');

if (!saleOn()) document.documentElement.classList.remove('sale-on');
for (const el of $$('[data-countdown]')) { const n = Math.floor((Date.parse(SALE.until) - Date.now()) / 864e5); el.textContent = n >= 1 ? el.dataset.many.replace('{n}', n) : el.dataset.one; }

// ---- copy, toast, menu, language
let toastT;
export function toast(msg) { const b = $('[data-toastbox]'); if (!b) return; b.textContent = msg; b.classList.add('on'); clearTimeout(toastT); toastT = setTimeout(() => b.classList.remove('on'), 2600); }
async function copy(text) {
  try { await navigator.clipboard.writeText(text); } catch { const a = document.createElement('textarea'); a.value = text; a.style.cssText = 'position:fixed;opacity:0'; document.body.append(a); a.select(); document.execCommand('copy'); a.remove(); }
}
document.addEventListener('click', (e) => {
  const c = e.target.closest('[data-copy]');
  if (c) { copy(c.dataset.copy); if (c.dataset.done) { c.classList.add('ok'); clearTimeout(c._t); c._t = setTimeout(() => c.classList.remove('ok'), 2200); toast(c.dataset.done); } else toast(`${c.dataset.toast}: ${c.dataset.copy}`); }
  const k = e.target.closest('[data-track]'); if (k) track(k.dataset.track);
  const l = e.target.closest('[data-lang]'); if (l) try { localStorage.setItem('csmp-lang', l.dataset.lang); } catch { /* private mode */ }
  const m = $('#menu');
  if (e.target.closest('[data-menu]')) { m.showModal(); $('[data-menu]').setAttribute('aria-expanded', 'true'); } else if (m && m.open && (e.target.closest('[data-menu-close]') || e.target.closest('#menu a') || e.target === m)) m.close();
});
$('#menu')?.addEventListener('close', () => $('[data-menu]').setAttribute('aria-expanded', 'false'));
try { if (localStorage.getItem('csmp-token')) for (const a of $$('[data-acc]')) $('span', a).textContent = a.dataset.in; } catch { /* private mode */ }

// ---- monthly goal
const goals = $$('[data-goal]');
if (goals.length) {
  const eur = (v) => nf.format(Math.round(v * 100) / 100);
  fetch('/api/goal').then((r) => (r.ok ? r.json() : null)).then((g) => {
    if (!g || !(g.goal > 0)) return;
    for (const el of goals) {
      const d = el.dataset; $('h3', el).textContent = $('h3', el).textContent.replace(d.goal, eur(g.goal));
      const bar = $('.goalbar', el); bar.style.setProperty('--n', Math.min(40, Math.round(g.goal))); bar.style.setProperty('--v', Math.min(1, g.sum / g.goal));
      const txt = d.of.replace('{a}', eur(g.sum)).replace('{n}', eur(g.goal)); bar.setAttribute('aria-label', txt); $('.goaltxt b', el).textContent = txt;
      $('.goaltxt span', el).textContent = g.sum <= 0 ? d.zero : g.sum >= g.goal ? d.full : d.more.replace('{n}', eur(g.goal - g.sum));
    }
  }).catch(() => {});
}

// ---- scroll: header, hero depth, dungeon stage
const top = $('[data-top]'); const hero = $('[data-hero]'); const stage = $('[data-stage]'); const mouse = { x: 0, y: 0, tx: 0, ty: 0 };
let vh = innerHeight; addEventListener('resize', () => { vh = innerHeight; kick(); });
let lastY = scrollY; let queued = false; const kick = () => { if (!queued) { queued = true; requestAnimationFrame(frame); } };
function frame() {
  queued = false; const y = scrollY; top?.classList.toggle('solid', y > 40); if (Math.abs(y - lastY) > 6) { top?.classList.toggle('away', y > lastY && y > vh * .4); lastY = y; }
  if (hero && y < vh * 1.2 && !calm.matches) {
    mouse.x += (mouse.tx - mouse.x) * .08; mouse.y += (mouse.ty - mouse.y) * .08;
    hero.style.setProperty('--sy', (y / vh).toFixed(4)); hero.style.setProperty('--mx', mouse.x.toFixed(4)); hero.style.setProperty('--my', mouse.y.toFixed(4));
    if (Math.abs(mouse.tx - mouse.x) + Math.abs(mouse.ty - mouse.y) > .002) kick();
  }
  if (stage) {
    const r = stage.getBoundingClientRect();
    if (r.top < vh && r.bottom > 0) {
      const p = Math.max(0, Math.min(2, -r.top / ((r.height - vh) / 2))); // 0..2 over three panels
      for (const i of [1, 2]) stage.style.setProperty(`--w${i}`, Math.max(0, Math.min(1, (p - i + .72) / .44)).toFixed(4));
      stage.style.setProperty('--p', p.toFixed(4)); stage.dataset.now = String(Math.round(p));
    }
  }
}
addEventListener('scroll', kick, { passive: true });
if (hero && matchMedia('(hover: hover)').matches) hero.addEventListener('pointermove', (e) => { mouse.tx = e.clientX / innerWidth - .5; mouse.ty = e.clientY / vh - .5; kick(); });
kick();

// ---- falling snow, embers, void dust
const KIND = { snow: { n: 90, c: '255,255,255', vy: [18, 60], vx: 14, s: [1, 3.4], a: [.35, .95] }, molten: { n: 80, c: '255,132,40', vy: [-70, -22], vx: 26, s: [1, 3], a: [.4, 1] }, void: { n: 70, c: '196,120,255', vy: [-22, 14], vx: 18, s: [1, 3], a: [.3, .9] } };
function fall(cv) {
  if (calm.matches) return; const g = cv.getContext('2d'); let W, H, ps = [], last = 0, on = false, raf; const host = cv.parentElement; const st = cv.dataset.fall === 'stage' ? cv.closest('[data-stage]') : null;
  const kind = () => (st ? ['snow', 'molten', 'void'][+(st.dataset.now || 0)] : cv.dataset.fall); let k = kind();
  const rnd = (a, b) => a + Math.random() * (b - a);
  const mk = (q, any) => ({ x: Math.random() * W, y: any ? Math.random() * H : q.vy[0] + q.vy[1] > 0 ? -6 : H + 6, vy: rnd(...q.vy), s: Math.round(rnd(...q.s)), a: rnd(...q.a), p: Math.random() * 6.3, k });
  const size = () => { const d = Math.min(1.5, devicePixelRatio || 1); W = host.clientWidth; H = host.clientHeight; cv.width = W * d; cv.height = H * d; g.setTransform(d, 0, 0, d, 0, 0); };
  const fill = () => { const q = KIND[k]; const n = Math.round(q.n * Math.min(1.4, W / 1100 + .25)); ps = Array.from({ length: n }, () => mk(q, true)); };
  function tick(now) {
    if (!on) return; raf = requestAnimationFrame(tick); const dt = Math.min(.05, (now - last) / 1000); last = now; const nk = kind(); if (nk !== k) { k = nk; fill(); }
    const q = KIND[k]; g.clearRect(0, 0, W, H);
    for (let i = 0; i < ps.length; i++) { const p = ps[i]; p.y += p.vy * dt; p.x += Math.sin(now / 1400 + p.p) * q.vx * dt; if (p.y > H + 8 || p.y < -8) ps[i] = mk(q); g.fillStyle = `rgba(${q.c},${p.a})`; g.fillRect(p.x, p.y, p.s, p.s); }
  }
  new ResizeObserver(() => { size(); fill(); }).observe(host);
  new IntersectionObserver(([e]) => { on = e.isIntersecting; cancelAnimationFrame(raf); if (on) { last = performance.now(); raf = requestAnimationFrame(tick); } }).observe(cv);
}
$$('canvas[data-fall]').forEach(fall);

// ---- server status, players online, leaderboard, Discord
const face = (n, s = 32) => { const i = new Image(s, s); i.src = `https://mc-heads.net/avatar/${encodeURIComponent(n)}/${s * 2}`; i.alt = ''; i.loading = 'lazy'; return i; };
async function status() {
  for (const u of [STATUS_API, STATUS_API_BACKUP]) try {
    const d = await (await fetch(u)).json(); const motd = JSON.stringify(d.motd || '').toLowerCase() + JSON.stringify(d.version || '').toLowerCase();
    return { online: !!d.online, n: d.players ? d.players.online || 0 : 0, maint: motd.includes('maintenance') };
  } catch { /* next source */ }
  return null;
}
const lives = $$('[data-live]');
if (lives.length || $('[data-sharenow]')) status().then(async (s) => {
  if (!s) return; let names = []; try { names = (await (await fetch(`${API}?action=online`)).json()).names || []; } catch { /* no list */ }
  for (const l of lives) {
    const x = $('span', l); l.classList.add(s.maint ? 'wait' : s.online ? 'on' : 'off');
    x.textContent = s.maint ? l.dataset.maint : !s.online ? l.dataset.off : s.n === 1 ? l.dataset.one : s.n > 1 ? l.dataset.many.replace('{n}', nf.format(s.n)) : x.textContent;
    const f = $('[data-faces]', l); if (f && s.online && !s.maint) names.slice(0, 6).forEach((n) => { const i = face(n, 28); i.title = n; f.append(i); });
  }
  const sh = $('[data-sharenow]'); if (sh && s.online && s.n) sh.textContent = `${sh.dataset.label} $${new Intl.NumberFormat('en-US').format(s.n * 1000)}`;
});
const on = $('[data-online]');
if (on) fetch(`${API}?action=online`).then((r) => r.json()).then((d) => { on.replaceChildren(...((d.names || []).length ? d.names.slice(0, 40).map((n) => { const li = document.createElement('li'); li.append(face(n, 24), n); return li; }) : [Object.assign(document.createElement('li'), { className: 'none', textContent: $('[data-board]')?.dataset.empty || '' })])); }).catch(() => on.replaceChildren());
const boards = $$('[data-board]');
if (boards.length) fetch(`${API}?action=leaderboard`).then((r) => r.json()).then((d) => {
  for (const p of $$('[data-joined]')) if (d.players) p.textContent = p.dataset.joined.replace('{n}', nf.format(d.players));
  for (const b of boards) {
    const list = $('[data-list]', b); const show = (k) => {
      const rows = (d[k] || []).slice(0, +b.dataset.board); const max = rows[0]?.value || 1; const f = (v) => (k === 'playtime' ? `${nf.format(Math.round(v / 72000))} ${b.dataset.h}` : k === 'balance' ? `$${new Intl.NumberFormat('en-US', { notation: 'compact', maximumFractionDigits: 1 }).format(v)}` : nf.format(v));
      list.replaceChildren(...rows.map((r, i) => { const li = document.createElement('li'); li.style.setProperty('--v', Math.max(.04, r.value / max)); const n = document.createElement('b'); n.textContent = r.name; const v = document.createElement('span'); v.textContent = f(r.value); const im = i === 0 ? Object.assign(new Image(120, 240), { src: `https://mc-heads.net/body/${r.uuid}/240`, alt: '', className: 'body' }) : face(r.uuid || r.name, 36); li.append(im, n, v); return li; }));
      for (const t of $$('[data-b]', b)) t.setAttribute('aria-pressed', String(t.dataset.b === k));
    };
    b.addEventListener('click', (e) => { const t = e.target.closest('[data-b]'); if (t) show(t.dataset.b); }); show('playtime');
  }
}).catch(() => {});
const dc = $('[data-discord]');
if (dc) fetch(DISCORD_INVITE_API).then((r) => r.json()).then((d) => { if (d.approximate_member_count) { $('span', dc).textContent = dc.dataset.discord.replace('{m}', nf.format(d.approximate_member_count)).replace('{o}', nf.format(d.approximate_presence_count)); dc.classList.add('on'); } }).catch(() => {});

// ---- kill effects cinema
const fx = $('[data-fx]');
if (fx) {
  const v = $('video', fx); const bs = $$('[data-fxid]', fx); const cap = $('[data-cap]', fx); const pp = $('[data-pp]', fx); let cur = 0; let seen = false; let stopped = calm.matches;
  const ui = () => { fx.classList.toggle('paused', v.paused); pp.setAttribute('aria-label', v.paused ? pp.dataset.play : pp.dataset.pause); };
  const go = (i, user) => { cur = (i + bs.length) % bs.length; const b = bs[cur]; bs.forEach((x, k) => { x.setAttribute('aria-pressed', String(k === cur)); x.style.setProperty('--t', 0); }); cap.textContent = b.dataset.text; v.setAttribute('aria-label', b.textContent); v.poster = `/video/${b.dataset.fxid}.webp`; v.src = `/video/${b.dataset.fxid}.mp4`; if (user) { stopped = false; track('play_effect'); if (innerWidth < 900) b.scrollIntoView({ behavior: 'smooth', inline: 'center', block: 'nearest' }); } if (seen && !stopped) v.play().catch(() => {}); };
  v.addEventListener('timeupdate', () => bs[cur].style.setProperty('--t', v.duration ? v.currentTime / v.duration : 0)); v.addEventListener('ended', () => go(cur + 1)); v.addEventListener('play', ui); v.addEventListener('pause', ui);
  bs.forEach((b, i) => b.addEventListener('click', () => go(i, true))); pp.addEventListener('click', () => { if (v.paused) { stopped = false; if (!v.src) go(cur); v.play().catch(() => {}); } else { stopped = true; v.pause(); } }); ui();
  new IntersectionObserver(([e]) => { seen = e.isIntersecting; if (seen) { if (!v.src) go(0); if (!stopped) v.play().catch(() => {}); } else v.pause(); }, { threshold: .35 }).observe(v);
}

// ---- share calculator
const sh = $('[data-share]');
if (sh) {
  const o = (k) => $(`[data-o="${k}"]`, sh); const calc = () => { const a = +$('[data-i="a"]', sh).value; const b = +$('[data-i="b"]', sh).value; const p = Math.round(100000 * (b * .985 - a * 1.015)); o('a').textContent = a; o('b').textContent = b; o('word').textContent = p >= 0 ? sh.dataset.gain : sh.dataset.lose; o('sum').textContent = `$${new Intl.NumberFormat('en-US').format(Math.abs(p))}`; sh.classList.toggle('loss', p < 0); for (const i of $$('input', sh)) i.style.setProperty('--f', (i.value - i.min) / (i.max - i.min)); };
  sh.addEventListener('input', calc); sh.addEventListener('change', () => track('share')); calc();
}

// ---- relics: 3D viewer, loaded shortly before it is needed
const rel = $('[data-relics]');
if (rel) { const io = new IntersectionObserver(([e]) => { if (e.isIntersecting) { io.disconnect(); import('./relics.js').then((m) => m.start(rel)); } }, { rootMargin: '600px' }); io.observe(rel); }

// ---- profile, tickets, statistics
const app = $('[data-app]');
if (app) import('./account.jsx').then((m) => m.mount(app, app.dataset.app, lang, toast));
