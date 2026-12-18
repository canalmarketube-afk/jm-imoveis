package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.Envio
import com.leadsimoveis.app.dados.Fila
import com.leadsimoveis.app.dados.Repo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaFila() {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    var dados by remember { mutableStateOf<Fila?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    var atualizando by remember { mutableStateOf(false) }
    var mostrarEnviados by remember { mutableStateOf(false) }
    var recarregar by remember { mutableIntStateOf(0) }
    var ocupado by remember { mutableStateOf<String?>(null) }

    fun carregar(giro: Boolean) {
        escopo.launch {
            if (giro) atualizando = true
            try {
                dados = Repo.fila()
                erro = null
            } catch (e: Exception) {
                if (dados == null) erro = e.message
                app.tratarErro(e)
            } finally {
                atualizando = false
            }
        }
    }
    LaunchedEffect(recarregar) { carregar(false) }

    fun agir(e: Envio, acao: String, msg: String) {
        if (ocupado != null) return
        escopo.launch {
            ocupado = e.id
            try {
                Repo.acaoFila(e.id, acao)
                app.mostrar(msg)
                carregar(false)
            } catch (ex: Exception) {
                app.tratarErro(ex)
            } finally {
                ocupado = null
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        CabecalhoTela("Fila de envio", "Mensagens que o robô vai mandar")
        val d = dados
        when {
            d == null && erro != null -> ErroTela(erro!!) { recarregar++ }
            d == null -> Carregando()
            else -> {
                val visiveis = d.itens.filter { mostrarEnviados || it.status != "enviado" }
                PullToRefreshBox(isRefreshing = atualizando, onRefresh = { carregar(true) }, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 130.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Cartao {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text("${d.enviadosHoje}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Cores.Azul)
                                    Text(" de ${d.limiteDia} enviadas hoje", color = Cores.Suave, modifier = Modifier.padding(bottom = 5.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { (d.enviadosHoje.toFloat() / d.limiteDia.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                    color = Cores.Azul,
                                    trackColor = Cores.AzulClaro,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("O robô envia das 8h às 21h, com intervalo entre uma mensagem e outra para parecer natural.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Mostrar já enviadas", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                Switch(
                                    checked = mostrarEnviados,
                                    onCheckedChange = { mostrarEnviados = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = Cores.Azul),
                                )
                            }
                        }
                        if (visiveis.isEmpty()) {
                            item { Vazio(Icons.Rounded.Schedule, "Fila vazia", "Quando você cutucar ou mandar proposta, a mensagem aparece aqui até o robô enviar.") }
                        }
                        items(visiveis, key = { it.id }) { e ->
                            CartaoEnvio(e, ocupado == e.id, aoAbrir = { if (e.leadId.isNotEmpty()) app.ir(Tela.Lead(e.leadId)) }, aoCancelar = {
                                agir(e, "cancelar", "Envio cancelado")
                            }, aoRepetir = { agir(e, "tentar_de_novo", "Voltou para a fila") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoEnvio(e: Envio, ocupado: Boolean, aoAbrir: () -> Unit, aoCancelar: () -> Unit, aoRepetir: () -> Unit) {
    val (cor, fundo) = when (e.status) {
        "pendente" -> Cores.Azul to Cores.AzulClaro
        "enviando" -> Cores.Ambar to Cores.AmbarClaro
        "enviado" -> Cores.Verde to Cores.VerdeClaro
        "erro" -> Cores.Vermelho to Cores.VermelhoClaro
        else -> Cores.Suave to Cores.Fundo
    }
    Cartao(aoClicar = aoAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.leadNome.ifBlank { "Lead" }, style = MaterialTheme.typography.titleSmall)
                Text("${tipoEnvio(e.tipo)} · ${Datas.curta(e.enviadoEm ?: e.criadoEm)}", style = MaterialTheme.typography.bodySmall)
            }
            Etiqueta(statusEnvio(e.status), cor, fundo)
        }
        Spacer(Modifier.height(10.dp))
        if (e.enviarComo != "texto") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Cores.VerdeTexto, modifier = Modifier.padding(end = 4.dp))
                Text(
                    if (e.enviarComo == "audio") "Vai como áudio gravado" else "Áudio gravado + texto",
                    fontSize = 13.sp,
                    color = Cores.VerdeTexto,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (e.enviarComo != "audio") {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.Fundo).padding(12.dp)) {
                Text(e.texto, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        if (e.arquivoNome != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = Cores.Suave, modifier = Modifier.padding(end = 4.dp))
                Text(e.arquivoNome, fontSize = 13.sp, color = Cores.Suave, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (e.status == "erro" && !e.erro.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(e.erro, fontSize = 13.sp, color = Cores.Vermelho)
        }
        if (e.status == "pendente" || e.status == "erro" || e.status == "cancelado") {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (e.status == "pendente") {
                    BotaoContorno("Cancelar envio", Cores.Vermelho, Modifier.fillMaxWidth(), !ocupado, aoCancelar)
                } else {
                    BotaoCheio("Tentar de novo", Cores.Azul, Modifier.fillMaxWidth(), !ocupado, aoRepetir)
                }
            }
        }
        Spacer(Modifier.width(0.dp))
    }
}
