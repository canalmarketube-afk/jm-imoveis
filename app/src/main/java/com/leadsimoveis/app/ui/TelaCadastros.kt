package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Cadastros
import com.leadsimoveis.app.dados.Campanha
import com.leadsimoveis.app.dados.Opcao
import com.leadsimoveis.app.dados.Prazos
import com.leadsimoveis.app.dados.Proposta
import com.leadsimoveis.app.dados.Repo
import kotlinx.coroutines.launch
import org.json.JSONObject

private val PLATAFORMAS = listOf(
    "facebook" to "Facebook", "instagram" to "Instagram", "google" to "Google", "tiktok" to "TikTok", "outra" to "Outra",
)

/** Carrega os cadastros e oferece uma função para salvar/excluir com aviso e recarga. */
private class EstadoCadastros {
    var dados by mutableStateOf<Cadastros?>(null)
    var erro by mutableStateOf<String?>(null)
    var recarregar by mutableIntStateOf(0)
    var ocupado by mutableStateOf(false)
}

@Composable
private fun rememberCadastros(): EstadoCadastros {
    val app = LocalApp.current
    val e = remember { EstadoCadastros() }
    LaunchedEffect(e.recarregar) {
        try {
            e.dados = Repo.cadastros()
            e.erro = null
        } catch (ex: Exception) {
            if (e.dados == null) e.erro = ex.message
            app.tratarErro(ex)
        }
    }
    return e
}

@Composable
private fun TelaBaseCadastro(titulo: String, e: EstadoCadastros, aoNovo: (() -> Unit)?, conteudo: @Composable (Cadastros) -> Unit) {
    val app = LocalApp.current
    Column(Modifier.fillMaxSize()) {
        BarraVoltar(titulo, aoVoltar = { app.voltar() }) {
            if (aoNovo != null) {
                IconButton(onClick = aoNovo) { Icon(Icons.Rounded.Add, contentDescription = "Adicionar", tint = Cores.Azul) }
            }
        }
        val d = e.dados
        when {
            d == null && e.erro != null -> ErroTela(e.erro!!) { e.recarregar++ }
            d == null -> Carregando()
            else -> conteudo(d)
        }
    }
}

// ======================= CAMPANHAS =======================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TelaCampanhas() {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    val e = rememberCadastros()
    var editando by remember { mutableStateOf<Campanha?>(null) }
    var aberto by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Campanha?>(null) }

    TelaBaseCadastro("Campanhas", e, aoNovo = { editando = null; aberto = true }) { d ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (d.campanhas.isEmpty()) {
                item { Vazio(Icons.Rounded.Campaign, "Nenhuma campanha", "Toque no + para cadastrar as campanhas de tráfego pago.") }
            }
            items(d.campanhas, key = { it.id }) { c ->
                Cartao(aoClicar = { editando = c; aberto = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.nome, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${PLATAFORMAS.firstOrNull { it.first == c.plataforma }?.second ?: c.plataforma} · ${c.leads} lead(s)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (c.ativa) Etiqueta("Ativa", Cores.Verde, Cores.VerdeClaro) else Etiqueta("Pausada", Cores.Suave, Cores.Fundo)
                    }
                }
            }
        }
    }

    if (aberto) {
        val c = editando
        var nome by remember(c) { mutableStateOf(c?.nome ?: "") }
        var plataforma by remember(c) { mutableStateOf(c?.plataforma ?: "facebook") }
        var ativa by remember(c) { mutableStateOf(c?.ativa ?: true) }
        ModalBottomSheet(
            onDismissRequest = { aberto = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Cores.Cartao,
        ) {
            FolhaForm(if (c == null) "Nova campanha" else "Editar campanha") {
                Campo("Nome da campanha", nome, { nome = it }, capitalizar = true)
                TituloSecao("Plataforma")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLATAFORMAS.forEach { (id, rotulo) ->
                        OpcaoGrande(rotulo, plataforma == id, Modifier.width(104.dp)) { plataforma = id }
                    }
                }
                LinhaSwitch("Campanha ativa", ativa) { ativa = it }
                BotaoCheio("Salvar", modifier = Modifier.fillMaxWidth(), habilitado = !e.ocupado) {
                    if (nome.isBlank()) return@BotaoCheio app.mostrar("Informe o nome da campanha.")
                    escopo.launch {
                        e.ocupado = true
                        try {
                            Repo.salvarCadastro("Campanha", c?.id, JSONObject().put("nome", nome.trim()).put("plataforma", plataforma).put("ativa", ativa))
                            app.mostrar("Campanha salva")
                            aberto = false
                            e.recarregar++
                        } catch (ex: Exception) {
                            app.tratarErro(ex)
                        } finally {
                            e.ocupado = false
                        }
                    }
                }
                if (c != null) {
                    BotaoContorno("Excluir campanha", Cores.Vermelho, Modifier.fillMaxWidth()) { aberto = false; excluir = c }
                }
            }
        }
    }

    excluir?.let { c ->
        ConfirmarExclusao("Excluir ${c.nome}?", "Os leads que vieram dela continuam cadastrados.", aoFechar = { excluir = null }) {
            escopo.launch {
                try {
                    Repo.excluirCadastro("Campanha", c.id)
                    app.mostrar("Campanha excluída")
                    e.recarregar++
                } catch (ex: Exception) {
                    app.tratarErro(ex)
                }
            }
        }
    }
}

