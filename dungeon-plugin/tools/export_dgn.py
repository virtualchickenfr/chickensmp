"""Exportiert ein generiertes Dungeon-Volumen (vol.npy + palette.json + markers.json) als Plugin-Ressource.
Format (gzip): 'DGN1', int W,H,L, int n, n x UTF(state), dann RLE-Paare (varint run, varint id)
in Index-Reihenfolge x + z*W + y*W*L. Blocknamen auf 1.21.11 umgeschrieben (chain -> iron_chain)."""
import numpy as np, json, gzip, struct, sys, shutil
src, name, out = sys.argv[1], sys.argv[2], sys.argv[3]
v = np.load(f"{src}/vol.npy"); pal = json.load(open(f"{src}/palette.json"))
RENAME = {"minecraft:chain": "minecraft:iron_chain"}
def fix(s):
    base = s.split("[")[0]
    return RENAME.get(base, base) + (s[len(base):])
pal = [fix(s) for s in pal]
W, H, L = v.shape
flat = np.ascontiguousarray(v.transpose(1, 2, 0)).ravel()  # y,z,x  -> x + z*W + y*W*L
def varint(n):
    b = bytearray()
    while True:
        t = n & 0x7F; n >>= 7
        if n: b.append(t | 0x80)
        else: b.append(t); return bytes(b)
change = np.nonzero(np.diff(flat))[0] + 1
starts = np.concatenate([[0], change]); ends = np.concatenate([change, [len(flat)]])
body = bytearray()
for s, e in zip(starts, ends):
    body += varint(int(e - s)); body += varint(int(flat[s]))
head = bytearray(b"DGN1") + struct.pack(">iiii", W, H, L, len(pal))
for s in pal:
    enc = s.encode(); head += struct.pack(">H", len(enc)) + enc
with gzip.open(f"{out}/{name}.dgn", "wb", 9) as f: f.write(bytes(head + body))
shutil.copy(f"{src}/markers.json", f"{out}/{name}.json")
print(name, W, H, L, len(pal), "runs", len(starts))
