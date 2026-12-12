package com.leadsimoveis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leadsimoveis.app.dados.Lead
import com.leadsimoveis.app.dados.Opcao
import com.leadsimoveis.app.dados.Repo
import com.leadsimoveis.app.dados.Telefone
import kotlinx.coroutines.launch

@Composable
fun TelaFormLead(id: String?, telefoneInicial: String? = null, nomeInicial: String? = null, aoSalvar: (Lead) -> Unit) {
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    var nome by remember { mutableStateOf(nomeInicial ?: "") }
    var telefone by remember { mutableStateOf(telefoneInicial?.let { Telefone.formatar(it) } ?: "") }
    var origem by remember { mutableStateOf("organico") }
    var campanhaId by remember { mutableStateOf<String?>(null) }
    var regiaoId by remember { mutableStateOf<String?>(null) }
    var observacoes by remember { mutableStateOf("") }
    var campanhas by remember { mutableStateOf(Repo.ultimoInicio?.campanhas ?: emptyList()) }
    var regioes by remember { mutableStateOf(Repo.ultimoInicio?.regioes ?: emptyList()) }
    var carregado by remember { mutableStateOf(id == null) }
    var salvando by remember { mutableStateOf(false) }
    var seletor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(id) {
        try {
            if (Repo.ultimoInicio == null) {
                val ini = Repo.inicio()
                campanhas = ini.campanhas
                regioes = ini.regioes
            }
            if (id != null) {
                val l = Repo.lead(id).lead
                nome = l.nome
                telefone = Telefone.formatar(l.telefone)
                origem = l.origem
                campanhaId = l.campanhaId
                regiaoId = l.regiaoId
                observacoes = l.observacoes ?: ""
                carregado = true
            }
        } catch (e: Exception) {
            app.tratarErro(e)
        }
    }

    fun salvar() {
        if (salvando) return
        if (nome.isBlank()) return app.mostrar("Informe o nome do cliente.")
        if (telefone.count { it.isDigit() } < 10) return app.mostrar("Informe o WhatsApp com DDD.")
        escopo.launch {
            salvando = true
            try {
                val lead = Repo.salvarLead(id, nome.trim(), telefone, origem, if (origem == "trafego") campanhaId else null, regiaoId, observacoes)
                app.mostrar(if (id == null) "Lead cadastrado!" else "Lead atualizado")
                aoSalvar(lead)
            } catch (e: Exception) {
                app.tratarErro(e)
            } finally {
                salvando = false
            }
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        BarraVoltar(if (id == null) "Novo lead" else "Editar lead", aoVoltar = { app.voltar() })
        if (id == null && telefoneInicial != null) {
            Text(
                "Número que mandou mensagem no WhatsApp. Complete o resto e salve.",
                fontSize = 13.sp,
                color = Cores.Verde,
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 6.dp),
            )
        }
        if (!carregado) {
            Carregando(Modifier.weight(1f))
        } else {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Campo("Nome do cliente", nome, { nome = it }, capitalizar = true)
            Campo("WhatsApp (com DDD)", telefone, { telefone = it }, teclado = KeyboardType.Phone)

            Column {
                TituloSecao("Origem", Modifier.padding(bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpcaoGrande("Orgânico", origem == "organico", Modifier.weight(1f)) { origem = "organico" }
                    OpcaoGrande("Tráfego pago", origem == "trafego", Modifier.weight(1f)) { origem = "trafego" }
                }
            }
            if (origem == "trafego") {
                Seletor("Campanha", campanhas.firstOrNull { it.id == campanhaId }?.nome, "Escolha a campanha") { seletor = "campanha" }
            }
            Seletor("Região", regioes.firstOrNull { it.id == regiaoId }?.nome, "Escolha a região") { seletor = "regiao" }
            Campo("Observações", observacoes, { observacoes = it }, linhas = 4)
            Spacer(Modifier.height(8.dp))
        }
        BotaoCheio(
            if (salvando) "Salvando..." else "Salvar",
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            habilitado = !salvando,
        ) { salvar() }
        }
    }

    when (seletor) {
        "campanha" -> ListaEscolha("Campanha", campanhas.filter { it.ativa }, campanhaId, "Cadastre campanhas em Mais → Campanhas.") {
            campanhaId = it
            seletor = null
        }
        "regiao" -> ListaEscolha("Região", regioes.filter { it.ativa }, regiaoId, "Cadastre regiões em Mais → Regiões e propostas.") {
            regiaoId = it
            seletor = null
        }
    }
}

@Composable
fun Campo(
    rotulo: String,
    valor: String,
    aoMudar: (String) -> Unit,
    teclado: KeyboardType = KeyboardType.Text,
    linhas: Int = 1,
    capitalizar: Boolean = false,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        label = { Text(rotulo) },
        singleLine = linhas == 1,
        minLines = linhas,
        keyboardOptions = KeyboardOptions(
            keyboardType = teclado,
            capitalization = if (capitalizar) KeyboardCapitalization.Words else KeyboardCapitalization.Sentences,
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Cores.Cartao,
            unfocusedContainerColor = Cores.Cartao,
            unfocusedBorderColor = Cores.Linha,
            focusedBorderColor = Cores.Azul,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun OpcaoGrande(texto: String, ativo: Boolean, modifier: Modifier = Modifier, aoClicar: () -> Unit) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (ativo) Cores.AzulClaro else Cores.Cartao)
            .border(if (ativo) 2.dp else 1.dp, if (ativo) Cores.Azul else Cores.Linha, RoundedCornerShape(16.dp))
            .clickable { aoClicar() },
        contentAlignment = Alignment.Center,
    ) { Text(texto, fontWeight = FontWeight.SemiBold, color = if (ativo) Cores.Azul else Cores.Texto) }
}

@Composable
fun Seletor(rotulo: String, valor: String?, vazio: String, aoClicar: () -> Unit) {
    Column {
        TituloSecao(rotulo, Modifier.padding(bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(Cores.Cartao)
                .border(1.dp, Cores.Linha, RoundedCornerShape(16.dp)).clickable { aoClicar() }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(valor ?: vazio, color = if (valor == null) Cores.Suave else Cores.Texto, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Cores.Suave)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaEscolha(titulo: String, opcoes: List<Opcao>, selecionada: String?, dicaVazia: String, aoEscolher: (String?) -> Unit) {
    ModalBottomSheet(onDismissRequest = { aoEscolher(selecionada) }, containerColor = Cores.Cartao) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp).verticalScroll(rememberScrollState())) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            LinhaEscolha("Nenhuma", selecionada == null) { aoEscolher(null) }
            opcoes.forEach { o -> LinhaEscolha(o.nome, o.id == selecionada) { aoEscolher(o.id) } }
            if (opcoes.isEmpty()) Text(dicaVazia, color = Cores.Suave, modifier = Modifier.padding(vertical = 12.dp))
        }
    }
}

@Composable
private fun LinhaEscolha(texto: String, ativo: Boolean, aoClicar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (ativo) Cores.AzulClaro else Color.Transparent)
            .clickable { aoClicar() }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, fontSize = 16.sp, fontWeight = if (ativo) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
        if (ativo) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(Cores.Azul), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}
