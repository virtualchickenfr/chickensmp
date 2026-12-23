// Anonymous counters (api/stats): no cookies, nothing that identifies a visitor. Clicks are sent together when the page is left.
let clicks = []; let shown = document.visibilityState === 'visible' ? performance.now() : 0; let time = 0;
const page = (location.pathname.replace(/^\/de(?=\/|$)/, '').replace(/\/$/, '') || '/');
const base = { p: page, l: document.documentElement.lang, d: matchMedia('(max-width: 760px)').matches ? 'm' : 'd' };
const live = location.hostname.endsWith('chickensmp.net') && page !== '/stats';
const send = (o) => { if (!live) return; const b = JSON.stringify({ ...base, ...o }); if (!navigator.sendBeacon || !navigator.sendBeacon('/api/stats', b)) fetch('/api/stats', { method: 'POST', body: b, keepalive: true }).catch(() => {}); };
export const track = (name) => { clicks.push(name); if (clicks.length >= 20) flush(); };
function flush() { const t = Math.round((time + (shown ? performance.now() - shown : 0)) / 1000); if (!clicks.length && t < 2) return; send({ c: clicks, t }); clicks = []; time = 0; if (shown) shown = performance.now(); }
let first = false; try { first = !sessionStorage.getItem('csmp-v'); sessionStorage.setItem('csmp-v', '1'); } catch { first = !document.referrer.includes(location.host); }
let ref = ''; try { const h = document.referrer ? new URL(document.referrer).host : ''; ref = h === location.host ? '' : h; } catch { /* no referrer */ }
send({ v: 1, ...(first ? { n: 1, r: ref } : {}) });
document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'hidden') { if (shown) { time += performance.now() - shown; shown = 0; } flush(); } else shown = performance.now(); });
addEventListener('pagehide', flush);
