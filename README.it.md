[English](README.md) · [Deutsch](README.de.md) · [Español](README.es.md) · [Français](README.fr.md) · [**Italiano**](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

Un timer a intervalli ciclici per Android, con conferma dei giri, avvisi ripetuti e visualizzazione classica o con orbita 3D.

**[Scarica l’APK più recente](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · circa 10 MB · senza accesso a internet, pubblicità o tracciamento

## Perché LoopTimer

LoopTimer è nato da un’esigenza semplice. Una persona a me cara si stava riprendendo da una protesi d’anca e reimparava a camminare con le stampelle. La routine era: riposare per un tempo stabilito, camminare finché suona l’allarme, poi toccare per avviare il riposo successivo. Non abbiamo trovato un timer che funzionasse così, quindi ne ho creato uno.

## Per chi è

* Riabilitazione: camminate o esercizi regolari con pause intermedie.
* Allenamenti a intervalli in cui ogni round inizia solo quando sei pronto.
* Pause regolari durante il lavoro o lo studio.

## Funzionalità

* **Conferma ogni giro:** quando il timer raggiunge `00:00`, attende e ripete l’avviso finché non tocchi **OK** nell’app o nella notifica. **Stop** è solo nell’app e chiede conferma.
* **Pausa:** metti in pausa e riprendi il timer dall’app o dalla notifica.
* **Imposta l’intervallo:** scegli ore (`00–23`), minuti (`00–59`) e secondi (`00–59`) con le rotelle oppure usa una preimpostazione. Tieni premuta una preimpostazione per cambiarne la durata. Gli ultimi quattro intervalli avviati compaiono sotto le preimpostazioni per riutilizzarli rapidamente.
* **Segui la sessione:** visualizza il giro corrente, lo stato di attesa e il tempo totale trascorso.
* **Modalità passeggiata (facoltativa):** attivala in Impostazioni → Passeggiate. Dopo il segnale tocca **Inizia passeggiata**: segnale, vibrazione e flash si fermano, un cronometro conta la passeggiata e suona il suono della passeggiata. La bandiera d’arrivo salva la passeggiata e avvia il riposo successivo. Schermo e notifica mostrano il numero della passeggiata di oggi.
* **Suono della passeggiata da una cartella:** scegli una melodia o una cartella. La cartella suona come un audiolibro: file in ordine naturale (2 prima di 10), da dove ti eri fermato, con 30 secondi di riavvolgimento. Il suono della passeggiata è riprodotto come media: lo regolano i tasti del volume e va nelle cuffie.
* **Cronologia passeggiate:** l’icona grafico nell’intestazione apre i totali per giorno, settimana, mese o anno; le frecce saltano ai periodi con passeggiate. Il primo giorno della settimana si sceglie nelle impostazioni. Tieni premuta una passeggiata per eliminarla.
* **Scegli i suoni:** ascolta in anteprima i suoni di sistema per sveglia, notifiche e chiamate, oppure scegli un file audio dal dispositivo. Un interruttore separato disattiva il suono senza perdere quello scelto.
* **Vibrazione e flash:** attiva la vibrazione o il flash della fotocamera per gli avvisi. È disponibile anche un test della vibrazione.
* **Controlla lo schermo:** riattiva lo schermo all’inizio di un avviso oppure mantienilo acceso durante il timer.
* **Scegli visualizzazione e tema:** orbita 3D o cifre classiche, tema chiaro o scuro. Funziona sia in verticale sia in orizzontale. Scegli tra sei palette di colori per ogni tema.
* **9 lingue:** inglese, russo, spagnolo, portoghese, tedesco, francese, cinese semplificato, hindi e italiano.
* **Funziona in background:** la fine di ogni giro è programmata come sveglia Android, quindi il segnale arriva puntuale a schermo spento e in risparmio energetico. Un servizio in primo piano mantiene attivo il timer e, se Android chiude l’app, il timer si ripristina.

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

* `app/src/main/java/io/github/sergek76/looptimer/` — schermata, servizio timer, impostazioni e traduzioni.
* `app/src/main/res/` — risorse Android e icona dell’app.
* `gradle/wrapper/`, `gradlew` e `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflowe per creare l’APK.
