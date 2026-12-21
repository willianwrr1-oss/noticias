package br.com.noticiastech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.BorderStroke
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
import br.com.noticiastech.data.HeaderStyle
import br.com.noticiastech.data.SettingsLook
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.draw.clip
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
    var page by rememberSaveable { mutableStateOf("") }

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

    var showUpdate by rememberSaveable { mutableStateOf(false) }
    var showCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var editingCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryName by rememberSaveable { mutableStateOf("") }
    var categoryError by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    val browsers = remember { installedBrowsers(context) }
    val look = settingsStyle
    val subPage = if (look == SettingsLook.C) page else ""
    BackHandler(enabled = subPage.isNotEmpty()) { page = "" }
    val pageTitles = mapOf(
        "appearance" to "Aparência", "reading" to "Leitura", "sources" to "Fontes e categorias",
        "update" to "Atualização", "visual" to "Visual do app", "about" to "Sobre o aplicativo"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(pageTitles[subPage] ?: "Configurações") },
                navigationIcon = {
                    IconButton(onClick = { if (subPage.isNotEmpty()) page = "" else onBack() }) {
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
            if (look == SettingsLook.CLASSIC) {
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
            headerOptions.forEach { o ->
                RadioRow(headerStyle == o.value, o.label, o.sub) { vm.setHeaderStyle(o.value) }
            }
            Text(
                "Menu de configurações",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            lookOptions.forEach { o ->
                RadioRow(settingsStyle == o.value, o.label, o.sub) { vm.setSettingsStyle(o.value) }
            }
            } else if (look == SettingsLook.C && subPage == "") {
                GroupCard {
                    CardRow(Icons.Default.Star, "Aparência", "Tema e layout da lista", divider = false) { page = "appearance" }
                    CardRow(Icons.Default.Home, "Leitura", "Abrir notícias, modo leitura, pop-ups") { page = "reading" }
                    CardRow(Icons.Default.Settings, "Fontes e categorias", "Categorias das fontes") { page = "sources" }
                    CardRow(Icons.Default.Refresh, "Atualização", "Atualização automática") { page = "update" }
                    CardRow(Icons.Default.Menu, "Visual do app", "Cabeçalho e menu de configurações") { page = "visual" }
                    CardRow(Icons.Default.Info, "Sobre o app", "Versão ${BuildConfig.VERSION_NAME}") { page = "about" }
                    CardRow(Icons.Default.Refresh, "Atualizar o app", "Procurar versão nova no GitHub") { showUpdate = true }
                }
            } else if (subPage != "sources" && subPage != "about") {
                SettingsSections(
                    vm = vm, theme = theme, layout = layout, openMode = openMode, browser = browser,
                    browsers = browsers, hours = hours, readerMode = readerMode, blockPopups = blockPopups,
                    headerStyle = headerStyle, settingsStyle = settingsStyle, only = subPage
                )
            }

            if (look != SettingsLook.C || subPage == "sources") {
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

            }

            if (look != SettingsLook.C || subPage == "about") {
                UpdateCard { showUpdate = true }
                AboutCard()
            }
            if (showUpdate) UpdateDialog { showUpdate = false }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AboutCard() {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Sobre o aplicativo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            AboutRow("Aplicativo", "W Notícias", divider = false)
            AboutRow("Versão atual", BuildConfig.VERSION_NAME)
            AboutRow("Última atualização", BuildConfig.BUILD_DATE)
            AboutRow("Compatível com", "Android 13 ou superior")
            AboutRow("Desenvolvedor", BuildConfig.OWNER_NAME)
            AboutRow("Contato", BuildConfig.OWNER_CONTACT)
            Spacer(Modifier.height(12.dp))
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
            Spacer(Modifier.height(20.dp))
            Text("Novidades desta versão", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            listOf(
                "Nova seção Futebol: notícias, resultados ao vivo, classificação e jogos de hoje",
                "Atualização em segundo plano: baixa o APK dentro do app, com barra de progresso, e abre o instalador",
                "Exportar e importar as fontes cadastradas",
                "Cabeçalho e menu de configurações com visuais à escolha: A, B, C ou clássico",
                "Categorias de fontes, com filtros na tela inicial",
                "Modo leitura sem anúncios e bloqueio de pop-ups",
                "A lista mantém a posição ao voltar de uma matéria"
            ).forEach { item ->
                Row(modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                    Text("•", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(10.dp))
                    Text(item, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Proteção de dados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "O aplicativo não coleta nem envia dados pessoais. A internet é usada apenas para buscar " +
                    "as notícias dos sites cadastrados e abrir as matérias. Fontes, categorias, favoritos e " +
                    "preferências ficam somente neste aparelho.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String, divider: Boolean = true) {
    if (divider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.3f)
        )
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


private data class Opt<T>(val value: T, val label: String, val sub: String? = null, val short: String? = null)

private val headerOptions = listOf(
    Opt(HeaderStyle.A, "Opção A · Compacto", "Uma linha de filtros; as fontes abrem num painel"),
    Opt(HeaderStyle.B, "Opção B · Título que encolhe", "Título grande que diminui ao rolar a lista"),
    Opt(HeaderStyle.C, "Opção C · Revista", "Data, fontes em bolinhas e categorias em abas"),
    Opt(HeaderStyle.CLASSIC, "Clássico", "Três linhas de filtros com chips")
)

private val lookOptions = listOf(
    Opt(SettingsLook.A, "Opção A · Cartões agrupados", "Seções em cartões, com ícones"),
    Opt(SettingsLook.B, "Opção B · Seletores", "Botões lado a lado e miniaturas de layout"),
    Opt(SettingsLook.C, "Opção C · Menu com subtelas", "Lista de seções; cada uma abre sua tela"),
    Opt(SettingsLook.CLASSIC, "Clássico", "Lista longa com botões de seleção")
)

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SegRow(options: List<Opt<T>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        options.forEachIndexed { i, o ->
            SegmentedButton(
                selected = selected == o.value,
                onClick = { onSelect(o.value) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                label = { Text(o.short ?: o.label, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun LayoutThumbs(selected: LayoutStyle, onSelect: (LayoutStyle) -> Unit) {
    val bar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            LayoutStyle.CARDS to "Cartões",
            LayoutStyle.LIST to "Compacta",
            LayoutStyle.MAGAZINE to "Revista"
        ).forEach { (st, label) ->
            val sel = selected == st
            val shape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .border(if (sel) 2.dp else 1.dp, if (sel) primary else outline, shape)
                    .clickable { onSelect(st) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val heights = when (st) {
                        LayoutStyle.CARDS -> listOf(30, 6)
                        LayoutStyle.LIST -> listOf(12, 12, 12)
                        LayoutStyle.MAGAZINE -> listOf(22, 8, 8)
                    }
                    heights.forEach { h ->
                        Box(Modifier.fillMaxWidth().height(h.dp).background(bar, RoundedCornerShape(2.dp)))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sel) primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Seções das configurações em cartões (A), seletores (B) ou subtelas (C, via [only]). */
@Composable
private fun SettingsSections(
    vm: MainViewModel,
    theme: ThemeMode,
    layout: LayoutStyle,
    openMode: OpenMode,
    browser: String,
    browsers: List<BrowserInfo>,
    hours: Int,
    readerMode: Boolean,
    blockPopups: Boolean,
    headerStyle: HeaderStyle,
    settingsStyle: SettingsLook,
    only: String
) {
    var dialog by rememberSaveable { mutableStateOf("") }
    val close = { dialog = "" }
    val seg = settingsStyle == SettingsLook.B && only == ""
    val all = only == ""

    val themeOpts = listOf(
        Opt(ThemeMode.SYSTEM, "Seguir o sistema", "Acompanha o modo escuro do celular", "Sistema"),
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
    val browserLabel = browserOpts.firstOrNull { it.value == browser }?.label ?: "Padrão do sistema"

    if (seg) {
        SectionTitle("Tema")
        SegRow(themeOpts, theme) { vm.setTheme(it) }
        SectionTitle("Layout da lista")
        LayoutThumbs(layout) { vm.setLayout(it) }
        SectionTitle("Abrir notícias")
        SegRow(openOpts.map { it.copy(short = if (it.value == OpenMode.IN_APP) "Na tela do app" else "No navegador") }, openMode) { vm.setOpenMode(it) }
        Spacer(Modifier.height(8.dp))
        GroupCard {
            CardRow(
                Icons.Default.Edit, "Modo leitura", "Só texto e imagens, sem anúncios", divider = false,
                trailing = { Switch(checked = readerMode, onCheckedChange = { vm.setReaderMode(it) }) }
            ) { vm.setReaderMode(!readerMode) }
            CardRow(
                Icons.Default.Lock, "Bloquear pop-ups e anúncios", "Também na página normal",
                trailing = { Switch(checked = blockPopups, onCheckedChange = { vm.setBlockPopups(it) }) }
            ) { vm.setBlockPopups(!blockPopups) }
            CardRow(Icons.Default.Share, "Navegador", browserLabel) { dialog = "browser" }
        }
    } else {
        if (all || only == "appearance") {
            SectionTitle("Aparência")
            GroupCard {
                CardRow(Icons.Default.Star, "Tema", themeOpts.first { it.value == theme }.label, divider = false) { dialog = "theme" }
                CardRow(Icons.Default.Menu, "Layout da lista", layoutOpts.first { it.value == layout }.label) { dialog = "layout" }
            }
        }
        if (all || only == "reading") {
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
                CardRow(Icons.Default.Share, "Navegador", browserLabel) { dialog = "browser" }
            }
        }
    }

    if (all || only == "update") {
        SectionTitle("Atualização")
        GroupCard {
            CardRow(
                Icons.Default.Refresh, "Atualização automática",
                hoursOpts.firstOrNull { it.value == hours }?.label ?: "A cada $hours horas",
                divider = false
            ) { dialog = "hours" }
        }
    }

    if (all || only == "visual") {
        SectionTitle("Visual do app")
        GroupCard {
            CardRow(Icons.Default.Info, "Cabeçalho da tela inicial", headerOptions.first { it.value == headerStyle }.label, divider = false) { dialog = "header" }
            CardRow(Icons.Default.Menu, "Menu de configurações", lookOptions.first { it.value == settingsStyle }.label) { dialog = "look" }
        }
    }

    when (dialog) {
        "theme" -> ChoiceDialog("Tema", themeOpts, theme, { vm.setTheme(it) }, close)
        "layout" -> ChoiceDialog("Layout da lista", layoutOpts, layout, { vm.setLayout(it) }, close)
        "open" -> ChoiceDialog("Abrir notícias", openOpts, openMode, { vm.setOpenMode(it) }, close)
        "browser" -> ChoiceDialog("Navegador", browserOpts, browser, { vm.setBrowser(it) }, close)
        "hours" -> ChoiceDialog("Atualização automática", hoursOpts, hours, { vm.setRefreshHours(it) }, close)
        "header" -> ChoiceDialog("Cabeçalho da tela inicial", headerOptions, headerStyle, { vm.setHeaderStyle(it) }, close)
        "look" -> ChoiceDialog("Menu de configurações", lookOptions, settingsStyle, { vm.setSettingsStyle(it) }, close)
    }
}
