import sys
from base import *
T = sys.modules["terra"]; HT = T.HT; WAT = T.WAT; isl = T.isl
def h(x, z): return int(HT[int(x) + C, int(z) + C]) if 0 <= int(x) + C < W and 0 <= int(z) + C < L else -99
def wet(x, z): return WAT[int(x) + C, int(z) + C] > -90
def on(x, z): return 0 <= int(x) + C < W and 0 <= int(z) + C < L and isl[int(x) + C, int(z) + C]
OCC = np.zeros((W, L), bool)     # places taken by buildings and paths
def occ(x0, x1, z0, z1): OCC[int(x0) + C:int(x1) + C + 1, int(z0) + C:int(z1) + C + 1] = True
def spline(pts, n=600):
    from scipy.interpolate import splprep, splev
    p = np.array(pts, float).T; t, _ = splprep(p, s=0, k=min(3, len(pts) - 1)); return np.array(splev(np.linspace(0, 1, n), t)).T
