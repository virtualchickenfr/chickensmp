"""Rendert Vorschau-Bilder einer generierten Struktur (out/vol.npy + palette.json)."""
import numpy as np, json, subprocess, math, sys, os
from scipy import ndimage
from PIL import Image
from blockinfo import write_table

OUT = os.environ.get("OUT", "../out")
v = np.load(f"{OUT}/vol.npy"); pal = json.load(open(f"{OUT}/palette.json"))
W, H, L = v.shape
v.astype(np.uint16).tofile("/tmp/vol.bin")
unk = write_table(pal, "/tmp/blocks.txt")
if unk: print("unknown blocks:", unk)

# Schnittkarte für die Übersicht: alles über (tiefster Luftblock + 8) wird ausgeblendet
airm = v == 0
anyair = airm.any(axis=1)
low = np.where(anyair, airm.argmax(axis=1), 0)
lowc = np.where(anyair, low + 4, -1).astype(np.int16)
cut = ndimage.maximum_filter(lowc, size=7)
cut.astype(np.int16).tofile("/tmp/cut.bin")

def look(eye, tgt):
    d = np.array(tgt, float) - np.array(eye, float)
    yaw = math.degrees(math.atan2(d[2], d[0])); pitch = math.degrees(math.atan2(d[1], math.hypot(d[0], d[2])))
    return yaw, pitch

def render(name, eye, tgt=None, ortho=False, yaw=0, pitch=0, fov=75, w=1280, h=720, ss=2, amb=0.035, fog=80, usecut=False):
    if tgt is not None: yaw, pitch = look(eye, tgt)
    args = ["./render", "/tmp/vol.bin", "/tmp/blocks.txt", str(W), str(H), str(L), "o" if ortho else "p",
            *map(str, eye), str(yaw), str(pitch), str(fov), str(w), str(h), str(ss), str(amb), str(fog), f"/tmp/{name}.ppm"]
    if usecut: args.append("/tmp/cut.bin")
    subprocess.run(args, check=True)
    Image.open(f"/tmp/{name}.ppm").save(f"{OUT}/{name}.png")
    return f"{OUT}/{name}.png"

if __name__ == "__main__":
    views = json.load(open(sys.argv[1])) if len(sys.argv) > 1 else []
    for vw in views:
        print(render(**vw))
