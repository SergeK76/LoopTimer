[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [**Português**](README.pt.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [简体中文](README.zh-CN.md) · [हिन्दी](README.hi.md) · [Italiano](README.it.md)

# LoopTimer

Um temporizador cíclico de intervalos para Android, com confirmação de voltas, alertas repetidos e opção entre contagem clássica e órbita 3D.

## Recursos

* **Confirme cada volta:** ao chegar a `00:00`, o temporizador aguarda e repete o alerta até você tocar em **OK** no app ou na notificação. **STOP** encerra a sessão.
* **Configure o intervalo:** escolha horas (`00–23`), minutos (`00–59`) e segundos (`00–59`) nos seletores ou use uma predefinição.
* **Acompanhe a sessão:** veja a volta atual, o status de espera e o tempo total decorrido.
* **Escolha os sons:** ouça sons do sistema para alarme, notificação e toque, ou selecione um arquivo de áudio do dispositivo.
* **Vibração e flash:** ative a vibração ou o flash da câmera para os alertas. Há também um teste de vibração.
* **Controle a tela:** acenda a tela quando um alerta começar ou mantenha-a ligada durante o temporizador.
* **Escolha a aparência:** órbita 3D ou números clássicos, tema claro ou escuro.
* **9 idiomas:** inglês, russo, espanhol, português, alemão, francês, chinês simplificado, hindi e italiano.
* **Funciona em segundo plano:** um serviço em primeiro plano e um WakeLock mantêm o temporizador ativo com a tela bloqueada.

## Gerar o APK localmente

Você precisa do JDK 17 e do Android SDK Platform 34 com Build Tools 34.0.0. Instale o SDK do Android pelo Android Studio. Na primeira execução, o Gradle Wrapper baixa o Gradle 8.7. Se o Gradle não encontrar o SDK, informe o caminho em `local.properties` na raiz do projeto (`sdk.dir=/caminho/para/Android/Sdk`). Esse arquivo local é ignorado pelo Git.

Execute na raiz do projeto:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

O APK será criado em `app/build/outputs/apk/debug/app-debug.apk`.
A compilação local acima é para desenvolvimento. Para criar uma atualização com a mesma assinatura do GitHub Actions, use `prepareReleaseApk` com a chave do projeto configurada em `~/.android/looptimer/`.
O APK assinado fica em `app/build/outputs/distribution/`.

## Baixar o APK pelo GitHub Actions

O GitHub compila automaticamente quando a branch `main` é atualizada. Os APKs publicados estão em [Releases](https://github.com/SergeK76/LoopTimer/releases). Para iniciar uma compilação manual:

1. Abra a aba **Actions** e selecione **Build Android APK**.
2. Clique em **Run workflow**, escolha a branch `main` e inicie a compilação.
3. Após a compilação bem-sucedida, baixe o artefato `LoopTimer_<version>`. Ele contém `LoopTimer_<version>.apk`.
4. Extraia o arquivo no dispositivo Android e instale o APK. O Android pode pedir permissão para instalar dessa origem.
5. Para o temporizador funcionar melhor em segundo plano, permita notificações e defina o uso de bateria do LoopTimer como **Sem restrições**.

## Estrutura do projeto

* `app/src/main/java/com/example/looptimer/` — tela, serviço do temporizador, configurações e traduções.
* `app/src/main/res/` — recursos do Android e ícone do app.
* `gradle/wrapper/`, `gradlew` e `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflow para gerar o APK.
