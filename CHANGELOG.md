# WMusic — Changelog

## V140.0.0 (versionCode 1400) — idiomas, videoclipes, widget e fim do modo Online

> Não compilado no ambiente de desenvolvimento (sem Android SDK) e não testado em aparelho nem contra o YouTube.

- **Modo Online removido** (Spotify, YouTube e Jamendo). O logo do WMusic voltou a ser só a marca (sem toque) e o seletor de modo e suas animações saíram.
  Ao atualizar, o app apaga sozinho os restos do modo Online (tokens, salvas, playlists e histórico online) e **mantém a chave do YouTube**
  que você digitou antes, agora usada nos videoclipes.
- **Idiomas:** English, Español, Português (Brasil) e Sistema; detecta o idioma do aparelho (o que não for pt/es/en vira inglês),
  salva a preferência e **troca na hora, sem reiniciar** (Configurações > Idioma e cache). A interface é traduzida por uma tabela
  (`Translations.kt`, ~580 textos) aplicada pelo novo `Text` do app; textos que ainda não estiverem na tabela aparecem em português.
- **Limpar cache** (Configurações > Idioma e cache): mostra o tamanho e apaga arquivos temporários sem tocar em músicas, playlists, favoritos ou configurações.
- **Erros da biblioteca/reprodução:**
  - sem permissão de armazenamento → a tela inicial pede a permissão (já existia) com botão "Permitir acesso";
  - arquivo corrompido ou ilegível → o app **pula para a próxima** (com aviso e proteção contra loop);
  - pasta vazia → aviso "nenhuma música encontrada" ao adicionar uma pasta na whitelist/blacklist.
- **Videoclipes (02. Music Videos):** menu ⋮ do player e menu da música > **Videoclipe**: procura o clipe pela YouTube Data API v3 oficial
  (só vídeos que permitem incorporação), toca no player oficial do YouTube com o vídeo visível, pausa a música enquanto toca, lista outras opções,
  cache de busca de 1 hora e erros claros (sem internet, cota, chave inválida/restrita). Ativar/desativar e chave em Configurações > Videoclipes
  (a chave também pode vir do secret `YOUTUBE_API_KEY`). Aviso "Conteúdo fornecido pelo YouTube". Sem download.
- **Widget** da tela inicial: música atual, anterior, tocar/pausar e próxima (funciona com o app fechado).
- **Fade entre faixas** (Configurações > Reprodução): 0 a 12 s; diminui o volume no fim e sobe no começo da próxima (não sobrepõe as duas).
- **Gapless:** o player já reproduz sem pausas dentro da fila quando o arquivo traz os dados de gapless; não há opção a ligar.
- **Todo tipo de áudio e vídeo:** o WMusic aparece em "Abrir com" também para arquivos de vídeo (`video/*`) e toca o áudio deles.
- Versão: `versionCode 1400`, `versionName 140.0.0`; textos de versão e workflow atualizados.
- **Não incluído (precisa do `MusicService.kt`, que não faz parte do projeto enviado):** Android Auto (navegação da biblioteca no carro),
  crossfade com sobreposição real e ajustes finos da Media Session. O serviço atual é um `MediaSessionService`; o Android Auto exige `MediaLibraryService`.

## V130.0.0 [modo Online removido na V140] (versionCode 1300) — modo Online só com YouTube, auditoria de segurança

> Não compilado no ambiente de desenvolvimento (sem Android SDK) e **não testado** contra o YouTube de verdade.

- **Spotify removido** do app (login, controle remoto, telas, permissões de retorno e Client ID). Ao atualizar, qualquer token ou dado do Spotify que a V55/V125
  tenha deixado no aparelho é apagado automaticamente.
- **Animação de troca de modo:** ao trocar Local ↔ Online, o app atual some atrás de um círculo que se expande, o logo do WMusic muda de modo
  (ondas viram sinal, gira, ganha o anel) com ondas de sinal e o texto do modo; a nova tela aparece no fim.
