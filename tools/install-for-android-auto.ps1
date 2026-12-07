# Makes Android Auto show Dash Lyrics: has ADB's shell start the system package installer on the
# app's own APK with the Play Store recorded as installer. Android drops that tag when an app asks
# for it, but keeps it for the shell.
#
# Usage: tools\install-for-android-auto.ps1 [path\to\Dash-Lyrics.apk]
#   With an APK, it is installed (or updated) first. Needs adb and a phone with USB debugging on.
param([string]$Apk)
$ErrorActionPreference = 'Stop'
$pkg = 'com.aalyrics.view'

if ($Apk) {
    adb install -r $Apk
    if ($LASTEXITCODE) { throw 'adb install failed' }
}
adb shell pm path $pkg | Out-Null
if ($LASTEXITCODE) { throw "Dash Lyrics isn't installed. Pass the APK's path." }

$installer = 'com.google.android.packageinstaller'
adb shell pm path $installer 2>$null | Out-Null
if ($LASTEXITCODE) { $installer = 'com.android.packageinstaller' }
$userId = "$(adb shell am get-current-user)".Trim()

adb shell am start --user $userId -a android.intent.action.INSTALL_PACKAGE `
    -d "content://$pkg.handoff/apk" -t application/vnd.android.package-archive `
    -p $installer `
    --es android.intent.extra.INSTALLER_PACKAGE_NAME com.android.vending `
    --ez android.intent.extra.NOT_UNKNOWN_SOURCE true
if ($LASTEXITCODE) { throw 'Could not start the installer' }

Read-Host 'Tap Update on the phone, wait for it to finish, then press Enter here' | Out-Null
$record = adb shell dumpsys package $pkg | Select-String 'installerPackageName|initiatingPackageName'
$record | ForEach-Object { $_.Line.Trim() }
if ("$record" -match 'installerPackageName=com\.android\.vending') {
    "Done. Reconnect to the car; Dash Lyrics should be in Android Auto's app list."
} else {
    throw "The record doesn't name the Play Store, so Android Auto will still hide the app."
}
