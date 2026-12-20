"""Builds the small extra resource pack with the dungeon GUI screens (sent by the plugin on join, on top of the main pack).
Font files of the same id from several packs are merged by the client, so this pack only adds 5 glyphs to minecraft:default.
usage: python3 build_gui_pack.py <pack_dir from gui_textures.py> <out.zip>"""
import sys, os, json, zipfile, hashlib
src, out = sys.argv[1], sys.argv[2]
prov = json.load(open(os.path.join(src, 'providers.json')))
files = {
    'pack.mcmeta': json.dumps({"pack": {"description": "§6ChickenSMP §7- dungeon screens + bosses", "min_format": 75, "max_format": 99}}, indent=1).encode(),
    'assets/minecraft/font/default.json': json.dumps({"providers": prov}, indent=1).encode(),
}
tex = os.path.join(src, 'assets/minecraft/textures/font/chickensmp_dungeons')
for n in sorted(os.listdir(tex)):
    files['assets/minecraft/textures/font/chickensmp_dungeons/' + n] = open(os.path.join(tex, n), 'rb').read()
cs = os.path.join(src, 'assets/chickensmp')
for root, _, names in os.walk(cs):
    for n in names:
        fp = os.path.join(root, n)
        files[os.path.relpath(fp, src).replace(os.sep, '/')] = open(fp, 'rb').read()
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in sorted(files):
        zi = zipfile.ZipInfo(name, date_time=(2026, 1, 1, 0, 0, 0)); zi.compress_type = zipfile.ZIP_DEFLATED
        z.writestr(zi, files[name])
print(out, os.path.getsize(out), hashlib.sha1(open(out, 'rb').read()).hexdigest())
