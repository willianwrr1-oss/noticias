package br.com.noticiastech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.noticiastech.data.VisualStyle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.font.FontWeight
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
    val headerStyle by vm.headerStyle.collectAsStateWithLifecycle()
    val settingsStyle by vm.settingsStyle.collectAsStateWithLifecycle()

    var showAbout by rememberSaveable { mutableStateOf(false) }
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
            if (settingsStyle == VisualStyle.NEW) {
                NewSettingsSections(
                    vm = vm,
                    theme = theme,
                    layout = layout,
                    openMode = openMode,
                    browser = browser,
                    browsers = browsers,
                    hours = hours,
                    readerMode = readerMode,
                    blockPopups = blockPopups,
                    headerStyle = headerStyle,
                    settingsStyle = settingsStyle
                )
            } else {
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


            SectionTitle("Visual do app")
            Text(
                "Cabeçalho da tela inicial",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            RadioRow(headerStyle == VisualStyle.NEW, "Revista (novo)", "Data, fontes em bolinhas e categorias em abas") {
                vm.setHeaderStyle(VisualStyle.NEW)
            }
            RadioRow(headerStyle == VisualStyle.CLASSIC, "Clássico", "Linhas de filtros com chips") {
                vm.setHeaderStyle(VisualStyle.CLASSIC)
            }
            Text(
                "Menu de configurações",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            RadioRow(settingsStyle == VisualStyle.NEW, "Cartões agrupados (novo)", "Seções em cartões, com ícones") {
                vm.setSettingsStyle(VisualStyle.NEW)
            }
            RadioRow(settingsStyle == VisualStyle.CLASSIC, "Lista clássica", "Opções em lista, com botões de seleção") {
                vm.setSettingsStyle(VisualStyle.CLASSIC)
            }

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
            ListItem(
                headlineContent = { Text("W Notícias") },
                supportingContent = { Text("Versão ${BuildConfig.VERSION_NAME} · atualizado em ${BuildConfig.BUILD_DATE}") },
                modifier = Modifier.clickable { showAbout = true }
            )
            if (showAbout) AboutDialog(onDismiss = { showAbout = false })

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sobre") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "W Notícias",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Agregador de notícias de tecnologia e de sites regionais, com leitor " +
                        "integrado, bloqueio de pop-ups e anúncios, categorias e fontes personalizáveis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                AboutRow("Versão", BuildConfig.VERSION_NAME)
                AboutRow("Última atualização", BuildConfig.BUILD_DATE)
                AboutRow("Compatibilidade", "Android 13 ou superior")
                HorizontalDivider()
                AboutRow("Desenvolvido por", BuildConfig.OWNER_NAME)
                AboutRow("Contato", BuildConfig.OWNER_CONTACT)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${BuildConfig.OWNER_CONTACT}")
                            putExtra(Intent.EXTRA_SUBJECT, "W Notícias ${BuildConfig.VERSION_NAME}")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "Nenhum app de e-mail encontrado", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Enviar e-mail") }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    "Proteção de dados",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "O aplicativo não coleta nem envia dados pessoais. A internet é usada apenas " +
                        "para buscar as notícias dos sites cadastrados e abrir as matérias. Fontes, " +
                        "categorias, favoritos e preferências ficam somente neste aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.2f))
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


private data class Opt<T>(val value: T, val label: String, val sub: String? = null)

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Opt<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { o ->
                    RadioRow(selected == o.value, o.label, o.sub) {
                        onSelect(o.value)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column { content() }
    }
}

@Composable
private fun CardRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    divider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    if (divider) HorizontalDivider(modifier = Modifier.padding(start = 68.dp), thickness = 0.5.dp)
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
        },
        headlineContent = { Text(title) },
        supportingContent = if (subtitle != null) ({ Text(subtitle) }) else null,
        trailingContent = trailing,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun NewSettingsSections(
    vm: MainViewModel,
    theme: ThemeMode,
    layout: LayoutStyle,
    openMode: OpenMode,
    browser: String,
    browsers: List<BrowserInfo>,
    hours: Int,
    readerMode: Boolean,
    blockPopups: Boolean,
    headerStyle: VisualStyle,
    settingsStyle: VisualStyle
) {
    var dialog by rememberSaveable { mutableStateOf("") }
    val close = { dialog = "" }

    val themeOpts = listOf(
        Opt(ThemeMode.SYSTEM, "Seguir o sistema", "Acompanha o modo escuro do celular"),
        Opt(ThemeMode.LIGHT, "Claro"),
        Opt(ThemeMode.DARK, "Noturno")
    )
    val layoutOpts = listOf(
        Opt(LayoutStyle.CARDS, "Cartões", "Imagem grande, título e fonte em destaque"),
        Opt(LayoutStyle.LIST, "Lista compacta", "Mais notícias por tela, imagem pequena ao lado"),
        Opt(LayoutStyle.MAGAZINE, "Revista", "Primeira notícia do dia em destaque, o resto em lista")
    )
    val openOpts = listOf(
        Opt(OpenMode.IN_APP, "Na tela do app", "Leitor integrado, sem sair do aplicativo"),
        Opt(OpenMode.EXTERNAL, "No navegador", "Abre a matéria no navegador escolhido")
    )
    val browserOpts = listOf(Opt("", "Padrão do sistema")) + browsers.map { Opt(it.pkg, it.label) }
    val hoursOpts = listOf(
        Opt(1, "A cada hora"), Opt(3, "A cada 3 horas"), Opt(6, "A cada 6 horas"),
        Opt(12, "A cada 12 horas"), Opt(0, "Somente manual")
    )
    val headerOpts = listOf(
        Opt(VisualStyle.NEW, "Revista (novo)", "Data, fontes em bolinhas e categorias em abas"),
        Opt(VisualStyle.CLASSIC, "Clássico", "Linhas de filtros com chips")
    )
    val settingsOpts = listOf(
        Opt(VisualStyle.NEW, "Cartões agrupados (novo)", "Seções em cartões, com ícones"),
        Opt(VisualStyle.CLASSIC, "Lista clássica", "Opções em lista, com botões de seleção")
    )

    SectionTitle("Aparência")
    GroupCard {
        CardRow(Icons.Default.Star, "Tema", themeOpts.first { it.value == theme }.label, divider = false) { dialog = "theme" }
        CardRow(Icons.Default.Menu, "Layout da lista", layoutOpts.first { it.value == layout }.label) { dialog = "layout" }
    }

    SectionTitle("Leitura")
    GroupCard {
        CardRow(Icons.Default.Home, "Abrir notícias", openOpts.first { it.value == openMode }.label, divider = false) { dialog = "open" }
        CardRow(
            Icons.Default.Edit, "Modo leitura", "Só texto e imagens, sem anúncios",
            trailing = { Switch(checked = readerMode, onCheckedChange = { vm.setReaderMode(it) }) }
        ) { vm.setReaderMode(!readerMode) }
        CardRow(
            Icons.Default.Lock, "Bloquear pop-ups e anúncios", "Também na página normal",
            trailing = { Switch(checked = blockPopups, onCheckedChange = { vm.setBlockPopups(it) }) }
        ) { vm.setBlockPopups(!blockPopups) }
        CardRow(
            Icons.Default.Share, "Navegador",
            browserOpts.firstOrNull { it.value == browser }?.label ?: "Padrão do sistema"
        ) { dialog = "browser" }
    }

    SectionTitle("Atualização")
    GroupCard {
        CardRow(
            Icons.Default.Refresh, "Atualização automática",
            hoursOpts.firstOrNull { it.value == hours }?.label ?: "A cada $hours horas",
            divider = false
        ) { dialog = "hours" }
    }

    SectionTitle("Visual do app")
    GroupCard {
        CardRow(Icons.Default.Info, "Cabeçalho da tela inicial", headerOpts.first { it.value == headerStyle }.label, divider = false) { dialog = "header" }
        CardRow(Icons.Default.Menu, "Menu de configurações", settingsOpts.first { it.value == settingsStyle }.label) { dialog = "settings" }
    }

    when (dialog) {
        "theme" -> ChoiceDialog("Tema", themeOpts, theme, { vm.setTheme(it) }, close)
        "layout" -> ChoiceDialog("Layout da lista", layoutOpts, layout, { vm.setLayout(it) }, close)
        "open" -> ChoiceDialog("Abrir notícias", openOpts, openMode, { vm.setOpenMode(it) }, close)
        "browser" -> ChoiceDialog("Navegador", browserOpts, browser, { vm.setBrowser(it) }, close)
        "hours" -> ChoiceDialog("Atualização automática", hoursOpts, hours, { vm.setRefreshHours(it) }, close)
        "header" -> ChoiceDialog("Cabeçalho da tela inicial", headerOpts, headerStyle, { vm.setHeaderStyle(it) }, close)
        "settings" -> ChoiceDialog("Menu de configurações", settingsOpts, settingsStyle, { vm.setSettingsStyle(it) }, close)
    }
}
