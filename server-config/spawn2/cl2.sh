#!/bin/bash
# like cl.sh, with the texts and stand-ins for the NPCs: cl2.sh <sheet> <time> <views…>
if ! pgrep -f KnotClient >/dev/null; then
cd /home/claude/srv-studio; sed -i 's/^renderDistance:.*/renderDistance:14/' /home/claude/mcs/game/options.txt; ./start.sh; ./cmd.sh "spawnbuild" 6
python3 -c "f=open('/dev/shm/stu.bin','r+b'); f.write(bytes(24))"
cd /home/claude/mcs; (W=1920 H=1080 setsid nohup ./run.sh > /tmp/mcs.log 2>&1 < /dev/null &)
for i in $(seq 1 90); do grep -aq "Camera joined" /home/claude/srv-studio/server.log && break; sleep 2; done; sleep 12; echo CLIENT UP; fi
cd /home/claude/srv-studio; echo "execute in minecraft:spawn2 run forceload add -96 -80 96 96" >> server.in; sleep 5; cat /tmp/s2/text.cmds >> server.in; sleep 3; cat /tmp/s2/npc.cmds >> server.in; sleep 3
cd /home/claude/spawn2; python3 mc.py "$@"; echo PICS DONE
