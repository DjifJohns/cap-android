#!/bin/sh
# Télécharge le modèle vocal français dans l'application.
set -e
cd "$(dirname "$0")"
D=app/src/main/assets/voix-fr
[ -d "$D/graph" ] && exit 0
T=$(mktemp -d)
curl -fL -o "$T/m.zip" https://alphacephei.com/vosk/models/vosk-model-small-fr-0.22.zip
unzip -q "$T/m.zip" -d "$T"
mkdir -p "$D"
cp -r "$T"/vosk-model-small-fr-0.22/. "$D/"
rm -rf "$T"
