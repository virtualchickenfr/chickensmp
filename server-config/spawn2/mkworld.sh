#!/bin/bash
# makes the world folder Spawn2 with the local studio server, then tests it on another server without our generator
pkill -f KnotClient; echo stop >> /home/claude/srv-studio/server.in; for i in $(seq 1 40); do pgrep -f 'paper.jar' >/dev/null || break; sleep 1; done; pkill -9 -f 'paper.jar'; pkill -f 'tail -f server.in'; sleep 1
cp /home/claude/spawn2/plugin/target/SpawnBuild.jar /home/claude/srv-studio/plugins/SpawnBuild.jar
cd /home/claude/srv-studio; rm -rf Spawn2; ./start.sh; ./cmd.sh "spawnbuild all" 1; for i in $(seq 1 120); do grep -aq "Spawn2 ready" server.log && break; sleep 2; done; grep -a "Spawn2 ready\|Unknown block" server.log | tail -5
echo "save-all flush" >> server.in; sleep 6; echo stop >> server.in; for i in $(seq 1 60); do pgrep -f 'paper.jar' >/dev/null || break; sleep 1; done; pkill -f 'tail -f server.in'
du -sh Spawn2; find Spawn2 -type f | head -30
cd /home/claude/srv-studio; rm -f /tmp/spawn2-world.zip; zip -qr /tmp/spawn2-world.zip Spawn2 -x 'Spawn2/uid.dat' 'Spawn2/session.lock' 'Spawn2/level.dat_old' 'Spawn2/data/raids.dat'; ls -la /tmp/spawn2-world.zip; echo WORLD DONE
