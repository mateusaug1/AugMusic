<div align="center">

<img src="assets/icon_music_app.png" alt="WMusic" width="112">

# WMusic

**Sua música. Seu estilo. Sua experiência.**

![Android](https://img.shields.io/badge/Android-App-10120F?style=for-the-badge&logo=android&logoColor=F8A5D2)
![Kotlin](https://img.shields.io/badge/Kotlin-Development-10120F?style=for-the-badge&logo=kotlin&logoColor=F8A5D2)
![Version](https://img.shields.io/badge/Version-130.0.0-F8A5D2?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Em_desenvolvimento-10120F?style=for-the-badge)

[Repositório](https://github.com/mateusaug1/AugMusic) · [Issues](https://github.com/mateusaug1/AugMusic/issues) · [Releases](https://github.com/mateusaug1/AugMusic/releases)

</div>

---

## Sobre o projeto

O **WMusic** é um aplicativo Android de reprodução musical desenvolvido em Kotlin e Jetpack Compose. O projeto reúne reprodução de arquivos locais, organização de biblioteca e um modo Online integrado ao YouTube.

A interface segue uma identidade visual escura e minimalista, com foco em uma experiência simples, organizada e personalizável.

## Funcionalidades

### Música local

- Biblioteca organizada por músicas, álbuns e artistas.
- Favoritos e playlists.
- Fila de reprodução e controles de faixa.
- Player compacto e player em tela cheia.
- Reprodução em segundo plano com Media3.
- Letras de músicas e busca pelo LRCLIB.
- Equalizador de 10 bandas e efeitos de áudio.
- Temporizador de desligamento.
- Opções de personalização.

### Modo Online

A partir da versão **130.0.0**, o modo Online utiliza exclusivamente o YouTube.

- Pesquisa de músicas e vídeos com a YouTube Data API v3.
- Exploração de conteúdos em alta.
- Reprodução pelo YouTube IFrame Player.
- Seções de início, pesquisa e biblioteca.
- Músicas salvas, playlists e histórico.
- Fila de reprodução, repetição e reprodução aleatória.
- Ajuste de velocidade.
- Letras sincronizadas quando disponíveis.

> O WMusic 130 não possui integração com Spotify. O aplicativo também não oferece download nem extração de áudio do YouTube.

## Capturas de tela

<div align="center">

<img src="assets/screenshots/img1.png" alt="Tela do WMusic" width="30%">
<img src="assets/screenshots/img2.png" alt="Interface do WMusic" width="30%">
<img src="assets/screenshots/img4.png" alt="Player do WMusic" width="30%">

</div>

## Tecnologias

| Tecnologia | Uso no projeto |
|---|---|
| Kotlin | Linguagem principal |
| Jetpack Compose | Interface Android |
| Gradle | Sistema de build |
| Android SDK | Plataforma Android |
| Media3 / ExoPlayer | Reprodução de mídia local |
| YouTube Data API v3 | Pesquisa de conteúdo Online |
| YouTube IFrame Player | Reprodução incorporada |
| LRCLIB | Consulta de letras |
| HTML e CSS | Página de apresentação |
| Git e GitHub | Versionamento e hospedagem |

## Identidade visual

| Elemento | Valor |
|---|---|
| Fundo principal | `#10120F` |
| Cor de destaque | `#F8A5D2` |

## Estrutura do repositório

```text
AugMusic/
├── .github/
│   └── workflows/
├── app/
│   ├── build.gradle.kts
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
│       │   └── LyricsLoader.kt
│       └── res/
├── assets/
│   └── screenshots/
├── gradle/
├── privacy/
├── index.html
├── CHANGELOG.md
├── README.md
└── gradlew
```

A árvore apresenta os principais arquivos do aplicativo. O repositório contém outros componentes auxiliares.

## Como compilar

### Requisitos

- Git
- JDK 17
- Android SDK 35
- Android Build Tools 35.0.0

### 1. Clone o repositório

```bash
git clone https://github.com/mateusaug1/AugMusic.git
cd AugMusic
```

### 2. Compile a versão Debug

No Linux ou Termux com o ambiente Android configurado:

```bash
chmod +x gradlew
./gradlew assembleDebug
```

O APK será gerado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Configuração da YouTube Data API

O modo Online precisa de uma chave da **YouTube Data API v3**.

1. Acesse o [Google Cloud Console](https://console.cloud.google.com/).
2. Crie ou selecione um projeto.
3. Ative a YouTube Data API v3.
4. Gere uma chave de API.
5. Configure a chave no ambiente de compilação.

No GitHub Actions, utilize o secret:

```text
YOUTUBE_API_KEY
```

Para uma compilação local, a chave pode ser definida em `local.properties`:

```properties
YOUTUBE_API_KEY=sua_chave_aqui
```

Não envie chaves privadas para o GitHub nem inclua credenciais diretamente no código. Configure as restrições de uso da chave no Google Cloud.

Se a compilação não incluir uma chave, o usuário poderá informar a própria chave nas configurações do modo Online, conforme o suporte implementado no aplicativo.

## Compilação automatizada e assinatura

O repositório utiliza GitHub Actions para automatizar as compilações.

- Push nas branches configuradas: build Debug.
- Execução manual do workflow: build Debug.
- Tags iniciadas por `v`: build Release e publicação da release.

A assinatura da versão Release utiliza estes secrets:

```text
KEYSTORE_BASE64
KEYSTORE_PASSWORD
KEY_ALIAS
KEY_PASSWORD
```

O keystore e suas senhas devem permanecer privados. Não adicione arquivos `.jks`, arquivos com chaves codificadas ou credenciais ao repositório.

## Páginas do projeto

- [Site do WMusic](https://augmusic.vercel.app/)
- [Política de privacidade](privacy/index.html)
- [Histórico de alterações](CHANGELOG.md)
- [Releases](https://github.com/mateusaug1/AugMusic/releases)
- [Issues e sugestões](https://github.com/mateusaug1/AugMusic/issues)

## Versão atual

### WMusic 130.0.0

A versão 130 traz o modo Online baseado no YouTube, biblioteca Online, player incorporado e mudanças relacionadas à segurança e ao armazenamento de dados.

Consulte o [CHANGELOG](CHANGELOG.md) para ver o histórico de alterações.

## Contribuir

Sugestões, melhorias e relatos de erros são bem-vindos.

1. Faça um fork do projeto.
2. Crie uma branch para sua alteração.
3. Faça as alterações e teste.
4. Envie um Pull Request com uma descrição clara.

Para reportar um problema ou sugerir uma funcionalidade, abra uma [Issue](https://github.com/mateusaug1/AugMusic/issues).

## Desenvolvedor

**Mateus Augusto**
[GitHub: @mateusaug1](https://github.com/mateusaug1)

---

<div align="center">

**WMusic** · Sua música. Seu estilo.

</div>
