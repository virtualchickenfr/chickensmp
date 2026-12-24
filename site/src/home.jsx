import { BOSSES, DAYS, DISCORD, EFFECTS, GOAL, NEWS, RANKS, RELICS, salePrice } from './data.js';
import { Cmd, CopyIp, href, Ico, Live, Pic } from './ui.jsx';

/** New in the store during the sale: these prices were never higher, so nothing is crossed out (that would be misleading). */
export const LaunchPrice = ({ t, p }) => <span class="price launch"><b data-sale>{salePrice(p)}</b><b data-nosale>{p}</b><small data-sale>{t('launch', { p })}</small></span>;
/** Monthly goal: every block is one euro. Amounts come from /api/goal, without it only the goal is shown. */
export const Goal = ({ t }) => (
  <div class="goal" data-goal={GOAL} data-of={t('goalOf')} data-zero={t('goalZero')} data-more={t('goalMore')} data-full={t('goalFull')}>
    <div><h3>{t('goalH', { n: GOAL })}</h3><p>{t('goalP')}</p></div>
    <div class="goalbar" role="img" aria-label={t('goalH', { n: GOAL })}><i /></div>
    <p class="goaltxt" aria-live="polite"><b /><span /></p>
  </div>
);
export const Price = ({ p }) => <span class="price"><s data-sale>{p}</s> <b data-sale>{salePrice(p)}</b><b data-nosale>{p}</b></span>;
const Relic = ({ id, s = 96 }) => <img src={`/img/relics/${id}.webp`} alt="" width={s} height={s} loading="lazy" />;

function Hero({ lang, t }) {
  return (
    <section class="hero" data-hero>
      <div class="hero-art" aria-hidden="true">
        <Pic name="hero-bg" eager cls="l0" />
        <canvas data-fall="snow" />
        <Pic name="hero-fg" eager cls="l1 plain" />
        <Pic name="hero-xfg" eager cls="l1 xmas" />
      </div>
      <div class="hero-in wrap">
        <h1>{t('heroH')[0]}<br />{t('heroH')[1]}</h1>
        <p class="lead">{t('heroP')}</p>
        <div class="row"><CopyIp t={t} big /><a class="quiet" href={href(lang, '/join')} data-track="join_guide">{t('howJoin')}</a></div>
        <Live t={t} />
      </div>
    </section>
  );
}

const Say = ({ to, id, w, h, text }) => { const [a, ...b] = text.split(' '); return <a href={to}><span class="nw"><img src={`/img/relics/${id}-t.webp`} alt="" width={w} height={h} loading="lazy" />{a}</span>{b.length ? ` ${b.join(' ')}` : ''}</a>; };
const Statement = ({ t }) => (
  <section class="say snow">
    <p class="wrap">{t('stA')}<Say to="#dungeons" id="emberreaper" w={155} h={220} text={t('stB')} />{t('stC')}<Say to="#duels" id="riftblade" w={129} h={220} text={t('stD')} />{t('stE')}<Say to="#share" id="trinity" w={155} h={220} text={t('stF')} />{t('stG')}</p>
  </section>
);

function Bosses({ lang, t }) {
  return (
    <section class="giants" id="dungeons" data-stage aria-label={t('bossH')}>
      <div class="stage" aria-hidden="true">
        {BOSSES.map((b, i) => <Pic name={b.art === 'frost' ? 'frost' : b.art} cls={`art a${i}`} />)}
        <canvas data-fall="stage" />
      </div>
      {BOSSES.map((b, i) => (
        <article class={`giant ${b.id}`} data-panel={i}>
          <div class="wrap"><div class="giant-in">
            {i === 0 ? <p class="chap">{t('bossH')}</p> : null}
            <h2>{b.name}</h2>
            <p class="place">{b.place}</p>
            <p class="txt">{b[lang]}</p>
            <ul class="atk">{b.attacks[lang].map((a) => <li>{a}</li>)}</ul>
            <div class="drops"><span>{t('bossDrops')}</span>{RELICS.filter((r) => r.from === b.id).map((r) => <a href="#relics" data-relic-go={r.id} title={r.name} aria-label={r.name}><Relic id={r.id} s={64} /></a>)}</div>
            {i === 2 ? <p class="meta">{t('bossMeta')} <Cmd c="/dungeon" t={t} /></p> : null}
          </div></div>
        </article>
      ))}
    </section>
  );
}

