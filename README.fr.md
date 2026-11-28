[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [Português](README.pt.md) · [Deutsch](README.de.md) · [**Français**](README.fr.md) · [简体中文](README.zh-CN.md) · [हिन्दी](README.hi.md) · [Italiano](README.it.md)

# LoopTimer

Un minuteur d’intervalles cyclique minimaliste pour Android, avec confirmation des tours, alertes répétées et affichage classique ou en orbite 3D.

## Fonctionnalités

* **Confirmer chaque tour :** à `00:00`, le minuteur attend et répète l’alerte jusqu’à ce que vous appuyiez sur **OK** dans l’application ou la notification. **STOP** termine la session.
* **Régler l’intervalle :** choisissez les heures (`00–23`), les minutes (`00–59`) et les secondes (`00–59`) avec les molettes, ou utilisez un préréglage.
* **Suivre la session :** consultez le tour en cours, l’état d’attente et la durée totale écoulée.
* **Choisir une sonnerie :** écoutez les sons système d’alarme, de notification et d’appel, ou sélectionnez un fichier audio sur votre appareil.
* **Vibration et flash :** activez la vibration ou le flash de l’appareil photo pour les alertes. Un test de vibration est également disponible.
* **Contrôler l’écran :** réveillez l’écran au début d’une alerte ou gardez-le allumé pendant le minuteur.
* **Choisir l’affichage et le thème :** orbite 3D ou chiffres classiques, thème clair ou sombre.
* **9 langues :** anglais, russe, espagnol, portugais, allemand, français, chinois simplifié, hindi et italien.
* **Fonctionnement en arrière-plan :** un service de premier plan et un WakeLock maintiennent le minuteur actif lorsque l’écran est verrouillé.

## Créer l’APK localement

Vous avez besoin du JDK 17 et d’Android SDK Platform 34 avec Build Tools 34.0.0. Vous pouvez installer le SDK Android avec Android Studio. Au premier lancement, le Gradle Wrapper télécharge Gradle 8.7. Si Gradle ne trouve pas le SDK, indiquez son chemin dans `local.properties`, à la racine du projet (`sdk.dir=/chemin/vers/Android/Sdk`). Ce fichier local est ignoré par Git.

Lancez la commande depuis la racine du projet :

* macOS / Linux : `./gradlew assembleDebug`
* Windows : `gradlew.bat assembleDebug`

L’APK sera créée dans `app/build/outputs/apk/debug/app-debug.apk`.
La compilation locale ci-dessus sert au développement. Pour produire une mise à jour portant la même signature que GitHub Actions, utilisez `prepareReleaseApk` avec la clé du projet configurée dans `~/.android/looptimer/`.
L’APK signée se trouve dans `app/build/outputs/distribution/`.

## Télécharger l’APK depuis GitHub Actions

GitHub lance automatiquement la compilation à chaque mise à jour de `main`. Les APK publiés sont disponibles dans [Releases](https://github.com/SergeK76/LoopTimer/releases). Pour lancer une compilation manuellement :

1. Ouvrez l’onglet **Actions** et sélectionnez **Build Android APK**.
2. Cliquez sur **Run workflow**, choisissez la branche `main` et lancez la compilation.
3. Une fois la compilation réussie, téléchargez l’artefact `LoopTimer_<version>`. Il contient `LoopTimer_<version>.apk`.
4. Extrayez l’archive sur votre appareil Android et installez l’APK. Android peut vous demander d’autoriser les installations depuis cette source.
5. Pour améliorer le fonctionnement en arrière-plan, autorisez les notifications et réglez l’utilisation de la batterie de LoopTimer sur **Sans restriction**.

## Structure du projet

* `app/src/main/java/com/example/looptimer/` — écran, service du minuteur, paramètres et traductions.
* `app/src/main/res/` — ressources Android et icône de l’application.
* `gradle/wrapper/`, `gradlew` et `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflow de compilation de l’APK.
