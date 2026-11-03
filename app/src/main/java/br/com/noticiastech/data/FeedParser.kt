package br.com.noticiastech.data

import android.text.Html
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Leitor tolerante de RSS 2.0 e Atom. */
object FeedParser {

    data class Item(
        val title: String,
        val link: String,
        val summary: String,
        val imageUrl: String?,
        val published: Long,
        val category: String?
    )

    fun parse(input: InputStream): List<Item> {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, null)
        val items = mutableListOf<Item>()
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && (p.name == "item" || p.name == "entry")) {
                val tag = p.name
                items.add(readItem(p, tag))
            }
            ev = p.next()
        }
        return items
    }

    private fun readItem(p: XmlPullParser, end: String): Item {
        var title = ""
        var link = ""
        var desc = ""
        var content = ""
        var date = ""
        var category: String? = null
        var image: String? = null

        while (true) {
            val ev = p.next()
            if (ev == XmlPullParser.END_DOCUMENT) break
            if (ev == XmlPullParser.END_TAG && p.name == end) break
            if (ev != XmlPullParser.START_TAG) continue

            when (val n = p.name) {
                "title" -> title = p.readInner()
                "link" -> {
                    val href = p.getAttributeValue(null, "href")
                    val rel = p.getAttributeValue(null, "rel")
                    val text = p.readInner().trim()
                    if (href != null) {
                        if (rel == null || rel == "alternate") link = href
                    } else if (text.isNotEmpty()) {
                        link = text
                    }
                }
                "description", "summary" -> desc = p.readInner()
                "content:encoded", "content" -> content = p.readInner()
                "pubDate", "published", "dc:date" -> date = p.readInner().trim()
                "updated" -> {
                    val t = p.readInner().trim()
                    if (date.isEmpty()) date = t
                }
                "category" -> {
                    val term = p.getAttributeValue(null, "term")
                    val text = p.readInner().trim()
                    if (category == null) category = (term ?: text).takeIf { it.isNotBlank() }
                }
                "enclosure" -> {
                    val u = p.getAttributeValue(null, "url")
                    val type = p.getAttributeValue(null, "type")
                    p.readInner()
                    if (image == null && u != null && (type?.startsWith("image") == true || isImageUrl(u))) image = u
                }
                "media:content" -> {
                    val u = p.getAttributeValue(null, "url")
                    val medium = p.getAttributeValue(null, "medium")
                    val type = p.getAttributeValue(null, "type")
                    p.readInner()
                    if (image == null && u != null &&
                        (medium == "image" || type?.startsWith("image") == true || isImageUrl(u))
                    ) image = u
                }
                "media:thumbnail" -> {
                    val u = p.getAttributeValue(null, "url")
                    p.readInner()
                    if (image == null && u != null) image = u
                }
                "media:group" -> { /* desce para os filhos */ }
                else -> {
                    // ignora qualquer outro elemento (e seus filhos)
                    if (n.isNotEmpty()) p.readInner()
                }
            }
        }

        val html = if (desc.isNotBlank()) desc else content
        val img = image ?: firstImg(content) ?: firstImg(desc)
        return Item(
            title = htmlToText(title),
            link = link.trim(),
            summary = cleanSummary(htmlToText(html)),
            imageUrl = img,
            published = parseDate(date),
            category = category
        )
    }

    /** Lê o texto até o fim do elemento atual, descartando tags internas. */
    private fun XmlPullParser.readInner(): String {
        if (eventType != XmlPullParser.START_TAG) return ""
        var depth = 1
        val sb = StringBuilder()
        while (depth > 0) {
            when (next()) {
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.TEXT -> sb.append(text)
                XmlPullParser.END_DOCUMENT -> return sb.toString()
                else -> {}
            }
        }
        return sb.toString()
    }

    private fun htmlToText(s: String): String {
        if (s.isBlank()) return ""
        return Html.fromHtml(s, Html.FROM_HTML_MODE_COMPACT).toString()
            .replace('\uFFFC', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private val footerRe = Regex(
        "\\s*(O post .*? apareceu primeiro em .*|The post .*? appeared first on .*)$"
    )

    private fun cleanSummary(s: String): String {
        val t = s.replace(footerRe, "").trim()
        if (t.length <= 300) return t
        val cut = t.substring(0, 300)
        val space = cut.lastIndexOf(' ')
        return (if (space > 200) cut.substring(0, space) else cut).trimEnd('.', ',', ' ') + "…"
    }

    private val imgRe = Regex("<img[^>]+src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val imageUrlRe = Regex("\\.(jpe?g|png|webp|gif)(\\?.*)?$", RegexOption.IGNORE_CASE)

    private fun firstImg(html: String): String? {
        if (html.isBlank()) return null
        val src = imgRe.find(html)?.groupValues?.get(1)?.replace("&amp;", "&") ?: return null
        return when {
            src.startsWith("//") -> "https:$src"
            src.startsWith("http") -> src
            else -> null
        }
    }

    private fun isImageUrl(u: String) = imageUrlRe.containsMatchIn(u)

    private fun parseDate(s: String): Long {
        val t = s.trim()
        if (t.isEmpty()) return System.currentTimeMillis()
        val parsers = listOf<(String) -> Long>(
            { ZonedDateTime.parse(it, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() },
            { OffsetDateTime.parse(it).toInstant().toEpochMilli() },
            { Instant.parse(it).toEpochMilli() },
            { LocalDateTime.parse(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        )
        for (f in parsers) {
            try {
                return f(t)
            } catch (e: Exception) {
                // tenta o próximo formato
            }
        }
        return System.currentTimeMillis()
    }
}
