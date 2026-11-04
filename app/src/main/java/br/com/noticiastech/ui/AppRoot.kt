package br.com.noticiastech.ui

import androidx.compose.runtime.Composable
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

@Composable
fun AppRoot(vm: MainViewModel, dark: Boolean) {
    val context = LocalContext.current
    val openMode by vm.openMode.collectAsStateWithLifecycle()
    val browser by vm.browser.collectAsStateWithLifecycle()
    val blockPopups by vm.blockPopups.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(HOME) }
    var readerUrl by rememberSaveable { mutableStateOf("") }
    var readerTitle by rememberSaveable { mutableStateOf("") }

    val openArticle: (Article) -> Unit = { a ->
        vm.setRead(a.url, true)
        if (openMode == OpenMode.IN_APP) {
            readerUrl = a.url
            readerTitle = a.title
            screen = READER
        } else {
            openExternal(context, a.url, browser)
        }
    }

    when (screen) {
        SOURCES -> SourcesScreen(vm = vm, onBack = { screen = HOME })
        SETTINGS -> SettingsScreen(vm = vm, onBack = { screen = HOME })
        READER -> ReaderScreen(
            url = readerUrl,
            title = readerTitle,
            dark = dark,
            blockPopups = blockPopups,
            onClose = { screen = HOME },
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
            onSources = { screen = SOURCES },
            onSettings = { screen = SETTINGS }
        )
    }
}