- **Online com tudo do local:** abas próprias Início · Pesquisar · Biblioteca.
  - **Início:** tocadas recentemente, mais ouvidas, salvas, explorar por gênero e "Em alta na música".
  - **Pesquisar:** músicas ou vídeos, buscas recentes, tocar tudo / aleatório.
  - **Biblioteca:** Salvas, **Playlists** (criar, renomear, excluir, adicionar/tirar faixas), **Histórico** e **Mais tocadas**.
  - **Player persistente:** mini player (vídeo + controles) e player completo (barra de progresso com busca, anterior/próxima, tocar/pausar, aleatório,
    repetir fila/faixa, **fila editável**, tocar a seguir, **velocidade**, **temporizador**, **letra sincronizada** via LRCLIB, salvar, adicionar à playlist).
    Avanço automático e pulo automático de vídeos que não permitem reprodução incorporada. O vídeo fica sempre visível (regra do YouTube).
- **Privacidade e segurança:**
  - Tudo pessoal (salvas, playlists, histórico, buscas) fica só neste aparelho em `files/online/`, **fora do backup** (`backup_rules.xml` e
    `data_extraction_rules.xml`; antes o `allowBackup` levava o arquivo de preferências do modo online ao backup do Google).
  - A chave de API digitada pelo usuário é **cifrada com o Android Keystore** (AES-256-GCM, `SecureStore`); a migração cifra a chave que a V55/V125 guardava em texto puro.
  - `usesCleartextTraffic="false"`; WebView endurecido (sem acesso a arquivos, sem janelas, navegação limitada a domínios do YouTube).
  - "Configurações > Modo Online": limpar histórico/buscas, limpar salvas, limpar dados do player e **apagar todos os dados do modo Online**.
  - Chave do YouTube só por `BuildConfig`/secret (`YOUTUBE_API_KEY`), nunca no código; o workflow avisa se o secret não existir.
- Erros da API do YouTube (cota, chave inválida, API desativada, chave restrita) agora têm mensagens claras; buscas e "em alta" têm cache de 20 min.
- Versão: `versionCode 1300`, `versionName 130.0.0`; textos de versão do app e do workflow atualizados.
- Sem download, sem extração de áudio e sem uso de dados de outras pessoas.
- Observação: o YouTube pode pausar o áudio de players incorporados com a tela desligada; a reprodução vale com o app aberto.

## V125.0.0 [modo Online removido na V140] (versionCode 1250) — modo Online completo (o Spotify desta versão foi removido na V130)

> Não compilado no ambiente de desenvolvimento (sem Android SDK) e não testado contra as APIs reais.

- **Online substitui o local:** ao entrar no modo Online, as abas viram **Início · Pesquisar · Biblioteca** (online); Estatísticas, mini player local e
  botão de atualizar somem, e o player local é pausado. Voltar ao modo Local restaura tudo.
- **Chaves embutidas no build:** `YOUTUBE_API_KEY` e `SPOTIFY_CLIENT_ID` são lidas de variável de ambiente (GitHub Secrets), `local.properties` ou `-P`
  e viram `BuildConfig`. Com elas, o usuário só toca em "Entrar com o Spotify"; sem elas, o app pede para digitar (plano B).
- **Spotify (login oficial OAuth/PKCE):** Início (tocadas recentemente, mais ouvidas), Pesquisar (paginação de 10 em 10), Biblioteca (curtidas, playlists, salvas).
  Tocar uma faixa controla o app do Spotify pela Web API oficial (Spotify Connect), com barra de controle (anterior, tocar/pausar, próxima). Exige Premium.
- **YouTube Music (sem login):** Início "Em alta na música", Pesquisar (com duração) e **player dentro do app** pelo player oficial incorporado (IFrame API),
  com fila, anterior/próxima e avanço automático. O vídeo fica visível (regra do YouTube) e toca enquanto o painel está aberto.
- **Salvas online:** coração em qualquer faixa (Spotify ou YouTube); lista guardada só no aparelho.
- Cache de 20 minutos nas listas para poupar a cota da API do YouTube.
- **Configurações > Modo Online:** liga/desliga o modo, escolhe o provedor, entra/sai do Spotify, campos de chave (só aparecem se não estiverem embutidas) e limpar salvas.
- Sem download de músicas do Spotify/YouTube e sem extração de áudio: ver LEIA-ME-V125.

