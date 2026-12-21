package br.com.noticiastech.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import br.com.noticiastech.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext

/** Dados de uma versão publicada em Releases. */
data class UpdateInfo(
    val tag: String,
    val versionName: String,
    val versionCode: Int,
    val notes: String,
    val publishedAt: String,
    val apkUrl: String?,
    val apkSize: Long
)

/** Erro com mensagem já pronta para mostrar ao usuário. */
class UpdateException(message: String) : Exception(message)

/**
 * Atualização do app via GitHub Releases.
 * O endereço é fixo no código: o app só consulta o repositório abaixo.
 * Nada é baixado nem instalado sem o toque em "Atualizar agora".
 */
object Updater {
    const val REPO = "willianwrr1-oss/noticias"
    const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_URL = "https://github.com/$REPO/releases/latest"
    const val APK_NAME = "W-Noticias.apk"

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("updater", Context.MODE_PRIVATE)

    fun lastCheck(context: Context): Long = prefs(context).getLong("last_check", 0L)
    fun ignoredCode(context: Context): Int = prefs(context).getInt("ignored_code", 0)
    fun setIgnoredCode(context: Context, code: Int) {
        prefs(context).edit().putInt("ignored_code", code).apply()
    }

    /** Consulta a última Release. Devolve null se o app já está na versão mais recente. */
    suspend fun check(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "W-Noticias/${BuildConfig.VERSION_NAME}")
            .build()
        val body: String = try {
            client.newCall(request).execute().use { resp ->
                when {
                    resp.code == 404 -> throw UpdateException(
                        "Nenhuma versão publicada foi encontrada. Se o repositório for privado, " +
                            "o app não consegue consultá-lo; use \"Baixar pelo navegador\"."
                    )
                    resp.code == 403 || resp.code == 429 -> throw UpdateException(
                        "O GitHub limitou as consultas por enquanto. Tente de novo mais tarde."
                    )
                    !resp.isSuccessful -> throw UpdateException("O GitHub respondeu com erro ${resp.code}.")
                }
                resp.body?.string() ?: throw UpdateException("Resposta vazia do GitHub.")
            }
        } catch (e: UpdateException) {
            throw e
        } catch (e: IOException) {
            throw UpdateException("Sem conexão com a internet ou GitHub fora do ar.")
        }

        val info = try {
            parse(body)
        } catch (e: UpdateException) {
            throw e
        } catch (e: Exception) {
            throw UpdateException("Não foi possível ler os dados da versão publicada.")
        }
        prefs(context).edit()
            .putLong("last_check", System.currentTimeMillis())
            .putInt("found_code", info.versionCode)
            .apply()
        if (info.versionCode > BuildConfig.VERSION_CODE) info else null
    }

    private fun parse(json: String): UpdateInfo {
        val o = JSONObject(json)
        val tag = o.optString("tag_name")
        val notesFull = o.optString("body")
        // versionCode: último número da tag (v1.1.5-29512345) ou a linha "versionCode: N" do texto
        val code = Regex("-(\\d+)$").find(tag)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("versionCode:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(notesFull)
                ?.groupValues?.get(1)?.toIntOrNull()
            ?: throw UpdateException("A versão publicada (\"$tag\") não informa o versionCode.")
        val name = tag.removePrefix("v").replace(Regex("-\\d+$"), "")
        val notes = notesFull.lines()
            .filterNot { it.trim().startsWith("versionCode:", ignoreCase = true) }
            .joinToString("\n").trim()
        var apkUrl: String? = null
        var apkSize = 0L
        val assets = o.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url")
                    apkSize = a.optLong("size")
                    break
                }
            }
        }
        return UpdateInfo(tag, name, code, notes, o.optString("published_at"), apkUrl, apkSize)
    }

    private val busy = AtomicBoolean(false)
    private const val MIN_APK_BYTES = 1_000_000L

    /** Apaga tudo em cache/update, exceto se houver download em andamento. Chamado a cada abertura do app. */
    fun cleanup(context: Context) {
        if (busy.get()) return
        try { File(context.cacheDir, "update").listFiles()?.forEach { it.delete() } } catch (_: Exception) {}
    }

    private fun updateDir(context: Context) = File(context.cacheDir, "update").apply { mkdirs() }

    /** Baixa o APK para cache/update, seguindo redirecionamentos só por https. */
    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Long, Long) -> Unit): File =
        withContext(Dispatchers.IO) {
            if (!busy.compareAndSet(false, true)) throw UpdateException("Já existe um download em andamento.")
            try {
            var url = info.apkUrl ?: throw UpdateException("Esta versão não tem um APK anexado.")
            val dir = updateDir(context)
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, APK_NAME)
            val tmp = File(dir, "$APK_NAME.part")
            try {
                var hops = 0
                while (true) {
                    if (!url.startsWith("https://")) throw UpdateException("Download recusado: o endereço não é https.")
                    val req = Request.Builder().url(url)
                        .header("User-Agent", "W-Noticias/${BuildConfig.VERSION_NAME}").build()
                    val resp = client.newCall(req).execute()
                    if (resp.code in 300..399) {
                        val next = resp.header("Location")
                        resp.close()
                        if (next == null || ++hops > 6) throw UpdateException("Redirecionamento inválido no download.")
                        url = resp.request.url.resolve(next)?.toString() ?: next
                        continue
                    }
                    resp.use { r ->
                        if (!r.isSuccessful) throw UpdateException("O download falhou (erro ${r.code}).")
                        val body = r.body ?: throw UpdateException("Download vazio.")
                        val total = if (body.contentLength() > 0) body.contentLength() else info.apkSize
                        var done = 0L
                        var lastEmit = 0L
                        body.byteStream().use { input ->
                            tmp.outputStream().use { out ->
                                val buf = ByteArray(32 * 1024)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    done += n
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 250) { lastEmit = now; onProgress(done, total) }
                                }
                            }
                        }
                        if (total > 0 && done < total) throw UpdateException("O download terminou incompleto.")
                    }
                    break
                }
                if (!tmp.renameTo(target)) throw UpdateException("Não foi possível salvar o arquivo baixado.")
            } catch (e: UpdateException) {
                tmp.delete(); throw e
            } catch (e: IOException) {
                tmp.delete(); throw UpdateException("O download foi interrompido: ${e.message ?: "erro de rede"}.")
            }
            if (target.length() < MIN_APK_BYTES) {
                target.delete()
                throw UpdateException("O arquivo baixado é pequeno demais para ser um APK.")
            }
            // confere se é mesmo um APK deste app
            val pkg = context.packageManager.getPackageArchiveInfo(target.absolutePath, 0)
            if (pkg == null || pkg.packageName != context.packageName) {
                target.delete()
                throw UpdateException("O arquivo baixado não é um APK válido do W Notícias.")
            }
            target
            } finally {
                busy.set(false)
            }
        }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Abre a tela do Android que libera instalar apps deste aplicativo. */
    fun openInstallPermission(context: Context) {
        val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }

    /** Entrega o APK ao instalador do Android. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }

    fun openInBrowser(context: Context) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }
}
