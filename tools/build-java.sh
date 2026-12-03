#!/bin/sh
# Builds Kiln's Java side and the Java mods, with the JDK on PATH (Java 25), and curl:
#   target/kiln/kiln-runtime.jar              Kiln's own classes and its Minecraft and Fabric stand-ins (kiln/java/,
#                                             and the generated ones in kiln/java-gen/)
#   target/kiln/lib/                          the open-source libraries Minecraft ships (kiln/lib/libraries.txt),
#                                             downloaded, checked against their SHA-256, with their licenses
#   target/kiln/mods/kiln-hello.jar           the spike's Fabric mod (spike/hello-mod/)
#   target/kiln/mods/kiln-timer-<version>.jar the speedrun timer, built by Gradle against Minecraft 26.3, where
#                                             mods/kiln-timer is (not in public releases, D-097)
#   target/kiln/testbench/kiln-testbench-<version>.jar  the testbench (mods/kiln-testbench), apart: put it in mods/
#                                             to measure Kiln
#   target/kiln/proof/kiln-proof-<name>.jar   Kiln's proof mods (kiln/proof-mods/), for kiln/proof.py
#   target/kiln/test/kiln-test-<name>.jar     the mods Kiln's own tests run (kiln/test-mods/), never a game
# Copy target/kiln/ to <game folder>/kiln/ to run them in Horizon.
#
# KILN_JAVA_CACHE=<dir> (the checks and tries on the Linux PC set it, tools/ci/build-env.sh; unset everywhere else, so a
# release, the nightly and a player's build never use it): the finished target/kiln/ is kept in <dir>/<key>, the key a
# hash of every input (the Java sources, the stand-ins, the proof and test mods, the two Gradle mods, the pinned
# libraries and their data, this script, the JDK's version). A build whose inputs were built before copies the output
# (seconds) and compiles nothing; any changed file of those makes another key, so a stale class is not possible. Only a
# build that succeeded is stored. <dir> keeps the newest KILN_JAVA_CACHE_KEEP (12) keys.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
out="$root/target/kiln"
classes="$root/target/java"
if command -v shasum >/dev/null 2>&1; then sha256="shasum -a 256"; else sha256=sha256sum; fi
cache_dir=${KILN_JAVA_CACHE:-}
if [ -n "$cache_dir" ]; then
    key=$(
        {
            (
                cd "$root"
                {
                    for d in kiln/java kiln/java-gen kiln/lib kiln/proof-mods kiln/test-mods spike/hello-mod; do
                        [ ! -e "$d" ] || find "$d" -type f
                    done
                    for d in mods/kiln-timer mods/kiln-testbench; do
                        [ ! -e "$d" ] || find "$d" \( -path "mods/*/build" -o -path "mods/*/.gradle" \) -prune -o -type f -print
                    done
                    echo tools/build-java.sh
                } | LC_ALL=C sort | tr '\n' '\0' | xargs -0 $sha256
            )
            javac -version 2>&1
        } | $sha256 | cut -d ' ' -f 1
    )
    if [ -d "$cache_dir/$key/kiln" ]; then
        rm -rf "$out" "$classes"
        mkdir -p "$root/target"
        if cp -R "$cache_dir/$key/kiln" "$out"; then
            touch "$cache_dir/$key"
            echo "java cache hit $key" >&2
            echo "$out"
            exit 0
        fi
        echo "java cache entry $key unreadable: building" >&2
    fi
fi
rm -rf "$out" "$classes"
mkdir -p "$out/mods" "$out/lib" "$out/testbench" "$classes/runtime" "$classes/hello"

