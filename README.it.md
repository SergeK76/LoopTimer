[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [Português](README.pt.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [简体中文](README.zh-CN.md) · [हिन्दी](README.hi.md) · [**Italiano**](README.it.md)

# LoopTimer

Un timer a intervalli ciclici per Android, con conferma dei giri, avvisi ripetuti e visualizzazione classica o con orbita 3D.

## Funzionalità

* **Conferma ogni giro:** quando il timer raggiunge `00:00`, attende e ripete l’avviso finché non tocchi **OK** nell’app o nella notifica. **STOP** termina la sessione.
* **Imposta l’intervallo:** scegli ore (`00–23`), minuti (`00–59`) e secondi (`00–59`) con le rotelle oppure usa un preset.
* **Segui la sessione:** visualizza il giro corrente, lo stato di attesa e il tempo totale trascorso.
* **Scegli i suoni:** ascolta in anteprima i suoni di sistema per sveglia, notifiche e chiamate, oppure scegli un file audio dal dispositivo.
* **Vibrazione e flash:** attiva la vibrazione o il flash della fotocamera per gli avvisi. È disponibile anche un test della vibrazione.
* **Controlla lo schermo:** riattiva lo schermo all’inizio di un avviso oppure mantienilo acceso durante il timer.
* **Scegli visualizzazione e tema:** orbita 3D o cifre classiche, tema chiaro o scuro.
* **9 lingue:** inglese, russo, spagnolo, portoghese, tedesco, francese, cinese semplificato, hindi e italiano.
* **Funziona in background:** un servizio in primo piano e un WakeLock mantengono attivo il timer con lo schermo bloccato.

## Creare l’APK in locale

Servono JDK 17 e Android SDK Platform 34 con Build Tools 34.0.0. Puoi installare Android SDK tramite Android Studio. Al primo avvio, Gradle Wrapper scarica Gradle 8.7. Se Gradle non trova l’SDK, indica il percorso in `local.properties` nella cartella principale del progetto (`sdk.dir=/percorso/Android/Sdk`). Questo file locale è ignorato da Git.

Esegui dalla cartella principale del progetto:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

L’APK viene creata in `app/build/outputs/apk/debug/app-debug.apk`.
La compilazione locale sopra è destinata allo sviluppo. Per creare un aggiornamento con la stessa firma di GitHub Actions, usa `prepareReleaseApk` con la chiave del progetto configurata in `~/.android/looptimer/`.
L’APK firmato si trova in `app/build/outputs/distribution/`.

## Scaricare l’APK da GitHub Actions

GitHub avvia la compilazione automaticamente quando aggiorni `main`. Gli APK pubblicati sono disponibili in [Releases](https://github.com/SergeK76/LoopTimer/releases). Per avviare una compilazione manuale:

1. Apri la scheda **Actions** e seleziona **Build Android APK**.
2. Fai clic su **Run workflow**, scegli il branch `main` e avvia la compilazione.
3. Dopo la compilazione riuscita, scarica l’artefatto `LoopTimer_<version>`. Contiene `LoopTimer_<version>.apk`.
4. Estrai l’archivio sul dispositivo Android e installa l’APK. Android potrebbe chiederti di consentire l’installazione da questa fonte.
5. Per migliorare il funzionamento in background, consenti le notifiche e imposta l’uso della batteria di LoopTimer su **Senza restrizioni**.

## Struttura del progetto

* `app/src/main/java/com/example/looptimer/` — schermata, servizio timer, impostazioni e traduzioni.
* `app/src/main/res/` — risorse Android e icona dell’app.
* `gradle/wrapper/`, `gradlew` e `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflowe per creare l’APK.
