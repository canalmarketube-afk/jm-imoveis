package com.leadsimoveis.app.dados

import com.leadsimoveis.app.ui.TemaApp

import android.content.Context
import android.net.Uri
import com.leadsimoveis.app.Api
import com.leadsimoveis.app.Sessao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ApiErro(val codigo: Int, mensagem: String) : Exception(mensagem) {
    val semLogin get() = codigo == 401
    val semAcesso get() = codigo == 403
}

/** Conversa com a API do sistema (/api/app-celular/...). */
object Repo {
    lateinit var ctx: Context

    /** Últimos dados da tela inicial: usados também no formulário de lead. */
    @Volatile
    var ultimoInicio: Inicio? = null

    private fun tratar(r: Api.Resposta): JSONObject {
        if (r.codigo in 200..299) return if (r.corpo.isBlank()) JSONObject() else JSONObject(r.corpo)
        val msg = try { JSONObject(r.corpo).optString("error") } catch (e: Exception) { "" }
        throw ApiErro(
            r.codigo,
            when {
                r.codigo == 401 -> "Seu login expirou. Entre de novo."
                msg.isNotBlank() -> msg
                else -> "O sistema não respondeu (erro ${r.codigo}). Tente de novo."
            },
        )
    }

    private fun token(): String = Sessao.token(ctx) ?: throw ApiErro(401, "Entre na sua conta.")

    private suspend fun get(caminho: String): JSONObject = withContext(Dispatchers.IO) {
        val t = token()
        val r = try { Api.get(caminho, t) } catch (e: Exception) { throw ApiErro(0, "Sem internet. Confira a conexão e tente de novo.") }
        tratar(r)
    }

    private suspend fun post(caminho: String, corpo: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val t = token()
        val r = try { Api.post(caminho, t, corpo.toString()) } catch (e: Exception) { throw ApiErro(0, "Sem internet. Confira a conexão e tente de novo.") }
        tratar(r)
    }

    suspend fun inicio(): Inicio = Inicio.de(get("/api/app-celular/inicio")).also {
        ultimoInicio = it
        sincronizarTema(it.tema)
    }

    /** O tema salvo na conta manda: o app fica igual ao site. Conta sem escolha recebe o tema do app. */
    private suspend fun sincronizarTema(daConta: String?) {
        if (daConta != null) {
            val escuro = daConta == "escuro"
            if (escuro != TemaApp.escuro) withContext(Dispatchers.Main) { TemaApp.aplicar(ctx, escuro) }
        } else {
            try { salvarTema(TemaApp.escuro) } catch (e: Exception) { /* tenta de novo na próxima vez */ }
        }
    }

    /** Grava na conta o tema escolhido no app (o site passa a abrir igual). */
    suspend fun salvarTema(escuro: Boolean) {
        post("/api/app-celular/tema", JSONObject().put("tema", if (escuro) "escuro" else "claro"))
    }

    suspend fun lead(id: String): LeadDetalhe {
        val o = get("/api/app-celular/lead?id=" + Uri.encode(id))
        return LeadDetalhe(
            Lead.de(o.optJSONObject("lead") ?: JSONObject()),
            o.lista("envios").map { Envio.de(it) },
            o.lista("notificacoes").map { Aviso.de(it) },
        )
    }

    suspend fun salvarLead(
        id: String?, nome: String, telefone: String, origem: String, campanhaId: String?, regiaoId: String?, observacoes: String,
    ): Lead {
        val c = JSONObject()
            .put("operacao", "salvar").put("nome", nome).put("telefone", telefone).put("origem", origem)
            .put("campanha_id", campanhaId ?: JSONObject.NULL).put("regiao_id", regiaoId ?: JSONObject.NULL)
            .put("observacoes", observacoes)
        if (id != null) c.put("id", id)
        return Lead.de(post("/api/app-celular/lead", c).optJSONObject("lead") ?: JSONObject())
    }

    suspend fun excluirLead(id: String) { post("/api/app-celular/lead", JSONObject().put("operacao", "excluir").put("id", id)) }

    /** Agendamento para o grupo do WhatsApp: campos já preenchidos + opções já usadas. */
    suspend fun dadosGrupo(leadId: String): DadosGrupo =
        DadosGrupo.de(get("/api/app-celular/grupo?id=" + java.net.URLEncoder.encode(leadId, "UTF-8")))

    /** Coloca a mensagem "AGENDAMENTO DE VISITA" na fila do robô, com destino o grupo. */
    suspend fun enviarGrupo(leadId: String, campos: Map<String, String>) {
        val corpo = JSONObject().put("lead_id", leadId)
        campos.forEach { (k, v) -> corpo.put(k, v.trim()) }
        post("/api/app-celular/grupo", corpo)
    }

    suspend fun agendar(id: String, quandoIso: String, obs: String) {
        post("/api/app-celular/lead", JSONObject().put("operacao", "agendar").put("id", id).put("agendamento_em", quandoIso).put("obs", obs))
    }

    suspend fun mudarFase(id: String, fase: String) {
        post("/api/app-celular/lead", JSONObject().put("operacao", "fase").put("id", id).put("fase", fase))
    }

    suspend fun acaoLead(id: String, acao: String) {
        post("/api/app-celular/lead", JSONObject().put("operacao", "acao").put("id", id).put("acao", acao))
    }

    suspend fun avisos(historico: Boolean): List<Aviso> =
        get("/api/app-celular/notificacoes?status=" + if (historico) "historico" else "aberta").lista("itens").map { Aviso.de(it) }

    suspend fun acaoAviso(id: String, acao: String) {
        post("/api/app-celular/acao", JSONObject().put("id", id).put("acao", acao))
    }

    suspend fun fila(): Fila {
        val o = get("/api/app-celular/fila")
        return Fila(o.lista("itens").map { Envio.de(it) }, o.n("enviados_hoje"), o.n("limite_dia").takeIf { it > 0 } ?: 40)
    }

    suspend fun acaoFila(id: String, acao: String) {
        post("/api/app-celular/fila", JSONObject().put("id", id).put("acao", acao))
    }

    suspend fun cadastros(): Cadastros = Cadastros.de(get("/api/app-celular/cadastros"))

    suspend fun salvarCadastro(entidade: String, id: String?, dados: JSONObject) {
        val c = JSONObject().put("operacao", "salvar").put("entidade", entidade).put("dados", dados)
        if (id != null) c.put("id", id)
        post("/api/app-celular/cadastros", c)
    }

    suspend fun excluirCadastro(entidade: String, id: String) {
        post("/api/app-celular/cadastros", JSONObject().put("operacao", "excluir").put("entidade", entidade).put("id", id))
    }

    suspend fun salvarPrazos(p: Prazos) {
        post(
            "/api/app-celular/cadastros",
            JSONObject().put("operacao", "config")
                .put("dias_para_cutucar", p.cutucar).put("dias_para_oportunidade", p.oportunidade)
                .put("horas_apos_agendamento", p.horasVisita).put("limite_envios_dia", p.limiteDia)
                .put("intervalo_leitura_min", p.intervaloLeitura),
        )
    }

    /** Aplica as regras agora; devolve quantos avisos novos surgiram. */
    suspend fun verificarAgora(): Int = post("/api/app-celular/cadastros", JSONObject().put("operacao", "verificar")).n("novas")
}
