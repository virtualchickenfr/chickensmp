#!/bin/bash
# up.sh [W H] : (re)start studio server + recording client
pkill -f KnotClient; pkill -f bots.js; python3 -c "f=open('/dev/shm/stu.bin','r+b'); f.write(bytes(24))"; sleep 1; echo stop >> /home/claude/srv-studio/server.in; for i in $(seq 1 40); do pgrep -f 'paper.jar' >/dev/null || break; sleep 1; done; pkill -9 -f 'paper.jar'; pkill -f 'tail -f server.in'; sleep 1; : > /home/claude/srv-studio/server.in
tar -C /home/claude/srv-aura -cf - Spawn | tar -C /home/claude/srv-studio -xf -
cd /home/claude/srv-studio && ./start.sh; cd /home/claude/mcs; (W=${1:-1920} H=${2:-1080} nohup ./run.sh > /tmp/mcs.log 2>&1 &)
for i in $(seq 1 60); do grep -q "Camera joined" /home/claude/srv-studio/server.log && break; sleep 2; done; sleep ${3:-12}; grep -c "Camera joined" /home/claude/srv-studio/server.log; grep -i "mixin apply\|InvalidInjection\|stu\.\|crash" /tmp/mcs.log | head -5
python3 - <<'P'
import sys; sys.path.insert(0,'/home/claude/studio')
from film import *
cmd('stu load Spawn -187 425 8','stu tpp Spawn Camera -187 -45 425 270 0','stu snow load plugins/ChickenSMPWinter/undo.txt'); time.sleep(20)
P
