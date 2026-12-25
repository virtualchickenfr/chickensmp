// Profile, tickets and the owners' statistics. Talks to the same API as the app (api/app, api/login, api/stats).
import { render } from 'preact';
import { useCallback, useEffect, useRef, useState } from 'preact/hooks';
import { DISCORD, EXTRAS, RANKS } from './data.js';
import { make } from './i18n.js';
import { href, Ico } from './ui.jsx';
// LuckPerms group name -> rank name in the store (the groups kept their old names)
const GROUP = { hero: 'plus', elite: 'titan', titan: 'mythic', supreme: 'mythic', prestige: 'immortal' };

const API = '/api/app'; const LOGIN = '/api/login'; const KEY = 'csmp-token';
const store = { get: (k) => { try { return localStorage.getItem(k); } catch { return null; } }, set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* private mode */ } }, del: (k) => { try { localStorage.removeItem(k); } catch { /* private mode */ } } };
const call = (u, tok, body) => fetch(u, { method: body ? 'POST' : 'GET', headers: { ...(tok ? { Authorization: `Bearer ${tok}` } : {}), ...(body ? { 'Content-Type': 'application/json' } : {}) }, body: body ? JSON.stringify(body) : undefined });
const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);
let t; let lang; let toast; let nf;

function Login({ onToken, title, text }) {
  const [step, setStep] = useState('name'); const [name, setName] = useState(''); const [code, setCode] = useState(''); const [to, setTo] = useState(''); const [busy, setBusy] = useState(false); const [err, setErr] = useState(''); const box = useRef(null);
  const fail = (m) => { setErr(m); setBusy(false); box.current?.animate?.([{ transform: 'translateX(-7px)' }, { transform: 'translateX(6px)' }, { transform: 'translateX(-3px)' }, { transform: 'none' }], 260); };
  const send = async (e) => {
    e.preventDefault(); const n = name.trim(); if (!/^\.?[A-Za-z0-9_]{2,16}$/.test(n)) return fail(t('nameBad')); setBusy(true); setErr('');
    try { const r = await call(`${LOGIN}?action=start`, null, { name: n }); const d = await r.json().catch(() => ({})); if (!r.ok) { if (d.error === 'staff') setStep('app'); return fail(t({ staff: 'nameStaff', unknown: 'nameUnknown', wait: 'nameWait' }[d.error] || 'nameBad')); } setTo(d.name || n); setCode(''); setStep('code'); setBusy(false); } catch { fail(t('noConnection')); }
  };
  const check = async (e) => {
    e?.preventDefault(); const c = code.toUpperCase().replace(/[^A-Z0-9]/g, ''); if (c.length < (step === 'app' ? 8 : 6)) return fail(t(step === 'app' ? 'codeShort' : 'codeShort6')); setBusy(true); setErr('');
    try { const r = await call(`${LOGIN}?action=code`, null, step === 'app' ? { code: c } : { code: c, name: to }); const d = await r.json(); if (!r.ok || !d.token) return fail(t('codeInvalid')); store.set(KEY, d.token); toast(t('loggedIn')); onToken(d.token); } catch { fail(t('noConnection')); }
  };
  return (
    <div class="login">
      <div><h1>{title}</h1><p class="lead">{text}</p><ol class="how">{(step === 'app' ? ['l1', 'l2', 'l3'] : ['n1', 'n2', 'n3']).map((k) => <li>{t(k)}</li>)}</ol></div>
      <form class="pane" onSubmit={step === 'name' ? send : check} noValidate>
        <div ref={box}>
          {step === 'name' ? <label>{t('namePh')}<input value={name} onInput={(e) => { setName(e.target.value); setErr(''); }} autocomplete="username" autocapitalize="none" spellcheck={false} maxLength={17} enterkeyhint="send" aria-invalid={!!err} /></label>
            : <label>{step === 'code' ? t('codeSentTo', { name: to }) : t('l3')}<input class="code" value={code} onInput={(e) => { setCode(e.target.value.toUpperCase()); setErr(''); }} autocomplete="one-time-code" autocapitalize="characters" spellcheck={false} maxLength={step === 'app' ? 9 : 6} placeholder={step === 'app' ? 'XXXX-XXXX' : '······'} enterkeyhint="go" aria-invalid={!!err} /></label>}
        </div>
        {err ? <p class="err" role="alert">{err}</p> : null}
        <button class="btn fire big" disabled={busy}>{step === 'name' ? t('sendCode') : t('login')}</button>
        <button type="button" class="textbtn" onClick={() => { setErr(''); setCode(''); setStep(step === 'name' ? 'app' : 'name'); }}>{step === 'name' ? t('useAppCode') : t('useName')}</button>
        <p class="note">{t('loginHint')} <a href={DISCORD} target="_blank" rel="noopener">{t('loginHelp')}</a></p>
      </form>
    </div>
  );
}

