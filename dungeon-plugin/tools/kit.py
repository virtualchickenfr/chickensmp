"""CaveKit – kleines Bau-Toolkit: Noise, Block-Volumen mit Palette, Sponge-.schem-Export."""
import numpy as np
from scipy import ndimage
import gzip, struct, json


def fbm(shape, scale, octaves=4, seed=0, persistence=0.5):
    """Glattes fraktales Noise (Std ~1) per kubischer Interpolation zufälliger Gitter."""
    out = np.zeros(shape, np.float32)
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        s = max(scale / (2 ** o), 1.5)
        gs = [int(np.ceil(n / s)) + 4 for n in shape]
        g = np.random.default_rng(seed * 101 + o).standard_normal(gs).astype(np.float32)
        z = ndimage.zoom(g, s, order=3, prefilter=False)
        sl = tuple(slice(2, 2 + n) for n in shape)
        z = z[sl]
        if z.shape != tuple(shape):
            z = np.pad(z, [(0, n - m) for n, m in zip(shape, z.shape)], mode="edge")
        out += amp * z
        tot += amp
        amp *= persistence
    out /= tot
    out /= out.std() + 1e-6
    return out


class Volume:
    def __init__(self, W, H, L):
        self.W, self.H, self.L = W, H, L
        self.palette = ["minecraft:air"]
        self.index = {"minecraft:air": 0}
        self.v = np.zeros((W, H, L), np.uint16)

    def id(self, state):
        if not state.startswith("minecraft:"):
            state = "minecraft:" + state
        if state not in self.index:
            self.index[state] = len(self.palette)
            self.palette.append(state)
        return self.index[state]

    def set(self, mask, state):
        self.v[mask] = self.id(state)

    def put(self, x, y, z, state):
        if 0 <= x < self.W and 0 <= y < self.H and 0 <= z < self.L:
            self.v[x, y, z] = self.id(state)

    def get(self, x, y, z):
        if 0 <= x < self.W and 0 <= y < self.H and 0 <= z < self.L:
            return self.palette[self.v[x, y, z]]
        return "minecraft:stone"

    # ---------- Export ----------
    def compact(self):
        used = np.unique(self.v)
        remap = np.zeros(len(self.palette), np.uint16)
        newpal = []
        for i, u in enumerate(used):
            remap[u] = i
            newpal.append(self.palette[u])
        self.v = remap[self.v]
        self.palette = newpal
        self.index = {s: i for i, s in enumerate(newpal)}

    def save_schem(self, path, data_version=3953, offset=(0, 0, 0)):
        """Sponge Schematic v2 (WorldEdit/FAWE, 1.13+)."""
        import nbtlib
        from nbtlib.tag import Compound, Int, Short, ByteArray, IntArray, String
        self.compact()
        ids = np.ascontiguousarray(self.v.transpose(1, 2, 0)).ravel().astype(np.uint32)  # y,z,x
        # Varint-Encoding (Palette < 16384 -> max 2 Bytes)
        assert len(self.palette) < 16384
        big = ids >= 128
        nbytes = np.where(big, 2, 1)
        out = np.zeros(int(nbytes.sum()), np.uint8)
        pos = np.concatenate([[0], np.cumsum(nbytes)[:-1]])
        out[pos] = np.where(big, (ids & 0x7F) | 0x80, ids).astype(np.uint8)
        bp = pos[big] + 1
        out[bp] = (ids[big] >> 7).astype(np.uint8)
        pal = Compound({s: Int(i) for i, s in enumerate(self.palette)})
        root = Compound({
            "Version": Int(2),
            "DataVersion": Int(data_version),
            "Width": Short(self.W), "Height": Short(self.H), "Length": Short(self.L),
            "Offset": IntArray(list(offset)),
            "PaletteMax": Int(len(self.palette)),
            "Palette": pal,
            "BlockData": ByteArray(out.view(np.int8)),
            "BlockEntities": nbtlib.tag.List[Compound]([]),
            "Metadata": Compound({"WEOffsetX": Int(0), "WEOffsetY": Int(0), "WEOffsetZ": Int(0)}),
        })
        f = nbtlib.File(root, root_name="Schematic")
        f.save(path, gzipped=True)


def load_schem(path):
    import nbtlib
    f = nbtlib.load(path)
    W, H, L = int(f["Width"]), int(f["Height"]), int(f["Length"])
    pal = {int(v): k for k, v in f["Palette"].items()}
    data = np.array(f["BlockData"], np.int8).view(np.uint8)
    ids = []
    i = 0
    vals = np.zeros(W * H * L, np.uint32)
    n = 0
    # varint decode (vektorisiert für 1-2 Byte)
    cont = (data & 0x80) != 0
    starts = np.ones(len(data), bool)
    starts[1:] = ~cont[:-1]
    st = np.nonzero(starts)[0]
    v = (data[st] & 0x7F).astype(np.uint32)
    two = cont[st]
    v[two] |= data[st[two] + 1].astype(np.uint32) << 7
    assert len(v) == W * H * L, (len(v), W * H * L)
    arr = v.reshape(H, L, W).transpose(2, 0, 1)
    return arr, [pal[i] for i in range(len(pal))]
