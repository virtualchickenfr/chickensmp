import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import {
  Animated, Easing, Image, Linking, Pressable, RefreshControl, ScrollView,
  Platform, StyleSheet, Text, View, useWindowDimensions,
} from 'react-native';
import { SafeAreaProvider, useSafeAreaInsets } from 'react-native-safe-area-context';
import { StatusBar } from 'expo-status-bar';
import * as Clipboard from 'expo-clipboard';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { useFonts } from 'expo-font';
import {
  BEDROCK_PORT, C, COMPARE, DISCORD, DISCORD_INVITE_API, EXTRAS, IP, KEYS, NEWS, RANKS, RULES,
  STATUS_API, STATUS_API_BACKUP, STRINGS, TEAM, TIKTOK, VERSION, WEBSITE, YOUTUBE,
} from './src/content';
import ProfileScreen, { API } from './src/Profile';
import Updater from './src/Updater';
import OtaUpdate from './src/OtaUpdate';
import TicketScreen from './src/Tickets';
import DailyReward from './src/Daily';

const F = { r: 'Rubik_400', m: 'Rubik_500', s: 'Rubik_600', b: 'Rubik_700', x: 'Rubik_800' };
const WEB = Platform.OS === 'web';
const ND = !WEB; // native driver only off the web
const REDUCED = WEB && typeof window !== 'undefined' && !!window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const LOGO = require('./assets/web/logo.webp');
// Real pictures from the game (headless client, spawn/duel/dungeon worlds; see CLAUDE.md "Website pictures")
const IMG = {
  hero: require('./assets/web/hero.webp'), heroM: require('./assets/web/hero-m.webp'), duels: require('./assets/web/duels.webp'),
  dungeons: require('./assets/web/dungeons.webp'), killfx: require('./assets/web/killfx.webp'), events: require('./assets/web/events.webp'),
  stock: require('./assets/web/stock.webp'), house: require('./assets/web/house.webp'), avenue: require('./assets/web/avenue.webp'),
};

/* ---------------- app state ---------------- */
const Ctx = createContext(null);
const useApp = () => useContext(Ctx);

function useLiveData() {
  const [status, setStatus] = useState({ state: 'loading', players: null, max: null });
  const [discord, setDiscord] = useState({ members: null, online: null });
  const load = useCallback(async () => {
    try {
      // Two status services: a single failed lookup should not show the server as offline.
      const isMaint = (txt) => /maintenance|ᴍᴀɪɴᴛᴇɴᴀɴᴄᴇ|wartung/i.test(String(txt || ''));
      let res = null;
      try {
        const d = await (await fetch(STATUS_API)).json();
        if (d && d.online) res = { players: d.players ? d.players.online : 0, max: d.players ? d.players.max : 0, maint: isMaint([].concat((d.motd && d.motd.clean) || []).join(' ') + ' ' + (d.version || '')) };
      } catch (e) { /* try the backup */ }
      if (!res) {
        try {
          const d = await (await fetch(STATUS_API_BACKUP)).json();
          if (d && d.online) res = { players: d.players ? d.players.online : 0, max: d.players ? d.players.max : 0, maint: isMaint(((d.motd && d.motd.clean) || '') + ' ' + ((d.version && d.version.name_clean) || '')) };
        } catch (e) { /* both failed */ }
      }
      if (res) setStatus({ state: res.maint ? 'maintenance' : 'online', players: res.players, max: res.max });
      else setStatus({ state: 'offline', players: null, max: null });
    } catch (e) {
      setStatus({ state: 'offline', players: null, max: null });
    }
    try {
      let members = null; let online = null;
      try {
        const r = await fetch(DISCORD_INVITE_API);
        const d = await r.json();
        members = d.approximate_member_count ?? null; online = d.approximate_presence_count ?? null;
      } catch (e) { /* blocked (e.g. browser) – try our backend */ }
      if (members == null) {
        const r2 = await fetch(`${API}?action=discord`);
        const d2 = await r2.json();
        members = d2.members ?? null; online = d2.online ?? null;
      }
      setDiscord({ members, online });
    } catch (e) { /* keep last */ }
  }, []);
  useEffect(() => {
    load();
    const id = setInterval(load, 60000);
    return () => clearInterval(id);
  }, [load]);
  return { status, discord, reload: load };
}

function useIntro(duration, delay = 0) {
  const v = useRef(new Animated.Value(REDUCED ? 1 : 0)).current;
  useEffect(() => {
    if (REDUCED) return;
    Animated.timing(v, { toValue: 1, duration, delay, easing: Easing.out(Easing.cubic), useNativeDriver: ND }).start();
  }, [v, duration, delay]);
  return v;
}

function useBoard() {
  const [board, setBoard] = useState(null);
  useEffect(() => {
    let alive = true;
    fetch(`${API}?action=leaderboard`).then((r) => r.json()).then((j) => { if (alive) setBoard(j); }).catch(() => {});
    return () => { alive = false; };
  }, []);
  return board;
}

const fmtHoursTicks = (v) => { const h = (v || 0) / 72000; return h >= 1 ? `${Math.round(h).toLocaleString('de-DE')} h` : `${Math.round(h * 60)} min`; };
const fmtMoney = (v) => {
  const n = Number(v || 0);
  if (n >= 1e9) return `$${(n / 1e9).toFixed(1)}B`;
  if (n >= 1e6) return `$${(n / 1e6).toFixed(1)}M`;
  if (n >= 1e3) return `$${(n / 1e3).toFixed(1)}K`;
  return `$${Math.round(n)}`;
};
const headUrl = (p, size, body) => {
  const id = p.uuid && !/^0{8}-0{4}-0{4}/.test(p.uuid) ? p.uuid : 'MHF_Steve';
  return `https://mc-heads.net/${body ? 'body' : 'avatar'}/${id}/${size}`;
};


/* ---------------- building blocks ---------------- */
// Dark gradient over pictures (CSS on the web, stacked bands on phones). dir: up = dark at the bottom, side = dark at the left.
function Fade({ dir = 'up' }) {
  if (WEB) return <View pointerEvents="none" dataSet={{ fade: dir }} style={StyleSheet.absoluteFill} />;
  const n = 12;
  return (
    <View pointerEvents="none" style={[StyleSheet.absoluteFill, { flexDirection: dir === 'side' ? 'row' : 'column' }]}>
      {Array.from({ length: n }).map((_, i) => {
        const k = (i + 0.5) / n;
        const a = dir === 'side' ? 0.9 - k * 0.8 : Math.pow(k, 1.6);
        return <View key={i} style={{ flex: 1, backgroundColor: `rgba(12,22,51,${a.toFixed(3)})` }} />;
      })}
    </View>
  );
}

function Glass({ style, children, accent, data }) {
  return <View dataSet={data} style={[styles.panel, accent && { borderColor: accent }, style]}>{children}</View>;
}

function Squish({ onPress, style, children, disabled, data, label }) {
  const s = useRef(new Animated.Value(1)).current;
  const to = (v) => Animated.timing(s, { toValue: v, duration: 90, useNativeDriver: ND }).start();
  return (
    <Pressable onPress={onPress} disabled={disabled} accessibilityRole="button" accessibilityLabel={label} onPressIn={() => to(0.97)} onPressOut={() => to(1)}>
      <Animated.View dataSet={data} style={[style, { transform: [{ scale: s }] }]}>{children}</Animated.View>
    </Pressable>
  );
}

// primary = yellow, the one main action of a page. blue = other actions, ghost = quiet ones.
function Btn({ label, icon, kind = 'primary', onPress, small, style }) {
  const bg = { primary: C.yellow, blue: C.blue, discord: C.discord, done: C.green, ghost: 'transparent' }[kind] || C.surface2;
  const fg = kind === 'primary' || kind === 'done' ? C.bg : kind === 'blue' ? '#041022' : '#fff';
  return (
    <Squish onPress={onPress} data={{ btn: kind }} label={label} style={[styles.btn, small && styles.btnSm, { backgroundColor: bg }, kind === 'ghost' && { borderWidth: 1, borderColor: '#4a5f9c' }, style]}>
      {icon ? <Ionicons name={icon} size={small ? 16 : 18} color={fg} /> : null}
      <Text style={[styles.btnText, small && { fontSize: 14.5 }, { color: fg }]} numberOfLines={1}>{label}</Text>
    </Squish>
  );
}

function CopyBtn({ value, small, kind = 'primary', label, style }) {
  const { t, toast } = useApp();
  const [done, setDone] = useState(false);
  const press = async () => {
    await Clipboard.setStringAsync(value);
    setDone(true);
    toast(value === IP ? t('ipHint') : t('copied'));
    setTimeout(() => setDone(false), 1500);
  };
  return <Btn small={small} style={style} kind={done ? 'done' : kind} icon={done ? 'checkmark' : 'copy-outline'} label={done ? t('copied') : (label || t('copy'))} onPress={press} />;
}

