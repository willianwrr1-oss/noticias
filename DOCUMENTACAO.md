# W Notícias — documentação completa do projeto

Documento de passagem de projeto. Reúne tudo o que é preciso para continuar o trabalho em outra conta do Claude, sem o histórico da conversa original: o que o app faz, como está construído, como é compilado e instalado, as decisões já tomadas, os erros já resolvidos e como pedir mudanças.

Estado em 21/12/2026 (atualização em segundo plano com limpeza na abertura; Futebol com links editáveis, Atualizar o app por Releases e exportar/importar fontes). O código foi escrito sem possibilidade de compilar no ambiente do Claude (sem Android SDK e sem acesso a vários sites). Toda compilação acontece no GitHub Actions; ver a seção 9.

---

## 1. Resumo

- **App:** W Notícias, agregador de notícias para Android 13 ou superior (minSdk 33, targetSdk 34).
- **Dono / desenvolvedor:** Willian R Rocha, willian.wrr1@gmail.com. Fala português do Brasil; toda a interface e as respostas devem ser em português do Brasil.
- **Repositório:** github.com/willianwrr1-oss/noticias (novo, de dezembro/2026; o antigo era `not-cias-`, com hífen no fim). Branch principal: `main`. Se o repositório for privado, a atualização dentro do app não consegue consultar as Releases (ver seção 5A).
- **Instalação:** o APK é gerado pelo GitHub Actions e baixado na aba Releases pelo celular. Não se usa Android Studio.
- **Pacote / applicationId:** `br.com.noticiastech`. Não pode mudar, senão as atualizações deixam de instalar por cima da versão anterior.
- **Ícone:** fundo escuro (#1E1E24) com um "W" laranja (#FF8A3D).

## 2. Funcionalidades

**Fontes**
- Fontes iniciais: TecMundo (https://www.estadao.com.br/tecmundo/), Olhar Digital, Tecnoblog, Canaltech, Terra do Mandu e Tribuna das Águas.
- Cadastrar, editar (nome e endereço), desligar e excluir fontes. Ao cadastrar, basta o endereço do site: o app procura o feed RSS/Atom sozinho (link rel=alternate, caminhos comuns como /feed e /rss e, por último, uma busca do Google Notícias restrita ao site). Também aceita o endereço direto do feed.
- Categorias de fontes: criar, renomear e excluir em Configurações; cada fonte escolhe uma categoria ao cadastrar ou editar. Categorias iniciais: "Tecnologia" (TecMundo, Olhar Digital, Tecnoblog, Canaltech) e "Regional" (Terra do Mandu, Tribuna das Águas). Excluir uma categoria deixa suas fontes "sem categoria".

- **Exportar e importar fontes** (Gerenciar fontes > menu de três pontos): "Exportar fontes" grava um arquivo `w-noticias-fontes-AAAA-MM-DD.json` no local escolhido; "Importar fontes" lê esse arquivo e **acrescenta** o que falta (cria categorias ausentes, mantém fontes desligadas desligadas, ignora as que já existem e informa quantas entraram). Importar precisa de internet, pois cada fonte é cadastrada pelo caminho normal e o app procura o feed. Formato: `{"formato":"w-noticias-fontes","versao":1,"categorias":[...],"fontes":[{"nome","site","feed","ativa","categoria"}]}`. Código em `ui/SourcesBackup.kt`.

**Lista de notícias**
- Agrupada por dia (Hoje, Ontem...), com cabeçalho fixo por dia.
- Filtros: Todas / Não lidas / Favoritas, por categoria, por fonte e busca por palavra.
- Três layouts à escolha: Cartões (imagem grande, padrão), Lista compacta e Revista (primeira do dia em destaque).
- Cada fonte tem uma cor própria; o cartão mostra "Há X minutos/horas", botão de favorito e menu de três pontos.
- Toque longo marca como lida/não lida.
- Puxar para baixo atualiza; ao terminar a atualização com a lista visível, ela volta ao início com rolagem suave.
- Ao abrir uma matéria e voltar, a lista permanece na posição anterior.
- Botão azul "voltar ao topo" (opção A, quadrado arredondado no canto inferior direito): aparece ao subir a lista depois de ter descido, some ao descer ou chegar perto do início.
- Notícias ficam salvas 30 dias (favoritas não são apagadas); a lista funciona offline.
- Atualização automática em segundo plano a cada 1, 3, 6 ou 12 horas, ou só manual (padrão: 3 horas).

**Leitura**
- Abrir na tela do app ou em navegador externo, com escolha de qual navegador usar.
- Modo leitura (ligado por padrão): extrai título, texto e imagens da matéria e mostra sem anúncios; se a extração falhar, abre a página normal no WebView com um aviso. Há "Ver página original".
- Leitor WebView com bloqueio de pop-ups, redirecionamentos automáticos, diálogos JavaScript e domínios de anúncio (lista Peter Lowe baixada em cada build; liga/desliga em Configurações).

**Seção Futebol** (botão com troféu e o nome "Futebol" no cabeçalho da tela inicial, em todos os visuais)
- Abre um menu no estilo da imagem de referência: cartão "MENU PRINCIPAL" com a etiqueta verde "Nova seção" e quatro itens.
- **Notícias do futebol:** lista própria (cartões com imagem, fonte e "há X horas") alimentada pelas fontes **Lance!** (`https://www.lance.com.br/`) e **OneFootball** (`https://onefootball.com/pt-br/home`), da categoria "Futebol". Usa o mesmo mecanismo de feeds das outras fontes (descoberta automática de RSS, com busca do Google Notícias como último recurso) e abre as matérias no modo leitura, sem anúncios. Essas notícias **não aparecem** na lista principal nem entram na contagem de não lidas; para vê-las na lista principal, escolha a categoria "Futebol" no filtro. As duas fontes aparecem em Gerenciar fontes e podem ser editadas ou desligadas.
- **Resultados ao vivo, Classificação e Jogos de hoje:** abrem as páginas dos sites num WebView próprio (`FootballWebScreen`), com abas para escolher a fonte (Flashscore, OneFootball e, em Jogos de hoje, Lance!). Lance a lance, estatísticas e vídeos dos gols são os que o próprio site oferece; vídeos abrem em tela cheia. Sem anúncios, na medida do possível: bloqueio de domínios de anúncio (a mesma lista Peter Lowe), bloqueio de pop-ups e de diálogos JavaScript, e uma folha de estilo injetada que esconde os espaços de publicidade mais comuns. Só os sites do próprio futebol abrem dentro do leitor; links para outros sites abrem no navegador, apenas se você tocar neles. O bloqueio obedece à opção "Bloquear pop-ups e anúncios" de Configurações.
- **Links editáveis:** cada item do menu tem um lápis ao lado da seta. Em Resultados ao vivo, Classificação e Jogos de hoje o lápis abre uma caixa com um campo por aba (Flashscore, OneFootball, Lance!), onde se cola o endereço exato que deve abrir; há "Restaurar endereços padrão". Endereço sem `https://` ganha o prefixo; inválido não salva. Os links ficam no DataStore (`football_links`, linhas `PÁGINA:ÍNDICE=endereço`; só guarda o que difere do padrão) e o site de um link editado passa a ser permitido dentro do leitor. Em Notícias do futebol o lápis leva a Gerenciar fontes (Lance! e OneFootball), e o botão voltar retorna ao menu do Futebol.
- Endereços padrão (em `FootballPage`, em `ui/FootballScreens.kt`): Flashscore `https://www.flashscore.com.br/` (ao vivo e jogos de hoje) e `https://www.flashscore.com.br/futebol/brasil/` (classificação); OneFootball `https://onefootball.com/pt-br/home`; Lance! `https://www.lance.com.br/tudo-sobre/jogos-de-hoje`. **Não foram testados** (o ambiente do Claude não acessa esses sites); se algum abrir uma página errada, basta trocar o endereço nessa lista.

**Aparência e configurações**
- Tema claro, noturno ou seguindo o sistema (cores dinâmicas Material You).
- Visual do cabeçalho da tela inicial, à escolha em Configurações > Visual do app: A (compacto), B (título grande que encolhe ao rolar), C (revista, padrão) ou clássico.
- Visual do menu de configurações: A (cartões agrupados, padrão), B (seletores segmentados e miniaturas de layout), C (menu com subtelas) ou clássico.
- Menu de três pontos da tela inicial: Marcar tudo como lido, Gerenciar fontes, Configurações (aparece colado ao botão, com ícones).
- "Sobre o aplicativo": cartão com aplicativo, versão atual, última atualização, compatibilidade, desenvolvedor, contato, botão "Enviar e-mail", novidades da versão e proteção de dados.

## 3. Tecnologias e versões

| Item | Versão |
|---|---|
| Kotlin | 2.0.20 (plugin `org.jetbrains.kotlin.plugin.compose`) |
| Android Gradle Plugin | 8.5.2 |
| Gradle | 8.9 (sem wrapper; o CI instala via setup-gradle) |
| KSP | 2.0.20-1.0.25 |
| JDK | 17 |
| compileSdk / targetSdk / minSdk | 34 / 34 / 33 |
| Compose BOM | 2024.09.03 (Material3 1.3, só ícones do pacote core) |
| Room | 2.6.1 |
| WorkManager | 2.9.1 |
| DataStore Preferences | 1.1.1 |
| OkHttp | 4.12.0 |
| Jsoup | 1.17.2 |
| Coil | 2.7.0 |
| Lifecycle / Activity Compose | 2.8.6 / 1.9.2 |

Os ícones do pacote core (`Icons.Default.*`) são os únicos disponíveis; não há `material-icons-extended`. Ao pedir ícones novos, usar só os que existem no core (por exemplo Add, ArrowBack, ArrowDropDown, Check, Close, Delete, Edit, Favorite, FavoriteBorder, Home, Info, Lock, Menu, MoreVert, Refresh, Search, Settings, Share, Star). Quando o core não tem o ícone, desenhar um `ImageVector` à mão, como em `ui/FootballIcons.kt`.

## 4. Estrutura do projeto

Pacote raiz: `br.com.noticiastech`, em `app/src/main/java/br/com/noticiastech/`.

```
.github/workflows/build-apk.yml   CI: compila e publica o APK em Releases
build.gradle.kts                   raiz: só declara plugins (com versões e "apply false")
settings.gradle.kts, gradle.properties
app/build.gradle.kts               módulo do app (versões, BuildConfig, assinatura, dependências)
app/debug.keystore                 chave de assinatura fixa
app/proguard-rules.pro
app/src/main/AndroidManifest.xml   permissões INTERNET, ACCESS_NETWORK_STATE e REQUEST_INSTALL_PACKAGES; MainActivity; NewsApp; provider UpdateFileProvider
app/src/main/assets/adhosts.txt    lista de domínios de anúncio (o CI sobrescreve com a lista completa)
app/src/main/res/                  ícone, cores, temas (claro e noturno), strings (app_name "W Notícias")
NewsApp.kt                         Application: cria o Repository, carrega o AdBlocker, agenda o worker, limpa cache/update
MainActivity.kt                    enableEdgeToEdge, NewsTheme, AppRoot
data/Db.kt                         Room: entidades, DAOs, AppDb (versão 2, Migration 1→2)
data/FeedParser.kt                 leitor RSS/Atom próprio (XmlPullParser)
data/Repository.kt                 fontes padrão, atualização, descoberta de feed, categorias, artigos
data/SettingsStore.kt              DataStore: enums e chaves de configuração
data/AdBlocker.kt                  lista de domínios, casamento por domínio-pai
data/Updater.kt                    atualização pelo GitHub Releases: consulta, download, limpeza, instalação
UpdateFileProvider.kt              FileProvider próprio para entregar o APK ao instalador
res/xml/update_paths.xml           pasta cache/update liberada ao provider
reader/ReaderExtractor.kt          extração do texto da matéria (Jsoup, estilo "readability")
ui/AppRoot.kt                      navegação simples por estado; guarda o estado da lista
ui/HomeScreen.kt                   tela inicial, cabeçalhos A/B/C/clássico, layouts, botão de topo
ui/SettingsScreen.kt               configurações A/B/C/clássico, categorias, cartão "Sobre"
ui/SourcesScreen.kt                lista, cadastro, edição e exclusão de fontes; menu exportar/importar
ui/SourcesBackup.kt                exportar/importar fontes em JSON
ui/UpdateUi.kt                     cartão e janela "Atualizar o app"
ui/ReaderScreen.kt                 WebView com bloqueios
ui/ArticleReaderScreen.kt          leitor nativo (modo leitura) com fallback para o WebView
ui/MainViewModel.kt                estados e ações
ui/FootballScreens.kt              seção Futebol: botão do cabeçalho, menu, notícias, WebView de placar/tabela/jogos
ui/FootballIcons.kt                ícones desenhados à mão (troféu, jornal, gráfico, lista, calendário, seta)
ui/Theme.kt, ui/Util.kt            tema e utilitários (tempo relativo, navegadores, compartilhar)
work/RefreshWorker.kt              atualização periódica (WorkManager)
```

### Modelo de dados (Room, versão 2)
- `Source(id, name, siteUrl, feedUrl, enabled, lastSync, lastError, categoryId?)`
- `Category(id, name)`
- `Article(url PK, sourceId, title, summary, imageUrl, publishedAt, category, read, favorite)`
- Consulta de artigos: `observe(sourceId, categoryId, onlyUnread, onlyFav, q)`; `categoryId` 0 = todas, -1 = sem categoria.
- Migração 1→2 adiciona categorias; há também `fallbackToDestructiveMigration`.

### Configurações guardadas (DataStore "settings")
`theme` (SYSTEM/LIGHT/DARK), `open_mode` (IN_APP/EXTERNAL), `browser` (pacote; vazio = padrão), `refresh_hours`, `seeded`, `football_seeded`, `football_links`, `block_popups`, `layout` (CARDS/LIST/MAGAZINE), `reader_mode`, `header_style` (A/B/C/CLASSIC, padrão C), `settings_style` (A/B/C/CLASSIC, padrão A).

### Fluxo principal
1. `NewsApp` cria o `Repository`; na primeira execução `seedIfNeeded` cria as categorias e as seis fontes.
2. `refreshAll` atualiza as fontes ativas em paralelo (3 por vez), tenta o feed conhecido, descobre outro se falhar, grava os artigos novos e apaga os com mais de 30 dias (menos favoritos).
3. `MainViewModel` combina filtros (status, categoria, fonte, busca) com os artigos e expõe tudo como `StateFlow`.
4. `AppRoot` alterna entre as telas (`home`, `sources`, `settings`, `reader`, `article`). Como a tela inicial sai da composição ao abrir outra, o `LazyListState` e o contador de atualizações ficam em `AppRoot`, o que preserva a posição ao voltar.
5. A categoria "Futebol" e as fontes Lance! e OneFootball entram uma única vez (`football_seeded`, em `seedIfNeeded`), inclusive em instalações antigas. As consultas do Room (`observe` e `observeUnread`) excluem a categoria de nome "Futebol" da visão "Todas"; ela só aparece escolhendo a categoria. A seção usa `MainViewModel.footballNews`.
6. `AppRoot` tem as telas `football` (menu), `fb_news` e `fb_web`; `backScreen` guarda de onde veio uma matéria e `sourcesBack` de onde veio Gerenciar fontes, para voltar à tela certa. Os links editados vêm de `MainViewModel.footballLinks` e `FootballPage.resolvedTabs`.
7. `openArticle` abre o leitor nativo se o modo leitura estiver ligado, o WebView caso contrário, ou o navegador externo conforme a configuração.

## 5. Assinatura e atualizações por cima

- `app/debug.keystore` é a chave padrão de debug do Android (senha `android`, alias `androiddebugkey`), sem segredo, usada para os dois tipos de build. Assim todo APK tem a mesma assinatura e instala por cima do anterior, mantendo notícias e configurações.
- **versionCode** = minutos desde 1970 no momento do build (`VERSION_CODE`, definido pelo workflow; hoje ~29 milhões). Sempre cresce, e é maior que qualquer número de execução antigo (o repositório novo recomeçou a contagem em 1). **Nunca** voltar a usar o número da execução como versionCode. **versionName** = `1.1.<número da execução>`.
- **NUNCA trocar a chave `app/debug.keystore`** nem o applicationId: o Android recusa a atualização de um APK assinado com outra chave.
- Campos `BuildConfig`: `OWNER_NAME` ("Willian R Rocha"), `OWNER_CONTACT` ("willian.wrr1@gmail.com") e `BUILD_DATE` (dd/MM/yyyy, horário de Brasília), definidos em `app/build.gradle.kts`.
- Para publicar na Play Store seria preciso criar uma chave própria; isso não é necessário para uso pessoal.

## 5A. Atualização pelo app (Configurações > Atualizar o app)

- Endpoint fixo no código (`data/Updater.kt`): `https://api.github.com/repos/willianwrr1-oss/noticias/releases/latest`. Lê `tag_name`, `published_at`, `body` e o primeiro asset `.apk` (`browser_download_url`, `size`).
- **Tag da Release:** `v<versionName>-<versionCode>`, por exemplo `v1.1.5-29512345`. O versionCode é o número depois do último hífen; se faltar, vale a linha `versionCode: N` do texto da Release. **APK com nome fixo:** `W-Noticias.apk`. Há nova versão quando o versionCode da tag é maior que o instalado.
- Onde aparece: cartão "Atualização do app" (junto do "Sobre", e item "Atualizar o app" no menu de configurações do visual C). Abre uma janela com versão instalada, última verificação, "Verificar agora", dados da versão nova e os botões "Atualizar agora", "Agora não" e "Ignorar esta versão" (depois vira "Voltar a avisar"). Nada é baixado nem instalado sem o toque em "Atualizar agora".
- Download dentro do app, só por https (redirecionamentos seguidos manualmente), para `cache/update/W-Noticias.apk`, com barra de progresso; confere se o pacote do APK é `br.com.noticiastech`. Depois abre o instalador do Android por `UpdateFileProvider` (autoridade `${applicationId}.updates`, `res/xml/update_paths.xml`). Se o app ainda não tem permissão de instalar, abre a tela do Android para liberar (permissão `REQUEST_INSTALL_PACKAGES`).
- Erros (sem internet, 404, 403/429, JSON estranho, download incompleto) viram mensagem clara; junto aparece "Baixar pelo navegador", que abre `github.com/willianwrr1-oss/noticias/releases/latest`. O navegador nunca abre sozinho.
- **Em segundo plano:** o download roda no app, sem abrir o navegador; um único download por vez ("Já existe um download em andamento"), progresso atualizado a cada ~250 ms, tamanho mínimo de 1 MB e conferência do pacote com `getPackageArchiveInfo`. A confirmação final do Android ("Deseja atualizar este app?") sempre aparece (não há instalação silenciosa sem root).
- **Limpeza:** `Updater.cleanup()` apaga tudo em `cache/update/` a cada abertura do app (chamado em `NewsApp.onCreate`), se não houver download em andamento; o Android não deixa apagar durante a instalação, então a limpeza acontece na abertura seguinte (vale para instalação concluída e para desistência). Cada novo download também apaga o que sobrou. Conferir depois da instalação: `cache/update/` vazia.
- **Pasta Segura:** o app instalado lá é uma cópia separada e precisa ser atualizado nas duas (aviso também na janela de atualização).
- Guarda em SharedPreferences "updater": última verificação, versão encontrada e versão ignorada.
- **Limites:** só verifica manualmente (sem verificação automática com o app fechado e sem aviso na tela inicial; precisaria de WorkManager e mexer em `HomeScreen`/`AppRoot`). **A primeira instalação com este recurso é manual** (baixar o APK em Releases); só as seguintes atualizam por dentro do app. Repositório privado: a API devolve 404 e só resta o botão do navegador. Sem teste em aparelho: o código foi escrito sem compilar.

## 6. GitHub Actions (`.github/workflows/build-apk.yml`)

Roda em push para `main`/`master`, tags `v*`, pull requests e manualmente. Passos: checkout, JDK 17 (Temurin), aceitar licenças do SDK (`yes | sdkmanager --licenses`; **não** usar `android-actions/setup-android`, que falhou com "Failed to find package 'tools'"), instalar Gradle 8.9 (`gradle/actions/setup-gradle@v4`), baixar a lista de anúncios Peter Lowe para `assets/adhosts.txt` (se falhar, usa a que está no repositório), `gradle --no-daemon assembleRelease`, copiar o APK para `dist/W-Noticias.apk`, mostrar o SHA-256 da assinatura no resumo da execução, guardar como artefato e publicar em Releases com tag `v<versionName>-<versionCode>` e texto com a linha `versionCode: N`. Um passo no início calcula `VERSION_CODE`, `VERSION_NAME` e `RELEASE_TAG`; o Gradle roda com até 4 tentativas e espera crescente (o cache do `~/.gradle` vem do `setup-gradle`). O workflow precisa de `permissions: contents: write`.

Para instalar: aba Releases do repositório, no celular, baixar `W-Noticias.apk` e instalar; permitir instalação de fontes desconhecidas para o navegador usado.

## 7. Como subir mudanças ao GitHub (e armadilhas já vividas)

O usuário trabalha pelo site do GitHub, sem Git no computador.

- **Edite sempre pelo caminho completo** (Code > navegar até a pasta > arquivo > editar ou "Add file > Upload files" já dentro da pasta certa). O upload pelo botão da raiz coloca o arquivo na raiz, não substitui o de dentro de `app/`.
- Já aconteceu de o `build.gradle.kts` do módulo sobrescrever o da raiz (erro "Plugin [id: 'com.android.application'] was not found"). Os dois arquivos têm o mesmo nome, mas conteúdos diferentes. O da raiz só tem o bloco `plugins { ... apply false }`.
- Já aconteceu de uma versão antiga do `HomeScreen.kt` ficar no repositório enquanto o `AppRoot.kt` era novo (erros "No parameter with name 'listState' found"). Depois de subir, conferir se a versão certa está lá procurando um termo que só existe nela.
- Os arquivos que mudam juntos precisam subir juntos (por exemplo `SettingsStore.kt`, `MainViewModel.kt`, `HomeScreen.kt` e `SettingsScreen.kt` nas mudanças de visual).
- Não esquecer a pasta oculta `.github` ao enviar o projeto inteiro.

## 8. Decisões de design e comportamento já tomadas

- Ícone: opção 4 (fundo escuro, W laranja). Nome: "W Notícias".
- Bloqueio de pop-ups: leitor com bloqueio de janelas, redirecionamentos e domínios de anúncio, mais o modo leitura nativo, que é a forma mais eficaz de evitar publicidade. Foi explicado ao usuário que nenhum bloqueio é 100% por usar WebView.
- Layout inspirado no print que o usuário enviou: cartão com imagem grande, nome da fonte colorido, "Há X minutos" e menu de três pontos.
- Visuais alternativos (cabeçalho A/B/C, configurações A/B/C): foram mostrados em maquetes e o usuário escolheu C e A como padrão, mas pediu que todas as opções ficassem selecionáveis em Configurações > Visual do app, com o visual clássico preservado.
- Botão de voltar ao topo: escolhido o modelo A (quadrado arredondado azul #2F6FEB com seta para cima, canto inferior direito).
- Rolagem de volta ao início: o `animateScrollToItem` fazia pausas porque os cartões têm alturas diferentes e imagens. A solução que funcionou (`smoothScrollToTop` em `HomeScreen.kt`) salta para perto do topo, calcula a distância restante em pixels e faz uma única animação de 380 ms com `animateScrollBy`.
- "Sobre o aplicativo": cartão no estilo de outro app do usuário (Gestão de Férias), com rótulos cinza à esquerda e valores em negrito à direita.
- **Seção Futebol (21/11/2026):** pedida com origem em Flashscore, OneFootball e Lance!, com resultados instantâneos, lance a lance, classificação, estatísticas, vídeos dos gols quando houver, e sem publicidade. Flashscore e OneFootball não têm API pública (o Flashscore usa um feed interno, sem documentação, que pode mudar sem aviso, e seus termos de uso valem para quem o consome), e o Claude não consegue testar esses sites. Por isso: notícias vêm do mecanismo de feeds do app e as telas de placar/tabela/jogos mostram as páginas dos próprios sites no WebView com bloqueio de anúncios. Fica em aberto uma versão totalmente nativa (telas próprias com dados de uma API) se o usuário quiser trocar o WebView por algo mais limpo; exigiria escolher uma API e, em geral, uma chave.
- **Descartado pelo usuário:** integração estilo Google Discover (painel à esquerda da tela inicial). O painel pertence ao Google e não aceita apps de terceiros; as alternativas (widget rolável, painel lateral por gesto) foram oferecidas e o usuário pediu para desconsiderar. Não implementar sem novo pedido.

## 9. Limitações e como lidar com erros de compilação

- O Claude não consegue compilar o projeto (sem Android SDK no ambiente de trabalho) nem acessar vários sites. Por isso, depois de cada mudança, o usuário sobe os arquivos, o GitHub Actions compila e, se falhar, ele cola o log.
- **Procedimento:** no log do Actions, procurar as linhas que começam com `e:` (erro de Kotlin) e enviá-las. Cada linha traz arquivo, linha e coluna.
- Erros já resolvidos, para não repetir:
  - `android-actions/setup-android` falhando: removido; usar o `sdkmanager --licenses`.
  - `Unresolved reference: time` no `build.gradle.kts`: os `import java.time...` precisam estar no topo do arquivo, antes do bloco `plugins`.
  - Import de `nestedScroll`: o pacote correto é `androidx.compose.ui.input.nestedscroll` (tudo minúsculo).
  - `AnimatedVisibility` chamado dentro de um escopo de `Column`: não pode ser usado assim; foi movido para uma função composable própria (`BackToTopButton`).
  - `fillParentMaxSize` não existe como import; é um modificador do escopo do item da lista.
- Itens de Compose a verificar quando houver erro em telas novas: ícones fora do pacote core, parâmetros experimentais do Material3 (precisam de `@OptIn(ExperimentalMaterial3Api::class)`), e blocos de `if/else` dentro de `Column`.
- Seção Futebol, a conferir no primeiro teste: (a) se Lance! e OneFootball trouxeram notícias (Configurações > Gerenciar fontes mostra o erro de cada fonte); (b) se os endereços do Flashscore/OneFootball/Lance! abrem as páginas certas; (c) se ainda aparece alguma publicidade ou aposta nas páginas (os seletores de esconder anúncios são genéricos e podem precisar de ajuste por site).
- O app nunca foi executado pelo Claude; os comportamentos descritos foram validados apenas pelo retorno do usuário ao testar o APK no celular.

## 10. Como continuar em outra conta do Claude

1. Crie um projeto novo (ou uma conversa nova) e anexe estes dois arquivos: `W-Noticias-projeto.zip` (código completo) e este `DOCUMENTACAO.md`. Se possível, deixe o zip extraído numa pasta de trabalho da sessão.
2. Cole o texto abaixo como primeira mensagem.
3. Para cada mudança pedida, o Claude deve devolver os arquivos alterados (e o zip atualizado) e dizer exatamente em que caminho do repositório cada um vai.
4. Depois de subir ao GitHub, se o build falhar, cole o log (as linhas `e:`).

### Texto para colar na primeira mensagem

> Vou continuar o projeto "W Notícias", um app Android (Kotlin, Jetpack Compose, Room, WorkManager) que agrega notícias. O código está no zip anexo e a documentação completa está em DOCUMENTACAO.md; leia a documentação inteira antes de qualquer mudança. Fale sempre em português do Brasil. Eu não uso Android Studio: instalo o APK gerado pelo GitHub Actions no repositório willianwrr1-oss/noticias, editando os arquivos pelo site do GitHub. Você não consegue compilar, então revise o código com cuidado (imports, ícones só do pacote core, escopos do Compose) e, ao entregar, informe quais arquivos mudaram e o caminho completo de cada um, além do zip atualizado. Se o build falhar eu colo o log com as linhas que começam com "e:". Mantenha o applicationId, a assinatura (app/debug.keystore) e o esquema de versão para que as atualizações continuem instalando por cima. Antes de implementar mudanças visuais grandes, mostre 3 opções (pode ser maquete em HTML) para eu escolher. Entendeu? Se sim, aguarde meu primeiro pedido.

## 11. Ideias que o usuário considerou e não pediu mais

- Widget de tela inicial rolável com as últimas notícias.
- Painel lateral por gesto (sobreposição na borda da tela).
- Aba "Descobrir" dentro do app com feed estilo Google Discover.

Nenhuma está implementada. Só retomar se o usuário pedir.