function Relics({ lang, t }) {
  const r = RELICS[4];
  return (
    <section class="relics snow" id="relics" data-relics data-lang={lang}>
      <div class="wrap">
        <div class="sec"><h2>{t('relH')}</h2><p>{t('relP')}</p></div>
        <div class="vault">
          <div class="turn" data-turn><img src={`/img/relics/${r.id}.webp`} alt={r.name} width="640" height="640" loading="lazy" data-r="img" /><canvas aria-hidden="true" /></div>
          <div class="card" aria-live="polite">
            <p class={`rar ${r.rarity}`} data-r="rar">{t(r.rarity)}</p>
            <h3 data-r="name">{r.name}</h3>
            <p data-r="txt">{r[lang]}</p>
            <dl><div><dt>{t('relFrom')}</dt><dd data-r="from">{BOSSES.find((b) => b.id === r.from).name}</dd></div><div><dt>{t('relCd')}</dt><dd data-r="cd">{t('relSec', { n: r.cd })}</dd></div></dl>
            <div class="step"><button type="button" data-step="-1" aria-label={t('relPrev')}><Ico n="left" s={24} /></button><button type="button" data-step="1" aria-label={t('relNext')}><Ico n="right" s={24} /></button><span class="hint">{t('relDrag')}</span></div>
          </div>
        </div>
        <ul class="pick">{RELICS.map((x) => <li><button type="button" data-relic={x.id} aria-pressed={x.id === r.id ? 'true' : 'false'} aria-label={x.name} title={x.name}><Relic id={x.id} s={112} /></button></li>)}</ul>
      </div>
    </section>
  );
}

const Duels = ({ t }) => (
  <section class="duel" id="duels">
    <Pic name="duel" alt={t('duelAlt')} cls="art" />
    <canvas data-fall="snow" aria-hidden="true" />
    <div class="wrap"><div class="duel-in">
      <h2>{t('duelH')[0]}<br />{t('duelH')[1]}</h2>
      <p>{t('duelP')}</p>
      <p class="meta"><Cmd c="/duel" t={t} /></p>
      <p class="arenas"><b>{t('duelArenas')}</b> {t('arenas').join(', ')}</p>
    </div></div>
  </section>
);

const Effects = ({ lang, t }) => (
  <section class="fx" id="effects" data-fx>
    <div class="wrap">
      <div class="sec"><h2>{t('fxH')}</h2><p>{t('fxP')}</p></div>
      <div class="cinema">
        <div class="screen">
          <video muted playsinline preload="none" poster={`/video/${EFFECTS[0].id}.webp`} width="1280" height="720" aria-label={EFFECTS[0].name} />
          <button type="button" class="pp" data-pp data-play={t('fxPlay')} data-pause={t('fxPause')} aria-label={t('fxPause')} />
          <p class="cap" data-cap>{EFFECTS[0][lang]}</p>
        </div>
        <ul class="reel">{EFFECTS.map((e, i) => <li><button type="button" data-fxid={e.id} data-text={e[lang]} aria-pressed={i === 0 ? 'true' : 'false'}><i />{e.name}</button></li>)}<li class="more">{t('fxMore')}</li></ul>
      </div>
    </div>
  </section>
);

const Share = ({ t }) => (
  <section class="share snow" id="share" data-share data-gain={t('shGain')} data-lose={t('shLose')}>
    <div class="wrap">
      <div class="sec"><h2>{t('shH')}</h2><p>{t('shP')}</p><p class="meta"><Cmd c="/stocks" t={t} /> <span data-sharenow data-label={t('shNow')} /></p></div>
      <div class="calc">
        <label><span>{t('shBuy')}</span><output data-o="a">6</output><input type="range" min="1" max="60" value="6" data-i="a" /></label>
        <label><span>{t('shSell')}</span><output data-o="b">18</output><input type="range" min="1" max="60" value="18" data-i="b" /></label>
        <p class="gain" aria-live="polite"><span data-o="word">{t('shGain')}</span><b data-o="sum">$1,164,000</b></p>
        <p class="note">{t('shNote')}</p>
      </div>
    </div>
  </section>
);

