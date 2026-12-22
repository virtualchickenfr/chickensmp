cd /home/claude/gui; rm -rf pack && cp -r live pack && python3 build.py pack && python3 "${REPO:-/home/claude/chickensmp-app}/server-config/pack/pillars/build.py" pack && mkdir -p pack/assets/minecraft/atlases && echo '{"sources":[{"type":"minecraft:directory","source":"boss","prefix":"boss/"}]}' > pack/assets/minecraft/atlases/items.json && python3 -c "
import json
p='/home/claude/gui/pack/pack.mcmeta';m=json.load(open(p));m['pack']['description']='ChickenSMP';json.dump(m,open(p,'w'))"
cd pack && find . -exec touch -d '2026-12-22 12:00' {} + && rm -f ../new.zip && find . -type f | sort | sed 's|^\./||' | zip -q -X -9 ../new.zip -@ && sha1sum ../new.zip
