package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Datas
import com.leadsimoveis.app.dados.Inicio
import com.leadsimoveis.app.dados.Lead
import com.leadsimoveis.app.dados.Repo
import com.leadsimoveis.app.dados.Robo
import com.leadsimoveis.app.dados.Telefone
import com.leadsimoveis.app.dados.primeiroNome
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun roboOnline(r: Robo): Boolean {
    if (r.status?.lowercase()?.startsWith("desligado pelo") == true) return false
    val min = Datas.minutosDesde(r.ultimoContato) ?: return false
    return min < 3
}

fun problemaRobo(r: Robo): String? {
    val s = r.status?.lowercase() ?: return null
    return if (roboOnline(r) && listOf("qr", "desconectado", "falha", "sem navegador").any { s.contains(it) }) r.status else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaInicio(aoContarAvisos: (Int) -> Unit, chave: Int) {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    var dados by remember { mutableStateOf(Repo.ultimoInicio) }
    var erro by remember { mutableStateOf<String?>(null) }
    var atualizando by remember { mutableStateOf(false) }
    var faseSel by remember { mutableStateOf<String?>(null) }
    var busca by remember { mutableStateOf("") }
    var verErro by remember { mutableStateOf(false) }

    fun carregar(mostrarGiro: Boolean) {
        escopo.launch {
            if (mostrarGiro) atualizando = true
            try {
                val d = Repo.inicio()
                dados = d
                erro = null
                aoContarAvisos(d.painel.avisos)
            } catch (e: Exception) {
                if (dados == null) erro = e.message
                app.tratarErro(e)
            } finally {
                atualizando = false
            }
        }
    }

    LaunchedEffect(chave) { carregar(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            carregar(false)
        }
    }

    val d = dados
    if (d == null) {
        if (erro != null) ErroTela(erro!!) { carregar(true) } else Carregando()
        return
    }

    val termo = busca.trim().lowercase()
    val digitos = busca.filter { it.isDigit() }
    val filtrados = d.leads.filter { l ->
        (faseSel == null || l.fase == faseSel) &&
            (termo.isEmpty() || l.nome.lowercase().contains(termo) || (digitos.length >= 3 && l.telefone.contains(digitos)))
    }

    PullToRefreshBox(isRefreshing = atualizando, onRefresh = { carregar(true) }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 130.dp),
        ) {
            item {
                CabecalhoTela(
                    titulo = "Seus leads",
                    subtitulo = primeiroNome(d.nome).ifBlank { null }?.let { "Olá, $it 👋" } ?: "Olá 👋",
                ) { PilulaRobo(d.painel.robo) }
            }
            item { CartaoVerificacao(d.painel.robo) { verErro = true } }
            item { Resumo(d) }
            item {
                CampoBusca(busca, { busca = it }, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
            item { ChipsFases(d.leads, faseSel) { faseSel = it } }
            if (filtrados.isEmpty()) {
                item {
                    Vazio(
                        Icons.Rounded.Group,
                        if (d.leads.isEmpty()) "Nenhum lead ainda" else "Nada por aqui",
                        if (d.leads.isEmpty()) "Toque no + azul para cadastrar o primeiro lead." else "Nenhum lead nesta fase ou com essa busca.",
                    )
                }
            }
            items(filtrados, key = { it.id }) { lead ->
                CartaoLead(lead, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { app.ir(Tela.Lead(lead.id)) }
            }
        }
    }

    if (verErro) {
        ModalBottomSheet(onDismissRequest = { verErro = false }, containerColor = Cores.Cartao) {
            DetalheErroRobo(d.painel.robo) { verErro = false }
        }
    }
}

@Composable
fun PilulaRobo(r: Robo) {
    val online = roboOnline(r)
    val desligado = r.status?.lowercase()?.startsWith("desligado pelo") == true
    val (cor, fundo, texto) = when {
        online -> Triple(Cores.Verde, Cores.VerdeClaro, "Robô online")
        r.ultimoContato == null -> Triple(Cores.Suave, Cores.Cinza, "Sem robô")
        desligado -> Triple(Cores.Suave, Cores.Cinza, "Desligado")
        else -> Triple(Cores.Suave, Cores.Cinza, "Robô offline")
    }
    Row(
        Modifier.clip(CircleShape).background(fundo).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(cor))
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(texto, color = cor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CartaoVerificacao(r: Robo, aoVerErro: () -> Unit) {
    val online = roboOnline(r)
    val problema = problemaRobo(r)
    val falhou = r.leituraUltimaEm != null && !r.leituraOk
    val (icone, cor, titulo, texto) = when {
        r.ultimoContato == null -> Quatro(Icons.Rounded.PowerSettingsNew, Cores.Suave, "Robô ainda não conectado", "Instale e ligue o robô no PC")
        problema != null -> Quatro(Icons.Rounded.Warning, Cores.Ambar, "O robô precisa de atenção", problema)
        falhou -> Quatro(Icons.Rounded.Close, Cores.Vermelho, "Verificação das ${Datas.hora(r.leituraUltimaEm)} falhou", r.leituraResumo ?: "Toque para ver o erro")
        r.leituraUltimaEm == null -> Quatro(Icons.Rounded.Schedule, Cores.Azul, "Primeira verificação em andamento", "Lendo as conversas")
        else -> Quatro(Icons.Rounded.CheckCircle, Cores.Verde, "Verificado às ${Datas.hora(r.leituraUltimaEm)}", r.leituraResumo ?: "Deu certo")
    }
    val proxima = when {
        !online -> if (r.ultimoContato == null) "" else "Verificações paradas: robô desligado"
        problema != null || r.leituraProximaEm == null -> "Próxima: assim que o robô estiver pronto"
        (Datas.minutosDesde(r.leituraProximaEm) ?: 0) > 3 -> "Próxima verificação atrasada (era ${Datas.hora(r.leituraProximaEm)})"
        else -> "Próxima às ${Datas.hora(r.leituraProximaEm)} · ${Datas.emQuanto(r.leituraProximaEm)}"
    }
    val temErro = problema != null || falhou
    Cartao(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        aoClicar = if (temErro) aoVerErro else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(cor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = null, tint = cor)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(texto, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (temErro) {
                Text(
                    "Ver erro",
                    color = Cores.Vermelho,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(CircleShape).background(Cores.VermelhoClaro).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (proxima.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cores.Fundo).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Cores.Suave, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(proxima, fontSize = 13.sp, color = Cores.Texto)
            }
        }
    }
}

private data class Quatro(val a: ImageVector, val b: Color, val c: String, val d: String)

@Composable
fun DetalheErroRobo(r: Robo, aoFechar: () -> Unit) {
    val problema = problemaRobo(r)
    val detalhe = problema ?: r.leituraErro ?: "O robô não informou o motivo."
    val dica = when {
        detalhe.contains("qr", true) -> "No PC: clique no ícone do robô ao lado do relógio → Reconectar WhatsApp (QR Code), e leia o código com o celular."
        detalhe.contains("sem navegador", true) -> "Instale o Google Chrome no PC e ligue o robô de novo pelo ícone ao lado do relógio."
        detalhe.contains("desconectado", true) -> "O WhatsApp desconectou o PC. Se aparecer o QR Code, leia de novo."
        detalhe.contains("Não consegui ler", true) -> "Algumas conversas não puderam ser lidas. O robô tenta de novo na próxima verificação."
        else -> "O robô tenta de novo sozinho. Se o erro se repetir, abra o histórico do robô no PC."
    }
    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        Text(if (problema != null) "O robô precisa de atenção" else "A verificação falhou", style = MaterialTheme.typography.headlineSmall)
        Text("Informado em ${Datas.completa(if (problema != null) r.ultimoContato else r.leituraUltimaEm)}", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        Text(
            detalhe,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0F172A)).padding(14.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "💡 $dica",
            fontSize = 14.sp,
            color = Cores.AmbarTexto,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.AmbarClaro).padding(14.dp),
        )
        if (r.leituraProximaEm != null) {
            Spacer(Modifier.height(10.dp))
            Text("Próxima tentativa: ${Datas.curta(r.leituraProximaEm)}", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(18.dp))
        BotaoCheio("Entendi", modifier = Modifier.fillMaxWidth(), aoClicar = aoFechar)
    }
}

@Composable
private fun Resumo(d: Inicio) {
    val app = LocalApp.current
    val agendados = d.leads.count { it.fase == "agendado" }
    val cutucar = d.leads.count { it.fase == "cutucar" }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Numero("Avisos", d.painel.avisos, Cores.Azul, Modifier.weight(1f)) { app.ir(Tela.Avisos) }
        Numero("Cutucar", cutucar, Cores.Ambar, Modifier.weight(1f)) { }
        Numero("Agendados", agendados, Cores.Verde, Modifier.weight(1f)) { }
    }
}

@Composable
private fun Numero(rotulo: String, valor: Int, cor: Color, modifier: Modifier, aoClicar: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Cores.Cartao).clickable { aoClicar() }.padding(14.dp),
    ) {
        Text("$valor", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cor)
        Text(rotulo, fontSize = 12.sp, color = Cores.Suave, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CampoBusca(valor: String, aoMudar: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(Cores.Cartao).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Cores.Suave)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (valor.isEmpty()) Text("Buscar nome ou telefone", color = Cores.Suave, fontSize = 15.sp)
            BasicTextField(value = valor, onValueChange = aoMudar, singleLine = true, textStyle = TextStyle(fontSize = 15.sp, color = Cores.Texto), modifier = Modifier.fillMaxWidth())
        }
        if (valor.isNotEmpty()) {
            Icon(Icons.Rounded.Close, contentDescription = "Limpar", tint = Cores.Suave, modifier = Modifier.clip(CircleShape).clickable { aoMudar("") }.padding(4.dp))
        }
    }
}

@Composable
private fun ChipsFases(leads: List<Lead>, selecionada: String?, aoEscolher: (String?) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Chip("Todos", leads.size, selecionada == null, Cores.Texto) { aoEscolher(null) } }
        items(FASES, key = { it.id }) { f ->
            Chip(f.nome, leads.count { it.fase == f.id }, selecionada == f.id, f.cor) { aoEscolher(if (selecionada == f.id) null else f.id) }
        }
    }
}

