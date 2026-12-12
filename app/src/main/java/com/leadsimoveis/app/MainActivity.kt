package com.leadsimoveis.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.leadsimoveis.app.dados.Repo
import com.leadsimoveis.app.ui.AppLeads
import com.leadsimoveis.app.ui.Tela
import com.leadsimoveis.app.ui.TemaApp
import androidx.core.view.WindowCompat

/** Tela única do app: tudo é desenhado em Compose (sem WebView). */
class MainActivity : ComponentActivity() {
    private var logado by mutableStateOf(false)
    private var telaInicial by mutableStateOf<Tela?>(null)
    private var erroLogin by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Repo.ctx = applicationContext
        TemaApp.carregar(this)
        logado = Sessao.token(this) != null

        Notificador.criarCanal(this)
        pedirPermissaoNotificacao()
        NotificacoesWorker.agendar(this)

        if (!tratarLogin(intent)) telaInicial = telaDoAviso(intent)

        setContent {
            // Ícones da barra de status: escuros no tema claro, claros no escuro (e na tela de login).
            val iconesEscuros = logado && !TemaApp.escuro
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = iconesEscuros
                    isAppearanceLightNavigationBars = iconesEscuros
                }
            }
            AppLeads(
                logado = logado,
                telaInicial = telaInicial,
                aoEntrar = { entrarPeloNavegador() },
                aoSair = { sair() },
                erroLogin = erroLogin,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!tratarLogin(intent)) telaDoAviso(intent)?.let { telaInicial = it }
    }

    override fun onResume() {
        super.onResume()
        if (Sessao.token(this) != null) NotificacoesWorker.verificarAgora(this)
    }

    /** Notificação tocada: "/leads/ID" abre o lead, "/notificacoes" abre os avisos. */
    private fun telaDoAviso(intent: Intent?): Tela? {
        val caminho = intent?.getStringExtra(EXTRA_ABRIR) ?: return null
        intent.removeExtra(EXTRA_ABRIR)
        intent.getStringExtra(EXTRA_FECHAR_AVISO)?.let { Notificador.cancelar(this, it) }
        intent.removeExtra(EXTRA_FECHAR_AVISO)
        return when {
            caminho.startsWith("/novo-lead") -> {
                val u = Uri.parse("leadsimoveis://app$caminho")
                Tela.FormLead(null, u.getQueryParameter("telefone")?.ifBlank { null }, u.getQueryParameter("nome")?.ifBlank { null })
            }
            caminho.startsWith("/leads/") -> Tela.Lead(caminho.removePrefix("/leads/"))
            caminho.startsWith("/notificacoes") -> Tela.Avisos
            else -> Tela.Inicio
        }
    }

    // ---------- login ----------

    /** Volta do navegador: leadsimoveis://login?token=...&estado=... */
    private fun tratarLogin(intent: Intent?): Boolean {
        val dados = intent?.data ?: return false
        if (dados.scheme != "leadsimoveis" || dados.host != "login") return false
        intent.data = null
        val token = dados.getQueryParameter("token")
        if (token.isNullOrBlank() || !Sessao.estadoValido(this, dados.getQueryParameter("estado"))) {
            erroLogin = "Não foi possível confirmar o login. Tente de novo."
            return true
        }
        Sessao.limparEstado(this)
        Sessao.salvarToken(this, token)
        Sessao.marcarAvisouLogin(this, false)
        erroLogin = null
        logado = true
        telaInicial = Tela.Inicio
        NotificacoesWorker.verificarAgora(this)
        return true
    }

    private fun entrarPeloNavegador() {
        erroLogin = null
        val estado = Sessao.novoEstado(this)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Sessao.BASE + "/app-login?estado=" + estado)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Instale um navegador (Chrome) para entrar.", Toast.LENGTH_LONG).show()
        }
    }

    private fun sair() {
        Sessao.salvarToken(this, null)
        Repo.ultimoInicio = null
        telaInicial = null
        logado = false
    }

    private fun pedirPermissaoNotificacao() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    companion object {
        const val EXTRA_ABRIR = "abrir"
        const val EXTRA_FECHAR_AVISO = "fechar_aviso"
    }
}
