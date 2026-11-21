package br.com.noticiastech.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class OpenMode { IN_APP, EXTERNAL }

/** Visual do cabeçalho da tela inicial: A compacto, B que encolhe ao rolar, C revista, ou o clássico. */
enum class HeaderStyle { A, B, C, CLASSIC }

/** Visual do menu de configurações: A cartões, B seletores, C menu com subtelas, ou o clássico. */
enum class SettingsLook { A, B, C, CLASSIC }

/** Estilo visual da lista de notícias. */
enum class LayoutStyle { CARDS, LIST, MAGAZINE }

class SettingsStore(private val ctx: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val openMode = stringPreferencesKey("open_mode")
        val browser = stringPreferencesKey("browser")
        val hours = intPreferencesKey("refresh_hours")
        val seeded = booleanPreferencesKey("seeded")
        val footballSeeded = booleanPreferencesKey("football_seeded")
        val footballLinks = stringPreferencesKey("football_links")
        val blockPopups = booleanPreferencesKey("block_popups")
        val layout = stringPreferencesKey("layout")
        val readerMode = booleanPreferencesKey("reader_mode")
        val headerStyle = stringPreferencesKey("header_style")
        val settingsStyle = stringPreferencesKey("settings_style")
    }

    val headerStyle: Flow<HeaderStyle> = ctx.dataStore.data.map { prefs ->
        runCatching { HeaderStyle.valueOf(prefs[Keys.headerStyle] ?: "C") }.getOrDefault(HeaderStyle.C)
    }

    suspend fun setHeaderStyle(v: HeaderStyle) = ctx.dataStore.edit { it[Keys.headerStyle] = v.name }

    val settingsStyle: Flow<SettingsLook> = ctx.dataStore.data.map { prefs ->
        runCatching { SettingsLook.valueOf(prefs[Keys.settingsStyle] ?: "A") }.getOrDefault(SettingsLook.A)
    }

    suspend fun setSettingsStyle(v: SettingsLook) = ctx.dataStore.edit { it[Keys.settingsStyle] = v.name }

    /** Abrir as matérias no modo leitura (só texto e imagens, sem anúncios). Ligado por padrão. */
    val readerMode: Flow<Boolean> = ctx.dataStore.data.map { it[Keys.readerMode] ?: true }

    suspend fun setReaderMode(v: Boolean) = ctx.dataStore.edit { it[Keys.readerMode] = v }

    val layout: Flow<LayoutStyle> = ctx.dataStore.data.map { prefs ->
        runCatching { LayoutStyle.valueOf(prefs[Keys.layout] ?: "CARDS") }.getOrDefault(LayoutStyle.CARDS)
    }

    suspend fun setLayout(v: LayoutStyle) = ctx.dataStore.edit { it[Keys.layout] = v.name }

    /** Bloqueio de pop-ups, redirecionamentos e anúncios no leitor do app (ligado por padrão). */
    val blockPopups: Flow<Boolean> = ctx.dataStore.data.map { it[Keys.blockPopups] ?: true }

    suspend fun setBlockPopups(v: Boolean) = ctx.dataStore.edit { it[Keys.blockPopups] = v }

    val theme: Flow<ThemeMode> = ctx.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.theme] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM)
    }

    val openMode: Flow<OpenMode> = ctx.dataStore.data.map { prefs ->
        runCatching { OpenMode.valueOf(prefs[Keys.openMode] ?: "IN_APP") }.getOrDefault(OpenMode.IN_APP)
    }

    /** Nome do pacote do navegador escolhido; vazio = navegador padrão do sistema. */
    val browser: Flow<String> = ctx.dataStore.data.map { it[Keys.browser] ?: "" }

    /** Intervalo da atualização automática em horas; 0 = somente manual. */
    val refreshHours: Flow<Int> = ctx.dataStore.data.map { it[Keys.hours] ?: 3 }

    suspend fun setTheme(v: ThemeMode) = ctx.dataStore.edit { it[Keys.theme] = v.name }
    suspend fun setOpenMode(v: OpenMode) = ctx.dataStore.edit { it[Keys.openMode] = v.name }
    suspend fun setBrowser(pkg: String) = ctx.dataStore.edit { it[Keys.browser] = pkg }
    suspend fun setRefreshHours(h: Int) = ctx.dataStore.edit { it[Keys.hours] = h }

    suspend fun isSeeded(): Boolean = ctx.dataStore.data.first()[Keys.seeded] ?: false
    suspend fun setSeeded() = ctx.dataStore.edit { it[Keys.seeded] = true }

    /**
     * Endereços que o usuário trocou nas páginas da seção Futebol. Cada linha é
     * "PÁGINA:ÍNDICE=endereço" (ex.: LIVE:0=https://...); quem não está aqui usa o padrão.
     */
    val footballLinks: Flow<Map<String, String>> =
        ctx.dataStore.data.map { parseLinks(it[Keys.footballLinks] ?: "") }

    /** [url] nulo ou vazio volta ao endereço padrão daquele link. */
    suspend fun setFootballLink(key: String, url: String?) {
        ctx.dataStore.edit { prefs ->
            val map = parseLinks(prefs[Keys.footballLinks] ?: "").toMutableMap()
            if (url.isNullOrBlank()) map.remove(key) else map[key] = url.trim()
            prefs[Keys.footballLinks] = map.entries.joinToString("\n") { "${it.key}=${it.value}" }
        }
    }

    private fun parseLinks(raw: String): Map<String, String> =
        raw.lineSequence()
            .mapNotNull { line ->
                val i = line.indexOf('=')
                if (i <= 0) null else line.substring(0, i) to line.substring(i + 1)
            }
            .toMap()

    /** A categoria e as fontes de futebol entram uma única vez, também em instalações antigas. */
    suspend fun isFootballSeeded(): Boolean = ctx.dataStore.data.first()[Keys.footballSeeded] ?: false
    suspend fun setFootballSeeded() = ctx.dataStore.edit { it[Keys.footballSeeded] = true }
}
