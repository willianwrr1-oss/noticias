package br.com.noticiastech.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FloatingActionButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.rotate
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import br.com.noticiastech.data.Category
import br.com.noticiastech.data.Source
import br.com.noticiastech.data.HeaderStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.noticiastech.data.Article
import br.com.noticiastech.data.ArticleWithSource
import br.com.noticiastech.data.LayoutStyle
import coil.compose.AsyncImage

private val SOURCE_COLORS = listOf(
    Color(0xFF1E88E5), Color(0xFFB8860B), Color(0xFF43A047), Color(0xFFE53935),
    Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFF4511E), Color(0xFF3949AB)
)

/** Cor fixa para cada fonte, para reconhecer de longe de onde veio a notícia. */
private fun sourceColor(name: String): Color =
    SOURCE_COLORS[(name.lowercase().hashCode() and 0x7fffffff) % SOURCE_COLORS.size]

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenArticle: (Article) -> Unit,
    onShare: (Article) -> Unit,
    onOpenExternal: (Article) -> Unit,
    onSources: () -> Unit,
    onSettings: () -> Unit,
    onFootball: () -> Unit,
    listState: LazyListState,
    handledTick: Int,
    onTickHandled: (Int) -> Unit
) {
    val articles by vm.articles.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val sourceId by vm.sourceId.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryId by vm.categoryId.collectAsStateWithLifecycle()
    val headerStyle by vm.headerStyle.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val refreshTick by vm.refreshTick.collectAsStateWithLifecycle()

    // Ao terminar uma atualização com esta tela aberta, volta ao início da lista. A pequena
    // espera deixa as notícias novas entrarem antes de rolar. Se a atualização terminou
    // enquanto você lia uma matéria, [handledTick] já está igual e a posição é mantida.
    LaunchedEffect(refreshTick) {
        if (refreshTick != handledTick) {
            onTickHandled(refreshTick)
            delay(400)
            listState.smoothScrollToTop()
        }
    }

    val scope = rememberCoroutineScope()
    var showTop by remember { mutableStateOf(false) }

    // O botão azul aparece quando você sobe a lista (depois de ter descido um pouco)
    // e some ao voltar a descer ou ao chegar perto do início.
    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (i, o) ->
                val up = i < prevIndex || (i == prevIndex && o < prevOffset)
                val down = i > prevIndex || (i == prevIndex && o > prevOffset)
                if (i < 2) showTop = false
                else if (up) showTop = true
                else if (down) showTop = false
                prevIndex = i
                prevOffset = o
            }
    }

    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    var menuOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    val headerActions: @Composable RowScope.() -> Unit = {
            FootballActionButton(onClick = onFootball)
            IconButton(onClick = {
                if (searching) vm.setQuery("")
                searching = !searching
            }) {
                Icon(
                    if (searching) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searching) "Fechar busca" else "Buscar"
                )
            }
            IconButton(onClick = { vm.refresh() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.widthIn(min = 230.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Marcar tudo como lido") },
                        leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                        onClick = { menuOpen = false; vm.markAllRead() }
                    )
                    DropdownMenuItem(
                        text = { Text("Gerenciar fontes") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onSources() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp))
                    DropdownMenuItem(
                        text = { Text("Configurações") },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        onClick = { menuOpen = false; onSettings() }
                    )
                }
            }
    }

    Scaffold(
        modifier = if (headerStyle == HeaderStyle.B) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            when (headerStyle) {
                HeaderStyle.C -> MagazineHeader(
                    unread = unread,
                    searching = searching,
                    query = query,
                    onQuery = vm::setQuery,
                    actions = headerActions,
                    filter = filter,
                    onFilter = vm::setFilter,
                    categories = categories,
                    categoryId = categoryId,
                    hasUncategorized = sources.any { it.enabled && it.categoryId == null },
                    onCategory = vm::setCategoryFilter,
                    sources = sources,
                    sourceId = sourceId,
                    onSource = vm::setSource
                )
                HeaderStyle.A -> CompactHeader(
                    unread = unread,
                    searching = searching,
                    query = query,
                    onQuery = vm::setQuery,
                    actions = headerActions,
                    filter = filter,
                    onFilter = vm::setFilter,
                    categories = categories,
                    categoryId = categoryId,
                    hasUncategorized = sources.any { it.enabled && it.categoryId == null },
                    onCategory = vm::setCategoryFilter,
                    sources = sources,
                    sourceId = sourceId,
                    onSource = vm::setSource
                )
                HeaderStyle.B -> CollapsingHeader(
                    unread = unread,
                    searching = searching,
                    query = query,
                    onQuery = vm::setQuery,
                    actions = headerActions,
                    filter = filter,
                    onFilter = vm::setFilter,
                    categories = categories,
                    categoryId = categoryId,
                    hasUncategorized = sources.any { it.enabled && it.categoryId == null },
                    onCategory = vm::setCategoryFilter,
                    sources = sources,
                    sourceId = sourceId,
                    onSource = vm::setSource,
                    scrollBehavior = scrollBehavior
                )
                HeaderStyle.CLASSIC -> TopAppBar(
                title = {
                    if (searching) {
                        TextField(
                            value = query,
                            onValueChange = vm::setQuery,
                            placeholder = { Text("Buscar nas notícias") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    } else {
                        Column {
                            Text("W Notícias")
                            if (unread > 0) {
                                Text(
                                    "$unread não lidas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = headerActions
            )
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (headerStyle == HeaderStyle.CLASSIC) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(Filter.entries.toList()) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { vm.setFilter(f) },
                        label = { Text(f.label) }
                    )
                }
            }
            if (categories.isNotEmpty()) {
                val hasUncategorized = sources.any { it.enabled && it.categoryId == null }
                LazyRow(
                    modifier = Modifier.padding(top = 4.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = categoryId == 0L,
                            onClick = { vm.setCategoryFilter(0L) },
                            label = { Text("Todas as categorias") }
                        )
                    }
                    items(categories, key = { it.id }) { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { vm.setCategoryFilter(c.id) },
                            label = { Text(c.name) }
                        )
                    }
                    if (hasUncategorized) {
                        item {
                            FilterChip(
                                selected = categoryId == -1L,
                                onClick = { vm.setCategoryFilter(-1L) },
                                label = { Text("Sem categoria") }
                            )
                        }
                    }
                }
            }
            LazyRow(
                modifier = Modifier.padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = sourceId == 0L,
                        onClick = { vm.setSource(0L) },
                        label = { Text("Todas as fontes") }
                    )
                }
                items(
                    sources.filter {
                        it.enabled && (categoryId == 0L ||
                            (categoryId == -1L && it.categoryId == null) ||
                            it.categoryId == categoryId)
                    },
                    key = { it.id }
                ) { s ->
                    FilterChip(
                        selected = sourceId == s.id,
                        onClick = { vm.setSource(s.id) },
                        label = { Text(s.name) }
                    )
                }
            }

            }

            val groups = remember(articles) { articles.groupBy { dayOf(it.article.publishedAt) } }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { vm.refresh() },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                LazyColumn(state = listState) {
                    if (articles.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillParentMaxSize().padding(32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (refreshing) "Buscando notícias…" else "Nenhuma notícia por aqui.",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Puxe a lista para baixo para atualizar ou cadastre fontes no menu.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    groups.forEach { (day, list) ->
                        stickyHeader(key = "header-${day.toEpochDay()}") {
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    dayLabel(day),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(list, key = { it.article.url }) { item ->
                            val a = item.article
                            val open = { onOpenArticle(a) }
                            val fav = { vm.toggleFavorite(a.url, a.favorite) }
                            val read = { vm.setRead(a.url, !a.read) }
                            val share = { onShare(a) }
                            val external = { onOpenExternal(a) }
                            val isFirstOfDay = list.first().article.url == a.url

                            when {
                                layout == LayoutStyle.CARDS ->
                                    ArticleCard(item, false, open, fav, read, share, external)
                                layout == LayoutStyle.MAGAZINE && isFirstOfDay ->
                                    ArticleCard(item, true, open, fav, read, share, external)
                                else ->
                                    ArticleRow(item, open, fav, read)
                            }
                        }
                    }
                }
                BackToTopButton(
                    visible = showTop,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    onClick = {
                        scope.launch { listState.smoothScrollToTop() }
                    }
                )
            }
        }
    }
}

