#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/33.0.0"
JAR="$SDK/platforms/android-33/android.jar"
umask 077
export BEAM_KEY="${BEAM_KEY:-$PWD/../.AudioSwitch-signing/beam.p12}"
if [ -z "${BEAM_PASS:-}" ] && [ -f ../.AudioSwitch-signing/password ]; then
    export BEAM_PASS="$(cat ../.AudioSwitch-signing/password)"
fi
: "${BEAM_PASS:?Specify the keystore password}"
B=$(mktemp -d "${TMPDIR:-/tmp}/beam.XXXXXX")
python3 - "$B/AndroidManifest.xml" <<'PYTHON'
import re, sys
from pathlib import Path
from xml.etree import ElementTree as ET
ns = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ns)
m = ET.parse('app/src/main/AndroidManifest.xml')
root = m.getroot()
gradle = Path('app/build.gradle').read_text()
def value(key):
    return re.search(r"(?m)^\s*" + key + r" = '?([a-z0-9.]+)'?$",gradle).group(1)
root.set('package', value('applicationId'))
for key in ('versionCode','versionName'):
    root.set('{%s}%s' % (ns,key),value(key))
root.insert(0, ET.Element('uses-sdk', {'{%s}%sVersion' % (ns,k): value(k) for k in ('minSdk','targetSdk')}))
m.write(sys.argv[1],encoding='utf-8')
PYTHON
mkdir -p "$B/classes" "$B/dex"
javac --release 8 -d "$B/test" app/src/main/java/local/audioswitch/Policy.java tests/PolicyTest.java
java -ea -cp "$B/test" local.audioswitch.PolicyTest
"$BT/aapt2" compile --dir app/src/main/res -o "$B/resources.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$B/AndroidManifest.xml" -o "$B/app.apk" "$B/resources.zip"
javac -g:none --release 8 -classpath "$JAR" -d "$B/classes" app/src/main/java/local/audioswitch/*.java
java -cp "/Applications/Android Studio.app/Contents/plugins/android/lib/r8.jar" com.android.tools.r8.D8 --min-api 31 --lib "$JAR" --output "$B/dex" "$B"/classes/local/audioswitch/*.class
(cd "$B/dex"; zip -q "$B/app.apk" classes.dex)
"$BT/zipalign" -f 4 "$B/app.apk" "$B/aligned.apk"
"$BT/apksigner" sign --ks "$BEAM_KEY" --ks-pass env:BEAM_PASS --out AudioSwitch.apk "$B/aligned.apk"
"$BT/apksigner" verify --verbose AudioSwitch.apk
