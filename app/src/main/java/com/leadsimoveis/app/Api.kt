package com.leadsimoveis.app

import java.net.HttpURLConnection
import java.net.URL

/** Chamadas simples ao sistema com o login do usuário. */
object Api {
    data class Resposta(val codigo: Int, val corpo: String)

    fun get(caminho: String, token: String): Resposta = chamar("GET", caminho, token, null)

    fun post(caminho: String, token: String, json: String): Resposta = chamar("POST", caminho, token, json)

    private fun chamar(metodo: String, caminho: String, token: String, json: String?): Resposta {
        val con = URL(Sessao.BASE + caminho).openConnection() as HttpURLConnection
        try {
            con.requestMethod = metodo
            con.connectTimeout = 20000
            con.readTimeout = 30000
            con.setRequestProperty("Authorization", "Bearer $token")
            con.setRequestProperty("Accept", "application/json")
            if (json != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                con.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            val codigo = con.responseCode
            val stream = if (codigo in 200..299) con.inputStream else con.errorStream
            val corpo = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return Resposta(codigo, corpo)
        } finally {
            con.disconnect()
        }
    }
}
