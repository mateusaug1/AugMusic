::: {align="center"}
`<img src="assets/icon_music_app.png" alt="WMusic" width="112" />`{=html}

```{=html}
<h1>
```
WMusic
```{=html}
</h1>
```
```{=html}
<p>
```
`<strong>`{=html}Sua música. Seu estilo. Sua
experiência.`</strong>`{=html}
```{=html}
</p>
```
```{=html}
<p>
```
`<img src="https://img.shields.io/badge/Android-App-10120F?style=flat-square&logo=android&logoColor=F8A5D2" alt="Android" />`{=html}
`<img src="https://img.shields.io/badge/Kotlin-Development-10120F?style=flat-square&logo=kotlin&logoColor=F8A5D2" alt="Kotlin" />`{=html}
`<img src="https://img.shields.io/badge/Version-130.0.0-10120F?style=flat-square&labelColor=F8A5D2" alt="Versão 130.0.0" />`{=html}
`<img src="https://img.shields.io/badge/Status-Em%20desenvolvimento-F8A5D2?style=flat-square&labelColor=10120F" alt="Em desenvolvimento" />`{=html}
```{=html}
</p>
```
```{=html}
<p>
```
`<a href="https://github.com/mateusaug1/AugMusic">`{=html}Repositório`</a>`{=html}
·
`<a href="https://github.com/mateusaug1/AugMusic/issues">`{=html}Reportar
problema`</a>`{=html} ·
`<a href="https://github.com/mateusaug1/AugMusic/issues">`{=html}Solicitar
recurso`</a>`{=html}
```{=html}
</p>
```
:::

------------------------------------------------------------------------

## Sobre

O **WMusic** é um aplicativo Android de reprodução musical desenvolvido
em Kotlin e Jetpack Compose. Ele reúne uma biblioteca local, ferramentas
de reprodução e um modo Online integrado ao YouTube.

O projeto segue uma identidade visual escura e minimalista, com foco em
personalização, organização e controle da experiência de uso.

## Recursos

### Reprodução local

-   Leitura e organização de músicas armazenadas no dispositivo.
-   Biblioteca por músicas, álbuns e artistas.
-   Favoritos e playlists.
-   Fila de reprodução e controles de reprodução.
-   Player compacto e player em tela cheia.
-   Reprodução em segundo plano com Media3.
-   Letras de músicas e busca de letras pelo LRCLIB.
-   Equalizador de 10 bandas e efeitos de áudio.
-   Temporizador de desligamento.
-   Personalização da interface e do comportamento do player.

### Modo Online

O modo Online da versão 130 utiliza exclusivamente serviços do YouTube.

-   Pesquisa de músicas e vídeos com a YouTube Data API v3.
-   Exploração de conteúdos em alta.
-   Player incorporado ao aplicativo.
-   Abas Início, Pesquisar e Biblioteca.
-   Músicas salvas, playlists, histórico e mais ouvidas.
-   Fila de reprodução, velocidade, repetição e reprodução aleatória.
-   Letras sincronizadas quando disponíveis.

**O modo Online não possui integração com Spotify.** A versão 130
removeu o Spotify do aplicativo. Também não oferece download nem
extração de áudio do YouTube.

### Privacidade e segurança

-   Dados da biblioteca Online armazenados localmente no dispositivo.
-   Chave da API informada pelo usuário protegida com Android Keystore.
-   Restrições de navegação no player incorporado.
-   Bloqueio de tráfego sem HTTPS.
-   Regras de backup para dados do modo Online.

## Capturas de tela

::: {align="center"}
`<img src="assets/screenshots/img1.png" alt="Tela do WMusic" width="31%" />`{=html}
`<img src="assets/screenshots/img2.png" alt="Interface do WMusic" width="31%" />`{=html}
`<img src="assets/screenshots/img4.png" alt="Player do WMusic" width="31%" />`{=html}
:::

## Tecnologias

  Tecnologia              Utilização
  ----------------------- -----------------------------------
  Kotlin                  Linguagem principal do aplicativo
  Jetpack Compose         Interface Android
  Gradle                  Configuração e compilação
  Android SDK             Plataforma de desenvolvimento
  Media3 / ExoPlayer      Reprodução local
  YouTube Data API v3     Pesquisa de conteúdo Online
  YouTube IFrame Player   Reprodução incorporada
  LRCLIB                  Pesquisa de letras
  HTML e CSS              Landing page
  Git e GitHub            Versionamento e hospedagem

## Identidade visual

  Elemento   Cor
  ---------- -----------
  Fundo      `#10120F`
  Destaque   `#F8A5D2`

