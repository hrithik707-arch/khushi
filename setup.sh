#!/usr/bin/env bash
# Khushi AI v2.9.2  -  poora setup ek hi script me (Git Bash me chalao: ./setup.sh)
set -e
npm install
[ -d android ] || npx cap add android

M=android/app/src/main/AndroidManifest.xml
J=android/app/src/main/java/com/khushi/ai
add_perm(){ grep -q "$1" $M || sed -i "s#<application#<uses-permission android:name=\"android.permission.$1\" />\n    <application#" $M; }
for p in RECORD_AUDIO CAMERA MODIFY_AUDIO_SETTINGS INTERNET SYSTEM_ALERT_WINDOW FOREGROUND_SERVICE FOREGROUND_SERVICE_MICROPHONE POST_NOTIFICATIONS QUERY_ALL_PACKAGES WAKE_LOCK ACCESS_NOTIFICATION_POLICY RECEIVE_BOOT_COMPLETED SCHEDULE_EXACT_ALARM READ_CONTACTS CALL_PHONE ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION; do add_perm $p; done

# Bubble service, singleTask, portrait
grep -q BubbleService $M || sed -i 's#</application>#    <service android:name=".BubbleService" android:exported="false" android:foregroundServiceType="microphone" />\n    </application>#' $M
sed -i 's#android:launchMode="[a-zA-Z]*"#android:launchMode="singleTask"#' $M
grep -q 'android:screenOrientation' $M || sed -i 's#<activity#<activity android:screenOrientation="portrait"#' $M

# Android 11+: TTS engine dikhne ke liye
grep -q TTS_SERVICE $M || sed -i 's#<application#<queries><intent><action android:name="android.intent.action.TTS_SERVICE" /></intent></queries>\n    <application#' $M
# YouTube / WhatsApp dikhne ke liye
grep -q com.whatsapp $M || sed -i 's#<application#<queries><package android:name="com.whatsapp" /><package android:name="com.google.android.youtube" /></queries>\n    <application#' $M
# Alarm permission
grep -q SET_ALARM $M || sed -i 's#<application#<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />\n    <application#' $M
# Accessibility service register
grep -q CalcAccessibilityService $M || sed -i 's#</application>#    <service android:name=".CalcAccessibilityService" android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE" android:exported="false">\n            <intent-filter><action android:name="android.accessibilityservice.AccessibilityService" /></intent-filter>\n            <meta-data android:name="android.accessibilityservice" android:resource="@xml/calc_accessibility" />\n        </service>\n    </application>#' $M

# Do Not Disturb (raat 10 - subah 4) receiver
grep -q DndReceiver $M || sed -i 's#</application>#    <receiver android:name=\".DndReceiver\" android:exported=\"false\">\n            <intent-filter>\n                <action android:name=\"android.intent.action.BOOT_COMPLETED\" />\n                <action android:name=\"android.intent.action.MY_PACKAGE_REPLACED\" />\n                <action android:name=\"android.intent.action.TIME_SET\" />\n                <action android:name=\"android.intent.action.TIMEZONE_CHANGED\" />\n            </intent-filter>\n        </receiver>\n    </application>#' $M

# WhatsApp ke aaye message padhne ke liye notification listener
grep -q WaNotifListener $M || sed -i 's#</application>#    <service android:name=\".WaNotifListener\" android:label=\"Khushi AI\" android:permission=\"android.permission.BIND_NOTIFICATION_LISTENER_SERVICE\" android:exported=\"true\">\n            <intent-filter><action android:name=\"android.service.notification.NotificationListenerService\" /></intent-filter>\n        </service>\n    </application>#' $M

# Native files copy
mkdir -p $J android/app/src/main/res/xml
cp native/*.java $J/
cp native/calc_accessibility.xml android/app/src/main/res/xml/

# khushi-patch.js index.html me pehle se juda hai (agar na ho to jod do)
grep -q khushi-patch.js www/index.html || sed -i 's#</body>#<script src="khushi-patch.js"></script>\n</body>#' www/index.html

npx cap sync android
echo
echo "Ho gaya. Ab Android Studio me: Build > Build APK(s)"
npx cap open android
