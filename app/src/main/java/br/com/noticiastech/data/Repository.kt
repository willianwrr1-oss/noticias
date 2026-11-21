package br.com.noticiastech.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RefreshResult(val ok: Int, val failed: Int, val total: Int)

data class AddResult(val added: Boolean, val message: String?)

object Defaults {
    /** Fontes iniciais da categoria "Tecnologia"; as demais entram em "Regional". */
    val techNames = setOf("TecMundo", "Olhar Digital", "Tecnoblog", "Canaltech")

    /**
     * Fontes iniciais. O endereço do feed é um palpite (padrão WordPress/FeedBurner);
     * se não funcionar, o app descobre o feed sozinho a partir do endereço do site.
     */
    /** Nome da categoria da seção Futebol; as notícias dela ficam fora da lista principal. */
    const val FOOTBALL = "Futebol"

    /** Fontes da seção Futebol. O app descobre o feed sozinho a partir do endereço do site. */
    val footballSources = listOf(
        Source(name = "Lance!", siteUrl = "https://www.lance.com.br/"),
        Source(name = "OneFootball", siteUrl = "https://onefootball.com/pt-br/home")
    )

    val sources = listOf(
        Source(name = "TecMundo", siteUrl = "https://www.estadao.com.br/tecmundo/"),
        Source(name = "Olhar Digital", siteUrl = "https://olhardigital.com.br/", feedUrl = "https://olhardigital.com.br/feed/"),
        Source(name = "Tecnoblog", siteUrl = "https://tecnoblog.net/", feedUrl = "https://tecnoblog.net/feed/"),
        Source(name = "Canaltech", siteUrl = "https://canaltech.com.br/", feedUrl = "https://feeds2.feedburner.com/canaltechbr"),
        Source(name = "Terra do Mandu", siteUrl = "https://terradomandu.com.br/", feedUrl = "https://terradomandu.com.br/feed/"),
        Source(name = "Tribuna das Águas", siteUrl = "https://www.tribunadasaguas.com.br/", feedUrl = "https://www.tribunadasaguas.com.br/feed/")
    )
}

class Repository(context: Context) {

    private val app = context.applicationContext
    private val db = AppDb.build(app)
    val settings = SettingsStore(app)

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val seedMutex = Mutex()

    val sources: Flow<List<Source>> = db.sources().observeAll()
    val categories: Flow<List<Category>> = db.categories().observeAll()
    val unreadCount: Flow<Int> = db.articles().observeUnread()

    /** Notícias da seção Futebol (categoria "Futebol"). */
    fun footballNews(categoryId: Long): Flow<List<ArticleWithSource>> =
        db.articles().observe(0L, categoryId, false, false, "")

    /** [categoryId]: 0 = todas, -1 = fontes sem categoria, outro valor = categoria específica. */
    fun articles(
        sourceId: Long,
        categoryId: Long,
        onlyUnread: Boolean,
        onlyFav: Boolean,
        query: String
    ): Flow<List<ArticleWithSource>> =
        db.articles().observe(sourceId, categoryId, onlyUnread, onlyFav, query.trim())

    // ---------- Ações do usuário ----------

    suspend fun setRead(url: String, read: Boolean) = db.articles().setRead(url, read)
    suspend fun setFavorite(url: String, fav: Boolean) = db.articles().setFavorite(url, fav)
    suspend fun markAllRead(sourceId: Long) = db.articles().markAllRead(sourceId)

    suspend fun setSourceEnabled(id: Long, enabled: Boolean) = db.sources().setEnabled(id, enabled)

    suspend fun deleteSource(id: Long) {
        db.articles().deleteBySource(id)
        db.sources().delete(id)
    }

    suspend fun seedIfNeeded() = seedMutex.withLock {
        if (!settings.isSeeded()) {
            val techId = db.categories().insert(Category(name = "Tecnologia"))
            val regionalId = db.categories().insert(Category(name = "Regional"))
            Defaults.sources.forEach {
                val category = if (it.name in Defaults.techNames) techId else regionalId
                db.sources().insert(it.copy(categoryId = category))
            }
            settings.setSeeded()
        }
        if (!settings.isFootballSeeded()) {
            val existing = db.categories().all().firstOrNull { it.name.equals(Defaults.FOOTBALL, ignoreCase = true) }
            val footballId = existing?.id ?: db.categories().insert(Category(name = Defaults.FOOTBALL))
            val known = db.sources().all()
            Defaults.footballSources.forEach { src ->
                if (known.none { sameUrl(it.siteUrl, src.siteUrl) }) {
                    db.sources().insert(src.copy(categoryId = footballId))
                }
            }
            settings.setFootballSeeded()
        }
    }

