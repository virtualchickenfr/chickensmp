#!/bin/bash
for S in A B; do cd /home/claude/srv-core$S; pkill -f paper.jar; sleep 2; ./start.sh; sleep 5; timeout 900 node /home/claude/core/cmp.js $S; sleep 2; echo stop >> server.in; for i in $(seq 1 40); do pgrep -f paper.jar >/dev/null || break; sleep 1; done; sed 's/\x1b\[[0-9;]*m//g' server.log > /tmp/log-$S.txt; done
echo ALLE FERTIG
