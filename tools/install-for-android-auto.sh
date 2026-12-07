#!/bin/sh
# Makes Android Auto show Dash Lyrics: has ADB's shell start the system package installer on the
# app's own APK with the Play Store recorded as installer. Android drops that tag when an app asks
# for it, but keeps it for the shell.
#
# Usage: tools/install-for-android-auto.sh [path/to/Dash-Lyrics.apk]
#   With an APK, it is installed (or updated) first. Needs adb and a phone with USB debugging on.
set -e
PKG=com.aalyrics.view

[ -z "$1" ] || adb install -r "$1"
adb shell pm path $PKG >/dev/null || { echo "Dash Lyrics isn't installed. Pass the APK's path."; exit 1; }

INSTALLER=com.google.android.packageinstaller
adb shell pm path $INSTALLER >/dev/null 2>&1 || INSTALLER=com.android.packageinstaller
USER_ID=$(adb shell am get-current-user | tr -d '\r')

adb shell am start --user "$USER_ID" -a android.intent.action.INSTALL_PACKAGE \
  -d content://$PKG.handoff/apk -t application/vnd.android.package-archive \
  -p $INSTALLER \
  --es android.intent.extra.INSTALLER_PACKAGE_NAME com.android.vending \
  --ez android.intent.extra.NOT_UNKNOWN_SOURCE true

printf 'Tap Update on the phone, wait for it to finish, then press Enter here. '
read -r _
RECORD=$(adb shell dumpsys package $PKG | grep -E 'installerPackageName|initiatingPackageName' | tr -d '\r')
echo "$RECORD"
if echo "$RECORD" | grep -q 'installerPackageName=com.android.vending'; then
  echo "Done. Reconnect to the car; Dash Lyrics should be in Android Auto's app list."
else
  echo "The record doesn't name the Play Store, so Android Auto will still hide the app."
  exit 1
fi