function Daily({ tok }) {
  const [d, setD] = useState(null); const [busy, setBusy] = useState(false);
  const load = useCallback(async () => { try { const r = await call(`${API}?action=daily`, tok); if (r.ok) { const j = await r.json(); if (Array.isArray(j.rewards)) setD(j); } } catch { /* offline */ } }, [tok]);
  useEffect(() => { load(); }, [load]);
  if (!d) return null;
  const claim = async () => { setBusy(true); try { const r = await call(`${API}?action=daily`, tok, {}); const j = await r.json(); if (r.ok) toast(`${t('dlGot')} ${j.reward.amount}x ${cap(j.reward.key)} Key`); await load(); } catch { toast(t('noConnection')); } setBusy(false); };
  const left = () => { const b = new Date(new Date().toLocaleString('en-US', { timeZone: 'Europe/Berlin' })); const m = Math.max(0, Math.round((new Date(b.getFullYear(), b.getMonth(), b.getDate() + 1) - b) / 60000)); return `${Math.floor(m / 60)}h ${String(m % 60).padStart(2, '0')}m`; };
  return (
    <section class="pane daily"><h2>{t('dlTitle')}</h2><p>{t('dlStreak', { n: d.streak })}</p>
      <ol>{d.rewards.map((r, i) => { const done = d.claimedToday ? i <= d.nextIndex : i < d.nextIndex; const next = !d.claimedToday && i === d.nextIndex; return <li class={`${done ? 'done' : ''}${next ? ' next' : ''} k-${r.key}`}><span>{t('dlDay')} {i + 1}</span><b>{r.amount}x</b><i>{cap(r.key)}</i></li>; })}</ol>
      {d.claimedToday ? <p class="note">{t('dlCome')} {left()}</p> : <button class="btn fire" disabled={busy} onClick={claim}>{t('dlClaim')}</button>}
      <p class="note">{t('dlDeliver')}</p>
    </section>
  );
}

