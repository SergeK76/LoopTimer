[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [Português](README.pt.md) · [**Deutsch**](README.de.md) · [Français](README.fr.md) · [简体中文](README.zh-CN.md) · [हिन्दी](README.hi.md) · [Italiano](README.it.md)

# LoopTimer

Ein minimalistischer zyklischer Intervalltimer für Android mit Rundenbestätigung, wiederholten Signalen und einer klassischen oder 3D-Orbit-Countdown-Anzeige.

## Funktionen

* **Jede Runde bestätigen:** Bei `00:00` wartet der Timer und wiederholt das Signal, bis du in der App oder in der Benachrichtigung auf **OK** tippst. **STOP** beendet die Sitzung.
* **Intervall einstellen:** Wähle Stunden (`00–23`), Minuten (`00–59`) und Sekunden (`00–59`) über Drehregler oder nutze eine Voreinstellung.
* **Sitzung verfolgen:** Sieh die aktuelle Runde, den Wartezustand und die gesamte verstrichene Zeit.
* **Signalton auswählen:** Höre Systemtöne für Alarm, Benachrichtigung und Klingelton vor oder wähle eine Audiodatei auf deinem Gerät.
* **Vibration und Blitz:** Aktiviere Vibration oder Kamerablitz für Signale. Eine Vibration kann auch getestet werden.
* **Bildschirm steuern:** Schalte den Bildschirm beim Signal ein oder halte ihn während des Timers eingeschaltet.
* **Anzeige und Design wählen:** 3D-Orbit oder klassische Ziffern sowie helles oder dunkles Design.
* **9 Sprachen:** Englisch, Russisch, Spanisch, Portugiesisch, Deutsch, Französisch, vereinfachtes Chinesisch, Hindi und Italienisch.
* **Im Hintergrund aktiv:** Ein Foreground Service und ein WakeLock halten den Timer bei gesperrtem Bildschirm am Laufen.

## APK lokal erstellen

Du brauchst JDK 17 sowie Android SDK Platform 34 mit Build Tools 34.0.0. Das Android SDK kannst du über Android Studio installieren. Beim ersten Start lädt der Gradle Wrapper Gradle 8.7 herunter. Wenn Gradle das Android SDK nicht findet, trage den Pfad in `local.properties` im Projektstamm ein (`sdk.dir=/Pfad/zu/Android/Sdk`). Diese lokale Datei wird von Git ignoriert.

Führe den Befehl im Projektstamm aus:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

Die APK wird unter `app/build/outputs/apk/debug/app-debug.apk` erstellt.
Der lokale Build oben dient der Entwicklung. Für ein Update mit derselben Signatur wie in GitHub Actions verwende `prepareReleaseApk` mit dem Projektschlüssel in `~/.android/looptimer/`.
Die signierte APK liegt unter `app/build/outputs/distribution/`.

## APK über GitHub Actions herunterladen

GitHub erstellt bei Änderungen an `main` automatisch einen Build. Veröffentlichte APKs findest du unter [Releases](https://github.com/SergeK76/LoopTimer/releases). So startest du einen Build manuell:

1. Öffne den Tab **Actions** und wähle **Build Android APK**.
2. Klicke auf **Run workflow**, wähle den Branch `main` und starte den Build.
3. Nach erfolgreichem Build lade das Artefakt `LoopTimer_<version>` herunter. Es enthält `LoopTimer_<version>.apk`.
4. Entpacke das Archiv auf deinem Android-Gerät und installiere die APK. Android fragt möglicherweise, ob Installationen aus dieser Quelle erlaubt sind.
5. Erlaube Benachrichtigungen und stelle den Akkuverbrauch für LoopTimer auf **Uneingeschränkt**, damit der Timer zuverlässiger im Hintergrund läuft.

## Projektstruktur

* `app/src/main/java/com/example/looptimer/` — App-Bildschirm, Timer-Service, Einstellungen und Übersetzungen.
* `app/src/main/res/` — Android-Ressourcen und App-Symbol.
* `gradle/wrapper/`, `gradlew` und `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — Workflow zum Erstellen der APK.
