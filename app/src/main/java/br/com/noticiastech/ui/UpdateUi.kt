package br.com.noticiastech.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.noticiastech.BuildConfig
import br.com.noticiastech.data.UpdateException
import br.com.noticiastech.data.UpdateInfo
import br.com.noticiastech.data.Updater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Cartão "Atualizar o app" mostrado em Configurações. */
@Composable
fun UpdateCard(onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Atualização do app", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Versão instalada: ${BuildConfig.VERSION_NAME}. Procura versões novas nas Releases do GitHub " +
                    "e só baixa e instala depois do seu toque.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Atualizar app")
            }
        }
    }
}

@Composable
fun UpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var upToDate by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var needPermission by remember { mutableStateOf(false) }
    var readyApk by remember { mutableStateOf<File?>(null) }
    var lastCheck by remember { mutableStateOf(Updater.lastCheck(context)) }
    var ignoredCode by remember { mutableStateOf(Updater.ignoredCode(context)) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun check() {
        checking = true; error = null; upToDate = false; info = null; needPermission = false
        scope.launch {
            try {
                val r = Updater.check(context)
                if (r == null) upToDate = true else info = r
            } catch (e: UpdateException) {
                error = e.message
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "Não foi possível verificar agora."
            }
            lastCheck = Updater.lastCheck(context)
            checking = false
        }
    }

    fun install(apk: File) {
        if (!Updater.canInstall(context)) {
            needPermission = true
            readyApk = apk
            Updater.openInstallPermission(context)
        } else {
            needPermission = false
            try { Updater.install(context, apk) } catch (e: Exception) {
                error = "Não foi possível abrir o instalador: ${e.message}"
            }
        }
    }

    fun download(i: UpdateInfo) {
        downloading = true; error = null; progress = 0f
        job = scope.launch {
            try {
                val apk = Updater.download(context, i) { done, total ->
                    progress = if (total > 0) done.toFloat() / total else 0f
                }
                downloading = false
                install(apk)
            } catch (e: UpdateException) {
                error = e.message
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "O download falhou: ${e.message ?: "erro desconhecido"}."
            }
            downloading = false
        }
    }

    val found = info
    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text("Atualizar o app") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Versão instalada: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (lastCheck > 0)
                        "Última verificação: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(lastCheck))
                    else "Ainda não verificado",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (checking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Verificando…", modifier = Modifier.padding(top = 6.dp))
                }
                if (upToDate) Text("Você está com a versão mais recente.", fontWeight = FontWeight.Bold)
                if (found != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Nova versão ${found.versionName}", fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium)
                            if (found.publishedAt.length >= 10)
                                Text("Publicada em ${found.publishedAt.substring(8, 10)}/${found.publishedAt.substring(5, 7)}/${found.publishedAt.substring(0, 4)}",
                                    style = MaterialTheme.typography.bodySmall)
                            if (found.apkSize > 0)
                                Text("Tamanho: %.1f MB".format(found.apkSize / 1048576.0), style = MaterialTheme.typography.bodySmall)
                            if (found.notes.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(found.notes.take(600), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (ignoredCode == found.versionCode)
                        Text("Você escolheu ignorar esta versão.", modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyMedium)
                }
                if (downloading) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("Baixando… ${(progress * 100).toInt()}%", modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "A confirmação final do Android (\"Deseja atualizar este app?\") sempre aparece; " +
                        "não existe instalação silenciosa. Se o app estiver também na Pasta Segura, ele é uma " +
                        "cópia separada e precisa ser atualizado lá também.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (needPermission) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Para instalar, o Android precisa da sua permissão para este app instalar atualizações. " +
                            "Libere na tela que abriu, volte aqui e toque em \"Instalar\".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    readyApk?.let { apk ->
                        TextButton(onClick = { install(apk) }) { Text("Instalar") }
                    }
                }
                error?.let { msg ->
                    Spacer(Modifier.height(12.dp))
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = { try { Updater.openInBrowser(context) } catch (_: Exception) {} },
                        modifier = Modifier.padding(top = 6.dp)
                    ) { Text("Baixar pelo navegador") }
                }
                if (found == null && !checking) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { check() }, modifier = Modifier.fillMaxWidth()) { Text("Verificar agora") }
                }
                if (found != null && !downloading) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (ignoredCode == found.versionCode) {
                            TextButton(onClick = { Updater.setIgnoredCode(context, 0); ignoredCode = 0 }) {
                                Text("Voltar a avisar")
                            }
                        } else {
                            TextButton(onClick = { Updater.setIgnoredCode(context, found.versionCode); ignoredCode = found.versionCode }) {
                                Text("Ignorar esta versão")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (found != null && !downloading) {
                Button(onClick = { download(found) }) { Text("Atualizar agora") }
            } else if (downloading) {
                TextButton(onClick = { job?.cancel(); downloading = false }) { Text("Cancelar") }
            }
        },
        dismissButton = {
            if (!downloading) TextButton(onClick = onDismiss) { Text(if (found != null) "Agora não" else "Fechar") }
        }
    )
}
