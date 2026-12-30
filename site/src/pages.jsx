import { BEDROCK_PORT, BUNDLES, COMPARE, DISCORD, EXTRAS, IP, KEYS, RANKS, RULES, saves, SHARDS, TEAM } from './data.js';
import { CopyIp, href, Ico, Live, Pic } from './ui.jsx';
import { Board, Goal, LaunchPrice, Price } from './home.jsx';
import { SALE, STORE_SOON } from './const.js';

export const Head = ({ art, h, p, children, m = true }) => (
  <section class={`head a-${art}`}>
    {art === 'camp' ? <><Pic name="camp" cls="art xmas" eager /><Pic name="campw" cls="art plain" eager /></> : <Pic name={art} cls="art" eager m={m} />}
    <div class="wrap"><div class="head-in"><h1>{h}</h1><p class="lead">{p}</p>{children}</div></div>
  </section>
);
const Field = ({ k, v, t, tr }) => <div class="field"><dt>{k}</dt><dd>{v}<button type="button" class="mini" data-copy={v} data-toast={t('copiedShort')} data-track={tr}><Ico n="copy" s={16} />{t('copyWord')}</button></dd></div>;

export function Join({ t }) {
  const Ed = ({ id, name, sub, steps, port }) => (
    <article class="ed" id={id}>
      <h2>{name}</h2><p class="sub">{sub}</p>
      <dl><Field k={t('address')} v={IP} t={t} tr="copy_ip" />{port ? <Field k={t('port')} v={BEDROCK_PORT} t={t} /> : null}<div class="field"><dt>{t('version')}</dt><dd>{t('versionV')}</dd></div></dl>
      <ol>{steps.map((s) => <li>{s}</li>)}</ol>
    </article>
  );
  return (
    <>
      <Head art="join" h={t('joinH')} p={t('joinP')}><div class="row"><CopyIp t={t} big /></div><Live t={t} /></Head>
      <section class="snow pad"><div class="wrap">
        <div class="eds"><Ed id="java" name={t('java')} sub={t('javaS')} steps={t('jSteps')} /><Ed id="bedrock" name={t('bedrock')} sub={t('bedrockS')} steps={t('bSteps')} port /></div>
        <p class="after">{t('first')}</p>
      </div></section>
      <section class="pad"><div class="wrap cols">
        <h2>{t('faqH')}</h2>
        <div class="faq">{[1, 2, 3, 4].map((i) => <details open={i === 1}><summary>{t(`q${i}`)}</summary><p>{t(`a${i}`)}</p></details>)}</div>
      </div></section>
    </>
  );
}

// free = asking for a free rank, works while the shop is still closed
const Buy = ({ t, k, children, cls = 'btn line', free }) => STORE_SOON && !free ? <button type="button" class="btn shut" disabled title={t('shut')}>{children}</button> : <a class={cls} href={DISCORD} target="_blank" rel="noopener" data-track={`buy_${k.toLowerCase().replace(/[^a-z]+/g, '_')}`}>{children}</a>;

const amount = (n, lang) => n.toLocaleString(lang === 'de' ? 'de-DE' : 'en-US');

