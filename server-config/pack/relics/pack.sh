#!/bin/bash
# test pack = newest pack of plugin-dist + relics
set -e; cd /home/claude/relics; rm -rf tp; mkdir tp; cd tp; unzip -q /tmp/pdn/pack-2026-12-22c.zip; cp -r ../assets/chickensmp assets/
[ -z "$NOATLAS" ] && mkdir -p assets/minecraft/atlases && echo '{"sources":[{"type":"minecraft:directory","source":"boss","prefix":"boss/"}]}' > assets/minecraft/atlases/items.json
rm -f ../csmp.zip; zip -q -X -r ../csmp.zip .; cp ../csmp.zip /home/claude/mcc/game/resourcepacks/csmp.zip; ls -la ../csmp.zip