// ======================= REGIÕES E PROPOSTAS =======================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaRegioesPropostas() {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    val e = rememberCadastros()
    var regiaoEdit by remember { mutableStateOf<Opcao?>(null) }
    var regiaoAberta by remember { mutableStateOf(false) }
    var propostaEdit by remember { mutableStateOf<Proposta?>(null) }
    var propostaRegiao by remember { mutableStateOf<Opcao?>(null) }
    var propostaAberta by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Pair<String, Pair<String, String>>?>(null) } // entidade, (id, nome)

    fun salvar(entidade: String, id: String?, dados: JSONObject, msg: String, aoTerminar: () -> Unit) {
        escopo.launch {
            e.ocupado = true
            try {
                Repo.salvarCadastro(entidade, id, dados)
                app.mostrar(msg)
                aoTerminar()
                e.recarregar++
            } catch (ex: Exception) {
                app.tratarErro(ex)
            } finally {
                e.ocupado = false
            }
        }
    }

    TelaBaseCadastro("Regiões e propostas", e, aoNovo = { regiaoEdit = null; regiaoAberta = true }) { d ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Cores.AzulClaro).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = Cores.Azul)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Cada região tem a proposta que vai na oportunidade. Para anexar imagem ou PDF, use o site no computador.",
                        fontSize = 13.sp,
                        color = Cores.AzulEscuro,
                    )
                }
            }
            if (d.regioes.isEmpty()) {
                item { Vazio(Icons.Rounded.Place, "Nenhuma região", "Toque no + para cadastrar as regiões onde você vende.") }
            }
            items(d.regioes, key = { it.id }) { r ->
                val props = d.propostas.filter { it.regiaoId == r.id }
                Cartao {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Cores.VioletaClaro), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Place, contentDescription = null, tint = Cores.Violeta)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.nome, style = MaterialTheme.typography.titleMedium)
                            if (!r.ativa) Text("Inativa", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { regiaoEdit = r; regiaoAberta = true }) { Text("Editar") }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (props.isEmpty()) {
                        Text("Sem proposta: a oportunidade não pode ser enviada para leads desta região.", fontSize = 13.sp, color = Cores.Ambar)
                    }
                    props.forEach { p ->
                        Column(
                            Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(Cores.Fundo)
                                .padding(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.titulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (p.ativa) Etiqueta("Ativa", Cores.Verde, Cores.VerdeClaro) else Etiqueta("Inativa", Cores.Suave, Cores.Cartao)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(p.texto, fontSize = 13.sp, color = Cores.Suave, maxLines = 3)
                            if (p.temArquivo) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = Cores.Suave, modifier = Modifier.size(16.dp))
                                    Text(p.arquivoNome ?: "Anexo", fontSize = 12.sp, color = Cores.Suave)
                                }
                            }
                            TextButton(onClick = { propostaEdit = p; propostaRegiao = r; propostaAberta = true }) { Text("Editar texto") }
                        }
                    }
                    TextButton(onClick = { propostaEdit = null; propostaRegiao = r; propostaAberta = true }) { Text("+ Nova proposta") }
                }
            }
        }
    }

    if (regiaoAberta) {
        val r = regiaoEdit
        var nome by remember(r) { mutableStateOf(r?.nome ?: "") }
        var ativa by remember(r) { mutableStateOf(r?.ativa ?: true) }
        ModalBottomSheet(onDismissRequest = { regiaoAberta = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Cores.Cartao) {
            FolhaForm(if (r == null) "Nova região" else "Editar região") {
                Campo("Nome da região", nome, { nome = it }, capitalizar = true)
                LinhaSwitch("Região ativa", ativa) { ativa = it }
                BotaoCheio("Salvar", modifier = Modifier.fillMaxWidth(), habilitado = !e.ocupado) {
                    if (nome.isBlank()) return@BotaoCheio app.mostrar("Informe o nome da região.")
                    salvar("Regiao", r?.id, JSONObject().put("nome", nome.trim()).put("ativa", ativa), "Região salva") { regiaoAberta = false }
                }
                if (r != null) {
                    BotaoContorno("Excluir região", Cores.Vermelho, Modifier.fillMaxWidth()) {
                        regiaoAberta = false
                        excluir = "Regiao" to (r.id to r.nome)
                    }
                }
            }
        }
    }

    if (propostaAberta) {
        val p = propostaEdit
        val r = propostaRegiao
        var titulo by remember(p) { mutableStateOf(p?.titulo ?: "") }
        var texto by remember(p) { mutableStateOf(p?.texto ?: "Olá {primeiro_nome}! ") }
        var ativa by remember(p) { mutableStateOf(p?.ativa ?: true) }
        ModalBottomSheet(onDismissRequest = { propostaAberta = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Cores.Cartao) {
            FolhaForm(if (p == null) "Nova proposta · ${r?.nome ?: ""}" else "Editar proposta") {
                Campo("Título (só para você)", titulo, { titulo = it })
                Campo("Texto da mensagem", texto, { texto = it }, linhas = 6)
                Text("Use {primeiro_nome} ou {nome} para colocar o nome do cliente.", style = MaterialTheme.typography.bodySmall)
                if (p?.temArquivo == true) Text("📎 O anexo ${p?.arquivoNome ?: ""} continua junto.", style = MaterialTheme.typography.bodySmall)
                LinhaSwitch("Proposta ativa", ativa) { ativa = it }
                BotaoCheio("Salvar", modifier = Modifier.fillMaxWidth(), habilitado = !e.ocupado && r != null) {
                    if (titulo.isBlank() || texto.isBlank()) return@BotaoCheio app.mostrar("Preencha o título e o texto.")
                    val dados = JSONObject().put("regiao_id", p?.regiaoId ?: r!!.id).put("titulo", titulo.trim()).put("texto", texto.trim()).put("ativa", ativa)
                    salvar("Proposta", p?.id, dados, "Proposta salva") { propostaAberta = false }
                }
                if (p != null) {
                    BotaoContorno("Excluir proposta", Cores.Vermelho, Modifier.fillMaxWidth()) {
                        propostaAberta = false
                        excluir = "Proposta" to (p.id to p.titulo)
                    }
                }
            }
        }
    }

    excluir?.let { (entidade, alvo) ->
        ConfirmarExclusao(
            "Excluir ${alvo.second}?",
            if (entidade == "Regiao") "Os leads desta região continuam cadastrados, mas ficam sem proposta." else "Ela deixa de ser enviada nas oportunidades.",
            aoFechar = { excluir = null },
        ) {
            escopo.launch {
                try {
                    Repo.excluirCadastro(entidade, alvo.first)
                    app.mostrar("Excluído")
                    e.recarregar++
                } catch (ex: Exception) {
                    app.tratarErro(ex)
                }
            }
        }
    }
}

// ======================= CONFIGURAÇÕES =======================

@Composable
fun TelaConfiguracoes() {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    val e = rememberCadastros()

    TelaBaseCadastro("Configurações", e, aoNovo = null) { d ->
        var cutucar by remember(d) { mutableStateOf(num(d.prazos.cutucar)) }
        var oportunidade by remember(d) { mutableStateOf(num(d.prazos.oportunidade)) }
        var horas by remember(d) { mutableStateOf(num(d.prazos.horasVisita)) }
        var limite by remember(d) { mutableStateOf(d.prazos.limiteDia.toString()) }
        var intervalo by remember(d) { mutableStateOf(d.prazos.intervaloLeitura.toString()) }
        val textos = remember(d) { d.modelos.associate { it.id to mutableStateOf(it.texto) } }

        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Cartao {
                TituloSecao("Prazos")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Campo("Dias sem resposta para cutucar", cutucar, { cutucar = it }, teclado = KeyboardType.Decimal)
                    Campo("Dias depois da cutucada para oportunidade", oportunidade, { oportunidade = it }, teclado = KeyboardType.Decimal)
                    Campo("Horas depois da visita para perguntar", horas, { horas = it }, teclado = KeyboardType.Decimal)
                    Campo("Limite de mensagens por dia", limite, { limite = it }, teclado = KeyboardType.Number)
                    Campo("Ler conversas a cada (minutos)", intervalo, { intervalo = it }, teclado = KeyboardType.Number)
                }
                Spacer(Modifier.height(12.dp))
                BotaoCheio("Salvar prazos", modifier = Modifier.fillMaxWidth(), habilitado = !e.ocupado) {
                    val p = Prazos(
                        cutucar = cutucar.replace(',', '.').toDoubleOrNull() ?: -1.0,
                        oportunidade = oportunidade.replace(',', '.').toDoubleOrNull() ?: -1.0,
                        horasVisita = horas.replace(',', '.').toDoubleOrNull() ?: -1.0,
                        limiteDia = limite.toIntOrNull() ?: -1,
                        intervaloLeitura = intervalo.toIntOrNull() ?: -1,
                    )
                    val problema = when {
                        p.cutucar !in 0.5..30.0 -> "Cutucar: use de 0,5 a 30 dias."
                        p.oportunidade !in 1.0..365.0 -> "Oportunidade: use de 1 a 365 dias."
                        p.horasVisita !in 0.0..48.0 -> "Visita: use de 0 a 48 horas."
                        p.limiteDia !in 1..200 -> "Limite por dia: use de 1 a 200."
                        p.intervaloLeitura !in 5..240 -> "Leitura: use de 5 a 240 minutos."
                        else -> null
                    }
                    if (problema != null) return@BotaoCheio app.mostrar(problema)
                    escopo.launch {
                        e.ocupado = true
                        try {
                            Repo.salvarPrazos(p)
                            app.mostrar("Prazos salvos")
                        } catch (ex: Exception) {
                            app.tratarErro(ex)
                        } finally {
                            e.ocupado = false
                        }
                    }
                }
            }

            d.modelos.forEach { m ->
                val estado = textos[m.id]
                if (estado != null) Cartao {
                    TituloSecao(
                        when (m.chave) {
                            "cutucar" -> "Mensagem da cutucada"
                            "reagendamento" -> "Mensagem \"senti sua falta\""
                            else -> m.titulo
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    Campo("Texto", estado.value, { estado.value = it }, linhas = 5)
                    Spacer(Modifier.height(6.dp))
                    Text("Use {primeiro_nome} ou {nome} para colocar o nome do cliente.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    BotaoCheio("Salvar mensagem", modifier = Modifier.fillMaxWidth(), habilitado = !e.ocupado) {
                        if (estado.value.isBlank()) return@BotaoCheio app.mostrar("Escreva a mensagem.")
                        escopo.launch {
                            e.ocupado = true
                            try {
                                Repo.salvarCadastro("ModeloMensagem", m.id, JSONObject().put("texto", estado.value.trim()))
                                app.mostrar("Mensagem salva")
                            } catch (ex: Exception) {
                                app.tratarErro(ex)
                            } finally {
                                e.ocupado = false
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

private fun num(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString().replace('.', ',')

// ======================= PEÇAS COMUNS =======================

@Composable
private fun FolhaForm(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineSmall)
        conteudo()
    }
}

@Composable
private fun LinhaSwitch(texto: String, valor: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Switch(checked = valor, onCheckedChange = aoMudar, colors = SwitchDefaults.colors(checkedTrackColor = Cores.Azul))
    }
}

@Composable
private fun ConfirmarExclusao(titulo: String, texto: String, aoFechar: () -> Unit, aoConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = aoFechar,
        containerColor = Cores.Cartao,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = { aoFechar(); aoConfirmar() }) { Text("Excluir", color = Cores.Vermelho, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}