/** Cartão grande: imagem em cima, título, fonte colorida e tempo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArticleCard(
    item: ArticleWithSource,
    showSummary: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleRead: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val a = item.article
    val fade = if (a.read) 0.65f else 1f
    val accent = sourceColor(item.sourceName)
    var menu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onToggleRead)) {
            Box {
                if (a.imageUrl != null) {
                    AsyncImage(
                        model = a.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .alpha(fade)
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(accent.copy(alpha = 0.18f))
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                ) {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções", tint = Color.White)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (a.read) "Marcar como não lida" else "Marcar como lida") },
                            onClick = { menu = false; onToggleRead() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (a.favorite) "Remover dos favoritos" else "Favoritar") },
                            onClick = { menu = false; onToggleFavorite() }
                        )
                        DropdownMenuItem(
                            text = { Text("Compartilhar") },
                            onClick = { menu = false; onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text("Abrir no navegador") },
                            onClick = { menu = false; onOpenExternal() }
                        )
                    }
                }
            }

            Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 8.dp)) {
                Text(
                    a.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = if (a.read) FontWeight.Normal else FontWeight.Medium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(fade)
                )
                if (showSummary && a.summary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        a.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.sourceName,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                        Text(
                            relativeTime(a.publishedAt).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (a.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (a.favorite) "Remover dos favoritos" else "Favoritar",
                            tint = if (a.favorite) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** Linha compacta: texto à esquerda, miniatura à direita. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArticleRow(
    item: ArticleWithSource,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleRead: () -> Unit
) {
    val a = item.article
    val fade = if (a.read) 0.6f else 1f
    val accent = sourceColor(item.sourceName)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onToggleRead)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f).alpha(fade)) {
            Text(
                "${item.sourceName} · ${relativeTime(a.publishedAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
            Spacer(Modifier.height(4.dp))
            Text(
                a.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (a.read) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (a.summary.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    a.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (a.imageUrl != null) {
                AsyncImage(
                    model = a.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .alpha(fade)
                )
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                Icon(
                    if (a.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (a.favorite) "Remover dos favoritos" else "Favoritar",
                    tint = if (a.favorite) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
}


private fun initials(name: String): String {
    val parts = name.split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).replaceFirstChar { it.uppercase() }
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

/** Cabeçalho "revista": data, título com contador, fontes em bolinhas e categorias em abas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MagazineHeader(
    unread: Int,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    actions: @Composable RowScope.() -> Unit,
    filter: Filter,
    onFilter: (Filter) -> Unit,
    categories: List<Category>,
    categoryId: Long,
    hasUncategorized: Boolean,
    onCategory: (Long) -> Unit,
    sources: List<Source>,
    sourceId: Long,
    onSource: (Long) -> Unit
) {
    val dateText = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR")))
            .replaceFirstChar { it.uppercase() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (searching) {
                    TextField(
                        value = query,
                        onValueChange = onQuery,
                        placeholder = { Text("Buscar nas notícias") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                } else {
                    Text(
                        dateText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("W Notícias", style = MaterialTheme.typography.headlineSmall)
                        if (unread > 0) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "$unread",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
            actions()
        }

        val visibleSources = sources.filter {
            it.enabled && (categoryId == 0L ||
                (categoryId == -1L && it.categoryId == null) ||
                it.categoryId == categoryId)
        }
        LazyRow(
            modifier = Modifier.padding(top = 8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "src-all") {
                SourceBubble(label = "Todas", text = "W", color = MaterialTheme.colorScheme.primary, selected = sourceId == 0L) {
                    onSource(0L)
                }
            }
            items(visibleSources, key = { "src-${it.id}" }) { s ->
                SourceBubble(label = s.name, text = initials(s.name), color = sourceColor(s.name), selected = sourceId == s.id) {
                    onSource(s.id)
                }
            }
        }

        if (categories.isNotEmpty()) {
            val tabs = buildList {
                add(0L to "Todas")
                categories.forEach { add(it.id to it.name) }
                if (hasUncategorized) add(-1L to "Sem categoria")
            }
            val selectedIndex = tabs.indexOfFirst { it.first == categoryId }.coerceAtLeast(0)
            ScrollableTabRow(
                selectedTabIndex = selectedIndex,
                edgePadding = 12.dp,
                containerColor = Color.Transparent
            ) {
                tabs.forEachIndexed { i, (id, label) ->
                    Tab(selected = i == selectedIndex, onClick = { onCategory(id) }, text = { Text(label, maxLines = 1) })
                }
            }
        } else {
            HorizontalDivider()
        }

        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Filter.entries.forEach { f ->
                FilterChip(selected = filter == f, onClick = { onFilter(f) }, label = { Text(f.label) })
            }
        }
    }
}

@Composable
private fun SourceBubble(label: String, text: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(64.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f))
                .then(if (selected) Modifier.border(2.dp, color, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(text, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}


/** Linha única de filtros: fonte (abre painel), Não lidas, Favoritas e categorias. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    filter: Filter,
    onFilter: (Filter) -> Unit,
    categories: List<Category>,
    categoryId: Long,
    hasUncategorized: Boolean,
    onCategory: (Long) -> Unit,
    sources: List<Source>,
    sourceId: Long,
    onSource: (Long) -> Unit
) {
    var sheet by remember { mutableStateOf(false) }
    val sourceName = sources.firstOrNull { it.id == sourceId }?.name
    LazyRow(
        modifier = Modifier.padding(vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = sourceId != 0L,
                onClick = { sheet = true },
                label = { Text(sourceName ?: "Fontes", maxLines = 1) },
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) }
            )
        }
        items(listOf(Filter.UNREAD, Filter.FAVORITES)) { f ->
            FilterChip(
                selected = filter == f,
                onClick = { onFilter(if (filter == f) Filter.ALL else f) },
                label = { Text(f.label) }
            )
        }
        item { Spacer(Modifier.width(4.dp)) }
        item {
            FilterChip(selected = categoryId == 0L, onClick = { onCategory(0L) }, label = { Text("Todas") })
        }
        items(categories, key = { "cat-${it.id}" }) { c ->
            FilterChip(selected = categoryId == c.id, onClick = { onCategory(c.id) }, label = { Text(c.name) })
        }
        if (hasUncategorized) {
            item {
                FilterChip(selected = categoryId == -1L, onClick = { onCategory(-1L) }, label = { Text("Sem categoria") })
            }
        }
    }
    if (sheet) {
        val visible = sources.filter {
            it.enabled && (categoryId == 0L ||
                (categoryId == -1L && it.categoryId == null) ||
                it.categoryId == categoryId)
        }
        ModalBottomSheet(onDismissRequest = { sheet = false }) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Text(
                    "Fontes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                val options = listOf(0L to "Todas as fontes") + visible.map { it.id to it.name }
                options.forEach { (id, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSource(id); sheet = false }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sourceId == id, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

/** Cabeçalho compacto: título e contador na mesma barra, uma única linha de filtros. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactHeader(
    unread: Int,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    actions: @Composable RowScope.() -> Unit,
    filter: Filter,
    onFilter: (Filter) -> Unit,
    categories: List<Category>,
    categoryId: Long,
    hasUncategorized: Boolean,
    onCategory: (Long) -> Unit,
    sources: List<Source>,
    sourceId: Long,
    onSource: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (searching) {
                    TextField(
                        value = query,
                        onValueChange = onQuery,
                        placeholder = { Text("Buscar nas notícias") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                } else {
                    Text("W Notícias", style = MaterialTheme.typography.titleLarge)
                    if (unread > 0) {
                        Text(
                            "$unread não lidas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            actions()
        }
        FilterRow(filter, onFilter, categories, categoryId, hasUncategorized, onCategory, sources, sourceId, onSource)
    }
}

/** Cabeçalho com título grande que encolhe ao rolar a lista; os filtros ficam fixos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsingHeader(
    unread: Int,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    actions: @Composable RowScope.() -> Unit,
    filter: Filter,
    onFilter: (Filter) -> Unit,
    categories: List<Category>,
    categoryId: Long,
    hasUncategorized: Boolean,
    onCategory: (Long) -> Unit,
    sources: List<Source>,
    sourceId: Long,
    onSource: (Long) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior
) {
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
        LargeTopAppBar(
            title = {
                if (searching) {
                    TextField(
                        value = query,
                        onValueChange = onQuery,
                        placeholder = { Text("Buscar nas notícias") },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                } else {
                    Column {
                        Text("W Notícias", maxLines = 1)
                        if (unread > 0) {
                            Text(
                                "$unread não lidas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            actions = actions,
            scrollBehavior = scrollBehavior
        )
        FilterRow(filter, onFilter, categories, categoryId, hasUncategorized, onCategory, sources, sourceId, onSource)
    }
}


/** Botão azul "voltar ao topo". Fica em função própria para não herdar o receptor da coluna. */
@Composable
private fun BackToTopButton(visible: Boolean, modifier: Modifier, onClick: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        FloatingActionButton(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFF2F6FEB),
            contentColor = Color.White,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "Voltar ao topo",
                modifier = Modifier.rotate(90f)
            )
        }
    }
}


/**
 * Volta ao início da lista com uma única animação contínua, de duração fixa. O
 * animateScrollToItem refaz a estimativa a cada cartão medido (alturas diferentes, imagens) e
 * por isso anda "aos soquinhos". Aqui salta até perto do topo, calcula a distância restante
 * em pixels e anima só esse trecho; um último ajuste curto corrige qualquer sobra da estimativa.
 */
private suspend fun LazyListState.smoothScrollToTop() {
    if (firstVisibleItemIndex > 3) scrollToItem(3)
    val sizes = layoutInfo.visibleItemsInfo.map { it.size }.filter { it > 0 }
    val avg = if (sizes.isEmpty()) 600f else sizes.average().toFloat()
    val distance = firstVisibleItemScrollOffset + firstVisibleItemIndex * avg
    if (distance > 0f) {
        animateScrollBy(-distance, tween(durationMillis = 380, easing = FastOutSlowInEasing))
    }
    if (firstVisibleItemIndex != 0 || firstVisibleItemScrollOffset != 0) scrollToItem(0)
}
