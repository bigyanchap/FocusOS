# Focus OS

Focus OS is a phone operating system with four prime goals:

1. **Significantly reduce doomscrolling.**
2. **Developer freedom: a developer can install whatever they want with ease.**
3. **Laser-like focus: you will do exactly what you came for.**
4. **Free app sharing: a developer can freely share a useful everyday app with everyone, with ease.**

Everything else serves these four. The phone does not ask, "What can we make you look at?" It asks one question: "What to open today?"

The home screen holds only that question and a floating dock with four apps: Phone, Messaging, Camera, Alarm. There is no app grid, no feed, no recommendations, and no trending section. Everything else is reached by intention. You say what you came to do, and Focus OS takes you straight there: a YouTube search, not the YouTube feed; directions in Maps, not the Maps home screen; your Gmail inbox, nothing else.

Focus OS is also built for freedom. It runs APK files. It lets users make their own apps and run them without a complicated process: no account, no signing, no store review, no developer fee. Name, template, run.

## What this build is

This repository is Focus OS built block by block, starting with its first layer: the home and intent layer, written in Kotlin for the Fairphone Gen 6.

Today that layer runs on Android, in the technical form Android allows for a home screen. That is the starting block, not the destination. The destination is the full system: intent routing with a tiny on-device AI, the Focus App Store, the mini-app maker, and in a later phase a custom ROM with Focus OS as the system itself.

## The standing rule

Focus OS bans no app. It bans the feed on the home screen.

Google Maps, Gmail, and YouTube must stay reachable and downloadable, or the OS is doomed. So the Focus App Store is a calm front door, not a walled garden. It has one search box and no trending, no recommendations, and no ads.

```
Focus App Store (ours, the front door)
  -> Google Play, for Google apps and paid apps
  -> F-Droid, for open-source apps
  -> Our catalogue, for developer mini-apps (demo for now)
  -> APK files you choose, for full Android apps
  -> Mini-apps you make yourself, with zero complicated process
```

In this first phase the home and intent layer runs on Android, so the Play Store and Play Services stay underneath on the phone. Focus OS itself uses no Play Services, no Firebase, and no proprietary Google library in its own code. We do not host or copy Google apps ourselves. Tapping Google Maps, Gmail, or YouTube in the store opens the real Play Store listing, or the app itself if it is already installed.

## Two app paths

### 1. APK path, for full Android apps

Our OS should run APK files. In the Focus App Store, tap "Install an APK file", choose an .apk file, and Android's own package installer handles the rest. Android will ask once to allow installs from Focus OS. That prompt is a safety feature: it shows what you are installing and where it came from. Only install APK files from sources you trust.

You can also type "install apk" in the intent bar.

### 2. Mini-app path, for apps you make yourself

Users should make their own apps and run them without a complicated process. In the store, tap "Create my app". Give it a name, pick a starter template (Counter, Checklist, or Plain page), optionally edit simple HTML, and tap "Save and run".

That is the whole process. No account, no signing, no store review, no developer fee.

- Your app is saved on the phone and appears in "My apps" in the store and in the plain text apps list.
- It runs full screen in a sandboxed WebView: JavaScript on, file access off, network loads blocked. It cannot read your files.
- Tap "Share" inside your app to export it as one .focusapp file through the Android share sheet. Anyone with Focus OS can import it from the store with "Import a mini-app".
- You can also type "create my app" in the intent bar.

For contrast, in plain words:

- iOS: no sideloading for normal users, app review, and a yearly developer fee before your app can reach anyone.
- Android with Google Play: signing keys, store review, and a developer account fee.
- Focus OS mini-apps: name, template, run. Share the file. Done.

## What you can type

- "I want to watch a video about bc548 transistors" opens YouTube search for that topic, never the YouTube home feed.
- "youtube embedded systems" or "watch embedded systems" does the same.
- "alarm 5:45 am" or "set an alarm for 5:45 am" sets an alarm.
- "call Sarju" opens the dialer. It never auto-calls.
- "apps" opens a plain text-only searchable list of installed apps and your mini-apps.
- "store" opens the Focus App Store.
- "install maps", "download gmail", "get youtube" open the Play Store listing for that app.
- "open maps", "open gmail", "open youtube", or just "gmail" launch the app, with the Play Store listing as fallback if it is not installed.
- "directions to Pokhara" or "navigate to Pokhara" opens directions.
- "install apk" opens the APK file picker.
- "create my app" opens the mini-app maker.
- "build note" shows the Build 7 note inside the app.

Anything unknown gets a calm not-found card with a store action. No suggestions, no related items.

## Stack

- Kotlin, the language Google prefers for Android but does not own. JetBrains leads Kotlin, the Kotlin Foundation protects it, and the compiler and standard library are open source under Apache 2.0.
- Jetpack Compose for the home screen, dock, sheets, and the custom glossy dock icons drawn in Compose Canvas.
- Gradle Kotlin DSL, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01.
- compileSdk and targetSdk 35, minSdk 26.
- Target phone: Fairphone Gen 6, 6.31 inch, 1116x2484, 20:9.

The intent parser is a pure Kotlin module with JUnit tests. The rule layer is a replaceable block: a tiny on-device model can take its place later without changing the home screen.

## Open in Android Studio

1. Open Android Studio.
2. Choose "Open" and select this folder, `focus-os-android`.
3. Let Gradle sync finish. It downloads the Android Gradle Plugin, Kotlin, and Compose libraries on first sync, so the computer needs internet for that step.
4. Connect the Fairphone Gen 6 with a USB cable, or start an emulator.
5. Press Run.

## Install on Fairphone Gen 6

1. On the phone, open Settings, then About phone.
2. Tap "Build number" seven times. This turns on Developer options.
3. Open Settings, then System, then Developer options.
4. Turn on "USB debugging".
5. Connect the phone to the computer with a USB cable.
6. On the phone, accept the "Allow USB debugging" prompt.
7. Build and install from Android Studio with Run, or from a terminal in this folder:

```
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

8. On the phone, open Settings, then Apps, then Default apps, then Home app.
9. Choose Focus OS.
10. Press the Home button. You should see the intent bar and the floating dock.

To test without making it the home screen, just open Focus OS from the normal app list. It also has a launcher entry for testing.

## Return to the old launcher

1. Open Settings, then Apps, then Default apps, then Home app.
2. Choose your previous launcher, for example Quickstep or the Fairphone launcher.
3. Press Home and confirm the old home screen is back.
4. Uninstall Focus OS from Settings, then Apps, then Focus OS, then Uninstall. Or from a terminal:

```
adb uninstall com.focusos.launcher
```

## Tests

```
./gradlew :app:testDebugUnitTest
```

The parser tests cover watch and youtube requests, alarm am and pm, call, apps, store, build note, install and open for Maps, Gmail, and YouTube, directions, install apk, create my app, unknown, and empty input.

## Honest limits

- This build is the home and intent layer of Focus OS running on Android, not a flashed ROM yet. Android, the Play Store, and Play Services are still underneath in this phase. The full system and custom ROM are later blocks.
- The tiny on-device AI model is not integrated yet. A rule-based parser routes intent today, and it is built as a replaceable block.
- The developer mini-apps catalogue in the store is a demo for now. User-made mini-apps are real and saved on the phone.
- Mini-apps are simple HTML pages in a sandbox. They are not full Android apps and cannot use phone hardware beyond what a web page can do.
- APK installs use Android's installer prompt. Focus OS does not check APK files for safety. Install only from sources you trust.
- Some apps may refuse to run on a future custom ROM because of Play Integrity checks. That does not affect this phase.
