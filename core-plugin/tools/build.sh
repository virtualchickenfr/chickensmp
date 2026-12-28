#!/bin/bash
# baut ChickenSMPCore.jar aus Rahmen + Original-Jars
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
D=/home/claude/mainwt/core-plugin
cd $D && mvn -o -q package
CP=$(ls /home/claude/srv-wl/libraries/org/ow2/asm/{asm,asm-commons,asm-tree}/9.9.1/*.jar | tr "\n" ":")
java -cp "$CP" $D/tools/Pack.java $D/target/ChickenSMPCore.jar /home/claude/core/jars $D/modules.txt $D/commands.txt $D/order.txt /home/claude/core/ChickenSMPCore.jar | tail -1
ls -la /home/claude/core/ChickenSMPCore.jar
