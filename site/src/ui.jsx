import { DISCORD, IP, PENGU, TIKTOK, YOUTUBE } from './data.js';
import { SALE } from './const.js';

export const href = (lang, p) => (lang === 'de' ? `/de${p === '/' ? '' : p}` || '/de' : p);
export const Pic = ({ name, alt = '', cls = '', m = true, eager, w = 2200, h = 1238 }) => (
  <picture class={cls}>
    {m ? <source media="(max-aspect-ratio: 4/5)" srcset={`/img/${name}-m.avif`} type="image/avif" /> : null}
    {m ? <source media="(max-aspect-ratio: 4/5)" srcset={`/img/${name}-m.webp`} type="image/webp" /> : null}
    <source srcset={`/img/${name}-1400.avif 1400w, /img/${name}.avif 2200w`} sizes="100vw" type="image/avif" />
    <img src={`/img/${name}-1400.webp`} srcset={`/img/${name}-1400.webp 1400w, /img/${name}.webp 2200w`} sizes="100vw" alt={alt} width={w} height={h} decoding="async" loading={eager ? 'eager' : 'lazy'} fetchpriority={eager ? 'high' : undefined} />
  </picture>
);
const P = { copy: 'M8 8V4h12v12h-4v4H4V8h4Zm2 0h6v6h2V6h-8v2Zm-4 2v8h8v-8H6Z', check: 'M9.5 17.4 4 11.9l1.9-1.9 3.6 3.6L18.1 5 20 6.9 9.5 17.4Z', menu: 'M4 6h16v2.5H4V6Zm0 4.8h16v2.4H4v-2.4Zm0 4.7h16V18H4v-2.5Z', x: 'm12 10.2 5-5 1.8 1.8-5 5 5 5-1.8 1.8-5-5-5 5L5.200 17l5-5-5-5L7 5.200l5 5Z', left: 'M15.500 4.500 8 12l7.500 7.500 1.900-1.900L11.800 12l5.600-5.600-1.900-1.900Z', right: 'M8.500 4.500 16 12l-7.500 7.500-1.900-1.900L12.200 12 6.600 6.400l1.900-1.900Z', user: 'M8 4h8v8H8V4Zm-4 10h16v6H4v-6Z',
  discord: 'M19.300 5.300A17 17 0 0 0 15.100 4l-.5 1.100a15 15 0 0 0-5.200 0L8.900 4a17 17 0 0 0-4.200 1.300C2 9.300 1.300 13.200 1.700 17.100A17 17 0 0 0 6.900 19.700l1.100-1.800-1.700-.8.4-.3a12 12 0 0 0 10.600 0l.4.3-1.700.8 1.100 1.800a17 17 0 0 0 5.200-2.600c.5-4.500-.8-8.400-3-11.800ZM8.700 14.700c-1 0-1.900-1-1.900-2.100s.8-2.100 1.900-2.100 1.900 1 1.900 2.100-.8 2.100-1.900 2.100Zm6.600 0c-1 0-1.900-1-1.900-2.100s.8-2.100 1.900-2.100 1.900 1 1.900 2.100-.8 2.100-1.900 2.100Z' };
export const Ico = ({ n, s = 20 }) => <svg class="ico" width={s} height={s} viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d={P[n]} /></svg>;

export const CopyIp = ({ t, big, small }) => (
  <button type="button" class={`btn fire${big ? ' big' : ''}${small ? ' small' : ''}`} data-copy={IP} data-done={small ? t('copiedShort') : t('copied')} data-track="copy_ip">
    <span class="swap"><span class="a"><Ico n="copy" />{small ? t('copyIpBtn') : t('copy')}</span><span class="b" aria-hidden="true"><Ico n="check" /><span class="dn">{t('copiedShort')}</span></span></span>
  </button>
);
export const Cmd = ({ c, t }) => <button type="button" class="cmd" data-copy={c} data-toast={t('dayCopy')} data-track="copy_cmd">{c}</button>;
export const Live = ({ t }) => <p class="live" data-live data-one={t('playing1')} data-many={t('playing')} data-off={t('offline')} data-maint={t('maint')}><i /><span>{t('free')}</span><span class="faces" data-faces /></p>;

