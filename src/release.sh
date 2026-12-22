# release.sh "message": publishes to the updates repository (../yoman-updates by default, or $REPO).
# Page change only: bump web/web.txt. Java, res or manifest change: also bump versionCode in AndroidManifest.xml.
set -e
cd "$(dirname "$0")"; R=${REPO:-/home/claude/yoman-updates}; V=$(cat web/web.txt); C=$(grep -oP 'versionCode="\K\d+' AndroidManifest.xml)
bash build.sh; cp out/yoman.apk web/index.html "$R/"
openssl pkcs12 -in key.jks -passin file:key.pass -nocerts -nodes 2>/dev/null | openssl pkey -out /tmp/k.pem; { echo "$V"; cat web/index.html; } > /tmp/tosign
SIG=$(openssl dgst -sha256 -sign /tmp/k.pem /tmp/tosign | base64 -w0); openssl pkey -in /tmp/k.pem -pubout -out /tmp/k.pub; echo "$SIG" | base64 -d > /tmp/sig; openssl dgst -sha256 -verify /tmp/k.pub -signature /tmp/sig /tmp/tosign; rm -f /tmp/k.pem /tmp/tosign /tmp/sig
printf '{"web":%s,"needsApk":%s,"apk":%s,"sig":"%s"}\n' "$V" "$(cat needs-apk.txt)" "$C" "$SIG" > "$R/latest.json"
rm -rf "$R/src"; mkdir "$R/src"; cp -r java testjava res web AndroidManifest.xml build.sh release.sh needs-apk.txt tw.py "$R/src/"
cd "$R"; if git ls-files -co --exclude-standard | grep -E 'key\.|seed'; then echo "private file in repo"; exit 1; fi
git add -A; git commit -qm "$1"; git push -q origin HEAD:main; git log --oneline -1