function Profile() {
  const [tok, setTok] = useState(() => store.get(KEY)); const [me, setMe] = useState(null);
  useEffect(() => { if (!tok) return; call(`${API}?action=me`, tok).then(async (r) => { if (r.status === 401) { store.del(KEY); setTok(null); } else if (r.ok) setMe(await r.json()); }).catch(() => {}); }, [tok]);
  if (!tok) return <Login title={t('profileTitle')} text={t('profileIntro')} onToken={setTok} />;
  if (!me) return <p class="wait">{t('stLoad')}</p>;
  const s = me.stats || {}; const h = (s.playtime || 0) / 72000; const km = (s.walkCm || 0) / 1e5; const own = String(s.rank || '').toLowerCase(); const rank = [...RANKS, ...EXTRAS].find((r) => r.name.toLowerCase() === (GROUP[own] || own));
  const f = (n) => nf.format(Math.round(n || 0));
  const rows = [['stPlaytime', `${h >= 10 ? f(h) : h.toFixed(1)} h`], ['stKills', f(s.playerKills)], ['stDeaths', f(s.deaths)], ['K/D', s.deaths ? (s.playerKills / s.deaths).toFixed(2) : String(s.playerKills || 0)], ['stMobKills', f(s.mobKills)], ['stDistance', `${f(km)} km`], ['stJumps', f(s.jumps)], ['stJoins', f(s.joins)], ...(s.balance != null ? [['stBalance', `$${new Intl.NumberFormat('en-US').format(Math.round(s.balance))}`]] : [])];
  const badges = [['first', s.joins || 0, 1], ['regular', h, 10], ['veteran', h, 50], ['legend', h, 200], ['fighter', s.playerKills || 0, 10], ['hunter', s.mobKills || 0, 500], ['walker', km, 100], ['jumper', s.jumps || 0, 10000], ['survivor', s.deaths === 0 ? h : 0, 5]];
  const out = () => { call(`${API}?action=logout`, tok, {}).catch(() => {}); store.del(KEY); setTok(null); setMe(null); toast(t('loggedOut')); };
  return (
    <>
      <div class="me"><img src={`https://mc-heads.net/body/${me.uuid}/300`} alt="" width="125" height="300" /><div><h1>{me.name}</h1><p class="lead" style={rank ? `color:${rank.color}` : ''}>{rank ? rank.name : s.rank && s.rank.toLowerCase() !== 'default' ? cap(s.rank) : t('rankPlayer')}</p><p>{t('memberSince')} {s.firstPlayed ? new Date(s.firstPlayed).toLocaleDateString(lang === 'de' ? 'de-DE' : 'en-GB', { day: 'numeric', month: 'long', year: 'numeric' }) : '–'}</p><div class="row"><a class="btn line" href={href(lang, '/tickets')}>{t('tkCard')}</a><button class="textbtn" onClick={out}>{t('logout')}</button></div></div></div>
      <Daily tok={tok} />
      <section class="nums"><h2>{t('statsTitle')}</h2><dl>{rows.map(([k, v]) => <div><dt>{k === 'K/D' ? k : t(k)}</dt><dd>{v}</dd></div>)}</dl></section>
      <section class="badges"><h2>{t('badges')}</h2><ul>{badges.map(([k, a, b]) => <li class={a >= b ? 'done' : ''}><b>{t(`bd_${k}`)}</b><span>{f(Math.min(a, b))} / {f(b)}</span><i style={`--v:${Math.min(1, a / b)}`} /></li>)}</ul></section>
    </>
  );
}