A interface utiliza uma base escura, contraste controlado e detalhes em
rosa para destacar ações e informações importantes.

## Estrutura do projeto

``` text
AugMusic/
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── java/com/augustos/augmusic/
│       │   ├── MainActivity.kt
│       │   ├── AppRoot.kt
│       │   ├── AppNav.kt
│       │   ├── MainViewModel.kt
│       │   ├── HomeScreen.kt
│       │   ├── LibraryScreen.kt
│       │   ├── SearchScreen.kt
│       │   ├── FullPlayer.kt
│       │   ├── MiniPlayer.kt
│       │   ├── MusicService.kt
│       │   ├── Online.kt
│       │   ├── OnlineScreen.kt
│       │   ├── OnlinePlayer.kt
│       │   ├── YtHost.kt
│       │   ├── SecureStore.kt
│       │   ├── Lyrics.kt
│       │   ├── LyricsLoader.kt
│       │   ├── SettingsScreens.kt
│       │   └── ...
│       ├── res/
│       └── AndroidManifest.xml
├── assets/
│   ├── icon_music.png
│   ├── icon_music_app.png
│   └── screenshots/
├── gradle/
│   └── wrapper/
├── privacy/
│   └── index.html
├── index.html
├── CHANGELOG.md
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

A estrutura acima destaca os principais diretórios e arquivos. Outros
componentes auxiliares podem existir no projeto.

## Começar

### Requisitos

-   Git
-   JDK 17
-   Android SDK 35
-   Android Build Tools 35.0.0

### Clonar o repositório

``` bash
git clone https://github.com/mateusaug1/AugMusic.git
cd AugMusic
```

### Compilar o APK Debug

``` bash
chmod +x gradlew
./gradlew assembleDebug
```

O APK de depuração será gerado em:

``` text
app/build/outputs/apk/debug/app-debug.apk
```

## Configurar a chave do YouTube

O modo Online utiliza uma chave da **YouTube Data API v3**.

1.  Acesse o Google Cloud Console.
2.  Crie ou selecione um projeto.
3.  Ative a YouTube Data API v3.
4.  Crie uma chave de API.
5.  Configure a chave no GitHub Actions como secret `YOUTUBE_API_KEY`.

Para compilação local, a chave também pode ser informada em
`local.properties`:

``` properties
YOUTUBE_API_KEY=sua_chave_aqui
```

Não publique sua chave no repositório. Restrinja-a no Google Cloud
conforme as opções disponíveis para o tipo de chave utilizado.

Se nenhuma chave estiver embutida na compilação, o aplicativo permite
que o usuário informe sua própria chave nas configurações do modo
Online.

## Compilação e releases

O projeto utiliza GitHub Actions para automatizar as compilações.

-   Push nas branches configuradas: compilação Debug.
-   Execução manual do workflow: compilação Debug.
-   Push de uma tag iniciada por `v`: compilação Release e publicação de
    uma GitHub Release.

A assinatura do APK Release depende dos secrets já configurados no
repositório:

-   `KEYSTORE_BASE64`
-   `KEYSTORE_PASSWORD`
-   `KEY_ALIAS`
-   `KEY_PASSWORD`

A chave privada de assinatura não deve ser incluída no repositório.
Mantenha o keystore e seus dados de acesso protegidos.

## Landing page e privacidade

-   [`index.html`](index.html): página de apresentação do WMusic.
-   [`privacy/index.html`](privacy/index.html): página de privacidade do
    projeto.

## Histórico de versões

As alterações, correções e novidades estão documentadas no
[`CHANGELOG.md`](CHANGELOG.md).

### Versão 130.0.0

A V130 introduz o novo modo Online baseado exclusivamente no YouTube,
biblioteca Online com dados locais, player incorporado e melhorias de
segurança e privacidade.

A versão ainda depende de testes em dispositivos reais e da configuração
da chave da YouTube Data API v3.

## Contribuir

Contribuições, sugestões e relatos de problemas são bem-vindos.

1.  Faça um fork do repositório.
2.  Crie uma branch para sua alteração.
3.  Implemente e teste as mudanças.
4.  Abra um Pull Request com uma descrição objetiva.

Para relatar erros ou sugerir melhorias, utilize a seção
[Issues](https://github.com/mateusaug1/AugMusic/issues).

## Desenvolvedor

**Mateus Augusto** · [@mateusaug1](https://github.com/mateusaug1)

------------------------------------------------------------------------

::: {align="center"}
`<sub>`{=html}WMusic · Sua música. Seu estilo.`</sub>`{=html}
:::
