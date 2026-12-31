#!/bin/bash
# all.sh view ...  generate, build the world, start server + client, take pictures -> /tmp/s2/r.png
cd "$(dirname "$0")"; pkill -f client.main.Mai[n]; python3 gen.py || exit 1; ./srv.sh stop; rm -rf /tmp/srv/afk2 /tmp/srv/world/playerdata; ./mkworld.sh; ./srv.sh start >/dev/null; ./srv.sh cmd "spawnbuild all" 15 1
echo "difficulty peaceful
defaultgamemode spectator
execute in minecraft:afk2 run time set ${T:-14700}" >> /tmp/srv/in; ./client.sh; for i in $(seq 40); do grep -q "Cam joined" /tmp/srv/out.log && break; sleep 2; done; sleep 6
echo "execute in minecraft:afk2 run tp Cam 0 80 0" >> /tmp/srv/in; sleep 30; python3 pics.py --first "$@"; python3 rsheet.py "$@"
