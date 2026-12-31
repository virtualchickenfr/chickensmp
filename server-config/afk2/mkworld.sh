#!/bin/bash
# builds the world folder "afk2" from the generated volume with a local Paper server in $SRV (port 25599, fifo "in", log out.log)
SRV=${SRV:-/tmp/srv}; HERE=$(cd "$(dirname "$0")" && pwd); B=/tmp/afkbuild; rm -rf $B; cp -r $HERE/../spawn2/plugin $B
J=$(find $B -name SpawnBuild.java)
sed -i 's/"Spawn2"/"afk2"/; s/spawn2\.vol\.gz/afk2.vol.gz/; s/minecraft:birch_forest/minecraft:cherry_grove/; s/BIRCH_FOREST/CHERRY_GROVE/g; s/new Location(w, .5, 65, 14.5, 180, 0)/new Location(w, -33.5, 65, .5, -90, -14)/g; s/int r = W \/ 32 + 1;/int r = 6;/; s/w.save(); }/w.save(); } w.setTime(14400); w.setGameRule(GameRule.DO_FIRE_TICK, false); w.setDifficulty(Difficulty.PEACEFUL);/' $J
(cd $B && env -u JAVA_HOME mvn -q package 2>&1 | grep -v "Picked up" | tail -5); cp $B/target/SpawnBuild.jar $SRV/plugins/; mkdir -p $SRV/plugins/SpawnBuild
python3 - $SRV <<'P'
import numpy as np, json, gzip, struct, sys
v = np.load('/home/claude/spawn2/out/vol.npy'); p = json.load(open('/home/claude/spawn2/out/pal.json')); assert p[0] == 'minecraft:air'
with gzip.open(sys.argv[1] + '/plugins/SpawnBuild/afk2.vol.gz', 'wb', 4) as f:
    f.write(struct.pack('>iiii', *v.shape, len(p))); [f.write(struct.pack('>H', len(s.encode())) + s.encode()) for s in p]; f.write(np.ascontiguousarray(v).astype('>u2').tobytes())
P
