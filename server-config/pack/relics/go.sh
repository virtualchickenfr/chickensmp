#!/bin/bash
# go.sh out.png name[:view] ... : build the named items and render them
cd /home/claude/chickensmp-app/server-config/pack/relics; o=$1; shift
python3 build.py /home/claude/relics/assets $(for a in "$@"; do echo ${a%%:*} | tr '+' '\n' | sed 's/@.*//'; done | sort -u) || exit 1
mkdir -p /home/claude/relics/out; ln -sfn /home/claude/relics/assets/chickensmp/models/relic /home/claude/relics/out/models; ln -sfn /home/claude/relics/assets/chickensmp/textures/item/relic /home/claude/relics/out/textures
python3 /home/claude/relics/shot.py $o "$@"
