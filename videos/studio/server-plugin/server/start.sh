#!/bin/bash
cd /home/claude/srv-studio
: > server.in
rm -f server.log
(tail -f server.in | java -Xmx1500M -XX:+UseSerialGC -jar paper.jar --nogui > server.log 2>&1 &)
for i in $(seq 1 120); do grep -q 'Done (' server.log && break; sleep 2; done
grep -q 'Done (' server.log && echo STARTED || echo FAILED