const Days = ({ lang, t }) => (
  <section class="days">
    <div class="wrap">
      <h2>{t('dayH')}</h2>
      <ul>{DAYS.map((d) => <li><Cmd c={d.cmd} t={t} /><span>{d[lang]}</span></li>)}</ul>
    </div>
  </section>
);

export const Board = ({ lang, t, n = 6, full }) => (
  <div class={`board${full ? ' full' : ''}`} data-board={n} data-h={t('hours')} data-lang={lang} data-empty={t('topEmpty')}>
    <div class="tabs" role="group"><button type="button" data-b="playtime" aria-pressed="true">{t('topPlay')}</button><button type="button" data-b="playerKills" aria-pressed="false">{t('topKills')}</button><button type="button" data-b="balance" aria-pressed="false">{t('topMoney')}</button></div>
    <ol data-list>{Array.from({ length: n }, () => <li class="ph"><span /></li>)}</ol>
  </div>
);
const Players = ({ lang, t }) => (
  <section class="players">
    <div class="wrap cols">
      <div class="sec"><h2>{t('topH')}</h2><p data-joined={t('topP')}>{t('topP', { n: '285' })}</p><h3>{t('topOnline')}</h3><ul class="on" data-online><li class="ph" /></ul></div>
      <div><Board lang={lang} t={t} /><a class="quiet" href={`${href(lang, '/community')}#board`}>{t('topAll')}</a></div>
    </div>
  </section>
);

const dt = (d, lang) => new Date(`${d}T12:00:00Z`).toLocaleDateString(lang === 'de' ? 'de-DE' : 'en-GB', { day: 'numeric', month: 'long' });
const News = ({ lang, t }) => (
  <section class="news snow">
    <div class="wrap cols">
      <div class="sec"><h2>{t('newsH')}</h2><a class="quiet" href={DISCORD} target="_blank" rel="noopener" data-track="discord">{t('newsMore')}</a></div>
      <div>{NEWS.map((n) => <article><time datetime={n.date}>{dt(n.date, lang)}</time><h3>{n[lang][0]}</h3><ul>{n[lang][1].map((x) => <li>{x}</li>)}</ul></article>)}</div>
    </div>
  </section>
);

const Ranks = ({ lang, t }) => (
  <section class="ranks">
    <div class="wrap">
      <div class="sec"><h2>{t('rankH')}</h2><p>{t('rankP')}</p></div>
      <ul class="ranklist">{RANKS.map((r) => <li style={`--c:${r.color}`}><a href={href(lang, '/store')} data-track="compare"><h3>{r.name}</h3><Price p={r.price} /><span>{t('once')}</span></a></li>)}</ul>
      <a class="quiet" href={href(lang, '/store')} data-track="compare">{t('rankGo')}</a>
      <Goal t={t} />
    </div>
  </section>
);

const End = ({ t }) => (
  <section class="end">
    <div class="plain"><Pic name="campw" alt={t('endAlt')} cls="art" /></div>
    <div class="xmas"><Pic name="camp" alt={t('endAltX')} cls="art" /></div>
    <canvas data-fall="snow" aria-hidden="true" />
    <div class="wrap"><div class="end-in"><h2>{t('endH')[0]}<br />{t('endH')[1]}</h2><p>{t('endP')}</p><CopyIp t={t} big /></div></div>
  </section>
);

export const Home = (p) => <><Hero {...p} /><Statement {...p} /><Bosses {...p} /><Relics {...p} /><Duels {...p} /><Effects {...p} /><Share {...p} /><Days {...p} /><Players {...p} /><News {...p} /><Ranks {...p} /><End {...p} /></>;
