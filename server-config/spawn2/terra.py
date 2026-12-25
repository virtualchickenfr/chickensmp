"""terrain with a cache (terrain.py takes 40 s)"""
import os, pickle, numpy as np, base
from base import *
_c = '/home/claude/spawn2/out/terrain.pkl'; _s = [f'/home/claude/spawn2/{q}' for q in ('terrain.py',)]
_n = ['X', 'Z', 'RR', 'EDGE', 'WALL', 'INN', 'DW', 'HT', 'WAT', 'DEP', 'RICE', 'ONSEN', 'LAKE', 'MOAT', 'RIVER', 'RIV2', 'BROOK', 'isl', 'mt', 'n1', 'n2', 'n3', 'n4', 'BOT', 'PAG', 'MX', 'MZ', 'TER', 'mpd', 'led', 'MP', 'LX', 'LZ', 'LH', 'FX', 'FH', 'SPR', 'hf', 'steep', 'rib', 'SITES', 'SY']
if not (os.path.exists(_c) and os.path.getmtime(_c) > max(map(os.path.getmtime, _s))):
    import terrain; pickle.dump(({k: getattr(terrain, k) for k in _n}, V.v, V.palette), open(_c, 'wb'))
_d, _v, _p = pickle.load(open(_c, 'rb')); globals().update(_d)
V.v = _v; V.palette = _p; V.index = {s: i for i, s in enumerate(_p)}
base.R = np.random.default_rng(77)
from terrain_fn import *
