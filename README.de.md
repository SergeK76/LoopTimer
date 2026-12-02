[English](README.md) · [**Deutsch**](README.de.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

Ein minimalistischer zyklischer Intervalltimer für Android mit Rundenbestätigung, wiederholten Signalen und einer klassischen oder 3D-Orbit-Countdown-Anzeige.

**[Neueste APK herunterladen](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · etwa 10 MB · ohne Internetzugriff, Werbung oder Tracking

## Warum LoopTimer

LoopTimer entstand aus einem einfachen Bedarf. Ein mir nahestehender Mensch erholte sich von einer Hüftprothese und lernte an Krücken wieder zu gehen. Der Ablauf war: eine feste Zeit ausruhen, gehen, solange der Alarm klingelt, dann tippen, um die nächste Pause zu starten. Wir fanden keinen Timer, der so funktioniert, also habe ich einen gebaut.

## Für wen

* Reha: regelmäßiges Gehen oder Übungen mit Pausen dazwischen.
* Intervalltraining, bei dem jede Runde erst beginnt, wenn du bereit bist.
* Regelmäßige Pausen bei der Arbeit oder beim Lernen.

## Funktionen

* **Jede Runde bestätigen:** Bei `00:00` wartet der Timer und wiederholt das Signal, bis du in der App oder in der Benachrichtigung auf **OK** tippst. **Stopp** gibt es nur in der App, mit Bestätigung.
* **Pausieren:** Pausiere den Timer und setze ihn in der App oder über die Benachrichtigung fort.
* **Intervall einstellen:** Wähle Stunden (`00–23`), Minuten (`00–59`) und Sekunden (`00–59`) über Drehregler oder nutze eine Voreinstellung. Halte eine Voreinstellung gedrückt, um ihre Dauer zu ändern. Die letzten vier gestarteten Intervalle erscheinen unter den Voreinstellungen und lassen sich schnell wiederverwenden.
* **Sitzung verfolgen:** Sieh die aktuelle Runde, den Wartezustand und die gesamte verstrichene Zeit.
* **Spaziergang-Modus (optional):** in Einstellungen → Spaziergänge einschalten. Tippe nach dem Signal auf **Spaziergang starten**: Signal, Vibration und Blitz stoppen, eine Stoppuhr läuft, und der Spaziergang-Ton spielt. Die Zielflagge speichert den Spaziergang und startet die nächste Pause. Bildschirm und Benachrichtigung zeigen die Nummer des heutigen Spaziergangs.
* **Spaziergang-Ton aus einem Ordner:** Wähle eine Melodie oder einen Ordner. Ein Ordner spielt wie ein Hörbuch: Dateien in natürlicher Reihenfolge (2 vor 10), ab der letzten Stelle, 30 Sekunden zurückgespult. Der Ton läuft als Medienwiedergabe: Lautstärketasten regeln ihn, und er geht an Kopfhörer.
* **Spaziergang-Verlauf:** Das Diagramm-Symbol in der Kopfzeile zeigt Summen für Tag, Woche, Monat oder Jahr; Pfeile springen zu Zeiträumen mit Spaziergängen. Den ersten Wochentag wählst du in den Einstellungen. Lange tippen löscht einen Spaziergang.
* **Signalton auswählen:** Höre Systemtöne für Alarm, Benachrichtigung und Klingelton vor oder wähle eine Audiodatei auf deinem Gerät. Ein eigener Schalter schaltet den Ton stumm, die gewählte Melodie bleibt dabei erhalten.
* **Vibration und Blitz:** Aktiviere Vibration oder Kamerablitz für Signale. Eine Vibration kann auch getestet werden.
* **Bildschirm steuern:** Schalte den Bildschirm beim Signal ein oder halte ihn während des Timers eingeschaltet.
* **Anzeige und Design wählen:** 3D-Orbit oder klassische Ziffern sowie helles oder dunkles Design. Hoch- und Querformat werden unterstützt. Für jedes Design stehen sechs Farbpaletten zur Wahl.
* **9 Sprachen:** Englisch, Russisch, Spanisch, Portugiesisch, Deutsch, Französisch, vereinfachtes Chinesisch, Hindi und Italienisch.
* **Im Hintergrund aktiv:** Jedes Rundenende wird als Android-Wecker geplant, daher kommt das Signal auch bei ausgeschaltetem Bildschirm und im Energiesparmodus pünktlich. Ein Foreground Service hält den Timer am Laufen; schließt Android die App, stellt sich der Timer wieder her.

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

* `app/src/main/java/io/github/sergek76/looptimer/` — App-Bildschirm, Timer-Service, Einstellungen und Übersetzungen.
* `app/src/main/res/` — Android-Ressourcen und App-Symbol.
* `gradle/wrapper/`, `gradlew` und `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — Workflow zum Erstellen der APK.
