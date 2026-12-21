// LuckPerms rebuild for ChickenSMP – runs in the PenguHost panel tab (built-in browser).
// Needs the page helpers api() and cmd() (console websocket) from the panel session.
//
// What it does:
//   1. lp export (backup with users)            -> plugins/LuckPerms/rebuild-before-<ts>.json.gz
//   2. reads that export (gzip, in the browser)
//   3. builds the command list: every group is deleted and created again with exactly the same
//      nodes (permissions incl. value/expiry/context, parents, prefix/suffix, meta, weight, displayname),
//      tracks are recreated in the same order. Old empty groups (+, core, supreme) are dropped.
//      Users keep their group.<name> nodes, so everybody gets his rank back automatically.
//   4. runs the commands one per second (LuckPerms drops faster edits)
//   5. exports again (rebuild-after-<ts>) and compares group nodes before/after
//
// Usage in the panel tab:   await LPR.plan()   -> shows the commands (no changes)
//                           await LPR.run()    -> does everything
window.LPR = (() => {
  const DROP = ['+', 'core', 'supreme'];          // old groups without members
  const sleep = ms => new Promise(r => setTimeout(r, ms));
  const ts = () => new Date().toISOString().slice(0, 16).replace(/[:T]/g, '-');

  async function exportFile(name) {
    await cmd(`lp export ${name}`, 4000);
    for (let i = 0; i < 30; i++) {
      const l = JSON.parse(await api('/files/list?directory=%2Fplugins%2FLuckPerms')).data.map(x => x.attributes.name);
      if (l.includes(name + '.json.gz')) break;
      await sleep(1000);
    }
    const u = JSON.parse(await api('/files/download?file=' + encodeURIComponent(`/plugins/LuckPerms/${name}.json.gz`))).attributes.url;
    const buf = await (await fetch(u)).arrayBuffer();
    const txt = await new Response(new Blob([buf]).stream().pipeThrough(new DecompressionStream('gzip'))).text();
    return JSON.parse(txt);
  }

  const q = s => /[\s"'&#§]/.test(s) ? '"' + String(s).replace(/"/g, '\\"') + '"' : String(s);
  function ctx(n) {
    const c = n.context || {}; const out = [];
    for (const [k, v] of Object.entries(c)) for (const x of [].concat(v)) out.push(`${k}=${x}`);
    return out.join(' ');
  }
  function exp(n) {
    if (!n.expiry) return '';
    const s = n.expiry - Math.floor(Date.now() / 1000);
    return s > 60 ? `${s}s` : null; // null = already expired, skip
  }

  function nodeCmds(g, nodes) {
    const out = [];
    for (const n of nodes) {
      const e = exp(n); if (e === null) continue;
      const c = ctx(n); const tail = (c ? ' ' + c : '');
      const k = n.key;
      if (k.startsWith('weight.')) continue;                       // set via setweight
      if (k.startsWith('displayname.')) continue;                  // set via setdisplayname
      if (k.startsWith('group.')) {
        const p = k.slice(6); if (DROP.includes(p)) continue;
        out.push(e ? `lp group ${g} parent addtemp ${p} ${e} accumulate${tail}` : `lp group ${g} parent add ${p}${tail}`);
      } else if (k.startsWith('prefix.') || k.startsWith('suffix.')) {
        const [type, pr, ...rest] = k.split('.'); const v = rest.join('.');
        out.push(e ? `lp group ${g} meta add${type}temp ${pr} ${q(v)} ${e}${tail}` : `lp group ${g} meta add${type} ${pr} ${q(v)}${tail}`);
      } else if (k.startsWith('meta.')) {
        const i = k.indexOf('.', 5); const mk = k.slice(5, i); const mv = k.slice(i + 1);
        out.push(e ? `lp group ${g} meta settemp ${mk} ${q(mv)} ${e}${tail}` : `lp group ${g} meta set ${mk} ${q(mv)}${tail}`);
      } else {
        const v = n.value === false ? 'false' : 'true';
        out.push(e ? `lp group ${g} permission settemp ${q(k)} ${v} ${e}${tail}` : `lp group ${g} permission set ${q(k)} ${v}${tail}`);
      }
    }
    return out;
  }

  function build(data) {
    const groups = data.groups || {};
    const names = Object.keys(groups).filter(g => !DROP.includes(g));
    const cmds = [];
    // tracks first away (they reference groups)
    for (const t of Object.keys(data.tracks || {})) cmds.push(`lp deletetrack ${t}`);
    for (const g of names) {
      const nodes = groups[g].nodes || [];
      const w = (nodes.find(n => n.key.startsWith('weight.')) || {}).key;
      const dn = (nodes.find(n => n.key.startsWith('displayname.')) || {}).key;
      if (g === 'default') cmds.push('lp group default permission clear');
      else { cmds.push(`lp deletegroup ${g}`); cmds.push(`lp creategroup ${g}`); }
      if (w) cmds.push(`lp group ${g} setweight ${w.slice(7)}`);
      if (dn) cmds.push(`lp group ${g} setdisplayname ${q(dn.slice(12))}`);
      cmds.push(...nodeCmds(g, nodes));
    }
    for (const g of DROP) if (groups[g]) cmds.push(`lp deletegroup ${g}`);
    for (const [t, v] of Object.entries(data.tracks || {})) {
      cmds.push(`lp createtrack ${t}`);
      for (const g of (v.groups || []).filter(g => !DROP.includes(g))) cmds.push(`lp track ${t} append ${g}`);
    }
    // give everybody his ranks back (if LuckPerms removed them with the group; "already has" is fine)
    for (const [uuid, u] of Object.entries(data.users || {})) {
      for (const n of (u.nodes || [])) {
        if (!n.key.startsWith('group.')) continue;
        const g = n.key.slice(6); if (g === 'default' || DROP.includes(g)) continue;
        const e = exp(n); if (e === null) continue;
        const c = ctx(n);
        cmds.push(e ? `lp user ${uuid} parent addtemp ${g} ${e} accumulate${c ? ' ' + c : ''}` : `lp user ${uuid} parent add ${g}${c ? ' ' + c : ''}`);
      }
      // players who only had an old group get its new name
      for (const n of (u.nodes || [])) {
        const m = { '+': 'hero', core: 'elite', supreme: 'titan' }[n.key.slice(6)];
        if (n.key.startsWith('group.') && m) cmds.push(`lp user ${uuid} parent add ${m}`);
      }
    }
    cmds.push('lp sync');
    return cmds;
  }

  function diff(a, b) {
    const key = n => n.key + '|' + n.value + '|' + JSON.stringify(n.context || {});
    const out = [];
    for (const g of Object.keys(a.groups || {})) {
      if (DROP.includes(g)) continue;
      const A = new Set((a.groups[g].nodes || []).filter(n => !n.expiry).map(key));
      const B = new Set(((b.groups || {})[g] || { nodes: [] }).nodes.filter(n => !n.expiry).map(key));
      const miss = [...A].filter(x => !B.has(x)), extra = [...B].filter(x => !A.has(x));
      if (miss.length || extra.length) out.push({ g, miss, extra });
    }
    return out;
  }

  async function plan() {
    const before = await exportFile('rebuild-plan-' + ts());
    const c = build(before);
    window._lpr = { before, cmds: c };
    return { groups: Object.keys(before.groups).length, users: Object.keys(before.users || {}).length, commands: c.length, first: c.slice(0, 25) };
  }

  async function run() {
    const stamp = ts();
    const before = await exportFile('rebuild-before-' + stamp);
    const c = build(before);
    const log = [];
    for (let i = 0; i < c.length; i++) {
      const r = await cmd(c[i], 1100);
      if (/error|invalid|unknown|could not|does not exist/i.test(r)) log.push(c[i] + ' -> ' + r.split('\n').filter(l => /LP/.test(l)).slice(-1)[0]);
    }
    await sleep(3000);
    const after = await exportFile('rebuild-after-' + stamp);
    const d = diff(before, after);
    window._lpr = { before, after, cmds: c, log, diff: d };
    return { commands: c.length, problems: log.slice(0, 30), groupsWithDifferences: d.map(x => ({ g: x.g, missing: x.miss.slice(0, 8), extra: x.extra.slice(0, 8) })) };
  }

  return { plan, run, build, diff, exportFile };
})();
