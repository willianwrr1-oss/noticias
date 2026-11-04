package br.com.noticiastech.ui

import androidx.compose.foundation.ExperimentalFoundationApi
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

    val refreshTick by vm.refreshTick.collectAsStateWithLifecycle()

    // Ao terminar uma atualização com esta tela aberta, volta ao início da lista. A pequena
    // espera deixa as notícias novas entrarem antes de rolar. Se a atualização terminou
    // enquanto você lia uma matéria, [handledTick] já está igual e a posição é mantida.
    LaunchedEffect(refreshTick) {
        if (refreshTick != handledTick) {
            onTickHandled(refreshTick)
            delay(400)
            listState.animateScrollToItem(0)
        }
    }

    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    var menuOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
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
                actions = {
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
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Marcar tudo como lido") },
                            onClick = { menuOpen = false; vm.markAllRead() }
                        )
                        DropdownMenuItem(
                            text = { Text("Fontes") },
                            onClick = { menuOpen = false; onSources() }
                        )
                        DropdownMenuItem(
                            text = { Text("Configurações") },
                            onClick = { menuOpen = false; onSettings() }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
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
