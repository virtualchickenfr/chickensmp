#!/bin/bash
# srv.sh start|stop|cmd "<command>"  local Paper test server
S=${SRV:-/tmp/srv}; cd $S
case $1 in
 stop) pgrep -f "[p]aper.jar" >/dev/null || exit 0; echo stop >> in; for i in $(seq 40); do pgrep -f "[p]aper.jar" >/dev/null || break; sleep 1; done; pkill -9 -f "[p]aper.jar"; pkill -f "tail -f /dev/nul[l]"; true;;
 start) rm -f in out.log; mkfifo in; (tail -f /dev/null > in &) ; setsid nohup java -Xmx2500M -jar paper.jar nogui < in > out.log 2>&1 & 
   for i in $(seq 90); do grep -q 'Done (' $S/out.log 2>/dev/null && break; sleep 2; done; tail -2 $S/out.log;;
 cmd) echo "$2" >> in; sleep ${3:-1}; tail -${4:-2} out.log;;
esac
