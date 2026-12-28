#!/bin/bash
# Monta e assina a Minha TV. A chave (chave.jks) e a senha NAO ficam neste projeto.
# Uso: CHAVE=/caminho/chave.jks SENHA=... ./montar.sh
set -e; cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out gen; mkdir -p out/c gen
aapt package -f -m -J gen -M AndroidManifest.xml -S res -I $J -F out/a.apk
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath $J -d out/c src/br/minhatv/tela/*.java gen/br/minhatv/tela/R.java
dalvik-exchange --dex --min-sdk-version=21 --output=out/classes.dex out/c
(cd out && aapt add a.apk classes.dex >/dev/null && zipalign -f 4 a.apk b.apk)
apksigner sign --ks "$CHAVE" --ks-pass env:SENHA --min-sdk-version 21 --out out/minha-tv.apk out/b.apk
