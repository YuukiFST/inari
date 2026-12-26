#!/bin/sh
# Compile brand/src into brand/classes18.dex. Run it only when the source changes; the build reads the DEX.
# Usage: sh brand/build_dex.sh <android.jar> <d8.jar>   (needs a JDK on the PATH)
set -e
here=$(dirname "$0"); out=$(mktemp -d)
javac -g:none -Xlint:all -Xlint:-options -Werror --release 11 -cp "$1" -d "$out" "$here"/src/inari/*.java "$here"/src/abu9aleh/mas/*/*.java
java -cp "$2" com.android.tools.r8.D8 --release --min-api 23 --lib "$1" --output "$out" "$out"/inari/*.class "$out"/abu9aleh/mas/*/*.class
mv "$out/classes.dex" "$here/classes18.dex"; rm -r "$out"
