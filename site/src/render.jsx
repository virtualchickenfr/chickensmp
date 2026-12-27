import { renderToString } from 'preact-render-to-string';
import fs from 'node:fs';
import { BEDROCK_PORT, IP, KEYS, NEWS, RANKS, SALE, SITE, TIKTOK, YOUTUBE } from './data.js';
import { make } from './i18n.js';
import { Footer, Header, href, SaleStrip } from './ui.jsx';
import { Home } from './home.jsx';
import { Community, Join, Lost, Shell, Store } from './pages.jsx';

const VERIFY = 'DNRtOhqYqc6V0-c2CnfOMdaCOsFu6KpTIL8cL_SvFJc';
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
const M = {
  '/': { en: ['ChickenSMP – Minecraft survival server for Java and Bedrock, IP chickensmp.net', `Free Minecraft survival server for Java and Bedrock with three boss dungeons, 13 relic weapons, 1v1 duels, 51 kill effects and a player economy. Server IP: ${IP}`], de: ['ChickenSMP – Minecraft-Survival-Server für Java und Bedrock, IP chickensmp.net', `Kostenloser Minecraft-Survival-Server für Java und Bedrock mit drei Boss-Dungeons, 13 Relikt-Waffen, 1v1-Duellen, 51 Kill-Effekten und Spieler-Wirtschaft. Server-IP: ${IP}`] },
  '/join': { en: [`How to join ChickenSMP – server IP ${IP}`, `Join ChickenSMP in a minute. Java Edition: ${IP}. Bedrock Edition: ${IP}, port ${BEDROCK_PORT}. Minecraft 1.21 or newer.`], de: [`ChickenSMP joinen – Server-IP ${IP}`, `In einer Minute auf ChickenSMP. Java Edition: ${IP}. Bedrock Edition: ${IP}, Port ${BEDROCK_PORT}. Minecraft 1.21 oder neuer.`] },
  '/store': { en: ['ChickenSMP store – ranks, bundles, keys and shards', `Ranks ${RANKS.map((r) => r.name).join(', ')} bundles, crate keys and shards for the ChickenSMP Minecraft server. Pay once, keep it forever.`], de: ['ChickenSMP Shop – Ränge, Bundles, Keys und Shards', `Die Ränge ${RANKS.map((r) => r.name).join(', ')} dazu Bundles, Crate-Keys und Shards für den Minecraft-Server ChickenSMP. Einmal zahlen, für immer behalten.`] },
  '/community': { en: ['ChickenSMP community – leaderboard, rules, team and Discord', 'Leaderboard, rules, team and Discord of the ChickenSMP Minecraft server.'], de: ['ChickenSMP Community – Rangliste, Regeln, Team und Discord', 'Rangliste, Regeln, Team und Discord des Minecraft-Servers ChickenSMP.'] },
  '/profile': { en: ['Your profile – ChickenSMP', 'Log in with your Minecraft account to see your stats.'], de: ['Dein Profil – ChickenSMP', 'Log dich mit deinem Minecraft-Account ein und sieh deine Stats.'] },
  '/tickets': { en: ['Support ticket – ChickenSMP', 'Write to the ChickenSMP team.'], de: ['Support-Ticket – ChickenSMP', 'Schreib dem ChickenSMP-Team.'] },
  '/stats': { en: ['Website statistics – ChickenSMP', 'Only for the owners.'], de: ['Website-Statistik – ChickenSMP', 'Nur für die Owner.'] },
  '/404': { en: ['Page not found – ChickenSMP', ''], de: ['Seite nicht gefunden – ChickenSMP', ''] },
};
const PRIVATE = ['/profile', '/tickets', '/stats', '/404'];