    // ---------- Categorias ----------

    /** Retorna a mensagem de erro, ou null se deu certo. */
    suspend fun addCategory(nameIn: String): String? {
        val name = nameIn.trim()
        if (name.isEmpty()) return "Informe o nome da categoria."
        if (db.categories().all().any { it.name.equals(name, ignoreCase = true) }) {
            return "Já existe uma categoria com esse nome."
        }
        db.categories().insert(Category(name = name))
        return null
    }

    suspend fun renameCategory(id: Long, nameIn: String): String? {
        val name = nameIn.trim()
        if (name.isEmpty()) return "Informe o nome da categoria."
        if (db.categories().all().any { it.id != id && it.name.equals(name, ignoreCase = true) }) {
            return "Já existe uma categoria com esse nome."
        }
        db.categories().rename(id, name)
        return null
    }

    /** As fontes da categoria apagada ficam "sem categoria". */
    suspend fun deleteCategory(id: Long) {
        db.sources().clearCategory(id)
        db.categories().delete(id)
    }

    suspend fun addSource(nameIn: String, urlIn: String, categoryId: Long?): AddResult {
        seedIfNeeded()
        var url = urlIn.trim()
        if (url.isEmpty()) return AddResult(false, "Informe o endereço do site.")
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
        val parsed = url.toHttpUrlOrNull() ?: return AddResult(false, "Endereço inválido.")
        val name = nameIn.trim().ifEmpty { parsed.host.removePrefix("www.") }

        val existing = db.sources().all()
        if (existing.any { sameUrl(it.siteUrl, url) || sameUrl(it.feedUrl, url) }) {
            return AddResult(false, "Essa fonte já está cadastrada.")
        }

        val id = db.sources().insert(Source(name = name, siteUrl = url, categoryId = categoryId))
        val src = db.sources().byId(id) ?: return AddResult(false, "Erro ao salvar a fonte.")
        refreshSource(src)
        val after = db.sources().byId(id)
        return if (after?.lastError != null) {
            AddResult(true, "Fonte adicionada, mas não consegui ler as notícias: ${after.lastError}")
        } else {
            AddResult(true, "Fonte adicionada: $name")
        }
    }

    suspend fun editSource(id: Long, nameIn: String, urlIn: String, categoryId: Long?): AddResult {
        val current = db.sources().byId(id) ?: return AddResult(false, "Fonte não encontrada.")
        var url = urlIn.trim()
        if (url.isEmpty()) return AddResult(false, "Informe o endereço do site.")
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
        val parsed = url.toHttpUrlOrNull() ?: return AddResult(false, "Endereço inválido.")
        val name = nameIn.trim().ifEmpty { parsed.host.removePrefix("www.") }

        val urlChanged = !sameUrl(current.siteUrl, url)
        if (urlChanged && db.sources().all().any {
                it.id != id && (sameUrl(it.siteUrl, url) || sameUrl(it.feedUrl, url))
            }
        ) {
            return AddResult(false, "Já existe outra fonte com esse endereço.")
        }

        // Endereço novo: esquece o feed antigo para o app descobrir o correto
        db.sources().update(
            current.copy(
                name = name,
                categoryId = categoryId,
                siteUrl = if (urlChanged) url else current.siteUrl,
                feedUrl = if (urlChanged) null else current.feedUrl
            )
        )
        if (!urlChanged) return AddResult(true, "Fonte atualizada.")

        db.articles().deleteBySource(id)
        refreshSource(db.sources().byId(id)!!)
        val after = db.sources().byId(id)
        return if (after?.lastError != null) {
            AddResult(true, "Fonte salva, mas não consegui ler as notícias: ${after.lastError}")
        } else {
            AddResult(true, "Fonte atualizada.")
        }
    }

    private fun sameUrl(a: String?, b: String?): Boolean {
        if (a == null || b == null) return false
        return a.trim().trimEnd('/').equals(b.trim().trimEnd('/'), ignoreCase = true)
    }

    // ---------- Atualização ----------

