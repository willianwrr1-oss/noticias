package br.com.noticiastech.ui

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.noticiastech.data.Article
import br.com.noticiastech.data.OpenMode

private const val HOME = "home"
private const val SOURCES = "sources"
private const val SETTINGS = "settings"
private const val READER = "reader"
private const val ARTICLE = "article"
private const val FOOTBALL = "football"
private const val FB_NEWS = "fb_news"
private const val FB_WEB = "fb_web"

@Composable
fun AppRoot(vm: MainViewModel, dark: Boolean) {
    val context = LocalContext.current
    val openMode by vm.openMode.collectAsStateWithLifecycle()
    val browser by vm.browser.collectAsStateWithLifecycle()
    val blockPopups by vm.blockPopups.collectAsStateWithLifecycle()
    val readerMode by vm.readerMode.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(HOME) }

    // A posição da lista fica aqui (e não na tela inicial) para sobreviver à ida e volta
    // para uma matéria, quando a tela inicial sai da composição.
    val listState = rememberLazyListState()
    val refreshTick by vm.refreshTick.collectAsStateWithLifecycle()
    var handledTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(screen, refreshTick) {
        if (screen != HOME) handledTick = refreshTick
    }
    // Tela para onde voltar ao fechar uma matéria (a lista principal ou as notícias do futebol)
    var backScreen by rememberSaveable { mutableStateOf(HOME) }
    var fbPage by rememberSaveable { mutableStateOf(FootballPage.LIVE.name) }
    var sourcesBack by rememberSaveable { mutableStateOf(HOME) }
    val fbLinks by vm.footballLinks.collectAsStateWithLifecycle()
    val fbPageValue = runCatching { FootballPage.valueOf(fbPage) }.getOrDefault(FootballPage.LIVE)
    var readerUrl by rememberSaveable { mutableStateOf("") }
    var readerTitle by rememberSaveable { mutableStateOf("") }

    val openArticle: (Article) -> Unit = { a ->
        vm.setRead(a.url, true)
        if (openMode == OpenMode.IN_APP) {
            backScreen = screen
            readerUrl = a.url
            readerTitle = a.title
            screen = if (readerMode) ARTICLE else READER
        } else {
            openExternal(context, a.url, browser)
        }
    }

    when (screen) {
        SOURCES -> SourcesScreen(vm = vm, onBack = { screen = sourcesBack })
        SETTINGS -> SettingsScreen(vm = vm, onBack = { screen = HOME })
        FOOTBALL -> FootballMenuScreen(
            links = fbLinks,
            onSaveLink = vm::setFootballLink,
            onBack = { screen = HOME },
            onNews = { screen = FB_NEWS },
            onEditNews = {
                sourcesBack = FOOTBALL
                screen = SOURCES
            },
            onOpen = { page ->
                fbPage = page.name
                screen = FB_WEB
            }
        )
        FB_NEWS -> FootballNewsScreen(
            vm = vm,
            onBack = { screen = FOOTBALL },
            onOpenArticle = openArticle
        )
        FB_WEB -> FootballWebScreen(
            page = fbPageValue,
            tabs = fbPageValue.resolvedTabs(fbLinks),
            blockAds = blockPopups,
            dark = dark,
            onBack = { screen = FOOTBALL },
            onOpenExternal = { openExternal(context, it, browser) }
        )
        ARTICLE -> ArticleReaderScreen(
            url = readerUrl,
            title = readerTitle,
            onClose = { screen = backScreen },
            onOriginalPage = { screen = READER },
            onOpenExternal = { openExternal(context, readerUrl, browser) },
            onShare = { shareLink(context, readerTitle, readerUrl) }
        )
        READER -> ReaderScreen(
            url = readerUrl,
            title = readerTitle,
            dark = dark,
            blockPopups = blockPopups,
            onClose = { screen = backScreen },
            onReaderMode = { screen = ARTICLE },
            onOpenExternal = { openExternal(context, readerUrl, browser) },
            onShare = { shareLink(context, readerTitle, readerUrl) }
        )
        else -> HomeScreen(
            vm = vm,
            onOpenArticle = openArticle,
            onShare = { a -> shareLink(context, a.title, a.url) },
            onOpenExternal = { a ->
                vm.setRead(a.url, true)
                openExternal(context, a.url, browser)
            },
            onSources = {
                sourcesBack = HOME
                screen = SOURCES
            },
            onSettings = { screen = SETTINGS },
            onFootball = { screen = FOOTBALL },
            listState = listState,
            handledTick = handledTick,
            onTickHandled = { handledTick = it }
        )
    }
}
