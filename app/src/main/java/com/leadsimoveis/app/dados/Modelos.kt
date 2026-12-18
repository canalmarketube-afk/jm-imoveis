package com.leadsimoveis.app.dados

import org.json.JSONArray
import org.json.JSONObject

// ---------- ajudas para ler JSON ----------
fun JSONObject.s(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() && it != "null" }
fun JSONObject.n(k: String): Int = if (isNull(k)) 0 else optDouble(k, 0.0).toInt()
fun JSONObject.d(k: String): Double = if (isNull(k)) 0.0 else optDouble(k, 0.0)
fun JSONObject.b(k: String, padrao: Boolean = true): Boolean = if (isNull(k)) padrao else optBoolean(k, padrao)
fun JSONObject.lista(k: String): List<JSONObject> {
    val a: JSONArray = optJSONArray(k) ?: return emptyList()
    return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
}

// ---------- modelos ----------
data class Lead(
    val id: String,
    val nome: String,
    val telefone: String,
    val origem: String,
    val campanhaId: String?,
    val campanhaNome: String?,
    val regiaoId: String?,
    val regiaoNome: String?,
    val fase: String,
    val faseDesde: String?,
    val ultimaMsgEm: String?,
    val ultimaMsgDe: String?,
    val ultimaMsgTexto: String?,
    /** Link temporário do áudio da última mensagem (vem só na tela do lead). */
    val ultimaMsgAudioUrl: String? = null,
    val ultimaMsgAudioDuracao: Int = 0,
    val agendamentoEm: String?,
    val agendamentoObs: String?,
    val observacoes: String?,
    val primeiroContatoEm: String?,
    val cutucadoEm: String?,
    val oportunidadeEnviadaEm: String?,
    val dadosSolicitadosEm: String?,
    val criadoEm: String?,
) {
    companion object {
        fun de(o: JSONObject) = Lead(
            id = o.s("id") ?: "",
            nome = o.s("nome") ?: "Sem nome",
            telefone = o.s("telefone") ?: "",
            origem = o.s("origem") ?: "organico",
            campanhaId = o.s("campanha_id"),
            campanhaNome = o.s("campanha_nome"),
            regiaoId = o.s("regiao_id"),
            regiaoNome = o.s("regiao_nome"),
            fase = o.s("fase") ?: "pendente",
            faseDesde = o.s("fase_desde"),
            ultimaMsgEm = o.s("ultima_msg_em"),
            ultimaMsgDe = o.s("ultima_msg_de"),
            ultimaMsgTexto = o.s("ultima_msg_texto"),
            ultimaMsgAudioUrl = o.s("ultima_msg_audio_url"),
            ultimaMsgAudioDuracao = o.n("ultima_msg_audio_duracao"),
            agendamentoEm = o.s("agendamento_em"),
            agendamentoObs = o.s("agendamento_obs"),
            observacoes = o.s("observacoes"),
            primeiroContatoEm = o.s("primeiro_contato_em"),
            cutucadoEm = o.s("cutucado_em"),
            oportunidadeEnviadaEm = o.s("oportunidade_enviada_em"),
            dadosSolicitadosEm = o.s("dados_solicitados_em"),
            criadoEm = o.s("created_date"),
        )
    }
}

data class Opcao(val id: String, val nome: String, val ativa: Boolean = true)

data class Robo(
    val ultimoContato: String?,
    val status: String?,
    val leituraUltimaEm: String?,
    val leituraProximaEm: String?,
    val leituraOk: Boolean,
    val leituraResumo: String?,
    val leituraErro: String?,
    val limiteDia: Int,
) {
    companion object {
        fun de(c: JSONObject) = Robo(
            ultimoContato = c.s("robo_ultimo_contato"),
            status = c.s("robo_status"),
            leituraUltimaEm = c.s("leitura_ultima_em"),
            leituraProximaEm = c.s("leitura_proxima_em"),
            leituraOk = c.b("leitura_ok", true),
            leituraResumo = c.s("leitura_resumo"),
            leituraErro = c.s("leitura_erro"),
            limiteDia = c.n("limite_envios_dia").takeIf { it > 0 } ?: 40,
        )
    }
}

