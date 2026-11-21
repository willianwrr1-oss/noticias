package br.com.noticiastech.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.noticiastech.data.AdBlocker
import br.com.noticiastech.data.Article
import coil.compose.AsyncImage
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayInputStream

private val FbGreen = Color(0xFF1B9E4B)

// ---------------------------------------------------------------------------
// Botão "Futebol" do cabeçalho da tela inicial
// ---------------------------------------------------------------------------

/** Ícone de troféu com o nome "Futebol" embaixo, usado nas ações dos cabeçalhos. */
@Composable
fun FootballActionButton(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            FootballIcons.Trophy,
            contentDescription = "Futebol",
            tint = FbGreen,
            modifier = Modifier.size(22.dp)
        )
        Text(
            "Futebol",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = FbGreen,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// Menu da seção
// ---------------------------------------------------------------------------

/** Páginas externas da seção; cada uma pode ser vista pela fonte que você preferir. */
data class WebTab(val label: String, val url: String)

enum class FootballPage(val title: String, val tabs: List<WebTab>) {
    LIVE(
        "Resultados ao vivo",
        listOf(
            WebTab("Flashscore", "https://www.flashscore.com.br/"),
            WebTab("OneFootball", "https://onefootball.com/pt-br/home")
        )
    ),
    TABLE(
        "Classificação",
        listOf(
            WebTab("Flashscore", "https://www.flashscore.com.br/futebol/brasil/"),
            WebTab("OneFootball", "https://onefootball.com/pt-br/home")
        )
    ),
    TODAY(
        "Jogos de hoje",
        listOf(
            WebTab("Lance!", "https://www.lance.com.br/tudo-sobre/jogos-de-hoje"),
            WebTab("Flashscore", "https://www.flashscore.com.br/"),
            WebTab("OneFootball", "https://onefootball.com/pt-br/home")
        )
    )
}

/** Chave do link de uma aba nas configurações (ex.: "LIVE:0"). */
fun FootballPage.linkKey(index: Int): String = "$name:$index"

/** Abas com os endereços personalizados pelo usuário no lugar dos padrões. */
fun FootballPage.resolvedTabs(links: Map<String, String>): List<WebTab> =
    tabs.mapIndexed { i, t -> t.copy(url = links[linkKey(i)]?.takeIf { it.isNotBlank() } ?: t.url) }

/** Acrescenta https:// quando faltar e confere se é um endereço válido; null se não for. */
private fun normalizeUrl(raw: String): String? {
    val t = raw.trim()
    if (t.isEmpty()) return null
    val full = if (t.startsWith("http://") || t.startsWith("https://")) t else "https://$t"
    return if (full.toHttpUrlOrNull() != null) full else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootballMenuScreen(
    links: Map<String, String>,
    onSaveLink: (key: String, url: String?) -> Unit,
    onBack: () -> Unit,
    onNews: () -> Unit,
    onEditNews: () -> Unit,
    onOpen: (FootballPage) -> Unit
) {
    BackHandler(onBack = onBack)
    var editing by remember { mutableStateOf<FootballPage?>(null) }
    editing?.let { page ->
        EditLinksDialog(
            page = page,
            current = page.resolvedTabs(links).map { it.url },
            onSave = { urls ->
                urls.forEachIndexed { i, u ->
                    onSaveLink(page.linkKey(i), if (u == page.tabs[i].url) null else u)
                }
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (dark) FbGreen.copy(alpha = 0.22f) else Color(0xFFD9F2E1)
    val pillText = if (dark) Color(0xFF6FD99A) else Color(0xFF0A7A33)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Futebol") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "MENU PRINCIPAL",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(shape = CircleShape, color = pillBg) {
                            Text(
                                "Nova seção",
                                color = pillText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.size(16.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Row(
                                Modifier.padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    FootballIcons.Trophy,
                                    contentDescription = null,
                                    tint = FbGreen,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    "FUTEBOL",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                            MenuRow(
                                FootballIcons.News,
                                "Notícias do futebol",
                                "Últimas notícias e transferências",
                                onEdit = onEditNews,
                                onClick = onNews
                            )
                            MenuRow(
                                FootballIcons.Live,
                                "Resultados ao vivo",
                                "Placar das partidas",
                                onEdit = { editing = FootballPage.LIVE }
                            ) { onOpen(FootballPage.LIVE) }
                            MenuRow(
                                FootballIcons.Table,
                                "Classificação",
                                "Tabela dos campeonatos",
                                onEdit = { editing = FootballPage.TABLE }
                            ) { onOpen(FootballPage.TABLE) }
                            MenuRow(
                                FootballIcons.Calendar,
                                "Jogos de hoje",
                                "Agenda das partidas",
                                onEdit = { editing = FootballPage.TODAY }
                            ) { onOpen(FootballPage.TODAY) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onEdit: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "Editar o link de $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Icon(FootballIcons.Chevron, contentDescription = null, modifier = Modifier.size(22.dp))
    }
}

/** Caixa para trocar o endereço exato de cada aba de uma página da seção. */
@Composable
private fun EditLinksDialog(
    page: FootballPage,
    current: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val texts = remember { mutableStateListOf<String>().apply { addAll(current) } }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Links de ${page.title}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Cada aba abre o endereço abaixo. Cole o link exato da página que você quer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                page.tabs.forEachIndexed { i, tab ->
                    OutlinedTextField(
                        value = texts[i],
                        onValueChange = { texts[i] = it; error = null },
                        label = { Text(tab.label) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = {
                    page.tabs.forEachIndexed { i, tab -> texts[i] = tab.url }
                    error = null
                }) { Text("Restaurar endereços padrão") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val fixed = texts.map { normalizeUrl(it) }
                if (fixed.any { it == null }) {
                    error = "Algum endereço está inválido. Confira e tente de novo."
                } else {
                    onSave(fixed.filterNotNull())
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// ---------------------------------------------------------------------------
// Notícias do futebol
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootballNewsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenArticle: (Article) -> Unit
) {
    BackHandler(onBack = onBack)
    val news by vm.footballNews.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notícias do futebol") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.refresh() },
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (news.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (refreshing) "Buscando as notícias…"
                        else "Ainda não há notícias de futebol. Puxe para baixo para atualizar.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(news, key = { it.article.url }) { row ->
                        FootballNewsCard(
                            article = row.article,
                            sourceName = row.sourceName,
                            onClick = { onOpenArticle(row.article) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FootballNewsCard(article: Article, sourceName: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
            }
            Column(Modifier.padding(14.dp)) {
                Text(
                    "$sourceName · ${relativeTime(article.publishedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FbGreen
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    article.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (article.read) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(if (article.read) 0.7f else 1f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Placar ao vivo, classificação e jogos de hoje (páginas dos sites, sem anúncios)
// ---------------------------------------------------------------------------

/** Só estes sites abrem dentro do leitor; qualquer outro link vai para o navegador, ao toque. */
private val ALLOWED_HOSTS = listOf(
    "flashscore.com.br", "flashscore.com", "flashscore.pt", "livesport.com",
    "onefootball.com", "lance.com.br"
)

/** Também vale o site dos links que o usuário editou, para a navegação dentro dele funcionar. */
private fun allowedHost(host: String?, extra: List<String>): Boolean =
    host != null && (ALLOWED_HOSTS + extra).any { host == it || host.endsWith(".$it") }

/**
 * Esconde por CSS os espaços de publicidade mais comuns. Pode ser executado várias vezes:
 * a marca window.__wnClean evita duplicar a folha de estilo.
 */
private const val CLEAN_JS = """
(function () {
  if (window.__wnClean) return;
  window.__wnClean = true;
  var css = '[id^="div-gpt-ad"],[id*="google_ads"],ins.adsbygoogle,.adsbygoogle,.adsenvelope,' +
    '[class*="adsbox"],[class*="ad-slot"],[class*="adslot"],[class*="advert"],[id*="advert"],' +
    '[class*="publicidade"],[id*="publicidade"],[data-ad],[data-ad-slot],' +
    '[aria-label="Publicidade"],[aria-label="Advertisement"],' +
    'iframe[src*="doubleclick"],iframe[src*="googlesyndication"],iframe[id^="google_ads"]' +
    '{display:none !important;height:0 !important;min-height:0 !important;margin:0 !important;padding:0 !important;}';
  var st = document.createElement('style');
  st.textContent = css;
  (document.head || document.documentElement).appendChild(st);
})();
"""

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FootballWebScreen(
    page: FootballPage,
    tabs: List<WebTab>,
    blockAds: Boolean,
    dark: Boolean,
    onBack: () -> Unit,
    onOpenExternal: (String) -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val blocking by rememberUpdatedState(blockAds)
    val externalOpener by rememberUpdatedState(onOpenExternal)

    val safeIndex = tabIndex.coerceIn(0, tabs.lastIndex)
    val extraHosts = remember(tabs) {
        tabs.mapNotNull { it.url.toHttpUrlOrNull()?.host?.removePrefix("www.") }
    }

    // Trocar de fonte carrega a página correspondente no mesmo WebView.
    LaunchedEffect(safeIndex) {
        val w = webView
        if (w != null && w.url != tabs[safeIndex].url) w.loadUrl(tabs[safeIndex].url)
    }

    BackHandler {
        if (customView != null) {
            customCallback?.onCustomViewHidden()
            customView = null
            customCallback = null
        } else {
            val w = webView
            if (w != null && w.canGoBack()) w.goBack() else onBack()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(page.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                    actions = {
                        IconButton(onClick = { webView?.reload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Abrir no navegador") },
                                    onClick = {
                                        menuOpen = false
                                        externalOpener(webView?.url ?: tabs[safeIndex].url)
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (tabs.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabs.forEachIndexed { i, tab ->
                            FilterChip(
                                selected = i == safeIndex,
                                onClick = { tabIndex = i },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.isAlgorithmicDarkeningAllowed = dark
                                settings.setSupportMultipleWindows(false)
                                settings.javaScriptCanOpenWindowsAutomatically = false

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView,
                                        request: WebResourceRequest
                                    ): Boolean {
                                        val scheme = request.url.scheme
                                        if (scheme != "http" && scheme != "https") return true
                                        if (allowedHost(request.url.host, extraHosts)) return false
                                        // Outro site: só abre (fora do app) se você tocou num link.
                                        if (request.isForMainFrame && request.hasGesture()) {
                                            externalOpener(request.url.toString())
                                        }
                                        return true
                                    }

                                    override fun shouldInterceptRequest(
                                        view: WebView,
                                        request: WebResourceRequest
                                    ): WebResourceResponse? {
                                        if (blocking && AdBlocker.isBlocked(request.url.host)) {
                                            return WebResourceResponse(
                                                "text/plain", "utf-8",
                                                ByteArrayInputStream(ByteArray(0))
                                            )
                                        }
                                        return null
                                    }

                                    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                        progress = 0
                                    }

                                    override fun onPageFinished(view: WebView, url: String?) {
                                        if (blocking) view.evaluateJavascript(CLEAN_JS, null)
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                                        progress = newProgress
                                        if (blocking && newProgress >= 40) {
                                            view.evaluateJavascript(CLEAN_JS, null)
                                        }
                                    }

                                    override fun onCreateWindow(
                                        view: WebView,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: android.os.Message
                                    ): Boolean = false

                                    // Vídeos dos gols em tela cheia
                                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                                        customCallback?.onCustomViewHidden()
                                        customView = view
                                        customCallback = callback
                                    }

                                    override fun onHideCustomView() {
                                        customView = null
                                        customCallback = null
                                    }

                                    override fun onJsAlert(
                                        view: WebView, url: String?, message: String?, result: JsResult
                                    ): Boolean {
                                        if (!blocking) return false
                                        result.cancel()
                                        return true
                                    }

                                    override fun onJsConfirm(
                                        view: WebView, url: String?, message: String?, result: JsResult
                                    ): Boolean {
                                        if (!blocking) return false
                                        result.cancel()
                                        return true
                                    }

                                    override fun onJsPrompt(
                                        view: WebView, url: String?, message: String?,
                                        defaultValue: String?, result: JsPromptResult
                                    ): Boolean {
                                        if (!blocking) return false
                                        result.cancel()
                                        return true
                                    }
                                }
                                loadUrl(tabs[safeIndex].url)
                                webView = this
                            }
                        },
                        onRelease = { it.destroy() }
                    )
                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Vídeo em tela cheia por cima de tudo
        customView?.let { v ->
            AndroidView(
                factory = { v },
                modifier = Modifier.fillMaxSize().background(Color.Black)
            )
        }
    }
}