const CATS = ['support', 'bug', 'report', 'purchase', 'appeal', 'other'];
const when = (ms) => new Date(ms).toLocaleString(lang === 'de' ? 'de-DE' : 'en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
function Chat({ id, tok, back }) {
  const [d, setD] = useState(null); const [bad, setBad] = useState(false); const [text, setText] = useState(''); const [busy, setBusy] = useState(false); const end = useRef(null);
  const load = useCallback(async () => { try { const r = await call(`${API}?action=ticket&id=${encodeURIComponent(id)}`, tok); if (r.ok) { setD(await r.json()); setBad(false); } else setBad(true); } catch { setBad(true); } }, [id, tok]);
  useEffect(() => { load(); const i = setInterval(load, 6000); return () => clearInterval(i); }, [load]);
  useEffect(() => { scrollTo(0, 0); }, []); const count = d ? d.messages.length : 0; useEffect(() => { const l = end.current; if (l) l.scrollTop = l.scrollHeight; }, [count]);
  const send = async (e) => { e?.preventDefault(); const m = text.trim(); if (!m || busy) return; setBusy(true); try { const r = await call(`${API}?action=reply`, tok, { id, text: m }); if (r.ok) setText(''); else toast(t(r.status === 409 ? 'tkClosed' : 'tkReplyError')); await load(); } catch { toast(t('noConnection')); } setBusy(false); };
  const close = async () => { if (!confirm(t('tkCloseConfirm'))) return; await call(`${API}?action=close`, tok, { id }).catch(() => {}); load(); };
  const B = <button class="textbtn" onClick={back}><Ico n="left" s={16} />{t('tkMine')}</button>;
  if (!d) return <>{B}<p class="wait">{bad ? t('tkNoChat') : t('stLoad')}</p></>;
  const tk = d.ticket; const all = [{ id: 'first', from: 'player', text: `${tk.subject}\n\n${tk.message}`, at: tk.createdAt }, ...d.messages];
  return (
    <>{B}<div class="chat pane"><header><h1>{tk.subject}</h1><p>#{tk.id}, {t(`tkCat_${tk.category}`)}, {d.closed ? t('tkStatusClosed') : t('tkStatusOpen')}</p></header>
      <ul ref={end}>{all.map((m) => <li key={m.id} class={m.from === 'player' ? 'mine' : ''}><b>{m.from === 'player' ? t('tkYou') : `${m.name} (${t('tkStaff')})`}</b>{m.text ? <p>{m.text}</p> : null}{(m.files || []).map((f) => <a href={f.url} target="_blank" rel="noopener">{f.image ? <img src={f.url} alt={f.name || ''} loading="lazy" /> : f.name}</a>)}<time>{when(m.at)}</time></li>)}{d.chat && !d.messages.length && !d.closed ? <li class="note">{t('tkChatEmpty')}</li> : null}</ul>
      {d.closed ? <p class="note">{t('tkClosed')}</p> : d.chat ? <form onSubmit={send}><textarea rows="2" maxLength={1500} value={text} aria-label={t('tkChatHint')} placeholder={t('tkChatHint')} onInput={(e) => setText(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) send(e); }} /><button class="btn fire" disabled={!text.trim() || busy}>{t('tkChatSend')}</button></form> : <p class="note">{t('tkNoChat')}</p>}
      {!d.closed && d.chat ? <button class="textbtn" onClick={close}>{t('tkClose')}</button> : null}</div></>
  );
}
function Tickets() {
  const [tok, setTok] = useState(() => store.get(KEY)); const [mine, setMine] = useState([]); const [open, setOpen] = useState(null); const [f, setF] = useState({ category: 'support', subject: '', message: '', target: '', discord: store.get('csmp-discord') || '' }); const [err, setErr] = useState(''); const [busy, setBusy] = useState(false); const [sent, setSent] = useState(null);
  const load = useCallback(() => { if (tok) call(`${API}?action=tickets`, tok).then(async (r) => { if (r.ok) setMine((await r.json()).tickets || []); else if (r.status === 401) { store.del(KEY); setTok(null); } }).catch(() => {}); }, [tok]);
  useEffect(load, [load]);
  if (!tok) return <Login title={t('tkTitle')} text={t('tkIntro')} onToken={setTok} />;
  if (open) return <Chat id={open} tok={tok} back={() => { setOpen(null); load(); }} />;
  const set = (k) => (e) => { setF({ ...f, [k]: e.target.value }); setErr(''); };
  const send = async (e) => {
    e.preventDefault(); if (f.subject.trim().length < 3) return setErr(t('tkSubjectShort')); if (f.message.trim().length < 10) return setErr(t('tkMessageShort')); setBusy(true);
    try { const r = await call(`${API}?action=ticket`, tok, { ...f, target: f.category === 'report' ? f.target : '' }); const d = await r.json(); if (!r.ok) setErr(t(r.status === 429 ? 'tkLimit' : r.status === 401 ? 'tkLoginFirst' : 'tkError')); else { if (f.discord) store.set('csmp-discord', f.discord); setSent(d); setF({ ...f, subject: '', message: '', target: '' }); load(); } } catch { setErr(t('noConnection')); }
    setBusy(false);
  };
  return (
    <div class="tix"><div><h1>{t('tkTitle')}</h1><p class="lead">{t('tkIntro')}</p>
      {sent ? <div class="pane"><h2>{t('tkSent')}</h2><p>#{sent.id}. {sent.chat ? t('tkSentChat') : sent.delivered ? t('tkSentText') : t('tkSentQueued')}</p><div class="row">{sent.chat ? <button class="btn fire" onClick={() => { setOpen(sent.id); setSent(null); }}>{t('tkOpenChat')}</button> : null}<button class="textbtn" onClick={() => setSent(null)}>{t('tkAnother')}</button></div></div>
        : <form class="pane" onSubmit={send} noValidate>
          <fieldset><legend>{t('tkCategory')}</legend><div class="chips">{CATS.map((c) => <label><input type="radio" name="c" value={c} checked={f.category === c} onChange={set('category')} /><span>{t(`tkCat_${c}`)}</span></label>)}</div></fieldset>
          {f.category === 'report' ? <label>{t('tkTarget')}<input value={f.target} onInput={set('target')} maxLength={32} autocomplete="off" /></label> : null}
          <label>{t('tkSubject')}<input value={f.subject} onInput={set('subject')} maxLength={80} placeholder={t('tkSubjectPh')} /></label>
          <label>{t('tkMessage')}<textarea rows="6" value={f.message} onInput={set('message')} maxLength={1500} placeholder={t('tkMessagePh')} /></label>
          <label>{t('tkDiscord')}<input value={f.discord} onInput={set('discord')} maxLength={40} placeholder={t('tkDiscordPh')} autocomplete="off" /></label>
          {err ? <p class="err" role="alert">{err}</p> : null}<button class="btn fire big" disabled={busy}>{t('tkSend')}</button><p class="note">{t('tkHint')}</p>
        </form>}</div>
      {mine.length ? <aside><h2>{t('tkMine')}</h2><ul>{mine.map((x) => <li><button onClick={() => setOpen(x.id)}><b>{x.subject}</b><span>{t(`tkCat_${x.category}`)}, {when(x.createdAt)}</span></button></li>)}</ul></aside> : null}</div>
  );
}