@Composable
private fun Chip(texto: String, numero: Int, ativo: Boolean, cor: Color, aoClicar: () -> Unit) {
    Row(
        Modifier.clip(CircleShape)
            .background(if (ativo) cor else Cores.Cartao)
            .border(1.dp, if (ativo) cor else Cores.Linha, CircleShape)
            .clickable { aoClicar() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!ativo && texto != "Todos") {
            Box(Modifier.size(8.dp).clip(CircleShape).background(cor))
            Spacer(Modifier.width(6.dp))
        }
        Text(texto, color = if (ativo) Cores.SobreCor else Cores.Texto, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        Text("$numero", color = if (ativo) Cores.SobreCor.copy(alpha = 0.8f) else Cores.Suave, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun CartaoLead(lead: Lead, modifier: Modifier = Modifier, aoClicar: () -> Unit) {
    val f = fase(lead.fase)
    Cartao(modifier = modifier, aoClicar = aoClicar, espaco = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(lead.nome, f.cor, f.fundo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(lead.nome, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(Telefone.formatar(lead.telefone), lead.regiaoNome).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            EtiquetaFase(lead.fase)
        }
        if (lead.fase == "agendado" && lead.agendamentoEm != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(Cores.VerdeClaro).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Event, contentDescription = null, tint = Cores.Verde, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Visita ${Datas.curta(lead.agendamentoEm)}", color = Cores.VerdeTexto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (lead.ultimaMsgEm != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (lead.ultimaMsgDe == "eu") "Você: " else "Cliente: ") + (lead.ultimaMsgTexto ?: "mensagem"),
                    fontSize = 13.sp,
                    color = Cores.Suave,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(Datas.relativo(lead.ultimaMsgEm), fontSize = 12.sp, color = Cores.Suave)
            }
        }
    }
}
