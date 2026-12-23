// The 13 relics as real 3D models: the same geometry and textures as in the resource pack (made by site/tools/relics.py).
import { AmbientLight, BufferAttribute, BufferGeometry, DirectionalLight, DoubleSide, Group, Mesh, MeshStandardMaterial, NearestFilter, PerspectiveCamera, PMREMGenerator, Scene, SRGBColorSpace, TextureLoader, WebGLRenderer, NeutralToneMapping, LinearFilter } from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';
import { BOSSES, RELICS } from './data.js';
import { make } from './i18n.js';
import { track } from './track.js';

const POSE = { warden_horns: [0.25, 0], frostfang_crown: [0.25, 0], voidstring: [0, 0.3] };

export function start(root) {
  const q = (s) => root.querySelector(s); const t = make(root.dataset.lang); const lang = root.dataset.lang;
  const turn = q('[data-turn]'); const canvas = q('[data-turn] canvas'); const img = q('[data-r="img"]'); const btns = [...root.querySelectorAll('[data-relic]')];
  let i = RELICS.findIndex((r) => r.id === 'emberreaper'); let gl = null; const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;

  function paint() {
    const r = RELICS[i]; q('[data-r="name"]').textContent = r.name; q('[data-r="txt"]').textContent = r[lang]; const rar = q('[data-r="rar"]'); rar.textContent = t(r.rarity); rar.className = `rar ${r.rarity}`;
    q('[data-r="from"]').textContent = r.from === 'any' ? t('relAny') : BOSSES.find((b) => b.id === r.from).name; q('[data-r="cd"]').textContent = t('relSec', { n: r.cd }); root.dataset.from = r.from;
    img.src = `/img/relics/${r.id}.webp`; img.alt = r.name; btns.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.relic === r.id)));
  }
  const go = (n, user) => { const prev = i; i = (n + RELICS.length) % RELICS.length; if (i === prev) return; paint(); if (gl) gl.show(RELICS[i].id, n > prev ? 1 : -1); if (user) { track('relic'); const b = btns[i]; const l = b.closest('ul'); if (l.scrollWidth > l.clientWidth) l.scrollTo({ left: b.parentElement.offsetLeft - l.clientWidth / 2 + 40, behavior: 'smooth' }); } };
  root.addEventListener('click', (e) => { const b = e.target.closest('[data-relic]'); if (b) go(RELICS.findIndex((r) => r.id === b.dataset.relic), true); const s = e.target.closest('[data-step]'); if (s) go(i + Number(s.dataset.step), true); });
  document.addEventListener('click', (e) => { const a = e.target.closest('[data-relic-go]'); if (a) go(RELICS.findIndex((r) => r.id === a.dataset.relicGo)); });
  root.dataset.from = RELICS[i].from;

  try { gl = view(turn, canvas, calm); } catch { return; } // no WebGL: the pictures stay
  gl.show(RELICS[i].id, 1).then(() => turn.classList.add('gl'));
}

