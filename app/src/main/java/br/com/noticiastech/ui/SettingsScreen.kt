package br.com.noticiastech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.com.noticiastech.data.Category
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.noticiastech.BuildConfig
import br.com.noticiastech.data.LayoutStyle
import br.com.noticiastech.data.OpenMode
import br.com.noticiastech.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val theme by vm.theme.collectAsStateWithLifecycle()
    val openMode by vm.openMode.collectAsStateWithLifecycle()
    val browser by vm.browser.collectAsStateWithLifecycle()
    val hours by vm.refreshHours.collectAsStateWithLifecycle()
    val blockPopups by vm.blockPopups.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val readerMode by vm.readerMode.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()

    var showCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var editingCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryName by rememberSaveable { mutableStateOf("") }
    var categoryError by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    val browsers = remember { installedBrowsers(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            SectionTitle("Aparência")
            RadioRow(theme == ThemeMode.SYSTEM, "Seguir o sistema", "Acompanha o modo escuro do celular") {
                vm.setTheme(ThemeMode.SYSTEM)
            }
            RadioRow(theme == ThemeMode.LIGHT, "Claro") { vm.setTheme(ThemeMode.LIGHT) }
            RadioRow(theme == ThemeMode.DARK, "Noturno") { vm.setTheme(ThemeMode.DARK) }

            SectionTitle("Layout da lista")
            RadioRow(layout == LayoutStyle.CARDS, "Cartões", "Imagem grande, título e fonte em destaque") {
                vm.setLayout(LayoutStyle.CARDS)
            }
            RadioRow(layout == LayoutStyle.LIST, "Lista compacta", "Mais notícias por tela, imagem pequena ao lado") {
                vm.setLayout(LayoutStyle.LIST)
            }
            RadioRow(layout == LayoutStyle.MAGAZINE, "Revista", "Primeira notícia do dia em destaque, o resto em lista") {
                vm.setLayout(LayoutStyle.MAGAZINE)
            }

            SectionTitle("Abrir notícias")
            RadioRow(openMode == OpenMode.IN_APP, "Na tela do app", "Leitor integrado, sem sair do aplicativo") {
                vm.setOpenMode(OpenMode.IN_APP)
            }
            RadioRow(openMode == OpenMode.EXTERNAL, "No navegador", "Abre a matéria no navegador escolhido") {
                vm.setOpenMode(OpenMode.EXTERNAL)
            }

            SectionTitle("Leitor do app")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Modo leitura (sem anúncios)", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Mostra só o texto e as imagens da matéria. Se não for possível, abre a página normal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(16.dp))
                Switch(checked = readerMode, onCheckedChange = { vm.setReaderMode(it) })
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bloquear pop-ups e anúncios na página normal", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Impede janelas abertas sozinhas, redirecionamentos e anúncios conhecidos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(16.dp))
                Switch(checked = blockPopups, onCheckedChange = { vm.setBlockPopups(it) })
            }

            SectionTitle(
                if (openMode == OpenMode.EXTERNAL) "Navegador"
                else "Navegador (usado em \"Abrir no navegador\" dentro do leitor)"
            )
            RadioRow(browser.isBlank(), "Padrão do sistema") { vm.setBrowser("") }
            browsers.forEach { b ->
                RadioRow(browser == b.pkg, b.label) { vm.setBrowser(b.pkg) }
            }

            SectionTitle("Atualização automática")
            listOf(
                1 to "A cada hora",
                3 to "A cada 3 horas",
                6 to "A cada 6 horas",
                12 to "A cada 12 horas",
                0 to "Somente manual"
            ).forEach { (h, label) ->
                RadioRow(hours == h, label) { vm.setRefreshHours(h) }
            }

            SectionTitle("Categorias de fontes")
            if (categories.isEmpty()) {
                Text(
                    "Nenhuma categoria cadastrada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            categories.forEach { c ->
                val count = sources.count { it.categoryId == c.id }
                ListItem(
                    headlineContent = { Text(c.name) },
                    supportingContent = { Text(if (count == 1) "1 fonte" else "$count fontes") },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                editingCategoryId = c.id
                                categoryName = c.name
                                categoryError = null
                                showCategoryDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar ${c.name}")
                            }
                            IconButton(onClick = { categoryToDelete = c }) {
                                Icon(Icons.Default.Delete, contentDescription = "Excluir ${c.name}")
                            }
                        }
                    }
                )
            }
            TextButton(
                onClick = {
                    editingCategoryId = null
                    categoryName = ""
                    categoryError = null
                    showCategoryDialog = true
                },
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Adicionar categoria")
            }

            if (showCategoryDialog) {
                AlertDialog(
                    onDismissRequest = { showCategoryDialog = false },
                    title = { Text(if (editingCategoryId != null) "Editar categoria" else "Nova categoria") },
                    text = {
                        Column {
                            val err = categoryError
                            OutlinedTextField(
                                value = categoryName,
                                onValueChange = {
                                    categoryName = it
                                    categoryError = null
                                },
                                label = { Text("Nome da categoria") },
                                singleLine = true,
                                isError = err != null,
                                supportingText = if (err != null) {
                                    { Text(err) }
                                } else null
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val done: (String?) -> Unit = { error ->
                                if (error == null) showCategoryDialog = false else categoryError = error
                            }
                            val id = editingCategoryId
                            if (id != null) vm.renameCategory(id, categoryName, done)
                            else vm.addCategory(categoryName, done)
                        }) { Text("Salvar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCategoryDialog = false }) { Text("Cancelar") }
                    }
                )
            }

            categoryToDelete?.let { cat ->
                AlertDialog(
                    onDismissRequest = { categoryToDelete = null },
                    title = { Text("Excluir ${cat.name}?") },
                    text = { Text("As fontes dessa categoria continuam no app, mas ficam sem categoria.") },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.deleteCategory(cat.id)
                            categoryToDelete = null
                        }) { Text("Excluir") }
                    },
                    dismissButton = {
                        TextButton(onClick = { categoryToDelete = null }) { Text("Cancelar") }
                    }
                )
            }

            SectionTitle("Sobre o app")
            InfoRow("Aplicativo", "W Notícias")
            InfoRow("Proprietário", BuildConfig.OWNER_NAME)
            InfoRow("Contato", BuildConfig.OWNER_CONTACT)
            InfoRow("Versão atual", "${BuildConfig.VERSION_NAME} (compilação ${BuildConfig.VERSION_CODE})")
            InfoRow("Última revisão", BuildConfig.BUILD_DATE)

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp)
    )
}

@Composable
private fun RadioRow(
    selected: Boolean,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
