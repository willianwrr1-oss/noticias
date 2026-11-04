package br.com.noticiastech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.noticiastech.data.Source

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesScreen(vm: MainViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val sources by vm.sources.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val adding by vm.adding.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newUrl by rememberSaveable { mutableStateOf("") }
    var newCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var toDelete by remember { mutableStateOf<Source?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Fontes de notícias") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingId = null
                    newName = ""
                    newUrl = ""
                    newCategoryId = null
                    showAdd = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Adicionar fonte") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            items(sources, key = { it.id }) { s ->
                val error = s.lastError
                val categoryName = categories.firstOrNull { it.id == s.categoryId }?.name
                ListItem(
                    headlineContent = { Text(s.name) },
                    supportingContent = {
                        Column {
                            Text(
                                categoryName ?: "Sem categoria",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                s.siteUrl,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                when {
                                    error != null -> "Erro: $error"
                                    s.lastSync == 0L -> "Aguardando a primeira atualização"
                                    else -> "Atualizado ${relativeTime(s.lastSync)}"
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (error != null) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = s.enabled,
                                onCheckedChange = { vm.setSourceEnabled(s.id, it) }
                            )
                            IconButton(onClick = {
                                editingId = s.id
                                newName = s.name
                                newUrl = s.siteUrl
                                newCategoryId = s.categoryId
                                showAdd = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar ${s.name}")
                            }
                            IconButton(onClick = { toDelete = s }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remover ${s.name}")
                            }
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { if (!adding) showAdd = false },
            title = { Text(if (editingId != null) "Editar fonte" else "Adicionar fonte") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nome (opcional)") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text("Site ou endereço do feed RSS") },
                        placeholder = { Text("exemplo.com.br") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Categoria",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = newCategoryId == null,
                            onClick = { newCategoryId = null },
                            label = { Text("Sem categoria") }
                        )
                        categories.forEach { c ->
                            FilterChip(
                                selected = newCategoryId == c.id,
                                onClick = { newCategoryId = c.id },
                                label = { Text(c.name) }
                            )
                        }
                    }
                    if (categories.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Crie categorias em Configurações > Categorias de fontes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Basta o endereço do site: o app procura o feed RSS sozinho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !adding && newUrl.isNotBlank(),
                    onClick = {
                        val done: (Boolean) -> Unit = { ok ->
                            if (ok) {
                                showAdd = false
                                editingId = null
                                newName = ""
                                newUrl = ""
                                newCategoryId = null
                            }
                        }
                        val id = editingId
                        if (id != null) vm.editSource(id, newName, newUrl, newCategoryId, done)
                        else vm.addSource(newName, newUrl, newCategoryId, done)
                    }
                ) {
                    Text(
                        when {
                            adding -> "Buscando…"
                            editingId != null -> "Salvar"
                            else -> "Adicionar"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !adding, onClick = { showAdd = false }) { Text("Cancelar") }
            }
        )
    }

    toDelete?.let { src ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Remover ${src.name}?") },
            text = { Text("As notícias dessa fonte guardadas no celular também serão apagadas.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteSource(src.id)
                    toDelete = null
                }) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Cancelar") }
            }
        )
    }
}