data class Painel(val robo: Robo, val naFila: Int, val enviadosHoje: Int, val comErro: Int, val avisos: Int) {
    companion object {
        fun de(o: JSONObject) = Painel(
            robo = Robo.de(o.optJSONObject("config") ?: JSONObject()),
            naFila = o.n("naFila"),
            enviadosHoje = o.n("enviadosHoje"),
            comErro = o.n("comErro"),
            avisos = o.n("notificacoes"),
        )
    }
}

data class Inicio(
    val email: String,
    val nome: String,
    /** "escuro", "claro" ou null (conta ainda não escolheu). */
    val tema: String?,
    val painel: Painel,
    val leads: List<Lead>,
    val campanhas: List<Opcao>,
    val regioes: List<Opcao>,
) {
    companion object {
        fun de(o: JSONObject): Inicio {
            val u = o.optJSONObject("usuario") ?: JSONObject()
            return Inicio(
                email = u.s("email") ?: "",
                nome = u.s("nome") ?: "",
                tema = u.s("tema")?.takeIf { it == "escuro" || it == "claro" },
                painel = Painel.de(o.optJSONObject("painel") ?: JSONObject()),
                leads = o.lista("leads").map { Lead.de(it) },
                campanhas = o.lista("campanhas").map { Opcao(it.s("id") ?: "", it.s("nome") ?: "", it.b("ativa")) },
                regioes = o.lista("regioes").map { Opcao(it.s("id") ?: "", it.s("nome") ?: "", it.b("ativa")) },
            )
        }
    }
}

data class Envio(
    val id: String,
    val leadId: String,
    val leadNome: String,
    val telefone: String,
    val tipo: String,
    val texto: String,
    val arquivoNome: String?,
    val status: String,
    val erro: String?,
    val criadoEm: String?,
    val enviadoEm: String?,
    /** "texto", "audio" ou "texto_audio" */
    val enviarComo: String = "texto",
) {
    companion object {
        fun de(o: JSONObject) = Envio(
            id = o.s("id") ?: "",
            leadId = o.s("lead_id") ?: "",
            leadNome = o.s("lead_nome") ?: "",
            telefone = o.s("telefone") ?: "",
            tipo = o.s("tipo") ?: "manual",
            texto = o.s("texto") ?: "",
            arquivoNome = o.s("arquivo_nome"),
            status = o.s("status") ?: "pendente",
            erro = o.s("erro"),
            criadoEm = o.s("criado_em") ?: o.s("created_date"),
            enviadoEm = o.s("enviado_em"),
            enviarComo = o.s("enviar_como") ?: "texto",
        )
    }
}

data class Aviso(
    val id: String,
    val tipo: String,
    val titulo: String,
    val mensagem: String,
    val leadId: String,
    val telefone: String,
    val nome: String,
    val status: String,
    val acaoTomada: String?,
    val criadaEm: String?,
) {
    companion object {
        fun de(o: JSONObject) = Aviso(
            id = o.s("id") ?: "",
            tipo = o.s("tipo") ?: "aviso",
            titulo = o.s("titulo") ?: "",
            mensagem = o.s("mensagem") ?: "",
            leadId = o.s("lead_id") ?: "",
            telefone = o.s("telefone") ?: "",
            nome = o.s("lead_nome") ?: "",
            status = o.s("status") ?: "aberta",
            acaoTomada = o.s("acao_tomada"),
            criadaEm = o.s("criada_em") ?: o.s("created_date"),
        )
    }
}

data class LeadDetalhe(val lead: Lead, val envios: List<Envio>, val avisos: List<Aviso>)

data class Fila(val itens: List<Envio>, val enviadosHoje: Int, val limiteDia: Int)

