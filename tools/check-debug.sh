#!/usr/bin/env bash
# Run after assembleDebug. Read the packaged capabilities and merged manifest, not only sources.
set -eu
cd "$(dirname "$0")/.."
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}
buildtools=$(find "$sdk/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
apk=app/build/outputs/apk/debug/app-debug.apk
"$buildtools/apksigner" verify "$apk"
"$buildtools/aapt" dump permissions "$apk"
config=$("$buildtools/aapt" dump xmltree "$apk" res/xml/accessibility_service_config.xml)
grep -q 'canPerformGestures.*0xffffffff' <<<"$config"
grep -q 'canRetrieveWindowContent.*0x0$' <<<"$config"
if grep -q 'accessibilityEventTypes' <<<"$config"; then exit 1; fi
if grep -RE 'FLAG_BLUR_BEHIND|setBlurBehindRadius|MediaProjection|getRootInActiveWindow' app/src/main/java; then exit 1; fi
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET

android = "{http://schemas.android.com/apk/res/android}"
root = ET.parse(next(Path("app/build/intermediates/merged_manifest/debug").rglob("AndroidManifest.xml")))
permissions = {node.get(android + "name") for node in root.findall("uses-permission")}
assert permissions == {
    "android.permission.SYSTEM_ALERT_WINDOW",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
    "com.artwidj.genshinmacro.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}, permissions
app = root.find("application")
assert app.get(android + "allowBackup") == "false"
assert len(app.findall("service")) == 2
for service in app.findall("service"):
    if service.get(android + "name").endswith("GestureAccessibilityService"):
        assert service.get(android + "permission") == "android.permission.BIND_ACCESSIBILITY_SERVICE"
    else:
        assert service.get(android + "exported") == "false"
print("Manifest and gesture capability checks passed")
PY
wc -c "$apk"
sha256sum "$apk"
