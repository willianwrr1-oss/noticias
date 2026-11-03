package br.com.noticiastech.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBR = Locale("pt", "BR")

fun relativeTime(ts: Long): String {
    val minutes = (System.currentTimeMillis() - ts) / 60_000
    return when {
        minutes < 1 -> "agora"
        minutes < 60 -> "há $minutes min"
        minutes < 24 * 60 -> "há ${minutes / 60} h"
        else -> DateTimeFormatter.ofPattern("dd/MM HH:mm", ptBR)
            .format(Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()))
    }
}

fun dayOf(ts: Long): LocalDate =
    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()

fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "Hoje"
        today.minusDays(1) -> "Ontem"
        else -> DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ptBR).format(day)
            .replaceFirstChar { it.titlecase(ptBR) }
    }
}

data class BrowserInfo(val pkg: String, val label: String)

/** Aplicativos instalados que sabem abrir links https (navegadores). */
fun installedBrowsers(context: Context): List<BrowserInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        .addCategory(Intent.CATEGORY_BROWSABLE)
    val found = pm.queryIntentActivities(
        intent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
    )
    return found
        .map { BrowserInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

/** Abre o link num navegador externo; [pkg] vazio usa o padrão do sistema. */
fun openExternal(context: Context, url: String, pkg: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    if (pkg.isNotBlank()) intent.setPackage(pkg)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // navegador escolhido foi desinstalado: cai no padrão do sistema
        intent.setPackage(null)
        try {
            context.startActivity(intent)
        } catch (e2: ActivityNotFoundException) {
            // sem app para abrir links
        }
    }
}

fun shareLink(context: Context, title: String, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, if (title.isBlank()) url else "$title\n$url")
    }
    context.startActivity(Intent.createChooser(send, null))
}
