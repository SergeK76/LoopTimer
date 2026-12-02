[English](README.md) · [Deutsch](README.de.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [**Português**](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [简体中文](README.zh-CN.md)

# LoopTimer

Um temporizador cíclico de intervalos para Android, com confirmação de voltas, alertas repetidos e opção entre contagem clássica e órbita 3D.

**[Baixe o APK mais recente](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · cerca de 10 MB · sem acesso à internet, anúncios ou rastreamento

## Por que LoopTimer

O LoopTimer nasceu de uma necessidade simples. Uma pessoa próxima estava se recuperando de uma prótese de quadril e reaprendendo a andar de muletas. A rotina era: descansar por um tempo definido, caminhar enquanto o alarme toca e depois tocar na tela para começar o próximo descanso. Não encontramos nenhum temporizador que funcionasse assim, então criei um.

## Para quem é

* Reabilitação: caminhadas ou exercícios regulares com descanso entre eles.
* Treinos intervalados em que cada rodada começa só quando você está pronto.
* Pausas regulares no trabalho ou nos estudos.

## Recursos

* **Confirme cada volta:** ao chegar a `00:00`, o temporizador aguarda e repete o alerta até você tocar em **OK** no app ou na notificação. **Parar** existe só no app e pede confirmação.
* **Pausa:** pause e retome o temporizador no app ou pela notificação.
* **Configure o intervalo:** escolha horas (`00–23`), minutos (`00–59`) e segundos (`00–59`) nos seletores ou use uma predefinição. Toque e segure uma predefinição para alterar o tempo. Os quatro últimos intervalos iniciados aparecem abaixo das predefinições para reutilização rápida.
* **Acompanhe a sessão:** veja a volta atual, o status de espera e o tempo total decorrido.
* **Modo caminhada (opcional):** ative em Configurações → Caminhadas. Após o sinal, toque em **Iniciar caminhada**: sinal, vibração e flash param, um cronômetro conta a caminhada e o som da caminhada toca. A bandeira de chegada salva a caminhada e inicia o próximo descanso. A tela e a notificação mostram o número da caminhada de hoje.
* **Som da caminhada a partir de uma pasta:** escolha uma melodia ou uma pasta. A pasta toca como um audiolivro: arquivos em ordem natural (2 antes de 10), de onde parou, voltando 30 segundos. O som da caminhada toca como mídia: os botões de volume o controlam e ele vai para os fones.
* **Histórico de caminhadas:** o ícone de gráfico no cabeçalho abre totais por dia, semana, mês ou ano; as setas pulam para períodos com caminhadas. O primeiro dia da semana é escolhido nas Configurações. Toque e segure uma caminhada para apagá-la.
* **Escolha os sons:** ouça sons do sistema para alarme, notificação e toque, ou selecione um arquivo de áudio do dispositivo. Um interruptor separado desativa o som sem perder o toque escolhido.
* **Vibração e flash:** ative a vibração ou o flash da câmera para os alertas. Há também um teste de vibração.
* **Controle a tela:** acenda a tela quando um alerta começar ou mantenha-a ligada durante o temporizador.
* **Escolha a aparência:** órbita 3D ou números clássicos, tema claro ou escuro. Funciona na vertical e na horizontal. Escolha entre seis paletas de cores para cada tema.
* **9 idiomas:** inglês, russo, espanhol, português, alemão, francês, chinês simplificado, hindi e italiano.
* **Funciona em segundo plano:** o fim de cada volta é agendado como alarme do Android, então o sinal chega na hora com a tela apagada e na economia de bateria. Um serviço em primeiro plano mantém o temporizador e, se o Android fechar o app, o temporizador se restaura.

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

* `app/src/main/java/io/github/sergek76/looptimer/` — tela, serviço do temporizador, configurações e traduções.
* `app/src/main/res/` — recursos do Android e ícone do app.
* `gradle/wrapper/`, `gradlew` e `gradlew.bat` — Gradle Wrapper.
* `.github/workflows/build_apk.yml` — workflow para gerar o APK.
