#!/bin/sh
# Wrapper de Maven: descarga Maven 3.9.x (una sola vez) y lo ejecuta.
# Funciona en Linux y macOS. En Windows usar mvnw.cmd
set -e
BASE="$(cd "$(dirname "$0")" && pwd)"
URL=$(sed -n 's/^distributionUrl=//p' "$BASE/.mvn/wrapper/maven-wrapper.properties" | tr -d '\r')
if [ -z "$URL" ]; then
  echo "Falta distributionUrl en .mvn/wrapper/maven-wrapper.properties" >&2
  exit 1
fi
NAME=$(basename "$URL" | sed 's/-bin\.zip$//')
DIR="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists/$NAME"
if [ ! -x "$DIR/bin/mvn" ]; then
  echo "Descargando $NAME ..."
  mkdir -p "$DIR"
  TGZ_URL=$(echo "$URL" | sed 's/\.zip$/.tar.gz/')
  TMP="$DIR/maven.tar.gz"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$TGZ_URL" -o "$TMP"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$TGZ_URL" -O "$TMP"
  else
    echo "Se necesita curl o wget para descargar Maven" >&2
    exit 1
  fi
  tar -xzf "$TMP" -C "$DIR" --strip-components=1
  rm -f "$TMP"
fi
exec "$DIR/bin/mvn" "$@"
