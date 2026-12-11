package com.leadsimoveis.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONTokener

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var arquivoCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.setBackgroundColor(Color.WHITE)
        web.overScrollMode = View.OVER_SCROLL_NEVER
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            mediaPlaybackRequiresUserGesture = false
            userAgentString = "$userAgentString LeadsImoveisApp/1.0"
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.addJavascriptInterface(Ponte(), "App")
        web.webViewClient = Navegador()
        web.webChromeClient = Escolhedor()

        Notificador.criarCanal(this)
        pedirPermissaoNotificacao()
        NotificacoesWorker.agendar(this)

        if (!tratarLogin(intent)) abrirInicio(intent?.getStringExtra(EXTRA_ABRIR))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!tratarLogin(intent)) {
            intent.getStringExtra(EXTRA_ABRIR)?.let { abrirInicio(it) }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Sessao.token(this) != null) NotificacoesWorker.verificarAgora(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    // ---------- login ----------

    private fun abrirInicio(caminho: String?) {
        val token = Sessao.token(this)
        if (token == null) {
            web.loadUrl("file:///android_asset/entrar.html")
            return
        }
        val destino = if (caminho != null && caminho.startsWith("/")) caminho else "/"
        web.loadUrl(Sessao.BASE + destino + "?access_token=" + Uri.encode(token))
    }

    /** Volta do navegador: leadsimoveis://login?token=...&estado=... */
    private fun tratarLogin(intent: Intent?): Boolean {
        val dados = intent?.data ?: return false
        if (dados.scheme != "leadsimoveis" || dados.host != "login") return false
        val token = dados.getQueryParameter("token")
        if (token.isNullOrBlank() || !Sessao.estadoValido(this, dados.getQueryParameter("estado"))) {
            Toast.makeText(this, "Não foi possível confirmar o login. Tente de novo.", Toast.LENGTH_LONG).show()
            web.loadUrl("file:///android_asset/entrar.html")
            return true
        }
        Sessao.limparEstado(this)
        Sessao.salvarToken(this, token)
        Sessao.marcarAvisouLogin(this, false)
        NotificacoesWorker.verificarAgora(this)
        abrirInicio("/")
        return true
    }

    private fun entrarPeloNavegador() {
        val estado = Sessao.novoEstado(this)
        abrirFora(Uri.parse(Sessao.BASE + "/app-login?estado=" + estado))
    }

    private fun sair() {
        Sessao.salvarToken(this, null)
        web.evaluateJavascript("try{localStorage.removeItem('base44_access_token')}catch(e){}", null)
        CookieManager.getInstance().removeAllCookies(null)
        web.clearHistory()
        web.loadUrl("file:///android_asset/entrar.html")
    }

    // ---------- permissões e links ----------

    private fun pedirPermissaoNotificacao() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    private fun abrirFora(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Nenhum app para abrir este link.", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PEDIDO_ARQUIVO) {
            arquivoCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
            arquivoCallback = null
        }
    }

    private inner class Navegador : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
            val url = req.url
            if (url.scheme == "leadsimoveis") {
                tratarLogin(Intent(Intent.ACTION_VIEW, url))
                return true
            }
            if (url.scheme == "https" && url.host == Sessao.HOST) {
                // Sessão perdida: o sistema mandou para a tela de login. Entramos pelo navegador.
                if (url.path?.startsWith("/login") == true) {
                    Sessao.salvarToken(this@MainActivity, null)
                    view.loadUrl("file:///android_asset/entrar.html")
                    return true
                }
                return false
            }
            if (url.scheme == "file") return false
            abrirFora(url) // WhatsApp, PDFs, links externos
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (!url.startsWith(Sessao.BASE)) return
            // Mantém o login do app igual ao do site (para as notificações funcionarem).
            view.evaluateJavascript("(function(){try{return localStorage.getItem('base44_access_token')}catch(e){return null}})()") { v ->
                val token = try { JSONTokener(v).nextValue() as? String } catch (e: Exception) { null }
                if (!token.isNullOrBlank() && token != Sessao.token(this@MainActivity)) {
                    Sessao.salvarToken(this@MainActivity, token)
                }
            }
        }
    }

    private inner class Escolhedor : WebChromeClient() {
        override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
            arquivoCallback?.onReceiveValue(null)
            arquivoCallback = callback
            return try {
                @Suppress("DEPRECATION")
                startActivityForResult(params.createIntent(), PEDIDO_ARQUIVO)
                true
            } catch (e: ActivityNotFoundException) {
                arquivoCallback = null
                false
            }
        }
    }

    /** Usada pela tela de entrada (assets/entrar.html). */
    inner class Ponte {
        @JavascriptInterface
        fun entrar() = runOnUiThread { entrarPeloNavegador() }

        @JavascriptInterface
        fun sair() = runOnUiThread { this@MainActivity.sair() }
    }

    companion object {
        const val EXTRA_ABRIR = "abrir"
        private const val PEDIDO_ARQUIVO = 7
    }
}
