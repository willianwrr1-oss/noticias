package br.com.noticiastech.reader

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface Block {
    data class Heading(val text: String) : Block
    data class Paragraph(val text: String) : Block
    data class Quote(val text: String) : Block
    data class Bullet(val text: String) : Block
    data class Image(val url: String) : Block
}

data class ReaderArticle(
    val title: String,
    val site: String?,
    val host: String,
    val heroImage: String?,
    val blocks: List<Block>
)

/**
 * Extrai só o texto e as imagens da matéria (modo leitura): o resto da página,
 * onde ficam anúncios, menus e pop-ups, nem chega a ser carregado.
 */
object ReaderExtractor {

    private const val UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val NOISE_GLOBAL =
        "script,style,noscript,iframe,form,nav,footer,aside,svg,button,select,dialog," +
            "#comments,.comments,.comment-list,#disqus_thread,.related-posts,.related," +
            ".newsletter,.sidebar,.widget,.adsbygoogle,ins.adsbygoogle,.publicidade," +
            "[class*=advert],[id*=advert],[class~=ad],[class~=ads]"

    private const val NOISE_INSIDE =
        "[class*=related],[class*=newsletter],[class*=share],[class*=social]," +
            "[class*=comment],[class*=publicidade],[class*=banner],[class*=promo]," +
            "[class*=subscribe],[class*=tags],[class*=author-box]"

    private val junkStarts = listOf(
        "leia também", "leia mais", "veja também", "veja mais", "continua após",
        "publicidade", "anúncio", "siga o ", "receba as notícias", "compartilhe",
        "assine ", "inscreva-se", "baixe o app"
    )

    private val badImageWords = listOf(
        "logo", "avatar", "icon", "sprite", "pixel", "blank", "spacer", "/ads/",
        "banner", "emoji", ".svg", ".gif", "gravatar"
    )

    fun extract(url: String): ReaderArticle {
        val host = url.toHttpUrlOrNull()?.host ?: throw IOException("endereço inválido")
        if (host.endsWith("news.google.com")) throw IOException("link intermediário")

        val (html, finalUrl) = fetch(url)
        val doc = Jsoup.parse(html, finalUrl)

        val ogTitle = doc.selectFirst("meta[property=og:title]")?.attr("content")
        val title = (ogTitle?.takeIf { it.isNotBlank() }
            ?: doc.selectFirst("h1")?.text()
            ?: doc.title()).trim()
        val site = doc.selectFirst("meta[property=og:site_name]")?.attr("content")?.takeIf { it.isNotBlank() }
        val hero = doc.selectFirst("meta[property=og:image]")?.attr("abs:content")
            ?.takeIf { it.startsWith("http") }

        doc.select(NOISE_GLOBAL).remove()
        val container = pickContainer(doc)
        container.select(NOISE_INSIDE).filter { it !== container }.forEach { it.remove() }

        val blocks = collectBlocks(container, title, hero)
        if (blocks.count { it is Block.Paragraph } < 3) throw IOException("pouco texto")

        return ReaderArticle(title, site, host, hero, blocks)
    }

    private fun fetch(url: String): Pair<String, String> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "pt-BR,pt;q=0.9")
            .build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val body = r.body?.string() ?: throw IOException("resposta vazia")
            return body to r.request.url.toString()
        }
    }

    private fun linkFreeLength(el: Element): Int {
        val total = el.text().length
        val links = el.select("a").sumOf { it.text().length }
        return maxOf(0, total - links)
    }

    private fun linkDensity(el: Element): Double {
        val total = el.text().length
        if (total == 0) return 1.0
        return el.select("a").sumOf { it.text().length }.toDouble() / total
    }

    /** Escolhe o elemento que concentra os parágrafos da matéria. */
    private fun pickContainer(doc: Document): Element {
        var best: Element? = null
        var bestScore = 0
        for (el in doc.select("article, main, section, div")) {
            val score = el.children().filter { it.tagName() == "p" }.sumOf { linkFreeLength(it) }
            if (score > bestScore) {
                best = el
                bestScore = score
            }
        }
        if (best != null && bestScore >= 300) return best

        val alt = doc.select("article, main").maxByOrNull { el ->
            el.select("p").sumOf { it.text().length }
        }
        return alt ?: doc.body()
    }

    private fun insideQuote(el: Element): Boolean = el.parents().any { it.tagName() == "blockquote" }

    private fun isJunk(text: String): Boolean {
        val t = text.lowercase()
        return junkStarts.any { t.startsWith(it) }
    }

    private fun collectBlocks(container: Element, title: String, hero: String?): List<Block> {
        val blocks = mutableListOf<Block>()
        val seenImages = HashSet<String>()
        hero?.let { seenImages.add(it.substringBefore('?')) }
        var last = ""

        for (el in container.select("p, h2, h3, h4, blockquote, li, img")) {
            when (el.tagName()) {
                "p" -> {
                    if (insideQuote(el)) continue
                    val t = el.text().trim()
                    if (t.length < 25 || linkDensity(el) > 0.6 || isJunk(t) || t == last) continue
                    blocks.add(Block.Paragraph(t))
                    last = t
                }
                "h2", "h3", "h4" -> {
                    val t = el.text().trim()
                    if (t.length in 3..140 && linkDensity(el) < 0.6 && t != title && t != last) {
                        blocks.add(Block.Heading(t))
                        last = t
                    }
                }
                "blockquote" -> {
                    val t = el.text().trim()
                    if (t.length >= 30 && t != last) {
                        blocks.add(Block.Quote(t))
                        last = t
                    }
                }
                "li" -> {
                    if (insideQuote(el)) continue
                    val t = el.text().trim()
                    if (t.length >= 30 && linkDensity(el) < 0.5 && !isJunk(t) && t != last) {
                        blocks.add(Block.Bullet(t))
                        last = t
                    }
                }
                "img" -> {
                    val src = listOf("data-src", "data-lazy-src", "data-original", "src")
                        .map { el.attr("abs:$it") }
                        .firstOrNull { it.startsWith("http") } ?: continue
                    val lower = src.lowercase()
                    if (badImageWords.any { lower.contains(it) }) continue
                    val w = el.attr("width").toIntOrNull()
                    if (w != null && w < 150) continue
                    if (!seenImages.add(src.substringBefore('?'))) continue
                    blocks.add(Block.Image(src))
                }
            }
        }
        return blocks
    }
}