## V55.0.0 [modo Online removido na V140] (versionCode 550) — modo Local / Online

> Não compilado no ambiente de desenvolvimento (sem Android SDK). Compile e teste no aparelho.

- **Botão de modo no logo:** toque no logo do WMusic (na barra superior) e escolha **Local** (músicas do aparelho) ou **Online**.
  O logo muda de modo com animação: as barras de onda viram barras de sinal, o logo gira uma volta, ganha a cor de destaque e um anel que gira.
  Um selo LOCAL / ONLINE aparece ao lado.
- **Provedor online:** Spotify (com login) ou YouTube Music (sem login).
  - **Spotify:** login oficial (OAuth 2.0 com PKCE) no navegador, retorno por `wmusic://spotify-callback`. Mostra Curtidas, Playlists e busca.
    Você cria um app gratuito em developer.spotify.com, cadastra o Redirect URI e cola o Client ID no app (o WMusic nunca vê a senha).
    Usa os caminhos atuais da API (`/playlists/{id}/items`, busca com no máximo 10 resultados por página).
  - **YouTube Music:** busca de músicas pela YouTube Data API v3 oficial (chave de API gratuita do usuário).
- Tocar numa faixa online abre o **app oficial** (Spotify ou YouTube Music) por link; o navegador é o plano B.
- As chaves e tokens ficam num arquivo próprio (`wmusic_online`), fora do backup.
- Não foram copiados trechos dos repositórios Orpheon e LastWave-Native: o login do Spotify por cookie/segredos do player web e a extração de áudio
  do YouTube (BotGuard/PoToken/cifra) contornam proteções desses serviços. Tudo aqui foi escrito do zero sobre APIs documentadas.

## V25.0 (versionCode 250) — letras no player, velocidade, detalhes e "Abrir com"

> Não compilado no ambiente de desenvolvimento (sem Android SDK). Compile e teste no aparelho.

- **Letras dentro do player:** o botão de letras troca a capa por uma tela de letras (capa desfocada ao fundo). Letras **sincronizadas (.lrc)** destacam a
  linha atual em branco e esmaecem as outras; toque numa linha para ir àquele trecho. Letra sem sincronia aparece como texto rolável.
  Na linha do título, os botões viram **tela cheia** e **⋮ opções de letras**; "voltar" fecha a tela cheia, depois as letras.
- **Opções de letras (nova):** Provedor (pesquisar online, colar/editar, importar .lrc/.txt), Compartilhar, Tamanho do texto, Alinhamento
  (Automático/Centralizar), Estilo (Wave · Foco · Simples), Sincronizar deslocamento (±3 s) e Ocultar letras. Tudo também em Configurações > Letras.
- **Sem letra:** tela com o título, o álbum, a marca WMusic e "Caçando cada palavra…". Com a pesquisa online ligada, o app busca no LRCLIB sozinho
  (só aceita resultado com duração parecida) e salva a letra; se não achar, oferece pesquisar/colar/importar. Dá para desligar em Letras > "Caçar letra automaticamente".
- **Velocidade (nova):** painel com valor grande, − / +, slider de 0.25× a 3×, atalhos, nova duração da música e opção **Manter o tom original**.
- **Detalhes do arquivo (novo):** seções Identificação, Arquivo, Áudio (leitura real do cabeçalho: taxa de bits, amostragem, bit depth), Datas e No WMusic
  (reproduções, última vez, favorita, playlists, letra salva). Toque num item para copiar; "Copiar tudo".
