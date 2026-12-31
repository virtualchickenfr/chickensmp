#!/bin/bash
# client.sh  real 1.21.11 client (software rendering) on display :99, joins the test server as "Cam"
R=/home/claude/art/cl; G=/tmp/mcgame; mkdir -p $G; pgrep Xvfb >/dev/null || (Xvfb :99 -screen 0 ${W:-1600}x${H:-900}x24 >/dev/null 2>&1 &); sleep 1
cat > $G/options.txt <<O
version:4671
renderDistance:8
simulationDistance:5
maxFps:30
enableVsync:false
graphicsMode:1
ao:true
biomeBlendRadius:2
renderClouds:"false"
particles:0
gamma:0.35
fov:0.25
guiScale:2
pauseOnLostFocus:false
onboardAccessibility:false
skipMultiplayerWarning:true
joinedFirstServer:true
tutorialStep:none
hideServerAddress:true
O
cd $G; export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
setsid nohup java -Xmx2G -cp "$(cat $R/cp.txt)" net.minecraft.client.main.Main --username Cam --version 1.21.11 --gameDir $G --assetsDir $R/assets --assetIndex $(cat $R/idx) --uuid 00000000000000000000000000000001 --accessToken 0 --userType legacy --width ${W:-1600} --height ${H:-900} --quickPlayMultiplayer 127.0.0.1:25599 > /tmp/mcgame/out.log 2>&1 < /dev/null &
