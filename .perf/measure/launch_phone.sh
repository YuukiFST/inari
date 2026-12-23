#!/bin/sh
# Time cold launches of the clean GB on the phone. Usage: sh .perf/measure/launch_phone.sh <runs> <label>
# Runs inside one adb shell: HOME, "am kill" (never force-stop: it would hold back messages), launch, read the time
# Android reports. A run counts only if the process was really gone. Reads no screen content.
# After an install, open the app once before "cmd package compile -m speed-profile": the profile is written on first launch.
# Compare only rounds whose first line shows the same status.
ADB=research/tools/pt/platform-tools/adb.exe
mkdir -p .perf/runs/launch
MSYS_NO_PATHCONV=1 $ADB shell "
P=com.gbwhatsapp; A=\$(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER \$P | tail -1)
echo \"activity \$A \$(dumpsys package \$P | grep -m1 -o 'status=[a-z-]*') battery \$(dumpsys battery | grep -E 'level|temperature' | tr -d '\n')\"
i=0; while [ \$i -lt $1 ]; do
  dumpsys window | grep -q isKeyguardShowing=true && { echo LOCKED; exit 3; }
  input keyevent HOME; sleep 4; am kill \$P; sleep 2
  if pidof \$P >/dev/null; then echo 'still alive'; else
    am start -W -n \$A | grep -E 'LaunchState|TotalTime' | tr '\n' ' '; echo; fi
  sleep 5; i=\$((i+1))
done; input keyevent HOME" </dev/null | tr -d '\r' | tee ".perf/runs/launch/$2.txt"