    suspend fun refreshAll(): RefreshResult = coroutineScope {
        seedIfNeeded()
        val list = db.sources().enabled()
        val gate = Semaphore(3)
        val results = list.map { s -> async { gate.withPermit { refreshSource(s) } } }.awaitAll()
        db.articles().deleteOlderThan(System.currentTimeMillis() - RETENTION_MS)
        RefreshResult(ok = results.count { it >= 0 }, failed = results.count { it < 0 }, total = list.size)
    }

    /** Retorna a quantidade de itens lidos ou -1 em caso de erro. */
    suspend fun refreshSource(src: Source): Int = withContext(Dispatchers.IO) {
        try {
            val (feed, items) = loadFeed(src)
            val now = System.currentTimeMillis()
            val oldest = now - RETENTION_MS
            val articles = items
                .filter { it.link.isNotBlank() && it.title.isNotBlank() }
                .map {
                    Article(
                        url = it.link.trim(),
                        sourceId = src.id,
                        title = it.title,
                        summary = it.summary,
                        imageUrl = it.imageUrl,
                        publishedAt = minOf(it.published, now),
                        category = it.category
                    )
                }
                .filter { it.publishedAt >= oldest }
            db.articles().insertAll(articles)
            db.sources().setSync(src.id, feed, now, null)
            articles.size
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message?.take(120) ?: e::class.java.simpleName
            db.sources().setSync(src.id, src.feedUrl, System.currentTimeMillis(), msg)
            -1
        }
    }

    // ---------- Rede e descoberta de feed ----------

    private fun get(url: String, accept: String = ACCEPT_FEED): ByteArray {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", accept)
            .build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            return r.body?.bytes() ?: throw IOException("resposta vazia")
        }
    }

    private fun tryFeed(url: String): List<FeedParser.Item>? =
        try {
            FeedParser.parse(ByteArrayInputStream(get(url))).takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            null
        }

    private fun loadFeed(src: Source): Pair<String, List<FeedParser.Item>> {
        // 1) feed já conhecido; 2) o próprio endereço informado (pode ser um feed)
        for (candidate in listOfNotNull(src.feedUrl, src.siteUrl).distinct()) {
            tryFeed(candidate)?.let { return candidate to it }
        }
        // 3) descoberta automática
        for (candidate in discoverCandidates(src.siteUrl)) {
            tryFeed(candidate)?.let { return candidate to it }
        }
        throw IOException("nenhum feed RSS encontrado nesse endereço")
    }

    private fun discoverCandidates(site: String): List<String> {
        val out = LinkedHashSet<String>()
        val base = site.toHttpUrlOrNull()

        // Tags <link rel="alternate" type="application/rss+xml"> da página
        try {
            val html = String(get(site, "text/html,*/*;q=0.5"), Charsets.UTF_8)
            val typeRe = Regex("type\\s*=\\s*[\"']application/(rss|atom)\\+xml[\"']", RegexOption.IGNORE_CASE)
            val hrefRe = Regex("href\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            for (m in Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html)) {
                val tag = m.value
                if (!typeRe.containsMatchIn(tag)) continue
                val href = hrefRe.find(tag)?.groupValues?.get(1)?.replace("&amp;", "&") ?: continue
                val abs = base?.resolve(href)?.toString() ?: continue
                if (!abs.contains("comments", ignoreCase = true)) out.add(abs)
            }
        } catch (e: Exception) {
            // segue para os palpites
        }

        if (base != null) {
            val root = "${base.scheme}://${base.host}"
            val path = base.encodedPath.trimEnd('/')
            val suffixes = listOf("/feed/", "/rss/", "/feed", "/rss", "/rss.xml", "/feed.xml", "/atom.xml")
            suffixes.forEach { out.add(root + path + it) }
            if (path.isNotEmpty()) suffixes.forEach { out.add(root + it) }

            // Último recurso: busca do Google Notícias restrita ao site (devolve RSS)
            val q = URLEncoder.encode("site:" + base.host.removePrefix("www.") + path, "UTF-8")
            out.add("https://news.google.com/rss/search?q=$q&hl=pt-BR&gl=BR&ceid=BR:pt-419")
        }
        return out.toList()
    }

    companion object {
        private const val RETENTION_MS = 30L * 24 * 60 * 60 * 1000
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36 NoticiasTech/1.0"
        private const val ACCEPT_FEED =
            "application/rss+xml, application/atom+xml, application/xml;q=0.9, text/xml;q=0.9, */*;q=0.5"
    }
}