data class Campanha(val id: String, val nome: String, val plataforma: String, val ativa: Boolean, val leads: Int)
data class Proposta(
    val id: String,
    val regiaoId: String,
    val regiaoNome: String,
    val titulo: String,
    val texto: String,
    val ativa: Boolean,
    val temArquivo: Boolean,
    val arquivoNome: String?,
)
data class Modelo(val id: String, val chave: String, val titulo: String, val texto: String)
data class Prazos(val cutucar: Double, val oportunidade: Double, val horasVisita: Double, val limiteDia: Int, val intervaloLeitura: Int)

data class Cadastros(
    val campanhas: List<Campanha>,
    val regioes: List<Opcao>,
    val propostas: List<Proposta>,
    val modelos: List<Modelo>,
    val prazos: Prazos,
) {
    companion object {
        fun de(o: JSONObject): Cadastros {
            val c = o.optJSONObject("config") ?: JSONObject()
            return Cadastros(
                campanhas = o.lista("campanhas").map {
                    Campanha(it.s("id") ?: "", it.s("nome") ?: "", it.s("plataforma") ?: "outra", it.b("ativa"), it.n("leads"))
                },
                regioes = o.lista("regioes").map { Opcao(it.s("id") ?: "", it.s("nome") ?: "", it.b("ativa")) },
                propostas = o.lista("propostas").map {
                    Proposta(
                        it.s("id") ?: "", it.s("regiao_id") ?: "", it.s("regiao_nome") ?: "", it.s("titulo") ?: "",
                        it.s("texto") ?: "", it.b("ativa"), it.b("tem_arquivo", false), it.s("arquivo_nome"),
                    )
                },
                modelos = o.lista("modelos").map { Modelo(it.s("id") ?: "", it.s("chave") ?: "", it.s("titulo") ?: "", it.s("texto") ?: "") },
                prazos = Prazos(
                    cutucar = c.d("dias_para_cutucar").takeIf { it > 0 } ?: 1.0,
                    oportunidade = c.d("dias_para_oportunidade").takeIf { it > 0 } ?: 30.0,
                    horasVisita = c.d("horas_apos_agendamento"),
                    limiteDia = c.n("limite_envios_dia").takeIf { it > 0 } ?: 40,
                    intervaloLeitura = c.n("intervalo_leitura_min").takeIf { it > 0 } ?: 30,
                ),
            )
        }
    }
}

/** Dados para a mensagem do agendamento no grupo do WhatsApp. */
data class DadosGrupo(val campos: Map<String, String>, val opcoes: Map<String, List<String>>, val enviadoEm: String?) {
    companion object {
        val CAMPOS = listOf("data", "horario", "endereco", "nome", "telefone", "midia", "agente", "grupo")
        fun de(o: org.json.JSONObject): DadosGrupo {
            val c = o.optJSONObject("campos") ?: org.json.JSONObject()
            val op = o.optJSONObject("opcoes") ?: org.json.JSONObject()
            val opcoes = listOf("endereco", "agente", "midia", "grupo").associateWith { k ->
                val arr = op.optJSONArray(k)
                if (arr == null) emptyList() else (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
            }
            return DadosGrupo(
                campos = CAMPOS.associateWith { c.optString(it, "").let { v -> if (v == "null") "" else v } },
                opcoes = opcoes,
                enviadoEm = o.optString("enviado_em", "").takeIf { it.isNotBlank() && it != "null" },
            )
        }

        /** Igual à do site: "AGENDAMENTO DE VISITA" com uma linha em branco entre os campos. */
        fun montarMensagem(c: Map<String, String>): String {
            val rotulos = listOf("data" to "DATA", "horario" to "HORÁRIO", "endereco" to "END", "nome" to "NOME", "telefone" to "TELEFONE", "midia" to "MIDIA", "agente" to "AGENTE")
            return (listOf("AGENDAMENTO DE VISITA") + rotulos.map { (k, r) -> "$r: ${(c[k] ?: "").trim()}" }).joinToString("\n\n")
        }
    }
}
