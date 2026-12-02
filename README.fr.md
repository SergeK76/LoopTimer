[English](README.md) · [Deutsch](README.de.md) · [Español](README.es.md) · [**Français**](README.fr.md) · [Italiano](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

Un minuteur d’intervalles cyclique minimaliste pour Android, avec confirmation des tours, alertes répétées et affichage classique ou en orbite 3D.

**[Télécharger le dernier APK](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · environ 10 Mo · sans accès à Internet, publicité ni pistage

## Pourquoi LoopTimer

LoopTimer est né d’un besoin simple. Une personne qui m’est chère se remettait d’une prothèse de hanche et réapprenait à marcher avec des béquilles. Le principe : se reposer un temps défini, marcher tant que l’alarme sonne, puis appuyer pour lancer le repos suivant. Nous n’avons trouvé aucun minuteur qui fonctionne ainsi, alors j’en ai créé un.

## Pour qui

* Rééducation : marche ou exercices réguliers avec des pauses entre les séances.
* Entraînement fractionné où chaque tour ne commence que lorsque vous êtes prêt.
* Pauses régulières au travail ou pendant les études.

## Fonctionnalités

* **Confirmer chaque tour :** à `00:00`, le minuteur attend et répète l’alerte jusqu’à ce que vous touchiez **OK** dans l’application ou la notification. **Arrêter** n’existe que dans l’application et demande une confirmation.
* **Pause :** mettez le minuteur en pause et reprenez-le dans l’application ou depuis la notification.
* **Régler l’intervalle :** choisissez les heures (`00–23`), les minutes (`00–59`) et les secondes (`00–59`) avec les molettes, ou utilisez un préréglage. Appuyez longuement sur un préréglage pour modifier sa durée. Les quatre derniers intervalles lancés s’affichent sous les préréglages pour être réutilisés rapidement.
* **Suivre la session :** consultez le tour en cours, l’état d’attente et la durée totale écoulée.
* **Mode promenade (facultatif) :** activez-le dans Paramètres → Promenades. Après le signal, touchez **Commencer la promenade** : signal, vibration et flash s’arrêtent, un chronomètre compte la promenade et le son de promenade joue. Le drapeau d’arrivée enregistre la promenade et lance le repos suivant. L’écran et la notification affichent le numéro de la promenade du jour.
* **Son de promenade depuis un dossier :** choisissez une mélodie ou un dossier. Le dossier se lit comme un livre audio : fichiers dans l’ordre naturel (2 avant 10), reprise là où vous vous êtes arrêté, avec un retour de 30 secondes. Le son de promenade est lu comme un média : les boutons de volume le règlent et il passe dans les écouteurs.
* **Historique des promenades :** l’icône graphique de l’en-tête ouvre les totaux par jour, semaine, mois ou année ; les flèches sautent aux périodes avec des promenades. Le premier jour de la semaine se choisit dans les paramètres. Un appui long supprime une promenade.
* **Choisir une sonnerie :** écoutez les sons système d’alarme, de notification et d’appel, ou sélectionnez un fichier audio sur votre appareil. Un interrupteur dédié coupe le son sans perdre la sonnerie choisie.
* **Vibration et flash :** activez la vibration ou le flash de l’appareil photo pour les alertes. Un test de vibration est également disponible.
* **Contrôler l’écran :** réveillez l’écran au début d’une alerte ou gardez-le allumé pendant le minuteur.
* **Choisir l’affichage et le thème :** orbite 3D ou chiffres classiques, thème clair ou sombre. Les modes portrait et paysage sont pris en charge. Six palettes de couleurs au choix pour chaque thème.
* **9 langues :** anglais, russe, espagnol, portugais, allemand, français, chinois simplifié, hindi et italien.
* **Fonctionnement en arrière-plan :** chaque fin de tour est programmée comme une alarme Android, le signal arrive donc à l’heure écran éteint et en économie d’énergie. Un service de premier plan maintient le minuteur et, si Android ferme l’application, le minuteur se restaure.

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

* `app/src/main/java/io/github/sergek76/looptimer/` — écran, service du minuteur, paramètres et traductions.
* `app/src/main/res/` — ressources Android et icône de l’application.
* `gradle/wrapper/`, `gradlew` et `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflow de compilation de l’APK.
