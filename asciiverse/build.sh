#!/bin/sh
# Builds Decklike for the Asciiverse catalog.
#   asciiverse/build.sh jar      out/decklike.jar: the game and its libraries,
#                                the same for every platform. Needs a JDK 17.
#   asciiverse/build.sh stage    stage/: the launcher, the jar and a small Java
#                                runtime for the machine this runs on. Needs a
#                                JDK 21 or newer (jlink) and the jar; on
#                                Windows also clang, for the launcher.
#   asciiverse/build.sh small    stage-java/: the same without the runtime, for
#                                Linux and macOS with a Java 17 or newer of
#                                their own. Needs only the jar.
set -eu
cd "$(dirname "$0")/.."
id=decklike
jdk=${JAVA_HOME:+$JAVA_HOME/bin/}

build_jar() {
  ./gradlew --no-daemon -q installDist
  lib=build/packr-staging/lib
  rm -rf build/one build/plain out && mkdir -p build/one out
  cp -R build/classes/java/main build/plain && rm build/plain/module-info.class
  # the classes of fastutil (23 MB) that the game can reach, all of the rest;
  # JNA is only for Lanterna's own Windows terminal, which the launcher replaces
  "${jdk}jdeps" -v -R --multi-release base --ignore-missing-deps -cp "$lib/*" \
    build/plain | sed -n 's/.*\(it\.unimi\.dsi\.fastutil\.[A-Za-z0-9_.$]*\).*/\1/p' \
    | sort -u | tr . / | sed 's/$/.class/' > build/fastutil.txt
  for jar in "$lib"/*.jar; do
    case ${jar##*/} in
      jna* | checker-qual* | error_prone*) ;;
      fastutil*) unzip -q -o "$jar" -d build/fastutil
        (cd build/fastutil && tar -cf - -T ../fastutil.txt) | tar -xf - -C build/one ;;
      *) unzip -q -o "$jar" -d build/one ;;
    esac
  done
  # the font is for a window of the game's own; the logging's schemas are
  # not used either
  rm -rf build/one/decklike/assets/font build/one/Log4j-*.xsd build/one/Log4j-*.dtd
  find build/one -name module-info.class -exec rm {} +
  printf 'Multi-Release: true\n' > build/manifest.txt
  "${jdk}jar" -c -f out/$id.jar -e decklike.Main -m build/manifest.txt -C build/one .
  ls -l out/$id.jar
}

copy_common() {
  mkdir -p "$1/lib"
  cp out/$id.jar "$1/lib/"
  cp LICENSE LICENSE_OTHER README.md PATCHES.md asciiverse/THIRD-PARTY.md "$1/"
  cp -R licenses "$1/licenses"
}

build_stage() {
  rm -rf stage && copy_common stage
  # java.management,jdk.unsupported: Lanterna learns about a new window size through
  # sun.misc.Signal; java.desktop is for the sounds
  "${jdk}jlink" \
    --add-modules java.base,java.desktop,java.management,jdk.unsupported \
    --strip-debug --no-man-pages --no-header-files --compress zip-6 \
    --output stage/lib/runtime
  case $(uname -s) in
    MINGW* | MSYS*)  # the C library linked in: nothing to install
      clang -O2 -Wall -D_CRT_SECURE_NO_WARNINGS -fms-runtime-lib=static \
        -o stage/$id.exe asciiverse/$id.c ;;
    *) cp asciiverse/$id.sh stage/$id && chmod 755 stage/$id ;;
  esac
  # a class archive halves the startup; without it everything still works
  stage/lib/runtime/bin/java -Xshare:dump >/dev/null 2>&1 || true
  du -sh stage stage/lib/runtime
}

build_small() {
  rm -rf stage-java && copy_common stage-java
  cp asciiverse/$id-java.sh stage-java/$id && chmod 755 stage-java/$id
  # its copy has no paragraph about a runtime
  awk 'BEGIN { RS = ""; ORS = "\n\n" } !/^`lib\/runtime`/' \
    asciiverse/THIRD-PARTY.md | sed '$d' > stage-java/THIRD-PARTY.md
  du -sh stage-java
}

"build_$1"
