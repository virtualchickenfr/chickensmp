#!/bin/bash
# job queue: put scripts into /tmp/q/NN-name.job, they run one after another
cd /home/claude/studio
while true; do j=$(ls /tmp/q/*.job 2>/dev/null | head -1); if [ -n "$j" ]; then b=$(basename $j .job); echo "$(date +%T) start $b" >> /tmp/q/log; bash $j > /tmp/q/done/$b.log 2>&1; mv $j /tmp/q/done/; echo "$(date +%T) done $b" >> /tmp/q/log; else sleep 1; fi; done
