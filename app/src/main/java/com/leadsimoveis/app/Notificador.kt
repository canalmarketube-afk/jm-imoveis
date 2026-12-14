package com.leadsimoveis.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Mostra as notificações do sistema no Android, com os botões de ação. */
object Notificador {
    private const val CANAL = "avisos"
    private const val ID_LOGIN = 1

    data class Aviso(val id: String, val tipo: String, val titulo: String, val mensagem: String, val leadId: String, val telefone: String = "", val nome: String = "")

    private val BOTOES = mapOf(
        "cutucar" to listOf("cutucar" to "Cutucar agora", "ignorar" to "Ignorar"),
        "oportunidade" to listOf("oportunidade" to "Enviar oportunidade", "ignorar" to "Ignorar"),
        "comparecimento" to listOf("compareceu" to "Compareceu", "nao_compareceu" to "Não compareceu"),
        "numero_novo" to listOf("nao_lead" to "Não"),
        "nome_sugerido" to listOf("usar_nome" to "Usar esse nome", "ignorar" to "Não"),
    )

    fun criarCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Avisos dos leads", NotificationManager.IMPORTANCE_HIGH)
            canal.description = "Cutucar, oportunidade, comparecimento e números novos"
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    fun numero(id: String) = id.hashCode() and 0x7fffffff or 0x100

    private fun podeNotificar(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun abrirApp(ctx: Context, caminho: String, codigo: Int, fecharAviso: String? = null): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ABRIR, caminho)
            .putExtra(MainActivity.EXTRA_FECHAR_AVISO, fecharAviso)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(ctx, codigo, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun base(ctx: Context) = NotificationCompat.Builder(ctx, CANAL)
        .setSmallIcon(R.drawable.ic_notificacao)
        .setColor(0xFF1D4ED8.toInt())
        .setPriority(NotificationCompat.PRIORITY_HIGH)

    fun mostrar(ctx: Context, a: Aviso) {
        if (!podeNotificar(ctx)) return
        val num = numero(a.id)
        val caminho = if (a.leadId.isNotBlank()) "/leads/${a.leadId}" else "/notificacoes"
        val b = base(ctx)
            .setContentTitle(a.titulo)
            .setContentText(a.mensagem.ifBlank { "Toque para abrir" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(a.mensagem.ifBlank { "Toque para abrir" }))
            .setContentIntent(abrirApp(ctx, caminho, num))
            .setAutoCancel(true)
        if (a.tipo == "numero_novo") {
            // "Sim": abre o cadastro de lead com o número já preenchido.
            val caminhoNovo = "/novo-lead?telefone=" + Uri.encode(a.telefone) + "&nome=" + Uri.encode(a.nome)
            b.setContentIntent(abrirApp(ctx, "/notificacoes", num))
            b.addAction(0, "Sim", abrirApp(ctx, caminhoNovo, num + 10, fecharAviso = a.id))
        }
        BOTOES[a.tipo]?.forEachIndexed { i, (acao, rotulo) ->
            val intent = Intent(ctx, AcaoReceiver::class.java)
                .putExtra(AcaoReceiver.EXTRA_ID, a.id)
                .putExtra(AcaoReceiver.EXTRA_ACAO, acao)
                .putExtra(AcaoReceiver.EXTRA_TITULO, a.titulo)
                .putExtra(AcaoReceiver.EXTRA_LEAD, a.leadId)
            val pi = PendingIntent.getBroadcast(ctx, num + i + 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            b.addAction(0, rotulo, pi)
        }
        enviar(ctx, num, b)
    }

    /** Troca a notificação por um texto (ex.: "Enviando...", "Feito", erro). */
    fun mostrarTexto(ctx: Context, id: String, titulo: String, texto: String, leadId: String, emAndamento: Boolean, sumirEmMs: Long?) {
        if (!podeNotificar(ctx)) return
        val num = numero(id)
        val caminho = if (leadId.isNotBlank()) "/leads/$leadId" else "/notificacoes"
        val b = base(ctx)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrirApp(ctx, caminho, num))
            .setOnlyAlertOnce(true)
            .setOngoing(emAndamento)
            .setAutoCancel(!emAndamento)
        if (sumirEmMs != null) b.setTimeoutAfter(sumirEmMs)
        enviar(ctx, num, b)
    }

    fun avisarLogin(ctx: Context) {
        if (!podeNotificar(ctx)) return
        val b = base(ctx)
            .setContentTitle("Entre de novo no app Leads Imóveis")
            .setContentText("Seu login expirou. Toque para entrar e voltar a receber os avisos.")
            .setContentIntent(abrirApp(ctx, "/", ID_LOGIN))
            .setAutoCancel(true)
        enviar(ctx, ID_LOGIN, b)
    }

    fun cancelar(ctx: Context, id: String) = NotificationManagerCompat.from(ctx).cancel(numero(id))

    private fun enviar(ctx: Context, num: Int, b: NotificationCompat.Builder) {
        try {
            NotificationManagerCompat.from(ctx).notify(num, b.build())
        } catch (e: SecurityException) {
            // permissão de notificação negada
        }
    }
}
