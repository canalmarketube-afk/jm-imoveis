package com.leadsimoveis.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Botão tocado na notificação: mostra "Enviando..." e manda a ação para o sistema. */
class AcaoReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        val acao = intent.getStringExtra(EXTRA_ACAO) ?: return
        val titulo = intent.getStringExtra(EXTRA_TITULO) ?: "Leads Imóveis"
        val lead = intent.getStringExtra(EXTRA_LEAD) ?: ""
        Notificador.mostrarTexto(ctx, id, titulo, "Enviando…", lead, emAndamento = true, sumirEmMs = null)
        val trabalho = OneTimeWorkRequestBuilder<AcaoWorker>()
            .setInputData(workDataOf("id" to id, "acao" to acao, "titulo" to titulo, "lead" to lead))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(ctx).enqueue(trabalho)
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_ACAO = "acao"
        const val EXTRA_TITULO = "titulo"
        const val EXTRA_LEAD = "lead"
    }
}

class AcaoWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    private val feito = mapOf(
        "cutucar" to "Cutucada na fila. O robô envia em instantes.",
        "oportunidade" to "Proposta na fila. O robô envia em instantes.",
        "compareceu" to "Marcado: compareceu.",
        "nao_compareceu" to "Marcado: não compareceu. A mensagem de reagendamento foi para a fila.",
        "ignorar" to "Aviso ignorado.",
        "nao_lead" to "Certo, não vou perguntar mais sobre esse número.",
        "usar_nome" to "Nome salvo no lead.",
    )

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val id = inputData.getString("id") ?: return@withContext Result.failure()
        val acao = inputData.getString("acao") ?: return@withContext Result.failure()
        val titulo = inputData.getString("titulo") ?: "Leads Imóveis"
        val lead = inputData.getString("lead") ?: ""
        val token = Sessao.token(ctx)
        if (token == null) {
            Notificador.mostrarTexto(ctx, id, titulo, "Entre no app para usar os botões.", lead, false, null)
            return@withContext Result.failure()
        }
        val corpo = JSONObject().put("id", id).put("acao", acao).toString()
        val resp = try {
            Api.post("/api/app-celular/acao", token, corpo)
        } catch (e: Exception) {
            if (runAttemptCount < 5) return@withContext Result.retry()
            Notificador.mostrarTexto(ctx, id, titulo, "Sem internet. Toque para abrir o app e tentar de novo.", lead, false, null)
            return@withContext Result.failure()
        }
        when {
            resp.codigo in 200..299 -> {
                Notificador.mostrarTexto(ctx, id, titulo, "✓ " + (feito[acao] ?: "Feito."), lead, false, 6000L)
                val vistas = Sessao.vistas(ctx)
                vistas.remove(id)
                Sessao.salvarVistas(ctx, vistas)
                Result.success()
            }
            resp.codigo == 401 || resp.codigo == 403 -> {
                Notificador.mostrarTexto(ctx, id, titulo, "Seu login expirou. Toque para entrar de novo.", lead, false, null)
                Result.failure()
            }
            resp.codigo == 400 -> {
                val msg = try { JSONObject(resp.corpo).optString("error") } catch (e: Exception) { "" }
                Notificador.mostrarTexto(ctx, id, titulo, msg.ifBlank { "Não deu certo. Toque para abrir." }, lead, false, null)
                Result.failure()
            }
            runAttemptCount < 5 -> Result.retry()
            else -> {
                Notificador.mostrarTexto(ctx, id, titulo, "O sistema não respondeu. Toque para abrir o app.", lead, false, null)
                Result.failure()
            }
        }
    }
}
