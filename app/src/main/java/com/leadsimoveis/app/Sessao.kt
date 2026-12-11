package com.leadsimoveis.app

import android.content.Context
import java.util.UUID

/** Endereço do sistema e dados guardados no celular (login e notificações já mostradas). */
object Sessao {
    const val BASE = "https://leads-imoveis-8590c6c8.base44.app"
    const val HOST = "leads-imoveis-8590c6c8.base44.app"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    fun token(ctx: Context): String? = prefs(ctx).getString("token", null)

    fun salvarToken(ctx: Context, token: String?) {
        prefs(ctx).edit().putString("token", token).apply()
    }

    fun novoEstado(ctx: Context): String {
        val estado = UUID.randomUUID().toString()
        prefs(ctx).edit().putString("estado", estado).apply()
        return estado
    }

    fun estadoValido(ctx: Context, estado: String?): Boolean {
        val salvo = prefs(ctx).getString("estado", null)
        return estado != null && salvo != null && estado == salvo
    }

    fun limparEstado(ctx: Context) = prefs(ctx).edit().remove("estado").apply()

    fun vistas(ctx: Context): MutableSet<String> = HashSet(prefs(ctx).getStringSet("vistas", emptySet()) ?: emptySet())

    fun salvarVistas(ctx: Context, ids: Set<String>) {
        prefs(ctx).edit().putStringSet("vistas", HashSet(ids)).apply()
    }

    fun avisouLogin(ctx: Context): Boolean = prefs(ctx).getBoolean("avisou_login", false)

    fun marcarAvisouLogin(ctx: Context, valor: Boolean) = prefs(ctx).edit().putBoolean("avisou_login", valor).apply()
}