function H2({ children, intro, right, first }) {
  const { desk } = useApp();
  return (
    <View style={[{ marginTop: first ? 0 : desk ? 104 : 64, marginBottom: desk ? 28 : 20 }, desk && right ? { flexDirection: 'row', alignItems: 'flex-end', justifyContent: 'space-between', gap: 24 } : null]}>
      <View style={{ flexShrink: 1 }}>
        <Text dataSet={{ h: '1' }} accessibilityRole="header" aria-level={2} style={[styles.h2, desk && styles.h2Desk]}>{children}</Text>
        {intro ? <Text dataSet={{ p: '1' }} style={[styles.lead, desk && { fontSize: 17 }]}>{intro}</Text> : null}
      </View>
      {right || null}
    </View>
  );
}

const statusColor = (st) => (st === 'online' ? C.green : st === 'maintenance' ? C.gold : st === 'offline' ? C.red : C.muted);
function statusText(t, live) {
  const st = live.status.state;
  return st === 'online' ? `${Number(live.status.players || 0).toLocaleString('en-US')} ${t('plOnline')}` : st === 'maintenance' ? t('hMaint') : st === 'offline' ? t('hOffline') : t('checking');
}

// Connection bars like in the Minecraft server list.
function Bars({ state }) {
  const on = state === 'online' ? 5 : state === 'maintenance' ? 2 : state === 'offline' ? 0 : 1;
  const col = statusColor(state);
  return (
    <View style={{ flexDirection: 'row', alignItems: 'flex-end', gap: 2, height: 18 }}>
      {[6, 9, 12, 15, 18].map((h, i) => <View key={h} style={{ width: 4, height: h, backgroundColor: i < on ? col : 'rgba(255,255,255,0.22)' }} />)}
    </View>
  );
}

// Our entry in the Minecraft multiplayer list, live. Tapping it copies the address.
function ServerRow({ style }) {
  const { t, live, desk, toast } = useApp();
  const st = live.status.state;
  const copy = async () => { await Clipboard.setStringAsync(IP); toast(t('ipHint')); };
  return (
    <Pressable onPress={copy} accessibilityRole="button" accessibilityLabel={t('rowHint')} style={style}>
      <View dataSet={{ mcrow: '1' }} style={[styles.row, desk && { padding: 12, gap: 16 }]}>
        <View style={[styles.rowIcon, desk && { width: 72, height: 72, padding: 6 }]}>
          <Image source={LOGO} resizeMode="contain" style={{ width: '100%', height: '100%' }} />
          <View dataSet={{ mcplay: '1' }} style={[styles.rowPlay, !WEB && { opacity: 0 }]}><Ionicons name="play" size={desk ? 34 : 28} color="#fff" /></View>
        </View>
        <View style={{ flex: 1, minWidth: 0 }}>
          <Text style={[styles.rowIp, desk && { fontSize: 25, lineHeight: 30 }]} numberOfLines={1}>{IP}</Text>
          <Text style={[styles.rowSub, desk && { fontSize: 15 }]} numberOfLines={2}>{t('rowSub')}</Text>
        </View>
        <View style={{ alignItems: 'flex-end', gap: 7 }}>
          <Bars state={st} />
          <Text dataSet={{ num: '1' }} style={[styles.rowCount, { color: st === 'online' ? '#fff' : statusColor(st) }]}>{st === 'online' ? live.status.players : st === 'maintenance' ? t('maintShort') : st === 'offline' ? t('offline') : ' '}</Text>
        </View>
      </View>
    </Pressable>
  );
}

// A command as it is typed in the game; tap to copy.
function Cmd({ c, big }) {
  const { t, toast } = useApp();
  const copy = async () => { await Clipboard.setStringAsync(c); toast(t('cmdCopied')); };
  return (
    <Pressable onPress={copy} accessibilityRole="button" accessibilityLabel={`${t('copy')} ${c}`} dataSet={{ cmd: '1' }} style={[styles.cmd, big && { paddingHorizontal: 12, paddingVertical: 6 }]}>
      <Text style={[styles.cmdText, big && { fontSize: 15.5 }]}>{c}</Text>
    </Pressable>
  );
}

// Page header: title and one sentence, next to a picture from the game on the pages that have one.
const PAGE_IMG = { 'game-controller': 'house', cart: 'avenue', people: 'events' };
function PageHead({ title, intro, icon }) {
  const { desk } = useApp();
  const img = PAGE_IMG[icon];
  const text = (
    <>
      <Text dataSet={{ h: '1' }} accessibilityRole="header" aria-level={1} style={[styles.h1Page, desk && { fontSize: 48, lineHeight: 54 }]}>{title}</Text>
      {intro ? <Text dataSet={{ p: '1' }} style={[styles.lead, desk && { fontSize: 18, lineHeight: 28 }]}>{intro}</Text> : null}
    </>
  );
  if (!img) return <View style={{ marginTop: desk ? 28 : 14, marginBottom: 24 }}>{text}</View>;
  return (
    <View style={[styles.pageHead, desk && { height: 300, marginBottom: 40 }]}>
      <Image source={IMG[img]} resizeMode="cover" style={[StyleSheet.absoluteFill, { width: '100%', height: '100%' }]} />
      <Fade dir={desk ? 'side' : 'up'} />
      <View style={[styles.pageHeadText, desk && { left: 40, bottom: 36, right: '46%' }]}>{text}</View>
    </View>
  );
}

/* ---------------- home ---------------- */
function HomeHero({ headerH, go }) {
  const { t, desk } = useApp();
  const { height } = useWindowDimensions();
  const bg = useIntro(900, 60);
  const tx = useIntro(700, 260);
  const rise = { opacity: tx, transform: [{ translateY: tx.interpolate({ inputRange: [0, 1], outputRange: [14, 0] }) }] };
  return (
    <View dataSet={desk ? { hero: '1' } : undefined} style={{ paddingTop: headerH, minHeight: desk ? 640 : 0, overflow: 'hidden', justifyContent: 'flex-end' }}>
      <Animated.View style={[StyleSheet.absoluteFill, { opacity: bg }, !desk && { height: 420 }]}>
        <Image source={desk ? IMG.hero : IMG.heroM} accessibilityLabel={t('spawnAlt')} resizeMode="cover" dataSet={{ heroimg: '1' }} style={[StyleSheet.absoluteFill, { width: '100%', height: '100%' }]} />
        <Fade dir={desk ? 'hero' : 'up'} />
      </Animated.View>
      <Animated.View style={[styles.heroIn, desk ? { paddingBottom: 72 } : { paddingTop: Math.max(110, Math.min(210, height * 0.2)), maxWidth: 600 }, rise]}>
        <Text dataSet={{ h: '1' }} accessibilityRole="header" aria-level={1} style={[styles.h1, desk && styles.h1Desk]}>{t('homeH')}</Text>
        <Text dataSet={{ p: '1' }} style={[styles.heroLead, desk && { fontSize: 19, lineHeight: 30 }]}>{t('hLead')}</Text>
        <View style={[{ marginTop: desk ? 32 : 22, gap: 12 }, desk && { flexDirection: 'row', alignItems: 'stretch', gap: 14 }]}>
          <ServerRow style={desk ? { width: 520 } : null} />
          {desk ? <CopyBtn value={IP} label={t('copyIpBtn')} style={{ height: '100%', paddingHorizontal: 30 }} /> : <CopyBtn value={IP} label={t('copyIpBtn')} />}
        </View>
        {desk ? null : (
          <Pressable onPress={() => go('join')} style={{ alignSelf: 'center', paddingVertical: 12 }}><Text style={styles.link}>{t('guideBtn')}</Text></Pressable>
        )}
      </Animated.View>
    </View>
  );
}

