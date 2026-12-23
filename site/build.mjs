// node build.mjs [outDir]  ->  static website (English at /, German at /de)
import { build } from 'esbuild';
import fs from 'node:fs'; import path from 'node:path'; import crypto from 'node:crypto'; import { pathToFileURL } from 'node:url';
const here = path.dirname(new URL(import.meta.url).pathname); const out = path.resolve(process.argv[2] || path.join(here, 'dist')); const src = path.join(here, 'src');
const jsx = { jsx: 'automatic', jsxImportSource: 'preact', loader: { '.js': 'jsx' }, nodePaths: [path.join(here, 'node_modules')] };
fs.mkdirSync(out, { recursive: true });
fs.cpSync(path.join(here, 'static'), out, { recursive: true });
const r = await build({ entryPoints: { site: path.join(src, 'client.js'), style: path.join(src, 'style.css') }, bundle: true, splitting: true, format: 'esm', minify: true, target: ['es2022', 'safari16'], outdir: path.join(out, 'assets'), entryNames: '[name]-[hash]', chunkNames: '[name]-[hash]', metafile: true, external: ['/fonts/*', '/img/*'], ...jsx });
const files = Object.keys(r.metafile.outputs); const find = (a, b) => `/assets/${path.basename(files.find((f) => path.basename(f).startsWith(a) && f.endsWith(b)))}`;
const tmp = path.join(here, '.ssr.mjs');
await build({ entryPoints: [path.join(src, 'render.jsx')], bundle: true, format: 'esm', platform: 'node', outfile: tmp, ...jsx });
const { pages, extra } = await import(`${pathToFileURL(tmp)}?${Date.now()}`);
const has = (f) => fs.existsSync(path.join(out, f));
for (const p of pages({ js: find('site', '.js'), css: find('style', '.css'), has })) { const f = path.join(out, p.file); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, p.html); }
for (const [f, s] of Object.entries(extra())) fs.writeFileSync(path.join(out, f), s);
fs.rmSync(tmp);
for (const f of files) console.log(path.basename(f), Math.round(r.metafile.outputs[f].bytes / 1024) + ' KB');