function view(box, canvas, calm) {
  const R = new WebGLRenderer({ canvas, antialias: true, alpha: true, powerPreference: 'high-performance' }); R.outputColorSpace = SRGBColorSpace; R.toneMapping = NeutralToneMapping; R.toneMappingExposure = 1.1;
  const scene = new Scene(); const pm = new PMREMGenerator(R); scene.environment = pm.fromScene(new RoomEnvironment(), .04).texture; scene.environmentIntensity = .75; pm.dispose();
  const cam = new PerspectiveCamera(28, 1, .1, 50); cam.position.set(0, 0, 7.2);
  const key = new DirectionalLight(0xffffff, 2.6); key.position.set(3, 4, 5); const rim = new DirectionalLight(0x9fd0ff, 2.2); rim.position.set(-4, 2, -3); scene.add(key, rim, new AmbientLight(0xffffff, .35));
  const pivot = new Group(); scene.add(pivot); const cache = new Map(); const loader = new TextureLoader();
  const tex = async (u) => { const x = await loader.loadAsync(u); x.colorSpace = SRGBColorSpace; x.magFilter = NearestFilter; x.minFilter = LinearFilter; x.generateMipmaps = false; x.flipY = false; return x; };
  async function load(id) {
    if (cache.has(id)) return cache.get(id);
    const p = (async () => {
      const [buf, map, glow] = await Promise.all([fetch(`/relics/${id}.bin`).then((r) => r.arrayBuffer()), tex(`/relics/${id}.png`), tex(`/relics/${id}-glow.png`)]);
      const n = new DataView(buf).getUint32(0, true); const pos = new Int16Array(buf, 4, n * 3); const uv = new Uint16Array(buf, 4 + n * 6, n * 2); const o = 4 + n * 10; const nor = new Int8Array(buf, o + ((4 - (o % 4)) % 4), n * 3);
      const P = new Float32Array(n * 3); for (let k = 0; k < P.length; k++) P[k] = pos[k] / 64 / 16;
      const idx = new Uint16Array((n / 4) * 6); for (let k = 0, j = 0; k < n; k += 4) { idx[j++] = k; idx[j++] = k + 1; idx[j++] = k + 2; idx[j++] = k; idx[j++] = k + 2; idx[j++] = k + 3; }
      const g = new BufferGeometry(); g.setAttribute('position', new BufferAttribute(P, 3)); g.setAttribute('uv', new BufferAttribute(uv, 2, true)); g.setAttribute('normal', new BufferAttribute(nor, 3, true)); g.setIndex(new BufferAttribute(idx, 1)); g.computeBoundingSphere();
      const m = new Mesh(g, new MeshStandardMaterial({ map, emissiveMap: glow, emissive: 0xffffff, emissiveIntensity: .75, roughness: .42, metalness: .25, side: DoubleSide, alphaTest: .5 }));
      const s = 1.52 / g.boundingSphere.radius; m.scale.setScalar(s); m.rotation.z = ['warden_horns', 'frostfang_crown'].includes(id) ? 0 : id === 'voidstring' ? -.25 : -.5; const w = new Group(); w.add(m); w.rotation.x = (POSE[id] || [0, 0])[0]; return w;
    })();
    cache.set(id, p); return p;
  }
  let yaw = -.5, tilt = .08, vy = 0, drag = null, now = null, want = '', inT = 1, dir = 1, vis = false, raf = 0, last = 0;
  const size = () => { const w = box.clientWidth, h = box.clientHeight; if (!w || !h) return; R.setPixelRatio(Math.min(2, devicePixelRatio || 1)); R.setSize(w, h, false); cam.aspect = w / h; cam.position.z = w / h < 1 ? 7.2 / (w / h) * .92 : 7.2; cam.updateProjectionMatrix(); draw(); };
  const draw = () => { const e = 1 - (1 - inT) ** 4; pivot.rotation.set(tilt, yaw + (1 - e) * dir * 2.6, 0); pivot.scale.setScalar(.6 + .4 * e); pivot.position.y = calm ? 0 : Math.sin(last / 1100) * .05; R.render(scene, cam); };
  function tick(ts) { if (!vis) return; raf = requestAnimationFrame(tick); const dt = Math.min(.05, (ts - last) / 1000 || 0); last = ts; if (inT < 1) inT = Math.min(1, inT + dt / .8); if (!drag) { yaw += vy * dt; vy *= Math.exp(-dt * 2.2); if (!calm) yaw += dt * .32; tilt += (.08 - tilt) * Math.min(1, dt * 1.6); } draw(); }
  box.addEventListener('pointerdown', (e) => { drag = { x: e.clientX, y: e.clientY, t: performance.now() }; box.setPointerCapture(e.pointerId); box.classList.add('held'); });
  box.addEventListener('pointermove', (e) => { if (!drag) return; const dx = e.clientX - drag.x, dy = e.clientY - drag.y, n = performance.now(); yaw += dx * .009; tilt = Math.max(-.9, Math.min(.9, tilt + dy * .006)); vy = (dx * .009) / Math.max(.008, (n - drag.t) / 1000) * .6; drag = { x: e.clientX, y: e.clientY, t: n }; if (calm) draw(); });
  const up = () => { drag = null; box.classList.remove('held'); }; box.addEventListener('pointerup', up); box.addEventListener('pointercancel', up);
  new ResizeObserver(size).observe(box);
  new IntersectionObserver(([e]) => { vis = e.isIntersecting; cancelAnimationFrame(raf); if (vis) { last = performance.now(); raf = requestAnimationFrame(tick); } }).observe(box);
  return { async show(id, d) { want = id; const m = await load(id); if (want !== id) return; if (now) pivot.remove(now); now = m; pivot.add(m); dir = d; inT = calm ? 1 : 0; if (calm) draw(); } };
}