const GAMES = [
  { id: 'duels', t: 'gDuel', cmd: '/duel', flex: 7, h: 372, wide: true },
  { id: 'dungeons', t: 'gDun', cmd: '/dungeon', flex: 5, h: 372, wide: true },
  { id: 'killfx', t: 'gKe', cmd: '/ke', flex: 1, h: 236 },
  { id: 'events', t: 'gEv', cmd: '/event', flex: 1, h: 236 },
  { id: 'stock', t: 'gSt', cmd: '/stocks', flex: 1, h: 236 },
];
function Game({ g }) {
  const { t, desk } = useApp();
  const compact = !desk && !g.wide; // phones: the smaller ones become a row with a thumbnail
  return (
    <View style={desk ? { flex: g.flex, minWidth: 0 } : compact ? { flexDirection: 'row', gap: 14 } : null}>
      <View style={[styles.pic, desk ? { height: g.h } : compact ? { width: 112, height: 112 } : { height: 214 }]}>
        <Image source={IMG[g.id]} accessibilityLabel={t(g.t)} resizeMode="cover" style={{ width: '100%', height: '100%' }} />
      </View>
      <View style={compact ? { flex: 1 } : { marginTop: desk ? 18 : 14 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
          <Text accessibilityRole="header" aria-level={3} style={[styles.h3, desk && g.wide && { fontSize: 25, lineHeight: 31 }, compact && { fontSize: 18, lineHeight: 23 }, { flexShrink: 1 }]}>{t(g.t)}</Text>
          {compact ? null : <Cmd c={g.cmd} />}
        </View>
        <Text dataSet={{ p: '1' }} style={[styles.body, { marginTop: 6 }, compact && { fontSize: 14, lineHeight: 20, marginTop: 3 }]}>{t(g.t + 'T')}</Text>
        {compact ? <View style={{ flexDirection: 'row', marginTop: 8 }}><Cmd c={g.cmd} /></View> : null}
      </View>
    </View>
  );
}

const MORE = [['/rtp', 'mRtp'], ['/sell', 'mSell'], ['/ah', 'mAh'], ['/orders', 'mOrders'], ['/fish', 'mFish'], ['/quests', 'mQuests'], ['/team', 'mTeam'], ['/kit', 'mKit'], ['/daily', 'mDaily']];
function Games() {
  const { t, desk } = useApp();
  return (
    <View>
      <H2 first intro={t('gIntro')}>{t('gTitle')}</H2>
      {desk ? (
        <View style={{ gap: 44 }}>
          <View style={{ flexDirection: 'row', gap: 28 }}>{GAMES.slice(0, 2).map((g) => <Game key={g.id} g={g} />)}</View>
          <View style={{ flexDirection: 'row', gap: 28 }}>{GAMES.slice(2).map((g) => <Game key={g.id} g={g} />)}</View>
        </View>
      ) : <View style={{ gap: 30 }}>{GAMES.map((g) => <Game key={g.id} g={g} />)}</View>}
      <Text accessibilityRole="header" aria-level={3} style={[styles.h3, { marginTop: desk ? 60 : 44, marginBottom: desk ? 10 : 6 }]}>{t('moreTitle')}</Text>
      <View style={desk ? { flexDirection: 'row', flexWrap: 'wrap', columnGap: 28 } : null}>
        {MORE.map(([c, k]) => (
          <View key={c} style={[styles.more, desk && { width: '31.6%' }]}>
            <View style={{ width: 84, flexDirection: 'row' }}><Cmd c={c} /></View>
            <Text style={[styles.body, { flex: 1, fontSize: 15, lineHeight: 21 }]}>{t(k)}</Text>
          </View>
        ))}
      </View>
    </View>
  );
}

function OnlineNow() {
  const { t } = useApp();
  const [names, setNames] = useState(null);
  useEffect(() => {
    let alive = true;
    const load = () => fetch(`${API}?action=online`).then((r) => r.json()).then((d) => { if (alive) setNames(d.names || []); }).catch(() => {});
    load();
    const id = setInterval(load, 60000);
    return () => { alive = false; clearInterval(id); };
  }, []);
  if (!names || names.length === 0) return null;
  return (
    <View style={{ marginTop: 28 }}>
      <Text style={styles.label}>{t('onlineList')}</Text>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginTop: 10 }}>
        {names.slice(0, 24).map((n) => (
          <View key={n} style={styles.onl}>
            <Image source={{ uri: `https://mc-heads.net/avatar/${encodeURIComponent(n)}/48` }} style={{ width: 24, height: 24, borderRadius: 4 }} />
            <Text style={styles.onlText} numberOfLines={1}>{n}</Text>
          </View>
        ))}
      </View>
    </View>
  );
}

function TopPlayers() {
  const { t, desk } = useApp();
  const board = useBoard();
  const [key, setKey] = useState('playtime');
  const [all, setAll] = useState(false);
  const rows = (board && board[key]) || [];
  const fmt = key === 'playtime' ? fmtHoursTicks : key === 'balance' ? fmtMoney : (v) => Math.round(v).toLocaleString('en-US');
  const first = rows[0];
  const rest = rows.slice(1, all ? 10 : 6);
  return (
    <View>
      <H2 intro={t('bIntro') + (board && board.players ? ' ' + t('bJoined').replace('{n}', board.players.toLocaleString('en-US')) : '')}>{t('bTitle')}</H2>
      <View style={desk ? { flexDirection: 'row', gap: 56, alignItems: 'flex-start' } : { gap: 22 }}>
        <View style={desk ? { width: 330 } : null}>
          <Segmented
            items={[{ id: 'playtime', label: t('stPlaytime') }, { id: 'playerKills', label: t('stKills') }, { id: 'balance', label: t('stBalance') }]}
            value={key}
            onChange={setKey}
          />
          <View style={styles.first}>
            {first ? (
              <>
                <Image source={{ uri: headUrl(first, 180, true) }} accessibilityLabel={first.name} style={{ width: 92, height: 200 }} resizeMode="contain" />
                <View style={{ flex: 1, minWidth: 0 }}>
                  <Text style={styles.label}>{t('bFirst')}</Text>
                  <Text style={styles.firstName} numberOfLines={1} adjustsFontSizeToFit>{first.name}</Text>
                  <Text dataSet={{ num: '1' }} style={styles.firstVal}>{fmt(first.value)}</Text>
                </View>
              </>
            ) : <Text style={styles.body}>{board ? t('nobodyYet') : t('checking')}</Text>}
          </View>
        </View>
        <View style={desk ? { flex: 1 } : null}>
          {!board ? [0, 1, 2, 3, 4].map((k) => <View key={k} dataSet={{ skel: '1' }} style={{ height: 52, marginBottom: 4, borderRadius: 6, backgroundColor: C.surface }} />) : null}
          {rest.map((p, i) => (
            <View key={p.uuid + key} style={[styles.lbRow, i === rest.length - 1 && { borderBottomWidth: 0 }]}>
              <Text dataSet={{ num: '1' }} style={styles.lbPos}>{i + 2}</Text>
              <Image source={{ uri: headUrl(p, 64) }} style={styles.lbHead} />
              <Text style={styles.lbName} numberOfLines={1}>{p.name}</Text>
              <Text dataSet={{ num: '1' }} style={styles.lbVal}>{fmt(p.value)}</Text>
            </View>
          ))}
          {rows.length > 6 ? <Pressable onPress={() => setAll(!all)} style={{ alignSelf: 'flex-start', paddingVertical: 10 }}><Text style={styles.link}>{all ? t('bLess') : t('bAll')}</Text></Pressable> : null}
          <OnlineNow />
        </View>
      </View>
    </View>
  );
}

function NewsList() {
  const { t, lang, desk } = useApp();
  return (
    <View>
      <H2 right={desk ? <Btn small kind="ghost" icon="logo-discord" label={t('nMore')} onPress={() => Linking.openURL(DISCORD)} /> : null}>{t('nTitle')}</H2>
      {NEWS.slice(0, 3).map((n) => {
        const [title, points] = n[lang] || n.en;
        const date = new Date(n.date + 'T12:00:00Z').toLocaleDateString(lang === 'de' ? 'de-DE' : 'en-GB', { day: 'numeric', month: 'long' });
        return (
          <View key={n.date + title} style={[styles.news, desk && { flexDirection: 'row', gap: 32, paddingVertical: 28 }]}>
            <Text dataSet={{ num: '1' }} style={[styles.newsDate, desk && { width: 180, paddingTop: 4 }]}>{date}</Text>
            <View style={{ flex: 1 }}>
              <Text accessibilityRole="header" aria-level={3} style={[styles.h3, desk && { fontSize: 23, lineHeight: 29 }]}>{title}</Text>
              <View style={{ gap: 6, marginTop: 10 }}>
                {points.map((p) => <Text key={p} dataSet={{ p: '1' }} style={styles.body}>{p}</Text>)}
              </View>
            </View>
          </View>
        );
      })}
      {desk ? null : <View style={{ flexDirection: 'row', marginTop: 6 }}><Btn small kind="ghost" icon="logo-discord" label={t('nMore')} onPress={() => Linking.openURL(DISCORD)} /></View>}
    </View>
  );
}