function ld(path, lang, t) {
  const o = [];
  if (path === '/') {
    o.push({ '@context': 'https://schema.org', '@type': 'WebSite', name: 'ChickenSMP', alternateName: ['Chicken SMP', 'chickensmp.net'], url: `${SITE}/`, inLanguage: ['en', 'de'] });
    o.push({ '@context': 'https://schema.org', '@type': 'Organization', name: 'ChickenSMP', url: `${SITE}/`, logo: `${SITE}/icon-512.png`, sameAs: [TIKTOK, YOUTUBE] });
  }
  if (path === '/join') o.push({ '@context': 'https://schema.org', '@type': 'FAQPage', mainEntity: [1, 2, 3, 4].map((i) => ({ '@type': 'Question', name: t(`q${i}`), acceptedAnswer: { '@type': 'Answer', text: t(`a${i}`) } })) });
  return o.map((x) => `<script type="application/ld+json">${JSON.stringify(x).replace(/</g, '\\u003c')}</script>`).join('');
}

function doc({ path, lang, body, js, css, title, desc, extra = '', cls = '' }) {
  const u = (l) => `${SITE}${href(l, path)}`; const priv = PRIVATE.includes(path); const legal = ['/terms', '/privacy'].includes(path); const quiet = path === '/impressum';
  return `<!doctype html><html lang="${lang}" class="${cls}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>${esc(title)}</title>${desc ? `<meta name="description" content="${esc(desc)}">` : ''}${priv || quiet ? '<meta name="robots" content="noindex">' : `<link rel="canonical" href="${legal ? SITE + path : u(lang)}">`}
${priv || legal || quiet ? '' : `<link rel="alternate" hreflang="en" href="${u('en')}"><link rel="alternate" hreflang="de" href="${u('de')}"><link rel="alternate" hreflang="x-default" href="${u('en')}">`}
<meta name="google-site-verification" content="${VERIFY}"><meta name="theme-color" content="#060b18"><meta name="color-scheme" content="dark">
<meta property="og:type" content="website"><meta property="og:site_name" content="ChickenSMP"><meta property="og:title" content="${esc(title)}"><meta property="og:description" content="${esc(desc || '')}"><meta property="og:image" content="${SITE}/og.jpg"><meta property="og:image:width" content="1200"><meta property="og:image:height" content="630"><meta property="og:url" content="${u(lang)}"><meta property="og:locale" content="${lang === 'de' ? 'de_DE' : 'en_GB'}"><meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="/icon-192.png"><link rel="apple-touch-icon" href="/apple-touch-icon.png"><link rel="manifest" href="/manifest.json">
<link rel="preload" href="/fonts/hubot-x.woff2" as="font" type="font/woff2" crossorigin><link rel="preload" href="/fonts/mona.woff2" as="font" type="font/woff2" crossorigin>
<script>(function(d,n){d.classList.add('js');var u=${Date.parse(SALE.until)},f=${Date.parse(SALE.from)};if(${SALE.on}&&n>=f&&n<=u)d.classList.add('sale-on');try{var l=localStorage.getItem('csmp-lang');if('${path}'==='/'&&'${lang}'==='en'&&!location.hash&&(l==='de'||(!l&&/^de/i.test(navigator.language||''))))location.replace('/de'+location.search)}catch(e){}})(document.documentElement,Date.now())</script>
<link rel="stylesheet" href="${css}"><script type="module" src="${js}"></script>${extra}</head><body>${body}</body></html>`;
}

function md(s) {
  const inl = (x) => esc(x).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>').replace(/\[(.+?)\]\((.+?)\)/g, '<a href="$2">$1</a>'); const o = []; let li = false;
  for (const raw of s.split('\n')) {
    const l = raw.trimEnd();
    if (l.startsWith('- ')) { if (!li) { o.push('<ul>'); li = true; } o.push(`<li>${inl(l.slice(2))}</li>`); continue; }
    if (li) { o.push('</ul>'); li = false; }
    if (!l || l.startsWith('# ')) continue;
    o.push(l.startsWith('## ') ? `<h2>${inl(l.slice(3))}</h2>` : `<p>${inl(l)}</p>`);
  }
  if (li) o.push('</ul>');
  return o.join('\n');
}

