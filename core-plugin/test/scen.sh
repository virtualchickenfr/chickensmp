#!/bin/bash
stop(){ sleep 2; echo stop >> server.in; for i in $(seq 1 40); do pgrep -f paper.jar >/dev/null || break; sleep 1; done; }
A=/home/claude/srv-coreA; B=/home/claude/srv-coreB; pkill -f paper.jar; sleep 1
for D in $A $B; do find $D/plugins -mindepth 1 -maxdepth 1 -type d ! -name LuckPerms ! -name .paper-remapped | xargs -r rm -r; rm -rf $D/world*; echo '[]' > $D/ops.json; done
cd $A; ./start.sh; sleep 4; timeout 200 node /home/claude/core/scen.js A 1; cp /tmp/cmp-A.txt /tmp/ph1-A.txt; stop
cd $B; ./start.sh; sleep 4; timeout 200 node /home/claude/core/scen.js B 1; cp /tmp/cmp-B.txt /tmp/ph1-B.txt; stop
# Daten von A nach B (= Umstieg auf den Core)
find $B/plugins -mindepth 1 -maxdepth 1 -type d ! -name .paper-remapped ! -name ChickenSMPCore | xargs -r rm -r; rm -rf $B/world*
for d in $(ls $A/plugins); do [ -d $A/plugins/$d ] && cp -r $A/plugins/$d $B/plugins/; done; cp -r $A/world* $B/; cp $A/ops.json $B/
cd $A; ./start.sh; sleep 4; timeout 200 node /home/claude/core/scen.js A 2; cp /tmp/cmp-A.txt /tmp/ph2-A.txt; stop
cd $B; ./start.sh; sleep 4; timeout 200 node /home/claude/core/scen.js B 2; cp /tmp/cmp-B.txt /tmp/ph2-B.txt; stop
sed 's/\x1b\[[0-9;]*m//g' $A/server.log > /tmp/log-A.txt; sed 's/\x1b\[[0-9;]*m//g' $B/server.log > /tmp/log-B.txt; echo ALLE FERTIG
