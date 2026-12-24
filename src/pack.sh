# pack.sh DIR: builds and signs everything a phone downloads into DIR: index.html, yoman.apk, latest.json
set -e
cd "$(dirname "$0")"; R=$(realpath "$1"); V=$(cat web/web.txt); C=$(grep -oP 'versionCode="\K\d+' AndroidManifest.xml); T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
bash build.sh; cp out/yoman.apk out/assets/index.html "$R/"
openssl pkcs12 -in key.jks -passin file:key.pass -nocerts -nodes 2>/dev/null | openssl pkey -out $T/k.pem; { echo "$V"; cat out/assets/index.html; } > $T/m
openssl dgst -sha256 -sign $T/k.pem -out $T/sig $T/m; openssl pkey -in $T/k.pem -pubout -out $T/pub; openssl dgst -sha256 -verify $T/pub -signature $T/sig $T/m
V=$V C=$C N=$(cat needs-apk.txt) S=$(base64 -w0 $T/sig) python3 -c "
import os,json;e=os.environ;print(json.dumps({'web':int(e['V']),'needsApk':int(e['N']),'apk':int(e['C']),'notes':open('notes.txt',encoding='utf-8').read().strip(),'sig':e['S']},ensure_ascii=False))" > "$R/latest.json"
