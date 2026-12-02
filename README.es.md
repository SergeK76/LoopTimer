[English](README.md) · [Deutsch](README.de.md) · [**Español**](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

Un temporizador cíclico por intervalos para Android, con confirmación de vueltas, alertas repetidas y una pantalla de cuenta atrás clásica o con órbita 3D.

**[Descarga el APK más reciente](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · unos 10 MB · sin acceso a internet, anuncios ni rastreo

## Por qué LoopTimer

LoopTimer nació de una necesidad sencilla. Una persona muy cercana se recuperaba de una prótesis de cadera y volvía a aprender a caminar con muletas. La rutina era: descansar un tiempo fijo, caminar mientras suena la alarma y luego pulsar para empezar el siguiente descanso. No encontramos ningún temporizador que funcionara así, así que creé uno.

## Para quién es

* Rehabilitación: caminatas o ejercicios regulares con descansos entre ellos.
* Entrenamientos por intervalos en los que cada ronda empieza solo cuando estás listo.
* Pausas regulares en el trabajo o los estudios.

## Funciones

* **Confirma cada vuelta:** al llegar a `00:00`, el temporizador espera y repite la alerta hasta que pulses **OK** en la aplicación o en la notificación. **Detener** solo está en la aplicación y pide confirmación.
* **Pausa:** pausa y reanuda el temporizador desde la aplicación o desde la notificación.
* **Configura el intervalo:** elige horas (`00–23`), minutos (`00–59`) y segundos (`00–59`) con ruedas o usa un preajuste. Mantén pulsado un preajuste para cambiar su duración. Los cuatro últimos intervalos que iniciaste aparecen debajo de los preajustes para reutilizarlos rápidamente.
* **Consulta la sesión:** muestra la vuelta actual, el estado de espera y el tiempo total transcurrido.
* **Modo paseo (opcional):** actívalo en Ajustes → Paseos. Tras la señal, pulsa **Empezar paseo**: la señal, la vibración y el flash se detienen, un cronómetro cuenta el paseo y suena el sonido del paseo. La bandera de meta guarda el paseo e inicia el siguiente descanso. La pantalla y la notificación muestran el número del paseo de hoy.
* **Sonido de paseo desde una carpeta:** elige una melodía o una carpeta. La carpeta suena como un audiolibro: archivos en orden natural (2 antes que 10), desde donde se quedó, con 30 segundos de retroceso. El sonido del paseo se reproduce como multimedia: lo controlan los botones de volumen y va a los auriculares.
* **Historial de paseos:** el icono de gráfico de la cabecera abre los totales por día, semana, mes o año; las flechas saltan a periodos con paseos. El primer día de la semana se elige en Ajustes. Mantén pulsado un paseo para borrarlo.
* **Elige sonidos:** previsualiza sonidos del sistema para alarmas, notificaciones y llamadas, o selecciona un archivo de audio del dispositivo. Un interruptor aparte desactiva el sonido sin perder el tono elegido.
* **Vibración y flash:** activa la vibración o el flash de la cámara para las alertas. También hay una prueba de vibración.
* **Controla la pantalla:** despiértala cuando comience una alerta o mantenla encendida mientras corre el temporizador.
* **Elige aspecto y tema:** órbita 3D o cifras clásicas, tema claro u oscuro. Funciona en vertical y en horizontal. Elige entre seis paletas de colores para cada tema.
* **9 idiomas:** inglés, ruso, español, portugués, alemán, francés, chino simplificado, hindi e italiano.
* **Funciona en segundo plano:** el final de cada vuelta se programa como una alarma de Android, así la señal llega a tiempo con la pantalla apagada y en ahorro de batería. Un servicio en primer plano mantiene el temporizador y, si Android cierra la app, el temporizador se restaura.

## Compilar el APK localmente

Necesitas JDK 17 y Android SDK Platform 34 con Build Tools 34.0.0. Puedes instalar el SDK de Android con Android Studio. La primera vez, Gradle Wrapper descargará Gradle 8.7. Si Gradle no encuentra el SDK, indica su ruta en `local.properties` en la raíz del proyecto (`sdk.dir=/ruta/a/Android/Sdk`). Git ignora este archivo local.

Ejecuta desde la raíz del proyecto:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

El APK se creará en `app/build/outputs/apk/debug/app-debug.apk`.
La compilación local anterior es para desarrollo. Para crear una actualización con la misma firma que GitHub Actions, usa `prepareReleaseApk` con la clave del proyecto configurada en `~/.android/looptimer/`.
El APK firmado se guarda en `app/build/outputs/distribution/`.

## Descargar un APK desde GitHub Actions

GitHub compila automáticamente al actualizar `main`. Descarga los APK publicados en [Releases](https://github.com/SergeK76/LoopTimer/releases). Para iniciar una compilación manual:

1. Abre la pestaña **Actions** y selecciona **Build Android APK**.
2. Pulsa **Run workflow**, elige la rama `main` e inicia la compilación.
3. Cuando termine correctamente, descarga el artefacto `LoopTimer_<version>`. Contiene `LoopTimer_<version>.apk`.
4. Extrae el archivo en tu dispositivo Android e instala el APK. Android puede pedir permiso para instalar desde esa fuente.
5. Para que el temporizador funcione mejor en segundo plano, permite las notificaciones y configura el uso de batería de LoopTimer como **Sin restricciones**.

## Estructura del proyecto

* `app/src/main/java/io/github/sergek76/looptimer/` — pantalla, servicio del temporizador, ajustes y traducciones.
* `app/src/main/res/` — recursos de Android e icono de la aplicación.
* `gradle/wrapper/`, `gradlew` y `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflow para compilar el APK.
