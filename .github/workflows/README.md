# PlayGTA5 – Android APK (phone + Android TV)

WebView wrapper for https://playgta5.com, built without Gradle.

## Build (Ubuntu)
    sudo apt install openjdk-17-jdk zip
    export ANDROID_HOME=$HOME/Android/Sdk   # needs build-tools + a platform (API 33+)
    ./build.sh

Output: `PlayGTA5.apk` (signed, installable). Keep `release.keystore` to update the app later.

## Install
- Phone: copy the APK over, or `adb install -r PlayGTA5.apk`
- TV: enable Developer options > USB/network debugging, then
  `adb connect <tv-ip>:5555 && adb install -r PlayGTA5.apk`
  (or send the APK with "Send Files to TV" and open it with a file manager)

## TV remote
- Arrow keys move an on-screen cursor (hold to speed up), OK clicks, hold OK + arrows to drag.
- Push the cursor against the top/bottom edge to scroll.
- MENU switches between cursor mode and sending raw key presses to the page.
- Gamepads are passed straight to the page (Gamepad API).
- Back: exits fullscreen / goes back / press twice to exit.

## Opening animation
Every launch plays an original cinematic splash (sunset city skyline, palms, letterbox bars,
animated title, loading bar tied to page progress), then fades into the site.
Title text and minimum duration: `TITLE` and `MIN_MS` in `SplashView` inside `MainActivity.java`.

## Customize
- URL and allowed host: top of `src/com/playgta5/app/MainActivity.java`
- App name: `res/values/strings.xml`; icon/banner: `res/drawable-nodpi/`
- Orientation: `android:screenOrientation` in `AndroidManifest.xml`
- Package id: `package=` in the manifest and the folder/package of MainActivity
