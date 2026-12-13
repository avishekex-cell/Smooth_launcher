# Aqua Launcher
Tiny launcher, no external libraries, water-drop animation (touch = new drop).

## Build the APK
1. Install Android Studio (free).
2. File > Open > select this folder, wait for Gradle sync.
3. Build > Build Bundle(s)/APK(s) > Build APK(s).
4. Copy app-debug.apk to your phone, install, press Home, choose "Aqua Launcher" > Always.

## Features
- Dark-blue water background, ripples every ~2s + on every touch
- Animation uncapped (runs at your screen max refresh rate), max 7 drops, stops when launcher is hidden
- 4-column app grid, small icon cache, long-press to uninstall

## Build without a PC (GitHub)
1. Create a free GitHub account, make a new repository, upload all files from this folder (keep the .github folder).
2. Open the Actions tab > Build APK > wait ~3 min.
3. Open the finished run > download "AquaLauncher-apk" > unzip > install app-debug.apk.
