#!/bin/sh
# Starts Decklike with a Java that is on the machine already, 17 or newer; this
# is the package without its own. Extra Java options go in DECKLIKE_JAVA_OPTS.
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
mac=
[ "$(uname -s)" = Darwin ] && mac=yes
found=

# Starts the game if $1 is a Java that runs and is new enough; the rest is for
# the game.
try() {
  java=$1
  shift
  # on macOS this one is there even without Java, and opens a dialog
  [ -n "$mac" ] && [ "$java" = /usr/bin/java ] && return 0
  [ -f "$java" ] && [ -x "$java" ] || return 0
  # openjdk version "17.0.21" 2026-10-20; before Java 9 it was "1.8.0_472"
  version=$("$java" -version 2>&1 </dev/null | sed -n 's/^[^ ]* version "\([^"]*\)".*/\1/p' | head -n 1)
  major=${version#1.}
  major=${major%%[!0-9]*}
  [ -n "$major" ] || return 0
  if [ "$major" -ge 17 ]; then
    exec "$java" -Djava.awt.headless=true -XX:+UseSerialGC \
      $DECKLIKE_JAVA_OPTS -jar "$lib/decklike.jar" "$@"
  fi
  found=${found:-"$version ($java)"}
}

start() {
  [ -n "$JAVA_HOME" ] && try "$JAVA_HOME/bin/java" "$@"
  if [ -n "$mac" ] && home=$(/usr/libexec/java_home 2>/dev/null) && [ -n "$home" ]; then
    try "$home/bin/java" "$@"
  fi
  # the first java on PATH, on macOS the first one outside /usr/bin
  rest=$PATH:
  while [ -n "$rest" ]; do
    dir=${rest%%:*}
    rest=${rest#*:}
    [ -n "$mac" ] && [ "$dir" = /usr/bin ] && continue
    if [ -f "$dir/java" ] && [ -x "$dir/java" ]; then
      try "$dir/java" "$@"
      break
    fi
  done
}
start "$@"

{
  if [ -n "$found" ]; then
    echo "Decklike needs Java 17 or newer, and the Java here is $found."
  else
    echo "Decklike needs Java 17 or newer, and there is none here."
  fi
  echo "Uninstall Decklike in av and install it again: then it brings its own Java."
  echo "Your saves stay."
} >&2
exit 1
