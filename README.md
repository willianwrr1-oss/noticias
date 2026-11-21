# W Notícias

Aplicativo Android (13 ou superior) que reúne as notícias de vários sites de tecnologia e regionais em uma lista só.

## O que faz

- Fontes já cadastradas: TecMundo, Olhar Digital, Tecnoblog, Canaltech, Terra do Mandu e Tribuna das Águas.
- Cadastro de novas fontes: basta digitar o endereço do site (o app procura o feed RSS sozinho) ou colar o endereço do feed. Cada fonte pode ser editada (nome e endereço), desligada ou excluída.
- Categorias de fontes: cada fonte pode ter uma categoria (escolhida ao cadastrar/editar), as categorias se criam, renomeiam e excluem em Configurações, e a tela inicial tem uma linha de filtro por categoria.
- Organização por data (Hoje, Ontem...), por fonte, por não lidas e favoritas, com busca por palavra.
- Três layouts da lista, à escolha em Configurações: Cartões (imagem grande, padrão), Lista compacta e Revista (destaque do dia + lista). Cada fonte tem uma cor própria.
- Notícias ficam salvas no celular por 30 dias (favoritas não são apagadas) e a lista funciona offline.
- Atualização ao abrir, puxando a lista para baixo e automática em segundo plano (1, 3, 6, 12 horas ou só manual).
- Abre a matéria dentro do app ou no navegador, com escolha de qual navegador usar.
- Modo leitura: abre a matéria só com título, texto e imagens, sem anúncios nem pop-ups (se a extração falhar, abre a página normal). O botão "Ver página original" volta ao site.
- Lista de domínios de anúncio (Peter Lowe) baixada automaticamente a cada build do GitHub Actions.
- Leitor do app com bloqueio de pop-ups, redirecionamentos automáticos e anúncios conhecidos (liga/desliga em Configurações).
- Tema claro, noturno ou seguindo o sistema.
- Toque longo numa notícia marca como lida/não lida.
- Botão azul de voltar ao topo ao subir a lista, e a lista mantém a posição ao voltar de uma matéria.
- Visuais à escolha em Configurações > Visual do app: cabeçalho da tela inicial (A, B, C ou clássico) e menu de configurações (A, B, C ou clássico).
- "Sobre o aplicativo" com versão, data da última atualização, contato e proteção de dados.

## Como instalar pelo GitHub (sem Android Studio)

1. Crie um repositório novo no GitHub (pode ser privado) e envie todo o conteúdo desta pasta, incluindo a pasta oculta `.github`.
   Pelo terminal:
   ```
   git init
   git add .
   git commit -m "W Notícias"
   git branch -M main
   git remote add origin https://github.com/SEU_USUARIO/SEU_REPO.git
   git push -u origin main
   ```
2. Abra a aba **Actions** do repositório. O workflow **Gerar APK** roda sozinho a cada envio (leva uns 5 a 8 minutos na primeira vez). Também dá para rodar à mão em *Run workflow*.
3. Quando terminar, abra a aba **Releases** no celular e baixe `W-Noticias.apk`. (O mesmo arquivo também fica em *Actions > execução > Artifacts*.)
4. Instale o APK. O Android vai pedir para permitir a instalação de apps do navegador/gerenciador de arquivos usado.

Como todos os APKs usam a mesma chave de assinatura (`app/debug.keystore`), uma versão nova instala por cima da anterior sem perder as notícias nem as configurações.

> A chave incluída é a "debug key" padrão do Android, sem segredo. Serve para uso pessoal. Para publicar na Play Store, gere sua própria chave.

## Compilar localmente

Android Studio (Koala ou mais novo) abre a pasta direto. Ou, com JDK 17 e Android SDK 34: `gradle assembleRelease`.

## Observações sobre os feeds

- O app mostra título, resumo, imagem e link; a leitura completa acontece no site de origem.
- Se um site não oferecer RSS, o app tenta caminhos comuns (`/feed`, `/rss`...) e, por último, o Google Notícias restrito ao site. Em Fontes dá para ver o status e o erro de cada uma.
- O TecMundo passou para dentro do Estadão em 2026; se o feed antigo não responder, a busca automática cobre.

## Estrutura

- `data/`: banco Room, leitor de RSS/Atom, repositório e configurações
- `ui/`: telas em Jetpack Compose (lista, fontes, configurações, leitor)
- `work/`: atualização em segundo plano (WorkManager)
- `.github/workflows/build-apk.yml`: gera o APK e publica em Releases


## Documentação completa

Veja `DOCUMENTACAO.md` para a arquitetura, o histórico de decisões, os erros já resolvidos e como continuar o projeto em outra conta do Claude.
