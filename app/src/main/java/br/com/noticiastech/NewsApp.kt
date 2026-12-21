package br.com.noticiastech

import android.app.Application
import br.com.noticiastech.data.AdBlocker
import br.com.noticiastech.data.Repository
import br.com.noticiastech.work.RefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NewsApp : Application() {

    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this)
        // apaga o APK de atualização que sobrou (instalação concluída ou desistência)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { br.com.noticiastech.data.Updater.cleanup(this@NewsApp) }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { AdBlocker.load(this@NewsApp) }
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            RefreshWorker.schedule(this@NewsApp, repo.settings.refreshHours.first())
        }
    }
}
