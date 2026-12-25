#!/bin/bash
# server + shader client for pictures of the world Spawn2 (already made)
cd /home/claude/srv-studio; sed -i 's/^renderDistance:.*/renderDistance:24/' /home/claude/mcs/game/options.txt; ./start.sh; ./cmd.sh "spawnbuild" 6
python3 -c "f=open('/dev/shm/stu.bin','r+b'); f.write(bytes(24))"
cd /home/claude/mcs; (W=1920 H=1080 setsid nohup ./run.sh > /tmp/mcs.log 2>&1 < /dev/null &)
for i in $(seq 1 90); do grep -aq "Camera joined" /home/claude/srv-studio/server.log && break; sleep 2; done; sleep 12; echo CLIENT UP
cd /home/claude/spawn2; python3 mc.py mc3 2500 over pvp sumo rice mount bamboo camp pagoda; echo PICS DONE
