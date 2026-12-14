package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Aviso
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.Repo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAvisos(aoContarAvisos: (Int) -> Unit) {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    var historico by remember { mutableStateOf(false) }
    var itens by remember { mutableStateOf<List<Aviso>?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    var atualizando by remember { mutableStateOf(false) }
    var verificando by remember { mutableStateOf(false) }
    var recarregar by remember { mutableIntStateOf(0) }
    val ocupados = remember { mutableStateListOf<String>() }

    fun carregar(giro: Boolean) {
        escopo.launch {
            if (giro) atualizando = true
            try {
                val lista = Repo.avisos(historico)
                itens = lista
                erro = null
                if (!historico) aoContarAvisos(lista.size)
            } catch (e: Exception) {
                if (itens == null) erro = e.message
                app.tratarErro(e)
            } finally {
                atualizando = false
            }
        }
    }

    LaunchedEffect(historico, recarregar) {
        itens = null
        carregar(false)
    }

    fun agir(a: Aviso, acao: String, sucesso: String) {
        if (a.id in ocupados) return
        escopo.launch {
            ocupados.add(a.id)
            try {
                Repo.acaoAviso(a.id, acao)
                app.mostrar(sucesso)
                val resto = itens.orEmpty().filter { it.id != a.id }
                itens = resto
                if (!historico) aoContarAvisos(resto.size)
            } catch (e: Exception) {
                app.tratarErro(e)
            } finally {
                ocupados.remove(a.id)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        CabecalhoTela("Avisos", "O que precisa de você") {
            IconButton(
                enabled = !verificando,
                onClick = {
                    escopo.launch {
                        verificando = true
                        try {
                            val n = Repo.verificarAgora()
                            app.mostrar(if (n > 0) "$n aviso(s) novo(s)" else "Tudo em dia, nada novo.")
                            recarregar++
                        } catch (e: Exception) {
                            app.tratarErro(e)
                        } finally {
                            verificando = false
                        }
                    }
                },
            ) { Icon(Icons.Rounded.Refresh, contentDescription = "Verificar prazos agora", tint = Cores.Azul) }
        }

        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(CircleShape).background(Cores.Cartao).padding(4.dp),
        ) {
            Aba("Abertos", !historico, Modifier.weight(1f)) { historico = false }
            Aba("Histórico", historico, Modifier.weight(1f)) { historico = true }
        }

        val lista = itens
        when {
            lista == null && erro != null -> ErroTela(erro!!) { recarregar++ }
            lista == null -> Carregando()
            else -> PullToRefreshBox(isRefreshing = atualizando, onRefresh = { carregar(true) }, modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 130.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (lista.isEmpty()) {
                        item {
                            Vazio(
                                Icons.Rounded.NotificationsNone,
                                if (historico) "Sem histórico" else "Tudo em dia 🎉",
                                if (historico) "Os avisos resolvidos aparecem aqui." else "Quando um lead precisar de cutucada, proposta ou confirmação de visita, aparece aqui.",
                            )
                        }
                    }
                    items(lista, key = { it.id }) { a ->
                        CartaoAviso(a, ocupado = a.id in ocupados, historico = historico, aoAbrir = { if (a.leadId.isNotEmpty()) app.ir(Tela.Lead(a.leadId)) }) { acao, msg ->
                            agir(a, acao, msg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Aba(texto: String, ativo: Boolean, modifier: Modifier, aoClicar: () -> Unit) {
    Box(
        modifier.height(40.dp).clip(CircleShape).background(if (ativo) Cores.Texto else Color.Transparent).clickable { aoClicar() },
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = if (ativo) Cores.SobreCor else Cores.Suave, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
}

private data class EstiloAviso(val icone: ImageVector, val cor: Color, val fundo: Color)

private fun estilo(tipo: String) = when (tipo) {
    "cutucar" -> EstiloAviso(Icons.Rounded.TouchApp, Cores.Ambar, Cores.AmbarClaro)
    "oportunidade" -> EstiloAviso(Icons.Rounded.CardGiftcard, Cores.Violeta, Cores.VioletaClaro)
    "comparecimento" -> EstiloAviso(Icons.Rounded.Event, Cores.Verde, Cores.VerdeClaro)
    "numero_novo" -> EstiloAviso(Icons.Rounded.PersonAdd, Cores.WhatsApp, Cores.VerdeClaro)
    "nome_sugerido" -> EstiloAviso(Icons.Rounded.Badge, Cores.Violeta, Cores.VioletaClaro)
    else -> EstiloAviso(Icons.Rounded.Info, Cores.Azul, Cores.AzulClaro)
}

@Composable
private fun CartaoAviso(a: Aviso, ocupado: Boolean, historico: Boolean, aoAbrir: () -> Unit, aoAgir: (String, String) -> Unit) {
    val app = LocalApp.current
    val e = estilo(a.tipo)
    Cartao(aoClicar = aoAbrir) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(e.fundo), contentAlignment = Alignment.Center) {
                Icon(e.icone, contentDescription = null, tint = e.cor)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.titulo, style = MaterialTheme.typography.titleSmall)
                if (a.mensagem.isNotBlank()) Text(a.mensagem, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                Spacer(Modifier.height(2.dp))
                Text(Datas.curta(a.criadaEm), fontSize = 11.sp, color = Cores.Suave)
            }
        }
        if (historico) {
            val txt = when {
                a.tipo == "aviso" -> "Visto"
                a.status == "ignorada" -> "Ignorado"
                else -> a.acaoTomada?.takeIf { it != "ignorada" } ?: "Resolvido"
            }
            Spacer(Modifier.height(10.dp))
            Etiqueta(txt, Cores.Suave, Cores.Fundo)
        } else {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (a.tipo) {
                "cutucar" -> {
                    BotaoCheio("Cutucar agora", Cores.Ambar, Modifier.weight(1f), !ocupado) { aoAgir("cutucar", "Cutucada na fila. O robô envia em instantes.") }
                    BotaoContorno("Ignorar", modifier = Modifier.weight(0.6f), habilitado = !ocupado) { aoAgir("ignorar", "Aviso ignorado") }
                }
                "oportunidade" -> {
                    BotaoCheio("Enviar proposta", Cores.Violeta, Modifier.weight(1f), !ocupado) { aoAgir("oportunidade", "Proposta na fila. O robô envia em instantes.") }
                    BotaoContorno("Ignorar", modifier = Modifier.weight(0.6f), habilitado = !ocupado) { aoAgir("ignorar", "Aviso ignorado") }
                }
                "nome_sugerido" -> {
                    BotaoCheio("Usar esse nome", Cores.Verde, Modifier.weight(1f), !ocupado) { aoAgir("usar_nome", "Nome salvo no lead.") }
                    BotaoContorno("Não", modifier = Modifier.weight(0.6f), habilitado = !ocupado) { aoAgir("ignorar", "Certo, o lead continua sem nome.") }
                }
                "numero_novo" -> {
                    BotaoCheio("Sim", Cores.Verde, Modifier.weight(1f), !ocupado) {
                        app.ir(Tela.FormLead(null, a.telefone.ifBlank { null }, a.nome.ifBlank { null }))
                    }
                    BotaoContorno("Não", modifier = Modifier.weight(1f), habilitado = !ocupado) {
                        aoAgir("nao_lead", "Certo, não vou perguntar mais sobre esse número.")
                    }
                }
                "comparecimento" -> {
                    BotaoCheio("Compareceu", Cores.Verde, Modifier.weight(1f), !ocupado) { aoAgir("compareceu", "Lead finalizado!") }
                    BotaoCheio("Não veio", Cores.Vermelho, Modifier.weight(1f), !ocupado) { aoAgir("nao_compareceu", "A mensagem \"senti sua falta\" foi para a fila.") }
                }
                else -> BotaoContorno("Ok, entendi", modifier = Modifier.fillMaxWidth(), habilitado = !ocupado) { aoAgir("ignorar", "Aviso marcado como visto") }
            }
        }
        }
    }
}