# Downloads are kept in target/libs-cache; a jar whose SHA-256 isn't the pinned one stops the build.
cache="$root/target/libs-cache"
mkdir -p "$cache"
grep -v '^#' "$root/kiln/lib/libraries.txt" | while read -r coordinates sum license repository; do
    [ -n "$coordinates" ] || continue
    group=${coordinates%%:*}
    rest=${coordinates#*:}
    artifact=${rest%%:*}
    version=${rest#*:}
    jar="$artifact-$version.jar"
    if [ ! -f "$cache/$jar" ]; then
        curl -fsSL -o "$cache/$jar.part" \
            "${repository:-https://repo1.maven.org/maven2}/$(echo "$group" | tr . /)/$artifact/$version/$jar"
        mv "$cache/$jar.part" "$cache/$jar"
    fi
    if [ "$($sha256 "$cache/$jar" | cut -d ' ' -f 1)" != "$sum" ]; then
        echo "$jar: not the SHA-256 in kiln/lib/libraries.txt" >&2
        rm -f "$cache/$jar"
        exit 1
    fi
    [ -f "$root/kiln/lib/licenses/$license" ] || { echo "$jar: no license $license" >&2; exit 1; }
    cp "$cache/$jar" "$out/lib/"
done
cp "$root/kiln/lib/libraries.txt" "$out/lib/"
# Fabric API's data Kiln reads (kiln/lib/data.txt, D-173): its tag files go into the runtime jar, with an index.
fabric_data="$classes/runtime/kiln/fabric-data"
rm -rf "$fabric_data"
mkdir -p "$fabric_data"
grep -v '^#' "$root/kiln/lib/data.txt" | while read -r coordinates sum license repository; do
    [ -n "$coordinates" ] || continue
    group=${coordinates%%:*}
    rest=${coordinates#*:}
    artifact=${rest%%:*}
    version=${rest#*:}
    jar="$artifact-$version.jar"
    if [ ! -f "$cache/$jar" ]; then
        curl -fsSL -o "$cache/$jar.part" "$repository/$(echo "$group" | tr . /)/$artifact/$version/$jar"
        mv "$cache/$jar.part" "$cache/$jar"
    fi
    if [ "$($sha256 "$cache/$jar" | cut -d ' ' -f 1)" != "$sum" ]; then
        echo "$jar: not the SHA-256 in kiln/lib/data.txt" >&2
        rm -f "$cache/$jar"
        exit 1
    fi
    [ -f "$root/kiln/lib/licenses/$license" ] || { echo "$jar: no license $license" >&2; exit 1; }
    (cd "$fabric_data" && jar xf "$cache/$jar" data) || exit 1
done || exit 1
(cd "$fabric_data" && find data -path '*/tags/*' -name '*.json' | sort > index.txt)
find "$fabric_data/data" -type f ! -path '*/tags/*' -delete 2>/dev/null
cp "$root/kiln/lib/data.txt" "$out/lib/"
cp -R "$root/kiln/lib/licenses" "$out/lib/"
libs=$(find "$out/lib" -name '*.jar' | sort | tr '\n' :)

# Kiln's hand-written stand-ins and the generated ones (kiln/java-gen, tools/kiln-stubs.py): thousands of files, so
# through an argument file. javac reads it as written, and on Windows Git Bash makes Windows paths of arguments only
# (`/c/Users/...` in the file is `\c\Users\...` to javac): there, its lines go through cygpath; elsewhere, as they are.
windows_paths() {
    if command -v cygpath >/dev/null 2>&1; then cygpath -w -f -; else cat; fi
}
find "$root/kiln/java" -name '*.java' | windows_paths > "$classes/sources.txt"
[ ! -d "$root/kiln/java-gen" ] || find "$root/kiln/java-gen" -name '*.java' | windows_paths >> "$classes/sources.txt"
# -g: the stand-ins keep their locals' names, which mods' mixins select by (`@At("STORE")` with `name`, D-305, or
# MixinExtras' @Local(name = "x"), as Status Effect Bars does in Hud.extractEffects, D-304).
javac --release 21 -g -nowarn -encoding UTF-8 -cp "$libs" -d "$classes/runtime" @"$classes/sources.txt"
# Its service files: Mixin's global properties, Kiln's (kiln/java/kiln/MixinService.java).
cp -R "$root/kiln/java/META-INF" "$classes/runtime/"
# Log4j's provider (D-252): the mods' Log4j lines go to SLF4J, with log4j-core on the class path too.
cp "$root/kiln/java/log4j2.component.properties" "$classes/runtime/"
# Kiln's Mixin bridge's table: where the game's methods the mods' mixins go into are called (kiln/java/kiln/Bridge.java).
cp "$root/kiln/java/kiln/bridge.json" "$classes/runtime/kiln/"
# The catalogue's copy the overlay reads (kiln.SoftOff; tools/catalogue-snapshot.py writes it).
cp "$root/kiln/java/kiln/catalogue.json" "$classes/runtime/kiln/"
# The game's version file as mods read it from the class path (Axiom's Lattice wants its world_version, D-253):
# Kiln's own, the facts kiln/java/net/minecraft/SharedConstants.java states.
cp "$root/kiln/java/version.json" "$classes/runtime/"
# The runtime is a Java agent too (Kiln's Mixin, kiln/java/kiln/Mixins.java): Kiln starts Java with -javaagent on it.
printf 'Premain-Class: kiln.Mixins\n' > "$classes/manifest.txt"
jar cfm "$out/kiln-runtime.jar" "$classes/manifest.txt" -C "$classes/runtime" .

hello="$root/spike/hello-mod/src/main"
javac --release 21 -cp "$classes/runtime" -d "$classes/hello" $(find "$hello/java" -name '*.java')
cp "$hello/resources/fabric.mod.json" "$classes/hello/"
jar cf "$out/mods/kiln-hello.jar" -C "$classes/hello" .

# Kiln's proof mods (kiln/proof-mods/): only kiln/proof.py puts them in a game.
for proof in "$root"/kiln/proof-mods/*/; do
  name=$(basename "$proof")
  mkdir -p "$classes/proof-$name" "$out/proof"
  javac --release 21 -cp "$classes/runtime:$libs" -d "$classes/proof-$name" $(find "$proof/java" -name '*.java')
  cp "$proof"/*.json "$classes/proof-$name/"
  jar cf "$out/proof/kiln-proof-$name.jar" -C "$classes/proof-$name" .
done

# The mods Kiln's tests run (kiln/test-mods/): a mod that fails to start, a mod's player events, a mod's key. Only
# kiln/tests/ puts them in a game folder.
for mod in "$root"/kiln/test-mods/*/; do
  name=$(basename "$mod")
  mkdir -p "$classes/test-$name" "$out/test"
  javac --release 21 -cp "$classes/runtime:$libs" -d "$classes/test-$name" $(find "$mod/java" -name '*.java')
  cp "$mod"/*.json "$classes/test-$name/"
  for tweaker in "$mod"/*.classtweaker; do [ ! -f "$tweaker" ] || cp "$tweaker" "$classes/test-$name/"; done
  [ ! -d "$mod/assets" ] || cp -R "$mod/assets" "$classes/test-$name/"
  # The jars a test mod carries (Fabric's jar-in-jar): each folder of nested/ a jar in META-INF/jars.
  for inner in "$mod"/nested/*/; do
    [ -d "$inner" ] || continue
    mkdir -p "$classes/test-$name/META-INF/jars"
    jar cf "$classes/test-$name/META-INF/jars/$(basename "$inner").jar" -C "$inner" .
  done
  jar cf "$out/test/kiln-test-$name.jar" -C "$classes/test-$name" .
done

# build/libs keeps the jars of earlier versions: empty it, so only this version's jar is copied.
rm -rf "$root/mods/kiln-timer/build/libs" "$root/mods/kiln-testbench/build/libs"
if [ -d "$root/mods/kiln-timer" ]; then
  (cd "$root/mods/kiln-timer" && ./gradlew build --quiet --console=plain)
  cp "$root"/mods/kiln-timer/build/libs/kiln-timer-*.jar "$out/mods/"
fi
(cd "$root/mods/kiln-testbench" && ./gradlew build --quiet --console=plain)
cp "$root"/mods/kiln-testbench/build/libs/kiln-testbench-*.jar "$out/testbench/"

if [ -n "$cache_dir" ]; then
    # Stored whole, then moved into place, so a reader never sees half of it; the oldest keys beyond the keep go.
    mkdir -p "$cache_dir"
    tmp=$(mktemp -d "$cache_dir/.tmp.XXXXXX")
    if cp -R "$out" "$tmp/kiln" && [ ! -e "$cache_dir/$key" ]; then mv "$tmp" "$cache_dir/$key"; else rm -rf "$tmp"; fi
    find "$cache_dir" -maxdepth 1 -name '.tmp.*' -mmin +120 -exec rm -rf {} + 2>/dev/null || true
    ls -t "$cache_dir" | tail -n +$((${KILN_JAVA_CACHE_KEEP:-12} + 1)) | while read -r old; do rm -rf "${cache_dir:?}/$old"; done
    echo "java cache stored $key" >&2
fi
echo "$out"
