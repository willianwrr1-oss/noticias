package br.com.noticiastech.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.noticiastech.reader.Block
import br.com.noticiastech.reader.ReaderArticle
import br.com.noticiastech.reader.ReaderExtractor
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface ReaderState {
    data object Loading : ReaderState
    data class Ok(val article: ReaderArticle) : ReaderState
    data object Failed : ReaderState
}

/** Leitor nativo: mostra só título, texto e imagens da matéria, sem anúncios nem pop-ups. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleReaderScreen(
    url: String,
    title: String,
    onClose: () -> Unit,
    onOriginalPage: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    var state by remember(url) { mutableStateOf<ReaderState>(ReaderState.Loading) }
    var menuOpen by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    LaunchedEffect(url) {
        val result = withContext(Dispatchers.IO) {
            try {
                ReaderState.Ok(ReaderExtractor.extract(url))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ReaderState.Failed
            }
        }
        state = result
        if (result is ReaderState.Failed) {
            Toast.makeText(
                context,
                "Modo leitura indisponível nesta matéria. Abrindo a página.",
                Toast.LENGTH_LONG
            ).show()
            onOriginalPage()
        }
    }

    val current = state
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        (current as? ReaderState.Ok)?.article?.site ?: title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar à lista")
                    }
                },
                actions = {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Compartilhar")
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Ver página original") },
                            onClick = { menuOpen = false; onOriginalPage() }
                        )
                        DropdownMenuItem(
                            text = { Text("Abrir no navegador") },
                            onClick = { menuOpen = false; onOpenExternal() }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (current) {
                is ReaderState.Ok -> ArticleContent(current.article, onOriginalPage)
                else -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun ArticleContent(article: ReaderArticle, onOriginalPage: () -> Unit) {
    val body = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    article.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    article.site ?: article.host,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (article.heroImage != null) {
            item {
                AsyncImage(
                    model = article.heroImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
        items(article.blocks) { block ->
            when (block) {
                is Block.Heading -> Text(
                    block.text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                is Block.Paragraph -> Text(block.text, style = body)
                is Block.Quote -> Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        block.text,
                        style = body,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                is Block.Bullet -> Text("•  ${block.text}", style = body)
                is Block.Image -> AsyncImage(
                    model = block.url,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
        item {
            Column {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onOriginalPage, modifier = Modifier.fillMaxWidth()) {
                    Text("Ver página original")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Fonte: ${article.host}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