export function pages({ js, css }) {
  const out = []; const C = { '/': Home, '/join': Join, '/store': Store, '/community': Community, '/404': Lost };
  for (const lang of ['en', 'de']) {
    const t = make(lang);
    for (const path of Object.keys(M)) {
      const [title, desc] = M[path][lang]; const App = C[path]; const over = !!App;
      const inner = renderToString(<><a class="skip" href="#main">{t('skip')}</a><SaleStrip lang={lang} t={t} /><Header lang={lang} t={t} path={path} over={over} /><main id="main">{App ? <App lang={lang} t={t} /> : <Shell app={path.slice(1)} t={t} />}</main><Footer lang={lang} t={t} /><div class="toast" role="status" aria-live="polite" data-toastbox /></>);
      const file = path === '/404' ? (lang === 'en' ? '404.html' : null) : `${lang === 'de' ? 'de/' : ''}${path === '/' ? '' : `${path.slice(1)}/`}index.html`;
      if (file) out.push({ file, html: doc({ path, lang, body: inner, js, css, title, desc, extra: ld(path, lang, t), cls: over ? '' : 'plainpage' }) });
    }
  }
  const t = make('en');
  for (const [slug, title] of [['terms', 'Terms of Service'], ['privacy', 'Privacy Policy']]) {
    const text = md(fs.readFileSync(new URL(`../scripts/legal/${slug}.md`, import.meta.url), 'utf8'));
    const body = renderToString(<><SaleStrip lang="en" t={t} /><Header lang="en" t={t} path={`/${slug}`} /><main id="main" class="legal wrap"><h1>{title}</h1><p class="note">Last updated: 23 December 2026</p><div dangerouslySetInnerHTML={{ __html: text }} /></main><Footer lang="en" t={t} /></>);
    out.push({ file: `${slug}/index.html`, html: doc({ path: `/${slug}`, lang: 'en', body, js, css, title: `${title} – ChickenSMP`, desc: `${title} of the ChickenSMP Minecraft server.`, cls: 'plainpage' }) });
  }
  // name and address are not in this (public) repo: backend/build.mjs fills them in from the Vercel environment, without them page and links are dropped
  const d = make('de'); const text = md(fs.readFileSync(new URL('../scripts/legal/impressum.md', import.meta.url), 'utf8').replaceAll('  \n', '%BR%')).replaceAll('%BR%', '<br>');
  const body = renderToString(<><SaleStrip lang="de" t={d} /><Header lang="de" t={d} path="/impressum" /><main id="main" class="legal wrap"><h1>Impressum</h1><div dangerouslySetInnerHTML={{ __html: text }} /></main><Footer lang="de" t={d} /></>);
  out.push({ file: 'impressum/index.html', html: doc({ path: '/impressum', lang: 'de', body, js, css, title: 'Impressum – ChickenSMP', desc: '', cls: 'plainpage' }) });
  return out;
}

export function extra() {
  const day = NEWS[0].date; const urls = ['/', '/join', '/store', '/community'];
  return {
    'robots.txt': `User-agent: *\nAllow: /\nDisallow: /api/\n\nSitemap: ${SITE}/sitemap.xml\n`,
    'sitemap.xml': `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">\n${urls.flatMap((p) => ['en', 'de'].map((l) => `<url><loc>${SITE}${href(l, p)}</loc><lastmod>${day}</lastmod><xhtml:link rel="alternate" hreflang="en" href="${SITE}${href('en', p)}"/><xhtml:link rel="alternate" hreflang="de" href="${SITE}${href('de', p)}"/></url>`)).join('\n')}\n</urlset>\n`,
    'google2eeacf3c4ce10a95.html': 'google-site-verification: google2eeacf3c4ce10a95.html\n',
    'manifest.json': JSON.stringify({ name: 'ChickenSMP', short_name: 'ChickenSMP', start_url: '/', scope: '/', display: 'standalone', background_color: '#060b18', theme_color: '#060b18', icons: [{ src: '/icon-192.png', sizes: '192x192', type: 'image/png' }, { src: '/icon-512.png', sizes: '512x512', type: 'image/png', purpose: 'any maskable' }] }),
    '.nojekyll': '',
  };
}
void KEYS;
