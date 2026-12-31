# Limpador de Cache — projeto Android

Projeto Kotlin + Jetpack Compose, com interface escura e suporte a navegação por controle remoto/Android TV.

## O que faz
- Solicita acesso às estatísticas de uso do Android.
- Lista aplicativos instalados (incluindo opção para mostrar apps do sistema).
- Consulta e ordena o tamanho de cache reportado pelo Android.
- Permite selecionar/desmarcar aplicativos.
- Abre a tela de informações de cada aplicativo para que o usuário faça a limpeza manual.

## Limitação importante do Android
Aplicativos comuns não podem apagar silenciosamente o cache de outros aplicativos. O Android exige que o usuário confirme a ação nas configurações do app (ou use recursos especiais disponíveis apenas em cenários específicos de sistema/gerenciamento). Por isso, este projeto **não promete limpeza automática**. O valor de cache é uma estimativa/estatística fornecida pelo sistema e pode variar.

## Como gerar o APK
1. Instale o Android Studio atual e o Android SDK Platform 35.
2. Extraia esta pasta e abra `LimpadorDeCache` no Android Studio.
3. Aguarde a sincronização do Gradle. Use JDK 17.
4. Selecione **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. O APK de debug será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Primeiro uso
1. Abra o aplicativo.
2. Toque em **Permissão de uso**.
3. Na lista de acesso de uso, habilite **Limpador de Cache**.
4. Volte ao app e toque em **Escanear**.
5. Toque em **Abrir configurações** no aplicativo desejado e use a opção de armazenamento/cache do Android.

`QUERY_ALL_PACKAGES` é necessário para listar os aplicativos instalados. A distribuição pela Google Play pode exigir justificativa e aprovação para essa permissão.
