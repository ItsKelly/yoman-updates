# build.sh [out.apk]: builds the app from java/, res/, web/. TEST=1 adds testjava/. Needs sdk + key.jks + key.pass
set -e
cd "$(dirname "$0")"; S=${ANDROID_HOME:-/home/claude/sdk}; BT=$S/build-tools/36.0.0; J=$S/platforms/android-36/android.jar
python3 - <<'P'
import json,re
s=open('web/index.html',encoding='utf-8').read();open('web/config.json','w',encoding='utf-8').write(json.dumps(json.loads(re.search(r'/\*CONFIG\*/(.*?)/\*END\*/',s,re.S)[1]),ensure_ascii=False,indent=1))
P
rm -rf out; mkdir -p out/assets out/gen; cp -r web/. out/assets/; [ -n "$PAGE" ] && cp "$PAGE" out/assets/index.html
python3 -c "p='out/assets/index.html';s=open(p,encoding='utf-8').read();assert s.count('/*ART*/{}')==1;open(p,'w',encoding='utf-8').write(s.replace('/*ART*/{}',open('art/art.json').read()))"
M=AndroidManifest.xml; X=java
if [ -n "$TEST" ]; then sed 's#<application #<application android:usesCleartextTraffic="true" #;s#<queries>#<uses-permission android:name="android.permission.health.WRITE_EXERCISE"/><uses-permission android:name="android.permission.health.WRITE_DISTANCE"/><queries>#;s#</application>#<receiver android:name=".Dbg" android:exported="true"/></application>#' $M > out/M.xml; M=out/M.xml; X="java testjava"; fi
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -I $J --manifest $M -A out/assets --java out/gen -o out/u.apk out/res.zip --min-sdk-version 33 --target-sdk-version 34
javac -nowarn --release 17 -cp $J -d out/cls $(find $X out/gen -name '*.java') 2>&1 | { grep -vE 'Picked up|^Note' || true; }
$BT/d8 --release --min-api 33 --lib $J --output out $(find out/cls -name '*.class') 2>&1 | { grep -v 'Picked up' || true; }
(cd out && zip -q u.apk classes.dex); $BT/zipalign -f 4 out/u.apk out/a.apk
$BT/apksigner sign --ks key.jks --ks-pass file:key.pass --out ${1:-out/yoman.apk} out/a.apk 2>&1 | { grep -v 'Picked up' || true; }
