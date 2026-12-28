#!/bin/bash
# ab.sh A|B  -> startet, prueft, stoppt; Ergebnis /tmp/probe-X.txt, Log /tmp/log-X.txt
S=$1; cd /home/claude/srv-core$S; pkill -f paper.jar; sleep 1
[ "$2" = keep ] || ./start.sh; sleep 8
echo "probe /tmp/probe-$S.txt $(tr '\n' ' ' < /home/claude/core/mods.txt)" >> server.in; sleep 3
echo "cmdfilter dump default" >> server.in; sleep 2
[ "$2" = run ] || { echo stop >> server.in; for i in $(seq 1 30); do pgrep -f paper.jar >/dev/null || break; sleep 1; done; }
sed 's/\x1b\[[0-9;]*m//g' server.log > /tmp/log-$S.txt; cp plugins/ChickenSMPAC-plus/commands-default.txt /tmp/filter-$S.txt; wc -l /tmp/probe-$S.txt /tmp/filter-$S.txt
