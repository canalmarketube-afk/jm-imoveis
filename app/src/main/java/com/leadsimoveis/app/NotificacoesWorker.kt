package com.leadsimoveis.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** De 15 em 15 minutos busca as notificações abertas no sistema e mostra as novas no celular. */
class NotificacoesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val token = Sessao.token(ctx) ?: return@withContext Result.success()
        val resp = try {
            Api.get("/api/app-celular/notificacoes", token)
        } catch (e: Exception) {
            return@withContext Result.retry()
        }
        if (resp.codigo == 401 || resp.codigo == 403) {
            if (!Sessao.avisouLogin(ctx)) {
                Notificador.avisarLogin(ctx)
                Sessao.marcarAvisouLogin(ctx, true)
            }
            return@withContext Result.success()
        }
        if (resp.codigo !in 200..299) return@withContext Result.retry()
        Sessao.marcarAvisouLogin(ctx, false)

        val itens = JSONObject(resp.corpo).optJSONArray("itens")
        val abertas = HashSet<String>()
        val vistas = Sessao.vistas(ctx)
        for (i in 0 until (itens?.length() ?: 0)) {
            val o = itens!!.getJSONObject(i)
            val id = o.getString("id")
            abertas.add(id)
            if (id in vistas) continue
            Notificador.mostrar(
                ctx,
                Notificador.Aviso(
                    id, o.optString("tipo"), o.optString("titulo"), o.optString("mensagem"), o.optString("lead_id"),
                    o.optString("telefone"), o.optString("lead_nome"),
                ),
            )
            vistas.add(id)
        }
        // Avisos resolvidos em outro lugar (no PC, por exemplo) somem do celular.
        for (id in vistas.toList()) {
            if (id !in abertas) {
                Notificador.cancelar(ctx, id)
                vistas.remove(id)
            }
        }
        Sessao.salvarVistas(ctx, vistas)
        Result.success()
    }

    companion object {
        private val rede = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun agendar(ctx: Context) {
            val periodico = PeriodicWorkRequestBuilder<NotificacoesWorker>(15, TimeUnit.MINUTES).setConstraints(rede).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("avisos", ExistingPeriodicWorkPolicy.KEEP, periodico)
        }

        fun verificarAgora(ctx: Context) {
            val agora = OneTimeWorkRequestBuilder<NotificacoesWorker>().setConstraints(rede).build()
            WorkManager.getInstance(ctx).enqueueUniqueWork("avisos-agora", ExistingWorkPolicy.REPLACE, agora)
        }
    }
}