const NAV = [['navDungeons', '/#dungeons'], ['navRelics', '/#relics'], ['navDuels', '/#duels'], ['navStore', '/store'], ['navCommunity', '/community'], ['navJoin', '/join']];
const link = (lang, p) => (p.startsWith('/#') ? `${href(lang, '/')}${p.slice(1)}` : href(lang, p));

export function Header({ lang, t, path, over }) {
  const other = lang === 'de' ? 'en' : 'de';
  const items = NAV.map(([k, p]) => <a href={link(lang, p)} aria-current={p === path ? 'page' : undefined} data-track="nav">{t(k)}</a>);
  const swap = <a class="lang" href={href(other, ['/404', '/terms', '/privacy', '/impressum'].includes(path) ? '/' : path)} hreflang={other} data-lang={other} data-track="lang" lang={other}>{other === 'de' ? 'Deutsch' : 'English'}</a>;
  return (
    <header class={`top${over ? ' over' : ''}`} data-top>
      <a class="logo" href={href(lang, '/')} aria-label="ChickenSMP"><img src="/img/logo.webp" alt="ChickenSMP" width="560" height="230" /></a>
      <nav class="links" aria-label={t('menu')}>{items}</nav>
      <div class="side">
        {swap}
        <a class="acc" href={href(lang, '/profile')} data-track="login" data-acc data-in={t('account')}><Ico n="user" s={18} /><span>{t('login')}</span></a>
        <CopyIp t={t} small />
        <button type="button" class="burger" data-menu aria-expanded="false" aria-controls="menu" aria-label={t('menu')}><Ico n="menu" s={26} /></button>
      </div>
      <dialog id="menu" class="sheet" aria-label={t('menu')}>
        <button type="button" class="burger" data-menu-close aria-label={t('close')}><Ico n="x" s={26} /></button>
        <nav>{items}</nav>
        <div class="sheet-foot"><a href={href(lang, '/profile')} data-track="login">{t('login')}</a>{swap}</div>
      </dialog>
    </header>
  );
}

export const SaleStrip = ({ lang, t }) => !SALE.on ? null : (
  <aside class="strip" data-sale>
    <p>{t('saleStrip')}</p>
    <a href={href(lang, '/store')} data-track="sale"><span class="long">{t('saleGo')}</span><span class="short">{t('saleShort')}</span></a>
  </aside>
);

export function Footer({ lang, t }) {
  const A = ({ to, k, ext, tr }) => <li><a href={ext ? to : link(lang, to)} {...(ext ? { target: '_blank', rel: 'noopener' } : {})} data-track={tr || 'nav'}>{k}</a></li>;
  return (
    <footer class="foot">
      <div class="wrap">
        <div class="foot-top">
          <img src="/img/logo.webp" alt="ChickenSMP" width="560" height="230" loading="lazy" />
          <div><h2>{t('fPlay')}</h2><ul><A to="/join" k={t('navJoin')} /><A to="/#dungeons" k={t('navDungeons')} /><A to="/#relics" k={t('navRelics')} /><A to="/#duels" k={t('navDuels')} /></ul></div>
          <div><h2>{t('fServer')}</h2><ul><A to="/store" k={t('navStore')} /><A to="/community" k={t('navCommunity')} /><A to="/tickets" k={t('tkGo')} tr="ticket" /><A to="/profile" k={t('account')} tr="login" /></ul></div>
          <div><h2>{t('fFollow')}</h2><ul><A ext to={DISCORD} k="Discord" tr="discord" /><A ext to={TIKTOK} k="TikTok" tr="tiktok" /><A ext to={YOUTUBE} k="YouTube" tr="youtube" /></ul></div>
        </div>
        <div class="foot-end">
          <p>{t('fNot')}</p>
          <p>{t('fHost')} <a href={PENGU} target="_blank" rel="noopener" data-track="penguhost">PenguHost</a>. {t('fCode')}.</p>
          <p>© 2025–2026 ChickenSMP. {t('fRights')} <a href="/terms">{t('terms')}</a> <a href="/privacy">{t('privacy')}</a> <a href="/impressum" data-imprint>{t('imprint')}</a></p>
        </div>
      </div>
    </footer>
  );
}