// The three things that differ most between the ranks.
const RANK_SHORT = { Hero: ['hHomes', 'hRtp', 'hKit'], Titan: ['eHomes', 'eCraft', 'eKit'], Mythic: ['tHomes', 'tGlow', 'tEc'], Immortal: ['xHomes', 'xUtil', 'xTags'] };
function RanksShort({ go }) {
  const { t, desk } = useApp();
  return (
    <View>
      <H2 intro={t('rIntro')} right={desk ? <Btn small kind="ghost" label={t('rCompare')} onPress={() => go('store')} /> : null}>{t('rTitle')}</H2>
      <View style={[styles.panel, desk && { flexDirection: 'row' }]}>
        {RANKS.map((r, i) => (
          <Pressable key={r.name} onPress={() => go('store')} accessibilityRole="button" accessibilityLabel={`${r.name} ${r.price}`} dataSet={{ cell: '1' }} style={[styles.rankCell, desk ? { flex: 1, padding: 26, borderLeftWidth: i ? 1 : 0 } : { borderTopWidth: i ? 1 : 0 }]}>
            <View style={desk ? null : { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' }}>
              <Text style={[styles.rankName, { color: r.color }]}>{r.name}</Text>
              <Text dataSet={{ num: '1' }} style={[styles.rankPrice, desk && { marginTop: 2 }]}>{r.price}</Text>
            </View>
            <View style={{ gap: 5, marginTop: desk ? 16 : 8 }}>
              {RANK_SHORT[r.name].map((k) => <Text key={k} style={[styles.body, { fontSize: 15, lineHeight: 21 }]}>{t(k)}</Text>)}
            </View>
          </Pressable>
        ))}
      </View>
      {desk ? null : <View style={{ marginTop: 14 }}><Btn small kind="ghost" label={t('rCompare')} onPress={() => go('store')} /></View>}
    </View>
  );
}

function DiscordPanel() {
  const { t, live } = useApp();
  const d = live.discord;
  return (
    <View style={[styles.panel, { padding: 24, flexGrow: 1 }]}>
      <Text accessibilityRole="header" aria-level={3} style={styles.h3}>{t('dcTitle')}</Text>
      <Text dataSet={{ p: '1' }} style={[styles.body, { marginTop: 6 }]}>{t('dcText')}</Text>
      {d.members != null ? <Text dataSet={{ num: '1' }} style={[styles.body, { marginTop: 10, color: '#fff', fontFamily: F.m }]}>{t('dcCount').replace('{m}', d.members).replace('{o}', d.online ?? '–')}</Text> : null}
      <View style={{ flexDirection: 'row', marginTop: 18 }}><Btn small kind="discord" icon="logo-discord" label={t('joinDiscord')} onPress={() => Linking.openURL(DISCORD)} /></View>
    </View>
  );
}

function EndBand({ go }) {
  const { t, desk } = useApp();
  return (
    <View style={[styles.end, desk && { height: 440, marginTop: 104 }]}>
      <Image source={IMG.house} accessibilityLabel={t('spawnAlt')} resizeMode="cover" style={[StyleSheet.absoluteFill, { width: '100%', height: '100%' }]} />
      <Fade dir="up" />
      <View style={[styles.endIn, desk && { padding: 44, flexDirection: 'row', alignItems: 'flex-end', justifyContent: 'space-between' }]}>
        <View style={{ flexShrink: 1 }}>
          <Text dataSet={{ h: '1' }} accessibilityRole="header" aria-level={2} style={[styles.h2, desk && styles.h2Desk]}>{t('endTitle')}</Text>
          <Text style={[styles.lead, { color: '#e3eaff' }]}>{t('endText')}</Text>
        </View>
        <View style={[{ gap: 10, marginTop: 18 }, desk && { flexDirection: 'row', marginTop: 0 }]}>
          <CopyBtn value={IP} label={t('copyIpBtn')} />
          <Btn kind="ghost" label={t('guideBtn')} onPress={() => go('join')} style={{ backgroundColor: 'rgba(12,22,51,0.72)' }} />
        </View>
      </View>
    </View>
  );
}

function HomeScreen({ go }) {
  const { t, toast, desk } = useApp();
  return (
    <View style={{ marginTop: desk ? 72 : 36 }}>
      <Games />
      <TopPlayers />
      <NewsList />
      <RanksShort go={go} />
      <View style={[{ marginTop: desk ? 104 : 64, gap: 16 }, desk && { flexDirection: 'row', gap: 28 }]}>
        <View style={desk ? { flex: 1 } : null}><DailyReward ui={{ t, toast, Glass, Btn }} go={go} home /></View>
        <View style={desk ? { flex: 1 } : null}><DiscordPanel /></View>
      </View>
      <EndBand go={go} />
    </View>
  );
}

/* ---------------- other pages ---------------- */
function Segmented({ items, value, onChange }) {
  const [w, setW] = useState(0);
  const idx = Math.max(0, items.findIndex((i) => i.id === value));
  const pos = useRef(new Animated.Value(idx)).current;
  useEffect(() => {
    Animated.timing(pos, { toValue: idx, duration: 200, easing: Easing.out(Easing.cubic), useNativeDriver: ND }).start();
  }, [idx, pos]);
  const seg = w ? (w - 8) / items.length : 0;
  return (
    <View style={styles.segment}>
      <View style={{ flexDirection: 'row' }} onLayout={(e) => setW(e.nativeEvent.layout.width + 8)}>
        {seg ? (
          <Animated.View
            style={[styles.segmentPill, { width: seg, transform: [{ translateX: Animated.multiply(pos, seg) }] }]}
          />
        ) : null}
        {items.map((it) => (
          <Pressable key={it.id} accessibilityRole="tab" aria-selected={it.id === value} style={styles.segmentItem} onPress={() => onChange(it.id)}>
            <Text style={[styles.segmentText, it.id === value && { color: '#fff' }]} numberOfLines={1}>{it.label}</Text>
          </Pressable>
        ))}
      </View>
    </View>
  );
}


function Steps({ items, wide }) {
  return (
    <View style={wide ? { flexDirection: 'row', gap: 28 } : { gap: 14 }}>
      {items.map((s, i) => (
        <View key={i} style={[{ flexDirection: 'row', gap: 14, alignItems: 'flex-start' }, wide && { flex: 1 }]}>
          <Text dataSet={{ num: '1' }} style={styles.stepNum}>{i + 1}</Text>
          <Text dataSet={{ p: '1' }} style={[styles.body, { flex: 1 }]}>{s}</Text>
        </View>
      ))}
    </View>
  );
}

function Field({ label, value, copy }) {
  return (
    <View style={styles.field}>
      <View style={{ flex: 1 }}>
        <Text style={styles.label}>{label}</Text>
        <Text dataSet={{ num: '1' }} style={styles.fieldValue}>{value}</Text>
      </View>
      {copy ? <CopyBtn small kind={value === IP ? 'primary' : 'ghost'} value={value} /> : null}
    </View>
  );
}

function Edition({ ed }) {
  const { t, desk } = useApp();
  const java = ed === 'java';
  return (
    <View style={[styles.panel, { padding: desk ? 28 : 20 }, desk && { flex: 1 }]}>
      <Text accessibilityRole="header" aria-level={2} style={[styles.h3, { fontSize: 24, lineHeight: 30 }]}>{java ? 'Java Edition' : 'Bedrock Edition'}</Text>
      <Text style={styles.body}>{t(java ? 'jJava' : 'jBed')}</Text>
      <View style={{ marginVertical: 18 }}>
        <Field label={t('address')} value={IP} copy />
        {java ? <Field label={t('version')} value={VERSION} /> : <Field label={t('port')} value={BEDROCK_PORT} copy />}
      </View>
      <Steps items={java ? [t('j1'), t('j2'), t('j3'), t('j4')] : [t('b1'), t('b2'), t('b3'), t('b4')]} />
    </View>
  );
}

function JoinScreen({ go }) {
  const { t, desk } = useApp();
  const [ed, setEd] = useState('java');
  return (
    <View>
      <PageHead title={t('joinTitle')} intro={t('joinIntro')} icon="game-controller" />
      {desk ? <View style={{ flexDirection: 'row', gap: 28 }}><Edition ed="java" /><Edition ed="bedrock" /></View> : (
        <>
          <Segmented items={[{ id: 'java', label: 'Java' }, { id: 'bedrock', label: 'Bedrock' }]} value={ed} onChange={setEd} />
          <View style={{ height: 14 }} />
          <Edition ed={ed} />
        </>
      )}
      <H2>{t('faqTitle')}</H2>
      <View style={desk ? { flexDirection: 'row', flexWrap: 'wrap', columnGap: 56, rowGap: 32 } : { gap: 24 }}>
        {[1, 2, 3, 4].map((n) => (
          <View key={n} style={desk ? { width: '47%' } : null}>
            <Text accessibilityRole="header" aria-level={3} style={styles.h3}>{t('q' + n)}</Text>
            <Text dataSet={{ p: '1' }} style={[styles.body, { marginTop: 5 }]}>{t('a' + n)}</Text>
          </View>
        ))}
      </View>
      <View style={[styles.panel, styles.help, desk && { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', padding: 28 }]}>
        <View style={{ flexShrink: 1 }}>
          <Text style={styles.h3}>{t('helpTitle')}</Text>
          <Text style={[styles.body, { marginTop: 4 }]}>{t('helpText')}</Text>
        </View>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10 }}>
          <Btn small kind="discord" icon="logo-discord" label={t('joinDiscord')} onPress={() => Linking.openURL(DISCORD)} />
          <Btn small kind="ghost" label={t('tkCard')} onPress={() => go('tickets')} />
        </View>
      </View>
    </View>
  );
}

const perkText = (t, p) => (p.startsWith('pack5:') ? `${t('kPack5')} ${p.slice(6)}` : t(p));
function CompareTable() {
  const { t } = useApp();
  const buy = () => Linking.openURL(DISCORD);
  const val = (v) => (STRINGS.en[v] ? t(v) : v);
  return (
    <View style={styles.panel}>
      <View style={{ flexDirection: 'row' }}>
        <View style={[styles.cPerk, { paddingVertical: 24 }]} />
        {RANKS.map((r) => (
          <View key={r.name} style={[styles.cCol, { paddingVertical: 24, alignItems: 'flex-start' }]}>
            <Text style={[styles.rankName, { color: r.color }]}>{r.name}</Text>
            <Text dataSet={{ num: '1' }} style={styles.rankPrice}>{r.price} <Text style={styles.small}>{t('once')}</Text></Text>
            <View style={{ marginTop: 14 }}><Btn small kind={r.popular ? 'primary' : 'ghost'} label={t('buyShort')} onPress={buy} /></View>
          </View>
        ))}
      </View>
      {COMPARE.map(([k, ...v], i) => (
        <View key={k} dataSet={{ cell: '1' }} style={[styles.cRow, i % 2 === 0 && { backgroundColor: 'rgba(8,15,37,0.35)' }]}>
          <View style={styles.cPerk}><Text style={styles.cLabel}>{t(k)}</Text></View>
          {v.map((x, j) => (
            <View key={j} style={styles.cCol}>
              {x === true ? <Ionicons name="checkmark" size={19} color={C.green} accessibilityLabel={t('yes')} /> : x === false ? <Text style={[styles.cVal, { color: '#5f70a3' }]} accessibilityLabel={t('no')}>–</Text>
                : <Text dataSet={{ num: '1' }} style={[styles.cVal, k === 'cPrefix' && { color: RANKS[j].color }]}>{val(x)}</Text>}
            </View>
          ))}
        </View>
      ))}
    </View>
  );
}

function PackageCard({ it }) {
  const { t, desk } = useApp();
  const [open, setOpen] = useState(false);
  const many = !it.claim && it.perks.length > 6;
  const price = it.price === 'free' ? t('free') : it.price || t('askPrice');
  return (
    <View style={[styles.panel, { padding: desk ? 28 : 20 }, desk && { flex: 1 }]}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline', gap: 12 }}>
        <Text style={[styles.rankName, { color: it.color || '#fff' }]}>{it.name}</Text>
        <Text dataSet={{ num: '1' }} style={styles.rankPrice}>{price}{it.per ? <Text style={styles.small}> {t(it.per)}</Text> : null}</Text>
      </View>
      <Text dataSet={{ p: '1' }} style={[styles.body, { marginTop: 4 }]}>{t(it.desc)}</Text>
      <View style={{ gap: 8, marginTop: 14 }}>
        {(many && !open ? it.perks.slice(0, 5) : it.perks).map((p) => (
          <View key={p} style={{ flexDirection: 'row', gap: 10, alignItems: 'flex-start' }}>
            <Ionicons name="checkmark" size={17} color={it.color || C.green} style={{ marginTop: 2 }} />
            <Text style={[styles.body, { flex: 1, fontSize: 15, lineHeight: 21 }]}>{perkText(t, p)}</Text>
          </View>
        ))}
      </View>
      {many ? <Pressable onPress={() => setOpen(!open)} style={{ alignSelf: 'flex-start', paddingVertical: 12 }}><Text style={styles.link}>{open ? t('hidePerks') : t('showPerks')}</Text></Pressable> : <View style={{ height: 16 }} />}
      <View style={desk ? { flexDirection: 'row' } : null}><Btn small kind={it.popular ? 'primary' : 'ghost'} label={it.claim ? t('claim') : t('buyRank').replace('{n}', it.name)} onPress={() => Linking.openURL(DISCORD)} /></View>
    </View>
  );
}

function KeyTable() {
  const { t, desk } = useApp();
  return (
    <View style={styles.panel}>
      <View style={[styles.kRow, { borderTopWidth: 0, paddingVertical: 12 }]}>
        <Text style={[styles.label, { flex: 1.5 }]}>{t('keyName')}</Text>
        <Text style={[styles.label, { flex: 1 }]}>{t('keyOne')}</Text>
        <Text style={[styles.label, { flex: 1 }]}>{t('keyFive')}</Text>
        {desk ? <View style={{ width: 110 }} /> : null}
      </View>
      {KEYS.map((k) => (
        <View key={k.name} style={styles.kRow}>
          <View style={{ flex: 1.5, flexDirection: 'row', alignItems: 'center', gap: 10 }}>
            <MaterialCommunityIcons name="key-variant" size={20} color={k.color} />
            <Text style={styles.lbName} numberOfLines={1}>{k.name}</Text>
          </View>
          <Text dataSet={{ num: '1' }} style={[styles.kPrice, { flex: 1 }]}>{k.price}</Text>
          <Text dataSet={{ num: '1' }} style={[styles.kPrice, { flex: 1 }]}>{k.perks[1].slice(6)}</Text>
          {desk ? <View style={{ width: 110, alignItems: 'flex-end' }}><Btn small kind="ghost" label={t('buyShort')} onPress={() => Linking.openURL(DISCORD)} /></View> : null}
        </View>
      ))}
    </View>
  );
}

function StoreScreen() {
  const { t, desk } = useApp();
  const [cat, setCat] = useState('ranks');
  const desc = cat === 'ranks' ? t('ranksDesc') : cat === 'keys' ? t('keysDesc') : t('extrasDesc');
  return (
    <View>
      <PageHead title={t('storeTitle')} intro={t('storeIntro')} icon="cart" />
      <View style={desk ? { flexDirection: 'row', alignItems: 'center', gap: 28, marginBottom: 24 } : { marginBottom: 18, gap: 14 }}>
        <View style={desk ? { width: 420 } : null}>
          <Segmented items={[{ id: 'ranks', label: t('catRanks') }, { id: 'keys', label: t('catKeys') }, { id: 'extras', label: t('catExtras') }]} value={cat} onChange={setCat} />
        </View>
        <Text dataSet={{ p: '1' }} style={[styles.body, desk && { flex: 1 }]}>{desc}</Text>
      </View>
      {cat === 'ranks' ? (desk ? <CompareTable /> : <View style={{ gap: 14 }}>{RANKS.map((r) => <PackageCard key={r.name} it={r} />)}</View>) : null}
      {cat === 'keys' ? <KeyTable /> : null}
      {cat === 'extras' ? <View style={desk ? { flexDirection: 'row', gap: 28 } : { gap: 14 }}>{EXTRAS.map((r) => <PackageCard key={r.name} it={r} />)}</View> : null}
      <H2>{t('howTitle')}</H2>
      <Steps wide={desk} items={[t('h1'), t('h2'), t('h3'), t('h4')]} />
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 18, marginTop: 24 }}>
        <Btn small kind="discord" icon="logo-discord" label={t('joinDiscord')} onPress={() => Linking.openURL(DISCORD)} />
        <Text style={styles.small}>{t('buyTerms')} <Text style={{ color: C.sky, fontFamily: F.m }} onPress={() => Linking.openURL(WEBSITE + '/terms')}>{t('terms')}</Text></Text>
      </View>
    </View>
  );
}

function CommunityScreen({ go }) {
  const { t, desk } = useApp();
  const rules = (
    <View style={desk ? { flex: 1.45 } : null}>
      <H2 first intro={t('rulesIntro')}>{t('rulesTitle')}</H2>
      {RULES.map((r, i) => (
        <View key={r} style={[styles.rule, i === 0 && { borderTopWidth: 0, paddingTop: 0 }]}>
          <Text dataSet={{ num: '1' }} style={styles.stepNum}>{i + 1}</Text>
          <View style={{ flex: 1 }}>
            <Text style={styles.h3s}>{t(r)}</Text>
            <Text dataSet={{ p: '1' }} style={styles.body}>{t(r + 'p')}</Text>
          </View>
        </View>
      ))}
      <Text dataSet={{ p: '1' }} style={[styles.small, { marginTop: 18 }]}>{t('rulesNote')}</Text>
    </View>
  );
  const side = (
    <View style={[{ gap: 16 }, desk && { flex: 1 }]}>
      <View style={[styles.panel, { padding: 24 }]}>
        <Text accessibilityRole="header" aria-level={3} style={styles.h3}>{t('tkCard')}</Text>
        <Text dataSet={{ p: '1' }} style={[styles.body, { marginTop: 6 }]}>{t('tkCardSub')}</Text>
        <View style={{ flexDirection: 'row', marginTop: 18 }}><Btn small label={t('tkCard')} onPress={() => go('tickets')} /></View>
      </View>
      <DiscordPanel />
      <View style={[styles.panel, { padding: 24 }]}>
        <Text accessibilityRole="header" aria-level={3} style={[styles.h3, { marginBottom: 8 }]}>{t('teamTitle')}</Text>
        {TEAM.map((m, i) => (
          <View key={m.name} style={[styles.member, i === 0 && { borderTopWidth: 0 }]}>
            <Image source={{ uri: `https://mc-heads.net/avatar/${m.name}/96` }} style={styles.avatar} />
            <View style={{ flex: 1 }}>
              <Text style={styles.lbName} numberOfLines={1}>{m.name}</Text>
              <Text style={styles.small}>{t(m.text)}</Text>
            </View>
            <Text style={[styles.role, { color: m.color }]}>{m.role}</Text>
          </View>
        ))}
      </View>
    </View>
  );
  return (
    <View>
      <PageHead title={t('tabCommunity')} intro={t('discordText')} icon="people" />
      {desk ? <View style={{ flexDirection: 'row', gap: 64, alignItems: 'flex-start' }}>{rules}{side}</View> : <>{side}<View style={{ height: 48 }} />{rules}</>}
    </View>
  );
}

/* ---------------- shell ---------------- */
const TABS = [
  { id: 'home', icon: 'home-variant', off: 'home-variant-outline', label: 'tabHome' },
  { id: 'join', icon: 'pickaxe', off: 'pickaxe', label: 'tabJoin' },
  { id: 'store', icon: 'storefront', off: 'storefront-outline', label: 'tabStore' },
  { id: 'community', icon: 'account-group', off: 'account-group-outline', label: 'tabCommunity' },
  { id: 'profile', icon: 'account-circle', off: 'account-circle-outline', label: 'tabProfile' },
];

function TabBar({ tab, setTab }) {
  const { t } = useApp();
  const insets = useSafeAreaInsets();
  const cur = tab === 'tickets' ? 'community' : tab;
  return (
    <View style={[styles.tabBar, { paddingBottom: Math.max(insets.bottom, 6) }]}>
      {TABS.map((x) => {
        const on = x.id === cur;
        return (
          <Pressable key={x.id} accessibilityRole="tab" aria-selected={on} style={styles.tabItem} onPress={() => setTab(x.id)}>
            <View style={[styles.tabMark, on && { backgroundColor: C.yellow }]} />
            <MaterialCommunityIcons name={on ? x.icon : x.off} size={24} color={on ? '#fff' : C.muted} />
            <Text style={[styles.tabLabel, on && { color: '#fff' }]} numberOfLines={1}>{t(x.label)}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

function LangSwitch({ lang, setLang }) {
  return (
    <View style={{ flexDirection: 'row' }}>
      {['en', 'de'].map((l) => (
        <Pressable key={l} onPress={() => setLang(l)} accessibilityRole="button" accessibilityLabel={l === 'de' ? 'Deutsch' : 'English'} style={styles.langBtn}>
          <Text style={[styles.langText, lang === l && { color: '#fff', textDecorationLine: 'underline' }]}>{l.toUpperCase()}</Text>
        </Pressable>
      ))}
    </View>
  );
}

function OnlineDot() {
  const { t, live, desk } = useApp();
  const st = live.status.state;
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
      <View style={{ width: 8, height: 8, borderRadius: 4, backgroundColor: statusColor(st) }} />
      <Text dataSet={{ num: '1' }} style={styles.onlDot}>{desk ? statusText(t, live) : st === 'online' ? `${live.status.players} online` : st === 'maintenance' ? t('maintShort') : st === 'offline' ? t('offline') : ' '}</Text>
    </View>
  );
}

function Header({ lang, setLang, go }) {
  return (
    <View style={styles.header}>
      <Pressable onPress={() => go('home')} accessibilityRole="link" accessibilityLabel="ChickenSMP"><Image source={LOGO} style={{ width: 98, height: 40 }} resizeMode="contain" /></Pressable>
      <View style={{ flex: 1 }} />
      <OnlineDot />
      <View style={{ width: 8 }} />
      <LangSwitch lang={lang} setLang={setLang} />
    </View>
  );
}

function DeskHeader({ tab, go }) {
  const { t } = useApp();
  const cur = tab === 'tickets' ? 'community' : tab;
  return (
    <View style={styles.dHeader}>
      <Pressable onPress={() => go('home')} accessibilityRole="link" accessibilityLabel="ChickenSMP"><Image source={LOGO} style={{ width: 118, height: 48 }} resizeMode="contain" /></Pressable>
      <View style={{ flexDirection: 'row', gap: 6, marginLeft: 32, flex: 1 }}>
        {TABS.filter((x) => x.id !== 'profile').map((x) => (
          <Pressable key={x.id} onPress={() => go(x.id)} accessibilityRole="link" dataSet={{ nav: '1' }} style={styles.dNavItem}>
            <Text style={[styles.dNavText, x.id === cur && { color: '#fff' }]}>{t(x.label)}</Text>
            <View style={[styles.dNavMark, x.id === cur && { backgroundColor: C.yellow }]} />
          </Pressable>
        ))}
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 22 }}>
        <OnlineDot />
        <Btn small kind="ghost" label={cur === 'profile' ? t('tabProfile') : t('logIn')} onPress={() => go('profile')} />
      </View>
    </View>
  );
}

const PENGUHOST = 'https://penguhost.com/?ref=CHICKEN';

function Footer({ go, lang, setLang }) {
  const { t, desk } = useApp();
  const open = (u) => () => Linking.openURL(u);
  const cols = [
    [t('fPlay'), [[t('joinTitle'), () => go('join')], [t('tabStore'), () => go('store')], [t('tabCommunity'), () => go('community')]]],
    [t('fHelp'), [[t('tkCard'), () => go('tickets')], [t('terms'), open(WEBSITE + '/terms')], [t('privacy'), open(WEBSITE + '/privacy')]]],
    [t('fFollow'), [['Discord', open(DISCORD)], ['TikTok', open(TIKTOK)], ['YouTube', open(YOUTUBE)]]],
  ];
  return (
    <View style={[styles.footer, desk && { marginTop: 104, paddingTop: 56 }]}>
      <View style={[{ gap: 32 }, desk && { flexDirection: 'row', gap: 48 }]}>
        <View style={desk ? { flex: 1.5 } : null}>
          <Image source={LOGO} style={{ width: 132, height: 54 }} resizeMode="contain" />
          <Text dataSet={{ p: '1' }} style={[styles.small, { marginTop: 14, maxWidth: 320 }]}>{t('disclaimer')}</Text>
        </View>
        <View style={[{ flexDirection: 'row', gap: 24, flexWrap: 'wrap' }, desk && { flex: 2.4 }]}>
          {cols.map(([title, links]) => (
            <View key={title} style={{ flexGrow: 1, minWidth: 96 }}>
              <Text style={styles.footHead}>{title}</Text>
              {links.map(([l, fn]) => <Pressable key={l} onPress={fn} accessibilityRole="link"><Text style={styles.footLink}>{l}</Text></Pressable>)}
            </View>
          ))}
        </View>
      </View>
      <View style={[styles.footEnd, desk && { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }]}>
        <Text style={styles.small}>© 2025–{new Date().getFullYear()} ChickenSMP. {t('footRights')}</Text>
        <Text style={styles.small}>Hosted by <Text style={{ color: C.sky, fontFamily: F.m }} onPress={open(PENGUHOST)}>PenguHost</Text>, code <Text style={{ color: C.yellow, fontFamily: F.s }}>CHICKEN</Text> = 15% off</Text>
        {desk ? <LangSwitch lang={lang} setLang={setLang} /> : null}
      </View>
    </View>
  );
}

// Web: every tab has its own URL (/join, /store, ...) so search engines can list them.
const ROUTES = ['home', 'join', 'store', 'community', 'profile', 'tickets'];
const pathTab = () => {
  if (!WEB || typeof window === 'undefined') return 'home';
  const seg = window.location.pathname.replace(/^\/+|\/+$/g, '').split('/')[0];
  return ROUTES.includes(seg) ? seg : 'home';
};
const PAGE_TITLES = {
  home: `ChickenSMP – Minecraft Survival Server (Java & Bedrock) | IP ${IP}`,
  join: `How to join ChickenSMP – Server IP ${IP}`,
  store: 'ChickenSMP Store – Ranks and Crate Keys',
  community: 'ChickenSMP Community – Rules, Team and Discord',
};

function Shell() {
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const desk = WEB && width >= 900;
  const [lang, setLangState] = useState('en');
  const [tab, setTab] = useState(pathTab);
  const [toastMsg, setToastMsg] = useState(null);
  const [refreshing, setRefreshing] = useState(false);
  const [headerH, setHeaderH] = useState(desk ? 76 : 60);
  const toastAnim = useRef(new Animated.Value(0)).current;
  const dirV = useRef(new Animated.Value(0)).current;
  const fade = useRef(new Animated.Value(1)).current;
  const scrollY = useRef(new Animated.Value(0)).current;
  const scrollRef = useRef(null);
  const heroH = useRef(0);
  const live = useLiveData();

  useEffect(() => {
    AsyncStorage.getItem('csmp-lang').then((v) => { if (v === 'de' || v === 'en') setLangState(v); }).catch(() => {});
  }, []);
  const setLang = (l) => { setLangState(l); AsyncStorage.setItem('csmp-lang', l).catch(() => {}); };
  const t = useCallback((k) => (STRINGS[lang] && STRINGS[lang][k]) || STRINGS.en[k] || k, [lang]);

  const toast = useCallback((msg) => {
    setToastMsg(msg);
    toastAnim.setValue(0);
    Animated.sequence([
      Animated.timing(toastAnim, { toValue: 1, duration: 200, easing: Easing.out(Easing.cubic), useNativeDriver: ND }),
      Animated.delay(1300),
      Animated.timing(toastAnim, { toValue: 0, duration: 160, easing: Easing.in(Easing.quad), useNativeDriver: ND }),
    ]).start();
  }, [toastAnim]);

  useEffect(() => {
    if (!WEB) return undefined;
    const onPop = () => { setTab(pathTab()); scrollRef.current?.scrollTo({ y: 0, animated: false }); scrollY.setValue(0); };
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, [scrollY]);
  useEffect(() => {
    if (!WEB || typeof document === 'undefined') return;
    const own = { profile: t('profileTitle'), tickets: t('tkTitle') };
    document.title = PAGE_TITLES[tab] || `${own[tab] || 'ChickenSMP'} – ChickenSMP`;
  }, [tab, t]);

  const go = (id) => {
    if (id === tab) return;
    const order = ['home', 'join', 'store', 'community', 'tickets', 'profile'];
    const d = order.indexOf(id) >= order.indexOf(tab) ? 1 : -1;
    dirV.setValue(-d * 24);
    if (WEB) {
      const url = id === 'home' ? '/' : `/${id}`;
      if (window.location.pathname !== url) window.history.pushState({ tab: id }, '', url);
    }
    Animated.timing(fade, { toValue: 0, duration: 130, easing: Easing.in(Easing.quad), useNativeDriver: ND }).start(() => {
      setTab(id);
      scrollRef.current?.scrollTo({ y: 0, animated: false });
      scrollY.setValue(0);
      dirV.setValue(d * 24); // the new page comes in from the side you went to
      Animated.timing(fade, { toValue: 1, duration: 320, easing: Easing.out(Easing.cubic), useNativeDriver: ND }).start();
    });
  };

  const onRefresh = async () => { setRefreshing(true); await live.reload(); setRefreshing(false); };
  // Scroll to a spot on the home page (y inside the page, under the hero).
  const jump = useCallback((y) => { scrollRef.current?.scrollTo({ y: Math.max(0, heroH.current + y - headerH - 12), animated: true }); }, [headerH]);
  const ctx = useMemo(() => ({ t, lang, toast, live, desk, jump }), [t, lang, toast, live, desk, jump]);
  const home = tab === 'home';
  // The top bar is clear over the home render and turns into frosted glass once you scroll.
  const barOpacity = 1; // solid bar, like the big network sites
  // left/right by tab order: the old page leaves toward where you came from, the new one comes from the side you tapped
  const pageFade = { opacity: fade, transform: [{ translateX: Animated.multiply(fade.interpolate({ inputRange: [0, 1], outputRange: [1, 0] }), dirV) }] };

  return (
    <Ctx.Provider value={ctx}>
      <View style={{ flex: 1, backgroundColor: C.bg, overflow: 'hidden' }}>
        <StatusBar style="light" />
        <Animated.ScrollView
          ref={scrollRef}
          style={{ flex: 1, zIndex: 0 }}
          scrollEventThrottle={16}
          onScroll={Animated.event([{ nativeEvent: { contentOffset: { y: scrollY } } }], { useNativeDriver: ND })}
          contentContainerStyle={{ paddingBottom: desk ? 40 : 96 + insets.bottom }}
          refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} tintColor="#fff" colors={[C.blue]} progressBackgroundColor={C.surface} progressViewOffset={headerH} />}
        >
          {home ? (
            <Animated.View style={{ opacity: fade }} onLayout={(e) => { heroH.current = e.nativeEvent.layout.height; }}><HomeHero headerH={headerH} go={go} /></Animated.View>
          ) : <View style={{ height: headerH + (desk ? 28 : 10) }} />}
          <View style={[styles.page, desk && styles.pageDesk]}>
            <Animated.View style={pageFade}>
              {tab === 'home' && <HomeScreen go={go} />}
              {tab === 'join' && <JoinScreen go={go} />}
              {tab === 'store' && <StoreScreen />}
              {tab === 'community' && <CommunityScreen go={go} />}
              {tab === 'profile' && <ProfileScreen ui={{ t, lang, toast, Glass, Btn, Segmented, PageHead, go, desk }} />}
              {tab === 'tickets' && <TicketScreen ui={{ t, lang, toast, Glass, Btn, PageHead, desk }} go={go} />}
            </Animated.View>
            <Footer go={go} lang={lang} setLang={setLang} />
          </View>
        </Animated.ScrollView>

        <View style={styles.topBar} pointerEvents="box-none" onLayout={(e) => setHeaderH(Math.round(e.nativeEvent.layout.height))}>
          <Animated.View pointerEvents="none" dataSet={{ glassbar: '1' }} style={[StyleSheet.absoluteFill, styles.topBarBg, { opacity: barOpacity }]} />
          <View style={[styles.topBarInner, desk && { maxWidth: 1216 }, { paddingTop: insets.top }]}>
            {desk ? <DeskHeader tab={tab} go={go} /> : <Header lang={lang} setLang={setLang} go={go} />}
          </View>
        </View>

        {desk ? null : <TabBar tab={tab} setTab={go} />}
        <Updater t={t} Btn={Btn} />
        <OtaUpdate t={t} />
        {toastMsg ? (
          <Animated.View
            pointerEvents="none"
            style={[styles.toast, { bottom: desk ? 32 : 84 + insets.bottom, opacity: toastAnim, transform: [{ scale: toastAnim.interpolate({ inputRange: [0, 1], outputRange: [0.97, 1] }) }, { translateY: toastAnim.interpolate({ inputRange: [0, 1], outputRange: [8, 0] }) }] }]}
          >
            <Ionicons name="checkmark-circle" size={18} color="#06210f" />
            <Text style={styles.toastText}>{toastMsg}</Text>
          </Animated.View>
        ) : null}
      </View>
    </Ctx.Provider>
  );
}


export default function App() {
  const [loaded] = useFonts({
    ...MaterialCommunityIcons.font, ...Ionicons.font,
    Rubik_400: require('./assets/fonts/Rubik_400Regular.ttf'), Rubik_500: require('./assets/fonts/Rubik_500Medium.ttf'), Rubik_600: require('./assets/fonts/Rubik_600SemiBold.ttf'),
    Rubik_700: require('./assets/fonts/Rubik_700Bold.ttf'), Rubik_800: require('./assets/fonts/Rubik_800ExtraBold.ttf'),
  });
  useEffect(() => {
    if (!WEB || !loaded || typeof document === 'undefined') return undefined;
    const b = document.getElementById('boot');
    if (!b) return undefined;
    const id = setTimeout(() => { b.classList.add('done'); setTimeout(() => b.remove(), 400); }, 60);
    return () => clearTimeout(id);
  }, [loaded]);
  if (!loaded) return <View style={{ flex: 1, backgroundColor: C.bg }} />;
  return (
    <SafeAreaProvider>
      <Shell />
    </SafeAreaProvider>
  );
}

/* ---------------- styles ---------------- */
const styles = StyleSheet.create({
  // type
  h1: { color: '#fff', fontFamily: F.x, fontSize: 38, lineHeight: 42, letterSpacing: -0.8 },
  h1Desk: { fontSize: 68, lineHeight: 71, letterSpacing: -1.8, maxWidth: 640 },
  h1Page: { color: '#fff', fontFamily: F.x, fontSize: 36, lineHeight: 41, letterSpacing: -0.8 },
  h2: { color: '#fff', fontFamily: F.x, fontSize: 30, lineHeight: 35, letterSpacing: -0.5 },
  h2Desk: { fontSize: 42, lineHeight: 48, letterSpacing: -1 },
  h3: { color: '#fff', fontFamily: F.b, fontSize: 20, lineHeight: 26, letterSpacing: -0.2 },
  h3s: { color: '#fff', fontFamily: F.s, fontSize: 17, lineHeight: 24 },
  lead: { color: C.soft, fontFamily: F.r, fontSize: 16, lineHeight: 25, marginTop: 8, maxWidth: 620 },
  body: { color: C.soft, fontFamily: F.r, fontSize: 16, lineHeight: 24 },
  small: { color: C.muted, fontFamily: F.r, fontSize: 13.5, lineHeight: 20 },
  label: { color: C.muted, fontFamily: F.m, fontSize: 13.5, lineHeight: 19 },
  link: { color: C.sky, fontFamily: F.m, fontSize: 15, lineHeight: 22 },

  // layout
  page: { width: '100%', maxWidth: 600, alignSelf: 'center', paddingHorizontal: 18 },
  pageDesk: { maxWidth: 1216, paddingHorizontal: 32 },
  topBar: { position: 'absolute', top: 0, left: 0, right: 0, zIndex: 20 },
  topBarBg: { backgroundColor: C.bg },
  topBarInner: { width: '100%', maxWidth: 600, alignSelf: 'center' },
  panel: { backgroundColor: C.surface, borderRadius: 8, borderWidth: 1, borderColor: C.border, overflow: 'hidden' },
  pic: { borderRadius: 6, overflow: 'hidden', backgroundColor: C.surface },

  // hero
  heroIn: { width: '100%', maxWidth: 1216, alignSelf: 'center', paddingHorizontal: WEB ? 'clamp(18px, 3vw, 32px)' : 18 },
  heroLead: { color: '#dbe4ff', fontFamily: F.r, fontSize: 16.5, lineHeight: 25, marginTop: 12, maxWidth: 540 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, padding: 10, backgroundColor: 'rgba(4,8,20,0.72)', borderWidth: 2, borderColor: 'rgba(255,255,255,0.22)' },
  rowIcon: { width: 56, height: 56, padding: 4, backgroundColor: '#14245a' },
  rowPlay: { ...StyleSheet.absoluteFillObject, alignItems: 'center', justifyContent: 'center', backgroundColor: 'rgba(0,0,0,0.5)' },
  rowIp: { color: '#fff', fontFamily: F.b, fontSize: 20, lineHeight: 25, letterSpacing: -0.3 },
  rowSub: { color: '#b4c0e0', fontFamily: F.r, fontSize: 13.5, lineHeight: 19, marginTop: 2 },
  rowCount: { fontFamily: F.m, fontSize: 14 },
  cmd: { backgroundColor: C.deep, borderRadius: 5, paddingHorizontal: 9, paddingVertical: 4, borderWidth: 1, borderColor: C.border },
  cmdText: { color: C.sky, fontFamily: F.m, fontSize: 14.5, lineHeight: 20 },
  more: { flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 11, borderBottomWidth: 1, borderBottomColor: 'rgba(42,60,112,0.6)' },

  // players
  first: { flexDirection: 'row', alignItems: 'center', gap: 20, minHeight: 200, marginTop: 24 },
  firstName: { color: '#fff', fontFamily: F.x, fontSize: 28, lineHeight: 34, letterSpacing: -0.5, marginTop: 2 },
  firstVal: { color: C.yellow, fontFamily: F.b, fontSize: 20, lineHeight: 26, marginTop: 2 },
  lbRow: { flexDirection: 'row', alignItems: 'center', gap: 14, paddingVertical: 11, borderBottomWidth: 1, borderBottomColor: 'rgba(42,60,112,0.6)' },
  lbPos: { width: 22, color: C.muted, fontFamily: F.m, fontSize: 16 },
  lbHead: { width: 32, height: 32, borderRadius: 4, backgroundColor: C.surface2 },
  lbName: { color: '#fff', fontFamily: F.m, fontSize: 16, lineHeight: 22, flex: 1 },
  lbVal: { color: C.soft, fontFamily: F.m, fontSize: 16 },
  onl: { flexDirection: 'row', alignItems: 'center', gap: 8, paddingRight: 10, backgroundColor: C.surface, borderRadius: 4 },
  onlText: { color: C.soft, fontFamily: F.r, fontSize: 14, maxWidth: 130 },

  // news, ranks, end
  news: { borderTopWidth: 1, borderTopColor: C.border, paddingVertical: 22, gap: 6 },
  newsDate: { color: C.muted, fontFamily: F.m, fontSize: 15, lineHeight: 22 },
  rankCell: { padding: 20, borderColor: C.border },
  rankName: { fontFamily: F.x, fontSize: 24, lineHeight: 30, letterSpacing: -0.4 },
  rankPrice: { color: '#fff', fontFamily: F.b, fontSize: 19, lineHeight: 26 },
  end: { height: 400, marginTop: 64, borderRadius: 8, overflow: 'hidden', justifyContent: 'flex-end', backgroundColor: C.surface },
  endIn: { padding: 20 },

  // pages
  pageHead: { height: 230, borderRadius: 8, overflow: 'hidden', marginBottom: 20, marginTop: 6, backgroundColor: C.surface },
  pageHeadText: { position: 'absolute', left: 18, right: 18, bottom: 16 },
  field: { flexDirection: 'row', alignItems: 'center', gap: 12, minHeight: 64, paddingVertical: 10, borderBottomWidth: 1, borderBottomColor: C.border },
  fieldValue: { color: '#fff', fontFamily: F.b, fontSize: 20, lineHeight: 26 },
  stepNum: { color: C.yellow, fontFamily: F.b, fontSize: 17, lineHeight: 24, width: 20 },
  help: { marginTop: 56, padding: 20, gap: 18 },
  cRow: { flexDirection: 'row', alignItems: 'center', minHeight: 50 },
  cPerk: { flex: 1.5, paddingLeft: 26, paddingRight: 12 },
  cCol: { flex: 1, paddingHorizontal: 12, alignItems: 'flex-start' },
  cLabel: { color: C.soft, fontFamily: F.r, fontSize: 15.5, lineHeight: 22 },
  cVal: { color: '#fff', fontFamily: F.m, fontSize: 15.5, lineHeight: 22 },
  kRow: { flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 14, paddingHorizontal: WEB ? 'clamp(14px, 2vw, 26px)' : 14, borderTopWidth: 1, borderTopColor: C.border },
  kPrice: { color: '#fff', fontFamily: F.m, fontSize: 16 },
  rule: { flexDirection: 'row', gap: 16, paddingVertical: 18, borderTopWidth: 1, borderTopColor: 'rgba(42,60,112,0.6)' },
  member: { flexDirection: 'row', alignItems: 'center', gap: 14, paddingVertical: 14, borderTopWidth: 1, borderTopColor: C.border },
  avatar: { width: 44, height: 44, borderRadius: 4, backgroundColor: C.surface2 },
  role: { fontFamily: F.m, fontSize: 14 },

  // controls
  btn: { minHeight: 50, paddingHorizontal: 24, borderRadius: 8, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10 },
  btnSm: { minHeight: 42, paddingHorizontal: 18, gap: 8 },
  btnText: { fontFamily: F.b, fontSize: 16.5 },
  segment: { padding: 4, borderRadius: 8, backgroundColor: C.deep, borderWidth: 1, borderColor: C.border },
  segmentPill: { position: 'absolute', top: 0, bottom: 0, left: 0, borderRadius: 5, backgroundColor: C.surface2 },
  segmentItem: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 40 },
  segmentText: { color: C.muted, fontFamily: F.m, fontSize: 15 },

  // bars
  header: { flexDirection: 'row', alignItems: 'center', paddingLeft: 16, paddingRight: 10, height: 60 },
  dHeader: { flexDirection: 'row', alignItems: 'center', height: 76, paddingHorizontal: 32 },
  dNavItem: { paddingHorizontal: 14, height: 76, justifyContent: 'center' },
  dNavText: { color: C.soft, fontFamily: F.m, fontSize: 16 },
  dNavMark: { position: 'absolute', left: 14, right: 14, bottom: 0, height: 3 },
  onlDot: { color: C.soft, fontFamily: F.m, fontSize: 14.5 },
  langBtn: { minWidth: 34, minHeight: 40, alignItems: 'center', justifyContent: 'center' },
  langText: { color: C.muted, fontFamily: F.m, fontSize: 14 },
  tabBar: { position: 'absolute', left: 0, right: 0, bottom: 0, zIndex: 20, flexDirection: 'row', backgroundColor: C.deep, borderTopWidth: 1, borderTopColor: C.border },
  tabItem: { flex: 1, alignItems: 'center', paddingBottom: 4, minHeight: 56 },
  tabMark: { width: 28, height: 3, marginBottom: 6 },
  tabLabel: { color: C.muted, fontFamily: F.m, fontSize: 11.5, marginTop: 2 },
  footer: { marginTop: 64, paddingTop: 36, borderTopWidth: 1, borderTopColor: C.border },
  footHead: { color: '#fff', fontFamily: F.s, fontSize: 15, marginBottom: 6 },
  footLink: { color: C.soft, fontFamily: F.r, fontSize: 15, paddingVertical: 6 },
  footEnd: { marginTop: 36, paddingTop: 18, borderTopWidth: 1, borderTopColor: 'rgba(42,60,112,0.6)', gap: 6 },
  toast: { position: 'absolute', alignSelf: 'center', zIndex: 60, flexDirection: 'row', alignItems: 'center', gap: 8, paddingHorizontal: 16, paddingVertical: 12, borderRadius: 8, backgroundColor: C.green },
  toastText: { color: '#06210f', fontFamily: F.s, fontSize: 15 },
});
