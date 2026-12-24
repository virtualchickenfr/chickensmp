#!/bin/bash
# W H: window; SH=0 without shaders
cd /home/claude/mcs
pgrep -f "Xvfb :99" >/dev/null || (Xvfb :99 -screen 0 1920x1920x24 -nolisten tcp >/tmp/xvfb.log 2>&1 &)
sleep 1
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe LP_NUM_THREADS=2
exec java -Xmx2300M -Dfabric.gameJarPath=/home/claude/mcc/client.jar -Dsodium.checks.issue2561=false -cp "$(cat cp.txt)" net.fabricmc.loader.impl.launch.knot.KnotClient \
  --username Camera --version 1.21.11 --gameDir /home/claude/mcs/game --assetsDir /home/claude/mcc/assets --assetIndex 29 \
  --uuid 5b3c2a1e9f8d4c7b8a6e5d4c3b2a1f0e --accessToken 0 --userType msa --versionType release \
  --width ${W:-1920} --height ${H:-1080} --quickPlayMultiplayer localhost:25599
