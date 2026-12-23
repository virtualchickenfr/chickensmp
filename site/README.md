# Website (store.chickensmp.net)

Own code since 2026-12-23, no longer the web export of the app.

- `npm ci && node build.mjs` writes `dist/`: static pages in English (`/`) and German (`/de`), one small script, the 3D viewer and the account pages are loaded only where they are needed.
- `src/home.jsx`, `src/pages.jsx` pages, `src/i18n.js` all texts (EN/DE), `src/data.js` facts (relics, bosses, effects). Ranks, prices, keys, rules, team and news come from `../src/content.js`, shared with the app.
- `src/const.js` `SALE`: Christmas mode (dates, percent). It switches itself off after `until`; the pictures without Santa hats and the normal prices are used then.
- `src/track.js` + `../backend/api/stats.js`: anonymous counters, shown on `/stats` for the owners.
- `tools/art/*.py`: the key art, path traced with Blender (`bpy`) from the real dungeon volumes, arena and spawn worlds, boss and relic models and player skins. `tools/images.py` grades and exports it, `tools/videos.py` cuts the kill effect clips, `tools/relics.py` exports the 3D relics.
