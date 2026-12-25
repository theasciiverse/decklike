#!/bin/sh
# Starts Decklike with the Java runtime beside it. Extra Java options go in
# DECKLIKE_JAVA_OPTS.
self=$0
while [ -L "$self" ]; do
  link=$(readlink "$self")
  case $link in
    /*) self=$link ;;
    *) self=$(dirname "$self")/$link ;;
  esac
done
lib=$(cd "$(dirname "$self")" && pwd)/lib
# saves and settings go in the current folder: the state folder
state=${XDG_STATE_HOME:-$HOME/.local/state}/decklike
mkdir -p "$state" && cd "$state" || exit 1
exec "$lib/runtime/bin/java" -Djava.awt.headless=true -XX:+UseSerialGC $DECKLIKE_JAVA_OPTS -jar "$lib/decklike.jar" "$@"
