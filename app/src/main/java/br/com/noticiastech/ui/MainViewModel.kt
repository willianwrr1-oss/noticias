package br.com.noticiastech.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.noticiastech.NewsApp
import br.com.noticiastech.data.ArticleWithSource
import br.com.noticiastech.data.LayoutStyle
import br.com.noticiastech.data.OpenMode
import br.com.noticiastech.data.Source
import br.com.noticiastech.data.ThemeMode
import br.com.noticiastech.work.RefreshWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Filter(val label: String) {
    ALL("Todas"),
    UNREAD("Não lidas"),
    FAVORITES("Favoritas")
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as NewsApp).repo

    private val _filter = MutableStateFlow(Filter.ALL)
    private val _sourceId = MutableStateFlow(0L)
    private val _query = MutableStateFlow("")
    private val _refreshing = MutableStateFlow(false)
    private val _adding = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    val filter: StateFlow<Filter> = _filter.asStateFlow()
    val sourceId: StateFlow<Long> = _sourceId.asStateFlow()
    val query: StateFlow<String> = _query.asStateFlow()
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    val adding: StateFlow<Boolean> = _adding.asStateFlow()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val sources: StateFlow<List<Source>> =
        repo.sources.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val articles: StateFlow<List<ArticleWithSource>> =
        combine(_sourceId, _filter, _query) { s, f, q -> Triple(s, f, q) }
            .flatMapLatest { (s, f, q) ->
                repo.articles(s, f == Filter.UNREAD, f == Filter.FAVORITES, q)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unread: StateFlow<Int> =
        repo.unreadCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val theme: StateFlow<ThemeMode> =
        repo.settings.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)
    val openMode: StateFlow<OpenMode> =
        repo.settings.openMode.stateIn(viewModelScope, SharingStarted.Eagerly, OpenMode.IN_APP)
    val browser: StateFlow<String> =
        repo.settings.browser.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val layout: StateFlow<LayoutStyle> =
        repo.settings.layout.stateIn(viewModelScope, SharingStarted.Eagerly, LayoutStyle.CARDS)
    val readerMode: StateFlow<Boolean> =
        repo.settings.readerMode.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val blockPopups: StateFlow<Boolean> =
        repo.settings.blockPopups.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val refreshHours: StateFlow<Int> =
        repo.settings.refreshHours.stateIn(viewModelScope, SharingStarted.Eagerly, 3)

    init {
        viewModelScope.launch {
            repo.seedIfNeeded()
            refresh()
        }
    }

    // ---------- Lista ----------

    fun setFilter(f: Filter) { _filter.value = f }
    fun setSource(id: Long) { _sourceId.value = id }
    fun setQuery(q: String) { _query.value = q }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            try {
                val r = repo.refreshAll()
                if (r.failed > 0) {
                    _messages.tryEmit(
                        if (r.failed == r.total) "Não foi possível atualizar. Verifique a conexão."
                        else "${r.failed} de ${r.total} fontes falharam (veja em Fontes)."
                    )
                }
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun setRead(url: String, read: Boolean) {
        viewModelScope.launch { repo.setRead(url, read) }
    }

    fun toggleFavorite(url: String, current: Boolean) {
        viewModelScope.launch { repo.setFavorite(url, !current) }
    }

    fun markAllRead() {
        viewModelScope.launch { repo.markAllRead(_sourceId.value) }
    }

    // ---------- Fontes ----------

    fun addSource(name: String, url: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _adding.value = true
            val result = try {
                repo.addSource(name, url)
            } finally {
                _adding.value = false
            }
            result.message?.let { _messages.tryEmit(it) }
            onDone(result.added)
        }
    }

    fun editSource(id: Long, name: String, url: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _adding.value = true
            val result = try {
                repo.editSource(id, name, url)
            } finally {
                _adding.value = false
            }
            result.message?.let { _messages.tryEmit(it) }
            onDone(result.added)
        }
    }

    fun setSourceEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repo.setSourceEnabled(id, enabled)
            if (!enabled && _sourceId.value == id) _sourceId.value = 0L
        }
    }

    fun deleteSource(id: Long) {
        viewModelScope.launch {
            repo.deleteSource(id)
            if (_sourceId.value == id) _sourceId.value = 0L
        }
    }

    // ---------- Configurações ----------

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repo.settings.setTheme(mode) }
    }

    fun setOpenMode(mode: OpenMode) {
        viewModelScope.launch { repo.settings.setOpenMode(mode) }
    }

    fun setLayout(style: LayoutStyle) {
        viewModelScope.launch { repo.settings.setLayout(style) }
    }

    fun setReaderMode(enabled: Boolean) {
        viewModelScope.launch { repo.settings.setReaderMode(enabled) }
    }

    fun setBlockPopups(enabled: Boolean) {
        viewModelScope.launch { repo.settings.setBlockPopups(enabled) }
    }

    fun setBrowser(pkg: String) {
        viewModelScope.launch { repo.settings.setBrowser(pkg) }
    }

    fun setRefreshHours(hours: Int) {
        viewModelScope.launch {
            repo.settings.setRefreshHours(hours)
            RefreshWorker.schedule(getApplication(), hours)
        }
    }
}