export function Store({ lang, t }) {
  const parts = (b) => [
    ...(b.rank ? [t('bRank', { n: b.rank })] : []),
    ...(b.keys.length > 1 ? [t('bEvery')] : b.keys.map(([k, n]) => `${n} ${t('bKeys', { n: k.replace(' Key', '') })}`)),
    ...(b.shards ? [`${amount(b.shards, lang)} Shards`] : []),
  ];
  const cell = (v) => (v === true ? <span class="yes"><Ico n="check" s={18} /><span class="vh">{t('included')}</span></span> : v === false ? <span class="no"><span class="vh">{t('notIncluded')}</span></span> : /^c[A-Z]/.test(v) ? t(v) : v);
  return (
    <>
      <Head art="void" h={t('storeH')} p={t(STORE_SOON ? 'soonP' : 'storeP')}>{STORE_SOON ? <div class="row"><a class="btn fire big" href={DISCORD} target="_blank" rel="noopener" data-track="discord"><Ico n="discord" />{t('soonDc')}</a></div> : null}</Head>
      {SALE.on && <section class="pad sale snow" data-sale><div class="wrap sale-in">
        <div><h2>{t('saleH')}</h2><p>{t('saleP')}</p></div>
        <p class="off"><b>−30%</b><span data-countdown data-many={t('saleDays')} data-one={t('saleDay')} /></p>
      </div></section>}
      <section class="pad" id="ranks"><div class="wrap">
        <Goal t={t} />
        <div class="sec"><h2>{t('cat')[0]}</h2><p>{t('rankP')}</p></div>
        <div class="scroll"><table class="cmp">
          <thead><tr><th><span class="vh">{t('perk')}</span></th>{RANKS.map((r) => <th scope="col" style={`--c:${r.color}`}><b>{r.name}</b><Price p={r.price} /><small>{t('once')}</small><Buy t={t} k={r.name}>{t('buy', { n: r.name })}</Buy></th>)}</tr></thead>
          <tbody>{COMPARE.map(([k, ...v]) => <tr><th scope="row">{t(k)}</th>{v.map((x) => <td>{cell(x)}</td>)}</tr>)}</tbody>
        </table></div>
        <div class="rankcards">{RANKS.map((r, i) => <article style={`--c:${r.color}`}><header><h3>{r.name}</h3><Price p={r.price} /></header><p>{t(r.desc)}</p><dl>{COMPARE.filter((c) => c[i + 1] !== false).map((c) => <div><dt>{t(c[0])}</dt><dd>{cell(c[i + 1])}</dd></div>)}</dl><Buy t={t} k={r.name} cls="btn fire">{t('buy', { n: r.name })}</Buy></article>)}</div>
      </div></section>
      <section class="pad bund" id="bundles"><div class="wrap">
        <div class="sec"><h2>{t('bunH')}</h2><p>{t('bunP')}</p></div>
        <ul class="bundles">{BUNDLES.map((b) => <li style={`--c:${b.color}`}>
          <h3>{b.name}</h3>
          <ul>{parts(b).map((x) => <li>{x}</li>)}</ul>
          <p><LaunchPrice t={t} p={b.price} /><small>{t('bSave', { n: saves(b) })}</small></p>
          <Buy t={t} k={b.name} cls="btn fire">{t('buyKey')}<span class="vh"> {b.name}</span></Buy>
        </li>)}</ul>
      </div></section>
      <section class="pad snow" id="keys"><div class="wrap cols">
        <div class="sec"><h2>{t('keyH')}</h2><p>{t('keyP')}</p></div>
        <table class="keys"><thead><tr><th scope="col"><span class="vh">Key</span></th><th scope="col">{t('key1')}</th><th scope="col">{t('key5')}</th><th><span class="vh">{t('buyKey')}</span></th></tr></thead>
          <tbody>{KEYS.map((k) => <tr style={`--c:${k.color}`}><th scope="row"><i />{k.name}</th><td><Price p={k.price} /></td><td><Price p={k.perks[1].split(':')[1]} /></td><td><Buy t={t} k={k.name}>{t('buyKey')}</Buy></td></tr>)}</tbody></table>
        <div class="sec" id="shards"><h2>{t('sdH')}</h2><p>{t('sdP')}</p></div>
        <table class="keys"><thead><tr><th scope="col">Shards</th><th scope="col">{t('shPrice')}</th><th><span class="vh">{t('buyKey')}</span></th></tr></thead>
          <tbody>{SHARDS.map(([n, p]) => <tr style="--c:#a303f9"><th scope="row"><i />{amount(n, lang)}</th><td><LaunchPrice t={t} p={p} /></td><td><Buy t={t} k={`shards_${'abcde'[SHARDS.findIndex((x) => x[0] === n)]}`}>{t('buyKey')}</Buy></td></tr>)}</tbody></table>
      </div></section>
      <section class="pad"><div class="wrap cols">
        <div class="sec"><h2>{t('freeH')}</h2><p>{t('freeP')}</p></div>
        <div class="two">{EXTRAS.map((e) => <article style={`--c:${e.color}`}><h3>{e.name}</h3><p>{t(e.desc)}</p><ul>{e.perks.map((k) => <li>{t(k)}</li>)}</ul><Buy t={t} k={e.name} free>{t('ask')}</Buy></article>)}</div>
      </div></section>
      {STORE_SOON ? null : <section class="pad snow"><div class="wrap cols">
        <h2>{t('howH')}</h2>
        <div><ol class="how">{t('how').map((x) => <li>{x}</li>)}</ol><a class="btn fire" href={DISCORD} target="_blank" rel="noopener" data-track="discord"><Ico n="discord" />{t('openTicket')}</a><p class="note">{t('termsA')} <a href="/terms">{t('terms')}</a> {t('and')} <a href="/privacy">{t('privacy')}</a>.</p></div>
      </div></section>}
    </>
  );
}

export function Community({ lang, t }) {
  return (
    <>
      <Head art="camp" h={t('comH')} p={t('comP')}>
        <div class="row"><a class="btn fire big" href={DISCORD} target="_blank" rel="noopener" data-track="discord"><Ico n="discord" />{t('dcGo')}</a></div>
        <p class="live" data-discord={t('dcCount')}><i /><span>discord.gg/chickensmp</span></p>
      </Head>
      <section class="pad snow" id="board"><div class="wrap"><div class="sec"><h2>{t('boardH')}</h2><p data-joined={t('topP')}>{t('topP', { n: '285' })}</p></div><Board lang={lang} t={t} n={10} full /></div></section>
      <section class="pad"><div class="wrap cols">
        <div class="sec"><h2>{t('tkH')}</h2><p>{t('tkP')}</p></div>
        <div><a class="btn line big" href={href(lang, '/tickets')} data-track="ticket">{t('tkGo')}</a></div>
      </div></section>
      <section class="pad snow" id="rules"><div class="wrap cols">
        <div class="sec"><h2>{t('ruleH')}</h2><p>{t('ruleP')}</p></div>
        <div><dl class="rules">{RULES.map((r) => <div><dt>{t(r)}</dt><dd>{t(`${r}p`)}</dd></div>)}</dl><p class="note">{t('rulesNote')}</p></div>
      </div></section>
      <section class="pad" id="team"><div class="wrap"><h2>{t('teamH')}</h2>
        <ul class="team">{TEAM.map((m) => <li><img src={`/img/team/${m.name}.webp`} alt="" width="560" height="640" loading="lazy" /><h3>{m.name}</h3><p>{m.role}</p></li>)}</ul>
      </div></section>
    </>
  );
}

export const Lost = ({ lang, t }) => <Head art="duel" h={t('nfH')} p={t('nfP')}><div class="row"><a class="btn fire big" href={href(lang, '/')}>{t('nfGo')}</a></div></Head>;
export const Shell = ({ app, t }) => <div class="account"><div class="wrap" id="app" data-app={app}><p class="wait">{t('stLoad')}</p></div></div>;
