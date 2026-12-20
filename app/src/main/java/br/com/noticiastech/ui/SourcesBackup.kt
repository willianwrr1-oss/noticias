package br.com.noticiastech.ui

import android.content.Context
import android.net.Uri
import br.com.noticiastech.NewsApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Exporta e importa as fontes cadastradas (e suas categorias) em um arquivo JSON. */
object SourcesBackup {
    private const val FORMAT = "w-noticias-fontes"

    fun suggestedFileName(): String =
        "w-noticias-fontes-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json"

    suspend fun export(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val repo = (context.applicationContext as NewsApp).repo
        val sources = repo.sources.first()
        val categories = repo.categories.first()
        val byId = categories.associateBy { it.id }
        val root = JSONObject()
        root.put("formato", FORMAT)
        root.put("versao", 1)
        root.put("exportadoEm", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
        root.put("categorias", JSONArray(categories.map { it.name }))
        val arr = JSONArray()
        sources.forEach { s ->
            arr.put(JSONObject().apply {
                put("nome", s.name)
                put("site", s.siteUrl)
                put("feed", s.feedUrl ?: JSONObject.NULL)
                put("ativa", s.enabled)
                put("categoria", s.categoryId?.let { byId[it]?.name } ?: JSONObject.NULL)
            })
        }
        root.put("fontes", arr)
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Não foi possível criar o arquivo.")
        out.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
        "${sources.size} fonte(s) exportada(s)."
    }

    /** Lê o arquivo e acrescenta o que ainda não existe. Devolve um resumo para mostrar ao usuário. */
    suspend fun import(context: Context, uri: Uri, onProgress: (Int, Int) -> Unit = { _, _ -> }): String =
        withContext(Dispatchers.IO) {
            val repo = (context.applicationContext as NewsApp).repo
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: return@withContext "Não foi possível abrir o arquivo."
            val root = try { JSONObject(text) } catch (_: Exception) {
                return@withContext "O arquivo não é um backup de fontes válido."
            }
            if (root.optString("formato") != FORMAT) return@withContext "O arquivo não é um backup de fontes do W Notícias."
            val list = root.optJSONArray("fontes") ?: return@withContext "O arquivo não tem fontes."

            // categorias que faltam
            val wanted = mutableSetOf<String>()
            root.optJSONArray("categorias")?.let { a -> for (i in 0 until a.length()) wanted.add(a.optString(i)) }
            for (i in 0 until list.length()) list.optJSONObject(i)?.optString("categoria", "")?.let { if (it.isNotBlank() && it != "null") wanted.add(it) }
            val existing = repo.categories.first().map { it.name.lowercase() }.toSet()
            wanted.filter { it.isNotBlank() && it.lowercase() !in existing }.forEach { repo.addCategory(it) }
            val catIds = repo.categories.first().associate { it.name.lowercase() to it.id }

            var added = 0; var already = 0; var failed = 0
            for (i in 0 until list.length()) {
                onProgress(i + 1, list.length())
                val o = list.optJSONObject(i) ?: continue
                val feed = o.optString("feed", "").takeIf { it.isNotBlank() && it != "null" }
                val site = o.optString("site", "").takeIf { it.isNotBlank() && it != "null" }
                val url = site ?: feed ?: continue
                val cat = o.optString("categoria", "").takeIf { it.isNotBlank() && it != "null" }
                val catId = cat?.let { catIds[it.lowercase()] }
                val before = repo.sources.first().map { it.id }.toSet()
                val result = try { repo.addSource(o.optString("nome", ""), url, catId) } catch (_: Exception) { null }
                when {
                    result?.added == true -> {
                        added++
                        if (!o.optBoolean("ativa", true)) {
                            repo.sources.first().firstOrNull { it.id !in before }?.let { repo.setSourceEnabled(it.id, false) }
                        }
                    }
                    result?.message?.contains("já está cadastrada") == true -> already++
                    else -> failed++
                }
            }
            buildString {
                append("$added fonte(s) adicionada(s)")
                if (already > 0) append(", $already já existia(m)")
                if (failed > 0) append(", $failed não puderam ser adicionadas (sem internet ou feed não encontrado)")
                append(".")
            }
        }
}