// ---- statistics
const CLICK = { copy_ip: ['IP copied', 'IP kopiert'], copy_cmd: ['Command copied', 'Befehl kopiert'], join_guide: ['How to join', 'So joinst du'], discord: ['Discord', 'Discord'], tiktok: ['TikTok', 'TikTok'], youtube: ['YouTube', 'YouTube'], penguhost: ['PenguHost', 'PenguHost'], login: ['Log in', 'Einloggen'], ticket: ['Open a ticket', 'Ticket öffnen'], compare: ['Compare ranks', 'Ränge vergleichen'], play_effect: ['Kill effect chosen', 'Kill-Effekt ausgewählt'], relic: ['Relic chosen', 'Relikt ausgewählt'], lang: ['Language', 'Sprache'], nav: ['Menu links', 'Menü-Links'], share: ['Share calculator', 'Aktien-Rechner'], sale: ['Sale banner', 'Aktions-Banner'] };
const PAGE = { '/': ['Home', 'Start'], '/join': ['How to join', 'So joinst du'], '/store': ['Store', 'Shop'], '/community': ['Community', 'Community'], '/profile': ['Profile', 'Profil'], '/tickets': ['Tickets', 'Tickets'], '/terms': ['Terms', 'Nutzungsbedingungen'], '/privacy': ['Privacy', 'Datenschutz'], '/404': ['Not found', 'Nicht gefunden'] };
const L = (m, k) => (m[k] ? m[k][lang === 'de' ? 1 : 0] : k.startsWith('buy_') ? `${lang === 'de' ? 'Kaufen' : 'Buy'}: ${cap(k.slice(4).replace(/_/g, ' ').trim())}` : k);
function Bars({ title, rows }) {
  const top = rows.filter((r) => r[1]).sort((a, b) => b[1] - a[1]).slice(0, 10); const max = top[0]?.[1] || 1;
  return <section class="bars"><h2>{title}</h2>{top.length ? <ul>{top.map(([k, v]) => <li style={`--v:${v / max}`}><span>{k}</span><b>{nf.format(v)}</b></li>)}</ul> : <p class="note">{t('stNone')}</p>}</section>;
}
function Days({ days }) {
  const [at, setAt] = useState(null); const slim = innerWidth < 640; const W = slim ? 400 : 960, H = slim ? 220 : 260, max = Math.max(4, ...days.map((d) => d.visitors)); const step = W / days.length; const bw = Math.min(46, step * .72); const nice = [1, 2, 5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000].find((x) => max / x <= 4) || 1e4; const Mx = Math.ceil(max / nice) * nice; const y = (v) => H - (v / Mx) * H;
  const d = (s, o) => new Date(`${s}T12:00:00Z`).toLocaleDateString(lang === 'de' ? 'de-DE' : 'en-GB', o); const c = at == null ? null : days[at];
  return (
    <section class="perday"><h2>{t('stPerDay')}</h2><p class="read" aria-live="polite">{c ? <><b>{d(c.day, { weekday: 'long', day: 'numeric', month: 'long' })}</b> {nf.format(c.visitors)} {t('stVisitors')}, {nf.format(c.views)} {t('stViews')}, {nf.format(c.copies)}x {t('stCopies')}</> : ' '}</p>
      <svg viewBox={`-44 -10 ${W + 48} ${H + 40}`} role="img" aria-label={t('stPerDay')} onPointerLeave={() => setAt(null)}>
        {Array.from({ length: Math.round(Mx / nice) + 1 }, (_, i) => <g><line x1="0" x2={W} y1={y(i * nice)} y2={y(i * nice)} class="grid" /><text x="-8" y={y(i * nice) + 4} text-anchor="end">{nf.format(i * nice)}</text></g>)}
        {days.map((x, i) => <g onPointerEnter={() => setAt(i)} onPointerDown={() => setAt(i)}><rect x={i * step} y="0" width={step} height={H} fill="transparent" /><rect class={`bar${at === i ? ' on' : ''}`} x={i * step + (step - bw) / 2} width={bw} y={y(x.visitors)} height={H - y(x.visitors)} />{i % Math.ceil(days.length / (slim ? 5 : 8)) === 0 || i === days.length - 1 && days.length <= (slim ? 5 : 8) ? <text x={i * step + step / 2} y={H + 22} text-anchor="middle">{d(x.day, { day: 'numeric', month: 'numeric' })}</text> : null}</g>)}
      </svg></section>
  );
}
/** Owners enter the sales of the Discord tickets here, the goal on the website shows the sum. */
function Sales({ tok }) {
  const [g, setG] = useState(null); const [amount, setAmount] = useState(''); const [goal, setGoal] = useState(''); const [busy, setBusy] = useState(false);
  const go = (body) => { setBusy(true); return call('/api/goal', tok, body).then(async (r) => { if (!r.ok) { toast(t('noConnection')); return; } const d = await r.json(); setG(d); setGoal(String(d.goal)); setAmount(''); }).catch(() => toast(t('noConnection'))).finally(() => setBusy(false)); };
  useEffect(() => { go({}); }, []);
  if (!g) return null;
  return (
    <section class="saleform"><h2>{t('goEnter')}</h2><p class="lead">{t('goalOf', { a: nf.format(g.sum), n: nf.format(g.goal) })}, {t('goSales', { n: g.sales })}</p><p>{t('goHelp')}</p>
      <form onSubmit={(e) => { e.preventDefault(); if (amount.trim()) go({ add: amount }); }}><label>{t('goAmount')}<input inputMode="decimal" autoComplete="off" value={amount} onInput={(e) => setAmount(e.currentTarget.value)} placeholder="9.79" /></label><button class="btn fire" disabled={busy}>{t('goAdd')}</button></form>
      <form onSubmit={(e) => { e.preventDefault(); if (goal.trim()) go({ goal }); }}><label>{t('goTarget')}<input inputMode="decimal" autoComplete="off" value={goal} onInput={(e) => setGoal(e.currentTarget.value)} /></label><button class="btn line" disabled={busy}>{t('goSet')}</button></form>
      {g.last ? <button class="textbtn" disabled={busy} onClick={() => go({ undo: true })}>{t('goUndo', { n: nf.format(g.last) })}</button> : null}
    </section>
  );
}
function Stats() {
  const [tok, setTok] = useState(() => store.get(KEY)); const [n, setN] = useState(7); const [d, setD] = useState(null); const [err, setErr] = useState('');
  useEffect(() => { if (!tok) return undefined; const go = () => call(`/api/stats?days=${n}`, tok).then(async (r) => { if (r.status === 401) { store.del(KEY); setTok(null); } else if (r.status === 403) setErr(t('stOwner')); else if (r.ok) { setErr(''); setD(await r.json()); } else setErr(t('noConnection')); }).catch(() => setErr(t('noConnection'))); go(); const i = setInterval(go, 30000); return () => clearInterval(i); }, [tok, n]);
  if (!tok) return <Login title={t('statsH')} text={t('stLogin')} onToken={setTok} />;
  if (err) return <div class="center"><h1>{t('statsH')}</h1><p class="lead">{err}</p><button class="btn line" onClick={() => { store.del(KEY); setErr(''); setTok(null); }}>{t('logout')}</button></div>;
  if (!d) return <p class="wait">{t('stLoad')}</p>;
  const T = d.total; const pick = (p) => Object.entries(T).filter(([k]) => k.startsWith(p)).map(([k, v]) => [k.slice(p.length), v]); const country = (c) => { try { return new Intl.DisplayNames([lang], { type: 'region' }).of(c); } catch { return c; } };
  const sec = T.s ? Math.round((T.sec || 0) / T.s) : 0; const copies = T['c:copy_ip'] || 0;
  const big = [[t('stVisitors'), nf.format(d.visitors)], [t('stViews'), nf.format(T.v || 0)], [t('stClicks'), nf.format(T.c || 0)], [t('stCopies'), nf.format(copies)], [t('stTime'), sec >= 60 ? `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')} min` : `${sec} s`]];
  const hours = Array.from({ length: 24 }, (_, h) => T[`h:${String(h).padStart(2, '0')}`] || 0); const hm = Math.max(1, ...hours); const dev = (T['d:m'] || 0) + (T['d:d'] || 0);
  return (
    <div class="stats">
      <header><div><h1>{t('statsH')}</h1><p>{t('statsP')}</p></div><div class="tabs" role="group">{[7, 30, 90].map((x) => <button aria-pressed={n === x ? 'true' : 'false'} onClick={() => setN(x)}>{t('stDays', { n: x })}</button>)}</div></header>
      <dl class="bignums"><div class="now"><dt>{t('stLive')}</dt><dd>{nf.format(d.live)}</dd></div>{big.map(([k, v]) => <div><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
      {d.visitors ? <p class="lead">{t('stRate', { n: Math.min(100, Math.round((copies / d.visitors) * 100)) })}</p> : null}
      <Sales tok={tok} />
      <Days days={d.days} />
      <div class="split"><Bars title={t('stWhat')} rows={pick('c:').map(([k, v]) => [L(CLICK, k), v])} /><Bars title={t('stPages')} rows={pick('p:').map(([k, v]) => [L(PAGE, k), v])} /><Bars title={t('stFrom')} rows={pick('r:').map(([k, v]) => [k === 'direct' ? t('stDirect') : k, v])} /><Bars title={t('stCountry')} rows={pick('co:').map(([k, v]) => [country(k), v])} />
        <section class="hours"><h2>{t('stHour')}</h2><div>{hours.map((v, h) => <i style={`--v:${v / hm}`} title={`${h}:00  ${nf.format(v)}`} />)}</div><p><span>0</span><span>6</span><span>12</span><span>18</span><span>24</span></p></section>
        <Bars title={t('stDevice')} rows={dev ? [[t('stPhone'), T['d:m'] || 0], [t('stPc'), T['d:d'] || 0]] : []} /></div>
    </div>
  );
}

export function mount(el, app, l, say) { lang = l; t = make(l); toast = say; nf = new Intl.NumberFormat(l === 'de' ? 'de-DE' : 'en-US'); const A = { profile: Profile, tickets: Tickets, stats: Stats }[app]; el.replaceChildren(); render(<A />, el); }
