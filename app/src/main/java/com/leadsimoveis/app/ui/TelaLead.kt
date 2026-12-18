package com.leadsimoveis.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.LeadDetalhe
import com.leadsimoveis.app.dados.Repo
import com.leadsimoveis.app.dados.Telefone
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLead(id: String) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var dados by remember { mutableStateOf<LeadDetalhe?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var recarregar by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var escolherFase by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var agendarEm by remember { mutableStateOf<LocalDateTime?>(null) }
    var abrirGrupo by remember { mutableStateOf(false) }

    LaunchedEffect(id, recarregar) {
        try {
            dados = Repo.lead(id)
            erro = null
        } catch (e: Exception) {
            if (dados == null) erro = e.message
            app.tratarErro(e)
        }
    }

    fun executar(sucesso: String, bloco: suspend () -> Unit) {
        if (ocupado) return
        escopo.launch {
            ocupado = true
            try {
                bloco()
                app.mostrar(sucesso)
                recarregar++
            } catch (e: Exception) {
                app.tratarErro(e)
            } finally {
                ocupado = false
            }
        }
    }

    fun escolherDataHora() {
        val agora = ZonedDateTime.now(Datas.zona)
        DatePickerDialog(ctx, { _, ano, mes, dia ->
            TimePickerDialog(ctx, { _, hora, minuto ->
                agendarEm = LocalDateTime.of(ano, mes + 1, dia, hora, minuto)
            }, 10, 0, true).show()
        }, agora.year, agora.monthValue - 1, agora.dayOfMonth).show()
    }

    Column(Modifier.fillMaxSize()) {
        BarraVoltar(titulo = dados?.lead?.nome ?: "Lead", aoVoltar = { app.voltar() }) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Editar") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = {
                        menu = false
                        app.ir(Tela.FormLead(id))
                    })
                    DropdownMenuItem(text = { Text("Excluir", color = Cores.Vermelho) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = Cores.Vermelho) }, onClick = {
                        menu = false
                        confirmarExclusao = true
                    })
                }
            }
        }

        val d = dados
        if (d == null) {
            if (erro != null) ErroTela(erro!!) { recarregar++ } else Carregando()
        } else {
        val l = d.lead
        val f = fase(l.fase)

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Cartao {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(l.nome, f.cor, f.fundo, tamanho = 60.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.nome, style = MaterialTheme.typography.headlineSmall)
                            Text(Telefone.formatar(l.telefone), style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EtiquetaFase(l.fase)
                        if (l.faseDesde != null) {
                            Spacer(Modifier.width(8.dp))
                            Text("desde ${Datas.curta(l.faseDesde)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BotaoRedondo(Icons.Rounded.Chat, "WhatsApp", Color.White, Cores.WhatsApp) {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${l.telefone}")))
                        }
                        BotaoRedondo(Icons.Rounded.TouchApp, "Cutucar", Cores.Ambar, Cores.AmbarClaro, !ocupado) {
                            executar("Cutucada na fila. O robô envia em instantes.") { Repo.acaoLead(id, "cutucar") }
                        }
                        BotaoRedondo(Icons.Rounded.CardGiftcard, "Proposta", Cores.Violeta, Cores.VioletaClaro, !ocupado) {
                            executar("Proposta na fila. O robô envia em instantes.") { Repo.acaoLead(id, "oportunidade") }
                        }
                        BotaoRedondo(Icons.Rounded.Event, if (l.fase == "agendado") "Reagendar" else "Agendar", Cores.Verde, Cores.VerdeClaro, !ocupado) {
                            escolherDataHora()
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    BotaoContorno("📋  Solicitar dados", Cores.Azul, Modifier.fillMaxWidth(), !ocupado) {
                        executar("Pedido de dados na fila. O robô envia em instantes.") { Repo.acaoLead(id, "solicitar_dados") }
                    }
                }
            }

            if (l.fase == "agendado") {
                item {
                    Cartao {
                        Text("Visita marcada", style = MaterialTheme.typography.titleMedium)
                        Text(Datas.comDiaSemana(l.agendamentoEm), color = Cores.Verde, fontWeight = FontWeight.SemiBold)
                        if (!l.agendamentoObs.isNullOrBlank()) Text(l.agendamentoObs, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotaoCheio("Compareceu", Cores.Verde, Modifier.weight(1f), !ocupado) {
                                executar("Marcado: compareceu. Lead finalizado!") { Repo.acaoLead(id, "compareceu") }
                            }
                            BotaoCheio("Não veio", Cores.Vermelho, Modifier.weight(1f), !ocupado) {
                                executar("Marcado: não compareceu. A mensagem de reagendamento foi para a fila.") { Repo.acaoLead(id, "nao_compareceu") }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        BotaoContorno("👥  Enviar agendamento para o grupo", Cores.Azul, Modifier.fillMaxWidth(), !ocupado) { abrirGrupo = true }
                    }
                }
            }

            item {
                Cartao(aoClicar = { escolherFase = true }, espaco = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Cores.AzulClaro), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Cores.Azul)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Mudar fase manualmente", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Cores.Suave)
                    }
                }
            }

            item {
                Cartao {
                    TituloSecao("Última mensagem")
                    Spacer(Modifier.height(10.dp))
                    if (l.ultimaMsgEm == null) {
                        Text("O robô ainda não leu essa conversa.", style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
                    } else {
                        val minha = l.ultimaMsgDe == "eu"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (minha) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.clip(RoundedCornerShape(18.dp)).background(if (minha) Cores.BalaoMeu else Cores.Fundo).padding(12.dp),
                            ) {
                                val audio = l.ultimaMsgAudioUrl
                                if (audio != null) {
                                    PlayerAudio(audio, l.ultimaMsgAudioDuracao)
                                } else {
                                    Text(l.ultimaMsgTexto ?: "(mídia)", fontSize = 15.sp)
                                }
                                Text("${if (minha) "Você" else "Cliente"} · ${Datas.curta(l.ultimaMsgEm)}", fontSize = 11.sp, color = Cores.Suave)
                            }
                        }
                    }
                }
            }

            item {
                Cartao {
                    TituloSecao("Dados")
                    Spacer(Modifier.height(4.dp))
                    LinhaInfo("Origem", if (l.origem == "trafego") "Tráfego pago" else "Orgânico")
                    if (l.origem == "trafego") LinhaInfo("Campanha", l.campanhaNome)
                    LinhaInfo("Região", l.regiaoNome)
                    LinhaInfo("Cadastrado", Datas.curta(l.criadoEm))
                    LinhaInfo("Primeiro contato", l.primeiroContatoEm?.let { Datas.curta(it) })
                    LinhaInfo("Cutucado", l.cutucadoEm?.let { Datas.curta(it) })
                    LinhaInfo("Proposta enviada", l.oportunidadeEnviadaEm?.let { Datas.curta(it) })
                    LinhaInfo("Dados solicitados", l.dadosSolicitadosEm?.let { Datas.curta(it) })
                    if (!l.observacoes.isNullOrBlank()) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Cores.Linha)
                        Text(l.observacoes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Cartao {
                    TituloSecao("Histórico")
                    Spacer(Modifier.height(8.dp))
                    val eventos = (d.envios.map { Triple(it.criadoEm, tipoEnvio(it.tipo), "${statusEnvio(it.status)} · ${it.texto}") } +
                        d.avisos.map { Triple(it.criadaEm, it.titulo, it.acaoTomada?.let { a -> "Ação: $a" } ?: it.mensagem) })
                        .sortedByDescending { Datas.ler(it.first) }
                    if (eventos.isEmpty()) Text("Nada por aqui ainda.", color = Cores.Suave, fontSize = 14.sp)
                    eventos.forEach { (quando, titulo, texto) ->
                        Row(Modifier.padding(vertical = 8.dp)) {
                            Box(Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(Cores.Azul))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(titulo, style = MaterialTheme.typography.titleSmall)
                                if (texto.isNotBlank()) Text(texto, fontSize = 13.sp, color = Cores.Suave, maxLines = 3)
                                Text(Datas.curta(quando), fontSize = 11.sp, color = Cores.Suave)
                            }
                        }
                    }
                }
            }
        }

        if (escolherFase) {
            ModalBottomSheet(onDismissRequest = { escolherFase = false }, containerColor = Cores.Cartao) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                    Text("Mudar fase", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    FASES.forEach { fx ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (fx.id == l.fase) fx.fundo else Color.Transparent)
                                .clickable {
                                    escolherFase = false
                                    if (fx.id != l.fase) executar("Fase alterada para ${fx.nome}") { Repo.mudarFase(id, fx.id) }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(fx.cor))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(fx.nome, style = MaterialTheme.typography.titleSmall)
                                Text(fx.descricao, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        if (abrirGrupo) {
            FolhaGrupoAgendamento(id, aoFechar = { abrirGrupo = false }, aoEnviar = { abrirGrupo = false; recarregar++ })
        }

        if (confirmarExclusao) {
            AlertDialog(
                onDismissRequest = { confirmarExclusao = false },
                containerColor = Cores.Cartao,
                title = { Text("Excluir ${l.nome}?") },
                text = { Text("O lead sai do funil e os envios que ainda estão na fila são cancelados.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmarExclusao = false
                        escopo.launch {
                            try {
                                Repo.excluirLead(id)
                                app.mostrar("Lead excluído")
                                app.voltar()
                            } catch (e: Exception) {
                                app.tratarErro(e)
                            }
                        }
                    }) { Text("Excluir", color = Cores.Vermelho, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } },
            )
        }

        val quando = agendarEm
        if (quando != null) {
            var obs by remember { mutableStateOf(l.agendamentoObs ?: "") }
            AlertDialog(
                onDismissRequest = { agendarEm = null },
                containerColor = Cores.Cartao,
                title = { Text("Agendar visita") },
                text = {
                    Column {
                        Text(Datas.comDiaSemana(quando.atZone(Datas.zona).toInstant().toString()), fontWeight = FontWeight.SemiBold, color = Cores.Verde)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(value = obs, onValueChange = { obs = it }, label = { Text("Observação (opcional)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text("Depois do horário, o app pergunta se ${l.nome.split(" ").first()} compareceu.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val iso = quando.atZone(Datas.zona).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX"))
                        agendarEm = null
                        executar("Visita agendada") { Repo.agendar(id, iso, obs) }
                    }) { Text("Agendar", fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { agendarEm = null }) { Text("Cancelar") } },
            )
        }
        }
    }
}

fun tipoEnvio(t: String) = when (t) {
    "cutucar" -> "Cutucada"
    "oportunidade" -> "Proposta"
    "reagendamento" -> "Senti sua falta"
    "solicitar_dados" -> "Solicitar dados"
    else -> "Mensagem"
}

fun statusEnvio(s: String) = when (s) {
    "pendente" -> "Na fila"
    "enviando" -> "Enviando"
    "enviado" -> "Enviado"
    "erro" -> "Erro"
    "cancelado" -> "Cancelado"
    else -> s
}
