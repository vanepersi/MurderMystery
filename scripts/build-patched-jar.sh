#!/usr/bin/env bash
# Rebuild MurderMystery for Paper 26.1.2+ with GenesiCore/games data redirect.
# Usage: ./scripts/build-patched-jar.sh [path/to/murdermystery-2.1.8.jar]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

if [[ -d /opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home ]]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home"
elif [[ -d /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ]]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
else
  export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}"
fi
export PATH="$JAVA_HOME/bin:${PATH:-}"
echo "Using JAVA_HOME=$JAVA_HOME ($(java -version 2>&1 | head -1))"

SRC_JAR="${1:-$ROOT/lib/murdermystery-2.1.8-original.jar}"
if [[ ! -f "$SRC_JAR" ]]; then
  # Fallback to Downloads if local lib missing
  if [[ -f "/Users/admin/Downloads/murdermystery-2.1.8.jar" ]]; then
    mkdir -p "$ROOT/lib"
    cp "/Users/admin/Downloads/murdermystery-2.1.8.jar" "$ROOT/lib/murdermystery-2.1.8-original.jar"
    SRC_JAR="$ROOT/lib/murdermystery-2.1.8-original.jar"
  else
    echo "Missing original JAR: $SRC_JAR"
    echo "Place murdermystery-2.1.8.jar in lib/ or pass the path as arg 1."
    exit 1
  fi
fi

LIB="$ROOT/lib"
mkdir -p "$LIB" "$ROOT/build/classes" "$ROOT/dist"

# Paper API + annotations for compile
PAPER="$LIB/paper-api-26.1.2.jar"
if [[ ! -f "$PAPER" ]]; then
  echo "Fetching paper-api 26.1.2..."
  curl -fsSL -o "$PAPER" \
    "https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/26.1.2.build.74-stable/paper-api-26.1.2.build.74-stable.jar"
fi
ANNOTATIONS="$LIB/annotations.jar"
if [[ ! -f "$ANNOTATIONS" ]]; then
  curl -fsSL -o "$ANNOTATIONS" \
    "https://repo1.maven.org/maven2/org/jetbrains/annotations/24.1.0/annotations-24.1.0.jar"
fi

fetch_maven() {
  local dest="$1" url="$2"
  if [[ ! -f "$dest" ]]; then
    echo "Fetching $(basename "$dest")..."
    curl -fsSL -o "$dest" "$url"
  fi
}
fetch_maven "$LIB/adventure-api.jar" "https://repo1.maven.org/maven2/net/kyori/adventure-api/4.26.1/adventure-api-4.26.1.jar"
fetch_maven "$LIB/adventure-key.jar" "https://repo1.maven.org/maven2/net/kyori/adventure-key/4.26.1/adventure-key-4.26.1.jar"
fetch_maven "$LIB/examination-api.jar" "https://repo1.maven.org/maven2/net/kyori/examination-api/1.3.0/examination-api-1.3.0.jar"

GAMES_API="${GENESI_GAMES_API:-/Users/admin/GenesiCore/games-api/build/libs/GenesiGamesApi-1.0.0.jar}"
if [[ ! -f "$GAMES_API" ]]; then
  echo "Building GenesiGamesApi..."
  (
    cd /Users/admin/GenesiCore
    ./gradlew :games-api:jar -q
  )
  GAMES_API="/Users/admin/GenesiCore/games-api/build/libs/GenesiGamesApi-1.0.0.jar"
fi

CP="$PAPER:$ANNOTATIONS:$LIB/adventure-api.jar:$LIB/adventure-key.jar:$LIB/examination-api.jar:$SRC_JAR:$GAMES_API"

echo "Compiling Genesi patches..."
rm -rf "$ROOT/build/classes"
mkdir -p "$ROOT/build/classes"
javac --release 21 -cp "$CP" -d "$ROOT/build/classes" \
  "$ROOT/patches/plugily/projects/murdermystery/minigamesbox/classic/utils/version/ServerVersion.java" \
  "$ROOT/patches/plugily/projects/murdermystery/Main.java"

echo "Assembling patched jar..."
WORKDIR="$ROOT/build/jarroot"
rm -rf "$WORKDIR"
mkdir -p "$WORKDIR"
( cd "$WORKDIR" && jar xf "$SRC_JAR" )

# Overlay patched classes (including ServerVersion$Version inner class)
cp -f "$ROOT/build/classes/plugily/projects/murdermystery/Main.class" \
  "$WORKDIR/plugily/projects/murdermystery/"
cp -f "$ROOT/build/classes"/plugily/projects/murdermystery/minigamesbox/classic/utils/version/ServerVersion*.class \
  "$WORKDIR/plugily/projects/murdermystery/minigamesbox/classic/utils/version/"

cp -f "$ROOT/patches/plugin.yml" "$WORKDIR/plugin.yml"

OUT="$ROOT/dist/MurderMystery-2.1.8-genesi.jar"
rm -f "$OUT"
# zip avoids JDK module-info validation issues on shaded deps
( cd "$WORKDIR" && zip -qr "$OUT" . )
echo "Built $OUT ($(wc -c < "$OUT") bytes)"

echo "Verifying..."
unzip -p "$OUT" plugin.yml | head -12
javap -classpath "$OUT" -c plugily.projects.murdermystery.Main 2>&1 | grep -q onLoad \
  && echo "OK: Main.onLoad present"
javap -classpath "$OUT" -c 'plugily.projects.murdermystery.minigamesbox.classic.utils.version.ServerVersion$Version' 2>&1 \
  | grep -q 'drop\|istore' && echo "OK: ServerVersion patched" || true
# Confirm GenesiGamesApi install call site or fallback string
javap -classpath "$OUT" -verbose plugily.projects.murdermystery.Main 2>&1 \
  | grep -q 'GamesDataFolder\|GenesiCore/games' && echo "OK: Genesi data-folder redirect wired" || true
echo "Done."
