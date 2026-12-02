# Changelog

## 1.3

- Walk mini player: while a walk plays sound from a folder, the walk screen shows the file title, its number in the folder, the position and length, and buttons for previous file, back 15 s, pause/play, forward 15 s and next file. In portrait the player sits above the walk card, away from "Finish walk"; in landscape it is a full-width bar at the bottom.
- The file title comes from the mp3 tag (or the file name if there is no tag); a setting in the Walks section switches it to the file name only. Long titles scroll.
- Walk sound now plays through Media3: pause stops only the sound while the walk stopwatch keeps running; the sound pauses during a call and when headphones are unplugged; headphone and Bluetooth buttons work like in audiobook players (next/previous jump 15 s forward/back). Previous file goes to the start of the current file if more than 3 s have played.
- The player also shows in the notification shade and on the lock screen.
- "Wake the phone on signal" now also shows a window with the confirm button over the lock screen, or a pop-up notification if the phone is unlocked and the app is in the background. On Android 14 the app warns if the full-screen permission is off.
- Walk history for a day lists each walk's start time and duration ("27 min", "1 h 05 min").
- The main screen no longer shows the walk number and total time; walks today are shown only in walk mode. The lap confirmation text is centered on two lines, and confirm buttons no longer wrap text.
- Landscape: the left card keeps one height for the wheel, countdown, signal and walk, starts right under the header, and the wheel rows near the center have more space.
- The flying car can now appear upside down.

## 1.2

- The end of each lap now uses an Android alarm clock wake-up, so the signal arrives on time with the screen off and in battery saver mode (Huawei/EMUI included). An alarm icon shows in the status bar while a lap runs.
- On first launch the app asks once to run without battery restrictions.
- Stop now exists only inside the app and asks for confirmation; the Stop button is gone from the notification.
- Walk mode (off by default, in Settings): after the lap signal, the notification button starts a walk with a stopwatch. The lap signal, vibration and flash stop completely, and the walk sound starts instead. There is no vibration or flash during the walk. A finish flag ends the walk and starts the next lap. Stopping during a walk saves it.
- Walk sound has its own switch and choice in Settings (shown only in walk mode): a melody or a folder. The regular lap signal is always a single melody; a folder cannot be chosen for it.
- Walk sound from a folder: audio files play one after another in natural order (2 before 10), like an audiobook, and resume where they stopped. When the walk sound starts, the folder rewinds by 30 seconds (into the previous file if less than 30 seconds had played). A "Start folder over" button resets it. The walk sound (folder or melody) plays as media: the volume buttons adjust it directly, it goes to headphones, and it quiets down during a call. The end-of-lap signal still plays as an alarm.
- Walk history is a separate screen opened by the chart icon in the header: totals and walks for a day, week, month and year. The arrows jump to the nearest period with walks and turn off when there are none. A walk belongs to the day it started; a walk can be deleted with a long press.
- Settings have a separate Walks section: walk mode, walk sound and the first day of the week (phone default, Monday or Sunday).
- During a walk the screen and the notification show today's walk number instead of the lap number. In landscape the walk view is one centered block, and the star animation keeps running.
- The status bar icon now matches the app icon (a stopwatch with 42) in one color.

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
