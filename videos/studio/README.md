# ChickenSMP film studio

Films the real 1.21.11 client with shaders, frame by frame, and edits the shots into TikToks and trailers. How to plan, cut and deliver a video: skill `chickensmp-promo-videos`. This file = what goes where. No Mojang files, mods or shader packs in this repo (public): download them.

| In the repo | Working copy (the scripts have these paths built in) |
|---|---|
| `videos/studio/*.py`, `*.sh`, `bots.js` | `/home/claude/studio/` |
| `edit/*.py` | `/home/claude/vid/edit/` |
| (from the client jar) `textures/font/ascii.png` | `/home/claude/vid/edit/ascii.png` (chat in `t4.py`) |
| `music/*.py` | `/home/claude/vid/mus/` (uses `server-config/pack/music/lib.py`, samples VSCO 2 CE, CC0, in `/tmp/vsco/s`) |
| `site/static/fonts/{hubot-x,mona,digits}.woff2` | `/home/claude/vid/fonts/*.ttf` (convert with fontTools: `f = TTFont(x); f.flavor = None; f.save(y)`) |
| names in `edit/sounds.txt` | `/home/claude/vid/snd/<name>.ogg` (Mojang assets `minecraft/sounds/…`, slashes become `_`) |
| `client-mod/run.sh` | `/home/claude/mcs/run.sh` |
| `client-mod/{build.sh,fabric.mod.json,stu.mixins.json,src}` | `/home/claude/mcs/mod/` (builds `game/mods/stu.jar`) |
| `client-mod/game/*` | `/home/claude/mcs/game/options.txt`, `game/config/iris.properties`, `game/shaderpacks/<pack>.zip.txt` |
| `server-plugin/` | build with `mvn -o package`, jar to `/home/claude/srv-studio/plugins/Studio.jar` |
| `server-plugin/server/*` | `/home/claude/srv-studio/` |

## Client (`/home/claude/mcs`)
- `/home/claude/mcc`: vanilla 1.21.11 `client.jar`, libraries and assets from Mojang (piston-meta manifest).
- `cp.txt`: class path = Fabric loader 0.20.1 + intermediary 1.21.11 + its libraries (maven.fabricmc.net) + the vanilla libraries with Linux natives.
- `game/mods`: Iris 1.10.8, Sodium 0.8.14 (Modrinth, mc1.21.11) + our `stu.jar`; `x/` = the unpacked Iris and Sodium jars (only for compiling).
- `game/shaderpacks`: Complementary Reimagined r5.10.1 (its licence allows videos).
- `game/resourcepacks/csmp.zip`: the live server pack (`https://store.chickensmp.net/pack/…` or ChickenSMPPackHost).
- Xvfb `:99`, Mesa llvmpipe, no graphics card needed.

## Server (`/home/claude/srv-studio`)
Paper 1.21.11 on port 25599, offline mode. `skins.txt` (name, skin value, signature) must be in the server folder, otherwise the Studio plugin stays off: it stops the server between two pictures and must never run on the live server. Plugins: Studio, ChickenSMPDungeons, Duels, Events, KillEffects, Winter, packetevents, Vault. World `Spawn` = copy of the live world Spawn1 (`up.sh` copies it fresh from `/home/claude/srv-aura/Spawn` at every start).
