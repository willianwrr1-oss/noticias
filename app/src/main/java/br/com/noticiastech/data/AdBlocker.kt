package br.com.noticiastech.data

import android.content.Context

/**
 * Bloqueio de anúncios por domínio. A lista vem do arquivo assets/adhosts.txt
 * (um domínio por linha), que o GitHub Actions atualiza a cada compilação.
 */
object AdBlocker {

    private val fallback = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "adnxs.com", "taboola.com", "outbrain.com",
        "popads.net", "popcash.net", "exoclick.com", "propellerads.com"
    )

    @Volatile
    private var hosts: Set<String> = fallback

    fun load(context: Context) {
        try {
            val set = HashSet<String>()
            context.assets.open("adhosts.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val d = line.trim().lowercase()
                    if (d.isNotEmpty() && !d.startsWith("#")) set.add(d)
                }
            }
            if (set.size > 20) hosts = set + fallback
        } catch (e: Exception) {
            // mantém a lista mínima
        }
    }

    /** Verdadeiro se o domínio, ou um domínio-pai dele, está na lista. */
    fun isBlocked(host: String?): Boolean {
        if (host == null) return false
        val set = hosts
        var h = host.lowercase()
        while (true) {
            if (h in set) return true
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
            if (!h.contains('.')) return false
        }
    }

    val size: Int get() = hosts.size
}
