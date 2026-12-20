// Maps vanilla colour codes in plugin texts to the EconomyCore palette (skill "economysmp-plugins").
// Rank colours / hex codes are left alone. Only lines that look like text values are touched.
const LEGACY = { a: '00FC00', 2: '00FC00', e: 'FCE300', 6: 'FCE300', b: '00A4FC', 9: '00A4FC', 3: '00A4FC', 4: 'FC0000' };
const MINI = { green: '00FC00', dark_green: '00FC00', yellow: 'FCE300', gold: 'FCE300', aqua: '00A4FC', blue: '00A4FC', dark_aqua: '00A4FC', dark_red: 'FC0000' };
// keys whose values are colour pickers / rank styles / player choices, not texts
const SKIP_KEY = /(^colou?r$|frame-colou?rs|rarit|colou?rs\b|gradients?|palette|styles?|rank|prefix-colou?r|glow)/i;

export function recolorText(src) {
  let n = 0;
  const out = [];
  let skipIndent = -1;
  for (const line of src.split('\n')) {
    const ind = line.length - line.trimStart().length;
    if (skipIndent >= 0) {
      if (line.trim() === '' || ind > skipIndent || line.trimStart().startsWith('- ') && ind >= skipIndent) { out.push(line); continue; }
      skipIndent = -1;
    }
    const km = line.match(/^\s*(-\s+)?([\w.\-]+)\s*:/);
    if (km && SKIP_KEY.test(km[2])) {
      if (/:\s*$/.test(line)) skipIndent = ind;
      out.push(line); continue;
    }
    if (line.trimStart().startsWith('#')) { out.push(line); continue; }
    if (/:\s*["']?<[a-z_:#0-9]+>["']?\s*$/i.test(line)) { out.push(line); continue; } // bare MiniMessage opener used as a colour value
    let l = line.replace(/([&§])([a2e69b34])(?![=0-9a-fA-F]{5}|=)/g, (m, p, c) => { n++; return `${p}#${LEGACY[c]}`; });
    l = l.replace(/<(\/?)(dark_green|dark_aqua|dark_red|green|yellow|gold|aqua|blue)>/g, (m, close, name) => { n++; return close ? '</color>' : `<color:#${MINI[name]}>`; });
    out.push(l);
  }
  return { text: out.join('\n'), n };
}

export const SKIP_DIRS = /\/(saves|layouts|data|players?|userdata|playerdata|cache|logs|backups?|lang-cache|libs?|profiles)(\/|$)/i;
export const SKIP_FILES = /^(nicks|uses|hosted|returns|spawners|data|free-rods|lobby-edits|signatures|cooldowns|stats|database|storage|players)\.ya?ml$/i;