- **Abrir com WMusic:** o app aparece na lista "Abrir com" do Android ao tocar num arquivo de áudio (content/file, audio/*). Se o arquivo está na
  biblioteca, toca com a fila normal; senão toca direto como "Arquivo externo". O player abre em seguida.
- Título e artista do player rolam (marquee) quando são longos.
- Fora do escopo (precisam de serviços externos): traduzir e romanizar letras.

## V22.2 (versionCode 222) — telas antigas refeitas no estilo novo

> Não compilado no ambiente de desenvolvimento (sem Android SDK). Compile e teste no aparelho.

- **Configurações:** cabeçalho de vidro (voltar + título + busca), grupos com rótulo na cor de destaque
  (Reprodução & UI · Dados & Biblioteca · Sistema & Sobre), cartões com ícone colorido, busca dentro das configurações.
  Equalizador, Caminho do sinal e Estatísticas agora também estão listados ali. Todas as subpáginas usam o mesmo cabeçalho.
- **Equalizador (novo):** painel com curva ao vivo, presets em pílula, 10 faixas com valor em dB, cartões de Bass Boost/Virtualizer/Reverb e "Zerar tudo".
- **Caminho do sinal (novo):** Fonte → DSP → Volume → Saída → Dispositivo, só com dados reais (codec, taxa, canais, bitrate, EQ/efeitos,
  volume do sistema, taxa e buffer nativos, dispositivo provável). Abre pelo chip de formato no player, pelo menu ⋮ ou pelo menu da música.
- **Menu da música (novo):** cabeçalho com capa e álbum, **Iniciar um mix**, Favoritar · Jogue a seguir · Adicionar à lista,
  grade com Temporizador, Fila, Artista, Álbum, Vídeo de música (busca no YouTube), Compartilhar, Editar, Toque, Localização, Detalhes, e Detalhes do áudio.
- Limpeza da V13: textos, versão, workflow e nome dos artefatos atualizados. A chave interna das preferências (`settings_v13`) foi mantida de propósito,
  para ninguém perder as configurações já salvas.

## V22.0 (versionCode 22) — redesign completo (inspirado nos prints do LastWave)

> Não compilado no ambiente de desenvolvimento (sem Android SDK). Rode `./gradlew assembleDebug` e teste no aparelho.
> Favoritos, playlists, edições, ordenação, equalizador, letras e backup continuam funcionando como antes.

### Visual
- **Nova identidade:** fundo preto, cor de destaque rosa (padrão para instalações novas; quem já escolheu outra cor mantém a sua),
  contêineres profundos saturados (chip selecionado, cartões, avatar) e cantos bem arredondados. O Liquid Glass foi mantido.
- **Barra superior:** marca com ícone de onda + WMusic, botão de pesquisa e avatar de perfil. Em Estatísticas/Biblioteca mostra o título da tela.
- **Navegação:** 3 abas — Início · Estatísticas · Biblioteca — e botão redondo de atualizar a biblioteca ao lado da barra.
  Pesquisa abre pelo botão da barra superior; Configurações, pelo avatar (Ações rápidas). "Voltar" retorna à tela de origem.
- **Mini Player:** cápsula com capa redonda, título em destaque, play rosa grande, próxima em vidro e linha de progresso.

### Início
- Filtros em pílula: Tudo · Favoritas · Recentes · Mais ouvidas · Descobrir · Playlists (listas completas com Tocar/Aleatório).
- Saudação grande + data. **Rádio infinita** (cartão com a capa): fila sem fim, ponderada por favoritas e plays, evitando repetir artista/faixas recentes.
- **Acesso rápido:** Músicas curtidas, Descobrir (ainda não ouvidas, lista do dia) e Mix descoberta (artistas que você ouve + novidades).
- **Seu som:** vibrações por gênero da biblioteca (rádio instantâneo); seta expande todas.
- Seções: Tocadas recentemente, Adicionadas recentemente, Favoritas, Álbuns, Artistas.

### Estatísticas (novo)
- O app passa a registrar o histórico de reprodução **neste aparelho** (arquivo local; conta após ~metade da música, máx. 2 min).
- Períodos Hoje/7 dias/30 dias/1 ano/Sempre: plays, músicas, artistas, álbuns, tempo ouvido, atividade dos últimos 7 dias e sequência,
  top músicas, artistas, álbuns e gêneros, histórico recente e "Limpar histórico".
- **Wrapped:** história em telas do ano (minutos, artista e música nº 1, top 5, gênero/álbum, resumo) com compartilhar.

### Ações rápidas (avatar)
- Trocar/redefinir foto de perfil, Wrapped, Configurações, Estatísticas de escuta, Atualizar biblioteca e Transmitir (abre o seletor de saída do Android).

### Player Full
- Capa **em tela cheia** que esmaece para o fundo; cabeçalho "JOGANDO AGORA" + origem (Rádio infinita, álbum, playlist, Pesquisa…).
- Título grande, favorito e letras em botões redondos, barra de progresso em pílula com marcador vertical, tempo restante,
  chip de formato real ("Opus • 157 kbps • 48 kHz") que abre os detalhes, anterior · Reproduzir/Pausar · próxima, e Aleatório · Volume · Repetir.
- Fila, equalizador, temporizador e velocidade agora ficam no menu ⋮. O player usa sempre a paleta escura sobre a capa.
- Configurações do player: removidos tamanho/estilo/cantos da capa (não se aplicam ao novo layout).

### Não incluído (dependem de servidor/contas)
- Podcasts, "Geleia/Jam" (escuta em grupo), scrobbling online. Rádio, Descobrir e estatísticas funcionam 100% com a sua biblioteca local.

## V13.1 — Liquid Glass (inspirado no iOS 26)

> Não compilado no ambiente de desenvolvimento (sem Android SDK). Rode `./gradlew assembleDebug` e teste no aparelho.
> Nenhuma funcionalidade, configuração ou dado foi alterado: é uma reformulação visual.

- **Novo `LiquidGlass.kt`** (design system): `Modifier.glass()` (preenchimento translúcido, reflexo especular, borda de luz, sombra),
  `GlassCard`, `GlassButton` (neutro/proeminente), `GlassIconButton`, `GlassTextButton`, `GlassRowItem`, `GlassTabBar`,
  `GlassAlertDialog`, `GlassModalSheet` e helpers de campos/switch/slider.
- **Navbar:** barra de abas flutuante em cápsula de vidro; a seleção é uma gota de vidro que desliza com mola.
- **Blur real** (Android 12+) do conteúdo que rola por baixo da tab bar e do Mini Player; Android 8–11 usa vidro mais opaco.
- **Painéis e diálogos** em vidro; o app atrás é desfocado enquanto estão abertos.
- **Cartões, chips, botões, linhas de lista, capas e Player Full** com vidro, profundidade e feedback de toque animado.
- Fundo com luzes suaves da cor de destaque (respeita a opção "Gradientes").

## V13.0 (versionCode 13) — redesign completo

> Revisão estática (sem compilar no ambiente de desenvolvimento). Rode `./gradlew assembleDebug`
> e teste no aparelho. Dados da V12/V10 (favoritos, playlists, edições, ordenação, equalizador) são preservados.

### Nova identidade e navegação
- Tema **Claro / Escuro / Automático**, **cor de destaque** (paleta + matiz livre), **cores adaptativas**
  (Material You, Android 12+), **gradientes** e restaurar padrão. Tudo aplicado na hora e persistido.
- Navegação nova: **Início · Biblioteca · Pesquisa · Configurações**, com Mini Player sempre visível acima da barra.
- **Início:** continuar ouvindo, atalhos (aleatório, favoritas), recentes, favoritas, álbuns, artistas e estatísticas.
- **Biblioteca:** abas Músicas/Álbuns/Artistas/Playlists/Favoritos, detalhes com Tocar/Aleatório.
- **Pesquisa** própria (filtros Tudo/Músicas/Álbuns/Artistas, sem acentos). **Fila** com remover e "limpar a seguir".
- Menu contextual da música redesenhado (ações rápidas + itens; exclusão pede confirmação).
- Placeholder de capa com a identidade do WMusic.

### Player Full (sobreposição com transição suave)
- Cabeçalho (minimizar · TOCANDO AGORA · menu ⋮), capa 1:1, título (até 2 linhas) + artista + álbum + favorito,
  barra de progresso real, anterior/play/próxima, controles secundários segmentados (aleatório · repetir
  [off/playlist/música] · favorito), ferramentas (letras, timer, velocidade, fila, equalizador) e informações técnicas.
- **Fundo:** dinâmico (cores da capa, contraste ≥ 4,5:1 garantido, transição suave), sólido, gradiente ou desfocado.
  Cores calculadas uma vez por faixa e em cache (sem animação contínua).
- **Informações técnicas reais** lidas do decodificador (formato, bitrate, frequência). Dado indisponível não é exibido.
- Layout adaptativo (capa e espaçamentos proporcionais; rolagem em telas baixas ou com fonte grande).
- Menu ⋮: detalhes, editar, compartilhar, playlist, toque, abrir localização, gerenciar letras, configurações do player.

### Mini Player
- Estilos Flutuante/Barra/Compacto; capa, título, artista, próxima e progresso opcionais; ação ao tocar configurável.

### Configurações (8 categorias, cada uma com tela própria)
Personalização · Player · Biblioteca · Letras · Behavior · Backup · Localizador · Sobre.

### Biblioteca: Whitelist e Blacklist
- Seletor nativo de pastas; um modo ativo por vez; listas dos dois modos preservadas; filtro em memória
  (trocar de modo/pasta não refaz a varredura). Mensagens claras quando tudo está oculto.

### Letras
- Letras **salvas no app e associadas à faixa**: pesquisa online (LRCLIB, só quando você pede), colar/editar,
  arquivo .lrc/.txt. Exibição estática; versão sincronizada é guardada para o futuro (sem sincronização fictícia).
- Nova permissão: `INTERNET` (usada apenas na pesquisa de letras).

### Behavior (gestos na capa do Player Full)
- Deslizar ←/→/↑/↓, toque duplo e pressionar-e-segurar, cada um com liga/desliga e ação escolhida
  (anterior, próxima, volume ±, play/pause, favoritar, aleatório, repetição, fila, menu). Volume contínuo ao arrastar.

### Backup
- Exporta/importa JSON (configurações, equalizador, ordenação, playlists, favoritos). Valida formato/versão, pede
  confirmação antes de substituir, reencontra músicas por id+título ou título+artista+duração e confere as pastas.

### Localizador
- Busca em todas as músicas indexadas (inclusive as ocultas pelo filtro), mostra pasta/caminho/situação,
  abre a pasta no app Arquivos, mostra na biblioteca e verifica arquivos indisponíveis.

### Outros
- Versão 13.0.0 / código 13, data de compilação em Sobre (`BuildConfig.BUILD_DATE`), temas `values`/`values-night`.
- Workflow do GitHub Actions renomeado para V13.

---

## V12.0 (versionCode 12)

Revisão completa. Todos os recursos da V10 foram mantidos; favoritos, ordenação e edições
do usuário continuam valendo (mesmo arquivo de preferências). As playlists são migradas
automaticamente na primeira abertura (as chaves antigas não são apagadas).

> Esta versão foi revisada de forma estática (sem compilar). Faça `./gradlew assembleDebug`
> e teste no aparelho antes de publicar. Itens marcados com ⚠ merecem teste especial.

### Bugs corrigidos
- **Equalizador só funcionava com o diálogo aberto** (os efeitos eram liberados ao fechar) e as
  bandas voltavam a 0 ao reabrir. Agora os efeitos vivem no `MusicService`, são persistidos e
  reaplicados quando a sessão de áudio muda. Cada efeito é criado de forma independente.
- **Sliders do equalizador eram horizontais de 30 dp**; agora são verticais de verdade.
- 10 sliders → bandas do hardware (geralmente 5): média por faixa de frequência, com limite do nível
  suportado (antes vários sliders sobrescreviam a mesma banda).
- **Aba "Favoritos" inalcançável** — não existia no menu inferior. Adicionada.
- **Abrir álbum/artista mostrava o nome do álbum/artista em todas as faixas** em vez do título.
- Álbum/artista agrupavam por critérios diferentes do filtro (álbuns homônimos se misturavam).
- **Ordenação**: Gênero, Nº da faixa, Ano e Compositor não faziam nada; "Artista do álbum" era igual a
  "Artista". Agora usam as colunas reais do MediaStore. "Data modificada" lia o disco dentro do comparador.
- **Timer de soneca** morria com a Activity; agora vive no serviço. "Fim da música" usa eventos do player
  (correto mesmo se pausar/pular/arrastar). Botões do diálogo estouravam a largura; viraram lista.
- Detalhes do arquivo: "Formato" sempre dava "DESCONHECIDO" e a data saía em segundos brutos.
- Shuffle, repetição e velocidade voltavam ao padrão visual quando a tela era recriada.
- "Anterior" agora reinicia a faixa após 3 s (e não fica morto na primeira faixa).
- Editar com campo em branco gravava texto fixo ("Música sem título") por cima da tag real;
  agora volta a usar a tag do arquivo. Há botão para voltar à capa original.
- Playlists: chave por `hashCode()` do nome podia colidir ("Aa" × "BB"); agora JSON próprio.
  Playlist agora respeita a própria ordem, não permite nomes duplicados (sem distinguir maiúsculas)
  e ganhou **excluir playlist** (toque longo / ícone) e **remover faixa da playlist**.
- Voltar (gesto/botão) dentro de álbum/playlist saía do app; agora volta à lista.
- Tocar na aba "Playlists" dentro de uma playlist não voltava à raiz.
- `Context.mainExecutor` (API 28) quebrava no Android 8.0/8.1 (minSdk 26) → `ContextCompat.getMainExecutor`.
- Tema `Material.Light` deixava a barra de status ilegível e piscava branco ao abrir → tema escuro + edge-to-edge.
- Rotação/mudança de fonte reiniciava tudo e recarregava a biblioteca → `ViewModel` + `configChanges`.
- Permissão negada em definitivo deixava um botão que não fazia nada → atalho para as configurações do app;
  a permissão concedida em Configurações é detectada ao voltar.
- Sem `POST_NOTIFICATIONS` (Android 13+) a notificação de mídia não aparecia → solicitada (uma vez).
- Sem `WAKE_LOCK`/`setWakeMode` a música podia engasgar com a tela apagada.
- Arquivo ilegível/apagado travava o player em silêncio → pula para a próxima faixa.
- Remover o app dos recentes sem nada tocando deixava o serviço vivo → encerra.
- Tocar na notificação agora abre o app.
- `icon_music.png` era na verdade um JPEG 1254×1254 → PNG real 512×512.
- Letras: marcações `[00:12.34]` do .lrc eram exibidas; agora são removidas. No Android 11+ o acesso direto
  a `.lrc/.txt` é bloqueado, então há seletor de arquivo de letra por faixa. ⚠

### Desempenho e estabilidade
- Consulta ao MediaStore agora em `Dispatchers.IO` (antes, na thread principal) e atualização automática
  quando músicas são adicionadas/removidas (`ContentObserver` com debounce). Em erro, mantém a lista atual.
- O loop de 400 ms que recompunha a tela inteira (mesmo pausado) foi substituído por estado granular:
  só mini-player/player completo recompõem, e só enquanto tocando e com o app visível.
- Busca, ordenação e agrupamentos são memorizados (antes refeitos a cada frame); contagens de álbum/artista
  eram O(n²) por item. Busca ignora acentos ("musica" encontra "Música").
- Capas: sem I/O de disco durante a composição; cache LRU; decodificação reduzida; capa embutida via
  `loadThumbnail` (API 29+). Cor do player vem da capa já carregada (sem decodificar tudo de novo).
- Notificação/tela de bloqueio ganham capa de forma confiável via `ArtworkProvider`. ⚠
- Release com R8 (`minify` + `shrinkResources`) e `proguard-rules.pro`.

### Novos (antes eram avisos "será implementado")
- **Excluir música** com confirmação + diálogo do sistema (`createDeleteRequest` no Android 11+). ⚠
- **Definir como toque** (pede "Modificar configurações do sistema"; alguns aparelhos recusam). ⚠

### Mudança de comportamento
- Equalizador começa **desligado** (na V10 o interruptor aparecia ligado, mas nenhum efeito persistia).
  Os valores padrão de Bass Boost 35% / Virtualizer 20% continuam, ativados ao ligar o interruptor.
- Sheet de opções da faixa agora rola (cortava em telas baixas).

### Não alterados
`gradlew`, `gradle/wrapper`, `.github/workflows`, `assets/`, `index.html` e os scripts de Termux
foram mantidos exatamente como estavam.
