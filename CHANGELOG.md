# Changelog

## Unreleased

- The end of each lap now uses an Android alarm clock wake-up, so the signal arrives on time with the screen off and in battery saver mode (Huawei/EMUI included). An alarm icon shows in the status bar while a lap runs.
- On first launch the app asks once to run without battery restrictions.
- Stop now exists only inside the app and asks for confirmation; the Stop button is gone from the notification.
- Signal from a folder: pick a folder and its audio files play one after another in natural order (2 before 10), like an audiobook. The signal resumes where it stopped, and a "Start folder over" button resets it. The folder plays as an alarm, so it is audible in silent mode.
- Walk mode (off by default, in Settings): after the signal, the notification button starts a walk with a stopwatch while the sound keeps playing; a finish flag ends the walk and starts the next lap. Walks are saved by calendar day (a walk belongs to the day it started), shown in a history screen, and can be deleted with a long press. Stopping during a walk saves it.

## 1.1

- Added the Gradle 8.7 Wrapper.
- Updated the APK workflow to build through the Wrapper.
- Made Android display the notification countdown without repeated app updates.
- Added a separate settings screen with language and theme options.
- Added a two-column timer layout for wide windows.
- Configured local and GitHub releases to use one signing key.
- Added pause and resume in the app and compact controls in the notification.
- Refined the layout for wide windows and added sparks when the orbiting dot is tapped.
- Enabled automatic APK releases from the main branch.
- Added preset editing by long press and a row of the four most recent intervals.
- Reworked the duration wheels for faster, more readable selection.
- Added a separate sound on/off switch; the silent option no longer plays the default alarm.
- Reduced battery use while the app is in the background and kept long sessions reliable.
- Added six color palettes for the dark theme and six for the light theme.
- Moved the app to its own package name and added unit tests.
- The timer now restores itself if Android closes the app while it runs.
- Unified the look of dialogs and added a hint for editing presets.
