[**English**](README.md) · [Deutsch](README.de.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

A minimalist cyclic interval timer for Android, with loop confirmation, repeated alerts, and a choice of 3D orbit or classic countdown display.

**[Download the latest APK](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · about 10 MB · no internet access, ads, or tracking

## Why LoopTimer

LoopTimer started with a simple need. Someone close to me was recovering after a hip replacement and learning to walk again on crutches. The routine was: rest for a set time, walk while the alarm keeps ringing, then tap to start the next rest. We couldn't find a timer that worked this way, so I built one.

## Who it's for

* Rehabilitation: regular walks or exercises with rest in between.
* Interval workouts where each round starts only when you are ready.
* Regular breaks from work or study.

## Features

* **Confirm each loop:** when the timer reaches `00:00`, it waits and keeps alerting until you tap **OK** in the app or its notification. **Stop** is available only in the app and asks for confirmation.
* **Pause anytime:** pause and resume the timer in the app or from its notification.
* **Set an interval:** choose hours (`00–23`), minutes (`00–59`), and seconds (`00–59`) with scroll wheels, or use a preset. Long-press a preset to change its time. The last four intervals you started appear below the presets for quick reuse.
* **Track your session:** see the current loop, waiting status, and total elapsed time.
* **Walk mode (optional):** turn it on in Settings → Walks. After the signal, tap **Start walk**: the signal, vibration and flash stop, a stopwatch counts the walk, and the walk sound plays. Tap the finish flag to save the walk and start the next rest. The screen and notification show today's walk number.
* **Walk sound from a folder:** pick a melody or a folder for the walk. A folder plays like an audiobook: files in natural order (2 before 10), resuming where you stopped, rewound by 30 seconds. The walk sound plays as media, so the volume buttons control it and it goes to headphones.
* **Walk history:** the chart icon in the header opens walk totals for a day, week, month or year, with arrows to move between periods that have walks. Choose the first day of the week in Settings. Long-press a walk to delete it.
* **Choose alert sounds:** preview system alarm, notification, and ringtone sounds, or select an audio file from your device. A separate switch turns sound off without losing your selected sound.
* **Use vibration and flash:** enable vibration or the camera flash for alerts. The app also offers a test vibration.
* **Control the screen:** wake the screen when an alert starts or keep it on while the timer runs.
* **Choose a display and theme:** use the 3D orbit or classic digits, and switch between light and dark themes. Portrait and landscape layouts are supported. Pick one of six color palettes for each theme.
* **Use your language:** English, Russian, Spanish, Portuguese, German, French, Simplified Chinese, Hindi, and Italian.
* **Keep timing in the background:** each lap end is scheduled as an Android alarm clock, so the signal arrives on time with the screen off and in battery saver mode. A foreground service keeps the timer running, and if Android closes the app, the timer restores itself.

## Build the APK locally

You need JDK 17 and Android SDK Platform 34 with Build Tools 34.0.0. You can install the Android SDK through Android Studio. The Wrapper downloads Gradle 8.7 the first time you run it. If Gradle cannot find the Android SDK, set its path in `local.properties` in the project root (`sdk.dir=/path/to/Android/Sdk`). This machine-specific file is ignored by Git.

Run this from the project root:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.
Local builds above are for development. To build an update that matches GitHub Actions, use `prepareReleaseApk` with the project signing key configured in `~/.android/looptimer/`.
Find the signed APK in `app/build/outputs/distribution/`.

## Download an APK from GitHub Actions

GitHub builds automatically when changes reach `main`. Download published APKs from [Releases](https://github.com/SergeK76/LoopTimer/releases). To run a build manually:

1. Open the repository's **Actions** tab and select **Build Android APK**.
2. Click **Run workflow**, choose the `main` branch, and start the run.
3. After a successful run, download the `LoopTimer_<version>` artifact. It contains `LoopTimer_<version>.apk`.
4. Extract the archive on your Android device and install the APK. Android may ask you to allow installation from that source.
5. For more reliable background timing, allow notifications and set LoopTimer's battery use to **Unrestricted** in Android settings.

## Project layout

* `app/src/main/java/io/github/sergek76/looptimer/` — app screen, timer service, settings, and translations.
* `app/src/main/res/` — Android resources and launcher icon.
* `gradle/wrapper/`, `gradlew`, and `gradlew.bat` — the Gradle Wrapper.
* `.github/workflows/build_apk.yml` — APK build and release workflow.
